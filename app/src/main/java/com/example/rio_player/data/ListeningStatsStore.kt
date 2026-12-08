package com.example.rio_player.data

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.rio_player.ui.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.Executors

@Immutable
data class SongListeningEntry(
    val songId: String,
    val title: String,
    val artist: String,
    val album: String,
    val folderName: String,
    val filePath: String,
    val durationSeconds: Int,
    val totalListenMs: Long,
    val playCount: Int,
    val lastPlayedAtMs: Long
)

@Immutable
data class YearListeningSummary(
    val year: Int,
    val totalListenMs: Long,
    val totalPlays: Int,
    val uniqueSongsCount: Int,
    val topSongs: List<SongListeningEntry>,
    val monthlyListenMs: LongArray, // 12 entries: index 0 = Jan .. 11 = Dec
    val topArtistName: String?,
    val topArtistListenMs: Long
) {
    val peakMonthIndex: Int
        get() {
            var bestIdx = -1
            var bestMs = 0L
            for (i in monthlyListenMs.indices) {
                if (monthlyListenMs[i] > bestMs) {
                    bestMs = monthlyListenMs[i]
                    bestIdx = i
                }
            }
            return bestIdx
        }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is YearListeningSummary) return false
        return year == other.year &&
            totalListenMs == other.totalListenMs &&
            totalPlays == other.totalPlays &&
            uniqueSongsCount == other.uniqueSongsCount &&
            topSongs == other.topSongs &&
            monthlyListenMs.contentEquals(other.monthlyListenMs) &&
            topArtistName == other.topArtistName &&
            topArtistListenMs == other.topArtistListenMs
    }

    override fun hashCode(): Int {
        var result = year
        result = 31 * result + totalListenMs.hashCode()
        result = 31 * result + totalPlays
        result = 31 * result + uniqueSongsCount
        result = 31 * result + topSongs.hashCode()
        result = 31 * result + monthlyListenMs.contentHashCode()
        result = 31 * result + (topArtistName?.hashCode() ?: 0)
        result = 31 * result + topArtistListenMs.hashCode()
        return result
    }
}

@Immutable
data class ListeningStatsSnapshot(
    val version: Long = 0L,
    val allTimeTotalListenMs: Long = 0L,
    val allTimeTotalPlays: Int = 0,
    val allTimeTopSongs: List<SongListeningEntry> = emptyList(),
    val availableYears: List<Int> = emptyList(),
    val yearSummaries: Map<Int, YearListeningSummary> = emptyMap(),
    val calendarDecemberListenMs: Map<Int, Long> = emptyMap()
)

/**
 * Persistent local listening statistics engine stored privately in app data (`filesDir`).
 *
 * Accumulates real listening time per song, per calendar year, and per month so users can view:
 * - Total accumulated music listening time (all-time and per year)
 * - Ranked Top Songs by real listening time
 * - End-of-year / Year-in-Review ("Resumen del Año") with monthly activity, #1 song, and top artist.
 *
 * Uses atomic temp-file replacement so listening history cannot be corrupted by unexpected exits.
 */
class ListeningStatsStore(
    private val storageFile: File,
    private val asyncDiskWrite: Boolean = false
) {

    constructor(context: Context) : this(
        storageFile = File(context.applicationContext.filesDir, STATS_FILE_NAME),
        asyncDiskWrite = true
    )

    private val diskExecutor by lazy {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "RioListeningStatsIO").apply { isDaemon = true }
        }
    }

    private class MutableSongRecord(
        var songId: String,
        var title: String,
        var artist: String,
        var album: String,
        var folderName: String,
        var filePath: String,
        var durationSeconds: Int,
        var totalListenMs: Long,
        var playCount: Int,
        var lastPlayedAtMs: Long
    ) {
        fun toEntry(): SongListeningEntry = SongListeningEntry(
            songId = songId,
            title = title,
            artist = artist,
            album = album,
            folderName = folderName,
            filePath = filePath,
            durationSeconds = durationSeconds,
            totalListenMs = totalListenMs,
            playCount = playCount,
            lastPlayedAtMs = lastPlayedAtMs
        )
    }

    private class MutableYearBucket(
        val year: Int,
        val songs: MutableMap<String, MutableSongRecord> = LinkedHashMap(),
        val monthlyListenMs: LongArray = LongArray(12)
    )

    private val lock = Any()
    private val allTimeSongs = LinkedHashMap<String, MutableSongRecord>()
    private val yearsMap = LinkedHashMap<Int, MutableYearBucket>()
    private val calendarDecemberMap = LinkedHashMap<Int, Long>()
    private var snapshotVersion: Long = 0L
    private var snapshotDirty: Boolean = false
    private var dirtySinceLastSave: Boolean = false
    private var lastDiskSaveAtMs: Long = 0L

    private val _snapshot = MutableStateFlow(ListeningStatsSnapshot())
    val snapshot: StateFlow<ListeningStatsSnapshot> = _snapshot.asStateFlow()

    init {
        if (asyncDiskWrite) {
            try {
                diskExecutor.execute {
                    loadFromDisk()
                    synchronized(lock) {
                        publishSnapshotLocked()
                    }
                }
            } catch (_: Exception) {
                loadFromDisk()
                publishSnapshotLocked()
            }
        } else {
            loadFromDisk()
            publishSnapshotLocked()
        }
    }

    private fun runOnStatsWorker(block: () -> Unit) {
        if (asyncDiskWrite) {
            try {
                diskExecutor.execute(block)
            } catch (_: Exception) {
                block()
            }
        } else {
            block()
        }
    }

    /** Ensures the published StateFlow snapshot reflects all latest accumulated listening deltas. */
    fun ensureSnapshotFresh() {
        runOnStatsWorker {
            synchronized(lock) {
                if (snapshotDirty) {
                    publishSnapshotLocked()
                }
            }
        }
    }

    /** Reloads listening statistics from disk after an external restore (e.g. Google Drive backup). */
    fun reloadFromDisk() {
        runOnStatsWorker {
            synchronized(lock) {
                allTimeSongs.clear()
                yearsMap.clear()
                calendarDecemberMap.clear()
            }
            loadFromDisk()
            synchronized(lock) {
                publishSnapshotLocked()
            }
        }
    }

    /**
     * Records a chunk of real elapsed listening time (`deltaMs`) for [song].
     *
     * @param incrementPlayCount true once a listening session passes the minimum play threshold.
     * @param forcePersist immediately flush to disk (used on pause, track change, or stop).
     */
    fun recordListeningDelta(
        song: Song,
        deltaMs: Long,
        incrementPlayCount: Boolean = false,
        nowWallMs: Long = System.currentTimeMillis(),
        forcePersist: Boolean = false
    ) {
        if (song.id.isBlank() || song.id == "default") return
        val clampedDelta = deltaMs.coerceIn(0L, MAX_SINGLE_DELTA_MS)
        if (clampedDelta <= 0L && !incrementPlayCount) return

        runOnStatsWorker {
            val cal = Calendar.getInstance().apply { timeInMillis = nowWallMs }
            val calendarYear = cal.get(Calendar.YEAR)
            val year = getEffectiveWrappedYear(cal)
            val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)

            var jsonToPersist: String? = null

            synchronized(lock) {
                updateSongRecord(
                    map = allTimeSongs,
                    song = song,
                    deltaMs = clampedDelta,
                    incrementPlayCount = incrementPlayCount,
                    nowWallMs = nowWallMs
                )

                val yearBucket = yearsMap.getOrPut(year) { MutableYearBucket(year) }
                updateSongRecord(
                    map = yearBucket.songs,
                    song = song,
                    deltaMs = clampedDelta,
                    incrementPlayCount = incrementPlayCount,
                    nowWallMs = nowWallMs
                )
                yearBucket.monthlyListenMs[monthIdx] = (yearBucket.monthlyListenMs[monthIdx] + clampedDelta).coerceAtLeast(0L)
                if (monthIdx == Calendar.DECEMBER) {
                    calendarDecemberMap[calendarYear] = ((calendarDecemberMap[calendarYear] ?: 0L) + clampedDelta).coerceAtLeast(0L)
                }

                dirtySinceLastSave = true
                if (!asyncDiskWrite || _snapshot.subscriptionCount.value > 0) {
                    publishSnapshotLocked()
                } else {
                    snapshotDirty = true
                }

                if (forcePersist || (nowWallMs - lastDiskSaveAtMs >= AUTO_SAVE_INTERVAL_MS)) {
                    jsonToPersist = serializeLocked()
                    dirtySinceLastSave = false
                    lastDiskSaveAtMs = nowWallMs
                }
            }

            if (jsonToPersist != null) {
                writeJsonAtomicallySync(jsonToPersist!!)
            }
        }
    }

    /** Flushes any pending in-memory stats to private app storage immediately. */
    fun flushToDisk() {
        runOnStatsWorker {
            val jsonToPersist = synchronized(lock) {
                if (!dirtySinceLastSave) return@runOnStatsWorker
                dirtySinceLastSave = false
                lastDiskSaveAtMs = System.currentTimeMillis()
                serializeLocked()
            }
            writeJsonAtomicallySync(jsonToPersist)
        }
    }

    /** Updates stored title / path / songId cleanly when a user renames a song file. */
    fun updateSongMetadataOnRename(
        oldSongId: String,
        newSongId: String?,
        newTitle: String,
        newFilePath: String?
    ) {
        if (oldSongId.isBlank()) return
        val resolvedNewId = newSongId?.takeIf { it.isNotBlank() } ?: oldSongId
        runOnStatsWorker {
            val jsonToPersist = synchronized(lock) {
                var changed = false
                if (migrateRecordInMap(allTimeSongs, oldSongId, resolvedNewId, newTitle, newFilePath)) {
                    changed = true
                }
                yearsMap.values.forEach { bucket ->
                    if (migrateRecordInMap(bucket.songs, oldSongId, resolvedNewId, newTitle, newFilePath)) {
                        changed = true
                    }
                }
                if (!changed) return@runOnStatsWorker
                dirtySinceLastSave = false
                lastDiskSaveAtMs = System.currentTimeMillis()
                publishSnapshotLocked()
                serializeLocked()
            }
            writeJsonAtomicallySync(jsonToPersist)
        }
    }

    /** Clears all accumulated listening statistics (optional user reset). */
    fun clearAllStats() {
        runOnStatsWorker {
            val jsonToPersist = synchronized(lock) {
                allTimeSongs.clear()
                yearsMap.clear()
                calendarDecemberMap.clear()
                dirtySinceLastSave = false
                lastDiskSaveAtMs = System.currentTimeMillis()
                publishSnapshotLocked()
                serializeLocked()
            }
            writeJsonAtomicallySync(jsonToPersist)
        }
    }

    private fun migrateRecordInMap(
        map: MutableMap<String, MutableSongRecord>,
        oldId: String,
        newId: String,
        newTitle: String,
        newFilePath: String?
    ): Boolean {
        val rec = map[oldId] ?: return false
        rec.title = newTitle.ifBlank { rec.title }
        if (!newFilePath.isNullOrBlank()) {
            rec.filePath = newFilePath
        }
        if (newId != oldId) {
            map.remove(oldId)
            val existing = map[newId]
            if (existing != null) {
                existing.totalListenMs += rec.totalListenMs
                existing.playCount += rec.playCount
                existing.lastPlayedAtMs = maxOf(existing.lastPlayedAtMs, rec.lastPlayedAtMs)
                existing.title = rec.title
                existing.filePath = rec.filePath
            } else {
                rec.songId = newId
                map[newId] = rec
            }
        }
        return true
    }

    private fun updateSongRecord(
        map: MutableMap<String, MutableSongRecord>,
        song: Song,
        deltaMs: Long,
        incrementPlayCount: Boolean,
        nowWallMs: Long
    ) {
        val existing = map[song.id]
        if (existing != null) {
            existing.totalListenMs += deltaMs
            if (incrementPlayCount) existing.playCount += 1
            existing.lastPlayedAtMs = nowWallMs
            if (song.title.isNotBlank()) existing.title = song.title
            if (song.artist.isNotBlank()) existing.artist = song.artist
            if (song.album.isNotBlank()) existing.album = song.album
            if (song.folderName.isNotBlank()) existing.folderName = song.folderName
            if (song.filePath.isNotBlank()) existing.filePath = song.filePath
            if (song.durationSeconds > 0) existing.durationSeconds = song.durationSeconds
        } else {
            map[song.id] = MutableSongRecord(
                songId = song.id,
                title = song.title.ifBlank { "Pista sin título" },
                artist = song.artist.ifBlank { "Artista desconocido" },
                album = song.album.ifBlank { "Álbum desconocido" },
                folderName = song.folderName.ifBlank { "Música" },
                filePath = song.filePath,
                durationSeconds = song.durationSeconds.coerceAtLeast(0),
                totalListenMs = deltaMs,
                playCount = if (incrementPlayCount) 1 else 0,
                lastPlayedAtMs = nowWallMs
            )
        }
    }

    private fun publishSnapshotLocked() {
        snapshotDirty = false
        snapshotVersion++
        val sortedAllTime = allTimeSongs.values
            .filter { it.totalListenMs > 0L || it.playCount > 0 }
            .map { it.toEntry() }
            .sortedWith(compareByDescending<SongListeningEntry> { it.totalListenMs }.thenByDescending { it.playCount })

        val allTimeMs = sortedAllTime.sumOf { it.totalListenMs }
        val allTimePlays = sortedAllTime.sumOf { it.playCount }

        val nowCal = Calendar.getInstance()
        val calendarYear = nowCal.get(Calendar.YEAR)
        val effectiveYear = getEffectiveWrappedYear(nowCal)
        val builtSummaries = LinkedHashMap<Int, YearListeningSummary>()

        val allYears = (yearsMap.keys + calendarYear + effectiveYear).distinct().sortedDescending()
        for (yr in allYears) {
            val bucket = yearsMap[yr]
            val yrSongs = bucket?.songs?.values
                ?.filter { it.totalListenMs > 0L || it.playCount > 0 }
                ?.map { it.toEntry() }
                ?.sortedWith(compareByDescending<SongListeningEntry> { it.totalListenMs }.thenByDescending { it.playCount })
                ?: emptyList()

            val yrTotalMs = yrSongs.sumOf { it.totalListenMs }
            val yrTotalPlays = yrSongs.sumOf { it.playCount }

            val artistTotals = LinkedHashMap<String, Long>()
            for (entry in yrSongs) {
                val effArtist = resolveDisplayArtist(entry)
                if (!effArtist.equals("Artista desconocido", ignoreCase = true)) {
                    artistTotals[effArtist] = (artistTotals[effArtist] ?: 0L) + entry.totalListenMs
                }
            }
            val topArtistPair = artistTotals.maxByOrNull { it.value }

            builtSummaries[yr] = YearListeningSummary(
                year = yr,
                totalListenMs = yrTotalMs,
                totalPlays = yrTotalPlays,
                uniqueSongsCount = yrSongs.size,
                topSongs = yrSongs,
                monthlyListenMs = bucket?.monthlyListenMs?.copyOf() ?: LongArray(12),
                topArtistName = topArtistPair?.key,
                topArtistListenMs = topArtistPair?.value ?: 0L
            )
        }

        _snapshot.value = ListeningStatsSnapshot(
            version = snapshotVersion,
            allTimeTotalListenMs = allTimeMs,
            allTimeTotalPlays = allTimePlays,
            allTimeTopSongs = sortedAllTime,
            availableYears = allYears,
            yearSummaries = builtSummaries,
            calendarDecemberListenMs = LinkedHashMap(calendarDecemberMap)
        )
    }

    private fun resolveDisplayArtist(entry: SongListeningEntry): String {
        val raw = entry.artist.trim()
        val lower = raw.lowercase(Locale.getDefault())
        if (raw.isNotBlank() && lower != "artista desconocido" && lower != "<unknown>" && lower != "unknown") {
            return raw
        }
        for (sep in TITLE_ARTIST_SEPARATORS) {
            val idx = entry.title.indexOf(sep)
            if (idx in 2..48) {
                val inferred = entry.title.substring(0, idx).trim()
                if (inferred.isNotBlank()) return inferred
            }
        }
        return "Artista desconocido"
    }

    private fun serializeLocked(): String {
        val sb = StringBuilder(2048)
        sb.append("{\"schemaVersion\":").append(SCHEMA_VERSION)
        sb.append(",\"updatedAtMs\":").append(System.currentTimeMillis())
        sb.append(",\"allTimeSongs\":[")
        var firstAll = true
        allTimeSongs.values.forEach { rec ->
            if (!firstAll) sb.append(',')
            firstAll = false
            appendRecordJson(sb, rec)
        }
        sb.append("],\"years\":{")
        var firstYear = true
        yearsMap.forEach { (year, bucket) ->
            if (!firstYear) sb.append(',')
            firstYear = false
            sb.append('"').append(year).append("\":{\"monthlyListenMs\":[")
            for (m in 0 until 12) {
                if (m > 0) sb.append(',')
                sb.append(bucket.monthlyListenMs[m])
            }
            sb.append("],\"songs\":[")
            var firstSong = true
            bucket.songs.values.forEach { rec ->
                if (!firstSong) sb.append(',')
                firstSong = false
                appendRecordJson(sb, rec)
            }
            sb.append("]}")
        }
        sb.append("},\"calendarDecemberListenMs\":{")
        var firstDec = true
        calendarDecemberMap.forEach { (yr, ms) ->
            if (!firstDec) sb.append(',')
            firstDec = false
            sb.append('"').append(yr).append("\":").append(ms)
        }
        sb.append("}}")
        return sb.toString()
    }

    private fun appendRecordJson(sb: StringBuilder, rec: MutableSongRecord) {
        sb.append("{\"songId\":"); appendJsonString(sb, rec.songId)
        sb.append(",\"title\":"); appendJsonString(sb, rec.title)
        sb.append(",\"artist\":"); appendJsonString(sb, rec.artist)
        sb.append(",\"album\":"); appendJsonString(sb, rec.album)
        sb.append(",\"folderName\":"); appendJsonString(sb, rec.folderName)
        sb.append(",\"filePath\":"); appendJsonString(sb, rec.filePath)
        sb.append(",\"durationSeconds\":").append(rec.durationSeconds)
        sb.append(",\"totalListenMs\":").append(rec.totalListenMs)
        sb.append(",\"playCount\":").append(rec.playCount)
        sb.append(",\"lastPlayedAtMs\":").append(rec.lastPlayedAtMs)
        sb.append('}')
    }

    private fun appendJsonString(sb: StringBuilder, text: String) {
        sb.append('"')
        for (ch in text) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }

    @Suppress("UNCHECKED_CAST")
    private fun mapToRecord(map: Map<String, Any?>): MutableSongRecord? {
        val songId = (map["songId"] as? String)?.trim().orEmpty()
        if (songId.isBlank()) return null
        return MutableSongRecord(
            songId = songId,
            title = (map["title"] as? String)?.ifBlank { "Pista sin título" } ?: "Pista sin título",
            artist = (map["artist"] as? String)?.ifBlank { "Artista desconocido" } ?: "Artista desconocido",
            album = (map["album"] as? String)?.ifBlank { "Álbum desconocido" } ?: "Álbum desconocido",
            folderName = (map["folderName"] as? String)?.ifBlank { "Música" } ?: "Música",
            filePath = (map["filePath"] as? String).orEmpty(),
            durationSeconds = ((map["durationSeconds"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            totalListenMs = ((map["totalListenMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            playCount = ((map["playCount"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            lastPlayedAtMs = ((map["lastPlayedAtMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun loadFromDisk() {
        if (!storageFile.exists()) return
        try {
            val raw = storageFile.readText(Charsets.UTF_8)
            if (raw.isBlank()) return
            val root = SimpleJsonParser(raw).parseValue() as? Map<String, Any?> ?: return

            synchronized(lock) {
                val allArr = root["allTimeSongs"] as? List<*>
                allArr?.forEach { item ->
                    val map = item as? Map<String, Any?> ?: return@forEach
                    val rec = mapToRecord(map) ?: return@forEach
                    val existing = allTimeSongs[rec.songId]
                    if (existing == null) {
                        allTimeSongs[rec.songId] = rec
                    } else {
                        existing.totalListenMs += rec.totalListenMs
                        existing.playCount += rec.playCount
                        existing.lastPlayedAtMs = maxOf(existing.lastPlayedAtMs, rec.lastPlayedAtMs)
                    }
                }

                val yearsObj = root["years"] as? Map<String, Any?>
                yearsObj?.forEach { (key, value) ->
                    val yearInt = key.toIntOrNull() ?: return@forEach
                    val bObj = value as? Map<String, Any?> ?: return@forEach
                    val bucket = yearsMap.getOrPut(yearInt) { MutableYearBucket(yearInt) }

                    val monthsArr = bObj["monthlyListenMs"] as? List<*>
                    if (monthsArr != null) {
                        for (m in 0 until minOf(12, monthsArr.size)) {
                            bucket.monthlyListenMs[m] += ((monthsArr[m] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        }
                    }

                    val yrSongsArr = bObj["songs"] as? List<*>
                    yrSongsArr?.forEach { item ->
                        val map = item as? Map<String, Any?> ?: return@forEach
                        val rec = mapToRecord(map) ?: return@forEach
                        val existing = bucket.songs[rec.songId]
                        if (existing == null) {
                            bucket.songs[rec.songId] = rec
                        } else {
                            existing.totalListenMs += rec.totalListenMs
                            existing.playCount += rec.playCount
                            existing.lastPlayedAtMs = maxOf(existing.lastPlayedAtMs, rec.lastPlayedAtMs)
                        }
                    }
                }

                val nowCal = Calendar.getInstance()
                val nowYear = nowCal.get(Calendar.YEAR)
                val nowMonth = nowCal.get(Calendar.MONTH)

                val calDecObj = root["calendarDecemberListenMs"] as? Map<String, Any?>
                if (calDecObj != null) {
                    calDecObj.forEach { (key, value) ->
                        val yrInt = key.toIntOrNull() ?: return@forEach
                        val ms = ((value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        if (ms <= 0L) return@forEach
                        val bucket = yearsMap[yrInt]
                        val targetYear = if (shouldAttributeDecemberToPriorYear(yrInt, bucket, nowYear, nowMonth)) {
                            dirtySinceLastSave = true
                            yrInt - 1
                        } else {
                            yrInt
                        }
                        calendarDecemberMap[targetYear] = (calendarDecemberMap[targetYear] ?: 0L) + ms
                    }
                } else {
                    // Legacy v1 files: seed real calendar December listening from existing year buckets.
                    // Plays from Dec 7..31 of year Y were stored in yearsMap[Y + 1].monthlyListenMs[DECEMBER],
                    // so attribute rollover buckets back to calendar year Y instead of Y + 1.
                    yearsMap.forEach { (yrInt, bucket) ->
                        val decMs = bucket.monthlyListenMs.getOrElse(Calendar.DECEMBER) { 0L }.coerceAtLeast(0L)
                        if (decMs > 0L) {
                            val targetYear = if (shouldAttributeDecemberToPriorYear(yrInt, bucket, nowYear, nowMonth)) {
                                yrInt - 1
                            } else {
                                yrInt
                            }
                            calendarDecemberMap[targetYear] = (calendarDecemberMap[targetYear] ?: 0L) + decMs
                        }
                    }
                    if (yearsMap.isNotEmpty()) {
                        dirtySinceLastSave = true
                    }
                }
            }
        } catch (e: Exception) {
            try { Log.w(TAG, "Failed loading listening stats from ${storageFile.absolutePath}", e) } catch (_: Throwable) {}
        }
    }

    /**
     * Determines whether a wrapped year bucket's December listening (from [wrappedYear]) actually
     * belongs to post-cutoff Dec 7..31 of calendar year `wrappedYear - 1`.
     */
    private fun shouldAttributeDecemberToPriorYear(
        wrappedYear: Int,
        bucket: MutableYearBucket?,
        nowYear: Int,
        nowMonth: Int
    ): Boolean {
        val helperCal = Calendar.getInstance()
        val songs = bucket?.songs?.values.orEmpty()
        val hasSongInWrappedYearOrLater = songs.any { rec ->
            rec.lastPlayedAtMs > 0L &&
                helperCal.apply { timeInMillis = rec.lastPlayedAtMs }.get(Calendar.YEAR) >= wrappedYear
        }
        val hasNoJanToNovListen = bucket == null || (0 until Calendar.DECEMBER).all { bucket.monthlyListenMs[it] <= 0L }
        val allSongsFromPriorYear = hasNoJanToNovListen &&
            songs.isNotEmpty() &&
            songs.all { rec ->
                rec.lastPlayedAtMs > 0L &&
                    helperCal.apply { timeInMillis = rec.lastPlayedAtMs }.get(Calendar.YEAR) == wrappedYear - 1
            }

        if (allSongsFromPriorYear) return true
        if (wrappedYear == nowYear && nowMonth < Calendar.DECEMBER) return true
        if (wrappedYear > nowYear && !hasSongInWrappedYearOrLater) return true
        return false
    }

    /** Lightweight zero-dependency RFC-8259 JSON parser (works identically on Android & JVM unit tests). */
    private class SimpleJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            pos++ // '{'
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                if (pos < src.length && src[pos] == ':') pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            val list = ArrayList<Any?>()
            pos++ // '['
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            val sb = StringBuilder()
            if (pos < src.length && src[pos] == '"') pos++
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> break
                    '\\' -> {
                        if (pos >= src.length) break
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 <= src.length) {
                                    val hex = src.substring(pos, pos + 4)
                                    val code = hex.toIntOrNull(16)
                                    if (code != null) sb.append(code.toChar())
                                    pos += 4
                                }
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): Number {
            val start = pos
            if (pos < src.length && src[pos] == '-') pos++
            while (pos < src.length && (src[pos].isDigit() || src[pos] == '.' || src[pos] == 'e' || src[pos] == 'E' || src[pos] == '+' || src[pos] == '-')) {
                pos++
            }
            val token = src.substring(start, pos)
            return token.toLongOrNull() ?: token.toDoubleOrNull() ?: 0L
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }

    private fun writeJsonAtomicallySync(json: String) {
        try {
            val parent = storageFile.parentFile
            if (parent != null && !parent.exists()) {
                parent.mkdirs()
            }
            val tmpFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tmpFile.writeText(json, Charsets.UTF_8)
            if (storageFile.exists()) {
                if (!tmpFile.renameTo(storageFile)) {
                    storageFile.writeText(json, Charsets.UTF_8)
                    tmpFile.delete()
                }
            } else {
                if (!tmpFile.renameTo(storageFile)) {
                    storageFile.writeText(json, Charsets.UTF_8)
                    tmpFile.delete()
                }
            }
        } catch (e: Exception) {
            try { Log.w(TAG, "Failed persisting listening stats", e) } catch (_: Throwable) {}
        }
    }

    companion object {
        private const val TAG = "ListeningStatsStore"
        private const val STATS_FILE_NAME = "rio_listening_stats_v1.json"
        private const val SCHEMA_VERSION = 1
        private const val AUTO_SAVE_INTERVAL_MS = 30_000L
        private const val MAX_SINGLE_DELTA_MS = 15_000L
        private val TITLE_ARTIST_SEPARATORS = listOf(" - ", " — ", " – ")

        /**
         * Cutoff day in December for Wrapped tracking.
         * Plays on or after December 7th count toward the NEXT year's Wrapped (e.g., 2027),
         * whereas plays before December 7th count toward the current year's Wrapped.
         */
        const val WRAPPED_CUTOFF_DAY = 7

        fun getEffectiveWrappedYear(cal: Calendar): Int {
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH)
            val day = cal.get(Calendar.DAY_OF_MONTH)
            return if (month == Calendar.DECEMBER && day >= WRAPPED_CUTOFF_DAY) {
                year + 1
            } else {
                year
            }
        }

        fun getEffectiveWrappedYear(nowWallMs: Long = System.currentTimeMillis()): Int {
            val cal = Calendar.getInstance().apply { timeInMillis = nowWallMs }
            return getEffectiveWrappedYear(cal)
        }

        /** Formats listening duration nicely in Spanish (e.g. "12 h 45 min", "38 min 14 s", "42 s"). */
        fun formatListenDuration(totalMs: Long): String {
            val totalSec = (totalMs / 1000L).coerceAtLeast(0L)
            val days = totalSec / 86_400L
            val hours = (totalSec % 86_400L) / 3_600L
            val mins = (totalSec % 3_600L) / 60L
            val secs = totalSec % 60L
            return when {
                days > 0L -> if (hours > 0L) "${days} d ${hours} h ${mins} min" else "${days} d ${mins} min"
                hours > 0L -> if (mins > 0L) "${hours} h ${mins} min" else "${hours} h"
                mins > 0L -> if (secs > 0L) "${mins} min ${secs} s" else "${mins} min"
                else -> "${secs} s"
            }
        }

        /** Compact listening time label for ranked song badges (e.g. "2 h 14 m", "18 min", "45 s"). */
        fun formatCompactDuration(totalMs: Long): String {
            val totalSec = (totalMs / 1000L).coerceAtLeast(0L)
            val hours = totalSec / 3_600L
            val mins = (totalSec % 3_600L) / 60L
            val secs = totalSec % 60L
            return when {
                hours > 0L -> if (mins > 0L) "${hours} h ${mins} m" else "${hours} h"
                mins > 0L -> if (secs > 0L && mins < 10L) "${mins} m ${secs} s" else "${mins} min"
                else -> "${secs} s"
            }
        }

        val MONTH_SHORT_NAMES = listOf(
            "Ene", "Feb", "Mar", "Abr", "May", "Jun",
            "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
        )

        val MONTH_FULL_NAMES = listOf(
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
        )
    }
}
