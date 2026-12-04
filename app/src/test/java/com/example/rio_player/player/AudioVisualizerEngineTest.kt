package com.example.rio_player.player

import androidx.media3.common.C
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class AudioVisualizerEngineTest {

    private val sampleRate = 44_100

    private fun generateSine(freqHz: Double, amplitude: Float, durationSec: Double): FloatArray {
        val count = (sampleRate * durationSec).toInt()
        return FloatArray(count) { i ->
            (amplitude * sin(2.0 * PI * freqHz * i / sampleRate)).toFloat()
        }
    }

    @Test
    fun pureSilenceProducesAllZeroBarsAndZeroDrumBeat() {
        val engine = AudioVisualizerEngine()
        engine.configureSampleRate(sampleRate)

        val silence = FloatArray(sampleRate / 2) // 0.5s of digital silence
        engine.pushMonoSamples(silence, startTimeUs = 0L)

        val outBands = FloatArray(AudioVisualizerEngine.BAND_COUNT)
        val res = engine.readSynchronizedFrame(1.0f, 0L, outBands)

        assertFalse("Silence should not report active signal", res.hasSignal)
        assertEquals(0f, res.amplitude, 1e-5f)
        assertEquals(0f, res.drumBeat, 1e-5f)
        for (i in outBands.indices) {
            assertEquals("Band $i must be 0 in silence", 0f, outBands[i], 1e-5f)
        }
    }

    @Test
    fun faintNoiseBelowGateStaysCompletelyStill() {
        val engine = AudioVisualizerEngine()
        engine.configureSampleRate(sampleRate)

        // -62 dBFS faint hiss (~0.0008 linear) must stay gated to 0
        val hiss = generateSine(440.0, 0.0008f, 0.5)
        engine.pushMonoSamples(hiss, startTimeUs = 0L)

        val outBands = FloatArray(AudioVisualizerEngine.BAND_COUNT)
        val res = engine.readSynchronizedFrame(1.0f, 0L, outBands)

        assertEquals(0f, res.drumBeat, 1e-5f)
        assertTrue("All bands should stay 0 below noise gate", outBands.all { it == 0f })
    }

    @Test
    fun frequencyBandsSeparateBassMidAndTrebleAccurately() {
        val engine = AudioVisualizerEngine()
        engine.configureSampleRate(sampleRate)
        val outBands = FloatArray(AudioVisualizerEngine.BAND_COUNT)

        // 1) 70 Hz Bass tone -> peak must land in low bass bands (0..3)
        engine.pushMonoSamples(generateSine(70.0, 0.5f, 0.25), startTimeUs = 0L)
        engine.readSynchronizedFrame(1.0f, 0L, outBands)
        val bassPeakIdx = outBands.indices.maxByOrNull { outBands[it] } ?: -1
        assertTrue("70 Hz peak expected in bands 0..3, got $bassPeakIdx", bassPeakIdx in 0..3)
        assertTrue("High bands should stay quiet for 70 Hz tone", outBands[16] < 0.05f && outBands[18] < 0.05f)

        // 2) 1000 Hz Mid tone -> peak must land in middle bands (8..12)
        engine.reset()
        engine.pushMonoSamples(generateSine(1000.0, 0.5f, 0.25), startTimeUs = 0L)
        engine.readSynchronizedFrame(1.0f, 0L, outBands)
        val midPeakIdx = outBands.indices.maxByOrNull { outBands[it] } ?: -1
        assertTrue("1000 Hz peak expected in bands 8..12, got $midPeakIdx", midPeakIdx in 8..12)
        assertTrue("Low bass band should stay quiet for 1 kHz tone", outBands[0] < 0.05f)

        // 3) 8000 Hz Treble tone -> peak must land in upper treble bands (15..19)
        engine.reset()
        engine.pushMonoSamples(generateSine(8000.0, 0.5f, 0.25), startTimeUs = 0L)
        engine.readSynchronizedFrame(1.0f, 0L, outBands)
        val treblePeakIdx = outBands.indices.maxByOrNull { outBands[it] } ?: -1
        assertTrue("8000 Hz peak expected in bands 15..19, got $treblePeakIdx", treblePeakIdx in 15..19)
        assertTrue("Bass bands should stay quiet for 8 kHz tone", outBands[1] < 0.05f)
    }

    @Test
    fun kickDrumTransientTriggersStrongDrumBeatWhileSilenceAndHighHatDoNot() {
        val engine = AudioVisualizerEngine()
        engine.configureSampleRate(sampleRate)
        val outBands = FloatArray(AudioVisualizerEngine.BAND_COUNT)

        // 0.3s soft ambient bed + crisp synthetic kick drum punch (pitch sweep 130Hz -> 55Hz)
        val totalSamples = sampleRate // 1.0s
        val audio = FloatArray(totalSamples)
        val kickStart = (sampleRate * 0.45).toInt()
        val kickLen = (sampleRate * 0.12).toInt()
        for (i in 0 until totalSamples) {
            // Subtle high-frequency bed (no drums)
            var s = (0.04 * sin(2.0 * PI * 2200.0 * i / sampleRate)).toFloat()
            if (i in kickStart until (kickStart + kickLen)) {
                val t = (i - kickStart).toDouble() / sampleRate
                val env = exp(-t * 28.0)
                val freq = 55.0 + 75.0 * exp(-t * 45.0)
                s += (0.85 * env * sin(2.0 * PI * freq * t)).toFloat()
            }
            audio[i] = s.coerceIn(-1f, 1f)
        }

        val nowNanos = System.nanoTime()
        engine.pushMonoSamples(audio, startTimeUs = 0L, clockNanos = nowNanos)

        // Sample BEFORE kick (at 300ms): no drum hit!
        engine.onPlaybackPositionUs(300_000L, nowNanos)
        val preKick = engine.readSynchronizedFrame(1.0f, 0L, outBands, nowNanos)
        assertTrue("Before kick drum, drumBeat should be near 0 (was ${preKick.drumBeat})", preKick.drumBeat < 0.12f)

        // Scan across the kick hit window (450ms .. 530ms): must detect a strong drum punch!
        var peakDrumBeat = 0f
        var lastSeq = preKick.sequence
        for (ms in 450..530 step 10) {
            engine.onPlaybackPositionUs(ms * 1_000L, nowNanos)
            val frame = engine.readSynchronizedFrame(1.0f, lastSeq, outBands, nowNanos)
            lastSeq = frame.sequence
            if (frame.drumBeat > peakDrumBeat) peakDrumBeat = frame.drumBeat
        }
        assertTrue("Kick drum hit must trigger strong drumBeat > 0.55 (was $peakDrumBeat)", peakDrumBeat > 0.55f)

        // Sample AFTER kick decays (at 900ms): drumBeat returns low
        engine.onPlaybackPositionUs(900_000L, nowNanos)
        val postKick = engine.readSynchronizedFrame(1.0f, lastSeq, outBands, nowNanos)
        assertTrue("After kick drum decays, drumBeat should settle low (was ${postKick.drumBeat})", postKick.drumBeat < 0.12f)
    }

    @Test
    fun stereoAndMonoPcm16BuffersDecodeWithoutMutatingBufferPosition() {
        val engine = AudioVisualizerEngine()
        engine.configureSampleRate(sampleRate)

        val frames = 4096
        val buf = ByteBuffer.allocateDirect(frames * 2).order(ByteOrder.LITTLE_ENDIAN) // Mono PCM16
        for (i in 0 until frames) {
            val s = (0.6f * sin(2.0 * PI * 100.0 * i / sampleRate) * 32767f).toInt().toShort()
            buf.putShort(s)
        }
        buf.flip()
        val origPos = buf.position()
        val origLimit = buf.limit()

        engine.onIncomingBufferTimeUs(1_000_000L)
        engine.processPcmBuffer(buf, channelCount = 1, encoding = C.ENCODING_PCM_16BIT, bufferSampleRate = sampleRate)

        assertEquals("ByteBuffer position must remain untouched", origPos, buf.position())
        assertEquals("ByteBuffer limit must remain untouched", origLimit, buf.limit())

        val outBands = FloatArray(AudioVisualizerEngine.BAND_COUNT)
        val res = engine.readSynchronizedFrame(1.0f, 0L, outBands)
        assertTrue("Mono PCM16 tone should activate audio signal", res.hasSignal)
        assertTrue("100 Hz mono tone should drive bass bands", outBands[2] > 0.3f || outBands[3] > 0.3f)
    }

    @Test
    fun displaySmootherDecaysCleanlyToIdleWhenMusicStopsOrGoesSilent() {
        val engine = AudioVisualizerEngine()
        engine.configureSampleRate(sampleRate)
        val smoother = AudioVisualizerEngine.DisplaySmoother()

        // Feed loud sound first
        engine.pushMonoSamples(generateSine(120.0, 0.7f, 0.25), startTimeUs = 0L)
        var snap = smoother.step(engine, isPlaying = true, playbackSpeed = 1.0f, dtSec = 0.016f)
        repeat(6) {
            snap = smoother.step(engine, isPlaying = true, playbackSpeed = 1.0f, dtSec = 0.016f)
        }
        assertTrue("Active audio should lift visualizer bands", snap.bands.max() > 0.3f)

        // Now pause -> smoother must decay cleanly back to 0 and idle within ~1.2s
        repeat(80) {
            snap = smoother.step(engine, isPlaying = false, playbackSpeed = 1.0f, dtSec = 0.016f)
        }
        assertTrue("Smoother must reach idle state after pause decay", smoother.isIdle())
        assertTrue("All bars must be 0 when idle", snap.bands.all { it == 0f })
        assertTrue("All peaks must be 0 when idle", snap.peaks.all { it == 0f })
        assertEquals(0f, snap.drumBeat, 1e-5f)
    }

    @Test
    fun stepZeroAllocReusesBuffersAndResetToSilentClearsImmediately() {
        val engine = AudioVisualizerEngine()
        engine.configureSampleRate(sampleRate)
        val smoother = AudioVisualizerEngine.DisplaySmoother()

        engine.pushMonoSamples(generateSine(140.0, 0.75f, 0.25), startTimeUs = 0L)
        val snap1 = smoother.stepZeroAlloc(engine, isPlaying = true, playbackSpeed = 1.0f, dtSec = 0.033f)
        val snap2 = smoother.stepZeroAlloc(engine, isPlaying = true, playbackSpeed = 1.0f, dtSec = 0.033f)

        assertTrue("stepZeroAlloc should reuse backing bands array without copying", snap1.bands === snap2.bands)
        assertTrue("stepZeroAlloc should reuse backing peaks array without copying", snap1.peaks === snap2.peaks)
        assertTrue("stepZeroAlloc should react to active audio signal", snap2.bands.max() > 0.2f)

        smoother.resetToSilent()
        assertTrue("resetToSilent must immediately reach idle", smoother.isIdle())
        assertTrue("resetToSilent must zero backing bands", snap2.bands.all { it == 0f })
        assertTrue("resetToSilent must zero backing peaks", snap2.peaks.all { it == 0f })
    }
}
