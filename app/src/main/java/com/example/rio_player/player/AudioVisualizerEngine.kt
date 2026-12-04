package com.example.rio_player.player

import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Immutable UI snapshot sampled at 60fps for visualizers (LED equalizer bars, stage bars, and
 * drum-beat-reactive vinyl/emblem pulsing). All values are normalized in 0f..1f and drop cleanly
 * to 0f during real silence or pause.
 */
@Immutable
class AudioVisualizerSnapshot(
    val bands: FloatArray = FloatArray(BAND_COUNT),
    val peaks: FloatArray = FloatArray(BAND_COUNT),
    val amplitude: Float = 0f,
    val bassLevel: Float = 0f,
    val drumBeat: Float = 0f,
    val hasSignal: Boolean = false
) {
    companion object {
        const val BAND_COUNT = 20
        val SILENT = AudioVisualizerSnapshot()
    }
}

/**
 * Real-time DSP spectrum & drum/kick beat analyzer operating directly on decoded PCM frames.
 *
 * Features:
 * - Zero-allocation 2048-point radix-2 FFT with Hann window & 512-sample hop (~11ms @ 44.1/48kHz)
 * - 20 logarithmically spaced frequency bands (35 Hz .. 16.5 kHz) using Parseval band RMS
 * - True silence noise gate (-54 dBFS broadband / -52 dBFS per band) so bars stay 100% still in silence
 * - Bounded auto-gain control so both quiet acoustic tracks and loud mastered tracks animate cleanly
 * - Dedicated kick/drum onset detector (42-135 Hz sub/kick + 135-260 Hz snare punch + 140 Hz biquad LPF)
 *   using half-wave rectified transient flux + adaptive local energy ratio
 * - Timestamped 256-frame ring buffer synchronized with Media3 AudioSink playback head position
 *   so visual bars and vinyl drum thumps align accurately with audible sound (even with AudioTrack
 *   and Bluetooth buffering latency, seeks, or playback speed changes).
 */
class AudioVisualizerEngine {

    /**
     * Enables/disables real-time 2048-point FFT audio analysis on the ExoPlayer audio thread.
     * Kept `true` by default for unit tests; the UI toggles this to `false` whenever the
     * full-screen player is closed, backgrounded, or visualizers are disabled to save CPU & heat.
     */
    @Volatile
    var isAnalysisActive: Boolean = true

    private class AnalyzedFrame {
        var timeUs: Long = C.TIME_UNSET
        var sequence: Long = 0L
        val bands = FloatArray(BAND_COUNT)
        var amplitude: Float = 0f
        var bassLevel: Float = 0f
        var drumBeat: Float = 0f
    }

    // Audio-thread analysis state (single producer: ExoPlayer audio renderer thread)
    private var sampleRate: Int = 44_100
    private val pcmRing = FloatArray(FFT_SIZE)
    private var pcmWritePos: Int = 0
    private var samplesSinceLastHop: Int = 0
    private var totalFramesAnalyzed: Int = 0
    private var hopSumSq: Double = 0.0
    private var lpfHopSumSq: Double = 0.0

    // 2nd-order Butterworth Low-Pass Filter (~140 Hz) for snappy time-domain kick drum envelope
    private var b0 = 0f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var lpfZ1 = 0f
    private var lpfZ2 = 0f

    // Precomputed FFT scratch buffers & tables (zero GC allocations during playback)
    private val fftRe = FloatArray(FFT_SIZE)
    private val fftIm = FloatArray(FFT_SIZE)
    private val magSq = FloatArray(FFT_SIZE / 2 + 1)
    private val hannWindow = FloatArray(FFT_SIZE)
    private val bitReversed = IntArray(FFT_SIZE)
    private val cosTable = FloatArray(FFT_SIZE / 2)
    private val sinTable = FloatArray(FFT_SIZE / 2)

    // Precomputed fractional bin boundaries for the 20 log-spaced bands
    private val bandLowBin = FloatArray(BAND_COUNT)
    private val bandHighBin = FloatArray(BAND_COUNT)
    private val bandTiltDb = FloatArray(BAND_COUNT)
    private val scratchOutBands = FloatArray(BAND_COUNT)
    private val scratchBandDbs = FloatArray(BAND_COUNT)
    private var kickBinStart = 2
    private var kickBinEnd = 6
    private var snareBinStart = 6
    private var snareBinEnd = 12

    // Adaptive gain & drum beat detector state (audio thread)
    private var agcRefTopDb: Float = DEFAULT_TOP_DB
    private var prevDrumEnergy: Float = 0f
    private var avgDrumEnergy: Float = 0.015f
    private var hopsSinceLastBeat: Int = 20
    private var lastBeatPeakRatio: Float = 1f

    // Presentation timestamp cursor on audio thread
    @Volatile
    private var pendingIncomingPtsUs: Long = C.TIME_UNSET
    private var lastIncomingPtsUs: Long = C.TIME_UNSET
    private var sampleCursorTimeUs: Long = C.TIME_UNSET

    // Playback clock anchor updated from AudioSink.getCurrentPositionUs() on playback thread
    @Volatile
    private var lastPlaybackPosUs: Long = C.TIME_UNSET
    @Volatile
    private var lastPlaybackClockNanos: Long = 0L
    @Volatile
    private var lastWriteClockNanos: Long = 0L
    @Volatile
    private var playbackGain: Float = 1.0f

    // Timestamped ring buffer shared between audio producer thread and UI consumer thread
    private val ringLock = Any()
    private val ring = Array(RING_CAPACITY) { AnalyzedFrame() }
    private var ringWriteIndex: Int = 0
    private var ringCount: Int = 0
    private var frameSeqCounter: Long = 0L

    // Latest scalar RMS amplitude (for backward compatibility with liveAudioAmplitude Flow)
    @Volatile
    var liveAmplitude: Float = 0f
        private set

    init {
        initFftTables()
        configureSampleRate(44_100)
    }

    private fun initFftTables() {
        val nMinus1 = (FFT_SIZE - 1).toDouble()
        for (i in 0 until FFT_SIZE) {
            hannWindow[i] = (0.5 * (1.0 - cos(2.0 * PI * i / nMinus1))).toFloat()
        }
        val bits = Integer.numberOfTrailingZeros(FFT_SIZE)
        for (i in 0 until FFT_SIZE) {
            var rev = 0
            var x = i
            for (b in 0 until bits) {
                rev = (rev shl 1) or (x and 1)
                x = x ushr 1
            }
            bitReversed[i] = rev
        }
        for (i in 0 until FFT_SIZE / 2) {
            val angle = -2.0 * PI * i / FFT_SIZE
            cosTable[i] = cos(angle).toFloat()
            sinTable[i] = sin(angle).toFloat()
        }
    }

    fun configureSampleRate(newSampleRate: Int) {
        val sr = newSampleRate.coerceIn(8_000, 192_000)
        sampleRate = sr

        // Compute 2nd-order Butterworth LPF coefficients at fc = 140 Hz
        val fc = min(140.0, sr * 0.25)
        val k = kotlin.math.tan(PI * fc / sr)
        val norm = 1.0 / (1.0 + sqrt(2.0) * k + k * k)
        b0 = (k * k * norm).toFloat()
        b1 = (2.0 * b0).toFloat()
        b2 = b0
        a1 = (2.0 * (k * k - 1.0) * norm).toFloat()
        a2 = ((1.0 - sqrt(2.0) * k + k * k) * norm).toFloat()
        lpfZ1 = 0f
        lpfZ2 = 0f

        // Compute 20 logarithmically spaced frequency bands from 35 Hz to min(16.5 kHz, 0.46 * sr)
        val binHz = sr.toDouble() / FFT_SIZE.toDouble()
        val maxBin = (FFT_SIZE / 2 - 1).toFloat()
        val fMin = 35.0
        val fMax = min(16_500.0, sr * 0.46).coerceAtLeast(fMin * 4.0)
        val ratio = (fMax / fMin).pow(1.0 / BAND_COUNT.toDouble())

        for (i in 0 until BAND_COUNT) {
            val fLo = fMin * ratio.pow(i.toDouble())
            val fHi = fMin * ratio.pow((i + 1).toDouble())
            val loBin = (fLo / binHz).toFloat().coerceIn(1f, maxBin - 0.5f)
            val hiBin = max(loBin + 0.5f, (fHi / binHz).toFloat()).coerceIn(loBin + 0.5f, maxBin)
            bandLowBin[i] = loBin
            bandHighBin[i] = hiBin

            // Gentle perceptual tilt: keep bass accurate while giving upper treble (+4 dB air lift)
            // natural presence since most music rolls off slightly steeper than pure pink noise > 4 kHz
            val t = i.toFloat() / (BAND_COUNT - 1).toFloat()
            bandTiltDb[i] = t * t * 4.5f
        }

        kickBinStart = max(1, floor(42.0 / binHz).toInt())
        kickBinEnd = max(kickBinStart + 1, floor(135.0 / binHz).toInt()).coerceAtMost(FFT_SIZE / 2 - 1)
        snareBinStart = max(kickBinEnd, floor(135.0 / binHz).toInt())
        snareBinEnd = max(snareBinStart + 1, floor(260.0 / binHz).toInt()).coerceAtMost(FFT_SIZE / 2 - 1)
    }

    /** Called by AudioSink wrapper when a new input buffer arrives with its media presentation timestamp. */
    fun onIncomingBufferTimeUs(presentationTimeUs: Long) {
        if (presentationTimeUs != C.TIME_UNSET && presentationTimeUs != lastIncomingPtsUs) {
            lastIncomingPtsUs = presentationTimeUs
            pendingIncomingPtsUs = presentationTimeUs
        }
    }

    /** Called from AudioSink.getCurrentPositionUs() on ExoPlayer's playback thread. */
    fun onPlaybackPositionUs(positionUs: Long, clockNanos: Long = System.nanoTime()) {
        if (positionUs != AudioSink.CURRENT_POSITION_NOT_SET && positionUs != C.TIME_UNSET) {
            lastPlaybackPosUs = positionUs
            lastPlaybackClockNanos = clockNanos
        }
    }

    /** Optional volume scaling (0f..1f) so fade-in/fade-out transitions also scale visual bars cleanly. */
    fun setPlaybackGain(gain: Float) {
        playbackGain = gain.coerceIn(0f, 1f)
    }

    /** Resets all buffers and beat trackers on seek / flush / track stop. */
    fun reset() {
        synchronized(ringLock) {
            ringWriteIndex = 0
            ringCount = 0
        }
        pcmRing.fill(0f)
        pcmWritePos = 0
        samplesSinceLastHop = 0
        totalFramesAnalyzed = 0
        hopSumSq = 0.0
        lpfHopSumSq = 0.0
        lpfZ1 = 0f
        lpfZ2 = 0f
        prevDrumEnergy = 0f
        avgDrumEnergy = 0.015f
        agcRefTopDb = DEFAULT_TOP_DB
        hopsSinceLastBeat = 20
        lastBeatPeakRatio = 1f
        pendingIncomingPtsUs = C.TIME_UNSET
        lastIncomingPtsUs = C.TIME_UNSET
        sampleCursorTimeUs = C.TIME_UNSET
        lastPlaybackPosUs = C.TIME_UNSET
        lastPlaybackClockNanos = 0L
        liveAmplitude = 0f
    }

    /**
     * Feeds decoded interleaved PCM bytes directly from Media3 AudioProcessor.queueInput()
     * without mutating the ByteBuffer's position or limit.
     */
    fun processPcmBuffer(
        inputBuffer: ByteBuffer,
        channelCount: Int,
        encoding: Int,
        bufferSampleRate: Int
    ) {
        if (channelCount <= 0) return
        if (bufferSampleRate > 0 && bufferSampleRate != sampleRate) {
            configureSampleRate(bufferSampleRate)
        }

        val startPos = inputBuffer.position()
        val limit = inputBuffer.limit()
        val remaining = limit - startPos
        if (remaining <= 0) return

        val bytesPerSample = when (encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_24BIT -> 3
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
            else -> return
        }
        val frameBytes = bytesPerSample * channelCount
        val frameCount = remaining / frameBytes
        if (frameCount <= 0) return

        // Anchor media timestamp to this buffer's presentationTimeUs if newly arrived
        val incomingPts = pendingIncomingPtsUs
        if (incomingPts != C.TIME_UNSET) {
            sampleCursorTimeUs = incomingPts
            pendingIncomingPtsUs = C.TIME_UNSET
        } else if (sampleCursorTimeUs == C.TIME_UNSET) {
            sampleCursorTimeUs = 0L
        }

        val invChannels = 1f / channelCount.toFloat()
        val isLittleEndian = inputBuffer.order() == ByteOrder.LITTLE_ENDIAN
        val usPerSample = 1_000_000.0 / sampleRate.toDouble()
        val baseTimeUs = sampleCursorTimeUs
        val nowNanos = System.nanoTime()

        var byteIdx = startPos
        for (f in 0 until frameCount) {
            var mono = 0f
            when (encoding) {
                C.ENCODING_PCM_16BIT -> {
                    for (ch in 0 until channelCount) {
                        mono += inputBuffer.getShort(byteIdx + ch * 2).toFloat() * INV_SHORT_MAX
                    }
                }
                C.ENCODING_PCM_FLOAT -> {
                    for (ch in 0 until channelCount) {
                        mono += inputBuffer.getFloat(byteIdx + ch * 4)
                    }
                }
                C.ENCODING_PCM_24BIT -> {
                    for (ch in 0 until channelCount) {
                        val off = byteIdx + ch * 3
                        val b0Byte = inputBuffer.get(off).toInt()
                        val b1Byte = inputBuffer.get(off + 1).toInt()
                        val b2Byte = inputBuffer.get(off + 2).toInt()
                        val sample24 = if (isLittleEndian) {
                            (b0Byte and 0xFF) or ((b1Byte and 0xFF) shl 8) or (b2Byte shl 16)
                        } else {
                            (b0Byte shl 16) or ((b1Byte and 0xFF) shl 8) or (b2Byte and 0xFF)
                        }
                        mono += sample24.toFloat() * INV_INT24_MAX
                    }
                }
                C.ENCODING_PCM_32BIT -> {
                    for (ch in 0 until channelCount) {
                        mono += (inputBuffer.getInt(byteIdx + ch * 4).toDouble() * INV_INT32_MAX).toFloat()
                    }
                }
            }
            byteIdx += frameBytes
            mono *= invChannels
            if (!mono.isFinite()) mono = 0f

            // Push mono sample into circular FFT window + low-pass filter
            pushMonoSample(mono, baseTimeUs + (f * usPerSample).toLong(), nowNanos)
        }

        sampleCursorTimeUs = baseTimeUs + (frameCount * usPerSample).toLong()
    }

    /**
     * Direct mono float ingestion (also used by unit tests to feed synthetic sine waves,
     * kick drum transients, and pure silence directly into the DSP pipeline).
     */
    internal fun pushMonoSamples(
        samples: FloatArray,
        startTimeUs: Long = 0L,
        clockNanos: Long = System.nanoTime()
    ) {
        val usPerSample = 1_000_000.0 / sampleRate.toDouble()
        for (i in samples.indices) {
            pushMonoSample(samples[i], startTimeUs + (i * usPerSample).toLong(), clockNanos)
        }
    }

    private fun pushMonoSample(
        sample: Float,
        sampleTimeUs: Long,
        clockNanos: Long = System.nanoTime()
    ) {
        pcmRing[pcmWritePos] = sample
        pcmWritePos = (pcmWritePos + 1) and (FFT_SIZE - 1)

        hopSumSq += (sample * sample).toDouble()

        // Direct Form II Transposed 2nd-order Butterworth LPF (~140 Hz)
        val filtered = b0 * sample + lpfZ1
        lpfZ1 = b1 * sample - a1 * filtered + lpfZ2
        lpfZ2 = b2 * sample - a2 * filtered
        lpfHopSumSq += (filtered * filtered).toDouble()

        samplesSinceLastHop++
        if (samplesSinceLastHop >= HOP_SIZE) {
            analyzeHop(sampleTimeUs, clockNanos)
            samplesSinceLastHop = 0
            hopSumSq = 0.0
            lpfHopSumSq = 0.0
        }
    }

    private fun analyzeHop(frameTimeUs: Long, clockNanos: Long) {
        val hopRms = sqrt(hopSumSq / HOP_SIZE.toDouble()).toFloat()
        val lpfRms = sqrt(lpfHopSumSq / HOP_SIZE.toDouble()).toFloat()
        val hopRmsDb = if (hopRms > 1e-9f) 20f * log10(hopRms) else -120f

        // 1. Copy latest FFT_SIZE samples in chronological order, applying Hann window
        var readIdx = pcmWritePos
        for (i in 0 until FFT_SIZE) {
            val s = pcmRing[readIdx]
            readIdx = (readIdx + 1) and (FFT_SIZE - 1)
            val rev = bitReversed[i]
            fftRe[rev] = s * hannWindow[i]
            fftIm[rev] = 0f
        }

        // 2. In-place iterative Radix-2 Cooley-Tukey FFT
        var len = 2
        while (len <= FFT_SIZE) {
            val halfLen = len ushr 1
            val tableStep = FFT_SIZE / len
            var start = 0
            while (start < FFT_SIZE) {
                var tableIdx = 0
                for (j in 0 until halfLen) {
                    val uIdx = start + j
                    val vIdx = uIdx + halfLen
                    val wr = cosTable[tableIdx]
                    val wi = sinTable[tableIdx]
                    val vr = fftRe[vIdx]
                    val vi = fftIm[vIdx]
                    val tr = wr * vr - wi * vi
                    val ti = wr * vi + wi * vr
                    val ur = fftRe[uIdx]
                    val ui = fftIm[uIdx]
                    fftRe[uIdx] = ur + tr
                    fftIm[uIdx] = ui + ti
                    fftRe[vIdx] = ur - tr
                    fftIm[vIdx] = ui - ti
                    tableIdx += tableStep
                }
                start += len
            }
            len = len shl 1
        }

        // 3. Squared magnitude spectrum
        val halfN = FFT_SIZE / 2
        for (k in 0..halfN) {
            val r = fftRe[k]
            val im = fftIm[k]
            magSq[k] = r * r + im * im
        }

        // 4. Master silence gate: if the hop is truly silent / faint tape hiss (< -54 dBFS),
        //    emit a clean zero frame so bars & vinyl pulse sit completely still!
        val isSilent = hopRmsDb < SILENCE_GATE_DB || hopRms < SILENCE_GATE_LINEAR
        val outBands = scratchOutBands
        outBands.fill(0f)
        var outAmplitude = 0f
        var outBass = 0f
        var outDrumBeat = 0f

        if (isSilent) {
            // Let trackers gently relax during silence so the next real beat/entry hits cleanly
            prevDrumEnergy *= 0.85f
            avgDrumEnergy = (avgDrumEnergy * 0.96f).coerceAtLeast(0.010f)
            hopsSinceLastBeat = min(hopsSinceLastBeat + 1, 100)
            liveAmplitude = 0f
        } else {
            // 5. Compute Parseval Band RMS across all 20 log bands
            var maxBandDb = -120f
            val bandDbs = scratchBandDbs
            for (b in 0 until BAND_COUNT) {
                val energy = integrateFractionalBins(bandLowBin[b], bandHighBin[b])
                val bandRms = sqrt((energy * PARSEVAL_SCALE).coerceAtLeast(0.0)).toFloat()
                val rawDb = if (bandRms > 1e-9f) 20f * log10(bandRms) else -120f
                val tiltedDb = rawDb + bandTiltDb[b]
                bandDbs[b] = tiltedDb
                if (tiltedDb > maxBandDb) maxBandDb = tiltedDb
            }

            // Bounded slow Auto-Gain Control (never boosts silence; adapts to quiet vs loud masters)
            val targetTop = (maxBandDb + 2.5f).coerceIn(AGC_MIN_TOP_DB, AGC_MAX_TOP_DB)
            agcRefTopDb = if (targetTop > agcRefTopDb) {
                agcRefTopDb * 0.94f + targetTop * 0.06f
            } else {
                agcRefTopDb * 0.994f + targetTop * 0.006f
            }

            val dbSpan = (agcRefTopDb - BAND_FLOOR_DB).coerceAtLeast(18f)
            for (b in 0 until BAND_COUNT) {
                val norm = ((bandDbs[b] - BAND_FLOOR_DB) / dbSpan).coerceIn(0f, 1f)
                // Slight exponential contrast curve gives punchy visual separation between quiet & peak bands
                outBands[b] = if (norm < 0.015f) 0f else norm.pow(1.22f)
            }

            // Overall musical amplitude (0..1)
            outAmplitude = ((hopRmsDb - SILENCE_GATE_DB) / (-6f - SILENCE_GATE_DB)).coerceIn(0f, 1f)
            liveAmplitude = outAmplitude

            // 6. Dedicated Drum / Kick Beat Detection
            var kickSum = 0.0
            for (k in kickBinStart..kickBinEnd) kickSum += magSq[k]
            val kickRms = sqrt((kickSum * PARSEVAL_SCALE).coerceAtLeast(0.0)).toFloat()

            var snareSum = 0.0
            for (k in snareBinStart..snareBinEnd) snareSum += magSq[k]
            val snareRms = sqrt((snareSum * PARSEVAL_SCALE).coerceAtLeast(0.0)).toFloat()

            // Combined percussive low-end energy (kick + LPF transient + snare body)
            val drumEnergy = 0.52f * kickRms + 0.33f * lpfRms + 0.15f * snareRms
            outBass = ((outBands[0] + outBands[1] + outBands[2] + outBands[3]) * 0.25f).coerceIn(0f, 1f)

            if (drumEnergy >= DRUM_SILENCE_LINEAR) {
                val flux = max(0f, drumEnergy - prevDrumEnergy)
                val baseline = max(avgDrumEnergy, 0.009f)
                val ratio = drumEnergy / baseline
                val fluxRatio = flux / baseline

                // How much low-end percussive presence exists relative to total track RMS
                val bassShare = drumEnergy / max(hopRms, 0.005f)
                val bassPresence = ((bassShare - 0.10f) / 0.28f).coerceIn(0.22f, 1.0f)

                // Loudness scale prevents faint ambient hum from producing full-strength kicks
                val loudnessWeight = ((drumEnergy - DRUM_SILENCE_LINEAR) / 0.045f).coerceIn(0.30f, 1.0f)

                val isSharpOnset = (ratio > 1.22f && fluxRatio > 0.13f) ||
                    (fluxRatio > 0.32f && ratio > 1.04f)

                var beatImpulse = 0f
                val canRetrigger = hopsSinceLastBeat >= BEAT_REFRACTORY_HOPS ||
                    (hopsSinceLastBeat >= 3 && ratio > lastBeatPeakRatio * 1.18f)

                if (isSharpOnset && canRetrigger) {
                    val rawStrength = ((ratio - 1.08f) * 0.92f + fluxRatio * 0.88f) * bassPresence * loudnessWeight
                    beatImpulse = rawStrength.coerceIn(0.32f, 1.0f)
                    hopsSinceLastBeat = 0
                    lastBeatPeakRatio = ratio
                } else {
                    hopsSinceLastBeat = min(hopsSinceLastBeat + 1, 100)
                }

                // Subtle rhythmic bass groove follow only when energy swells clearly above baseline
                val groove = if (ratio > 1.10f) {
                    ((ratio - 1.10f) * 0.50f * bassPresence * loudnessWeight).coerceIn(0f, 0.38f)
                } else {
                    0f
                }

                outDrumBeat = max(beatImpulse, groove)

                // Update adaptive trackers AFTER onset detection
                prevDrumEnergy = prevDrumEnergy * 0.35f + drumEnergy * 0.65f
                avgDrumEnergy = avgDrumEnergy * 0.974f + drumEnergy * 0.026f
            } else {
                prevDrumEnergy *= 0.85f
                avgDrumEnergy = (avgDrumEnergy * 0.965f).coerceAtLeast(0.010f)
                hopsSinceLastBeat = min(hopsSinceLastBeat + 1, 100)
                outDrumBeat = 0f
            }
        }

        // 7. Store timestamped frame in ring buffer
        synchronized(ringLock) {
            val slot = ring[ringWriteIndex]
            slot.timeUs = frameTimeUs
            slot.sequence = ++frameSeqCounter
            System.arraycopy(outBands, 0, slot.bands, 0, BAND_COUNT)
            slot.amplitude = outAmplitude
            slot.bassLevel = outBass
            slot.drumBeat = outDrumBeat
            ringWriteIndex = (ringWriteIndex + 1) % RING_CAPACITY
            if (ringCount < RING_CAPACITY) ringCount++
        }
        lastWriteClockNanos = clockNanos
        totalFramesAnalyzed++
    }

    /**
     * Integrates squared FFT magnitudes across fractional bin interval [loBin, hiBin]
     * so low-frequency bands never collapse to identical or zero bins.
     */
    private fun integrateFractionalBins(loBin: Float, hiBin: Float): Double {
        val maxIdx = FFT_SIZE / 2 - 1
        val startIdx = floor(loBin).toInt().coerceIn(1, maxIdx)
        val endIdx = floor(hiBin).toInt().coerceIn(startIdx, maxIdx)
        if (startIdx == endIdx) {
            val frac = (hiBin - loBin).coerceIn(0.15f, 1f)
            return magSq[startIdx].toDouble() * frac
        }
        var sum = 0.0
        val startFrac = (startIdx + 1 - loBin).coerceIn(0f, 1f)
        sum += magSq[startIdx].toDouble() * startFrac
        for (k in (startIdx + 1) until endIdx) {
            sum += magSq[k].toDouble()
        }
        val endFrac = (hiBin - endIdx).coerceIn(0f, 1f)
        sum += magSq[endIdx].toDouble() * endFrac
        return sum
    }

    /**
     * Reads the synchronized audio analysis frame matching what is currently audible at the speaker.
     * Scans across `(lastSampledMediaUs, targetMediaUs]` to guarantee no sharp drum beat transient
     * between UI frames is ever missed!
     */
    internal fun readSynchronizedFrame(
        playbackSpeed: Float,
        previousSampledSeq: Long,
        outBands: FloatArray,
        nowNanos: Long = System.nanoTime()
    ): SampledRawResult {
        val gain = playbackGain
        if (gain <= 0.005f) {
            outBands.fill(0f)
            return SampledRawResult(0f, 0f, 0f, false, previousSampledSeq)
        }

        val posUs = lastPlaybackPosUs
        val posClock = lastPlaybackClockNanos
        val writeClock = lastWriteClockNanos

        synchronized(ringLock) {
            if (ringCount == 0) {
                outBands.fill(0f)
                return SampledRawResult(0f, 0f, 0f, false, previousSampledSeq)
            }

            // Most recently analyzed slot
            val newestIdx = (ringWriteIndex - 1 + RING_CAPACITY) % RING_CAPACITY
            val newest = ring[newestIdx]
            val oldestIdx = (ringWriteIndex - ringCount + RING_CAPACITY) % RING_CAPACITY
            val oldest = ring[oldestIdx]

            val selectedIdx: Int
            var maxBeatInWindow = 0f
            var maxBandCatch = false

            if (posUs != C.TIME_UNSET && posClock > 0L) {
                val elapsedUs = ((nowNanos - posClock) / 1_000L).coerceIn(0L, 90_000L)
                val targetMediaUs = posUs + (elapsedUs * playbackSpeed.coerceIn(0.25f, 10f)).toLong()
                val writeAgeMs = if (writeClock > 0L) (nowNanos - writeClock) / 1_000_000L else 0L

                val isOutOfWindowAhead = targetMediaUs - newest.timeUs > 220_000L
                val isOutOfWindowBehind = oldest.timeUs - targetMediaUs > 1_200_000L

                if (isOutOfWindowAhead && writeAgeMs > 300L) {
                    // Decoding truly stopped (end-of-stream / stall) -> clean silence
                    outBands.fill(0f)
                    return SampledRawResult(0f, 0f, 0f, false, newest.sequence)
                }

                if (isOutOfWindowAhead || isOutOfWindowBehind) {
                    // Container PTS discontinuity while audio is actively flowing -> track freshest real frame
                    selectedIdx = newestIdx
                    maxBeatInWindow = newest.drumBeat
                } else {
                    // Normal synchronized playback: walk backward from newest to find latest frame <= targetMediaUs
                    var matchIdx = oldestIdx
                    var idx = newestIdx
                    for (step in 0 until ringCount) {
                        val candidate = ring[idx]
                        if (candidate.timeUs <= targetMediaUs) {
                            matchIdx = idx
                            break
                        }
                        idx = (idx - 1 + RING_CAPACITY) % RING_CAPACITY
                    }
                    selectedIdx = matchIdx

                    // Catch any sharp drum beat transient that occurred between previousSampledSeq and selectedIdx
                    val selectedFrame = ring[selectedIdx]
                    maxBeatInWindow = selectedFrame.drumBeat
                    if (previousSampledSeq > 0L && selectedFrame.sequence > previousSampledSeq) {
                        val stepsBack = (selectedFrame.sequence - previousSampledSeq).coerceAtMost(8L).toInt()
                        var scanIdx = selectedIdx
                        for (s in 0 until stepsBack) {
                            val f = ring[scanIdx]
                            if (f.sequence <= previousSampledSeq) break
                            if (f.drumBeat > maxBeatInWindow) {
                                maxBeatInWindow = f.drumBeat
                            }
                            scanIdx = (scanIdx - 1 + RING_CAPACITY) % RING_CAPACITY
                        }
                    }
                }
                maxBandCatch = true
            } else {
                // Fallback when AudioSink clock isn't available (e.g. unit tests): use freshest frame if recent
                val ageMs = if (writeClock > 0L) (nowNanos - writeClock) / 1_000_000L else 0L
                if (ageMs > 300L) {
                    outBands.fill(0f)
                    return SampledRawResult(0f, 0f, 0f, false, newest.sequence)
                }
                selectedIdx = newestIdx
                maxBeatInWindow = newest.drumBeat
            }

            val frame = ring[selectedIdx]
            var peakBand = 0f
            for (i in 0 until BAND_COUNT) {
                val v = (frame.bands[i] * gain).coerceIn(0f, 1f)
                outBands[i] = v
                if (v > peakBand) peakBand = v
            }
            val amp = (frame.amplitude * gain).coerceIn(0f, 1f)
            val bass = (frame.bassLevel * gain).coerceIn(0f, 1f)
            val beat = (maxBeatInWindow * gain).coerceIn(0f, 1f)
            val hasSig = (amp > 0.005f || peakBand > 0.01f || beat > 0.01f) && (maxBandCatch || amp > 0f || peakBand > 0f)
            return SampledRawResult(amp, bass, beat, hasSig, frame.sequence)
        }
    }

    internal data class SampledRawResult(
        val amplitude: Float,
        val bassLevel: Float,
        val drumBeat: Float,
        val hasSignal: Boolean,
        val sequence: Long
    )

    /**
     * Stateful 60fps UI display smoother (ballistics + floating Hi-Fi peak-hold LEDs + punchy
     * drum-beat rebound envelope). Create one per active visualizer view with `remember`.
     */
    class DisplaySmoother {
        private val rawBands = FloatArray(BAND_COUNT)
        private val smoothBands = FloatArray(BAND_COUNT)
        private val peakHold = FloatArray(BAND_COUNT)
        private val peakHoldTimers = FloatArray(BAND_COUNT)
        private var smoothAmp = 0f
        private var smoothBass = 0f
        private var smoothDrumBeat = 0f
        private var lastSeq = 0L

        fun step(
            engine: AudioVisualizerEngine?,
            isPlaying: Boolean,
            playbackSpeed: Float,
            dtSec: Float
        ): AudioVisualizerSnapshot {
            val dt = dtSec.coerceIn(0.001f, 0.08f)

            val raw = if (isPlaying && engine != null) {
                engine.readSynchronizedFrame(playbackSpeed, lastSeq, rawBands)
            } else {
                rawBands.fill(0f)
                lastSeq = 0L
                SampledRawResult(0f, 0f, 0f, false, 0L)
            }
            lastSeq = raw.sequence

            // Fast upward attack, smooth Hi-Fi LED gravity decay
            val bandAttack = 1f - exp(-dt / 0.022f)
            val bandFall = 2.45f * dt
            val peakFall = 1.15f * dt
            var anyActive = false

            for (i in 0 until BAND_COUNT) {
                val target = rawBands[i]
                val cur = smoothBands[i]
                var next = if (target > cur) {
                    cur + (target - cur) * bandAttack
                } else {
                    max(target, cur - bandFall)
                }
                if (next < 0.008f) next = 0f
                smoothBands[i] = next

                // Peak-hold floating LED cap
                if (next >= peakHold[i] && next > 0.02f) {
                    peakHold[i] = next
                    peakHoldTimers[i] = 0.20f // 200ms hold at peak
                } else if (peakHoldTimers[i] > 0f) {
                    peakHoldTimers[i] = (peakHoldTimers[i] - dt).coerceAtLeast(0f)
                } else {
                    var nextPeak = (peakHold[i] - peakFall).coerceAtLeast(next)
                    if (nextPeak < 0.01f) nextPeak = 0f
                    peakHold[i] = nextPeak
                }

                if (next > 0f || peakHold[i] > 0f) anyActive = true
            }

            // Crisp drum-beat punch envelope: instant 16ms attack, punchy 135ms exponential rebound
            val beatAttack = 1f - exp(-dt / 0.016f)
            val beatDecay = exp(-dt / 0.135f)
            smoothDrumBeat = if (raw.drumBeat > smoothDrumBeat) {
                smoothDrumBeat + (raw.drumBeat - smoothDrumBeat) * beatAttack
            } else {
                smoothDrumBeat * beatDecay
            }
            if (smoothDrumBeat < 0.005f) smoothDrumBeat = 0f
            if (smoothDrumBeat > 0f) anyActive = true

            // Smooth overall amplitude & bass
            val ampFactor = 1f - exp(-dt / 0.045f)
            smoothAmp += (raw.amplitude - smoothAmp) * ampFactor
            if (smoothAmp < 0.005f) smoothAmp = 0f
            smoothBass += (raw.bassLevel - smoothBass) * ampFactor
            if (smoothBass < 0.005f) smoothBass = 0f

            return AudioVisualizerSnapshot(
                bands = smoothBands.copyOf(),
                peaks = peakHold.copyOf(),
                amplitude = smoothAmp,
                bassLevel = smoothBass,
                drumBeat = smoothDrumBeat,
                hasSignal = anyActive
            )
        }

        /**
         * Zero-allocation step for Compose UI Canvas consumers: updates [smoothBands], [peakHold],
         * and scalar levels in-place and returns a lightweight reusable view backed by the
         * smoother's own arrays (avoiding 2 FloatArray.copyOf() + object allocations every frame).
         */
        fun stepZeroAlloc(
            engine: AudioVisualizerEngine?,
            isPlaying: Boolean,
            playbackSpeed: Float,
            dtSec: Float
        ): AudioVisualizerSnapshot {
            val dt = dtSec.coerceIn(0.001f, 0.08f)

            val raw = if (isPlaying && engine != null) {
                engine.readSynchronizedFrame(playbackSpeed, lastSeq, rawBands)
            } else {
                rawBands.fill(0f)
                lastSeq = 0L
                SampledRawResult(0f, 0f, 0f, false, 0L)
            }
            lastSeq = raw.sequence

            val bandAttack = 1f - exp(-dt / 0.022f)
            val bandFall = 2.45f * dt
            val peakFall = 1.15f * dt
            var anyActive = false

            for (i in 0 until BAND_COUNT) {
                val target = rawBands[i]
                val cur = smoothBands[i]
                var next = if (target > cur) {
                    cur + (target - cur) * bandAttack
                } else {
                    max(target, cur - bandFall)
                }
                if (next < 0.008f) next = 0f
                smoothBands[i] = next

                if (next >= peakHold[i] && next > 0.02f) {
                    peakHold[i] = next
                    peakHoldTimers[i] = 0.20f
                } else if (peakHoldTimers[i] > 0f) {
                    peakHoldTimers[i] = (peakHoldTimers[i] - dt).coerceAtLeast(0f)
                } else {
                    var nextPeak = (peakHold[i] - peakFall).coerceAtLeast(next)
                    if (nextPeak < 0.01f) nextPeak = 0f
                    peakHold[i] = nextPeak
                }

                if (next > 0f || peakHold[i] > 0f) anyActive = true
            }

            val beatAttack = 1f - exp(-dt / 0.016f)
            val beatDecay = exp(-dt / 0.135f)
            smoothDrumBeat = if (raw.drumBeat > smoothDrumBeat) {
                smoothDrumBeat + (raw.drumBeat - smoothDrumBeat) * beatAttack
            } else {
                smoothDrumBeat * beatDecay
            }
            if (smoothDrumBeat < 0.005f) smoothDrumBeat = 0f
            if (smoothDrumBeat > 0f) anyActive = true

            val ampFactor = 1f - exp(-dt / 0.045f)
            smoothAmp += (raw.amplitude - smoothAmp) * ampFactor
            if (smoothAmp < 0.005f) smoothAmp = 0f
            smoothBass += (raw.bassLevel - smoothBass) * ampFactor
            if (smoothBass < 0.005f) smoothBass = 0f

            return AudioVisualizerSnapshot(
                bands = smoothBands,
                peaks = peakHold,
                amplitude = smoothAmp,
                bassLevel = smoothBass,
                drumBeat = smoothDrumBeat,
                hasSignal = anyActive
            )
        }

        fun resetToSilent() {
            rawBands.fill(0f)
            smoothBands.fill(0f)
            peakHold.fill(0f)
            peakHoldTimers.fill(0f)
            smoothAmp = 0f
            smoothBass = 0f
            smoothDrumBeat = 0f
            lastSeq = 0L
        }

        fun isIdle(): Boolean {
            if (smoothDrumBeat > 0f || smoothAmp > 0f) return false
            for (i in 0 until BAND_COUNT) {
                if (smoothBands[i] > 0f || peakHold[i] > 0f) return false
            }
            return true
        }
    }

    companion object {
        const val BAND_COUNT = AudioVisualizerSnapshot.BAND_COUNT
        const val FFT_SIZE = 2048
        const val HOP_SIZE = 512
        private const val RING_CAPACITY = 256

        // Parseval RMS normalization for Hann-windowed single-sided FFT:
        // W2 = sum(hann^2) = 0.375 * N  =>  2 / (N * W2) = 16 / (3 * N^2)
        private const val PARSEVAL_SCALE = 16.0 / (3.0 * FFT_SIZE.toDouble() * FFT_SIZE.toDouble())

        private const val INV_SHORT_MAX = 1f / 32768f
        private const val INV_INT24_MAX = 1f / 8388608f
        private const val INV_INT32_MAX = 1.0 / 2147483648.0

        private const val SILENCE_GATE_DB = -54f
        private const val SILENCE_GATE_LINEAR = 0.0020f // ~ -54 dBFS
        private const val DRUM_SILENCE_LINEAR = 0.0045f // ~ -47 dBFS
        private const val BAND_FLOOR_DB = -52f
        private const val DEFAULT_TOP_DB = -10f
        private const val AGC_MIN_TOP_DB = -22f
        private const val AGC_MAX_TOP_DB = -5f
        private const val BEAT_REFRACTORY_HOPS = 8 // ~93 ms @ 44.1 kHz
    }
}

/**
 * Pass-through Media3 AudioProcessor that taps decoded PCM audio (Mono, Stereo, or Multi-channel;
 * 16-bit, 24-bit, 32-bit, or Float) into [AudioVisualizerEngine] without altering audio output.
 */
@OptIn(UnstableApi::class)
class AudioVisualizerProcessor(
    private val engine: AudioVisualizerEngine
) : BaseAudioProcessor() {

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.channelCount <= 0) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT,
            C.ENCODING_PCM_24BIT,
            C.ENCODING_PCM_32BIT,
            C.ENCODING_PCM_FLOAT -> {
                engine.configureSampleRate(inputAudioFormat.sampleRate)
                inputAudioFormat
            }
            else -> AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        // Analyze decoded PCM frames only when a visualizer consumer is actively on screen
        if (engine.isAnalysisActive) {
            engine.processPcmBuffer(
                inputBuffer = inputBuffer,
                channelCount = inputAudioFormat.channelCount,
                encoding = inputAudioFormat.encoding,
                bufferSampleRate = inputAudioFormat.sampleRate
            )
        }

        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.put(inputBuffer)
        outputBuffer.flip()
    }

    override fun onFlush() {
        engine.reset()
    }

    override fun onReset() {
        engine.reset()
    }
}

/**
 * Lightweight AudioSink wrapper that feeds exact Media3 buffer presentation timestamps and
 * hardware-compensated playback head positions into [AudioVisualizerEngine] so FFT spectrum bars
 * and drum-beat pulses stay tightly synchronized with what is actually heard from speakers/Bluetooth.
 */
@OptIn(UnstableApi::class)
class VisualizerSyncAudioSink(
    private val delegate: AudioSink,
    private val engine: AudioVisualizerEngine
) : AudioSink by delegate {

    override fun handleBuffer(
        buffer: ByteBuffer,
        presentationTimeUs: Long,
        encodedAccessUnitCount: Int
    ): Boolean {
        engine.onIncomingBufferTimeUs(presentationTimeUs)
        return delegate.handleBuffer(buffer, presentationTimeUs, encodedAccessUnitCount)
    }

    override fun getCurrentPositionUs(sourceEnded: Boolean): Long {
        val posUs = delegate.getCurrentPositionUs(sourceEnded)
        engine.onPlaybackPositionUs(posUs)
        return posUs
    }

    override fun setVolume(volume: Float) {
        engine.setPlaybackGain(volume)
        delegate.setVolume(volume)
    }

    override fun flush() {
        engine.reset()
        delegate.flush()
    }

    override fun reset() {
        engine.reset()
        delegate.reset()
    }
}
