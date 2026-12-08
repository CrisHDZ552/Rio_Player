package com.example.rio_player.ui.performance

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.FrameMetrics
import android.view.Window
import com.example.rio_player.data.PerformanceOptimizationManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private const val FPS_SAMPLE_WINDOW_NANOS = 500_000_000L // Update readout at most twice per second
private const val INSTANT_STALL_OVERRUN_NANOS = 180_000_000L // Immediately reflect genuine >180ms jank spikes

internal fun computeFps(frameCount: Int, elapsedNanos: Long): Int {
    if (frameCount <= 0 || elapsedNanos <= 0L) return 0
    return ((frameCount * 1_000_000_000.0) / elapsedNanos.toDouble())
        .roundToInt()
        .coerceIn(1, 240)
}

/**
 * Pure, unit-testable FPS sampler driven by Android 12+ hardware [FrameMetrics.TOTAL_DURATION]
 * and [FrameMetrics.DEADLINE] (matching Jetpack JankStats / Android GPU Profiler semantics).
 *
 * - Zero idle wakeups: never wakes the CPU/display when the UI is static.
 * - Immune to LTPO 1 Hz idle drops AND low-rate content (e.g. 20 FPS animated GIF avatars or 1 Hz
 *   clocks): a frame that finishes within its hardware [deadlineNanos] met VSync cleanly with zero
 *   dropped frames (= full target refresh rate).
 * - Immune to triple-buffering pipeline offsets: compares [totalDurationNanos] against the OS-reported
 *   [FrameMetrics.DEADLINE] rather than raw end-to-end latency.
 * - Accurately reports real CPU/GPU slowdowns and freezes whenever [totalDurationNanos] exceeds
 *   [deadlineNanos].
 */
internal class FpsMetricsSampler(
    targetRefreshRateHz: Int = 60,
    private val sampleWindowNanos: Long = FPS_SAMPLE_WINDOW_NANOS
) {
    private val maxRefreshRateHz: Int = targetRefreshRateHz.coerceIn(30, 240)
    private val frameBudgetNanos: Long = (1_000_000_000.0 / maxRefreshRateHz.toDouble()).toLong().coerceAtLeast(1L)

    private var windowStartNanos: Long = 0L
    private var lastVsyncNanos: Long = 0L
    private var accumulatedEffectiveNanos: Long = 0L
    private var sampledFrames: Int = 0

    fun reset() {
        windowStartNanos = 0L
        lastVsyncNanos = 0L
        accumulatedEffectiveNanos = 0L
        sampledFrames = 0
    }

    /**
     * Feeds a hardware-rendered frame sample.
     *
     * @param vsyncTimestampNanos Frame VSync timestamp in nanoseconds.
     * @param totalDurationNanos Hardware [FrameMetrics.TOTAL_DURATION] in nanoseconds.
     * @param deadlineNanos Hardware [FrameMetrics.DEADLINE] in nanoseconds (0 falls back to [frameBudgetNanos]).
     * @param isFirstDraw True when [FrameMetrics.FIRST_DRAW_FRAME] == 1 (cold window draw, skipped).
     */
    fun onFrame(
        vsyncTimestampNanos: Long,
        totalDurationNanos: Long,
        deadlineNanos: Long = 0L,
        isFirstDraw: Boolean = false
    ): Int? {
        if (isFirstDraw || totalDurationNanos <= 0L) return null

        val ts = if (vsyncTimestampNanos > 0L) vsyncTimestampNanos else lastVsyncNanos + frameBudgetNanos
        if (windowStartNanos == 0L) {
            windowStartNanos = ts
        }
        lastVsyncNanos = ts

        val effectiveDeadline = if (deadlineNanos > 0L) deadlineNanos else frameBudgetNanos
        val overrunNanos = (totalDurationNanos - effectiveDeadline).coerceAtLeast(0L)
        val effectiveFrameNanos = frameBudgetNanos + overrunNanos

        accumulatedEffectiveNanos += effectiveFrameNanos
        sampledFrames++

        val windowElapsed = (ts - windowStartNanos).coerceAtLeast(0L)
        val isSevereSingleStall = overrunNanos >= INSTANT_STALL_OVERRUN_NANOS

        if (isSevereSingleStall || windowElapsed >= sampleWindowNanos) {
            val avgFrameNanos = if (isSevereSingleStall) {
                effectiveFrameNanos
            } else {
                (accumulatedEffectiveNanos / sampledFrames.coerceAtLeast(1)).coerceAtLeast(frameBudgetNanos)
            }
            val fps = ((1_000_000_000.0 / avgFrameNanos.toDouble()).roundToInt())
                .coerceIn(1, maxRefreshRateHz)

            windowStartNanos = ts
            accumulatedEffectiveNanos = 0L
            sampledFrames = 0
            return fps
        }

        return null
    }
}

private tailrec fun Context.findOverlayActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findOverlayActivity()
    else -> null
}

/**
 * Isolated, non-interactive live FPS badge pinned to the top-right corner of the screen.
 *
 * - Mounted ONLY when `showFpsCounterEnabled` is enabled in Settings (zero overhead when off).
 * - Uses hardware [Window.OnFrameMetricsAvailableListener] (`TOTAL_DURATION` vs `DEADLINE`) on a
 *   background thread: ZERO idle CPU wakeups, immune to LTPO 1 Hz idle & 20 FPS GIF false drops.
 * - Updates its own local state at most at 2 Hz so it NEVER triggers recompositions in the rest of the UI.
 */
@Composable
fun FpsCounterOverlay(
    modifier: Modifier = Modifier
) {
    val perfState = LocalPerformanceOptimization.current
    if (!perfState.settings.showFpsCounterEnabled) return

    val context = LocalContext.current
    val stateStore = remember(context) { com.example.rio_player.data.PlaybackStateStore(context) }
    val liveClaimed by com.example.rio_player.data.PlaybackStateStore.level3FpsRewardClaimedFlow.collectAsState()
    val initialUnlocked = remember(context) {
        stateStore.hasClaimedLevel3FpsReward() || stateStore.isTempAdminThemesUnlocked()
    }
    val isUnlocked = liveClaimed || initialUnlocked
    if (!isUnlocked) return
    val activityWindow = remember(context) { context.findOverlayActivity()?.window }
    val requestedFpsLimit = perfState.settings.targetFpsLimit
    val isForeground = perfState.isAppInForeground

    var liveDisplayHz by remember(context) {
        mutableIntStateOf(
            runCatching { context.display?.refreshRate?.roundToInt() }.getOrNull()?.coerceIn(30, 240) ?: 60
        )
    }

    // Track hardware display refresh rate switches in real time (e.g. when user toggles 60 / 120 Hz in Settings)
    DisposableEffect(context, isForeground, requestedFpsLimit) {
        if (!isForeground) {
            return@DisposableEffect onDispose {}
        }
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val mainHandler = Handler(Looper.getMainLooper())
        fun refreshCurrentDisplayRate() {
            val rate = runCatching { context.display?.refreshRate?.roundToInt() }.getOrNull()?.coerceIn(30, 240)
            if (rate != null && rate != liveDisplayHz) {
                liveDisplayHz = rate
            }
        }
        refreshCurrentDisplayRate()
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                refreshCurrentDisplayRate()
            }
        }
        runCatching { displayManager?.registerDisplayListener(listener, mainHandler) }
        onDispose {
            runCatching { displayManager?.unregisterDisplayListener(listener) }
        }
    }

    val targetRefreshHz = when (requestedFpsLimit) {
        PerformanceOptimizationManager.FPS_LIMIT_30 -> 30
        PerformanceOptimizationManager.FPS_LIMIT_60 -> minOf(liveDisplayHz, 60)
        PerformanceOptimizationManager.FPS_LIMIT_120 -> minOf(liveDisplayHz, 120)
        else -> liveDisplayHz
    }.coerceIn(30, 240)

    var currentFps by remember(targetRefreshHz) { mutableIntStateOf(targetRefreshHz) }

    DisposableEffect(activityWindow, isForeground, targetRefreshHz) {
        if (!isForeground || activityWindow == null) {
            return@DisposableEffect onDispose {}
        }

        val sampler = FpsMetricsSampler(targetRefreshRateHz = targetRefreshHz)
        val mainHandler = Handler(Looper.getMainLooper())
        val metricsThread = HandlerThread("RioFpsOverlay").apply { start() }
        val metricsHandler = Handler(metricsThread.looper)
        var active = true

        val listener = Window.OnFrameMetricsAvailableListener { _, frameMetrics, _ ->
            if (!active) return@OnFrameMetricsAvailableListener
            val isFirstDraw = frameMetrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L
            val totalDuration = frameMetrics.getMetric(FrameMetrics.TOTAL_DURATION)
            val deadline = frameMetrics.getMetric(FrameMetrics.DEADLINE)
            val vsync = frameMetrics.getMetric(FrameMetrics.VSYNC_TIMESTAMP).takeIf { it > 0L }
                ?: frameMetrics.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP).takeIf { it > 0L }
                ?: System.nanoTime()

            val measured = sampler.onFrame(
                vsyncTimestampNanos = vsync,
                totalDurationNanos = totalDuration,
                deadlineNanos = deadline,
                isFirstDraw = isFirstDraw
            )
            if (measured != null) {
                mainHandler.post {
                    if (active && measured != currentFps) {
                        currentFps = measured
                    }
                }
            }
        }

        runCatching {
            activityWindow.addOnFrameMetricsAvailableListener(listener, metricsHandler)
        }

        onDispose {
            active = false
            sampler.reset()
            runCatching { activityWindow.removeOnFrameMetricsAvailableListener(listener) }
            runCatching { metricsThread.quitSafely() }
        }
    }

    val greenThreshold = (targetRefreshHz * 0.85f).roundToInt().coerceAtLeast(25)
    val amberThreshold = (targetRefreshHz * 0.60f).roundToInt().coerceAtLeast(18)
    val accentColor = when {
        currentFps <= 0 -> Color(0xFFB0BEC5)
        currentFps >= greenThreshold -> Color(0xFF00E676)
        currentFps >= amberThreshold -> Color(0xFFFFCA28)
        else -> Color(0xFFFF5252)
    }

    val pillShape = remember { RoundedCornerShape(8.dp) }

    Row(
        modifier = modifier
            .statusBarsPadding()
            .displayCutoutPadding()
            .padding(top = 6.dp, end = 10.dp)
            .clip(pillShape)
            .background(Color(0xC2090D14))
            .border(1.dp, accentColor.copy(alpha = 0.65f), pillShape)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Text(
            text = if (currentFps > 0) "$currentFps FPS" else "-- FPS",
            color = accentColor,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false
        )
    }
}
