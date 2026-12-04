package com.example.rio_player.ui.performance

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.view.Display
import android.view.FrameMetrics
import android.view.Window
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.rio_player.data.AvatarStorageManager
import com.example.rio_player.data.PerformanceAlertEvent
import com.example.rio_player.data.PerformanceAlertReason
import com.example.rio_player.data.PerformanceMonitorEvaluator
import com.example.rio_player.data.PerformanceOptimizationManager
import com.example.rio_player.data.PerformanceOptimizationState
import com.example.rio_player.data.PerformanceSettings
import com.example.rio_player.player.AudioPlayerManager
import com.example.rio_player.player.ThemeArtworkGenerator
import com.example.rio_player.widget.RioPlayerWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@Stable
interface PerformanceOptimizationController {
    fun updateSettings(transform: (PerformanceSettings) -> PerformanceSettings)
    fun confirmOptimizeAndDisableAnimations(dontRemindAgain: Boolean = false)
    fun dismissAlertAndResumeAnimations(dontRemindAgain: Boolean = false)
    fun restoreAllAnimations()
    fun triggerTestLagAlert(reason: PerformanceAlertReason = PerformanceAlertReason.UI_STUTTER)
}

private val NoOpPerformanceController = object : PerformanceOptimizationController {
    override fun updateSettings(transform: (PerformanceSettings) -> PerformanceSettings) = Unit
    override fun confirmOptimizeAndDisableAnimations(dontRemindAgain: Boolean) = Unit
    override fun dismissAlertAndResumeAnimations(dontRemindAgain: Boolean) = Unit
    override fun restoreAllAnimations() = Unit
    override fun triggerTestLagAlert(reason: PerformanceAlertReason) = Unit
}

val LocalPerformanceOptimization = compositionLocalOf { PerformanceOptimizationState() }
val LocalPerformanceController = compositionLocalOf<PerformanceOptimizationController> { NoOpPerformanceController }

/**
 * Tracks whether the current screen/layer is actually visible (not occluded by an opaque full-screen
 * overlay or inside a closed navigation drawer). Hidden layers automatically suspend all animations
 * and GIF decoding to prevent stacked GPU rendering and overheating.
 */
val LocalScreenAnimationsActive = compositionLocalOf { true }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Returns the highest refresh rate (Hz) supported by the current display at its active resolution.
 */
fun detectMaxDisplayRefreshRateHz(context: Context): Int {
    return runCatching {
        val display = context.findActivity()?.display ?: context.display ?: return 60
        val currentMode = display.mode
        val sameResMax = display.supportedModes
            .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
            .maxOfOrNull { it.refreshRate.roundToInt() }
        (sameResMax ?: display.refreshRate.roundToInt()).coerceIn(60, 240)
    }.getOrDefault(60)
}

internal fun resolvePreferredRefreshRateSelection(
    availableRatesHz: List<Float>,
    targetFpsLimit: Int
): Pair<Float?, Float> {
    if (availableRatesHz.isEmpty()) {
        val fallbackRate = if (targetFpsLimit == PerformanceOptimizationManager.FPS_LIMIT_AUTO) 0f else targetFpsLimit.toFloat()
        return null to fallbackRate
    }
    return when (PerformanceOptimizationManager.sanitizeFpsLimit(targetFpsLimit)) {
        PerformanceOptimizationManager.FPS_LIMIT_AUTO -> null to 0f
        PerformanceOptimizationManager.FPS_LIMIT_30 -> {
            val native30 = availableRatesHz.firstOrNull { it in 24f..35f }
            val chosenModeRate = native30 ?: availableRatesHz.minOrNull()
            chosenModeRate to 30f
        }
        PerformanceOptimizationManager.FPS_LIMIT_60 -> {
            val closest60 = availableRatesHz.minByOrNull { abs(it - 60f) }
            closest60 to 60f
        }
        PerformanceOptimizationManager.FPS_LIMIT_120 -> {
            val underOrEqual120 = availableRatesHz.filter { it <= 125f }.maxOrNull()
            val best = underOrEqual120 ?: availableRatesHz.maxOrNull()
            best to (best ?: 120f)
        }
        else -> null to 0f
    }
}

private fun applyWindowRefreshRateLimit(window: Window, targetFpsLimit: Int) {
    runCatching {
        val display: Display? = window.context.display
        val currentMode = display?.mode
        val sameResModes = if (display != null && currentMode != null) {
            display.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
        } else {
            emptyList()
        }

        val (selectedModeRate, preferredRateHz) = resolvePreferredRefreshRateSelection(
            availableRatesHz = sameResModes.map { it.refreshRate },
            targetFpsLimit = targetFpsLimit
        )
        val matchedMode = if (selectedModeRate != null) {
            sameResModes.minByOrNull { abs(it.refreshRate - selectedModeRate) }
        } else {
            null
        }

        val attrs = window.attributes
        val newModeId = matchedMode?.modeId ?: 0
        var changed = attrs.preferredDisplayModeId != newModeId || attrs.preferredRefreshRate != preferredRateHz
        attrs.preferredDisplayModeId = newModeId
        attrs.preferredRefreshRate = preferredRateHz

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val allowTouchBoost = targetFpsLimit == PerformanceOptimizationManager.FPS_LIMIT_AUTO ||
                targetFpsLimit == PerformanceOptimizationManager.FPS_LIMIT_120
            if (attrs.frameRateBoostOnTouchEnabled != allowTouchBoost) {
                attrs.frameRateBoostOnTouchEnabled = allowTouchBoost
                changed = true
            }
        }
        if (changed) {
            window.attributes = attrs
        }
    }
}

/**
 * Provides global performance optimization state, persists settings, wires lifecycle foreground state
 * directly into animations, and runs a zero-idle-wakeup FrameMetrics + PowerManager thermal monitor.
 *
 * When lag, overheating, or heavy resource usage is detected:
 * - Immediately pauses heavy UI animations so the device stays cool and responsive
 *   (music playback in AudioPlayerManager / MusicPlaybackService is NEVER interrupted).
 * - Automatically trims in-memory bitmap caches when backgrounded or under memory pressure.
 */
@Composable
fun ProvidePerformanceOptimization(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val activityWindow = remember(context) { context.findActivity()?.window }
    val lifecycleOwner = LocalLifecycleOwner.current

    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    var state by remember {
        mutableStateOf(
            PerformanceOptimizationState(
                settings = PerformanceOptimizationManager.loadSettings(appContext),
                isAppInForeground = isResumed
            )
        )
    }

    val evaluator = remember { PerformanceMonitorEvaluator() }

    val triggerAlert: (PerformanceAlertEvent) -> Unit = remember {
        { event ->
            if (state.activeAlert == null && state.hasAnyActiveAnimation) {
                state = state.copy(
                    isEmergencyPaused = true,
                    activeAlert = event
                )
            }
        }
    }

    val controller = remember(appContext) {
        object : PerformanceOptimizationController {
            override fun updateSettings(transform: (PerformanceSettings) -> PerformanceSettings) {
                val updated = transform(state.settings)
                PerformanceOptimizationManager.saveSettings(appContext, updated)
                state = state.copy(
                    settings = updated,
                    isEmergencyPaused = if (!updated.animationsEnabled) false else state.isEmergencyPaused,
                    activeAlert = if (!updated.animationsEnabled) null else state.activeAlert
                )
            }

            override fun confirmOptimizeAndDisableAnimations(dontRemindAgain: Boolean) {
                val baseOptimized = PerformanceOptimizationManager.buildOptimizedSettings(state.settings)
                val optimized = if (dontRemindAgain) {
                    baseOptimized.copy(autoLagProtectionEnabled = false)
                } else {
                    baseOptimized
                }
                PerformanceOptimizationManager.saveSettings(appContext, optimized)
                state = state.copy(
                    settings = optimized,
                    isEmergencyPaused = false,
                    activeAlert = null
                )
            }

            override fun dismissAlertAndResumeAnimations(dontRemindAgain: Boolean) {
                evaluator.startCooldown(SystemClock.elapsedRealtime())
                val updatedSettings = if (dontRemindAgain) {
                    state.settings.copy(autoLagProtectionEnabled = false).also {
                        PerformanceOptimizationManager.saveSettings(appContext, it)
                    }
                } else {
                    state.settings
                }
                state = state.copy(
                    settings = updatedSettings,
                    isEmergencyPaused = false,
                    activeAlert = null
                )
            }

            override fun restoreAllAnimations() {
                val restored = PerformanceOptimizationManager.buildRestoredSettings(state.settings)
                PerformanceOptimizationManager.saveSettings(appContext, restored)
                evaluator.resetSession(SystemClock.elapsedRealtime())
                state = state.copy(
                    settings = restored,
                    isEmergencyPaused = false,
                    activeAlert = null
                )
            }

            override fun triggerTestLagAlert(reason: PerformanceAlertReason) {
                val (detailEs, detailEn) = when (reason) {
                    PerformanceAlertReason.UI_STUTTER ->
                        "Prueba Admin: congelamiento simulado (520 ms sin respuesta visual)" to
                            "Admin preview: simulated UI freeze (520 ms visual stall)"
                    PerformanceAlertReason.LOW_FPS ->
                        "Prueba Admin: caída simulada de FPS (24 cuadros lentos)" to
                            "Admin preview: simulated FPS drop (24 dropped frames)"
                    PerformanceAlertReason.HIGH_MEMORY ->
                        "Prueba Admin: uso elevado de RAM simulado (89% de memoria)" to
                            "Admin preview: simulated high RAM usage (89% memory)"
                    PerformanceAlertReason.HIGH_CPU ->
                        "Prueba Admin: consumo elevado de CPU simulado (~78% sostenido)" to
                            "Admin preview: simulated high CPU usage (~78% sustained)"
                    PerformanceAlertReason.HIGH_THERMAL ->
                        "Prueba Admin: calentamiento térmico simulado del dispositivo" to
                            "Admin preview: simulated high device temperature"
                }
                state = state.copy(
                    isEmergencyPaused = true,
                    activeAlert = PerformanceAlertEvent(
                        reason = reason,
                        metricDetailEs = detailEs,
                        metricDetailEn = detailEn
                    )
                )
            }
        }
    }

    // Track foreground RESUMED state -> immediately suspends ALL animations & slows background audio polling!
    DisposableEffect(lifecycleOwner) {
        val syncForeground: (Boolean) -> Unit = { resumedNow ->
            if (resumedNow && !isResumed) {
                evaluator.resetSession(SystemClock.elapsedRealtime())
            }
            isResumed = resumedNow
            AudioPlayerManager.instance?.isUiForegroundActive = resumedNow
            if (state.isAppInForeground != resumedNow) {
                state = state.copy(isAppInForeground = resumedNow)
            }
        }
        syncForeground(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))

        val observer = LifecycleEventObserver { _, _ ->
            syncForeground(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            AudioPlayerManager.instance?.isUiForegroundActive = false
        }
    }

    // Apply user's requested FPS limit / refresh rate (Auto, 30, 60, 120 Hz) to the Activity Window
    LaunchedEffect(activityWindow, state.settings.targetFpsLimit, isResumed) {
        if (isResumed && activityWindow != null) {
            applyWindowRefreshRateLimit(activityWindow, state.settings.targetFpsLimit)
        }
    }

    // 1. Hardware Thermal Status + Battery Saver Listener (API 29+, minSdk 31)
    // Automatically cools down the app if Android reports moderate/severe thermal headroom pressure.
    DisposableEffect(appContext, isResumed) {
        if (!isResumed) {
            return@DisposableEffect onDispose {}
        }
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return@DisposableEffect onDispose {}
        val mainHandler = Handler(Looper.getMainLooper())

        fun applyThermalAndPowerState(thermalStatus: Int, powerSave: Boolean) {
            val moderateOrHigher = thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE
            val lightOrPowerSave = thermalStatus == PowerManager.THERMAL_STATUS_LIGHT || powerSave
            if (state.isThermalThrottling != moderateOrHigher || state.isLightThermalThrottle != lightOrPowerSave) {
                state = state.copy(
                    isThermalThrottling = moderateOrHigher,
                    isLightThermalThrottle = lightOrPowerSave
                )
            }
            if (thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE && state.settings.autoLagProtectionEnabled) {
                val alert = evaluator.onSevereThermalStatus(SystemClock.elapsedRealtime())
                if (alert != null) {
                    triggerAlert(alert)
                }
            }
        }

        runCatching {
            applyThermalAndPowerState(powerManager.currentThermalStatus, powerManager.isPowerSaveMode)
        }

        val thermalListener = PowerManager.OnThermalStatusChangedListener { status ->
            mainHandler.post {
                val powerSave = runCatching { powerManager.isPowerSaveMode }.getOrDefault(false)
                applyThermalAndPowerState(status, powerSave)
            }
        }
        val powerSaveReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val status = runCatching { powerManager.currentThermalStatus }.getOrDefault(PowerManager.THERMAL_STATUS_NONE)
                val powerSave = runCatching { powerManager.isPowerSaveMode }.getOrDefault(false)
                applyThermalAndPowerState(status, powerSave)
            }
        }

        runCatching { powerManager.addThermalStatusListener(thermalListener) }
        runCatching {
            appContext.registerReceiver(
                powerSaveReceiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            )
        }

        onDispose {
            runCatching { powerManager.removeThermalStatusListener(thermalListener) }
            runCatching { appContext.unregisterReceiver(powerSaveReceiver) }
        }
    }

    val shouldMonitor = isResumed &&
        state.settings.autoLagProtectionEnabled &&
        state.hasAnyActiveAnimation &&
        state.activeAlert == null

    // 2. Zero-Idle-Overhead UI Jank Monitor via Hardware Window.OnFrameMetricsAvailableListener
    // Unlike Choreographer.postFrameCallback, this NEVER wakes the display/CPU when the UI is idle!
    DisposableEffect(activityWindow, shouldMonitor) {
        if (!shouldMonitor || activityWindow == null) {
            return@DisposableEffect onDispose {}
        }

        evaluator.resetSession(SystemClock.elapsedRealtime())
        val mainHandler = Handler(Looper.getMainLooper())
        val metricsThread = HandlerThread("RioFrameMetrics").apply { start() }
        val metricsHandler = Handler(metricsThread.looper)
        var active = true

        val listener = Window.OnFrameMetricsAvailableListener { _, frameMetrics, _ ->
            if (!active) return@OnFrameMetricsAvailableListener
            if (frameMetrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L) return@OnFrameMetricsAvailableListener
            val totalNanos = frameMetrics.getMetric(FrameMetrics.TOTAL_DURATION)
            val durationMs = totalNanos / 1_000_000L
            val alert = evaluator.onFrameDurationMs(durationMs, SystemClock.elapsedRealtime())
            if (alert != null) {
                active = false
                mainHandler.post { triggerAlert(alert) }
            }
        }

        runCatching {
            activityWindow.addOnFrameMetricsAvailableListener(listener, metricsHandler)
        }

        onDispose {
            active = false
            runCatching { activityWindow.removeOnFrameMetricsAvailableListener(listener) }
            runCatching { metricsThread.quitSafely() }
        }
    }

    // 3. Periodic lightweight RAM & CPU consumption monitor (every 5 seconds while foregrounded)
    LaunchedEffect(shouldMonitor) {
        if (!shouldMonitor) return@LaunchedEffect

        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        var lastCpuMs = Process.getElapsedCpuTime()
        var lastWallMs = SystemClock.elapsedRealtime()

        while (isActive) {
            delay(5_000L)

            val sample = withContext(Dispatchers.Default) {
                val runtime = Runtime.getRuntime()
                val maxMem = runtime.maxMemory().coerceAtLeast(1L)
                val usedMem = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
                val heapPct = ((usedMem * 100L) / maxMem).toInt().coerceIn(0, 100)

                val nowCpuMs = Process.getElapsedCpuTime()
                val nowWallMs = SystemClock.elapsedRealtime()
                val wallDelta = (nowWallMs - lastWallMs).coerceAtLeast(1L)
                val cpuDelta = (nowCpuMs - lastCpuMs).coerceAtLeast(0L)
                lastCpuMs = nowCpuMs
                lastWallMs = nowWallMs

                val cpuPct = ((cpuDelta * 100L) / (wallDelta * cpuCores)).toInt().coerceIn(0, 100)
                Triple(heapPct, cpuPct, nowWallMs)
            }

            val alert = evaluator.onResourceSample(
                heapUsagePercent = sample.first,
                cpuUsagePercent = sample.second,
                nowMs = sample.third
            )
            if (alert != null) {
                triggerAlert(alert)
                break
            }
        }
    }

    // 4. System Memory Trim & Low-Memory Pressure Listener (ALWAYS trims bitmap caches cleanly!)
    val currentShouldMonitor by rememberUpdatedState(shouldMonitor)
    DisposableEffect(appContext) {
        val callback = object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) {
                @Suppress("DEPRECATION")
                val isCritical = level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                    level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
                @Suppress("DEPRECATION")
                val isHiddenOrMore = level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
                if (isHiddenOrMore || isCritical) {
                    AvatarStorageManager.clearMemoryCache()
                }
                if (isCritical) {
                    ThemeArtworkGenerator.clearMemoryCaches()
                    RioPlayerWidgetProvider.clearMemoryCaches()
                }
                if (isCritical && currentShouldMonitor) {
                    val alert = evaluator.onSystemLowMemory(SystemClock.elapsedRealtime())
                    if (alert != null) {
                        triggerAlert(alert)
                    }
                }
            }

            override fun onConfigurationChanged(newConfig: Configuration) = Unit

            @Deprecated("Deprecated in Java")
            override fun onLowMemory() {
                AvatarStorageManager.clearMemoryCache()
                ThemeArtworkGenerator.clearMemoryCaches()
                RioPlayerWidgetProvider.clearMemoryCaches()
                if (currentShouldMonitor) {
                    val alert = evaluator.onSystemLowMemory(SystemClock.elapsedRealtime())
                    if (alert != null) {
                        triggerAlert(alert)
                    }
                }
            }
        }

        appContext.registerComponentCallbacks(callback)
        onDispose {
            appContext.unregisterComponentCallbacks(callback)
        }
    }

    CompositionLocalProvider(
        LocalPerformanceOptimization provides state,
        LocalPerformanceController provides controller,
        LocalScreenAnimationsActive provides true
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
            FpsCounterOverlay(modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}
