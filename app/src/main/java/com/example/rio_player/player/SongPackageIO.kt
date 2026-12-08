package com.example.rio_player.player

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.ui.model.MusicFolder
import com.example.rio_player.ui.model.Song
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class ImportedSongPackage(
    val stagedFile: File,
    val title: String,
    val artist: String,
    val album: String,
    val durationSeconds: Int,
    val originalFileName: String,
    val extension: String,
    val mimeType: String,
    val audioSizeBytes: Long,
    val sharedBy: String?,
    val headerTotalBytes: Long
)

data class ImportFolderOption(
    val name: String,
    val relativePath: String,
    val fullPath: String,
    val songCount: Int
)

data class SongImportResult(
    val success: Boolean,
    val savedFileName: String = "",
    val savedFolderDisplay: String = "",
    val errorMessage: String? = null
)

data class SongShareResult(
    val success: Boolean,
    val errorMessage: String? = null
)

object SongPackageIO {

    private const val TAG = "SongPackageIO"
    const val FILE_EXTENSION = ".riosong"
    private val MAGIC_BYTES = "RIOSONG1".toByteArray(Charsets.US_ASCII)
    private const val JSON_MAGIC = "RIO_PLAYER_SONG_PACKAGE"
    private const val FORMAT_VERSION = 1
    private const val MAX_HEADER_BYTES = 128 * 1024 // 128 KB max metadata header
    private const val BUFFER_SIZE = 16 * 1024

    private val AUDIO_MEDIASTORE_ROOTS = setOf(
        "Music",
        "Podcasts",
        "Audiobooks",
        "Alarms",
        "Notifications",
        "Ringtones",
        "Recordings"
    )

    fun createSongPackageFile(
        context: Context,
        song: Song,
        sharedBy: String? = null
    ): Pair<File?, String?> {
        val sourceUri = resolveLocalSongUri(song)
            ?: return Pair(null, "Solo se pueden compartir en archivo .riosong canciones guardadas en el dispositivo.")

        val originalNameAndExt = resolveOriginalFileNameAndExt(context, song, sourceUri)
        val originalFileName = originalNameAndExt.first
        val extension = originalNameAndExt.second
        val mimeType = resolveMimeType(context, sourceUri, extension)

        val dir = File(context.cacheDir, "shared_songs").apply {
            if (!exists()) mkdirs()
        }
        // Clean older temp packages (> 6 hours)
        dir.listFiles()?.forEach { old ->
            if (System.currentTimeMillis() - old.lastModified() > 6 * 60 * 60 * 1000L) {
                old.delete()
            }
        }

        val safePackageBase = song.title
            .trim()
            .replace(Regex("[^a-zA-Z0-9áéíóúÁÉÍÓÚñÑ _-]"), "")
            .replace(Regex("\\s+"), "_")
            .take(45)
            .ifBlank { "Cancion_RioPlayer" }
        val packageFile = File(dir, "$safePackageBase$FILE_EXTENSION")

        return try {
            val audioSizeEstimate = resolveUriSize(context, sourceUri)

            val metadata = JSONObject().apply {
                put("magic", JSON_MAGIC)
                put("formatVersion", FORMAT_VERSION)
                put("app", "Rio Player")
                put("title", song.title.ifBlank { "Canción" })
                put("artist", song.artist.ifBlank { "Artista desconocido" })
                put("album", song.album.ifBlank { "Álbum desconocido" })
                put("durationSeconds", song.durationSeconds.coerceAtLeast(0))
                put("originalFileName", originalFileName)
                put("extension", extension)
                put("mimeType", mimeType)
                put("audioSizeBytes", audioSizeEstimate)
                sharedBy?.trim()?.takeIf { it.isNotEmpty() }?.let { put("sharedBy", it) }
                put("exportedAt", System.currentTimeMillis())
            }
            val headerBytes = metadata.toString().toByteArray(Charsets.UTF_8)

            var writtenAudioBytes = 0L
            context.contentResolver.openInputStream(sourceUri)?.use { rawInput ->
                BufferedInputStream(rawInput, BUFFER_SIZE).use { input ->
                    DataOutputStream(BufferedOutputStream(FileOutputStream(packageFile), BUFFER_SIZE)).use { out ->
                        out.write(MAGIC_BYTES)
                        out.writeInt(headerBytes.size)
                        out.write(headerBytes)

                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                            writtenAudioBytes += read
                        }
                        out.flush()
                    }
                }
            } ?: return Pair(null, "No se pudo leer el archivo de audio original.")

            if (writtenAudioBytes < 1024L) {
                packageFile.delete()
                return Pair(null, "El archivo de audio está vacío o no se pudo acceder.")
            }

            Pair(packageFile, null)
        } catch (e: Exception) {
            Log.e(TAG, "Failed creating .riosong package", e)
            try { packageFile.delete() } catch (_: Exception) {}
            Pair(null, "Error al empaquetar la canción: ${e.localizedMessage ?: "desconocido"}")
        }
    }

    fun launchShareChooserForPackage(
        context: Context,
        packageFile: File,
        songTitle: String
    ): SongShareResult {
        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                packageFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Canción de Rio Player: $songTitle")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Canción \"$songTitle\" empaquetada para Rio Player (${packageFile.name}). Ábrela con Rio Player para importarla."
                )
                clipData = ClipData.newRawUri(packageFile.name, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Compartir \"$songTitle\"")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            PlaybackStateStore(context).markSongShared()
            SongShareResult(success = true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed launching share chooser for .riosong", e)
            SongShareResult(success = false, errorMessage = "No se pudo abrir el menú de compartir.")
        }
    }

    /**
     * Fast check & staging: verifies the 8-byte RIOSONG1 signature first; only if valid,
     * stages the package to cache so it remains safely readable while the user picks a folder.
     */
    fun stageAndInspectFromUri(context: Context, uri: Uri): ImportedSongPackage? {
        return try {
            val incomingDir = File(context.cacheDir, "incoming_songs").apply {
                if (!exists()) mkdirs()
            }
            // Remove older staged files
            incomingDir.listFiles()?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 2 * 60 * 60 * 1000L) {
                    old.delete()
                }
            }

            val stagedFile = File(incomingDir, "pending_${System.currentTimeMillis()}$FILE_EXTENSION")

            context.contentResolver.openInputStream(uri)?.use { rawInput ->
                BufferedInputStream(rawInput, BUFFER_SIZE).use { input ->
                    val magicCheck = ByteArray(MAGIC_BYTES.size)
                    var magicRead = 0
                    while (magicRead < MAGIC_BYTES.size) {
                        val r = input.read(magicCheck, magicRead, MAGIC_BYTES.size - magicRead)
                        if (r <= 0) return null
                        magicRead += r
                    }
                    if (!magicCheck.contentEquals(MAGIC_BYTES)) {
                        return null
                    }

                    BufferedOutputStream(FileOutputStream(stagedFile), BUFFER_SIZE).use { out ->
                        out.write(magicCheck)
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            val r = input.read(buffer)
                            if (r <= 0) break
                            out.write(buffer, 0, r)
                        }
                        out.flush()
                    }
                }
            } ?: return null

            val parsed = parseStagedPackageHeader(stagedFile)
            if (parsed == null) {
                stagedFile.delete()
            }
            parsed
        } catch (e: Exception) {
            Log.w(TAG, "Failed staging/inspecting .riosong from $uri", e)
            null
        }
    }

    private fun parseStagedPackageHeader(stagedFile: File): ImportedSongPackage? {
        return try {
            DataInputStream(BufferedInputStream(FileInputStream(stagedFile), BUFFER_SIZE)).use { input ->
                val magic = ByteArray(MAGIC_BYTES.size)
                input.readFully(magic)
                if (!magic.contentEquals(MAGIC_BYTES)) return null

                val headerLength = input.readInt()
                if (headerLength <= 0 || headerLength > MAX_HEADER_BYTES) return null

                val headerBytes = ByteArray(headerLength)
                input.readFully(headerBytes)

                val headerTotalBytes = MAGIC_BYTES.size.toLong() + 4L + headerLength.toLong()
                val actualAudioSize = (stagedFile.length() - headerTotalBytes).coerceAtLeast(0L)
                if (actualAudioSize < 1024L) return null

                val json = JSONObject(String(headerBytes, Charsets.UTF_8))
                if (json.optString("magic", "") != JSON_MAGIC) return null

                val title = json.optString("title", "").trim().ifBlank { "Canción Importada" }
                val artist = json.optString("artist", "").trim().ifBlank { "Artista desconocido" }
                val album = json.optString("album", "").trim().ifBlank { "Álbum desconocido" }
                val durationSeconds = json.optInt("durationSeconds", 0).coerceAtLeast(0)
                val extension = json.optString("extension", "mp3")
                    .trim()
                    .lowercase()
                    .removePrefix(".")
                    .ifBlank { "mp3" }
                val rawOrigName = json.optString("originalFileName", "").trim()
                val originalFileName = sanitizeOriginalFileName(rawOrigName, title, extension)
                val mimeType = json.optString("mimeType", "").trim().ifBlank {
                    extensionToMimeType(extension)
                }
                val sharedBy = json.optString("sharedBy", "").trim().takeIf { it.isNotEmpty() }

                ImportedSongPackage(
                    stagedFile = stagedFile,
                    title = title,
                    artist = artist,
                    album = album,
                    durationSeconds = durationSeconds,
                    originalFileName = originalFileName,
                    extension = extension,
                    mimeType = mimeType,
                    audioSizeBytes = actualAudioSize,
                    sharedBy = sharedBy,
                    headerTotalBytes = headerTotalBytes
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Invalid .riosong header", e)
            null
        }
    }

    fun cleanupStagedPackage(pkg: ImportedSongPackage?) {
        try {
            pkg?.stagedFile?.let { file ->
                if (file.exists()) file.delete()
            }
        } catch (_: Exception) {}
    }

    fun listImportFolders(scannedFolders: List<MusicFolder>): List<ImportFolderOption> {
        val byRelativeLower = LinkedHashMap<String, ImportFolderOption>()
        val externalRoot = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')

        fun addFolder(name: String, rawPath: String, count: Int) {
            val rel = extractRelativePath(rawPath, name, externalRoot)
            val key = rel.lowercase()
            val existing = byRelativeLower[key]
            if (existing == null || count > existing.songCount) {
                byRelativeLower[key] = ImportFolderOption(
                    name = name.ifBlank { rel.substringAfterLast('/') },
                    relativePath = rel,
                    fullPath = if (rawPath.startsWith("/")) rawPath else "$externalRoot/$rel",
                    songCount = count
                )
            }
        }

        // 1. User's real scanned library folders
        scannedFolders
            .filter { it.name.isNotBlank() && it.path.isNotBlank() }
            .sortedByDescending { it.songCount }
            .forEach { folder ->
                addFolder(folder.name, folder.path, folder.songCount)
            }

        // 2. Existing physical folders inside Music/ and Download/
        val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
        if (musicDir.exists() && musicDir.isDirectory) {
            addFolder("Music", musicDir.absolutePath, 0)
            musicDir.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") }?.forEach { sub ->
                addFolder(sub.name, sub.absolutePath, 0)
            }
        } else {
            addFolder("Music", "$externalRoot/Music", 0)
        }

        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (downloadsDir.exists() && downloadsDir.isDirectory) {
            addFolder("Download", downloadsDir.absolutePath, 0)
        }

        return byRelativeLower.values.toList()
    }

    fun extractSongToFolder(
        context: Context,
        pkg: ImportedSongPackage,
        targetFolder: ImportFolderOption
    ): SongImportResult {
        if (!pkg.stagedFile.exists()) {
            return SongImportResult(false, errorMessage = "El archivo temporal ya no está disponible.")
        }

        val relPath = targetFolder.relativePath.trim('/')
        val topRoot = relPath.substringBefore('/')
        val fileName = pkg.originalFileName

        return try {
            when {
                AUDIO_MEDIASTORE_ROOTS.any { it.equals(topRoot, ignoreCase = true) } -> {
                    val normalizedRoot = AUDIO_MEDIASTORE_ROOTS.first { it.equals(topRoot, ignoreCase = true) }
                    val normalizedRel = if (relPath.contains('/')) {
                        "$normalizedRoot/${relPath.substringAfter('/')}"
                    } else {
                        normalizedRoot
                    }
                    extractViaMediaStoreAudio(context, pkg, fileName, normalizedRel)
                }
                topRoot.equals("Download", ignoreCase = true) || topRoot.equals("Downloads", ignoreCase = true) -> {
                    val normalizedRel = if (relPath.contains('/')) {
                        "${Environment.DIRECTORY_DOWNLOADS}/${relPath.substringAfter('/')}"
                    } else {
                        Environment.DIRECTORY_DOWNLOADS
                    }
                    extractViaMediaStoreDownloads(context, pkg, fileName, normalizedRel)
                }
                else -> {
                    // Try direct write if folder is writable, otherwise safely place inside Music/<folderName>
                    val directDir = File(targetFolder.fullPath)
                    if (directDir.exists() && directDir.isDirectory && directDir.canWrite()) {
                        extractToDirectFile(context, pkg, directDir, fileName, targetFolder.relativePath)
                    } else {
                        val fallbackRel = "${Environment.DIRECTORY_MUSIC}/${targetFolder.name.replace("/", "_")}"
                        extractViaMediaStoreAudio(context, pkg, fileName, fallbackRel)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed extracting .riosong to ${targetFolder.relativePath}", e)
            SongImportResult(false, errorMessage = "Error al importar: ${e.localizedMessage ?: "desconocido"}")
        }
    }

    private fun extractViaMediaStoreAudio(
        context: Context,
        pkg: ImportedSongPackage,
        fileName: String,
        relativePath: String
    ): SongImportResult {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Audio.Media.TITLE, pkg.title)
            put(MediaStore.Audio.Media.ARTIST, pkg.artist)
            put(MediaStore.Audio.Media.ALBUM, pkg.album)
            put(MediaStore.Audio.Media.MIME_TYPE, pkg.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, relativePath)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }

        val targetUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            ?: return SongImportResult(false, errorMessage = "No se pudo crear el archivo en /$relativePath")

        return try {
            resolver.openOutputStream(targetUri)?.use { output ->
                copyAudioPayload(pkg, output)
            } ?: throw IllegalStateException("No se pudo abrir flujo de escritura")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                resolver.update(targetUri, doneValues, null, null)
            }
            cleanupStagedPackage(pkg)
            SongImportResult(
                success = true,
                savedFileName = fileName,
                savedFolderDisplay = relativePath
            )
        } catch (e: Exception) {
            try { resolver.delete(targetUri, null, null) } catch (_: Exception) {}
            throw e
        }
    }

    private fun extractViaMediaStoreDownloads(
        context: Context,
        pkg: ImportedSongPackage,
        fileName: String,
        relativePath: String
    ): SongImportResult {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, pkg.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
        }

        val targetUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return SongImportResult(false, errorMessage = "No se pudo crear el archivo en /$relativePath")

        return try {
            resolver.openOutputStream(targetUri)?.use { output ->
                copyAudioPayload(pkg, output)
            } ?: throw IllegalStateException("No se pudo abrir flujo de escritura")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(targetUri, doneValues, null, null)
            }

            // Trigger MediaScanner on resolved physical path if available so MediaStore.Audio indexes it immediately
            try {
                val physicalPath = File(
                    Environment.getExternalStorageDirectory(),
                    "$relativePath/$fileName"
                ).absolutePath
                MediaScannerConnection.scanFile(context, arrayOf(physicalPath), arrayOf(pkg.mimeType), null)
            } catch (_: Exception) {}

            cleanupStagedPackage(pkg)
            SongImportResult(
                success = true,
                savedFileName = fileName,
                savedFolderDisplay = relativePath
            )
        } catch (e: Exception) {
            try { resolver.delete(targetUri, null, null) } catch (_: Exception) {}
            throw e
        }
    }

    private fun extractToDirectFile(
        context: Context,
        pkg: ImportedSongPackage,
        dir: File,
        fileName: String,
        displayFolder: String
    ): SongImportResult {
        var outFile = File(dir, fileName)
        if (outFile.exists()) {
            val base = outFile.nameWithoutExtension
            val ext = outFile.extension
            outFile = File(dir, "${base}_${System.currentTimeMillis() / 1000}.$ext")
        }

        FileOutputStream(outFile).use { output ->
            copyAudioPayload(pkg, output)
        }

        try {
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf(pkg.mimeType), null)
        } catch (_: Exception) {}

        cleanupStagedPackage(pkg)
        return SongImportResult(
            success = true,
            savedFileName = outFile.name,
            savedFolderDisplay = displayFolder
        )
    }

    private fun copyAudioPayload(pkg: ImportedSongPackage, output: java.io.OutputStream) {
        FileInputStream(pkg.stagedFile).use { fis ->
            var remainingToSkip = pkg.headerTotalBytes
            while (remainingToSkip > 0L) {
                val skipped = fis.skip(remainingToSkip)
                if (skipped <= 0L) {
                    if (fis.read() == -1) throw IllegalStateException("Archivo .riosong incompleto")
                    remainingToSkip -= 1L
                } else {
                    remainingToSkip -= skipped
                }
            }
            BufferedInputStream(fis, BUFFER_SIZE).use { input ->
                BufferedOutputStream(output, BUFFER_SIZE).use { bufferedOut ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        bufferedOut.write(buffer, 0, read)
                    }
                    bufferedOut.flush()
                }
            }
        }
    }

    private fun resolveLocalSongUri(song: Song): Uri? {
        return try {
            when {
                song.id.startsWith("content://") -> Uri.parse(song.id)
                song.id.startsWith("file://") -> Uri.parse(song.id)
                song.filePath.isNotBlank() && song.filePath.startsWith("content://") -> Uri.parse(song.filePath)
                song.filePath.isNotBlank() && File(song.filePath).exists() -> Uri.fromFile(File(song.filePath))
                song.id.startsWith("/") && File(song.id).exists() -> Uri.fromFile(File(song.id))
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveOriginalFileNameAndExt(context: Context, song: Song, uri: Uri): Pair<String, String> {
        var displayName: String? = null

        if (song.filePath.isNotBlank()) {
            val f = File(song.filePath)
            if (f.name.contains('.')) {
                displayName = f.name
            }
        }

        if (displayName.isNullOrBlank() && uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            displayName = c.getString(idx)
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        if (displayName.isNullOrBlank() && uri.scheme == "file") {
            displayName = uri.lastPathSegment
        }

        val extFromName = displayName
            ?.substringAfterLast('.', "")
            ?.lowercase()
            ?.takeIf { it.length in 2..5 && it.all { ch -> ch.isLetterOrDigit() } }

        val extFromMime = if (extFromName == null) {
            val mime = try { context.contentResolver.getType(uri) } catch (_: Exception) { null }
            mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it)?.lowercase() }
        } else null

        val finalExt = extFromName ?: extFromMime ?: "mp3"
        val finalName = sanitizeOriginalFileName(displayName ?: "", song.title, finalExt)
        return Pair(finalName, finalExt)
    }

    private fun sanitizeOriginalFileName(rawName: String, fallbackTitle: String, ext: String): String {
        val cleanExt = ext.lowercase().removePrefix(".").ifBlank { "mp3" }
        val base = rawName
            .substringAfterLast('/')
            .substringBeforeLast('.')
            .ifBlank { fallbackTitle }
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .take(80)
            .ifBlank { "RioPlayer_Audio" }
        return "$base.$cleanExt"
    }

    private fun resolveMimeType(context: Context, uri: Uri, extension: String): String {
        val fromResolver = try { context.contentResolver.getType(uri) } catch (_: Exception) { null }
        if (!fromResolver.isNullOrBlank() && fromResolver.startsWith("audio/")) {
            return fromResolver
        }
        return extensionToMimeType(extension)
    }

    private fun extensionToMimeType(extension: String): String {
        return when (extension.lowercase().removePrefix(".")) {
            "mp3" -> "audio/mpeg"
            "m4a", "mp4" -> "audio/mp4"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            "ogg", "oga" -> "audio/ogg"
            "opus" -> "audio/opus"
            "aac" -> "audio/aac"
            "webm" -> "audio/webm"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase()) ?: "audio/mpeg"
        }
    }

    private fun resolveUriSize(context: Context, uri: Uri): Long {
        if (uri.scheme == "file") {
            return uri.path?.let { File(it).length() } ?: 0L
        }
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) c.getLong(idx) else 0L
                } else 0L
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun extractRelativePath(rawPath: String, fallbackName: String, externalRoot: String): String {
        val normalized = rawPath.replace('\\', '/').trimEnd('/')
        val stripped = when {
            normalized.startsWith("$externalRoot/") -> normalized.removePrefix("$externalRoot/")
            normalized.startsWith("/storage/emulated/0/") -> normalized.removePrefix("/storage/emulated/0/")
            normalized.startsWith("/sdcard/") -> normalized.removePrefix("/sdcard/")
            normalized.startsWith("/") -> fallbackName
            else -> normalized
        }.trim('/')
        return stripped.ifBlank { "Music" }
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024f * 1024f))
            bytes >= 1024L -> "${bytes / 1024L} KB"
            else -> "$bytes B"
        }
    }
}
