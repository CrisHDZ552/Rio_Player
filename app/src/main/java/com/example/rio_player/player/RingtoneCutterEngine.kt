package com.example.rio_player.player

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import com.example.rio_player.ui.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

sealed class RingtoneCutResult {
    data class Success(
        val mediaUri: Uri,
        val displayFileName: String,
        val durationSeconds: Int
    ) : RingtoneCutResult()

    data class Failure(val message: String) : RingtoneCutResult()
}

/**
 * Real Android local audio Ringtone Cutter engine.
 * - Uses zero-loss MediaExtractor + MediaMuxer direct stream copy for M4A/AAC tracks.
 * - Uses MediaCodec PCM decode -> valid RIFF WAV writer for MP3/OGG/FLAC/WAV tracks so
 *   every local format trims reliably without OEM MediaCodec encoder bugs.
 * - Saves directly into `/Ringtones` via MediaStore (`IS_RINGTONE = 1`).
 */
object RingtoneCutterEngine {

    suspend fun trimAndSaveAsRingtone(
        context: Context,
        song: Song,
        startMs: Long,
        endMs: Long,
        ringtoneTitle: String
    ): RingtoneCutResult = withContext(Dispatchers.IO) {
        val safeStartMs = startMs.coerceAtLeast(0L)
        val safeEndMs = endMs.coerceAtLeast(safeStartMs + 1000L)
        val durationSec = ((safeEndMs - safeStartMs) / 1000L).toInt().coerceAtLeast(1)

        val sourceUri = SongFileManager.resolveSourceUri(song)
            ?: return@withContext RingtoneCutResult.Failure("Solo se pueden cortar archivos de audio locales.")

        val cleanTitle = ringtoneTitle.trim()
            .ifBlank { "${song.title} (Tono)" }
            .replace(Regex("[^\\p{L}\\p{N}._\\- ()]"), "_")
            .take(64)

        val tempDir = File(context.cacheDir, "ringtone_work").apply { if (!exists()) mkdirs() }
        var tempOutFile: File? = null
        try {
            val extractor = MediaExtractor()
            try {
                if (sourceUri.scheme == "file" && !sourceUri.path.isNullOrBlank()) {
                    extractor.setDataSource(sourceUri.path!!)
                } else {
                    extractor.setDataSource(context, sourceUri, null)
                }

                var audioTrackIndex = -1
                var inputFormat: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        inputFormat = fmt
                        break
                    }
                }
                if (audioTrackIndex < 0 || inputFormat == null) {
                    return@withContext RingtoneCutResult.Failure("No se encontró pista de audio válida en el archivo.")
                }

                val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: ""
                val startUs = safeStartMs * 1000L
                val endUs = safeEndMs * 1000L

                val (outFile, outExt, outMime) = if (mime.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true)) {
                    val m4aFile = File(tempDir, "cut_${System.currentTimeMillis()}.m4a")
                    tempOutFile = m4aFile
                    val muxedOk = copyAudioWithMuxer(extractor, audioTrackIndex, inputFormat, startUs, endUs, m4aFile)
                    if (muxedOk && m4aFile.length() > 1024L) {
                        Triple(m4aFile, "m4a", "audio/mp4")
                    } else {
                        m4aFile.delete()
                        val wavFile = File(tempDir, "cut_${System.currentTimeMillis()}.wav")
                        tempOutFile = wavFile
                        decodeSegmentToWav(extractor, audioTrackIndex, inputFormat, startUs, endUs, wavFile)
                        Triple(wavFile, "wav", "audio/wav")
                    }
                } else {
                    val wavFile = File(tempDir, "cut_${System.currentTimeMillis()}.wav")
                    tempOutFile = wavFile
                    decodeSegmentToWav(extractor, audioTrackIndex, inputFormat, startUs, endUs, wavFile)
                    Triple(wavFile, "wav", "audio/wav")
                }

                if (!outFile.exists() || outFile.length() <= 1024L) {
                    return@withContext RingtoneCutResult.Failure("No se pudo generar el fragmento de audio.")
                }

                val savedFileName = "$cleanTitle.$outExt"
                val savedUri = insertIntoMediaStoreRingtones(
                    context = context,
                    sourceFile = outFile,
                    displayName = savedFileName,
                    title = cleanTitle,
                    artist = song.artist,
                    mimeType = outMime,
                    durationMs = safeEndMs - safeStartMs
                ) ?: return@withContext RingtoneCutResult.Failure("No se pudo guardar el tono en /Ringtones.")

                RingtoneCutResult.Success(
                    mediaUri = savedUri,
                    displayFileName = savedFileName,
                    durationSeconds = durationSec
                )
            } finally {
                runCatching { extractor.release() }
            }
        } catch (e: Exception) {
            RingtoneCutResult.Failure("Error al cortar audio: ${e.message ?: "formato no compatible"}")
        } finally {
            runCatching { tempOutFile?.delete() }
        }
    }

    private fun copyAudioWithMuxer(
        extractor: MediaExtractor,
        trackIndex: Int,
        format: MediaFormat,
        startUs: Long,
        endUs: Long,
        outFile: File
    ): Boolean {
        var muxer: MediaMuxer? = null
        return try {
            extractor.selectTrack(trackIndex)
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxTrack = muxer.addTrack(format)
            muxer.start()

            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            var basePtsUs = -1L

            while (true) {
                info.offset = 0
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs > endUs) break
                if (sampleTimeUs >= startUs) {
                    if (basePtsUs < 0L) basePtsUs = sampleTimeUs
                    info.size = sampleSize
                    info.presentationTimeUs = (sampleTimeUs - basePtsUs).coerceAtLeast(0L)
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(muxTrack, buffer, info)
                }
                extractor.advance()
            }
            muxer.stop()
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { muxer?.release() }
        }
    }

    private fun decodeSegmentToWav(
        extractor: MediaExtractor,
        trackIndex: Int,
        inputFormat: MediaFormat,
        startUs: Long,
        endUs: Long,
        wavFile: File
    ) {
        val mime = inputFormat.getString(MediaFormat.KEY_MIME)
            ?: throw IllegalStateException("MIME desconocido")
        var sampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
            inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        } else 44100
        var channelCount = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
            inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        } else 2

        extractor.selectTrack(trackIndex)
        extractor.seekTo((startUs - 500_000L).coerceAtLeast(0L), MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

        val codec = MediaCodec.createDecoderByType(mime)
        var totalPcmBytes = 0L

        FileOutputStream(wavFile).use { fos ->
            // Reserve 44-byte RIFF WAV header
            fos.write(ByteArray(44))

            try {
                codec.configure(inputFormat, null, null, 0)
                codec.start()

                val bufferInfo = MediaCodec.BufferInfo()
                var sawInputEos = false
                var sawOutputEos = false
                var idleIterations = 0

                while (!sawOutputEos && idleIterations < 200) {
                    if (!sawInputEos) {
                        val inIdx = codec.dequeueInputBuffer(10_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                val sampleSize = extractor.readSampleData(inBuf, 0)
                                val samplePtsUs = extractor.sampleTime
                                if (sampleSize < 0 || samplePtsUs > endUs + 250_000L) {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    sawInputEos = true
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, sampleSize, samplePtsUs, 0)
                                    extractor.advance()
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val outFmt = codec.outputFormat
                            if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            }
                            if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            }
                        }
                        outIdx >= 0 -> {
                            idleIterations = 0
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && bufferInfo.size > 0) {
                                val ptsUs = bufferInfo.presentationTimeUs
                                if (ptsUs in startUs..endUs) {
                                    outBuf.position(bufferInfo.offset)
                                    outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                    val chunk = ByteArray(bufferInfo.size)
                                    outBuf.get(chunk)
                                    fos.write(chunk)
                                    totalPcmBytes += chunk.size
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                sawOutputEos = true
                            }
                        }
                        else -> idleIterations++
                    }
                }
            } finally {
                runCatching { codec.stop() }
                runCatching { codec.release() }
            }
        }

        // Write proper 44-byte PCM WAV header
        writeWavHeader(wavFile, totalPcmBytes, sampleRate, channelCount)
    }

    private fun writeWavHeader(file: File, pcmDataLen: Long, sampleRate: Int, channels: Int) {
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalDataLen = pcmDataLen + 36L

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen.toInt())
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmDataLen.toInt())
        }.array()

        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0L)
            raf.write(header)
        }
    }

    private fun insertIntoMediaStoreRingtones(
        context: Context,
        sourceFile: File,
        displayName: String,
        title: String,
        artist: String,
        mimeType: String,
        durationMs: Long
    ): Uri? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Audio.Media.TITLE, title)
            put(MediaStore.Audio.Media.ARTIST, artist)
            put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
            put(MediaStore.Audio.Media.DURATION, durationMs)
            put(MediaStore.Audio.Media.IS_RINGTONE, 1)
            put(MediaStore.Audio.Media.IS_MUSIC, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_RINGTONES + "/")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out, bufferSize = 32 * 1024)
                }
            } ?: throw IllegalStateException("No se pudo abrir flujo de escritura")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val finish = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                resolver.update(uri, finish, null, null)
            }
            uri
        } catch (_: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    fun canWriteSystemRingtone(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.System.canWrite(context)
        } else {
            true
        }
    }

    fun openWriteSettingsPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun setAsDefaultRingtone(context: Context, ringtoneUri: Uri): Boolean {
        if (!canWriteSystemRingtone(context)) return false
        return runCatching {
            RingtoneManager.setActualDefaultRingtoneUri(
                context,
                RingtoneManager.TYPE_RINGTONE,
                ringtoneUri
            )
            true
        }.getOrDefault(false)
    }
}
