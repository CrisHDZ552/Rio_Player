package com.example.rio_player.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable

/**
 * Persistent user preferences for Rio Player visual optimization, thermal protection, and lag guard.
 */
@Immutable
data class PerformanceSettings(
    val animationsEnabled: Boolean = true,
    val backgroundEffectsEnabled: Boolean = true,
    val visualizerEnabled: Boolean = true,
    val gifAnimationsEnabled: Boolean = true,
    val vinylRotationEnabled: Boolean = true,
    val autoLagProtectionEnabled: Boolean = true,
    val thermalProtectionEnabled: Boolean = true,
    val showFpsCounterEnabled: Boolean = false,
    val targetFpsLimit: Int = PerformanceOptimizationManager.FPS_LIMIT_AUTO
) {
    val isOptimizedMode: Boolean
        get() = !animationsEnabled || (
            !backgroundEffectsEnabled &&
                !visualizerEnabled &&
                !gifAnimationsEnabled &&
                !vinylRotationEnabled
            )
}

/**
 * Reason why the real-time performance monitor paused animations and alerted the user.
 */
enum class PerformanceAlertReason {
    UI_STUTTER,
    LOW_FPS,
    HIGH_MEMORY,
    HIGH_CPU,
    HIGH_THERMAL
}

/**
 * Event emitted when lag, overheating, or heavy resource consumption is detected.
 */
@Immutable
data class PerformanceAlertEvent(
    val reason: PerformanceAlertReason,
    val metricDetailEs: String,
    val metricDetailEn: String,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Live runtime state exposed across Compose via [LocalPerformanceOptimization].
 *
 * When [isEmergencyPaused] or [isThermalThrottling] is true, or when [isAppInForeground] is false,
 * ALL UI animations pause immediately while background music playback continues uninterrupted.
 */
@Immutable
data class PerformanceOptimizationState(
    val settings: PerformanceSettings = PerformanceSettings(),
    val isEmergencyPaused: Boolean = false,
    val activeAlert: PerformanceAlertEvent? = null,
    val isAppInForeground: Boolean = true,
    val isThermalThrottling: Boolean = false,
    val isLightThermalThrottle: Boolean = false
) {
    val canAnimateGeneral: Boolean
        get() = settings.animationsEnabled &&
            !isEmergencyPaused &&
            isAppInForeground &&
            !(isThermalThrottling && settings.thermalProtectionEnabled)

    val canAnimateBackgrounds: Boolean
        get() = canAnimateGeneral && settings.backgroundEffectsEnabled

    val canAnimateVisualizer: Boolean
        get() = canAnimateGeneral && settings.visualizerEnabled

    val canAnimateGifs: Boolean
        get() = canAnimateGeneral && settings.gifAnimationsEnabled

    val canAnimateVinyl: Boolean
        get() = canAnimateGeneral && settings.vinylRotationEnabled

    /** Adaptive frame interval (ms) for custom Canvas/visualizer loops based on thermal status & user FPS target. */
    val preferredAnimationStepMs: Long
        get() = when {
            isLightThermalThrottle && settings.thermalProtectionEnabled -> 48L
            settings.targetFpsLimit == PerformanceOptimizationManager.FPS_LIMIT_30 -> 33L
            settings.targetFpsLimit == PerformanceOptimizationManager.FPS_LIMIT_120 -> 16L
            else -> 33L
        }

    val hasAnyActiveAnimation: Boolean
        get() = canAnimateGeneral && (
            settings.backgroundEffectsEnabled ||
                settings.visualizerEnabled ||
                settings.gifAnimationsEnabled ||
                settings.vinylRotationEnabled
            )
}

/**
 * SharedPreferences persistence for optimization settings.
 */
object PerformanceOptimizationManager {
    const val FPS_LIMIT_AUTO = 0
    const val FPS_LIMIT_30 = 30
    const val FPS_LIMIT_60 = 60
    const val FPS_LIMIT_120 = 120

    private const val PREFS_NAME = "rio_player_performance_optimization"

    private const val KEY_ANIMATIONS_ENABLED = "animations_enabled"
    private const val KEY_BACKGROUND_EFFECTS_ENABLED = "background_effects_enabled"
    private const val KEY_VISUALIZER_ENABLED = "visualizer_enabled"
    private const val KEY_GIF_ANIMATIONS_ENABLED = "gif_animations_enabled"
    private const val KEY_VINYL_ROTATION_ENABLED = "vinyl_rotation_enabled"
    private const val KEY_AUTO_LAG_PROTECTION_ENABLED = "auto_lag_protection_enabled"
    private const val KEY_THERMAL_PROTECTION_ENABLED = "thermal_protection_enabled"
    private const val KEY_SHOW_FPS_COUNTER_ENABLED = "show_fps_counter_enabled"
    private const val KEY_TARGET_FPS_LIMIT = "target_fps_limit"

    fun sanitizeFpsLimit(raw: Int): Int = when (raw) {
        FPS_LIMIT_30, FPS_LIMIT_60, FPS_LIMIT_120 -> raw
        else -> FPS_LIMIT_AUTO
    }

    private fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun loadSettings(context: Context): PerformanceSettings {
        val p = prefs(context)
        return PerformanceSettings(
            animationsEnabled = p.getBoolean(KEY_ANIMATIONS_ENABLED, true),
            backgroundEffectsEnabled = p.getBoolean(KEY_BACKGROUND_EFFECTS_ENABLED, true),
            visualizerEnabled = p.getBoolean(KEY_VISUALIZER_ENABLED, true),
            gifAnimationsEnabled = p.getBoolean(KEY_GIF_ANIMATIONS_ENABLED, true),
            vinylRotationEnabled = p.getBoolean(KEY_VINYL_ROTATION_ENABLED, true),
            autoLagProtectionEnabled = p.getBoolean(KEY_AUTO_LAG_PROTECTION_ENABLED, true),
            thermalProtectionEnabled = p.getBoolean(KEY_THERMAL_PROTECTION_ENABLED, true),
            showFpsCounterEnabled = p.getBoolean(KEY_SHOW_FPS_COUNTER_ENABLED, false),
            targetFpsLimit = sanitizeFpsLimit(p.getInt(KEY_TARGET_FPS_LIMIT, FPS_LIMIT_AUTO))
        )
    }

    fun saveSettings(context: Context, settings: PerformanceSettings) {
        prefs(context).edit()
            .putBoolean(KEY_ANIMATIONS_ENABLED, settings.animationsEnabled)
            .putBoolean(KEY_BACKGROUND_EFFECTS_ENABLED, settings.backgroundEffectsEnabled)
            .putBoolean(KEY_VISUALIZER_ENABLED, settings.visualizerEnabled)
            .putBoolean(KEY_GIF_ANIMATIONS_ENABLED, settings.gifAnimationsEnabled)
            .putBoolean(KEY_VINYL_ROTATION_ENABLED, settings.vinylRotationEnabled)
            .putBoolean(KEY_AUTO_LAG_PROTECTION_ENABLED, settings.autoLagProtectionEnabled)
            .putBoolean(KEY_THERMAL_PROTECTION_ENABLED, settings.thermalProtectionEnabled)
            .putBoolean(KEY_SHOW_FPS_COUNTER_ENABLED, settings.showFpsCounterEnabled)
            .putInt(KEY_TARGET_FPS_LIMIT, sanitizeFpsLimit(settings.targetFpsLimit))
            .apply()
    }

    fun buildOptimizedSettings(current: PerformanceSettings): PerformanceSettings {
        return current.copy(
            animationsEnabled = false,
            backgroundEffectsEnabled = false,
            visualizerEnabled = false,
            gifAnimationsEnabled = false,
            vinylRotationEnabled = false
        )
    }

    fun buildRestoredSettings(current: PerformanceSettings): PerformanceSettings {
        return current.copy(
            animationsEnabled = true,
            backgroundEffectsEnabled = true,
            visualizerEnabled = true,
            gifAnimationsEnabled = true,
            vinylRotationEnabled = true
        )
    }
}

/**
 * Pure, deterministic performance evaluator that detects:
 * 1. Severe UI freezes / stuttering ("se traba") via Choreographer frame deltas.
 * 2. Sustained heavy frame drops (low FPS).
 * 3. High JVM heap / RAM pressure.
 * 4. Sustained high process CPU consumption.
 *
 * Includes a startup/resume warmup grace period and post-dismissal cooldown
 * to avoid false positives.
 */
class PerformanceMonitorEvaluator(
    private val warmupGraceMs: Long = DEFAULT_WARMUP_GRACE_MS,
    private val alertCooldownMs: Long = DEFAULT_ALERT_COOLDOWN_MS,
    private val severeFreezeThresholdMs: Long = SEVERE_FREEZE_MS,
    private val moderateStallThresholdMs: Long = MODERATE_STALL_MS,
    private val jankFrameThresholdMs: Long = JANK_FRAME_MS,
    private val jankWindowMs: Long = JANK_WINDOW_MS,
    private val jankCountTrigger: Int = JANK_COUNT_TRIGGER,
    private val heapPressurePercentTrigger: Int = HEAP_PRESSURE_PERCENT_TRIGGER,
    private val cpuUsagePercentTrigger: Int = CPU_USAGE_PERCENT_TRIGGER,
    private val consecutiveResourceSamplesTrigger: Int = CONSECUTIVE_RESOURCE_SAMPLES_TRIGGER
) {
    private var monitoringStartedAtMs: Long = -1L
    private var cooldownUntilMs: Long = 0L
    private var lastFrameTimeNanos: Long = 0L

    private val recentJankTimestampsMs = ArrayDeque<Long>()
    private val recentModerateStallTimestampsMs = ArrayDeque<Long>()

    private var consecutiveHighMemorySamples: Int = 0
    private var consecutiveHighCpuSamples: Int = 0

    @Synchronized
    fun resetSession(nowMs: Long) {
        monitoringStartedAtMs = nowMs
        lastFrameTimeNanos = 0L
        recentJankTimestampsMs.clear()
        recentModerateStallTimestampsMs.clear()
        consecutiveHighMemorySamples = 0
        consecutiveHighCpuSamples = 0
    }

    @Synchronized
    fun startCooldown(nowMs: Long) {
        cooldownUntilMs = nowMs + alertCooldownMs
        resetSession(nowMs)
    }

    private fun isInWarmupOrCooldown(nowMs: Long): Boolean {
        if (monitoringStartedAtMs < 0L) {
            monitoringStartedAtMs = nowMs
            return true
        }
        if (nowMs < cooldownUntilMs) return true
        return (nowMs - monitoringStartedAtMs) < warmupGraceMs
    }

    /**
     * Feeds a UI VSYNC frame timestamp (nanoseconds).
     * Returns a [PerformanceAlertEvent] if severe stutter or sustained low FPS is detected.
     */
    @Synchronized
    fun onFrame(frameTimeNanos: Long, nowMs: Long): PerformanceAlertEvent? {
        if (isInWarmupOrCooldown(nowMs)) {
            lastFrameTimeNanos = frameTimeNanos
            return null
        }

        val prev = lastFrameTimeNanos
        lastFrameTimeNanos = frameTimeNanos
        if (prev == 0L || frameTimeNanos <= prev) return null

        val deltaMs = (frameTimeNanos - prev) / 1_000_000L

        // Ignore huge gaps caused by OS activity pause/screen-off (> 4 seconds)
        if (deltaMs > MAX_VALID_FRAME_GAP_MS) {
            recentJankTimestampsMs.clear()
            recentModerateStallTimestampsMs.clear()
            return null
        }

        return evaluateFrameDurationMs(deltaMs, nowMs)
    }

    /**
     * Evaluates an actual hardware-reported UI frame duration (from Window FrameMetrics)
     * with zero Choreographer idle wakeups.
     */
    @Synchronized
    fun onFrameDurationMs(frameDurationMs: Long, nowMs: Long): PerformanceAlertEvent? {
        if (isInWarmupOrCooldown(nowMs)) return null
        if (frameDurationMs <= 0L || frameDurationMs > MAX_VALID_FRAME_GAP_MS) return null
        return evaluateFrameDurationMs(frameDurationMs, nowMs)
    }

    private fun evaluateFrameDurationMs(deltaMs: Long, nowMs: Long): PerformanceAlertEvent? {
        // 1. Single severe UI freeze
        if (deltaMs >= severeFreezeThresholdMs) {
            return PerformanceAlertEvent(
                reason = PerformanceAlertReason.UI_STUTTER,
                metricDetailEs = "Congelamiento detectado (${deltaMs} ms sin respuesta visual)",
                metricDetailEn = "UI freeze detected (${deltaMs} ms visual stall)",
                timestampMs = nowMs
            )
        }

        // 2. Repeated moderate stalls within rolling window
        if (deltaMs >= moderateStallThresholdMs) {
            recentModerateStallTimestampsMs.addLast(nowMs)
            while (recentModerateStallTimestampsMs.isNotEmpty() &&
                nowMs - recentModerateStallTimestampsMs.first() > MODERATE_STALL_WINDOW_MS
            ) {
                recentModerateStallTimestampsMs.removeFirst()
            }
            if (recentModerateStallTimestampsMs.size >= MODERATE_STALL_COUNT_TRIGGER) {
                return PerformanceAlertEvent(
                    reason = PerformanceAlertReason.UI_STUTTER,
                    metricDetailEs = "La interfaz se trabó varias veces seguidas (${deltaMs} ms)",
                    metricDetailEn = "Repeated UI stutters detected (${deltaMs} ms)",
                    timestampMs = nowMs
                )
            }
        }

        // 3. Sustained janky frames (low FPS)
        if (deltaMs >= jankFrameThresholdMs) {
            recentJankTimestampsMs.addLast(nowMs)
            while (recentJankTimestampsMs.isNotEmpty() &&
                nowMs - recentJankTimestampsMs.first() > jankWindowMs
            ) {
                recentJankTimestampsMs.removeFirst()
            }
            if (recentJankTimestampsMs.size >= jankCountTrigger) {
                return PerformanceAlertEvent(
                    reason = PerformanceAlertReason.LOW_FPS,
                    metricDetailEs = "${recentJankTimestampsMs.size} cuadros lentos detectados en los últimos segundos",
                    metricDetailEn = "${recentJankTimestampsMs.size} dropped frames detected in the last few seconds",
                    timestampMs = nowMs
                )
            }
        }

        return null
    }

    /**
     * Feeds a severe Android PowerManager thermal status event.
     */
    @Synchronized
    fun onSevereThermalStatus(nowMs: Long): PerformanceAlertEvent? {
        if (isInWarmupOrCooldown(nowMs)) return null
        return PerformanceAlertEvent(
            reason = PerformanceAlertReason.HIGH_THERMAL,
            metricDetailEs = "El sistema reportó calentamiento elevado del dispositivo",
            metricDetailEn = "System reported elevated device temperature",
            timestampMs = nowMs
        )
    }

    /**
     * Feeds a periodic memory + CPU resource sample.
     *
     * @param heapUsagePercent Percentage of max JVM heap currently in use (0..100).
     * @param cpuUsagePercent Estimated process CPU usage percentage across available cores (0..100+).
     */
    @Synchronized
    fun onResourceSample(
        heapUsagePercent: Int,
        cpuUsagePercent: Int,
        nowMs: Long
    ): PerformanceAlertEvent? {
        if (isInWarmupOrCooldown(nowMs)) return null

        if (heapUsagePercent >= heapPressurePercentTrigger) {
            consecutiveHighMemorySamples++
            if (consecutiveHighMemorySamples >= consecutiveResourceSamplesTrigger) {
                return PerformanceAlertEvent(
                    reason = PerformanceAlertReason.HIGH_MEMORY,
                    metricDetailEs = "Uso de memoria elevado ($heapUsagePercent% de RAM asignada)",
                    metricDetailEn = "High memory usage ($heapUsagePercent% of allocated RAM)",
                    timestampMs = nowMs
                )
            }
        } else {
            consecutiveHighMemorySamples = 0
        }

        if (cpuUsagePercent >= cpuUsagePercentTrigger) {
            consecutiveHighCpuSamples++
            if (consecutiveHighCpuSamples >= consecutiveResourceSamplesTrigger) {
                return PerformanceAlertEvent(
                    reason = PerformanceAlertReason.HIGH_CPU,
                    metricDetailEs = "Consumo elevado de CPU (~$cpuUsagePercent% sostenido)",
                    metricDetailEn = "High sustained CPU usage (~$cpuUsagePercent%)",
                    timestampMs = nowMs
                )
            }
        } else {
            consecutiveHighCpuSamples = 0
        }

        return null
    }

    /**
     * Feeds an Android system low-memory trim callback.
     */
    @Synchronized
    fun onSystemLowMemory(nowMs: Long): PerformanceAlertEvent? {
        if (isInWarmupOrCooldown(nowMs)) return null
        return PerformanceAlertEvent(
            reason = PerformanceAlertReason.HIGH_MEMORY,
            metricDetailEs = "El sistema reportó poca memoria disponible",
            metricDetailEn = "System reported critically low available memory",
            timestampMs = nowMs
        )
    }

    companion object {
        const val DEFAULT_WARMUP_GRACE_MS = 4_500L
        const val DEFAULT_ALERT_COOLDOWN_MS = 180_000L // 3 minutes after user declines
        const val SEVERE_FREEZE_MS = 450L
        const val MODERATE_STALL_MS = 220L
        const val MODERATE_STALL_WINDOW_MS = 4_000L
        const val MODERATE_STALL_COUNT_TRIGGER = 2
        const val JANK_FRAME_MS = 45L
        const val JANK_WINDOW_MS = 3_000L
        const val JANK_COUNT_TRIGGER = 20
        const val MAX_VALID_FRAME_GAP_MS = 4_000L
        const val HEAP_PRESSURE_PERCENT_TRIGGER = 84
        const val CPU_USAGE_PERCENT_TRIGGER = 65
        const val CONSECUTIVE_RESOURCE_SAMPLES_TRIGGER = 2
    }
}
