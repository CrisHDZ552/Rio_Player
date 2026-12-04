package com.example.rio_player.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs

/**
 * Real-time PCM audio processor for Media3 ExoPlayer supporting:
 * - Stereo / Mono output switching
 * - Classic L/R channel balance (-1f = Left only, 0f = Center, +1f = Right only)
 * - Dual-Ear Side Focus ("mirrorBalanceToBothEars"): focuses on the selected side of the track
 *   and sends it to BOTH headphones at balanced volume instead of muting the opposite ear.
 */
@OptIn(UnstableApi::class)
class StereoChannelAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var isMono: Boolean = false

    /** -1.0f (100% Left) .. 0.0f (Center) .. +1.0f (100% Right) */
    @Volatile
    var channelBalance: Float = 0f

    /**
     * When true, turning balance toward Left or Right isolates that channel of the song
     * and plays it in BOTH headphones instead of lowering the opposite earbud's volume.
     */
    @Volatile
    var mirrorBalanceToBothEars: Boolean = false

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        // Only intercept stereo PCM16 or PCM_FLOAT streams; pass everything else untouched
        if (inputAudioFormat.channelCount != 2) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT,
            C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val mono = isMono
        val bal = channelBalance.coerceIn(-1f, 1f)
        val mirrorBoth = mirrorBalanceToBothEars

        val outputBuffer = replaceOutputBuffer(remaining)

        // Fast pass-through when Stereo + Centered
        if (!mono && abs(bal) < 0.004f) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        // Precompute channel routing matrix:
        // outL = L * mLL + R * mLR
        // outR = L * mRL + R * mRR
        val mLL: Float
        val mLR: Float
        val mRL: Float
        val mRR: Float

        if (!mirrorBoth) {
            val gainL = if (bal > 0f) (1f - bal) else 1f
            val gainR = if (bal < 0f) (1f + bal) else 1f
            if (!mono) {
                // Classic Stereo Balance
                mLL = gainL
                mLR = 0f
                mRL = 0f
                mRR = gainR
            } else {
                // Classic Mono + Balance
                mLL = 0.5f * gainL
                mLR = 0.5f * gainL
                mRL = 0.5f * gainR
                mRR = 0.5f * gainR
            }
        } else {
            if (!mono) {
                // Stereo + Dual-Ear Side Focus:
                // Center stays pure stereo; moving left/right blends the focused side into BOTH ears
                if (bal < 0f) {
                    val t = -bal
                    mLL = 1f
                    mLR = 0f
                    mRL = t
                    mRR = 1f - t
                } else {
                    val t = bal
                    mLL = 1f - t
                    mLR = t
                    mRL = 0f
                    mRR = 1f
                }
            } else {
                // Mono + Dual-Ear Side Focus: weighted mono sum sent identically to both ears
                val wL = if (bal > 0f) (1f - bal) else 1f
                val wR = if (bal < 0f) (1f + bal) else 1f
                val invSum = 1f / (wL + wR)
                val cL = wL * invSum
                val cR = wR * invSum
                mLL = cL
                mLR = cR
                mRL = cL
                mRR = cR
            }
        }

        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                val frameCount = remaining / 4
                for (i in 0 until frameCount) {
                    val l = inputBuffer.getShort().toFloat()
                    val r = inputBuffer.getShort().toFloat()
                    val outL = (l * mLL + r * mLR).coerceIn(-32768f, 32767f).toInt().toShort()
                    val outR = (l * mRL + r * mRR).coerceIn(-32768f, 32767f).toInt().toShort()
                    outputBuffer.putShort(outL)
                    outputBuffer.putShort(outR)
                }
                // Copy any trailing partial bytes safely if ever present
                while (inputBuffer.hasRemaining()) {
                    outputBuffer.put(inputBuffer.get())
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                val frameCount = remaining / 8
                for (i in 0 until frameCount) {
                    val l = inputBuffer.getFloat()
                    val r = inputBuffer.getFloat()
                    val outL = (l * mLL + r * mLR).coerceIn(-1f, 1f)
                    val outR = (l * mRL + r * mRR).coerceIn(-1f, 1f)
                    outputBuffer.putFloat(outL)
                    outputBuffer.putFloat(outR)
                }
                while (inputBuffer.hasRemaining()) {
                    outputBuffer.put(inputBuffer.get())
                }
            }
            else -> {
                outputBuffer.put(inputBuffer)
            }
        }

        outputBuffer.flip()
    }
}
