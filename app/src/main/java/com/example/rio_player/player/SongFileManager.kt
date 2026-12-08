package com.example.rio_player.player

import android.app.PendingIntent
import android.content.ClipData
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.ui.model.Song
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream

data class SongFileInfo(
    val displayName: String,
    val baseName: String,
    val extension: String,
    val mimeType: String,
    val sizeBytes: Long,
    val fullPath: String,
    val folderName: String,
    val mediaStoreUri: Uri?,
    val sourceUri: Uri?,
    val isLocalFile: Boolean
)

sealed class SongFileOperationResult {
    data class Success(
        val message: String,
        val updatedSongId: String? = null,
        val updatedTitle: String? = null,
        val updatedFilePath: String? = null,
        val savedFolderDisplay: String? = null
    ) : SongFileOperationResult()

    data class NeedsSystemApproval(
        val pendingIntent: PendingIntent,
        val mediaUri: Uri
    ) : SongFileOperationResult()

    data class Failure(
        val errorMessage: String
    ) : SongFileOperationResult()
}

/**
 * Handles real local audio file operations (inspect, rename, delete, copy to folder or SAF tree,
 * and direct audio sharing) cleanly on Android 12+ (Scoped Storage / MediaStore API 31+).
 */
object SongFileManager {

    private const val TAG = "SongFileManager"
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

    fun isLocalAudioSong(song: Song): Boolean {
        if (song.id.isBlank() || song.id == "default") return false
        if (song.id.startsWith("http://", ignoreCase = true) ||
            song.id.startsWith("https://", ignoreCase = true)
        ) {
            return false
        }
        return resolveSourceUri(song) != null
    }

    fun inspectSongFile(context: Context, song: Song): SongFileInfo {
        val sourceUri = resolveSourceUri(song)
        val mediaUri = resolveMediaStoreUri(context, song)
        val queryUri = mediaUri ?: sourceUri

        var displayName: String? = null
        var sizeBytes = 0L
        var resolvedPath = song.filePath

        if (queryUri != null && queryUri.scheme == "content") {
            try {
                val cols = arrayOf(
                    OpenableColumns.DISPLAY_NAME,
                    OpenableColumns.SIZE,
                    MediaStore.Audio.Media.DATA
                )
                context.contentResolver.query(queryUri, cols, null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) displayName = c.getString(nameIdx)
                        val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0) sizeBytes = c.getLong(sizeIdx).coerceAtLeast(0L)
                        val dataIdx = c.getColumnIndex(MediaStore.Audio.Media.DATA)
                        if (dataIdx >= 0) {
                            val dbPath = c.getString(dataIdx)
                            if (!dbPath.isNullOrBlank()) resolvedPath = dbPath
                        }
                    }
                }
            } catch (_: Exception) {
                // Retry with minimal OpenableColumns projection if DATA column is unavailable
                try {
                    context.contentResolver.query(
                        queryUri,
                        arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                        null,
                        null,
                        null
                    )?.use { c ->
                        if (c.moveToFirst()) {
                            val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (nameIdx >= 0) displayName = c.getString(nameIdx)
                            val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                            if (sizeIdx >= 0) sizeBytes = c.getLong(sizeIdx).coerceAtLeast(0L)
                        }
                    }
                } catch (_: Exception) {}
            }
        }

        if (resolvedPath.isNotBlank()) {
            val file = File(resolvedPath)
            if (displayName.isNullOrBlank() && file.name.isNotBlank()) {
                displayName = file.name
            }
            if (sizeBytes <= 0L && file.exists()) {
                sizeBytes = file.length()
            }
        } else if (sourceUri?.scheme == "file" && !sourceUri.path.isNullOrBlank()) {
            val file = File(sourceUri.path!!)
            resolvedPath = file.absolutePath
            if (displayName.isNullOrBlank()) displayName = file.name
            if (sizeBytes <= 0L && file.exists()) sizeBytes = file.length()
        }

        val extFromName = displayName
            ?.substringAfterLast('.', "")
            ?.lowercase()
            ?.takeIf { it.length in 2..5 && it.all(Char::isLetterOrDigit) }

        val mimeFromResolver = queryUri?.let {
            try { context.contentResolver.getType(it) } catch (_: Exception) { null }
        }
        val extFromMime = if (extFromName == null && !mimeFromResolver.isNullOrBlank()) {
            MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeFromResolver)?.lowercase()
        } else null

        val extension = extFromName ?: extFromMime ?: "mp3"
        val cleanBase = displayName
            ?.substringAfterLast('/')
            ?.let { name -> if (name.contains('.')) name.substringBeforeLast('.') else name }
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: song.title.trim().ifBlank { "Cancion" }

        val finalDisplayName = "$cleanBase.$extension"
        val finalMime = mimeFromResolver?.takeIf { it.startsWith("audio/") }
            ?: extensionToMimeType(extension)

        val folderLabel = song.folderName.ifBlank {
            resolvedPath.takeIf { it.isNotBlank() }?.let { File(it).parentFile?.name } ?: "Música"
        }

        return SongFileInfo(
            displayName = finalDisplayName,
            baseName = cleanBase,
            extension = extension,
            mimeType = finalMime,
            sizeBytes = sizeBytes,
            fullPath = resolvedPath.ifBlank { "${song.folderPath.trimEnd('/')}/$finalDisplayName" },
            folderName = folderLabel,
            mediaStoreUri = mediaUri,
            sourceUri = sourceUri,
            isLocalFile = isLocalAudioSong(song)
        )
    }

    /** Sanitizes a user-provided filename base (removing illegal filesystem characters). */
    fun sanitizeFileBaseName(rawInput: String): String {
        return rawInput
            .trim()
            .replace(Regex("[\\\\/]"), " ")
            .replace(Regex("[:*?\"<>|\\p{Cntrl}]"), "")
            .replace(Regex("\\s+"), " ")
            .trim('.')
            .trim()
            .take(100)
    }

    /**
     * Attempts to delete the song from device storage / MediaStore.
     * On Android 11+ (API 30+), if the file belongs to another app (e.g. Chrome Downloads, WhatsApp),
     * returns [SongFileOperationResult.NeedsSystemApproval] with Android's native delete consent dialog.
     */
    fun requestOrExecuteDelete(context: Context, song: Song): SongFileOperationResult {
        if (!isLocalAudioSong(song)) {
            return SongFileOperationResult.Failure("Esta canción no es un archivo local del dispositivo.")
        }

        val mediaUri = resolveMediaStoreUri(context, song)

        if (mediaUri != null) {
            // Try direct delete first (works immediately for files owned by Rio Player)
            try {
                val deletedRows = context.contentResolver.delete(mediaUri, null, null)
                if (deletedRows > 0) {
                    return SongFileOperationResult.Success("\"${song.title}\" eliminada de los archivos")
                }
            } catch (_: SecurityException) {
                // Expected on Android 11+ for media owned by other apps -> request native system approval
            } catch (e: Exception) {
                Log.w(TAG, "Direct MediaStore delete failed, requesting system delete confirmation", e)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                return try {
                    val pendingIntent = MediaStore.createDeleteRequest(
                        context.contentResolver,
                        listOf(mediaUri)
                    )
                    SongFileOperationResult.NeedsSystemApproval(pendingIntent, mediaUri)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed creating MediaStore delete request", e)
                    SongFileOperationResult.Failure("No se pudo solicitar permiso para eliminar el archivo.")
                }
            }
        }

        // Direct file fallback (when file is outside MediaStore but directly writable)
        val path = resolvePhysicalPath(song)
        if (!path.isNullOrBlank()) {
            val file = File(path)
            if (file.exists()) {
                return if (file.delete()) {
                    try {
                        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
                    } catch (_: Exception) {}
                    SongFileOperationResult.Success("\"${song.title}\" eliminada de los archivos")
                } else {
                    SongFileOperationResult.Failure("Android no permitió eliminar este archivo directamente.")
                }
            }
        }

        return SongFileOperationResult.Failure("No se encontró el archivo en el almacenamiento.")
    }

    /**
     * Attempts to rename the audio file in storage + MediaStore.
     * On Android 11+, if write consent is required for files owned by another app, returns
     * [SongFileOperationResult.NeedsSystemApproval] with [MediaStore.createWriteRequest]; once granted,
     * call [completeMediaStoreRenameAfterApproval].
     */
    fun requestOrExecuteRename(
        context: Context,
        song: Song,
        desiredNewName: String
    ): SongFileOperationResult {
        if (!isLocalAudioSong(song)) {
            return SongFileOperationResult.Failure("Solo se pueden renombrar archivos locales del dispositivo.")
        }

        val cleanBase = sanitizeFileBaseName(desiredNewName)
        if (cleanBase.isBlank()) {
            return SongFileOperationResult.Failure("Escribe un nombre válido para la canción.")
        }

        val info = inspectSongFile(context, song)
        if (cleanBase == info.baseName && cleanBase == song.title.trim()) {
            return SongFileOperationResult.Failure("El nombre es igual al actual.")
        }

        val newDisplayName = "$cleanBase.${info.extension}"
        val mediaUri = info.mediaStoreUri

        if (mediaUri != null) {
            return try {
                executeMediaStoreRename(context, mediaUri, cleanBase, newDisplayName, info.fullPath)
            } catch (_: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    try {
                        val pendingIntent = MediaStore.createWriteRequest(
                            context.contentResolver,
                            listOf(mediaUri)
                        )
                        SongFileOperationResult.NeedsSystemApproval(pendingIntent, mediaUri)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed creating MediaStore write request for rename", e)
                        SongFileOperationResult.Failure("No se pudo solicitar permiso para renombrar el archivo.")
                    }
                } else {
                    SongFileOperationResult.Failure("Sin permisos para renombrar este archivo.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "MediaStore rename error", e)
                SongFileOperationResult.Failure("No se pudo cambiar el nombre: ${e.localizedMessage ?: "error desconocido"}")
            }
        }

        // Direct File fallback (outside MediaStore)
        val path = resolvePhysicalPath(song)
        if (!path.isNullOrBlank()) {
            val currentFile = File(path)
            val parent = currentFile.parentFile
            if (currentFile.exists() && parent != null) {
                val targetFile = File(parent, newDisplayName)
                if (targetFile.exists() && !targetFile.absolutePath.equals(currentFile.absolutePath, ignoreCase = true)) {
                    return SongFileOperationResult.Failure("Ya existe un archivo llamado \"$newDisplayName\" en esta carpeta.")
                }
                return if (currentFile.renameTo(targetFile)) {
                    try {
                        MediaScannerConnection.scanFile(
                            context,
                            arrayOf(currentFile.absolutePath, targetFile.absolutePath),
                            null,
                            null
                        )
                    } catch (_: Exception) {}
                    SongFileOperationResult.Success(
                        message = "Renombrada a \"$cleanBase\"",
                        updatedSongId = Uri.fromFile(targetFile).toString(),
                        updatedTitle = cleanBase,
                        updatedFilePath = targetFile.absolutePath
                    )
                } else {
                    SongFileOperationResult.Failure("Android no permitió renombrar este archivo directamente.")
                }
            }
        }

        return SongFileOperationResult.Failure("No se encontró el archivo original para renombrar.")
    }

    fun completeMediaStoreRenameAfterApproval(
        context: Context,
        mediaUri: Uri,
        desiredNewName: String,
        extension: String,
        previousPath: String
    ): SongFileOperationResult {
        val cleanBase = sanitizeFileBaseName(desiredNewName)
        if (cleanBase.isBlank()) {
            return SongFileOperationResult.Failure("Nombre inválido.")
        }
        val newDisplayName = "$cleanBase.${extension.lowercase().removePrefix(".").ifBlank { "mp3" }}"
        return try {
            executeMediaStoreRename(context, mediaUri, cleanBase, newDisplayName, previousPath)
        } catch (e: Exception) {
            Log.e(TAG, "Post-approval MediaStore rename failed", e)
            SongFileOperationResult.Failure("No se pudo cambiar el nombre: ${e.localizedMessage ?: "error desconocido"}")
        }
    }

    private fun executeMediaStoreRename(
        context: Context,
        mediaUri: Uri,
        cleanBase: String,
        newDisplayName: String,
        previousPath: String
    ): SongFileOperationResult {
        val resolver = context.contentResolver

        // Check for filename collision in the same directory when physical path is known
        if (previousPath.isNotBlank()) {
            val prevFile = File(previousPath)
            val parent = prevFile.parentFile
            if (parent != null) {
                val candidate = File(parent, newDisplayName)
                if (candidate.exists() && !candidate.absolutePath.equals(prevFile.absolutePath, ignoreCase = true)) {
                    return SongFileOperationResult.Failure("Ya existe un archivo llamado \"$newDisplayName\" en esta carpeta.")
                }
            }
        }

        // Step 1: Update DISPLAY_NAME (physically renames the file on disk via MediaProvider)
        val nameValues = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, newDisplayName)
        }
        val updatedRows = resolver.update(mediaUri, nameValues, null, null)

        if (updatedRows <= 0) {
            // If update returned 0 without throwing, on Android 11+ this can still indicate missing write grant
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                throw SecurityException("Write consent needed for $mediaUri")
            }
            return SongFileOperationResult.Failure("No se pudo actualizar el nombre del archivo.")
        }

        // Step 2: Best-effort update of MediaStore TITLE after rename so Rio Player shows the new name
        // even if the audio file had an embedded ID3 title tag.
        try {
            val titleValues = ContentValues().apply {
                put(MediaStore.Audio.Media.TITLE, cleanBase)
            }
            resolver.update(mediaUri, titleValues, null, null)
        } catch (_: Exception) {}

        val resolvedNewPath = queryMediaStorePath(context, mediaUri)
            ?: previousPath.takeIf { it.isNotBlank() }?.let {
                File(File(it).parentFile, newDisplayName).absolutePath
            }

        return SongFileOperationResult.Success(
            message = "Renombrada a \"$cleanBase\"",
            updatedSongId = mediaUri.toString(),
            updatedTitle = cleanBase,
            updatedFilePath = resolvedNewPath
        )
    }

    /**
     * Copies a local song into a target folder (e.g. Music, Download, or a custom subfolder inside Music/)
     * using Android Scoped Storage MediaStore APIs (no MANAGE_EXTERNAL_STORAGE required).
     */
    fun copySongToFolder(
        context: Context,
        song: Song,
        targetFolder: ImportFolderOption
    ): SongFileOperationResult {
        if (!isLocalAudioSong(song)) {
            return SongFileOperationResult.Failure("Solo se pueden copiar archivos locales del dispositivo.")
        }

        val info = inspectSongFile(context, song)
        val sourceUri = info.sourceUri
            ?: return SongFileOperationResult.Failure("No se pudo acceder al archivo original.")

        val relPath = targetFolder.relativePath.trim('/')
        val topRoot = relPath.substringBefore('/')
        val isSameFolder = song.folderPath.trimEnd('/').equals(targetFolder.fullPath.trimEnd('/'), ignoreCase = true)
        val targetFileName = if (isSameFolder) {
            "${info.baseName} (copia).${info.extension}"
        } else {
            info.displayName
        }

        return try {
            when {
                AUDIO_MEDIASTORE_ROOTS.any { it.equals(topRoot, ignoreCase = true) } -> {
                    val normalizedRoot = AUDIO_MEDIASTORE_ROOTS.first { it.equals(topRoot, ignoreCase = true) }
                    val normalizedRel = if (relPath.contains('/')) {
                        "$normalizedRoot/${relPath.substringAfter('/')}"
                    } else {
                        normalizedRoot
                    }
                    copyViaMediaStoreAudio(context, song, sourceUri, info, targetFileName, normalizedRel)
                }
                topRoot.equals("Download", ignoreCase = true) || topRoot.equals("Downloads", ignoreCase = true) -> {
                    val normalizedRel = if (relPath.contains('/')) {
                        "${Environment.DIRECTORY_DOWNLOADS}/${relPath.substringAfter('/')}"
                    } else {
                        Environment.DIRECTORY_DOWNLOADS
                    }
                    copyViaMediaStoreDownloads(context, sourceUri, info, targetFileName, normalizedRel)
                }
                else -> {
                    val directDir = File(targetFolder.fullPath)
                    if (directDir.exists() && directDir.isDirectory && directDir.canWrite()) {
                        copyToDirectDirectory(context, sourceUri, info, directDir, targetFileName, targetFolder.relativePath)
                    } else {
                        val fallbackRel = "${Environment.DIRECTORY_MUSIC}/${targetFolder.name.replace("/", "_")}"
                        copyViaMediaStoreAudio(context, song, sourceUri, info, targetFileName, fallbackRel)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed copying song to ${targetFolder.relativePath}", e)
            SongFileOperationResult.Failure("Error al copiar: ${e.localizedMessage ?: "desconocido"}")
        }
    }

    /**
     * Copies a local song into any user-selected folder chosen via Android's Storage Access Framework
     * (`ActivityResultContracts.OpenDocumentTree`).
     */
    fun copySongToDocumentTree(
        context: Context,
        song: Song,
        treeUri: Uri
    ): SongFileOperationResult {
        if (!isLocalAudioSong(song)) {
            return SongFileOperationResult.Failure("Solo se pueden copiar archivos locales del dispositivo.")
        }

        val info = inspectSongFile(context, song)
        val sourceUri = info.sourceUri
            ?: return SongFileOperationResult.Failure("No se pudo acceder al archivo original.")

        return try {
            val resolver = context.contentResolver
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)

            val createdUri = DocumentsContract.createDocument(
                resolver,
                parentDocUri,
                info.mimeType,
                info.displayName
            ) ?: return SongFileOperationResult.Failure("No se pudo crear el archivo en la carpeta seleccionada.")

            val bytesCopied = copyUriStream(context, sourceUri, createdUri)
            if (bytesCopied < 1024L) {
                try { DocumentsContract.deleteDocument(resolver, createdUri) } catch (_: Exception) {}
                return SongFileOperationResult.Failure("La copia quedó vacía o no se pudo leer el audio.")
            }

            val friendlyFolder = parentDocId.substringAfter(':', parentDocId).trim('/').ifBlank { "carpeta seleccionada" }
            try {
                val maybeFile = File(Environment.getExternalStorageDirectory(), "$friendlyFolder/${info.displayName}")
                if (maybeFile.exists()) {
                    MediaScannerConnection.scanFile(context, arrayOf(maybeFile.absolutePath), arrayOf(info.mimeType), null)
                }
            } catch (_: Exception) {}

            SongFileOperationResult.Success(
                message = "\"${info.displayName}\" copiada en /$friendlyFolder",
                savedFolderDisplay = friendlyFolder
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed copying song to SAF tree $treeUri", e)
            SongFileOperationResult.Failure("No se pudo copiar en esa carpeta: ${e.localizedMessage ?: "sin acceso"}")
        }
    }

    /**
     * Shares the actual audio file (MP3, M4A, FLAC, WAV, etc.) with WhatsApp, Telegram, Bluetooth,
     * Quick Share, etc. via FileProvider so the filename and audio MIME type are always preserved.
     */
    fun shareOriginalAudioFile(context: Context, song: Song): SongShareResult {
        if (!isLocalAudioSong(song)) {
            return SongShareResult(false, "Solo se pueden compartir archivos de audio locales.")
        }

        val info = inspectSongFile(context, song)
        val sourceUri = info.sourceUri
            ?: return SongShareResult(false, "No se pudo encontrar el archivo de audio.")

        return try {
            val shareDir = File(context.cacheDir, "shared_songs").apply {
                if (!exists()) mkdirs()
            }
            // Prune stale cached shares (> 4 hours)
            shareDir.listFiles()?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 4 * 60 * 60 * 1000L) {
                    old.delete()
                }
            }

            val stagedAudio = File(shareDir, info.displayName)
            var bytesWritten = 0L
            context.contentResolver.openInputStream(sourceUri)?.use { rawIn ->
                BufferedInputStream(rawIn, BUFFER_SIZE).use { input ->
                    BufferedOutputStream(FileOutputStream(stagedAudio), BUFFER_SIZE).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            bytesWritten += read
                        }
                        output.flush()
                    }
                }
            } ?: return SongShareResult(false, "No se pudo leer el archivo de audio.")

            if (bytesWritten < 1024L) {
                stagedAudio.delete()
                return SongShareResult(false, "El archivo de audio está vacío o dañado.")
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                stagedAudio
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = info.mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, song.title)
                clipData = ClipData.newRawUri(stagedAudio.name, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Compartir audio \"${song.title}\"")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            PlaybackStateStore(context).markSongShared()
            SongShareResult(true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed sharing original audio file", e)
            SongShareResult(false, "No se pudo compartir el archivo de audio.")
        }
    }

    private fun copyViaMediaStoreAudio(
        context: Context,
        song: Song,
        sourceUri: Uri,
        info: SongFileInfo,
        fileName: String,
        relativePath: String
    ): SongFileOperationResult {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Audio.Media.TITLE, fileName.substringBeforeLast('.').ifBlank { song.title })
            put(MediaStore.Audio.Media.ARTIST, song.artist)
            put(MediaStore.Audio.Media.ALBUM, song.album)
            put(MediaStore.Audio.Media.MIME_TYPE, info.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, relativePath)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }

        val targetUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            ?: return SongFileOperationResult.Failure("No se pudo crear la copia en /$relativePath")

        return try {
            val copied = copyUriStream(context, sourceUri, targetUri)
            if (copied < 1024L) {
                resolver.delete(targetUri, null, null)
                return SongFileOperationResult.Failure("No se pudo leer el archivo original para copiarlo.")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                resolver.update(targetUri, doneValues, null, null)
            }
            SongFileOperationResult.Success(
                message = "\"$fileName\" copiada en /$relativePath",
                savedFolderDisplay = relativePath
            )
        } catch (e: Exception) {
            try { resolver.delete(targetUri, null, null) } catch (_: Exception) {}
            throw e
        }
    }

    private fun copyViaMediaStoreDownloads(
        context: Context,
        sourceUri: Uri,
        info: SongFileInfo,
        fileName: String,
        relativePath: String
    ): SongFileOperationResult {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, info.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
        }

        val targetUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return SongFileOperationResult.Failure("No se pudo crear la copia en /$relativePath")

        return try {
            val copied = copyUriStream(context, sourceUri, targetUri)
            if (copied < 1024L) {
                resolver.delete(targetUri, null, null)
                return SongFileOperationResult.Failure("No se pudo leer el archivo original para copiarlo.")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(targetUri, doneValues, null, null)
            }
            try {
                val physicalPath = File(
                    Environment.getExternalStorageDirectory(),
                    "$relativePath/$fileName"
                ).absolutePath
                MediaScannerConnection.scanFile(context, arrayOf(physicalPath), arrayOf(info.mimeType), null)
            } catch (_: Exception) {}
            SongFileOperationResult.Success(
                message = "\"$fileName\" copiada en /$relativePath",
                savedFolderDisplay = relativePath
            )
        } catch (e: Exception) {
            try { resolver.delete(targetUri, null, null) } catch (_: Exception) {}
            throw e
        }
    }

    private fun copyToDirectDirectory(
        context: Context,
        sourceUri: Uri,
        info: SongFileInfo,
        dir: File,
        fileName: String,
        displayFolder: String
    ): SongFileOperationResult {
        var outFile = File(dir, fileName)
        if (outFile.exists()) {
            val base = outFile.nameWithoutExtension
            val ext = outFile.extension
            outFile = File(dir, "${base}_${System.currentTimeMillis() / 1000}.$ext")
        }

        var written = 0L
        context.contentResolver.openInputStream(sourceUri)?.use { rawIn ->
            BufferedInputStream(rawIn, BUFFER_SIZE).use { input ->
                BufferedOutputStream(FileOutputStream(outFile), BUFFER_SIZE).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        written += read
                    }
                    output.flush()
                }
            }
        } ?: return SongFileOperationResult.Failure("No se pudo leer el archivo original.")

        if (written < 1024L) {
            outFile.delete()
            return SongFileOperationResult.Failure("La copia quedó incompleta.")
        }

        try {
            MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf(info.mimeType), null)
        } catch (_: Exception) {}

        return SongFileOperationResult.Success(
            message = "\"${outFile.name}\" copiada en /$displayFolder",
            savedFolderDisplay = displayFolder
        )
    }

    private fun copyUriStream(context: Context, sourceUri: Uri, targetUri: Uri): Long {
        var written = 0L
        context.contentResolver.openInputStream(sourceUri)?.use { rawIn ->
            BufferedInputStream(rawIn, BUFFER_SIZE).use { input ->
                context.contentResolver.openOutputStream(targetUri)?.use { rawOut ->
                    BufferedOutputStream(rawOut, BUFFER_SIZE).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            written += read
                        }
                        output.flush()
                    }
                } ?: throw IllegalStateException("No se pudo abrir flujo de destino")
            }
        } ?: throw IllegalStateException("No se pudo abrir archivo de origen")
        return written
    }

    fun resolveSourceUri(song: Song): Uri? {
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

    fun resolveMediaStoreUri(context: Context, song: Song): Uri? {
        if (song.id.startsWith("content://media/")) {
            return try { Uri.parse(song.id) } catch (_: Exception) { null }
        }
        val path = resolvePhysicalPath(song) ?: return null
        return try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Audio.Media._ID),
                "${MediaStore.Audio.Media.DATA} = ?",
                arrayOf(path),
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val id = c.getLong(c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID))
                    ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolvePhysicalPath(song: Song): String? {
        if (song.filePath.isNotBlank() && !song.filePath.startsWith("content://")) {
            return song.filePath
        }
        if (song.id.startsWith("file://")) {
            return try { Uri.parse(song.id).path } catch (_: Exception) { null }
        }
        if (song.id.startsWith("/")) {
            return song.id
        }
        return null
    }

    private fun queryMediaStorePath(context: Context, mediaUri: Uri): String? {
        return try {
            context.contentResolver.query(
                mediaUri,
                arrayOf(MediaStore.Audio.Media.DATA),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(MediaStore.Audio.Media.DATA)
                    if (idx >= 0) c.getString(idx)?.takeIf { it.isNotBlank() } else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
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
}
