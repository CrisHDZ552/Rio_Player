package com.example.rio_player.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.rio_player.player.SongFileManager
import com.example.rio_player.ui.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.min

@Immutable
data class SongMetadataOverride(
    val songId: String,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val customCoverPath: String? = null
)

/**
 * In-memory LRU bitmap cache for custom user-assigned song covers.
 */
object SongCoverImageCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun get(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        return cache.get(path)
    }

    fun invalidate(path: String?) {
        if (!path.isNullOrBlank()) cache.remove(path)
    }

    suspend fun load(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        cache.get(path)?.let { return it }
        return withContext(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists() || !file.isFile) return@withContext null
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 512) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = BitmapFactory.decodeFile(path, opts) ?: return@withContext null
                val img = bmp.asImageBitmap()
                cache.put(path, img)
                img
            }.getOrNull()
        }
    }
}

/**
 * Persistent local metadata & cover override store for Rio Player.
 * Guarantees instant, permanent title/artist/album/cover edits even on Android 11+ Scoped Storage,
 * while also attempting best-effort MediaStore updates for owned local files.
 */
object SongMetadataOverrideStore {

    private const val STORE_FILE = "rio_song_metadata_overrides.json"
    private const val COVERS_DIR = "rio_song_covers"

    private val lock = Any()
    @Volatile
    private var cachedOverrides: MutableMap<String, SongMetadataOverride>? = null

    private fun storeFile(context: Context): File =
        File(context.applicationContext.filesDir, STORE_FILE)

    private fun coversDir(context: Context): File =
        File(context.applicationContext.filesDir, COVERS_DIR).apply { if (!exists()) mkdirs() }

    private fun ensureLoadedLocked(context: Context): MutableMap<String, SongMetadataOverride> {
        cachedOverrides?.let { return it }
        val loaded = loadMapFromFile(storeFile(context))
        cachedOverrides = loaded
        return loaded
    }

    private fun escapeField(value: String?): String {
        if (value.isNullOrEmpty()) return ""
        return value
            .replace("\\", "\\\\")
            .replace("\t", "\\t")
            .replace("\n", "\\n")
            .replace("\r", "")
    }

    private fun unescapeField(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                when (raw[i + 1]) {
                    't' -> sb.append('\t')
                    'n' -> sb.append('\n')
                    '\\' -> sb.append('\\')
                    else -> sb.append(raw[i + 1])
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    internal fun loadMapFromFile(file: File): MutableMap<String, SongMetadataOverride> {
        val map = LinkedHashMap<String, SongMetadataOverride>()
        if (!file.exists() || !file.isFile) return map
        runCatching {
            val text = file.readText(Charsets.UTF_8)
            if (text.trimStart().startsWith("{")) {
                val root = JSONObject(text)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val songId = keys.next()
                    val obj = root.optJSONObject(songId) ?: continue
                    map[songId] = SongMetadataOverride(
                        songId = songId,
                        title = obj.optString("title").takeIf { it.isNotBlank() },
                        artist = obj.optString("artist").takeIf { it.isNotBlank() },
                        album = obj.optString("album").takeIf { it.isNotBlank() },
                        customCoverPath = obj.optString("cover").takeIf { it.isNotBlank() }
                    )
                }
                return@runCatching
            }
            text.lineSequence().forEach { line ->
                if (line.isBlank()) return@forEach
                val parts = line.split('\t')
                if (parts.size < 5) return@forEach
                val songId = unescapeField(parts[0])
                if (songId.isBlank()) return@forEach
                map[songId] = SongMetadataOverride(
                    songId = songId,
                    title = unescapeField(parts[1]).takeIf { it.isNotBlank() },
                    artist = unescapeField(parts[2]).takeIf { it.isNotBlank() },
                    album = unescapeField(parts[3]).takeIf { it.isNotBlank() },
                    customCoverPath = unescapeField(parts[4]).takeIf { it.isNotBlank() }
                )
            }
        }
        return map
    }

    internal fun saveMapToFile(file: File, map: Map<String, SongMetadataOverride>) {
        runCatching {
            val sb = StringBuilder()
            for ((songId, ov) in map) {
                if (ov.title.isNullOrBlank() && ov.artist.isNullOrBlank() && ov.album.isNullOrBlank() && ov.customCoverPath.isNullOrBlank()) {
                    continue
                }
                sb.append(escapeField(songId)).append('\t')
                    .append(escapeField(ov.title)).append('\t')
                    .append(escapeField(ov.artist)).append('\t')
                    .append(escapeField(ov.album)).append('\t')
                    .append(escapeField(ov.customCoverPath)).append('\n')
            }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(sb.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(sb.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    fun getOverride(context: Context, songId: String): SongMetadataOverride? {
        synchronized(lock) {
            return ensureLoadedLocked(context)[songId]
        }
    }

    fun applyOverrideToSong(song: Song, override: SongMetadataOverride?): Song {
        if (override == null) return song
        val validCover = override.customCoverPath?.takeIf { File(it).exists() }
        return song.copy(
            title = override.title?.takeIf { it.isNotBlank() } ?: song.title,
            artist = override.artist?.takeIf { it.isNotBlank() } ?: song.artist,
            album = override.album?.takeIf { it.isNotBlank() } ?: song.album,
            customCoverPath = validCover ?: song.customCoverPath
        )
    }

    fun applyOverrides(context: Context, songs: List<Song>): List<Song> {
        val snapshot = synchronized(lock) { ensureLoadedLocked(context).toMap() }
        if (snapshot.isEmpty()) return songs
        return songs.map { song -> applyOverrideToSong(song, snapshot[song.id]) }
    }

    fun saveOverride(
        context: Context,
        song: Song,
        title: String,
        artist: String,
        album: String,
        customCoverPath: String?
    ): Song {
        val cleanTitle = title.trim().ifBlank { song.title }
        val cleanArtist = artist.trim().ifBlank { "Artista desconocido" }
        val cleanAlbum = album.trim().ifBlank { "Álbum desconocido" }
        val cleanCover = customCoverPath?.trim()?.takeIf { it.isNotBlank() && File(it).exists() }

        val ov = SongMetadataOverride(
            songId = song.id,
            title = cleanTitle,
            artist = cleanArtist,
            album = cleanAlbum,
            customCoverPath = cleanCover
        )
        synchronized(lock) {
            val map = ensureLoadedLocked(context)
            map[song.id] = ov
            saveMapToFile(storeFile(context), map)
        }

        // Best-effort MediaStore metadata update for local files owned by this app or editable by OS
        tryUpdateMediaStoreMetadata(context, song, cleanTitle, cleanArtist, cleanAlbum)

        return song.copy(
            title = cleanTitle,
            artist = cleanArtist,
            album = cleanAlbum,
            customCoverPath = cleanCover
        )
    }

    fun clearOverride(context: Context, songId: String) {
        synchronized(lock) {
            val map = ensureLoadedLocked(context)
            val removed = map.remove(songId)
            removed?.customCoverPath?.let { cover ->
                SongCoverImageCache.invalidate(cover)
                runCatching { File(cover).delete() }
            }
            saveMapToFile(storeFile(context), map)
        }
    }

    /**
     * Imports, center-crops square, and saves a 512x512 JPEG cover image for [songId].
     */
    suspend fun importCoverImageFromUri(
        context: Context,
        songId: String,
        sourceUri: Uri
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val rawBytes = resolver.openInputStream(sourceUri)?.use { it.readBytes() } ?: return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sample = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sample > 1024) sample *= 2
            val decoded = BitmapFactory.decodeByteArray(
                rawBytes, 0, rawBytes.size,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return@withContext null

            val size = min(decoded.width, decoded.height)
            val left = (decoded.width - size) / 2
            val top = (decoded.height - size) / 2
            val cropped = Bitmap.createBitmap(decoded, left, top, size, size)
            val scaled = if (size > 512) Bitmap.createScaledBitmap(cropped, 512, 512, true) else cropped

            val hash = sha256Short(songId)
            val destFile = File(coversDir(context), "cover_${hash}_${System.currentTimeMillis() % 100000}.jpg")
            // Clean previous cover files for this song
            coversDir(context).listFiles { f -> f.name.startsWith("cover_${hash}_") }?.forEach { old ->
                SongCoverImageCache.invalidate(old.absolutePath)
                old.delete()
            }
            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            if (scaled !== cropped) scaled.recycle()
            if (cropped !== decoded) cropped.recycle()
            decoded.recycle()

            SongCoverImageCache.invalidate(destFile.absolutePath)
            destFile.absolutePath
        }.getOrNull()
    }

    private fun tryUpdateMediaStoreMetadata(
        context: Context,
        song: Song,
        title: String,
        artist: String,
        album: String
    ) {
        runCatching {
            val mediaUri = SongFileManager.resolveMediaStoreUri(context, song) ?: return
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.TITLE, title)
                put(MediaStore.Audio.Media.ARTIST, artist)
                put(MediaStore.Audio.Media.ALBUM, album)
            }
            context.contentResolver.update(mediaUri, values, null, null)
        }
    }

    private fun sha256Short(input: String): String {
        return try {
            MessageDigest.getInstance("SHA-256")
                .digest(input.toByteArray(Charsets.UTF_8))
                .take(10)
                .joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            input.hashCode().toUInt().toString(16)
        }
    }
}
