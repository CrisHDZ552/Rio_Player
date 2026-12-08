package com.example.rio_player.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import com.example.rio_player.ui.model.MusicFolder
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.model.sampleFolders
import java.io.File

class MusicRepository(private val context: Context) {

    fun scanLocalAudioFiles(): List<Song> {
        val songList = mutableListOf<Song>()
        val existingIds = HashSet<String>()
        val existingPaths = HashSet<String>()
        val existingTitlesLower = HashSet<String>()

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.IS_PENDING,
            MediaStore.Audio.Media.DATE_ADDED
        )

        // Query all user audio files without strict duration filtering so unindexed downloaded songs are never lost
        val selection: String? = null
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            val cursor = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )

            cursor?.use {
                val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataColumn = it.getColumnIndex(MediaStore.Audio.Media.DATA)
                val bucketColumn = it.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                val sizeColumn = it.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val pendingColumn = it.getColumnIndex(MediaStore.Audio.Media.IS_PENDING)
                val dateAddedColumn = it.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)

                while (it.moveToNext()) {
                    if (pendingColumn >= 0 && it.getInt(pendingColumn) != 0) continue
                    val fileSize = if (sizeColumn >= 0) it.getLong(sizeColumn) else -1L
                    if (fileSize in 0..4999) continue

                    val id = it.getLong(idColumn)
                    val contentUri: Uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

                    val title = it.getString(titleColumn) ?: "Desconocido"
                    val artist = it.getString(artistColumn) ?: "Artista desconocido"
                    val album = it.getString(albumColumn) ?: "Álbum desconocido"
                    val durationMs = it.getInt(durationColumn)

                    // Skip corrupted/HTML files masquerading as audio when MediaStore could not read duration
                    if (durationMs <= 0 && isCorruptedOrHtmlUri(contentUri)) continue

                    var durationSeconds = if (durationMs > 0) (durationMs / 1000).coerceAtLeast(1) else 0
                    if (durationSeconds <= 0) {
                        durationSeconds = extractDurationSeconds(contentUri) ?: 180
                    }

                    val filePath = if (dataColumn >= 0) it.getString(dataColumn) ?: "" else ""
                    val fileObj = if (filePath.isNotBlank()) File(filePath) else null

                    val bucketName = if (bucketColumn >= 0) it.getString(bucketColumn) else null
                    val folderName = bucketName?.takeIf { name -> name.isNotBlank() }
                        ?: fileObj?.parentFile?.name
                        ?: "Música"

                    val folderPath = fileObj?.parent ?: "/storage/emulated/0/$folderName"
                    val gradient = generateGradientFromId(id)

                    val dateAddedSec = if (dateAddedColumn >= 0) it.getLong(dateAddedColumn).coerceAtLeast(0L) else 0L
                    val resolvedTitle = if (title.isBlank() || title == "<unknown>") "Pista sin título" else title
                    val song = Song(
                        id = contentUri.toString(),
                        title = resolvedTitle,
                        artist = if (artist.isBlank() || artist == "<unknown>") "Artista desconocido" else artist,
                        album = if (album.isBlank() || album == "<unknown>") "Álbum desconocido" else album,
                        durationSeconds = durationSeconds,
                        gradientColors = gradient,
                        folderPath = folderPath,
                        folderName = folderName,
                        filePath = filePath,
                        dateAddedSeconds = dateAddedSec
                    )

                    if (existingIds.add(song.id)) {
                        if (filePath.isNotBlank()) existingPaths.add(filePath)
                        existingTitlesLower.add(resolvedTitle.lowercase())
                        songList.add(song)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Also scan physical files recursively in common user audio folders as direct fallback
        val targetDirs = listOfNotNull(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PODCASTS),
            File("/storage/emulated/0/Audio"),
            File("/storage/emulated/0/Telegram/Audio"),
            File("/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Audio")
        )

        for (dir in targetDirs) {
            try {
                if (dir.exists() && dir.isDirectory) {
                    dir.walkTopDown().maxDepth(3).forEach { file ->
                        if (!file.isFile) return@forEach
                        val name = file.name
                        val isAudio = name.endsWith(".mp3", ignoreCase = true) ||
                            name.endsWith(".m4a", ignoreCase = true) ||
                            name.endsWith(".wav", ignoreCase = true) ||
                            name.endsWith(".ogg", ignoreCase = true) ||
                            name.endsWith(".flac", ignoreCase = true) ||
                            name.endsWith(".aac", ignoreCase = true)
                        if (!isAudio || file.length() <= 5000L) return@forEach

                        val absPath = file.absolutePath
                        // O(1) duplicate checks BEFORE opening file streams or native MediaMetadataRetriever!
                        if (existingPaths.contains(absPath)) return@forEach
                        val titleName = file.nameWithoutExtension.replace("_", " ")
                        val titleLower = titleName.lowercase()
                        if (existingTitlesLower.contains(titleLower)) return@forEach

                        val fileUri = Uri.fromFile(file)
                        val fileUriStr = fileUri.toString()
                        if (existingIds.contains(fileUriStr)) return@forEach
                        if (isCorruptedOrHtmlUri(fileUri)) return@forEach

                        var durSec = 180
                        val mmr = android.media.MediaMetadataRetriever()
                        try {
                            mmr.setDataSource(absPath)
                            val durMsStr = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                            val parsedMs = durMsStr?.toLongOrNull() ?: 0L
                            if (parsedMs > 0) {
                                durSec = (parsedMs / 1000).toInt().coerceAtLeast(1)
                            }
                        } catch (_: Exception) {
                        } finally {
                            try {
                                mmr.release()
                            } catch (_: Exception) {}
                        }

                        val parentFolder = file.parentFile?.name ?: dir.name
                        val song = Song(
                            id = fileUriStr,
                            title = titleName,
                            artist = "Artista desconocido",
                            album = parentFolder,
                            durationSeconds = durSec,
                            gradientColors = generateGradientFromId(name.hashCode().toLong()),
                            folderPath = file.parent ?: "/storage/emulated/0/$parentFolder",
                            folderName = parentFolder,
                            filePath = absPath,
                            dateAddedSeconds = (file.lastModified() / 1000L).coerceAtLeast(0L)
                        )
                        if (existingIds.add(song.id)) {
                            existingPaths.add(absPath)
                            existingTitlesLower.add(titleLower)
                            songList.add(song)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Apply persistent user metadata & custom cover overrides
        val finalSongs = if (songList.isNotEmpty()) {
            SongMetadataOverrideStore.applyOverrides(context, songList)
        } else {
            com.example.rio_player.ui.model.sampleSongs
        }
        return finalSongs
    }

    fun getFoldersFromSongs(songs: List<Song>): List<MusicFolder> {
        if (songs.isEmpty()) return sampleFolders

        val folderGroupMap = songs.groupBy { it.folderName.ifBlank { "Música" } }
        val folderList = mutableListOf<MusicFolder>()

        for ((folderName, folderSongs) in folderGroupMap) {
            val samplePath = folderSongs.firstOrNull()?.folderPath?.ifBlank { "/storage/emulated/0/$folderName" }
                ?: "/storage/emulated/0/$folderName"
            val totalBytes = folderSongs.sumOf { (it.durationSeconds * 320000) / 8 }
            val sizeMb = (totalBytes / (1024 * 1024)).coerceAtLeast(1).toDouble()

            folderList.add(
                MusicFolder(
                    id = folderName.lowercase(),
                    name = folderName,
                    path = samplePath,
                    songCount = folderSongs.size,
                    sizeMb = sizeMb,
                    iconColor = generateColorFromFolder(folderName)
                )
            )
        }

        return folderList
    }

    private fun isCorruptedOrHtmlUri(uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buf = ByteArray(128)
                val read = input.read(buf)
                if (read <= 0) return true
                val header = String(buf, 0, read, Charsets.UTF_8).trimStart().lowercase()
                header.startsWith("<!doctype") ||
                    header.startsWith("<html") ||
                    header.startsWith("<head") ||
                    header.startsWith("<?xml") ||
                    header.startsWith("<body") ||
                    header.startsWith("{\"error")
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun extractDurationSeconds(uri: Uri): Int? {
        val mmr = android.media.MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, uri)
            val durMs = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (durMs > 0L) (durMs / 1000L).toInt().coerceAtLeast(1) else null
        } catch (_: Exception) {
            null
        } finally {
            try {
                mmr.release()
            } catch (_: Exception) {}
        }
    }

    private fun generateGradientFromId(id: Long): List<Color> {
        val index = (id.hashCode() % SONG_COLOR_PAIRS.size).let { if (it < 0) it + SONG_COLOR_PAIRS.size else it }
        return SONG_COLOR_PAIRS[index]
    }

    private fun generateColorFromFolder(folderName: String): Color {
        val index = (folderName.hashCode() % FOLDER_COLOR_PALETTE.size).let { if (it < 0) it + FOLDER_COLOR_PALETTE.size else it }
        return FOLDER_COLOR_PALETTE[index]
    }

    companion object {
        private val SONG_COLOR_PAIRS = listOf(
            listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0)),
            listOf(Color(0xFFFF416C), Color(0xFFFF4B2B)),
            listOf(Color(0xFF00B4DB), Color(0xFF0083B0)),
            listOf(Color(0xFFF7971E), Color(0xFFFFD200)),
            listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
            listOf(Color(0xFF833AB4), Color(0xFFFD1D1D)),
            listOf(Color(0xFF1A2980), Color(0xFF26D0CE))
        )

        private val FOLDER_COLOR_PALETTE = listOf(
            Color(0xFFFFB300),
            Color(0xFF00B0FF),
            Color(0xFF00E676),
            Color(0xFFFF5252),
            Color(0xFFE040FB),
            Color(0xFF00E5FF)
        )
    }
}
