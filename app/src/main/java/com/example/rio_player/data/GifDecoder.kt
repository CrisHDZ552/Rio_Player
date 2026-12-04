package com.example.rio_player.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.core.net.toUri
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Arrays
import kotlin.math.ceil
import kotlin.math.max

/**
 * Pure-Kotlin streaming GIF87a / GIF89a decoder.
 *
 * Designed specifically to replace Android's crash-prone and freeze-prone
 * AnimatedImageDrawable inside Jetpack Compose:
 * - Zero native AnimatedImageDrawable / RenderThread dependencies.
 * - Supports global & local color tables, transparency, interlacing,
 *   all 4 disposal methods (0..3), and per-frame delays.
 * - Downsamples large GIFs directly into compact double-buffered ARGB_8888 Bitmaps
 *   so memory usage stays tiny regardless of frame count.
 */
class GifDecoder private constructor(
    private val data: ByteArray,
    val sourceWidth: Int,
    val sourceHeight: Int,
    val outputWidth: Int,
    val outputHeight: Int,
    private val sampleSize: Int,
    private val gct: IntArray?,
    private val bgColor: Int,
    private val frames: List<FrameMeta>
) {
    private data class FrameMeta(
        val ix: Int,
        val iy: Int,
        val iw: Int,
        val ih: Int,
        val interlace: Boolean,
        val disposal: Int,
        val hasTransparency: Boolean,
        val transIndex: Int,
        val delayMs: Int,
        val lct: IntArray?,
        val lzwDataOffset: Int
    )

    val frameCount: Int get() = frames.size

    // Reusable buffers to keep per-frame allocations near zero
    private val canvasPixels = IntArray(outputWidth * outputHeight)
    private var previousPixels: IntArray? = null
    private val lzwPrefix = ShortArray(MAX_STACK_SIZE)
    private val lzwSuffix = ByteArray(MAX_STACK_SIZE)
    private val lzwPixelStack = ByteArray(MAX_STACK_SIZE + 1)
    private var mainScratchIndices = ByteArray(sourceWidth * sourceHeight)

    // Double-buffered Bitmaps so Compose can safely render one while the other decodes
    private val bitmapA: Bitmap = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
    private val bitmapB: Bitmap = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
    private var useBitmapA = true

    private var lastDecodedIndex: Int = -1
    @Volatile
    private var released: Boolean = false

    /**
     * Lock-free release: never blocks the Main Thread waiting for an in-flight decodeFrame(),
     * and avoids manual Bitmap.recycle() races with RenderThread (on Android 12+ ART's
     * NativeAllocationRegistry reclaims native bitmap memory safely once RenderThread finishes).
     */
    fun release() {
        released = true
    }

    fun isReleased(): Boolean = released

    fun getFrameDelayMs(index: Int): Int {
        if (frames.isEmpty()) return DEFAULT_FRAME_DELAY_MS
        val safeIdx = ((index % frames.size) + frames.size) % frames.size
        val raw = frames[safeIdx].delayMs
        return if (raw < 20) DEFAULT_FRAME_DELAY_MS else raw.coerceAtMost(5000)
    }

    /**
     * Decodes and composites frame [index], returning a ready-to-draw Bitmap, or null if released.
     * Note: Sequential playback (0, 1, 2, ..., 0, 1, ...) is O(1) per frame.
     */
    @Synchronized
    fun decodeFrame(index: Int): Bitmap {
        if (frames.isEmpty() || released) return bitmapA
        val targetIdx = ((index % frames.size) + frames.size) % frames.size

        // If jumping non-sequentially (e.g. restarting at 0), maintain accurate delta state
        if (targetIdx == 0) {
            lastDecodedIndex = -1
        } else if (lastDecodedIndex < 0 || targetIdx < lastDecodedIndex) {
            lastDecodedIndex = -1
            for (i in 0 until targetIdx) {
                if (released) return bitmapA
                compositeSingleFrame(i)
            }
        } else if (targetIdx > lastDecodedIndex + 1) {
            for (i in (lastDecodedIndex + 1) until targetIdx) {
                if (released) return bitmapA
                compositeSingleFrame(i)
            }
        }

        if (released) return bitmapA
        compositeSingleFrame(targetIdx)

        val targetBitmap = if (useBitmapA) bitmapA else bitmapB
        useBitmapA = !useBitmapA
        targetBitmap.setPixels(canvasPixels, 0, outputWidth, 0, 0, outputWidth, outputHeight)
        return targetBitmap
    }

    private fun compositeSingleFrame(index: Int) {
        val current = frames[index]
        val previous = if (index > 0 && lastDecodedIndex == index - 1) frames[index - 1] else null

        if (index == 0) {
            Arrays.fill(canvasPixels, if (current.hasTransparency) 0 else bgColor)
            previousPixels = null
        } else if (previous != null) {
            when (previous.disposal) {
                DISPOSAL_BACKGROUND -> {
                    val fillColor = if (current.hasTransparency) 0 else bgColor
                    clearRect(previous.ix, previous.iy, previous.iw, previous.ih, fillColor)
                }
                DISPOSAL_PREVIOUS -> {
                    previousPixels?.let { saved ->
                        System.arraycopy(saved, 0, canvasPixels, 0, canvasPixels.size)
                    }
                }
            }
        }

        // If THIS frame asks to restore to previous afterwards, snapshot the canvas right now
        if (current.disposal == DISPOSAL_PREVIOUS) {
            val backup = previousPixels ?: IntArray(canvasPixels.size).also { previousPixels = it }
            System.arraycopy(canvasPixels, 0, backup, 0, canvasPixels.size)
        }

        val activeColorTable = current.lct ?: gct
        if (activeColorTable != null && current.iw > 0 && current.ih > 0) {
            val npix = current.iw * current.ih
            if (mainScratchIndices.size < npix) {
                mainScratchIndices = ByteArray(npix)
            }
            decodeLzwPixels(current.lzwDataOffset, npix)
            blitFramePixels(current, activeColorTable)
        }

        lastDecodedIndex = index
    }

    private fun clearRect(ix: Int, iy: Int, iw: Int, ih: Int, color: Int) {
        val startX = (ix / sampleSize).coerceIn(0, outputWidth)
        val startY = (iy / sampleSize).coerceIn(0, outputHeight)
        val endX = ((ix + iw + sampleSize - 1) / sampleSize).coerceIn(startX, outputWidth)
        val endY = ((iy + ih + sampleSize - 1) / sampleSize).coerceIn(startY, outputHeight)
        for (y in startY until endY) {
            val rowOff = y * outputWidth
            Arrays.fill(canvasPixels, rowOff + startX, rowOff + endX, color)
        }
    }

    private fun blitFramePixels(frame: FrameMeta, colorTable: IntArray) {
        val iw = frame.iw
        val ih = frame.ih
        val ix = frame.ix
        val iy = frame.iy
        val hasTrans = frame.hasTransparency
        val transIdx = frame.transIndex
        val step = sampleSize

        var pass = 1
        var inc = 8
        var iline = 0

        for (srcY in 0 until ih) {
            val actualY = if (frame.interlace) {
                if (iline >= ih) {
                    pass++
                    when (pass) {
                        2 -> { iline = 4 }
                        3 -> { iline = 2; inc = 4 }
                        4 -> { iline = 1; inc = 2 }
                    }
                }
                val line = iline
                iline += inc
                line
            } else {
                srcY
            }

            val fullY = actualY + iy
            if (fullY < 0 || fullY >= sourceHeight) continue
            if (step > 1 && (fullY % step != 0)) continue
            val dstY = fullY / step
            if (dstY !in 0 until outputHeight) continue

            val srcRow = srcY * iw
            val dstRow = dstY * outputWidth

            // Step directly by `step` instead of checking modulo on every skipped pixel!
            val firstAlignedOffset = if (step <= 1) {
                0
            } else {
                val rem = ix % step
                if (rem == 0) 0 else (step - rem)
            }
            var srcX = firstAlignedOffset
            while (srcX < iw) {
                val fullX = srcX + ix
                if (fullX in 0 until sourceWidth) {
                    val dstX = fullX / step
                    if (dstX in 0 until outputWidth) {
                        val colorIdx = mainScratchIndices[srcRow + srcX].toInt() and 0xFF
                        if (!hasTrans || colorIdx != transIdx) {
                            if (colorIdx < colorTable.size) {
                                canvasPixels[dstRow + dstX] = colorTable[colorIdx]
                            }
                        }
                    }
                }
                srcX += step
            }
        }
    }

    /**
     * Standard GIF LZW decompression into [mainScratchIndices].
     * Strictly bounds-checked so malformed GIF frames never throw.
     */
    private fun decodeLzwPixels(startOffset: Int, npix: Int) {
        if (startOffset >= data.size) {
            Arrays.fill(mainScratchIndices, 0, npix, 0)
            return
        }

        var pos = startOffset
        val dataSize = data[pos++].toInt() and 0xFF
        if (dataSize < 1 || dataSize > 11) {
            Arrays.fill(mainScratchIndices, 0, npix, 0)
            return
        }

        val clear = 1 shl dataSize
        val endOfInfo = clear + 1
        var available = clear + 2
        var oldCode = NULL_CODE
        var codeSize = dataSize + 1
        var codeMask = (1 shl codeSize) - 1

        for (code in 0 until clear) {
            lzwPrefix[code] = 0
            lzwSuffix[code] = code.toByte()
        }

        var datum = 0
        var bits = 0
        var blockCount = 0
        var blockPos = 0
        var first = 0
        var top = 0
        var pi = 0

        var i = 0
        while (i < npix) {
            if (top == 0) {
                if (bits < codeSize) {
                    if (blockCount == 0) {
                        if (pos >= data.size) break
                        blockCount = data[pos++].toInt() and 0xFF
                        if (blockCount <= 0) break
                        blockPos = pos
                        pos = (pos + blockCount).coerceAtMost(data.size)
                        blockCount = pos - blockPos
                        if (blockCount <= 0) break
                    }
                    datum += (data[blockPos++].toInt() and 0xFF) shl bits
                    bits += 8
                    blockCount--
                    continue
                }

                var code = datum and codeMask
                datum = datum ushr codeSize
                bits -= codeSize

                if (code > available || code == endOfInfo) {
                    break
                }
                if (code == clear) {
                    codeSize = dataSize + 1
                    codeMask = (1 shl codeSize) - 1
                    available = clear + 2
                    oldCode = NULL_CODE
                    continue
                }
                if (oldCode == NULL_CODE) {
                    lzwPixelStack[top++] = lzwSuffix[code]
                    oldCode = code
                    first = code
                    continue
                }

                val inCode = code
                if (code == available) {
                    lzwPixelStack[top++] = first.toByte()
                    code = oldCode
                }
                while (code > clear && top < MAX_STACK_SIZE) {
                    lzwPixelStack[top++] = lzwSuffix[code]
                    code = lzwPrefix[code].toInt() and 0x0FFF
                }
                first = lzwSuffix[code].toInt() and 0xFF
                if (top < MAX_STACK_SIZE) {
                    lzwPixelStack[top++] = first.toByte()
                }
                if (available < MAX_STACK_SIZE) {
                    lzwPrefix[available] = oldCode.toShort()
                    lzwSuffix[available] = first.toByte()
                    available++
                    if ((available and codeMask) == 0 && available < MAX_STACK_SIZE) {
                        codeSize++
                        codeMask += available
                    }
                }
                oldCode = inCode
            }

            top--
            mainScratchIndices[pi++] = lzwPixelStack[top]
            i++
        }

        while (pi < npix) {
            mainScratchIndices[pi++] = 0
        }
    }

    companion object {
        private const val TAG = "GifDecoder"
        private const val MAX_STACK_SIZE = 4096
        private const val NULL_CODE = -1
        private const val DISPOSAL_BACKGROUND = 2
        private const val DISPOSAL_PREVIOUS = 3
        private const val DEFAULT_FRAME_DELAY_MS = 100
        private const val MAX_GIF_READ_BYTES = 20 * 1024 * 1024

        fun loadFromSource(
            context: Context,
            uriOrPath: String,
            maxDimension: Int = 360
        ): GifDecoder? {
            return try {
                val bytes = readSourceBytes(context, uriOrPath) ?: return null
                parse(bytes, maxDimension)
            } catch (e: Exception) {
                Log.w(TAG, "Failed loading GIF from $uriOrPath", e)
                null
            }
        }

        private fun readSourceBytes(context: Context, uriOrPath: String): ByteArray? {
            val input = if (uriOrPath.startsWith("/")) {
                val f = File(uriOrPath)
                if (f.exists()) f.inputStream() else null
            } else {
                val uri = uriOrPath.toUri()
                if (uri.scheme == "file" && uri.path != null) {
                    val f = File(uri.path!!)
                    if (f.exists()) f.inputStream() else null
                } else {
                    context.contentResolver.openInputStream(uri)
                }
            } ?: return null

            return input.use { stream ->
                val baos = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val n = stream.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > MAX_GIF_READ_BYTES) return null
                    baos.write(buf, 0, n)
                }
                baos.toByteArray()
            }
        }

        fun parse(data: ByteArray, maxDimension: Int = 360): GifDecoder? {
            if (data.size < 14) return null
            val sig = String(data, 0, 6, Charsets.US_ASCII)
            if (sig != "GIF87a" && sig != "GIF89a") return null

            var pos = 6
            val width = readUShortLE(data, pos); pos += 2
            val height = readUShortLE(data, pos); pos += 2
            if (width <= 0 || height <= 0 || width > 8192 || height > 8192) return null

            val packed = data[pos++].toInt() and 0xFF
            val hasGct = (packed and 0x80) != 0
            val gctSize = 2 shl (packed and 0x07)
            val bgIndex = data[pos++].toInt() and 0xFF
            pos++ // pixel aspect ratio

            val gct: IntArray? = if (hasGct) {
                val table = readColorTable(data, pos, gctSize) ?: return null
                pos += gctSize * 3
                table
            } else null

            val bgColor = if (gct != null && bgIndex < gct.size) gct[bgIndex] else 0

            val frames = mutableListOf<FrameMeta>()
            var pendingDisposal = 0
            var pendingTrans = false
            var pendingTransIdx = 0
            var pendingDelayMs = DEFAULT_FRAME_DELAY_MS

            var done = false
            while (!done && pos < data.size) {
                when (data[pos++].toInt() and 0xFF) {
                    0x2C -> { // Image Descriptor
                        if (pos + 9 > data.size) break
                        val ix = readUShortLE(data, pos); pos += 2
                        val iy = readUShortLE(data, pos); pos += 2
                        val iw = readUShortLE(data, pos); pos += 2
                        val ih = readUShortLE(data, pos); pos += 2
                        val imgPacked = data[pos++].toInt() and 0xFF
                        val hasLct = (imgPacked and 0x80) != 0
                        val interlace = (imgPacked and 0x40) != 0
                        val lctSize = 2 shl (imgPacked and 0x07)

                        val lct: IntArray? = if (hasLct) {
                            val table = readColorTable(data, pos, lctSize) ?: break
                            pos += lctSize * 3
                            table
                        } else null

                        if (pos >= data.size) break
                        val lzwDataOffset = pos
                        pos++ // LZW minimum code size
                        pos = skipSubBlocks(data, pos)

                        frames.add(
                            FrameMeta(
                                ix = ix,
                                iy = iy,
                                iw = iw,
                                ih = ih,
                                interlace = interlace,
                                disposal = pendingDisposal,
                                hasTransparency = pendingTrans,
                                transIndex = pendingTransIdx,
                                delayMs = pendingDelayMs,
                                lct = lct,
                                lzwDataOffset = lzwDataOffset
                            )
                        )
                        // Reset per-frame GCE defaults
                        pendingDisposal = 0
                        pendingTrans = false
                        pendingTransIdx = 0
                        pendingDelayMs = DEFAULT_FRAME_DELAY_MS
                    }
                    0x21 -> { // Extension
                        if (pos >= data.size) break
                        val label = data[pos++].toInt() and 0xFF
                        if (label == 0xF9 && pos + 5 <= data.size) {
                            val blockSize = data[pos++].toInt() and 0xFF
                            if (blockSize >= 4 && pos + blockSize <= data.size) {
                                val gcePacked = data[pos].toInt() and 0xFF
                                pendingDisposal = (gcePacked and 0x1C) shr 2
                                pendingTrans = (gcePacked and 0x01) != 0
                                val delayCs = readUShortLE(data, pos + 1)
                                pendingDelayMs = delayCs * 10
                                pendingTransIdx = data[pos + 3].toInt() and 0xFF
                                pos += blockSize
                                // Skip trailing terminator (or extra sub-blocks if non-standard)
                                pos = skipSubBlocks(data, pos)
                            } else {
                                pos = skipSubBlocks(data, (pos - 1).coerceAtLeast(0))
                            }
                        } else {
                            pos = skipSubBlocks(data, pos)
                        }
                    }
                    0x3B -> { // Trailer
                        done = true
                    }
                    0x00 -> {
                        // Padding byte; keep scanning
                    }
                    else -> {
                        // Unknown stray byte; safely terminate
                        done = true
                    }
                }
            }

            if (frames.isEmpty()) return null

            val maxSide = max(width, height)
            val sampleSize = if (maxSide > maxDimension && maxDimension > 0) {
                ceil(maxSide.toDouble() / maxDimension.toDouble()).toInt().coerceAtLeast(1)
            } else 1
            val outW = ((width + sampleSize - 1) / sampleSize).coerceAtLeast(1)
            val outH = ((height + sampleSize - 1) / sampleSize).coerceAtLeast(1)

            return GifDecoder(
                data = data,
                sourceWidth = width,
                sourceHeight = height,
                outputWidth = outW,
                outputHeight = outH,
                sampleSize = sampleSize,
                gct = gct,
                bgColor = bgColor,
                frames = frames
            )
        }

        private fun readUShortLE(data: ByteArray, offset: Int): Int {
            if (offset + 1 >= data.size) return 0
            return (data[offset].toInt() and 0xFF) or ((data[offset + 1].toInt() and 0xFF) shl 8)
        }

        private fun readColorTable(data: ByteArray, offset: Int, count: Int): IntArray? {
            val byteLen = count * 3
            if (offset + byteLen > data.size) return null
            val table = IntArray(count)
            var p = offset
            for (i in 0 until count) {
                val r = data[p++].toInt() and 0xFF
                val g = data[p++].toInt() and 0xFF
                val b = data[p++].toInt() and 0xFF
                table[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
            return table
        }

        private fun skipSubBlocks(data: ByteArray, startPos: Int): Int {
            var pos = startPos
            while (pos < data.size) {
                val blockSize = data[pos++].toInt() and 0xFF
                if (blockSize == 0) break
                pos = (pos + blockSize).coerceAtMost(data.size)
            }
            return pos
        }
    }
}
