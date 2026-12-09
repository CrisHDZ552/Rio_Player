package com.example.rio_player.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.rio_player.ui.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.Executors

@Immutable
data class OnlineSavedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val source: MusicCatalogSource,
    val onlineUrl: String,
    val previewStreamUrl: String? = null,
    val artworkUrl: String? = null,
    val durationSeconds: Int = 0,
    val genre: String? = null,
    val addedAtMs: Long = System.currentTimeMillis()
) {
    fun toDownloadableTrack(): DownloadableTrack {
        return DownloadableTrack(
            id = id,
            title = title,
            artist = artist,
            album = album,
            durationSeconds = durationSeconds,
            durationText = MusicCatalogDownloaderEngine.formatDuration(durationSeconds),
            source = source,
            streamOrPageUrl = previewStreamUrl?.takeIf { it.isNotBlank() } ?: onlineUrl,
            externalWebUrl = onlineUrl,
            artworkUrl = artworkUrl,
            genre = genre,
            formatLabel = when (source) {
                MusicCatalogSource.YOUTUBE -> "YOUTUBE"
                MusicCatalogSource.DEEZER -> "ONLINE"
                MusicCatalogSource.ITUNES -> "ONLINE"
                else -> "ONLINE"
            },
            canDownload = false
        )
    }

    fun toSong(): Song {
        val gradient = when (source) {
            MusicCatalogSource.YOUTUBE -> listOf(Color(0xFFFF0033), Color(0xFF9E001F))
            MusicCatalogSource.DEEZER -> listOf(Color(0xFFA238FF), Color(0xFF5B17B8))
            MusicCatalogSource.ITUNES -> listOf(Color(0xFFFA2D55), Color(0xFFB31237))
            MusicCatalogSource.AUDIUS -> listOf(Color(0xFFCC0FE0), Color(0xFF6A0DAD))
            MusicCatalogSource.OPENVERSE -> listOf(Color(0xFF00C853), Color(0xFF00695C))
            MusicCatalogSource.ARCHIVE -> listOf(Color(0xFF29B6F6), Color(0xFF0277BD))
            else -> listOf(Color(0xFF00B4DB), Color(0xFF0083B0))
        }
        return Song(
            id = id,
            title = title,
            artist = artist,
            album = album.ifBlank { source.badgeLabel },
            durationSeconds = durationSeconds,
            gradientColors = gradient,
            folderPath = "online://${source.name.lowercase()}",
            folderName = "Online • ${source.badgeLabel}",
            filePath = "",
            isOnline = true,
            onlineUrl = onlineUrl,
            streamUrl = previewStreamUrl?.takeIf { it.isNotBlank() },
            artworkUrl = artworkUrl,
            onlineSourceLabel = source.badgeLabel
        )
    }
}

/**
 * Lightweight, zero-jank persistent store for the user's special "Playlist Online"
 * holding tracks that cannot be downloaded locally (e.g. YouTube links, Deezer/iTunes catalog songs).
 *
 * All disk I/O runs exclusively on a single daemon background thread (`RioOnlinePlaylistIO`).
 */
class OnlinePlaylistStore(
    private val storageFile: File,
    private val asyncDiskWrite: Boolean = false
) {

    constructor(context: Context) : this(
        storageFile = File(context.applicationContext.filesDir, FILE_NAME),
        asyncDiskWrite = true
    )

    private val ioExecutor by lazy {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "RioOnlinePlaylistIO").apply { isDaemon = true }
        }
    }

    private val lock = Any()
    private val tracksMap = LinkedHashMap<String, OnlineSavedTrack>()

    private val _tracks = MutableStateFlow<List<OnlineSavedTrack>>(emptyList())
    val tracks: StateFlow<List<OnlineSavedTrack>> = _tracks.asStateFlow()

    init {
        if (asyncDiskWrite) {
            runCatching {
                ioExecutor.execute {
                    loadFromDisk()
                    publishLocked()
                }
            }.onFailure {
                loadFromDisk()
                publishLocked()
            }
        } else {
            loadFromDisk()
            publishLocked()
        }
    }

    private fun runOnWorker(block: () -> Unit) {
        if (asyncDiskWrite) {
            runCatching { ioExecutor.execute(block) }.onFailure { block() }
        } else {
            block()
        }
    }

    fun isSaved(trackId: String): Boolean {
        return _tracks.value.any { it.id == trackId }
    }

    fun getTrack(trackId: String): OnlineSavedTrack? {
        return _tracks.value.firstOrNull { it.id == trackId }
    }

    fun pruneUnreferencedTracks(referencedIds: Set<String>) {
        runOnWorker {
            val serialized = synchronized(lock) {
                val iterator = tracksMap.keys.iterator()
                var changed = false
                while (iterator.hasNext()) {
                    val key = iterator.next()
                    if (!referencedIds.contains(key)) {
                        iterator.remove()
                        changed = true
                    }
                }
                if (!changed) return@runOnWorker
                publishLocked()
                serializeLocked()
            }
            writeAtomically(serialized)
        }
    }

    fun saveTrack(track: OnlineSavedTrack) {
        if (track.id.isBlank() || track.title.isBlank()) return
        runOnWorker {
            val serialized = synchronized(lock) {
                // Keep newest additions at the top
                tracksMap.remove(track.id)
                tracksMap[track.id] = track
                while (tracksMap.size > MAX_SAVED_TRACKS) {
                    val oldestKey = tracksMap.keys.firstOrNull() ?: break
                    tracksMap.remove(oldestKey)
                }
                publishLocked()
                serializeLocked()
            }
            writeAtomically(serialized)
        }
    }

    fun saveFromDownloadableTrack(track: DownloadableTrack, nowMs: Long = System.currentTimeMillis()) {
        val onlineEntry = OnlineSavedTrack(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            source = track.source,
            onlineUrl = track.externalWebUrl?.takeIf { it.isNotBlank() } ?: track.streamOrPageUrl,
            previewStreamUrl = if (track.source == MusicCatalogSource.YOUTUBE) null else track.streamOrPageUrl.takeIf { it.startsWith("http") },
            artworkUrl = track.artworkUrl,
            durationSeconds = track.durationSeconds,
            genre = track.genre,
            addedAtMs = nowMs
        )
        saveTrack(onlineEntry)
    }

    fun removeTrack(trackId: String) {
        runOnWorker {
            val serialized = synchronized(lock) {
                if (tracksMap.remove(trackId) == null) return@runOnWorker
                publishLocked()
                serializeLocked()
            }
            writeAtomically(serialized)
        }
    }

    fun clearAll() {
        runOnWorker {
            val serialized = synchronized(lock) {
                tracksMap.clear()
                publishLocked()
                serializeLocked()
            }
            writeAtomically(serialized)
        }
    }

    private fun publishLocked() {
        _tracks.value = tracksMap.values.toList().reversed()
    }

    private fun escape(raw: String): String {
        return raw.replace("\\", "\\\\").replace("\t", " ").replace("\n", " ").replace("\r", " ")
    }

    private fun unescape(raw: String): String {
        return raw.replace("\\\\", "\\")
    }

    private fun serializeLocked(): String {
        val sb = StringBuilder(512)
        sb.append("V\t").append(SCHEMA_VERSION).append('\n')
        for (item in tracksMap.values) {
            sb.append("O\t")
                .append(escape(item.id)).append('\t')
                .append(escape(item.title)).append('\t')
                .append(escape(item.artist)).append('\t')
                .append(escape(item.album)).append('\t')
                .append(item.source.name).append('\t')
                .append(escape(item.onlineUrl)).append('\t')
                .append(escape(item.previewStreamUrl.orEmpty())).append('\t')
                .append(escape(item.artworkUrl.orEmpty())).append('\t')
                .append(item.durationSeconds).append('\t')
                .append(escape(item.genre.orEmpty())).append('\t')
                .append(item.addedAtMs).append('\n')
        }
        return sb.toString()
    }

    private fun loadFromDisk() {
        try {
            if (!storageFile.exists()) return
            val lines = storageFile.readLines(Charsets.UTF_8)
            synchronized(lock) {
                for (line in lines) {
                    if (!line.startsWith("O\t")) continue
                    val p = line.split('\t')
                    if (p.size < 12) continue
                    val id = unescape(p[1]).trim()
                    val title = unescape(p[2]).trim()
                    val artist = unescape(p[3]).trim()
                    val album = unescape(p[4]).trim()
                    val source = MusicCatalogSource.entries.find { it.name == p[5] } ?: MusicCatalogSource.YOUTUBE
                    val onlineUrl = unescape(p[6]).trim()
                    val previewUrl = unescape(p[7]).trim().takeIf { it.isNotBlank() }
                    val artworkUrl = unescape(p[8]).trim().takeIf { it.isNotBlank() }
                    val durationSec = p[9].toIntOrNull() ?: 0
                    val genre = unescape(p[10]).trim().takeIf { it.isNotBlank() }
                    val addedAt = p[11].toLongOrNull() ?: System.currentTimeMillis()
                    if (id.isNotBlank() && title.isNotBlank() && onlineUrl.isNotBlank()) {
                        tracksMap[id] = OnlineSavedTrack(
                            id = id,
                            title = title,
                            artist = artist.ifBlank { "Artista" },
                            album = album,
                            source = source,
                            onlineUrl = onlineUrl,
                            previewStreamUrl = previewUrl,
                            artworkUrl = artworkUrl,
                            durationSeconds = durationSec,
                            genre = genre,
                            addedAtMs = addedAt
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Non-fatal recovery
        }
    }

    private fun writeAtomically(data: String) {
        try {
            storageFile.parentFile?.mkdirs()
            val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tmp.writeText(data, Charsets.UTF_8)
            if (!tmp.renameTo(storageFile)) {
                storageFile.writeText(data, Charsets.UTF_8)
                tmp.delete()
            }
        } catch (_: Exception) {
            // Never stall or crash UI
        }
    }

    companion object {
        private const val FILE_NAME = "rio_online_playlist_v1.tsv"
        private const val SCHEMA_VERSION = 1
        private const val MAX_SAVED_TRACKS = 300

        @Volatile
        private var instance: OnlinePlaylistStore? = null

        fun getInstance(context: Context): OnlinePlaylistStore {
            return instance ?: synchronized(this) {
                instance ?: OnlinePlaylistStore(context.applicationContext).also { instance = it }
            }
        }
    }
}
