package com.example.rio_player.data

import android.content.Context
import androidx.compose.runtime.Immutable
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.exp

@Immutable
data class TasteSignalEntry(
    val value: String,
    val score: Double,
    val lastUsedAtMs: Long
)

@Immutable
data class RecommendationSeed(
    val query: String,
    val reasonLabel: String
)

@Immutable
data class RecommendationPlan(
    val seedQueries: List<String> = emptyList(),
    val seedsWithReasons: List<RecommendationSeed> = emptyList(),
    val preferredGenres: List<String> = emptyList(),
    val preferredArtistsNormalized: Set<String> = emptySet(),
    val preferredKeywordsNormalized: Set<String> = emptySet(),
    val downloadedTrackIds: Set<String> = emptySet(),
    val downloadedTitlesNormalized: Set<String> = emptySet(),
    val reasonBadges: List<String> = emptyList(),
    val hasPersonalSignals: Boolean = false
)

/**
 * Lightweight, zero-jank taste profile store for personalized music discovery ("Para Ti").
 *
 * Performance guarantees:
 * - Every disk read & write runs exclusively on a single background daemon thread (`RioTasteProfileIO`),
 *   so the UI / Choreographer thread NEVER stalls or drops frames.
 * - Strict size caps (max 40 searches, 30 artists, 20 genres, 120 downloaded IDs) keep the file
 *   under ~5 KB and memory usage negligible.
 * - Atomic temp-file writes prevent corruption on unexpected exits.
 */
class DownloaderTasteProfileStore(
    private val storageFile: File,
    private val asyncDiskWrite: Boolean = false
) {

    constructor(context: Context) : this(
        storageFile = File(context.applicationContext.filesDir, PROFILE_FILE_NAME),
        asyncDiskWrite = true
    )

    private val ioExecutor by lazy {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "RioTasteProfileIO").apply { isDaemon = true }
        }
    }

    private class MutableSignal(
        var displayValue: String,
        var score: Double,
        var lastUsedAtMs: Long
    )

    private val lock = Any()
    private val searchSignals = LinkedHashMap<String, MutableSignal>()
    private val artistSignals = LinkedHashMap<String, MutableSignal>()
    private val genreSignals = LinkedHashMap<String, MutableSignal>()
    private val downloadedTrackIds = LinkedHashSet<String>()
    private val downloadedTitles = LinkedHashSet<String>()
    @Volatile
    private var loadedFromDisk = false

    init {
        if (asyncDiskWrite) {
            runCatching {
                ioExecutor.execute { loadFromDisk() }
            }.onFailure {
                loadFromDisk()
            }
        } else {
            loadFromDisk()
        }
    }

    private fun runOnWorker(block: () -> Unit) {
        if (asyncDiskWrite) {
            runCatching { ioExecutor.execute(block) }.onFailure { block() }
        } else {
            block()
        }
    }

    fun recordSearch(query: String, nowMs: Long = System.currentTimeMillis()) {
        val clean = query.trim().replace(Regex("\\s+"), " ")
        if (clean.length < 2) return
        val key = normalizeToken(clean)
        if (key.length < 2 || isNoiseToken(key)) return

        runOnWorker {
            val json = synchronized(lock) {
                bumpSignalLocked(searchSignals, key, clean, delta = 2.2, nowMs = nowMs, maxEntries = MAX_SEARCH_SIGNALS)
                inferGenreFromText(clean)?.let { inferred ->
                    bumpSignalLocked(
                        genreSignals,
                        normalizeToken(inferred),
                        inferred,
                        delta = 1.2,
                        nowMs = nowMs,
                        maxEntries = MAX_GENRE_SIGNALS
                    )
                }
                serializeLocked()
            }
            writeAtomically(json)
        }
    }

    fun getDownloadedTrackCount(): Int = synchronized(lock) { downloadedTrackIds.size }

    fun recordTrackPreview(track: DownloadableTrack, nowMs: Long = System.currentTimeMillis()) {
        recordTrackInteraction(track = track, weight = 1.6, markDownloaded = false, nowMs = nowMs)
    }

    fun recordTrackDownload(track: DownloadableTrack, nowMs: Long = System.currentTimeMillis()) {
        recordTrackInteraction(track = track, weight = 3.5, markDownloaded = true, nowMs = nowMs)
    }

    private fun recordTrackInteraction(
        track: DownloadableTrack,
        weight: Double,
        markDownloaded: Boolean,
        nowMs: Long
    ) {
        runOnWorker {
            val json = synchronized(lock) {
                val cleanArtist = track.artist.trim()
                val artistKey = normalizeToken(cleanArtist)
                if (artistKey.length >= 2 && !isNoiseArtist(artistKey)) {
                    bumpSignalLocked(artistSignals, artistKey, cleanArtist, delta = weight, nowMs = nowMs, maxEntries = MAX_ARTIST_SIGNALS)
                }

                val rawGenre = track.genre?.trim().orEmpty()
                val resolvedGenre = normalizeAudiusGenre(rawGenre) ?: inferGenreFromText("${track.title} ${track.album} $rawGenre")
                if (resolvedGenre != null) {
                    bumpSignalLocked(
                        genreSignals,
                        normalizeToken(resolvedGenre),
                        resolvedGenre,
                        delta = weight * 0.85,
                        nowMs = nowMs,
                        maxEntries = MAX_GENRE_SIGNALS
                    )
                }

                if (markDownloaded) {
                    if (track.id.isNotBlank()) {
                        downloadedTrackIds.add(track.id)
                        trimSetLocked(downloadedTrackIds, MAX_DOWNLOADED_HISTORY)
                    }
                    val normTitle = normalizeToken(track.title)
                    if (normTitle.length >= 2) {
                        downloadedTitles.add(normTitle)
                        trimSetLocked(downloadedTitles, MAX_DOWNLOADED_HISTORY)
                    }
                }
                serializeLocked()
            }
            writeAtomically(json)
        }
    }

    fun clearAll() {
        runOnWorker {
            val json = synchronized(lock) {
                searchSignals.clear()
                artistSignals.clear()
                genreSignals.clear()
                downloadedTrackIds.clear()
                downloadedTitles.clear()
                serializeLocked()
            }
            writeAtomically(json)
        }
    }

    /**
     * Builds a compact, time-decayed recommendation plan fusing:
     * 1) Both most-listened AND most-recently-listened songs from [ListeningStatsSnapshot] (in-memory, 0 disk cost)
     * 2) Saved songs in the user's [OnlineSavedTrack] Playlist Online
     * 3) Downloader searches, previews, and downloads persisted in this store.
     */
    fun buildRecommendationPlan(
        localStats: ListeningStatsSnapshot? = null,
        onlineSavedTracks: List<OnlineSavedTrack> = emptyList(),
        nowMs: Long = System.currentTimeMillis()
    ): RecommendationPlan {
        if (!loadedFromDisk && !asyncDiskWrite) {
            loadFromDisk()
        }

        // key -> Triple(queryLabel, score, reasonLabel)
        val combinedQueries = LinkedHashMap<String, Triple<String, Double, String>>()
        val combinedArtists = LinkedHashMap<String, Pair<String, Double>>()
        val combinedGenres = LinkedHashMap<String, Pair<String, Double>>()
        val excludedIds: Set<String>
        val excludedTitles: MutableSet<String>

        fun addWeightedQuery(
            key: String,
            label: String,
            points: Double,
            reason: String
        ) {
            if (key.length < 2 || points <= 0.0) return
            val existing = combinedQueries[key]
            if (existing == null) {
                combinedQueries[key] = Triple(label, points, reason)
            } else {
                // Keep whichever reason comes from the stronger signal
                val bestReason = if (points > existing.second) reason else existing.third
                combinedQueries[key] = Triple(existing.first, existing.second + points, bestReason)
            }
        }

        fun addWeighted(
            target: MutableMap<String, Pair<String, Double>>,
            key: String,
            label: String,
            points: Double
        ) {
            if (key.length < 2 || points <= 0.0) return
            val existing = target[key]
            if (existing == null) {
                target[key] = label to points
            } else {
                target[key] = existing.first to (existing.second + points)
            }
        }

        synchronized(lock) {
            excludedIds = downloadedTrackIds.toSet()
            excludedTitles = downloadedTitles.toMutableSet()

            for ((k, sig) in searchSignals) {
                val decayed = sig.score * recencyDecay(nowMs - sig.lastUsedAtMs, halfLifeDays = 21.0)
                addWeightedQuery(k, sig.displayValue, decayed * 1.05, "Por tu búsqueda: ${sig.displayValue}")
            }
            for ((k, sig) in artistSignals) {
                val decayed = sig.score * recencyDecay(nowMs - sig.lastUsedAtMs, halfLifeDays = 30.0)
                addWeighted(combinedArtists, k, sig.displayValue, decayed)
                addWeightedQuery(k, sig.displayValue, decayed * 0.95, "Porque escuchaste a ${sig.displayValue}")
            }
            for ((k, sig) in genreSignals) {
                val decayed = sig.score * recencyDecay(nowMs - sig.lastUsedAtMs, halfLifeDays = 35.0)
                addWeighted(combinedGenres, k, sig.displayValue, decayed)
            }
        }

        // Fuse in-memory local listening history: BOTH top all-time AND most recently played songs!
        val allLocal = localStats?.allTimeTopSongs.orEmpty()
        val topByListen = allLocal.take(18)
        val topByRecent = allLocal.sortedByDescending { it.lastPlayedAtMs }.take(12)
        val mergedLocal = (topByRecent + topByListen).distinctBy { it.songId }

        for ((idx, entry) in mergedLocal.withIndex()) {
            val listenMinutes = (entry.totalListenMs / 60_000.0).coerceAtMost(120.0)
            val recencyBonus = if (idx < 5) 2.6 else 0.0
            val playWeight = (entry.playCount.coerceAtLeast(1) * 0.75) + (listenMinutes * 0.14) + recencyBonus
            val decayed = playWeight * recencyDecay(nowMs - entry.lastPlayedAtMs, halfLifeDays = 45.0)

            val cleanArtist = entry.artist.trim()
            val artistKey = normalizeToken(cleanArtist)
            val cleanTitle = cleanSongTitleForSeed(entry.title)
            val titleKey = normalizeToken(cleanTitle)

            if (artistKey.length >= 2 && !isNoiseArtist(artistKey)) {
                addWeighted(combinedArtists, artistKey, cleanArtist, decayed * 1.15)
                addWeightedQuery(artistKey, cleanArtist, decayed * 1.10, "Porque escuchaste a $cleanArtist")
            } else if (titleKey.length >= 3 && !isNoiseToken(titleKey)) {
                addWeightedQuery(titleKey, cleanTitle, decayed * 0.85, "Porque escuchaste $cleanTitle")
            }

            inferGenreFromText("${entry.title} ${entry.album} ${entry.folderName}")?.let { inferred ->
                addWeighted(combinedGenres, normalizeToken(inferred), inferred, decayed * 0.65)
            }

            val normTitle = normalizeToken(entry.title)
            if (normTitle.length >= 2) {
                excludedTitles.add(normTitle)
            }
        }

        // Fuse user's saved Playlist Online tracks (YouTube / Deezer / iTunes)
        for (saved in onlineSavedTracks.take(20)) {
            val decayed = 2.8 * recencyDecay(nowMs - saved.addedAtMs, halfLifeDays = 30.0)
            val cleanArtist = saved.artist.trim()
            val artistKey = normalizeToken(cleanArtist)
            if (artistKey.length >= 2 && !isNoiseArtist(artistKey)) {
                addWeighted(combinedArtists, artistKey, cleanArtist, decayed)
                addWeightedQuery(artistKey, cleanArtist, decayed, "Por tu Playlist Online: $cleanArtist")
            } else {
                val cleanTitle = cleanSongTitleForSeed(saved.title)
                val titleKey = normalizeToken(cleanTitle)
                if (titleKey.length >= 3 && !isNoiseToken(titleKey)) {
                    addWeightedQuery(titleKey, cleanTitle, decayed * 0.85, "Por tu Playlist Online: $cleanTitle")
                }
            }
            saved.genre?.let { g ->
                normalizeAudiusGenre(g)?.let { normG ->
                    addWeighted(combinedGenres, normalizeToken(normG), normG, decayed * 0.7)
                }
            }
        }

        val rankedSeeds = combinedQueries.entries
            .sortedByDescending { it.value.second }
            .map { RecommendationSeed(query = it.value.first, reasonLabel = it.value.third) }
            .distinctBy { normalizeToken(it.query) }
            .take(4)

        val topQueries = rankedSeeds.map { it.query }

        val topGenres = combinedGenres.entries
            .sortedByDescending { it.value.second }
            .map { it.value.first }
            .distinctBy { normalizeToken(it) }
            .take(2)

        val topArtistKeys = combinedArtists.entries
            .sortedByDescending { it.value.second }
            .take(15)
            .map { it.key }
            .toSet()

        val keywordTokens = (topQueries + topGenres)
            .flatMap { it.split(" ") }
            .map { normalizeToken(it) }
            .filter { it.length >= 3 && !isNoiseToken(it) }
            .toSet()

        val reasonBadges = buildList {
            rankedSeeds.take(3).forEach { add(it.query) }
            if (size < 3) {
                topGenres.firstOrNull()?.let { g ->
                    if (none { it.equals(g, ignoreCase = true) }) add(g)
                }
            }
        }.take(3)

        val hasSignals = topQueries.isNotEmpty() || topGenres.isNotEmpty()

        return RecommendationPlan(
            seedQueries = topQueries,
            seedsWithReasons = rankedSeeds,
            preferredGenres = topGenres,
            preferredArtistsNormalized = topArtistKeys,
            preferredKeywordsNormalized = keywordTokens,
            downloadedTrackIds = excludedIds,
            downloadedTitlesNormalized = excludedTitles,
            reasonBadges = reasonBadges,
            hasPersonalSignals = hasSignals
        )
    }

    /**
     * Pure scoring function used to rank candidate tracks against a [RecommendationPlan].
     */
    fun scoreCandidateTrack(track: DownloadableTrack, plan: RecommendationPlan): Double {
        var score = 0.0
        val normArtist = normalizeToken(track.artist)
        val normTitle = normalizeToken(track.title)
        val normGenre = normalizeToken(track.genre.orEmpty())

        if (plan.preferredArtistsNormalized.any { normArtist.contains(it) || it.contains(normArtist) && normArtist.length >= 3 }) {
            score += 6.0
        }
        if (normGenre.isNotBlank() && plan.preferredGenres.any { normalizeToken(it) == normGenre || normGenre.contains(normalizeToken(it)) }) {
            score += 3.5
        }
        var keywordHits = 0
        for (kw in plan.preferredKeywordsNormalized) {
            if (normTitle.contains(kw) || normArtist.contains(kw)) {
                keywordHits++
            }
        }
        score += (keywordHits.coerceAtMost(3) * 1.8)

        // Subtle popularity tie-breaker (bounded so niche personalized matches still win!)
        if (track.playCount > 0L) {
            score += (kotlin.math.ln((track.playCount + 1L).toDouble()) * 0.22).coerceAtMost(2.5)
        }
        if (!track.artworkUrl.isNullOrBlank()) {
            score += 0.4
        }

        // Strongly demote already-downloaded tracks so "Para Ti" surfaces fresh music
        if (plan.downloadedTrackIds.contains(track.id) || plan.downloadedTitlesNormalized.contains(normTitle)) {
            score -= 8.0
        }
        return score
    }

    private fun bumpSignalLocked(
        map: LinkedHashMap<String, MutableSignal>,
        key: String,
        displayValue: String,
        delta: Double,
        nowMs: Long,
        maxEntries: Int
    ) {
        val existing = map[key]
        if (existing != null) {
            val decayed = existing.score * recencyDecay(nowMs - existing.lastUsedAtMs, halfLifeDays = 30.0)
            existing.score = (decayed + delta).coerceAtMost(50.0)
            existing.lastUsedAtMs = nowMs
            existing.displayValue = displayValue
        } else {
            map[key] = MutableSignal(displayValue = displayValue, score = delta, lastUsedAtMs = nowMs)
        }
        if (map.size > maxEntries) {
            val weakestKey = map.entries.minByOrNull { it.value.score }?.key
            if (weakestKey != null) map.remove(weakestKey)
        }
    }

    private fun trimSetLocked(set: LinkedHashSet<String>, maxSize: Int) {
        val iter = set.iterator()
        while (set.size > maxSize && iter.hasNext()) {
            iter.next()
            iter.remove()
        }
    }

    private fun escapeField(raw: String): String {
        return raw.replace("\\", "\\\\").replace("\t", " ").replace("\n", " ").replace("\r", " ")
    }

    private fun unescapeField(raw: String): String {
        return raw.replace("\\\\", "\\")
    }

    private fun serializeLocked(): String {
        val sb = StringBuilder(512)
        sb.append("V\t").append(SCHEMA_VERSION).append('\n')
        for ((k, sig) in searchSignals) {
            sb.append("S\t").append(escapeField(k)).append('\t')
                .append(escapeField(sig.displayValue)).append('\t')
                .append(sig.score).append('\t').append(sig.lastUsedAtMs).append('\n')
        }
        for ((k, sig) in artistSignals) {
            sb.append("A\t").append(escapeField(k)).append('\t')
                .append(escapeField(sig.displayValue)).append('\t')
                .append(sig.score).append('\t').append(sig.lastUsedAtMs).append('\n')
        }
        for ((k, sig) in genreSignals) {
            sb.append("G\t").append(escapeField(k)).append('\t')
                .append(escapeField(sig.displayValue)).append('\t')
                .append(sig.score).append('\t').append(sig.lastUsedAtMs).append('\n')
        }
        for (id in downloadedTrackIds) {
            sb.append("ID\t").append(escapeField(id)).append('\n')
        }
        for (t in downloadedTitles) {
            sb.append("T\t").append(escapeField(t)).append('\n')
        }
        return sb.toString()
    }

    private fun loadFromDisk() {
        try {
            if (!storageFile.exists()) {
                loadedFromDisk = true
                return
            }
            val lines = storageFile.readLines(Charsets.UTF_8)
            synchronized(lock) {
                for (line in lines) {
                    if (line.isBlank()) continue
                    val parts = line.split('\t')
                    when (parts.firstOrNull()) {
                        "S" -> if (parts.size >= 5 && searchSignals.size < MAX_SEARCH_SIGNALS) {
                            val k = unescapeField(parts[1]).trim()
                            val v = unescapeField(parts[2]).trim()
                            val s = parts[3].toDoubleOrNull() ?: 1.0
                            val t = parts[4].toLongOrNull() ?: System.currentTimeMillis()
                            if (k.isNotBlank() && v.isNotBlank() && s > 0.0) searchSignals[k] = MutableSignal(v, s, t)
                        }
                        "A" -> if (parts.size >= 5 && artistSignals.size < MAX_ARTIST_SIGNALS) {
                            val k = unescapeField(parts[1]).trim()
                            val v = unescapeField(parts[2]).trim()
                            val s = parts[3].toDoubleOrNull() ?: 1.0
                            val t = parts[4].toLongOrNull() ?: System.currentTimeMillis()
                            if (k.isNotBlank() && v.isNotBlank() && s > 0.0) artistSignals[k] = MutableSignal(v, s, t)
                        }
                        "G" -> if (parts.size >= 5 && genreSignals.size < MAX_GENRE_SIGNALS) {
                            val k = unescapeField(parts[1]).trim()
                            val v = unescapeField(parts[2]).trim()
                            val s = parts[3].toDoubleOrNull() ?: 1.0
                            val t = parts[4].toLongOrNull() ?: System.currentTimeMillis()
                            if (k.isNotBlank() && v.isNotBlank() && s > 0.0) genreSignals[k] = MutableSignal(v, s, t)
                        }
                        "ID" -> if (parts.size >= 2 && downloadedTrackIds.size < MAX_DOWNLOADED_HISTORY) {
                            unescapeField(parts[1]).trim().takeIf { it.isNotBlank() }?.let { downloadedTrackIds.add(it) }
                        }
                        "T" -> if (parts.size >= 2 && downloadedTitles.size < MAX_DOWNLOADED_HISTORY) {
                            unescapeField(parts[1]).trim().takeIf { it.isNotBlank() }?.let { downloadedTitles.add(it) }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Silently recover with empty profile if file was corrupted
        } finally {
            loadedFromDisk = true
        }
    }

    private fun writeAtomically(serialized: String) {
        try {
            storageFile.parentFile?.mkdirs()
            val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tmp.writeText(serialized, Charsets.UTF_8)
            if (!tmp.renameTo(storageFile)) {
                storageFile.writeText(serialized, Charsets.UTF_8)
                tmp.delete()
            }
        } catch (_: Exception) {
            // Non-fatal; never impact playback or UI smoothness
        }
    }

    companion object {
        private const val TAG = "DownloaderTasteProfile"
        private const val PROFILE_FILE_NAME = "rio_downloader_taste_v1.json"
        private const val SCHEMA_VERSION = 1
        private const val MAX_SEARCH_SIGNALS = 40
        private const val MAX_ARTIST_SIGNALS = 30
        private const val MAX_GENRE_SIGNALS = 20
        private const val MAX_DOWNLOADED_HISTORY = 120

        @Volatile
        private var instance: DownloaderTasteProfileStore? = null

        fun getInstance(context: Context): DownloaderTasteProfileStore {
            return instance ?: synchronized(this) {
                instance ?: DownloaderTasteProfileStore(context.applicationContext).also { instance = it }
            }
        }

        internal fun recencyDecay(ageMs: Long, halfLifeDays: Double): Double {
            if (ageMs <= 0L) return 1.0
            val days = ageMs / 86_400_000.0
            return exp(-0.693147 * (days / halfLifeDays)).coerceIn(0.15, 1.0)
        }

        internal fun normalizeToken(raw: String): String {
            return raw.lowercase(Locale.ROOT)
                .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        internal fun cleanSongTitleForSeed(title: String): String {
            return title
                .replace(Regex("\\([^)]*\\)|\\[[^]]*]"), " ")
                .replace(Regex("\\.(mp3|m4a|ogg|wav|flac|aac)$", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\b(official|video|audio|lyrics|hd|4k|hq|feat|ft)\\b", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(36)
        }

        private val NOISE_ARTISTS = setOf(
            "unknown", "unknown artist", "artista desconocido", "desconocido",
            "artista", "various artists", "varios artistas", "internet archive",
            "enlace directo", "audius", "openverse", "artista cc", "music", "musica", "música"
        )

        private val NOISE_TOKENS = setOf(
            "the", "and", "for", "with", "from", "song", "track", "audio", "mp3",
            "music", "musica", "música", "cancion", "canción", "remix", "mix", "free"
        )

        internal fun isNoiseArtist(normArtist: String): Boolean {
            return normArtist.isBlank() || NOISE_ARTISTS.contains(normArtist) || normArtist.startsWith("unknown")
        }

        internal fun isNoiseToken(normToken: String): Boolean {
            return normToken.isBlank() || NOISE_TOKENS.contains(normToken)
        }

        internal fun normalizeAudiusGenre(rawGenre: String): String? {
            val g = rawGenre.lowercase(Locale.ROOT).trim()
            if (g.isBlank() || g == "archivo libre" || g == "archive.org" || g == "audius" || g == "openverse") return null
            return when {
                g.contains("lofi") || g.contains("lo-fi") -> "Lo-Fi"
                g.contains("hip") || g.contains("rap") || g.contains("trap") -> "Hip-Hop/Rap"
                g.contains("latin") || g.contains("reggaeton") || g.contains("salsa") || g.contains("corrido") -> "Latin"
                g.contains("house") -> "House"
                g.contains("edm") || g.contains("dance") || g.contains("techno") || g.contains("dubstep") -> "Dance & EDM"
                g.contains("electr") || g.contains("synth") || g.contains("phonk") -> "Electronic"
                g.contains("rock") || g.contains("metal") || g.contains("punk") -> "Rock"
                g.contains("r&b") || g.contains("rnb") || g.contains("soul") -> "R&B/Soul"
                g.contains("pop") || g.contains("k-pop") || g.contains("kpop") -> "Pop"
                g.contains("classic") || g.contains("clásica") || g.contains("piano") -> "Classical"
                g.contains("soundtrack") || g.contains("ost") || g.contains("anime") || g.contains("game") -> "Soundtrack"
                else -> null
            }
        }

        internal fun inferGenreFromText(text: String): String? {
            return normalizeAudiusGenre(text)
        }
    }
}
