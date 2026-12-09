package com.example.rio_player.data

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.rio_player.ui.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class LyricLine(
    val timeMs: Long, // -1L when unsynced
    val text: String
) {
    val isSynced: Boolean get() = timeMs >= 0L
}

enum class LyricsSource(val badgeLabel: String) {
    USER_CUSTOM("Tu letra"),
    LOCAL_LRC_FILE("Archivo .lrc"),
    ONLINE_LRCLIB("LRCLIB"),
    NONE("")
}

@Immutable
data class SongLyrics(
    val songKey: String,
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val source: LyricsSource,
    val rawLrc: String
)

@Immutable
data class LrclibSearchResult(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val albumName: String,
    val durationSeconds: Int,
    val syncedLyrics: String?,
    val plainLyrics: String?
) {
    val hasSynced: Boolean get() = !syncedLyrics.isNullOrBlank() && syncedLyrics != "null"
    val hasPlain: Boolean get() = !plainLyrics.isNullOrBlank() && plainLyrics != "null"
    val rawLrc: String get() = syncedLyrics?.takeIf { hasSynced } ?: plainLyrics.orEmpty()
}

/**
 * Synchronized (.lrc) & plain lyrics engine with:
 * 1. Private user-created / edited lyrics storage (`filesDir/lyrics/`)
 * 2. Local `.lrc` sidecar discovery next to audio files
 * 3. Free no-API-key synchronized lookup via LRCLIB (`lrclib.net`) with local offline caching
 * 4. Strict title & duration validation and manual lyrics search studio.
 */
object LyricsStore {

    private const val TAG = "LyricsStore"
    private const val USER_LYRICS_DIR = "rio_lyrics_custom"
    private const val CACHE_LYRICS_DIR = "rio_lyrics_cache_v2"
    private const val PREFS_NAME = "rio_lyrics_meta"
    private const val KEY_CUSTOM_COUNT = "custom_lyrics_saved_count"
    private const val USER_AGENT = "RioPlayer/1.0 (Android Music Player)"
    private const val MAX_DURATION_DIFF_WITH_ARTIST_SEC = 15
    private const val MAX_DURATION_DIFF_NO_ARTIST_SEC = 10

    private val _customLyricsCount = MutableStateFlow(0)
    val customLyricsCount: StateFlow<Int> = _customLyricsCount.asStateFlow()

    private val TIMESTAMP_REGEX = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val OFFSET_REGEX = Regex("^\\[offset:\\s*([+-]?\\d+)\\s*]$", RegexOption.IGNORE_CASE)
    private val META_TAG_REGEX = Regex("^\\[(ti|ar|al|by|length|re|ve):.*]$", RegexOption.IGNORE_CASE)
    private val COMBINING_MARKS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val NON_ALNUM_UNICODE_REGEX = Regex("[^\\p{L}\\p{N}\\s]")

    /**
     * Parses standard `.lrc` text (including multi-timestamp lines and `[offset:ms]`)
     * OR plain unsynced lyrics when no timestamps exist.
     */
    fun parseLrc(rawText: String): List<LyricLine> {
        if (rawText.isBlank()) return emptyList()
        val normalized = rawText.replace("\r\n", "\n").replace("\r", "\n")
        val rawLines = normalized.split("\n")

        var offsetMs = 0L
        val synced = mutableListOf<LyricLine>()
        val plain = mutableListOf<LyricLine>()

        for (rawLine in rawLines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue

            val offsetMatch = OFFSET_REGEX.matchEntire(trimmed)
            if (offsetMatch != null) {
                offsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                continue
            }
            if (META_TAG_REGEX.matches(trimmed)) continue

            val matches = TIMESTAMP_REGEX.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                val lyricText = TIMESTAMP_REGEX.replace(trimmed, "").trim()
                for (m in matches) {
                    val mins = m.groupValues[1].toLongOrNull() ?: 0L
                    val secs = m.groupValues[2].toLongOrNull() ?: 0L
                    val fracStr = m.groupValues.getOrElse(3) { "" }
                    val fracMs = when (fracStr.length) {
                        0 -> 0L
                        1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                        else -> fracStr.take(3).toLongOrNull() ?: 0L
                    }
                    val totalMs = ((mins * 60_000L) + (secs * 1_000L) + fracMs - offsetMs).coerceAtLeast(0L)
                    if (lyricText.isNotBlank()) {
                        synced.add(LyricLine(timeMs = totalMs, text = lyricText))
                    }
                }
            } else {
                plain.add(LyricLine(timeMs = -1L, text = trimmed))
            }
        }

        return if (synced.isNotEmpty()) {
            synced.sortedBy { it.timeMs }
        } else {
            plain
        }
    }

    /** Formats a millisecond timestamp as standard LRC `[mm:ss.xx]`. */
    fun formatLrcTimestamp(timeMs: Long): String {
        val safeMs = timeMs.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val mins = totalSeconds / 60L
        val secs = totalSeconds % 60L
        val centis = (safeMs % 1000L) / 10L
        return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)
    }

    /** Serializes synced or plain lines into clean `.lrc` format. */
    fun serializeToLrc(
        lines: List<LyricLine>,
        title: String? = null,
        artist: String? = null
    ): String {
        val sb = StringBuilder()
        val hasSynced = lines.any { it.isSynced }
        if (hasSynced) {
            if (!title.isNullOrBlank()) sb.append("[ti:").append(title.trim()).append("]\n")
            if (!artist.isNullOrBlank()) sb.append("[ar:").append(artist.trim()).append("]\n")
            sb.append("[by:Rio Player]\n")
        }
        val ordered = if (hasSynced) {
            lines.filter { it.text.isNotBlank() }.sortedWith(
                compareBy<LyricLine> { if (it.isSynced) 0 else 1 }.thenBy { it.timeMs }
            )
        } else {
            lines.filter { it.text.isNotBlank() }
        }
        for (line in ordered) {
            if (line.isSynced) {
                sb.append('[').append(formatLrcTimestamp(line.timeMs)).append("] ").append(line.text.trim()).append('\n')
            } else {
                sb.append(line.text.trim()).append('\n')
            }
        }
        return sb.toString().trimEnd()
    }

    /**
     * Shifts all synced lines by [deltaMs] (positive delays lyrics, negative advances them).
     */
    fun shiftTimestamps(lines: List<LyricLine>, deltaMs: Long): List<LyricLine> {
        if (deltaMs == 0L) return lines
        return lines.map { line ->
            if (line.isSynced) {
                line.copy(timeMs = (line.timeMs + deltaMs).coerceAtLeast(0L))
            } else {
                line
            }
        }
    }

    /**
     * Returns the index of the active lyric line at [positionMs], or `-1` if unsynced or before first line.
     */
    fun findActiveLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        if (!lines.first().isSynced) return -1
        var low = 0
        var high = lines.lastIndex
        var result = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            val t = lines[mid].timeMs
            if (t <= positionMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }

    fun buildSongKey(song: Song): String {
        val idHash = sha256Short(song.id)
        return "song_$idHash"
    }

    fun buildFallbackMetaKey(song: Song): String {
        val (effectiveTitle, effectiveArtist) = resolveEffectiveQueryParts(song)
        val cleanTitle = effectiveTitle.lowercase(Locale.ROOT)
        val cleanArtist = effectiveArtist.lowercase(Locale.ROOT)
        return "meta_${sha256Short("$cleanTitle|$cleanArtist")}"
    }

    private fun buildOnlineCacheKey(song: Song): String {
        val (effectiveTitle, effectiveArtist) = resolveEffectiveQueryParts(song)
        val cleanTitle = effectiveTitle.lowercase(Locale.ROOT)
        val cleanArtist = effectiveArtist.lowercase(Locale.ROOT)
        val durBucket = if (song.durationSeconds > 5) song.durationSeconds else 0
        return "v2_${sha256Short("$cleanTitle|$cleanArtist|$durBucket")}"
    }

    private fun sha256Short(input: String): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            digest.take(12).joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            input.hashCode().toUInt().toString(16)
        }
    }

    fun cleanSearchTerm(raw: String): String {
        return raw
            .replace(Regex("\\([^)]*(official|video|audio|lyric|hd|4k|hq|remaster)[^)]*\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[[^]]*(official|video|audio|lyric|hd|4k|hq)[^]]*]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\.(mp3|m4a|wav|ogg|flac|aac)$", RegexOption.IGNORE_CASE), "")
            .replace("_", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun isUnknownArtist(artist: String): Boolean {
        val clean = cleanSearchTerm(artist).lowercase(Locale.ROOT)
        return clean.isBlank() ||
            clean == "artista desconocido" ||
            clean == "desconocido" ||
            clean == "unknown" ||
            clean == "unknown artist" ||
            clean == "<unknown>" ||
            clean == "various artists"
    }

    /**
     * Resolves clean `(title, artist)` for lookup and manual search prefill.
     * Strips unknown-artist placeholders and splits `"Artist - Title"` filenames when artist is absent.
     */
    fun resolveEffectiveQueryParts(song: Song): Pair<String, String> {
        val rawTitle = cleanSearchTerm(song.title)
        val rawArtist = cleanSearchTerm(song.artist).takeUnless { isUnknownArtist(it) }.orEmpty()
        if (rawArtist.isNotBlank()) return rawTitle to rawArtist

        for (sep in listOf(" - ", " — ", " – ")) {
            val idx = rawTitle.indexOf(sep)
            if (idx in 2..(rawTitle.length - sep.length - 2)) {
                val inferredArtist = rawTitle.substring(0, idx).trim()
                val inferredTitle = rawTitle.substring(idx + sep.length).trim()
                if (inferredArtist.isNotBlank() && inferredTitle.isNotBlank()) {
                    return inferredTitle to inferredArtist
                }
            }
        }
        return rawTitle to ""
    }

    /** Builds a clean default search string for manual lyrics search (never includes "Artista desconocido"). */
    fun buildDefaultManualSearchQuery(song: Song): String {
        val (title, artist) = resolveEffectiveQueryParts(song)
        return listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ").trim()
    }

    /** Extracts a short preview (up to [maxLines] lyric lines) from a search result for manual selection. */
    fun buildLyricPreview(result: LrclibSearchResult, maxLines: Int = 2): String {
        val parsed = parseLrc(result.rawLrc)
        return parsed
            .asSequence()
            .map { it.text.trim() }
            .filter { it.isNotBlank() }
            .take(maxLines)
            .joinToString(" • ")
    }

    internal fun normalizeForMatching(text: String): String {
        val cleaned = cleanSearchTerm(text)
        val decomposed = Normalizer.normalize(cleaned, Normalizer.Form.NFD)
        return COMBINING_MARKS_REGEX.replace(decomposed, "")
            .lowercase(Locale.ROOT)
            .replace(NON_ALNUM_UNICODE_REGEX, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun evaluateTitleMatchBonus(targetNorm: String, candNorm: String): Double? {
        if (targetNorm.isBlank() || candNorm.isBlank()) return null
        if (targetNorm == candNorm) return 60.0

        val targetTokens = targetNorm.split(" ").filter { it.isNotBlank() }
        val candTokens = candNorm.split(" ").filter { it.isNotBlank() }
        if (targetTokens.isEmpty() || candTokens.isEmpty()) return null

        // Single-word titles (e.g. "PEPE", "Hello") must match as whole words on short track names,
        // never as arbitrary substrings inside unrelated titles or artist names.
        if (targetTokens.size == 1) {
            val word = targetTokens[0]
            if (word.length < 2) return null
            return if (candTokens.contains(word) && candTokens.size <= 3) {
                22.0
            } else {
                null
            }
        }

        val targetMeaningful = targetTokens.filter { it.length >= 2 }.ifEmpty { targetTokens }.toSet()
        val candMeaningful = candTokens.filter { it.length >= 2 }.ifEmpty { candTokens }.toSet()
        val commonCount = targetMeaningful.intersect(candMeaningful).size
        if (commonCount == 0) return null

        val targetCoverage = commonCount.toDouble() / targetMeaningful.size.toDouble()
        val candCoverage = commonCount.toDouble() / candMeaningful.size.toDouble()
        return if (targetCoverage >= 0.65 && candCoverage >= 0.50) {
            35.0 * ((targetCoverage + candCoverage) / 2.0)
        } else {
            null
        }
    }

    private fun evaluateArtistMatch(targetArtistNorm: String, candArtistNorm: String): Int {
        if (targetArtistNorm.isBlank() || candArtistNorm.isBlank()) return 0
        if (targetArtistNorm == candArtistNorm) return 2
        if (targetArtistNorm.length >= 3 && candArtistNorm.length >= 3 &&
            (targetArtistNorm.contains(candArtistNorm) || candArtistNorm.contains(targetArtistNorm))
        ) {
            return 1
        }
        val tTokens = targetArtistNorm.split(" ").filter { it.length >= 3 }.toSet()
        val cTokens = candArtistNorm.split(" ").filter { it.length >= 3 }.toSet()
        return if (tTokens.isNotEmpty() && tTokens.intersect(cTokens).isNotEmpty()) 1 else 0
    }

    /**
     * Calculates a strict matching score for a candidate result against [song].
     * Returns `-1.0` whenever title, artist, or real song duration fails strict validation
     * (preventing false matches such as matching a song title against an unrelated artist's name).
     */
    fun scoreCandidate(candidate: LrclibSearchResult, song: Song): Double {
        val hasExplicitArtist = !isUnknownArtist(song.artist)
        val (effectiveTitle, effectiveArtist) = resolveEffectiveQueryParts(song)
        val cleanTargetTitle = normalizeForMatching(effectiveTitle)
        val fullSongTitle = normalizeForMatching(song.title)
        val candidateTitle = normalizeForMatching(candidate.trackName)

        if (cleanTargetTitle.isBlank() || candidateTitle.isBlank()) return -1.0

        // 1. Strict title match verification (never matches artist-name-only hits like "PEPE" -> Romanian song by Pepe)
        val titleBonus = evaluateTitleMatchBonus(cleanTargetTitle, candidateTitle)
            ?: if (!hasExplicitArtist && fullSongTitle != cleanTargetTitle) {
                evaluateTitleMatchBonus(fullSongTitle, candidateTitle)
            } else {
                null
            }
            ?: return -1.0

        var score = 100.0 + titleBonus

        // 2. Strict duration verification against the real song length
        val hasEffectiveArtist = effectiveArtist.isNotBlank()
        val maxDurationDiff = if (hasEffectiveArtist) MAX_DURATION_DIFF_WITH_ARTIST_SEC else MAX_DURATION_DIFF_NO_ARTIST_SEC
        if (song.durationSeconds > 5) {
            if (candidate.durationSeconds <= 5) {
                if (!hasEffectiveArtist) return -1.0
                score -= 20.0
            } else {
                val durationDiff = abs(song.durationSeconds - candidate.durationSeconds)
                if (durationDiff > maxDurationDiff) {
                    return -1.0
                }
                score -= (durationDiff * 3.5)
            }
        }

        // 3. Artist verification: require artist compatibility when the track has an explicit artist tag
        if (hasEffectiveArtist) {
            val cleanTargetArtist = normalizeForMatching(effectiveArtist)
            val candidateArtist = normalizeForMatching(candidate.artistName)
            when (evaluateArtistMatch(cleanTargetArtist, candidateArtist)) {
                2 -> score += 45.0
                1 -> score += 25.0
                else -> {
                    if (hasExplicitArtist) {
                        return -1.0
                    }
                    score -= 25.0
                }
            }
        }

        // 4. Prefer synchronized karaoke lyrics over plain text
        if (candidate.hasSynced) {
            score += 35.0
        }

        return score
    }

    private fun customDir(context: Context): File {
        return File(context.applicationContext.filesDir, USER_LYRICS_DIR).apply { if (!exists()) mkdirs() }
    }

    private fun cacheDir(context: Context): File {
        return File(context.applicationContext.filesDir, CACHE_LYRICS_DIR).apply { if (!exists()) mkdirs() }
    }

    @Volatile
    private var cachedCustomCount: Int = -1

    fun getCustomLyricsSavedCount(context: Context): Int {
        val cached = cachedCustomCount
        if (cached >= 0) return cached

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getInt(KEY_CUSTOM_COUNT, 0)
        val onDisk = runCatching {
            customDir(context).listFiles { f -> f.isFile && f.name.endsWith(".lrc") }?.size
        }.getOrNull() ?: 0

        val count = maxOf(stored, onDisk)
        cachedCustomCount = count
        _customLyricsCount.value = count
        return count
    }

    fun loadCustomLyrics(context: Context, song: Song): SongLyrics? {
        val dir = customDir(context)
        val primary = File(dir, "${buildSongKey(song)}.lrc")
        val fallback = File(dir, "${buildFallbackMetaKey(song)}.lrc")
        val target = when {
            primary.exists() && primary.isFile -> primary
            fallback.exists() && fallback.isFile -> fallback
            else -> return null
        }
        return runCatching {
            val raw = target.readText(Charsets.UTF_8)
            val parsed = parseLrc(raw)
            if (parsed.isEmpty()) return null
            SongLyrics(
                songKey = buildSongKey(song),
                lines = parsed,
                isSynced = parsed.any { it.isSynced },
                source = LyricsSource.USER_CUSTOM,
                rawLrc = raw
            )
        }.getOrNull()
    }

    fun saveCustomLyrics(context: Context, song: Song, rawText: String): SongLyrics? {
        cachedCustomCount = -1
        val parsed = parseLrc(rawText)
        if (parsed.isEmpty()) return null
        val serialized = if (parsed.any { it.isSynced }) {
            serializeToLrc(parsed, title = song.title, artist = song.artist)
        } else {
            rawText.trim()
        }
        val dir = customDir(context)
        val file = File(dir, "${buildSongKey(song)}.lrc")
        val tmp = File(dir, "${buildSongKey(song)}.lrc.tmp")
        return runCatching {
            tmp.writeText(serialized, Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(serialized, Charsets.UTF_8)
                tmp.delete()
            }
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val newCount = (dir.listFiles { f -> f.isFile && f.name.endsWith(".lrc") }?.size ?: 1)
                .coerceAtLeast(prefs.getInt(KEY_CUSTOM_COUNT, 0) + 1)
            prefs.edit().putInt(KEY_CUSTOM_COUNT, newCount).apply()
            cachedCustomCount = newCount
            _customLyricsCount.value = newCount

            SongLyrics(
                songKey = buildSongKey(song),
                lines = parsed,
                isSynced = parsed.any { it.isSynced },
                source = LyricsSource.USER_CUSTOM,
                rawLrc = serialized
            )
        }.getOrNull()
    }

    fun deleteCustomLyrics(context: Context, song: Song): Boolean {
        cachedCustomCount = -1
        val dir = customDir(context)
        val deleted1 = File(dir, "${buildSongKey(song)}.lrc").delete()
        val deleted2 = File(dir, "${buildFallbackMetaKey(song)}.lrc").delete()
        return deleted1 || deleted2
    }

    fun loadSidecarLrcFile(song: Song): SongLyrics? {
        val path = song.filePath.trim()
        if (path.isBlank()) return null
        val audioFile = File(path)
        val parent = audioFile.parentFile ?: return null
        val base = audioFile.nameWithoutExtension
        val lrcFile = File(parent, "$base.lrc")
        if (!lrcFile.exists() || !lrcFile.canRead()) return null
        return runCatching {
            val raw = lrcFile.readText(Charsets.UTF_8)
            val parsed = parseLrc(raw)
            if (parsed.isEmpty()) return null
            SongLyrics(
                songKey = buildSongKey(song),
                lines = parsed,
                isSynced = parsed.any { it.isSynced },
                source = LyricsSource.LOCAL_LRC_FILE,
                rawLrc = raw
            )
        }.getOrNull()
    }

    private fun loadCachedOnlineLyrics(context: Context, song: Song): SongLyrics? {
        val file = File(cacheDir(context), "${buildOnlineCacheKey(song)}.lrc")
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            val parsed = parseLrc(raw)
            if (parsed.isEmpty()) return null
            SongLyrics(
                songKey = buildSongKey(song),
                lines = parsed,
                isSynced = parsed.any { it.isSynced },
                source = LyricsSource.ONLINE_LRCLIB,
                rawLrc = raw
            )
        }.getOrNull()
    }

    private fun saveCachedOnlineLyrics(context: Context, song: Song, raw: String) {
        runCatching {
            val file = File(cacheDir(context), "${buildOnlineCacheKey(song)}.lrc")
            file.writeText(raw, Charsets.UTF_8)
        }
    }

    private fun deleteCachedOnlineLyrics(context: Context, song: Song) {
        runCatching {
            File(cacheDir(context), "${buildOnlineCacheKey(song)}.lrc").delete()
        }
    }

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(urlString).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            conn.connectTimeout = 6500
            conn.readTimeout = 7500
            conn.instanceFollowRedirects = true
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                conn.inputStream.bufferedReader().readText()
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "LRCLIB request failed: ${e.message}")
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun enc(value: String): String {
        return try {
            URLEncoder.encode(value, "UTF-8").replace("+", "%20")
        } catch (_: Exception) {
            value.replace(" ", "%20")
        }
    }

    private fun parseJsonObjectToCandidate(item: JSONObject): LrclibSearchResult? {
        val trackName = item.optString("trackName", "").trim()
        val synced = item.optString("syncedLyrics", "").trim()
        val plain = item.optString("plainLyrics", "").trim()
        val hasSyn = synced.isNotBlank() && synced != "null"
        val hasPla = plain.isNotBlank() && plain != "null"
        if (trackName.isBlank() || (!hasSyn && !hasPla)) return null
        return LrclibSearchResult(
            id = item.optLong("id", 0L),
            trackName = trackName,
            artistName = item.optString("artistName", "").trim(),
            albumName = item.optString("albumName", "").trim(),
            durationSeconds = item.optDouble("duration", 0.0).takeIf { it.isFinite() && it > 0.0 }?.roundToInt() ?: 0,
            syncedLyrics = synced.takeIf { hasSyn },
            plainLyrics = plain.takeIf { hasPla }
        )
    }

    /**
     * Queries LRCLIB search API with a custom user query and returns candidate results,
     * optionally ranked closer to [referenceSong]'s duration and synced preference.
     */
    suspend fun searchOnlineLyrics(
        query: String,
        context: Context? = null,
        referenceSong: Song? = null
    ): List<LrclibSearchResult> = withContext(Dispatchers.IO) {
        if (context != null && NetworkUsageManager.checkNetworkAllowed(context) is NetworkAccessDecision.Blocked) {
            return@withContext emptyList()
        }
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()
        val searchUrl = "https://lrclib.net/api/search?q=${enc(cleanQuery)}"
        val body = httpGet(searchUrl) ?: return@withContext emptyList()
        runCatching {
            val arr = JSONArray(body)
            val list = mutableListOf<LrclibSearchResult>()
            for (i in 0 until arr.length().coerceAtMost(25)) {
                val item = arr.optJSONObject(i) ?: continue
                val candidate = parseJsonObjectToCandidate(item)
                if (candidate != null) {
                    list.add(candidate)
                }
            }
            if (referenceSong != null) {
                list.sortedWith(
                    compareByDescending<LrclibSearchResult> { scoreCandidate(it, referenceSong) > 0.0 }
                        .thenByDescending { it.hasSynced }
                        .thenBy { cand ->
                            if (referenceSong.durationSeconds > 5 && cand.durationSeconds > 5) {
                                abs(referenceSong.durationSeconds - cand.durationSeconds)
                            } else {
                                Int.MAX_VALUE
                            }
                        }
                )
            } else {
                list.sortedByDescending { it.hasSynced }
            }
        }.getOrElse { emptyList() }
    }

    /**
     * Saves a manually selected online search result as custom/cached lyrics for [song].
     */
    fun applyOnlineSearchResult(context: Context, song: Song, result: LrclibSearchResult): SongLyrics? {
        val raw = result.rawLrc
        if (raw.isBlank()) return null
        saveCachedOnlineLyrics(context, song, raw)
        return saveCustomLyrics(context, song, raw)
    }

    /**
     * Fetches synchronized or plain lyrics from LRCLIB with strict title & duration validation.
     */
    suspend fun fetchOnlineLyrics(context: Context, song: Song): SongLyrics? = withContext(Dispatchers.IO) {
        if (NetworkUsageManager.checkNetworkAllowed(context) is NetworkAccessDecision.Blocked) {
            return@withContext null
        }
        val (cleanTitle, cleanArtist) = resolveEffectiveQueryParts(song)
        if (cleanTitle.isBlank()) return@withContext null

        val candidates = mutableListOf<LrclibSearchResult>()

        // 1. Direct match via /api/get when artist is known
        if (cleanArtist.isNotBlank()) {
            val getUrl = buildString {
                append("https://lrclib.net/api/get?track_name=").append(enc(cleanTitle))
                append("&artist_name=").append(enc(cleanArtist))
                if (song.durationSeconds > 5) {
                    append("&duration=").append(song.durationSeconds)
                }
            }
            val body = httpGet(getUrl)
            if (!body.isNullOrBlank()) {
                runCatching {
                    val obj = JSONObject(body)
                    val cand = parseJsonObjectToCandidate(obj)
                    if (cand != null) candidates.add(cand)
                }
            }
        }

        // 2. Targeted search via /api/search?track_name=... (prevents matching solely by artist name!)
        val targetedSearchUrl = buildString {
            append("https://lrclib.net/api/search?track_name=").append(enc(cleanTitle))
            if (cleanArtist.isNotBlank()) {
                append("&artist_name=").append(enc(cleanArtist))
            }
        }
        val targetedBody = httpGet(targetedSearchUrl)
        if (!targetedBody.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(targetedBody)
                for (i in 0 until arr.length().coerceAtMost(15)) {
                    val item = arr.optJSONObject(i) ?: continue
                    val cand = parseJsonObjectToCandidate(item)
                    if (cand != null) candidates.add(cand)
                }
            }
        }

        // 3. Fallback general search only if targeted query had no valid candidates
        if (candidates.none { scoreCandidate(it, song) > 0.0 }) {
            val query = if (cleanArtist.isNotBlank()) "$cleanTitle $cleanArtist" else cleanTitle
            val searchUrl = "https://lrclib.net/api/search?q=${enc(query)}"
            val searchBody = httpGet(searchUrl)
            if (!searchBody.isNullOrBlank()) {
                runCatching {
                    val arr = JSONArray(searchBody)
                    for (i in 0 until arr.length().coerceAtMost(15)) {
                        val item = arr.optJSONObject(i) ?: continue
                        val cand = parseJsonObjectToCandidate(item)
                        if (cand != null) candidates.add(cand)
                    }
                }
            }
        }

        if (candidates.isEmpty()) return@withContext null

        // 4. Score candidates with strict title, artist, and duration validation
        val bestPair = candidates
            .distinctBy { "${it.id}|${it.trackName}|${it.artistName}|${it.durationSeconds}" }
            .map { cand -> cand to scoreCandidate(cand, song) }
            .filter { it.second > 0.0 }
            .maxByOrNull { it.second }

        val bestCandidate = bestPair?.first ?: return@withContext null
        val bestRaw = bestCandidate.rawLrc
        if (bestRaw.isBlank()) return@withContext null

        val parsed = parseLrc(bestRaw)
        if (parsed.isEmpty()) return@withContext null

        saveCachedOnlineLyrics(context, song, bestRaw)
        SongLyrics(
            songKey = buildSongKey(song),
            lines = parsed,
            isSynced = parsed.any { it.isSynced },
            source = LyricsSource.ONLINE_LRCLIB,
            rawLrc = bestRaw
        )
    }

    /**
     * Resolves lyrics for [song] in priority order:
     * User Custom -> Local `.lrc` sidecar -> Offline Cache -> Online LRCLIB (if allowed).
     */
    suspend fun resolveLyrics(
        context: Context,
        song: Song,
        forceOnlineRefresh: Boolean = false
    ): SongLyrics? = withContext(Dispatchers.IO) {
        if (!forceOnlineRefresh) {
            loadCustomLyrics(context, song)?.let { return@withContext it }
            loadSidecarLrcFile(song)?.let { return@withContext it }
            loadCachedOnlineLyrics(context, song)?.let { return@withContext it }
        } else {
            deleteCachedOnlineLyrics(context, song)
        }
        fetchOnlineLyrics(context, song)
    }
}
