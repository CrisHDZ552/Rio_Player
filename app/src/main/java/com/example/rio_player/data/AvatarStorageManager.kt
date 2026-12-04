package com.example.rio_player.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.util.Log
import android.util.LruCache
import androidx.core.net.toUri
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt

data class SavedAvatarResult(
    val storedPath: String,
    val isGif: Boolean
)

object AvatarStorageManager {

    private const val TAG = "AvatarStorageManager"
    private const val AVATARS_DIR = "avatars"
    private const val PLAYLIST_COVERS_DIR = "playlist_covers"
    private const val OUTPUT_AVATAR_SIZE_PX = 512
    private const val OUTPUT_PLAYLIST_COVER_PX = 640
    private const val MAX_DECODE_DIMENSION = 1600
    private const val MAX_GIF_BYTES = 18 * 1024 * 1024L // 18 MB safety cap
    private const val PREVIEW_CACHE_MAX_KB = 8 * 1024 // 8 MB bounded in-memory bitmap cache

    private val previewBitmapCache = object : LruCache<String, Bitmap>(PREVIEW_CACHE_MAX_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    fun clearMemoryCache() {
        previewBitmapCache.evictAll()
    }

    private fun buildCacheKey(uriOrPath: String, maxDimension: Int): String {
        val stamp = if (uriOrPath.startsWith("/")) {
            val f = File(uriOrPath)
            if (f.exists()) f.lastModified() else 0L
        } else 0L
        return "$uriOrPath|$maxDimension|$stamp"
    }

    private fun getAvatarsDir(context: Context): File {
        return File(context.filesDir, AVATARS_DIR).apply {
            if (!exists()) mkdirs()
        }
    }

    private fun getPlaylistCoversDir(context: Context): File {
        return File(context.filesDir, PLAYLIST_COVERS_DIR).apply {
            if (!exists()) mkdirs()
        }
    }

    fun isGifSource(context: Context, uriOrPath: String): Boolean {
        if (uriOrPath.endsWith(".gif", ignoreCase = true)) return true
        return try {
            val uri = resolveToUri(uriOrPath)
            val mime = if (uri.scheme == "content") context.contentResolver.getType(uri) else null
            if (mime.equals("image/gif", ignoreCase = true)) return true

            val input = openStreamForSource(context, uriOrPath) ?: return false
            input.use { stream ->
                val header = ByteArray(6)
                val read = stream.read(header)
                if (read < 6) return false
                val sig = String(header, Charsets.US_ASCII)
                sig == "GIF87a" || sig == "GIF89a"
            }
        } catch (_: Exception) {
            false
        }
    }

    fun decodePreviewBitmap(
        context: Context,
        uriOrPath: String,
        maxDimension: Int = 1024,
        useCache: Boolean = true
    ): Bitmap? {
        val cacheKey = if (useCache) buildCacheKey(uriOrPath, maxDimension) else null
        if (cacheKey != null) {
            previewBitmapCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return cached
            }
        }
        return try {
            val source = createImageSource(context, uriOrPath) ?: return null
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val largest = max(w, h)
                if (largest > maxDimension && largest > 0) {
                    val ratio = maxDimension.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * ratio).roundToInt().coerceAtLeast(1),
                        (h * ratio).roundToInt().coerceAtLeast(1)
                    )
                }
            }
            if (cacheKey != null && decoded.allocationByteCount <= 3 * 1024 * 1024) {
                previewBitmapCache.put(cacheKey, decoded)
            }
            decoded
        } catch (e: Exception) {
            Log.w(TAG, "Failed decoding preview bitmap for $uriOrPath", e)
            null
        }
    }

    fun decodeAnimatedDrawable(context: Context, uriOrPath: String, maxDimension: Int = 640): Drawable? {
        return try {
            val source = createImageSource(context, uriOrPath) ?: return null
            val drawable = ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val largest = max(w, h)
                if (largest > maxDimension && largest > 0) {
                    val ratio = maxDimension.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * ratio).roundToInt().coerceAtLeast(1),
                        (h * ratio).roundToInt().coerceAtLeast(1)
                    )
                }
            }
            if (drawable is AnimatedImageDrawable) {
                drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            }
            drawable
        } catch (e: Exception) {
            Log.w(TAG, "Failed decoding animated drawable for $uriOrPath", e)
            null
        }
    }

    /**
     * Renders the exact circular-framed square crop into an optimized 512x512 WebP file
     * stored privately inside the app's filesDir/avatars directory.
     */
    fun saveCroppedStaticAvatar(
        context: Context,
        sourceUriOrPath: String,
        scale: Float,
        normOffsetX: Float,
        normOffsetY: Float
    ): SavedAvatarResult? {
        return try {
            val sourceBitmap = decodePreviewBitmap(context, sourceUriOrPath, MAX_DECODE_DIMENSION, useCache = false) ?: return null
            val outSize = OUTPUT_AVATAR_SIZE_PX
            val outBitmap = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBitmap)

            val srcW = sourceBitmap.width.toFloat().coerceAtLeast(1f)
            val srcH = sourceBitmap.height.toFloat().coerceAtLeast(1f)
            val outF = outSize.toFloat()

            val clampedScale = scale.coerceIn(1f, 4f)
            val baseScale = max(outF / srcW, outF / srcH)
            val dispW = srcW * baseScale * clampedScale
            val dispH = srcH * baseScale * clampedScale
            val maxPanX = ((dispW - outF) / 2f).coerceAtLeast(0f)
            val maxPanY = ((dispH - outF) / 2f).coerceAtLeast(0f)

            val left = (outF - dispW) / 2f + normOffsetX.coerceIn(-1f, 1f) * maxPanX
            val top = (outF - dispH) / 2f + normOffsetY.coerceIn(-1f, 1f) * maxPanY

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(sourceBitmap, null, RectF(left, top, left + dispW, top + dispH), paint)
            if (sourceBitmap !== outBitmap) {
                sourceBitmap.recycle()
            }

            val dir = getAvatarsDir(context)
            val targetFile = File(dir, "user_avatar_${System.currentTimeMillis()}.webp")
            FileOutputStream(targetFile).use { fos ->
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                outBitmap.compress(format, 88, fos)
                fos.flush()
            }
            outBitmap.recycle()

            cleanupOldAvatars(dir, keepFile = targetFile)
            SavedAvatarResult(storedPath = targetFile.absolutePath, isGif = false)
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving cropped static avatar", e)
            null
        }
    }

    /**
     * Copies an animated GIF into the app's private filesDir/avatars directory
     * so it stays optimized, offline-safe, and independent of gallery permissions.
     */
    fun saveGifAvatar(
        context: Context,
        sourceUriOrPath: String
    ): SavedAvatarResult? {
        return try {
            val dir = getAvatarsDir(context)
            // If re-framing an already-stored internal GIF, reuse it cleanly without duplicating
            val existingFile = File(sourceUriOrPath)
            if (existingFile.exists() && existingFile.parentFile?.absolutePath == dir.absolutePath && existingFile.extension.equals("gif", ignoreCase = true)) {
                return SavedAvatarResult(storedPath = existingFile.absolutePath, isGif = true)
            }

            val targetFile = File(dir, "user_avatar_${System.currentTimeMillis()}.gif")
            val input = openStreamForSource(context, sourceUriOrPath) ?: return null
            var total = 0L
            input.use { stream ->
                FileOutputStream(targetFile).use { fos ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_GIF_BYTES) {
                            targetFile.delete()
                            return null
                        }
                        fos.write(buffer, 0, read)
                    }
                    fos.flush()
                }
            }

            cleanupOldAvatars(dir, keepFile = targetFile)
            SavedAvatarResult(storedPath = targetFile.absolutePath, isGif = true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving GIF avatar", e)
            null
        }
    }

    private val cleanupExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "RioAvatarCleanup").apply { isDaemon = true }
    }

    fun deleteStoredAvatars(context: Context) {
        val appContext = context.applicationContext
        cleanupExecutor.execute {
            try {
                val dir = getAvatarsDir(appContext)
                dir.listFiles()?.forEach { it.delete() }
            } catch (_: Exception) {}
        }
    }

    /**
     * Saves an optimized 640x640 cropped WebP (or animated GIF) cover image for a playlist
     * inside filesDir/playlist_covers/.
     */
    fun savePlaylistCover(
        context: Context,
        playlistId: String,
        sourceUriOrPath: String,
        scale: Float,
        normOffsetX: Float,
        normOffsetY: Float
    ): SavedAvatarResult? {
        val safePrefix = "pl_${playlistId.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_"
        val dir = getPlaylistCoversDir(context)

        return try {
            val isGif = isGifSource(context, sourceUriOrPath)
            if (isGif) {
                val existing = File(sourceUriOrPath)
                if (existing.exists() && existing.parentFile?.absolutePath == dir.absolutePath && existing.name.startsWith(safePrefix)) {
                    return SavedAvatarResult(storedPath = existing.absolutePath, isGif = true)
                }
                val targetFile = File(dir, "${safePrefix}${System.currentTimeMillis()}.gif")
                val input = openStreamForSource(context, sourceUriOrPath) ?: return null
                var total = 0L
                input.use { stream ->
                    FileOutputStream(targetFile).use { fos ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_GIF_BYTES) {
                                targetFile.delete()
                                return null
                            }
                            fos.write(buffer, 0, read)
                        }
                        fos.flush()
                    }
                }
                cleanupOldPlaylistCovers(dir, safePrefix, keepFile = targetFile)
                SavedAvatarResult(storedPath = targetFile.absolutePath, isGif = true)
            } else {
                val sourceBitmap = decodePreviewBitmap(context, sourceUriOrPath, MAX_DECODE_DIMENSION, useCache = false) ?: return null
                val outSize = OUTPUT_PLAYLIST_COVER_PX
                val outBitmap = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(outBitmap)

                val srcW = sourceBitmap.width.toFloat().coerceAtLeast(1f)
                val srcH = sourceBitmap.height.toFloat().coerceAtLeast(1f)
                val outF = outSize.toFloat()

                val clampedScale = scale.coerceIn(1f, 4f)
                val baseScale = max(outF / srcW, outF / srcH)
                val dispW = srcW * baseScale * clampedScale
                val dispH = srcH * baseScale * clampedScale
                val maxPanX = ((dispW - outF) / 2f).coerceAtLeast(0f)
                val maxPanY = ((dispH - outF) / 2f).coerceAtLeast(0f)

                val left = (outF - dispW) / 2f + normOffsetX.coerceIn(-1f, 1f) * maxPanX
                val top = (outF - dispH) / 2f + normOffsetY.coerceIn(-1f, 1f) * maxPanY

                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(sourceBitmap, null, RectF(left, top, left + dispW, top + dispH), paint)
                if (sourceBitmap !== outBitmap) {
                    sourceBitmap.recycle()
                }

                val targetFile = File(dir, "${safePrefix}${System.currentTimeMillis()}.webp")
                FileOutputStream(targetFile).use { fos ->
                    val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        @Suppress("DEPRECATION")
                        Bitmap.CompressFormat.WEBP
                    }
                    outBitmap.compress(format, 88, fos)
                    fos.flush()
                }
                outBitmap.recycle()

                cleanupOldPlaylistCovers(dir, safePrefix, keepFile = targetFile)
                SavedAvatarResult(storedPath = targetFile.absolutePath, isGif = false)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving playlist cover for $playlistId", e)
            null
        }
    }

    fun deletePlaylistCover(coverPath: String?) {
        if (coverPath.isNullOrBlank()) return
        cleanupExecutor.execute {
            try {
                val f = File(coverPath)
                if (f.exists() && f.parentFile?.name == PLAYLIST_COVERS_DIR) {
                    f.delete()
                }
            } catch (_: Exception) {}
        }
    }

    private fun cleanupOldPlaylistCovers(dir: File, prefix: String, keepFile: File) {
        dir.listFiles()?.forEach { file ->
            if (file.name.startsWith(prefix) && file.absolutePath != keepFile.absolutePath) {
                try { file.delete() } catch (_: Exception) {}
            }
        }
    }

    private fun cleanupOldAvatars(dir: File, keepFile: File) {
        dir.listFiles()?.forEach { file ->
            if (file.absolutePath != keepFile.absolutePath) {
                try { file.delete() } catch (_: Exception) {}
            }
        }
    }

    private fun resolveToUri(uriOrPath: String): Uri {
        return if (uriOrPath.startsWith("/")) {
            Uri.fromFile(File(uriOrPath))
        } else {
            uriOrPath.toUri()
        }
    }

    private fun createImageSource(context: Context, uriOrPath: String): ImageDecoder.Source? {
        return if (uriOrPath.startsWith("/")) {
            val f = File(uriOrPath)
            if (f.exists()) ImageDecoder.createSource(f) else null
        } else {
            val uri = uriOrPath.toUri()
            if (uri.scheme == "file" && uri.path != null) {
                val f = File(uri.path!!)
                if (f.exists()) ImageDecoder.createSource(f) else null
            } else {
                ImageDecoder.createSource(context.contentResolver, uri)
            }
        }
    }

    private fun openStreamForSource(context: Context, uriOrPath: String) =
        if (uriOrPath.startsWith("/")) {
            val f = File(uriOrPath)
            if (f.exists()) f.inputStream() else null
        } else {
            context.contentResolver.openInputStream(uriOrPath.toUri())
        }
}
