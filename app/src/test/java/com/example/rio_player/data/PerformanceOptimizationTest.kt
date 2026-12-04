package com.example.rio_player.data

import com.example.rio_player.ui.performance.FpsMetricsSampler
import com.example.rio_player.ui.performance.computeFps
import com.example.rio_player.ui.performance.resolvePreferredRefreshRateSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformanceOptimizationTest {

    @Test
    fun emergencyPauseDisablesAllAnimationFlagsImmediately() {
        val normalState = PerformanceOptimizationState(
            settings = PerformanceSettings(),
            isEmergencyPaused = false
        )
        assertTrue(normalState.canAnimateGeneral)
        assertTrue(normalState.canAnimateBackgrounds)
        assertTrue(normalState.canAnimateVisualizer)
        assertTrue(normalState.canAnimateGifs)
        assertTrue(normalState.canAnimateVinyl)
        assertTrue(normalState.hasAnyActiveAnimation)

        val emergencyPaused = normalState.copy(isEmergencyPaused = true)
        assertFalse(emergencyPaused.canAnimateGeneral)
        assertFalse(emergencyPaused.canAnimateBackgrounds)
        assertFalse(emergencyPaused.canAnimateVisualizer)
        assertFalse(emergencyPaused.canAnimateGifs)
        assertFalse(emergencyPaused.canAnimateVinyl)
        assertFalse(emergencyPaused.hasAnyActiveAnimation)
    }

    @Test
    fun optimizeAndRestoreSettingsRoundTrip() {
        val initial = PerformanceSettings(autoLagProtectionEnabled = true)
        val optimized = PerformanceOptimizationManager.buildOptimizedSettings(initial)
        assertFalse(optimized.animationsEnabled)
        assertFalse(optimized.backgroundEffectsEnabled)
        assertFalse(optimized.visualizerEnabled)
        assertFalse(optimized.gifAnimationsEnabled)
        assertFalse(optimized.vinylRotationEnabled)
        assertTrue(optimized.autoLagProtectionEnabled)
        assertTrue(optimized.isOptimizedMode)

        val restored = PerformanceOptimizationManager.buildRestoredSettings(optimized)
        assertTrue(restored.animationsEnabled)
        assertTrue(restored.backgroundEffectsEnabled)
        assertTrue(restored.visualizerEnabled)
        assertTrue(restored.gifAnimationsEnabled)
        assertTrue(restored.vinylRotationEnabled)
        assertFalse(restored.isOptimizedMode)
    }

    @Test
    fun evaluatorIgnoresFramesDuringWarmupGracePeriod() {
        val evaluator = PerformanceMonitorEvaluator(warmupGraceMs = 4_000L)
        evaluator.resetSession(nowMs = 1_000L)

        // Frame stall during warmup should NOT trigger
        assertNull(evaluator.onFrame(frameTimeNanos = 1_000_000_000L, nowMs = 2_000L))
        assertNull(evaluator.onFrame(frameTimeNanos = 1_700_000_000L, nowMs = 2_700L))
    }

    @Test
    fun evaluatorTriggersOnSevereUiFreezeAfterWarmup() {
        val evaluator = PerformanceMonitorEvaluator(
            warmupGraceMs = 1_000L,
            severeFreezeThresholdMs = 450L
        )
        evaluator.resetSession(nowMs = 0L)

        // Baseline frame right after warmup
        assertNull(evaluator.onFrame(frameTimeNanos = 2_000_000_000L, nowMs = 2_000L))
        // Normal 16ms frame
        assertNull(evaluator.onFrame(frameTimeNanos = 2_016_000_000L, nowMs = 2_016L))
        // 500ms severe freeze
        val alert = evaluator.onFrame(frameTimeNanos = 2_516_000_000L, nowMs = 2_516L)
        assertNotNull(alert)
        assertEquals(PerformanceAlertReason.UI_STUTTER, alert?.reason)
    }

    @Test
    fun evaluatorTriggersOnSustainedLowFps() {
        val evaluator = PerformanceMonitorEvaluator(
            warmupGraceMs = 500L,
            jankFrameThresholdMs = 45L,
            jankWindowMs = 3_000L,
            jankCountTrigger = 5
        )
        evaluator.resetSession(nowMs = 0L)

        var nanos = 1_000_000_000L
        var nowMs = 1_000L
        assertNull(evaluator.onFrame(nanos, nowMs))

        var triggered: PerformanceAlertEvent? = null
        repeat(5) {
            nanos += 60_000_000L // 60ms frame (~16 fps)
            nowMs += 60L
            triggered = evaluator.onFrame(nanos, nowMs)
        }
        assertNotNull(triggered)
        assertEquals(PerformanceAlertReason.LOW_FPS, triggered?.reason)
    }

    @Test
    fun evaluatorTriggersOnConsecutiveHighMemoryAndRespectsCooldown() {
        val evaluator = PerformanceMonitorEvaluator(
            warmupGraceMs = 500L,
            alertCooldownMs = 60_000L,
            heapPressurePercentTrigger = 84,
            consecutiveResourceSamplesTrigger = 2
        )
        evaluator.resetSession(nowMs = 0L)

        // First high memory sample does not trigger immediately
        assertNull(evaluator.onResourceSample(heapUsagePercent = 88, cpuUsagePercent = 10, nowMs = 1_000L))
        // Second consecutive high memory sample triggers
        val alert = evaluator.onResourceSample(heapUsagePercent = 90, cpuUsagePercent = 10, nowMs = 4_000L)
        assertNotNull(alert)
        assertEquals(PerformanceAlertReason.HIGH_MEMORY, alert?.reason)

        // After user dismisses, cooldown suppresses further alerts
        evaluator.startCooldown(nowMs = 4_000L)
        assertNull(evaluator.onResourceSample(heapUsagePercent = 95, cpuUsagePercent = 95, nowMs = 10_000L))
        assertNull(evaluator.onResourceSample(heapUsagePercent = 95, cpuUsagePercent = 95, nowMs = 13_000L))
    }

    @Test
    fun evaluatorTriggersOnConsecutiveHighCpu() {
        val evaluator = PerformanceMonitorEvaluator(
            warmupGraceMs = 500L,
            cpuUsagePercentTrigger = 65,
            consecutiveResourceSamplesTrigger = 2
        )
        evaluator.resetSession(nowMs = 0L)

        assertNull(evaluator.onResourceSample(heapUsagePercent = 40, cpuUsagePercent = 72, nowMs = 1_000L))
        val alert = evaluator.onResourceSample(heapUsagePercent = 42, cpuUsagePercent = 78, nowMs = 4_000L)
        assertNotNull(alert)
        assertEquals(PerformanceAlertReason.HIGH_CPU, alert?.reason)
    }

    @Test
    fun backgroundStateDisablesAllAnimationsImmediately() {
        val foreground = PerformanceOptimizationState(
            settings = PerformanceSettings(),
            isAppInForeground = true
        )
        assertTrue(foreground.canAnimateGeneral)
        assertTrue(foreground.canAnimateBackgrounds)
        assertTrue(foreground.canAnimateVisualizer)
        assertTrue(foreground.canAnimateGifs)
        assertTrue(foreground.canAnimateVinyl)

        val backgrounded = foreground.copy(isAppInForeground = false)
        assertFalse(backgrounded.canAnimateGeneral)
        assertFalse(backgrounded.canAnimateBackgrounds)
        assertFalse(backgrounded.canAnimateVisualizer)
        assertFalse(backgrounded.canAnimateGifs)
        assertFalse(backgrounded.canAnimateVinyl)
        assertFalse(backgrounded.hasAnyActiveAnimation)
    }

    @Test
    fun thermalProtectionDisablesAnimationsUnderSevereHeatAndThrottlesStepUnderLightHeat() {
        val normal = PerformanceOptimizationState(
            settings = PerformanceSettings(thermalProtectionEnabled = true),
            isLightThermalThrottle = false,
            isThermalThrottling = false
        )
        assertEquals(33L, normal.preferredAnimationStepMs)
        assertTrue(normal.canAnimateGeneral)

        val lightHeat = normal.copy(isLightThermalThrottle = true)
        assertEquals(48L, lightHeat.preferredAnimationStepMs)
        assertTrue(lightHeat.canAnimateGeneral)

        val severeHeatProtected = normal.copy(isThermalThrottling = true)
        assertFalse(severeHeatProtected.canAnimateGeneral)
        assertFalse(severeHeatProtected.canAnimateBackgrounds)
        assertFalse(severeHeatProtected.canAnimateVisualizer)
        assertFalse(severeHeatProtected.canAnimateGifs)
        assertFalse(severeHeatProtected.canAnimateVinyl)

        // When user explicitly disables thermal protection, thermal throttling does not force-stop animations
        val severeHeatUnprotected = severeHeatProtected.copy(
            settings = PerformanceSettings(thermalProtectionEnabled = false)
        )
        assertTrue(severeHeatUnprotected.canAnimateGeneral)
        assertEquals(33L, severeHeatUnprotected.copy(isLightThermalThrottle = true).preferredAnimationStepMs)
    }

    @Test
    fun evaluatorOnFrameDurationMsDetectsSevereFreezeAndSustainedJank() {
        val evaluator = PerformanceMonitorEvaluator(
            warmupGraceMs = 500L,
            jankFrameThresholdMs = 45L,
            severeFreezeThresholdMs = 400L,
            jankWindowMs = 3_000L,
            jankCountTrigger = 4
        )
        evaluator.resetSession(nowMs = 0L)

        // During warmup -> ignored
        assertNull(evaluator.onFrameDurationMs(frameDurationMs = 500L, nowMs = 200L))
        // After warmup, normal frame -> null
        assertNull(evaluator.onFrameDurationMs(frameDurationMs = 16L, nowMs = 1_000L))
        // Severe freeze -> UI_STUTTER
        val freezeAlert = evaluator.onFrameDurationMs(frameDurationMs = 450L, nowMs = 1_500L)
        assertNotNull(freezeAlert)
        assertEquals(PerformanceAlertReason.UI_STUTTER, freezeAlert?.reason)

        // Fresh session for sustained jank via FrameMetrics duration
        evaluator.resetSession(nowMs = 0L)
        var lowFpsAlert: PerformanceAlertEvent? = null
        for (i in 1..4) {
            lowFpsAlert = evaluator.onFrameDurationMs(frameDurationMs = 60L, nowMs = 1_000L + i * 100L)
        }
        assertNotNull(lowFpsAlert)
        assertEquals(PerformanceAlertReason.LOW_FPS, lowFpsAlert?.reason)
    }

    @Test
    fun evaluatorEmitsHighThermalAlertAndRespectsCooldown() {
        val evaluator = PerformanceMonitorEvaluator(
            warmupGraceMs = 500L,
            alertCooldownMs = 60_000L
        )
        evaluator.resetSession(nowMs = 0L)

        // During warmup -> ignored
        assertNull(evaluator.onSevereThermalStatus(nowMs = 200L))
        // After warmup -> emits HIGH_THERMAL
        val alert = evaluator.onSevereThermalStatus(nowMs = 1_000L)
        assertNotNull(alert)
        assertEquals(PerformanceAlertReason.HIGH_THERMAL, alert?.reason)

        evaluator.startCooldown(nowMs = 1_000L)
        assertNull(evaluator.onSevereThermalStatus(nowMs = 10_000L))
    }

    @Test
    fun fpsCounterSettingDefaultsOffAndSurvivesOptimizeRestore() {
        val defaultSettings = PerformanceSettings()
        assertFalse(defaultSettings.showFpsCounterEnabled)

        val enabled = defaultSettings.copy(showFpsCounterEnabled = true)
        val optimized = PerformanceOptimizationManager.buildOptimizedSettings(enabled)
        assertTrue(optimized.showFpsCounterEnabled)

        val restored = PerformanceOptimizationManager.buildRestoredSettings(optimized)
        assertTrue(restored.showFpsCounterEnabled)
    }

    @Test
    fun computeFpsCalculatesAccurateFrameRatesAndGuardsInvalidInputs() {
        assertEquals(0, computeFps(frameCount = 0, elapsedNanos = 500_000_000L))
        assertEquals(0, computeFps(frameCount = 30, elapsedNanos = 0L))
        assertEquals(60, computeFps(frameCount = 30, elapsedNanos = 500_000_000L))
        assertEquals(120, computeFps(frameCount = 60, elapsedNanos = 500_000_000L))
        assertEquals(30, computeFps(frameCount = 15, elapsedNanos = 500_000_000L))
    }

    @Test
    fun fpsMetricsSamplerDoesNotReportFalseDropsOnIdleLtpoOr20FpsGif() {
        val sampler = FpsMetricsSampler(targetRefreshRateHz = 60)
        // Cold first draw is ignored
        assertNull(sampler.onFrame(vsyncTimestampNanos = 1_000_000_000L, totalDurationNanos = 450_000_000L, isFirstDraw = true))

        // Static screen / LTPO 1 Hz: one fast 4ms frame arrives every 1 second -> 60 FPS (not 1 FPS)
        assertNull(sampler.onFrame(vsyncTimestampNanos = 2_000_000_000L, totalDurationNanos = 4_000_000L))
        val afterIdleGap = sampler.onFrame(vsyncTimestampNanos = 3_000_000_000L, totalDurationNanos = 4_000_000L)
        assertEquals(60, afterIdleGap)

        // 20 FPS animated GIF avatar (~55ms interval, each frame renders in 4ms <= 16.6ms deadline) -> 60 FPS (not 18 FPS!)
        var t = 4_000_000_000L
        var gifReported: Int? = null
        repeat(12) {
            t += 55_000_000L
            val r = sampler.onFrame(
                vsyncTimestampNanos = t,
                totalDurationNanos = 4_000_000L,
                deadlineNanos = 16_666_666L
            )
            if (r != null) gifReported = r
        }
        assertEquals(60, gifReported)

        // Triple-buffered Android 12+ pipeline (deadline = 24ms, frame completes in 20ms <= deadline) -> 60 FPS
        var tbReported: Int? = null
        repeat(35) {
            t += 16_666_666L
            val r = sampler.onFrame(
                vsyncTimestampNanos = t,
                totalDurationNanos = 20_000_000L,
                deadlineNanos = 24_000_000L
            )
            if (r != null) tbReported = r
        }
        assertEquals(60, tbReported)
    }

    @Test
    fun fpsMetricsSamplerReportsSmooth60FpsAndCatchesRealStalls() {
        val sampler60 = FpsMetricsSampler(targetRefreshRateHz = 60)
        var t = 1_000_000_000L
        var reported: Int? = null
        repeat(35) {
            t += 16_666_666L
            val r = sampler60.onFrame(
                vsyncTimestampNanos = t,
                totalDurationNanos = 5_000_000L,
                deadlineNanos = 16_666_666L
            )
            if (r != null) reported = r
        }
        assertEquals(60, reported)

        // Real 34ms slow rendering past 16.6ms deadline -> ~29 FPS
        val slowSampler = FpsMetricsSampler(targetRefreshRateHz = 60)
        var slowT = 1_000_000_000L
        var slowReported: Int? = null
        repeat(18) {
            slowT += 35_000_000L
            val r = slowSampler.onFrame(
                vsyncTimestampNanos = slowT,
                totalDurationNanos = 34_000_000L,
                deadlineNanos = 16_666_666L
            )
            if (r != null) slowReported = r
        }
        assertNotNull(slowReported)
        assertTrue("Expected ~28-30 FPS but got $slowReported", slowReported in 28..30)

        // Genuine 500ms UI freeze -> immediately reports 2 FPS
        val freezeReported = slowSampler.onFrame(
            vsyncTimestampNanos = slowT + 500_000_000L,
            totalDurationNanos = 500_000_000L,
            deadlineNanos = 16_666_666L
        )
        assertEquals(2, freezeReported)
    }

    @Test
    fun targetFpsLimitSanitizationAndRefreshRateModeSelection() {
        assertEquals(PerformanceOptimizationManager.FPS_LIMIT_AUTO, PerformanceOptimizationManager.sanitizeFpsLimit(0))
        assertEquals(PerformanceOptimizationManager.FPS_LIMIT_30, PerformanceOptimizationManager.sanitizeFpsLimit(30))
        assertEquals(PerformanceOptimizationManager.FPS_LIMIT_60, PerformanceOptimizationManager.sanitizeFpsLimit(60))
        assertEquals(PerformanceOptimizationManager.FPS_LIMIT_120, PerformanceOptimizationManager.sanitizeFpsLimit(120))
        assertEquals(PerformanceOptimizationManager.FPS_LIMIT_AUTO, PerformanceOptimizationManager.sanitizeFpsLimit(75))

        val modes120 = listOf(60f, 90f, 120f)
        assertEquals(null to 0f, resolvePreferredRefreshRateSelection(modes120, PerformanceOptimizationManager.FPS_LIMIT_AUTO))
        assertEquals(60f to 30f, resolvePreferredRefreshRateSelection(modes120, PerformanceOptimizationManager.FPS_LIMIT_30))
        assertEquals(60f to 60f, resolvePreferredRefreshRateSelection(modes120, PerformanceOptimizationManager.FPS_LIMIT_60))
        assertEquals(120f to 120f, resolvePreferredRefreshRateSelection(modes120, PerformanceOptimizationManager.FPS_LIMIT_120))

        // On a 60 Hz panel, requesting 120 FPS safely selects the highest supported mode (60 Hz)
        val modes60 = listOf(60f)
        assertEquals(60f to 60f, resolvePreferredRefreshRateSelection(modes60, PerformanceOptimizationManager.FPS_LIMIT_120))

        // On an LTPO panel with a native 30 Hz mode, 30 FPS selects the native 30 Hz mode
        val modesLtpo = listOf(30f, 60f, 120f)
        assertEquals(30f to 30f, resolvePreferredRefreshRateSelection(modesLtpo, PerformanceOptimizationManager.FPS_LIMIT_30))

        // Target FPS setting survives optimize/restore toggles
        val with120 = PerformanceSettings(targetFpsLimit = PerformanceOptimizationManager.FPS_LIMIT_120)
        assertEquals(16L, PerformanceOptimizationState(settings = with120).preferredAnimationStepMs)
        assertEquals(
            PerformanceOptimizationManager.FPS_LIMIT_120,
            PerformanceOptimizationManager.buildOptimizedSettings(with120).targetFpsLimit
        )
    }
}
