package com.example.rio_player.data

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.PrintWriter
import java.io.StringWriter
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

/**
 * =========================================================================
 * CONFIGURACIÓN DE TELEGRAM PARA REPORTES DE FALLOS (EDITA ESTO CON TU USUARIO)
 * =========================================================================
 *
 * Reemplaza [DEVELOPER_TELEGRAM] con tu usuario o enlace de Telegram:
 *   - Solo usuario:       "MiUsuario"  o  "@MiUsuario"
 *   - Enlace directo:     "https://t.me/MiUsuario"
 *   - Grupo / invitación: "https://t.me/+codigo_de_invitacion"
 *
 * A partir de este valor, la pantalla de "Reportar fallo" mostrará tu Telegram
 * y abrirá el chat automáticamente con el diagnóstico técnico ya preparado.
 */
object BugReportConfig {
    const val DEVELOPER_TELEGRAM = "@leongarcia119"
    const val DEVELOPER_DISPLAY_NAME = "Kris"
}

enum class ProblemCategory(
    val labelEs: String,
    val labelEn: String
) {
    APP_CRASH("Cierre inesperado", "Unexpected crash"),
    PLAYBACK_ERROR("Reproducción de audio", "Audio playback"),
    PERFORMANCE("Rendimiento / Trabas", "Performance / Lag"),
    DOWNLOAD_ERROR("Descarga MP3", "MP3 Download"),
    FILE_OR_IMPORT("Archivos / Importar", "Files / Import"),
    UPDATE_ERROR("Actualizaciones", "Updates"),
    AUDIO_ENGINE("Motor de audio", "Audio engine"),
    USER_MANUAL("Otro problema", "Other issue")
}

enum class ProblemSeverity {
    INFO_WARNING,
    CRITICAL
}

data class DetectedProblem(
    val id: String = UUID.randomUUID().toString(),
    val category: ProblemCategory,
    val severity: ProblemSeverity,
    val titleEs: String,
    val titleEn: String,
    val summaryEs: String,
    val summaryEn: String,
    val technicalDetails: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
    val isFromPreviousCrash: Boolean = false
)

data class TelegramTarget(
    val isConfigured: Boolean,
    val displayHandle: String,
    val username: String?,
    val webUrl: String,
    val deepLinkUrl: String?,
    val supportsPrefilledText: Boolean
)

sealed class TelegramLaunchResult {
    data class Opened(val usedTelegramApp: Boolean, val copiedToClipboard: Boolean) : TelegramLaunchResult()
    data class NotConfigured(val copiedToClipboard: Boolean) : TelegramLaunchResult()
    data class Failed(val reason: String, val copiedToClipboard: Boolean) : TelegramLaunchResult()
}

enum class HistoricalCrashKind(
    val titleEs: String,
    val titleEn: String,
    val labelEs: String,
    val labelEn: String
) {
    JAVA_CRASH(
        titleEs = "Se detectó un crasheo anterior",
        titleEn = "Previous crash detected",
        labelEs = "Cierre inesperado (Java/Kotlin)",
        labelEn = "Unexpected crash (Java/Kotlin)"
    ),
    NATIVE_CRASH(
        titleEs = "Se detectó un crasheo nativo",
        titleEn = "Native crash detected",
        labelEs = "Fallo nativo del sistema / audio",
        labelEn = "Native system / audio crash"
    ),
    ANR(
        titleEs = "La app dejó de responder (ANR)",
        titleEn = "App stopped responding (ANR)",
        labelEs = "Bloqueo prolongado (ANR)",
        labelEn = "Application Not Responding (ANR)"
    )
}

data class HistoricalExitSummary(
    val timestampMs: Long,
    val kind: HistoricalCrashKind,
    val description: String,
    val traceExcerpt: String = "",
    val pssKb: Long = 0L,
    val rssKb: Long = 0L
)

/**
 * Pure JVM helper that selects the newest unreported system crash/ANR exit after [lastSeenExitTsMs],
 * deduplicating any exit already captured by our Java/Kotlin UncaughtExceptionHandler.
 */
internal fun resolveHistoricalCrashCandidate(
    exits: List<HistoricalExitSummary>,
    lastSeenExitTsMs: Long,
    pendingJavaCrashTsMs: Long? = null,
    dedupeWindowMs: Long = 15_000L
): HistoricalExitSummary? {
    if (lastSeenExitTsMs <= 0L) return null
    return exits
        .asSequence()
        .filter { it.timestampMs > lastSeenExitTsMs }
        .filter { exit ->
            pendingJavaCrashTsMs == null || abs(exit.timestampMs - pendingJavaCrashTsMs) > dedupeWindowMs
        }
        .maxByOrNull { it.timestampMs }
}

data class DiagnosticEnvironmentSnapshot(
    val appVersionName: String,
    val appVersionCode: Long,
    val androidRelease: String,
    val androidSdkInt: Int,
    val deviceManufacturer: String,
    val deviceModel: String,
    val activeThemeName: String,
    val activeLanguage: String,
    val heapUsedMb: Long,
    val heapMaxMb: Long,
    val isOptimizedMode: Boolean,
    val targetFpsLimit: Int,
    val currentScreen: String
)

/**
 * Pure JVM helper that decides when runtime problems should automatically open the
 * "Problem Detected -> Report via Telegram" prompt without spamming the user.
 */
class BugProblemTriggerEvaluator(
    private val repeatedErrorWindowMs: Long = 90_000L,
    private val repeatedErrorsTriggerCount: Int = 2,
    private val dismissCooldownMs: Long = 60_000L,
    private val criticalDedupeCooldownMs: Long = 20_000L
) {
    private val recentWarningTimestamps = ArrayDeque<Long>()
    private var lastDismissedAtMs: Long = -1L
    private var lastPromptTriggeredAtMs: Long = -1L

    fun onProblemRecorded(
        severity: ProblemSeverity,
        nowMs: Long,
        autoDetectEnabled: Boolean,
        isPromptCurrentlyVisible: Boolean,
        isFromPreviousCrash: Boolean = false
    ): Boolean {
        if (isFromPreviousCrash) {
            return autoDetectEnabled && !isPromptCurrentlyVisible
        }
        if (!autoDetectEnabled || isPromptCurrentlyVisible) return false

        if (severity == ProblemSeverity.CRITICAL) {
            if (lastPromptTriggeredAtMs >= 0L && (nowMs - lastPromptTriggeredAtMs) < criticalDedupeCooldownMs) {
                return false
            }
            lastPromptTriggeredAtMs = nowMs
            recentWarningTimestamps.clear()
            return true
        }

        // INFO_WARNING: respect post-dismissal cooldown and require repeated problems in sliding window
        if (lastDismissedAtMs >= 0L && (nowMs - lastDismissedAtMs) < dismissCooldownMs) {
            return false
        }

        recentWarningTimestamps.addLast(nowMs)
        while (recentWarningTimestamps.isNotEmpty() &&
            (nowMs - recentWarningTimestamps.first()) > repeatedErrorWindowMs
        ) {
            recentWarningTimestamps.removeFirst()
        }

        if (recentWarningTimestamps.size >= repeatedErrorsTriggerCount) {
            recentWarningTimestamps.clear()
            lastPromptTriggeredAtMs = nowMs
            return true
        }
        return false
    }

    fun markPromptDismissed(nowMs: Long) {
        lastDismissedAtMs = nowMs
        recentWarningTimestamps.clear()
    }

    fun reset() {
        recentWarningTimestamps.clear()
        lastDismissedAtMs = -1L
        lastPromptTriggeredAtMs = -1L
    }
}

object BugReportManager {

    private const val TAG = "BugReportManager"
    private const val PREFS_NAME = "rio_player_bug_reports_prefs"
    private const val KEY_AUTO_DETECT_PROMPT = "auto_detect_bug_prompt_enabled"
    private const val KEY_PENDING_CRASH_JSON = "pending_crash_report_json"
    private const val KEY_LAST_SEEN_EXIT_TS_MS = "last_seen_process_exit_timestamp_ms"
    private const val KEY_RECENT_PROBLEMS_JSON = "recent_problems_history_json"
    private const val BUG_REPORTS_CACHE_DIR = "bug_reports"
    private const val MAX_RECENT_PROBLEMS = 12
    private const val MAX_STACKTRACE_CHARS = 5500
    private const val MAX_TELEGRAM_PREFILL_CHARS = 1350

    private val PLACEHOLDER_HANDLES = setOf(
        "",
        "tu_usuario_telegram",
        "tu_usuario",
        "your_telegram_username",
        "telegram_username",
        "usuario_telegram"
    )

    private val crashHandlerInstalled = AtomicBoolean(false)
    private val historyLock = Any()
    private val triggerEvaluator = BugProblemTriggerEvaluator()

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var lastKnownThemeName: String = "KRIX_OTTER_BLUE"

    @Volatile
    private var lastKnownScreenName: String = "Home"

    private val _recentProblems = MutableStateFlow<List<DetectedProblem>>(emptyList())
    val recentProblems: StateFlow<List<DetectedProblem>> = _recentProblems.asStateFlow()

    private val _activeAutoPromptProblem = MutableStateFlow<DetectedProblem?>(null)
    val activeAutoPromptProblem: StateFlow<DetectedProblem?> = _activeAutoPromptProblem.asStateFlow()

    private val _pendingActionableToastProblem = MutableStateFlow<DetectedProblem?>(null)
    val pendingActionableToastProblem: StateFlow<DetectedProblem?> = _pendingActionableToastProblem.asStateFlow()

    fun updateRuntimeContext(themeName: String? = null, screenName: String? = null) {
        if (!themeName.isNullOrBlank()) {
            lastKnownThemeName = themeName
        }
        if (!screenName.isNullOrBlank()) {
            lastKnownScreenName = screenName
        }
    }

    fun isAutoDetectPromptEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_DETECT_PROMPT, true)
    }

    fun setAutoDetectPromptEnabled(context: Context, enabled: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AUTO_DETECT_PROMPT, enabled).apply()
    }

    /**
     * Installs a global UncaughtExceptionHandler so any unexpected crash is persisted synchronously
     * and offered to the user for Telegram reporting the next time Rio Player opens.
     */
    fun installCrashHandler(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        loadHistoryIfEmpty(appCtx)

        if (!crashHandlerInstalled.compareAndSet(false, true)) return

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                persistUncaughtCrashSynchronously(appCtx, thread, throwable)
            } catch (e: Throwable) {
                Log.e(TAG, "Failed persisting crash report", e)
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    private fun persistUncaughtCrashSynchronously(
        appContext: Context,
        thread: Thread,
        throwable: Throwable
    ) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val rawStack = sw.toString().take(MAX_STACKTRACE_CHARS)
        val exceptionName = throwable.javaClass.simpleName.ifBlank { throwable.javaClass.name }
        val exceptionMsg = throwable.message?.trim().orEmpty().take(240)
        val detailHeader = buildString {
            appendLine("Thread: ${thread.name}")
            appendLine("Theme: $lastKnownThemeName")
            appendLine("Screen: $lastKnownScreenName")
            appendLine("AppVersion: ${AppUpdateManager.getInstalledVersionName(appContext)} (${AppUpdateManager.getInstalledVersionCode(appContext)})")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine()
            append(rawStack)
        }

        val summaryEs = if (exceptionMsg.isNotBlank()) {
            "La app se cerró inesperadamente ($exceptionName: $exceptionMsg)."
        } else {
            "La app se cerró inesperadamente ($exceptionName)."
        }
        val summaryEn = if (exceptionMsg.isNotBlank()) {
            "The app closed unexpectedly ($exceptionName: $exceptionMsg)."
        } else {
            "The app closed unexpectedly ($exceptionName)."
        }

        val problem = DetectedProblem(
            category = ProblemCategory.APP_CRASH,
            severity = ProblemSeverity.CRITICAL,
            titleEs = "Cierre inesperado detectado",
            titleEn = "Unexpected crash detected",
            summaryEs = summaryEs,
            summaryEn = summaryEn,
            technicalDetails = detailHeader,
            timestampMs = System.currentTimeMillis(),
            isFromPreviousCrash = true
        )

        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // commit() guarantees synchronous disk write before the OS kills the crashed process
        prefs.edit()
            .putString(KEY_PENDING_CRASH_JSON, serializeProblem(problem).toString())
            .commit()
    }

    /**
     * Checks whether the previous app session ended with a crash or ANR:
     * 1. First inspects our persisted Java/Kotlin UncaughtExceptionHandler crash report (full stack trace).
     * 2. Falls back to Android's ActivityManager.getHistoricalProcessExitReasons() (API 30+, minSdk 31)
     *    to catch native crashes (REASON_CRASH_NATIVE), ANRs (REASON_ANR), or OS-level crashes.
     *
     * Safe to invoke on Dispatchers.IO.
     */
    fun checkPendingCrashOnLaunch(context: Context): DetectedProblem? {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        loadHistoryIfEmpty(appCtx)

        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(KEY_PENDING_CRASH_JSON, null)
        val javaCrashProblem = rawJson?.let { deserializeProblem(it) }
        if (rawJson != null && javaCrashProblem == null) {
            prefs.edit().remove(KEY_PENDING_CRASH_JSON).apply()
        }

        val systemExits = readHistoricalCrashExits(appCtx)
        val latestSystemExitTs = systemExits.maxOfOrNull { it.timestampMs } ?: 0L
        val lastSeenExitTs = prefs.getLong(KEY_LAST_SEEN_EXIT_TS_MS, 0L)

        // 1. Java/Kotlin uncaught crash captured directly with full stack trace
        if (javaCrashProblem != null) {
            val advancedWatermark = maxOf(lastSeenExitTs, latestSystemExitTs, javaCrashProblem.timestampMs)
            prefs.edit().putLong(KEY_LAST_SEEN_EXIT_TS_MS, advancedWatermark).apply()
            addProblemToHistory(appCtx, javaCrashProblem)
            if (isAutoDetectPromptEnabled(appCtx)) {
                _activeAutoPromptProblem.value = javaCrashProblem
            }
            return javaCrashProblem
        }

        // 2. Initialize system exit watermark on first run so old historical exits aren't falsely reported
        if (lastSeenExitTs <= 0L) {
            val baseline = maxOf(latestSystemExitTs, System.currentTimeMillis() - 1_000L)
            prefs.edit().putLong(KEY_LAST_SEEN_EXIT_TS_MS, baseline).apply()
            return null
        }

        // 3. Detect new native crashes, ANRs, or OS-level crashes via Android ApplicationExitInfo
        val candidate = resolveHistoricalCrashCandidate(
            exits = systemExits,
            lastSeenExitTsMs = lastSeenExitTs,
            pendingJavaCrashTsMs = null
        ) ?: return null

        prefs.edit().putLong(KEY_LAST_SEEN_EXIT_TS_MS, maxOf(lastSeenExitTs, candidate.timestampMs)).apply()

        val summaryEs = buildString {
            append("Android registró un ${candidate.kind.labelEs.lowercase(Locale.ROOT)} en la sesión anterior.")
            if (candidate.description.isNotBlank()) {
                append(" (${candidate.description.take(180)})")
            }
        }
        val summaryEn = buildString {
            append("Android recorded a ${candidate.kind.labelEn.lowercase(Locale.ROOT)} in the previous session.")
            if (candidate.description.isNotBlank()) {
                append(" (${candidate.description.take(180)})")
            }
        }
        val techDetails = buildString {
            appendLine("ExitSource: Android ApplicationExitInfo")
            appendLine("ExitKind: ${candidate.kind.name}")
            if (candidate.description.isNotBlank()) {
                appendLine("Description: ${candidate.description}")
            }
            if (candidate.pssKb > 0L || candidate.rssKb > 0L) {
                appendLine("MemoryAtExit: PSS=${candidate.pssKb / 1024L} MB, RSS=${candidate.rssKb / 1024L} MB")
            }
            if (candidate.traceExcerpt.isNotBlank()) {
                appendLine()
                append(candidate.traceExcerpt)
            }
        }.trim()

        val systemCrashProblem = DetectedProblem(
            category = ProblemCategory.APP_CRASH,
            severity = ProblemSeverity.CRITICAL,
            titleEs = candidate.kind.titleEs,
            titleEn = candidate.kind.titleEn,
            summaryEs = summaryEs,
            summaryEn = summaryEn,
            technicalDetails = techDetails,
            timestampMs = candidate.timestampMs,
            isFromPreviousCrash = true
        )

        addProblemToHistory(appCtx, systemCrashProblem)
        if (isAutoDetectPromptEnabled(appCtx)) {
            _activeAutoPromptProblem.value = systemCrashProblem
        }
        return systemCrashProblem
    }

    private fun readHistoricalCrashExits(appContext: Context): List<HistoricalExitSummary> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
        return runCatching {
            val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return emptyList()
            val reasons = activityManager.getHistoricalProcessExitReasons(appContext.packageName, 0, 5)
            reasons.mapNotNull { info ->
                val kind = when (info.reason) {
                    ApplicationExitInfo.REASON_CRASH -> HistoricalCrashKind.JAVA_CRASH
                    ApplicationExitInfo.REASON_CRASH_NATIVE -> HistoricalCrashKind.NATIVE_CRASH
                    ApplicationExitInfo.REASON_ANR -> HistoricalCrashKind.ANR
                    else -> null
                } ?: return@mapNotNull null

                val traceExcerpt = readBoundedExitTrace(info)
                HistoricalExitSummary(
                    timestampMs = info.timestamp,
                    kind = kind,
                    description = info.description?.trim().orEmpty(),
                    traceExcerpt = traceExcerpt,
                    pssKb = info.pss,
                    rssKb = info.rss
                )
            }
        }.onFailure { e ->
            Log.w(TAG, "Unable to inspect ApplicationExitInfo history", e)
        }.getOrDefault(emptyList())
    }

    private fun readBoundedExitTrace(info: ApplicationExitInfo): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return ""
        return runCatching {
            val stream = info.traceInputStream ?: return ""
            stream.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                    val sb = StringBuilder()
                    val buffer = CharArray(1024)
                    while (sb.length < MAX_STACKTRACE_CHARS) {
                        val read = reader.read(buffer, 0, minOf(buffer.size, MAX_STACKTRACE_CHARS - sb.length))
                        if (read <= 0) break
                        sb.append(buffer, 0, read)
                    }
                    sb.toString().trim()
                }
            }
        }.getOrDefault("")
    }

    /**
     * Used by Admin Mode to preview the crash-on-launch alert immediately.
     */
    fun triggerTestCrashAlertNow(): DetectedProblem {
        val simulated = buildSimulatedCrashProblem()
        _activeAutoPromptProblem.value = simulated
        return simulated
    }

    /**
     * Used by Admin Mode to persist a realistic simulated crash so closing and reopening Rio Player
     * triggers the real on-launch crash recovery dialog.
     */
    fun stageSimulatedCrashForNextLaunch(context: Context) {
        val simulated = buildSimulatedCrashProblem()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_PENDING_CRASH_JSON, serializeProblem(simulated).toString())
            .commit()
    }

    private fun buildSimulatedCrashProblem(): DetectedProblem {
        return DetectedProblem(
            category = ProblemCategory.APP_CRASH,
            severity = ProblemSeverity.CRITICAL,
            titleEs = "Cierre inesperado detectado",
            titleEn = "Unexpected crash detected",
            summaryEs = "La app se cerró inesperadamente (IllegalStateException: Prueba Admin de recuperación de crasheo).",
            summaryEn = "The app closed unexpectedly (IllegalStateException: Admin crash recovery preview).",
            technicalDetails = buildString {
                appendLine("Thread: main")
                appendLine("Theme: $lastKnownThemeName")
                appendLine("Screen: $lastKnownScreenName")
                appendLine("SimulatedEvent: ADMIN_CRASH_RECOVERY_PREVIEW")
                appendLine()
                appendLine("java.lang.IllegalStateException: Prueba Admin de recuperación de crasheo")
                appendLine("\tat com.example.rio_player.MainActivity.onCreate(MainActivity.kt:38)")
                appendLine("\tat com.example.rio_player.ui.components.HomeScreenKt.MainHomeScreen(HomeScreen.kt:241)")
            }.trim(),
            timestampMs = System.currentTimeMillis(),
            isFromPreviousCrash = true
        )
    }

    fun consumePendingCrash(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_PENDING_CRASH_JSON).apply()
    }

    /**
     * Records a detected runtime error/problem anywhere in the app.
     * - Persists it in the recent problems history so manual bug reports also include it.
     * - Optionally surfaces an actionable "Report" toast button or automatic Problem Detected prompt.
     */
    fun recordProblem(
        context: Context? = appContextRef,
        category: ProblemCategory,
        severity: ProblemSeverity = ProblemSeverity.INFO_WARNING,
        titleEs: String,
        titleEn: String,
        summaryEs: String,
        summaryEn: String,
        technicalDetails: String = "",
        throwable: Throwable? = null,
        emitActionableToast: Boolean = false
    ): DetectedProblem {
        val combinedTech = buildString {
            if (technicalDetails.isNotBlank()) {
                append(technicalDetails.trim())
            }
            if (throwable != null) {
                if (isNotEmpty()) appendLine().appendLine()
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                append(sw.toString().take(MAX_STACKTRACE_CHARS))
            }
        }

        val problem = DetectedProblem(
            category = category,
            severity = severity,
            titleEs = titleEs,
            titleEn = titleEn,
            summaryEs = summaryEs,
            summaryEn = summaryEn,
            technicalDetails = combinedTech,
            timestampMs = System.currentTimeMillis(),
            isFromPreviousCrash = false
        )

        val resolvedCtx = context?.applicationContext ?: appContextRef
        if (resolvedCtx != null) {
            appContextRef = resolvedCtx
            addProblemToHistory(resolvedCtx, problem)
        } else {
            synchronized(historyLock) {
                _recentProblems.value = (listOf(problem) + _recentProblems.value).take(MAX_RECENT_PROBLEMS)
            }
        }

        val autoEnabled = resolvedCtx?.let { isAutoDetectPromptEnabled(it) } ?: true
        val shouldAutoPrompt = synchronized(historyLock) {
            triggerEvaluator.onProblemRecorded(
                severity = severity,
                nowMs = SystemClock.elapsedRealtime(),
                autoDetectEnabled = autoEnabled,
                isPromptCurrentlyVisible = _activeAutoPromptProblem.value != null
            )
        }

        if (shouldAutoPrompt) {
            _activeAutoPromptProblem.value = problem
        } else if (emitActionableToast) {
            _pendingActionableToastProblem.value = problem
        }

        return problem
    }

    /**
     * Used by Admin Mode to simulate an automatic problem detection alert immediately.
     */
    fun triggerTestDetectedProblem(): DetectedProblem {
        val sample = DetectedProblem(
            category = ProblemCategory.PLAYBACK_ERROR,
            severity = ProblemSeverity.CRITICAL,
            titleEs = "Prueba Admin: Error detectado",
            titleEn = "Admin Test: Problem detected",
            summaryEs = "Simulación de fallo detectado automáticamente para probar el aviso y envío por Telegram.",
            summaryEn = "Simulated automatic error detection to preview the alert and Telegram reporting flow.",
            technicalDetails = buildString {
                appendLine("SimulatedEvent: ADMIN_BUG_DETECTION_PREVIEW")
                appendLine("Screen: $lastKnownScreenName")
                appendLine("Theme: $lastKnownThemeName")
                appendLine("Exception: PlaybackException(ERROR_CODE_DECODING_FAILED)")
                appendLine("StackTrace: com.example.rio_player.player.AudioPlayerManager.onPlayerError(AudioPlayerManager.kt:325)")
            },
            timestampMs = System.currentTimeMillis(),
            isFromPreviousCrash = false
        )
        _activeAutoPromptProblem.value = sample
        return sample
    }

    fun dismissAutoPrompt(context: Context? = appContextRef) {
        val current = _activeAutoPromptProblem.value
        _activeAutoPromptProblem.value = null
        synchronized(historyLock) {
            triggerEvaluator.markPromptDismissed(SystemClock.elapsedRealtime())
        }
        if (current?.isFromPreviousCrash == true && context != null) {
            consumePendingCrash(context)
        }
    }

    fun consumeActionableToastProblem() {
        _pendingActionableToastProblem.value = null
    }

    fun clearRecentProblems(context: Context) {
        synchronized(historyLock) {
            _recentProblems.value = emptyList()
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_RECENT_PROBLEMS_JSON)
            .remove(KEY_PENDING_CRASH_JSON)
            .apply()
    }

    private fun loadHistoryIfEmpty(appContext: Context) {
        synchronized(historyLock) {
            if (_recentProblems.value.isNotEmpty()) return
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_RECENT_PROBLEMS_JSON, null) ?: return
            val loaded = deserializeProblemList(raw)
            if (loaded.isNotEmpty()) {
                _recentProblems.value = loaded
            }
        }
    }

    private fun addProblemToHistory(appContext: Context, problem: DetectedProblem) {
        val updated = synchronized(historyLock) {
            val filtered = _recentProblems.value.filterNot { it.id == problem.id }
            val next = (listOf(problem) + filtered).take(MAX_RECENT_PROBLEMS)
            _recentProblems.value = next
            next
        }
        runCatching {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_RECENT_PROBLEMS_JSON, serializeProblemList(updated).toString())
                .apply()
        }
    }

    /**
     * Parses any Telegram handle/URL format configured in [BugReportConfig.DEVELOPER_TELEGRAM].
     */
    fun resolveTelegramTarget(rawInput: String = BugReportConfig.DEVELOPER_TELEGRAM): TelegramTarget {
        val trimmed = rawInput.trim()
        val lowerCheck = trimmed
            .removePrefix("@")
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("t.me/")
            .removePrefix("telegram.me/")
            .trim('/')
            .lowercase(Locale.ROOT)

        if (lowerCheck in PLACEHOLDER_HANDLES) {
            val display = if (trimmed.isBlank()) "@TU_USUARIO_TELEGRAM"
            else if (trimmed.startsWith("@") || trimmed.startsWith("http")) trimmed else "@$trimmed"
            return TelegramTarget(
                isConfigured = false,
                displayHandle = display,
                username = null,
                webUrl = "",
                deepLinkUrl = null,
                supportsPrefilledText = false
            )
        }

        // Check Telegram invite link formats: https://t.me/+xxxx or https://t.me/joinchat/xxxx
        val withoutScheme = trimmed
            .removePrefix("https://")
            .removePrefix("http://")
        val tmeSuffix = when {
            withoutScheme.startsWith("t.me/", ignoreCase = true) -> withoutScheme.substring(5)
            withoutScheme.startsWith("telegram.me/", ignoreCase = true) -> withoutScheme.substring(12)
            withoutScheme.startsWith("telegram.dog/", ignoreCase = true) -> withoutScheme.substring(13)
            else -> null
        }

        if (tmeSuffix != null) {
            val cleanSuffix = tmeSuffix.substringBefore('?').substringBefore('#').trim('/')
            if (cleanSuffix.startsWith("+") || cleanSuffix.startsWith("joinchat/", ignoreCase = true)) {
                val webUrl = "https://t.me/$cleanSuffix"
                return TelegramTarget(
                    isConfigured = true,
                    displayHandle = "t.me/$cleanSuffix",
                    username = null,
                    webUrl = webUrl,
                    deepLinkUrl = null,
                    supportsPrefilledText = false
                )
            }
            if (cleanSuffix.isNotBlank()) {
                val username = cleanSuffix.removePrefix("@").substringBefore('/')
                if (username.lowercase(Locale.ROOT) in PLACEHOLDER_HANDLES) {
                    return TelegramTarget(
                        isConfigured = false,
                        displayHandle = "@$username",
                        username = null,
                        webUrl = "",
                        deepLinkUrl = null,
                        supportsPrefilledText = false
                    )
                }
                return TelegramTarget(
                    isConfigured = true,
                    displayHandle = "@$username",
                    username = username,
                    webUrl = "https://t.me/$username",
                    deepLinkUrl = "tg://resolve?domain=$username",
                    supportsPrefilledText = true
                )
            }
        }

        // Check tg://resolve?domain=username
        if (trimmed.startsWith("tg://", ignoreCase = true)) {
            val domainParam = trimmed.substringAfter("domain=", "")
                .substringBefore('&')
                .trim()
                .removePrefix("@")
            if (domainParam.isNotBlank() && domainParam.lowercase(Locale.ROOT) !in PLACEHOLDER_HANDLES) {
                return TelegramTarget(
                    isConfigured = true,
                    displayHandle = "@$domainParam",
                    username = domainParam,
                    webUrl = "https://t.me/$domainParam",
                    deepLinkUrl = "tg://resolve?domain=$domainParam",
                    supportsPrefilledText = true
                )
            }
        }

        // Plain username ("KrisDev" or "@KrisDev")
        val cleanUsername = trimmed
            .removePrefix("@")
            .substringBefore('?')
            .substringBefore('/')
            .trim()

        if (cleanUsername.isBlank() || cleanUsername.lowercase(Locale.ROOT) in PLACEHOLDER_HANDLES) {
            return TelegramTarget(
                isConfigured = false,
                displayHandle = "@TU_USUARIO_TELEGRAM",
                username = null,
                webUrl = "",
                deepLinkUrl = null,
                supportsPrefilledText = false
            )
        }

        return TelegramTarget(
            isConfigured = true,
            displayHandle = "@$cleanUsername",
            username = cleanUsername,
            webUrl = "https://t.me/$cleanUsername",
            deepLinkUrl = "tg://resolve?domain=$cleanUsername",
            supportsPrefilledText = true
        )
    }

    fun buildTelegramPrefilledUris(target: TelegramTarget, fullReportText: String): Pair<String?, String> {
        if (!target.isConfigured) return null to ""
        if (!target.supportsPrefilledText || target.username.isNullOrBlank()) {
            return target.deepLinkUrl to target.webUrl
        }

        val compactMessage = if (fullReportText.length > MAX_TELEGRAM_PREFILL_CHARS) {
            fullReportText.take(MAX_TELEGRAM_PREFILL_CHARS).trimEnd() +
                "\n... [Reporte completo copiado al portapapeles]"
        } else {
            fullReportText
        }

        val encoded = URLEncoder.encode(compactMessage, "UTF-8").replace("+", "%20")
        val deepLink = "tg://resolve?domain=${target.username}&text=$encoded"
        val webLink = "https://t.me/${target.username}?text=$encoded"
        return deepLink to webLink
    }

    fun collectEnvironmentSnapshot(
        context: Context,
        activeThemeName: String,
        activeLanguage: String
    ): DiagnosticEnvironmentSnapshot {
        val runtime = Runtime.getRuntime()
        val maxMb = (runtime.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)
        val usedMb = ((runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)).coerceAtLeast(0L)
        val perfSettings = PerformanceOptimizationManager.loadSettings(context)
        return DiagnosticEnvironmentSnapshot(
            appVersionName = AppUpdateManager.getInstalledVersionName(context),
            appVersionCode = AppUpdateManager.getInstalledVersionCode(context),
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            androidSdkInt = Build.VERSION.SDK_INT,
            deviceManufacturer = Build.MANUFACTURER ?: "Unknown",
            deviceModel = Build.MODEL ?: "Unknown",
            activeThemeName = activeThemeName,
            activeLanguage = activeLanguage,
            heapUsedMb = usedMb,
            heapMaxMb = maxMb,
            isOptimizedMode = perfSettings.isOptimizedMode,
            targetFpsLimit = perfSettings.targetFpsLimit,
            currentScreen = lastKnownScreenName
        )
    }

    fun formatDiagnosticReport(
        category: ProblemCategory,
        userDescription: String,
        detectedProblem: DetectedProblem?,
        includeTechnicalDetails: Boolean,
        environment: DiagnosticEnvironmentSnapshot,
        recentProblemsFallback: List<DetectedProblem> = emptyList(),
        isEnglish: Boolean = false
    ): String {
        val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val nowStr = timeFormat.format(Date())
        return buildString {
            appendLine(if (isEnglish) "🐞 Bug Report — Rio Player" else "🐞 Reporte de Fallo — Rio Player")
            appendLine(if (isEnglish) "Category: ${category.labelEn}" else "Categoría: ${category.labelEs}")
            appendLine(if (isEnglish) "Date: $nowStr" else "Fecha: $nowStr")

            val cleanDesc = userDescription.trim()
            if (cleanDesc.isNotBlank()) {
                appendLine()
                appendLine(if (isEnglish) "User description:" else "Descripción del usuario:")
                appendLine(cleanDesc)
            }

            if (detectedProblem != null) {
                appendLine()
                appendLine(if (isEnglish) "Detected issue:" else "Problema detectado:")
                appendLine("• ${if (isEnglish) detectedProblem.titleEn else detectedProblem.titleEs}")
                appendLine("• ${if (isEnglish) detectedProblem.summaryEn else detectedProblem.summaryEs}")
            }

            if (includeTechnicalDetails) {
                appendLine()
                appendLine(if (isEnglish) "Device & App info:" else "Datos técnicos:")
                appendLine("• App: Rio Player v${environment.appVersionName} (build ${environment.appVersionCode})")
                appendLine("• Android: ${environment.androidRelease} (SDK ${environment.androidSdkInt})")
                appendLine("• Device: ${environment.deviceManufacturer} ${environment.deviceModel}")
                appendLine("• Theme: ${environment.activeThemeName} | Lang: ${environment.activeLanguage}")
                appendLine("• RAM: ${environment.heapUsedMb}/${environment.heapMaxMb} MB | Opt: ${environment.isOptimizedMode} | FPS: ${environment.targetFpsLimit}")
                appendLine("• Screen: ${environment.currentScreen}")

                val primaryTech = detectedProblem?.technicalDetails?.trim().orEmpty()
                if (primaryTech.isNotBlank()) {
                    appendLine()
                    appendLine(if (isEnglish) "Technical log:" else "Registro técnico:")
                    appendLine(primaryTech)
                } else if (recentProblemsFallback.isNotEmpty()) {
                    appendLine()
                    appendLine(if (isEnglish) "Recent recorded errors:" else "Errores recientes registrados:")
                    recentProblemsFallback.take(3).forEach { item ->
                        val ts = timeFormat.format(Date(item.timestampMs))
                        val title = if (isEnglish) item.titleEn else item.titleEs
                        val summary = if (isEnglish) item.summaryEn else item.summaryEs
                        appendLine("- [$ts] $title: $summary")
                    }
                }
            }
        }.trim()
    }

    fun copyTextToClipboard(context: Context, label: String, text: String): Boolean {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
            clipboard != null
        }.getOrDefault(false)
    }

    /**
     * Copies the complete diagnostic report to the clipboard and opens the developer's Telegram chat
     * (trying the Telegram app deep link first and falling back to https://t.me/... in browser).
     */
    fun openTelegramWithReport(
        context: Context,
        reportText: String,
        rawTelegramConfig: String = BugReportConfig.DEVELOPER_TELEGRAM
    ): TelegramLaunchResult {
        val copied = copyTextToClipboard(context, "Rio Player Bug Report", reportText)
        val target = resolveTelegramTarget(rawTelegramConfig)
        if (!target.isConfigured) {
            return TelegramLaunchResult.NotConfigured(copiedToClipboard = copied)
        }

        val (deepLink, webLink) = buildTelegramPrefilledUris(target, reportText)

        // 1. Try native Telegram app scheme first (tg://resolve?domain=...&text=...)
        if (!deepLink.isNullOrBlank()) {
            try {
                val tgIntent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(tgIntent)
                PlaybackStateStore(context).markBugReported()
                return TelegramLaunchResult.Opened(usedTelegramApp = true, copiedToClipboard = copied)
            } catch (_: ActivityNotFoundException) {
                // Fall through to https://t.me/... which works with Telegram App Links or browser
            } catch (e: Exception) {
                Log.w(TAG, "Telegram deep link failed, trying web URL", e)
            }
        }

        // 2. Fallback to https://t.me/...
        return try {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webLink)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
            PlaybackStateStore(context).markBugReported()
            TelegramLaunchResult.Opened(usedTelegramApp = false, copiedToClipboard = copied)
        } catch (e: Exception) {
            Log.e(TAG, "Failed opening Telegram URL: $webLink", e)
            TelegramLaunchResult.Failed(
                reason = e.message ?: "No app available to open Telegram",
                copiedToClipboard = copied
            )
        }
    }

    /**
     * Exports the full report into a shareable .txt file via FileProvider so the user
     * can send the entire stack trace / log file directly as a Telegram document.
     */
    fun shareDiagnosticReportFile(context: Context, reportText: String): Boolean {
        return runCatching {
            val reportsDir = File(context.cacheDir, BUG_REPORTS_CACHE_DIR).apply { mkdirs() }
            // Keep cache tidy: delete older report files
            reportsDir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(3)?.forEach {
                runCatching { it.delete() }
            }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(reportsDir, "rio_player_report_$stamp.txt")
            outFile.writeText(reportText, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Rio Player — Bug Report")
                putExtra(Intent.EXTRA_TEXT, reportText.take(MAX_TELEGRAM_PREFILL_CHARS))
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Enviar reporte de fallo").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            PlaybackStateStore(context).markBugReported()
            true
        }.onFailure { e ->
            Log.e(TAG, "Failed sharing bug report file", e)
        }.getOrDefault(false)
    }

    internal fun serializeProblem(problem: DetectedProblem): JSONObject {
        return JSONObject().apply {
            put("id", problem.id)
            put("category", problem.category.name)
            put("severity", problem.severity.name)
            put("titleEs", problem.titleEs)
            put("titleEn", problem.titleEn)
            put("summaryEs", problem.summaryEs)
            put("summaryEn", problem.summaryEn)
            put("technicalDetails", problem.technicalDetails.take(MAX_STACKTRACE_CHARS))
            put("timestampMs", problem.timestampMs)
            put("isFromPreviousCrash", problem.isFromPreviousCrash)
        }
    }

    internal fun deserializeProblem(rawJson: String): DetectedProblem? {
        return runCatching {
            val obj = JSONObject(rawJson)
            val category = runCatching {
                ProblemCategory.valueOf(obj.optString("category", ProblemCategory.USER_MANUAL.name))
            }.getOrDefault(ProblemCategory.USER_MANUAL)
            val severity = runCatching {
                ProblemSeverity.valueOf(obj.optString("severity", ProblemSeverity.INFO_WARNING.name))
            }.getOrDefault(ProblemSeverity.INFO_WARNING)
            DetectedProblem(
                id = obj.optString("id", UUID.randomUUID().toString()),
                category = category,
                severity = severity,
                titleEs = obj.optString("titleEs", "Problema detectado"),
                titleEn = obj.optString("titleEn", "Problem detected"),
                summaryEs = obj.optString("summaryEs", ""),
                summaryEn = obj.optString("summaryEn", ""),
                technicalDetails = obj.optString("technicalDetails", ""),
                timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
                isFromPreviousCrash = obj.optBoolean("isFromPreviousCrash", false)
            )
        }.getOrNull()
    }

    private fun serializeProblemList(problems: List<DetectedProblem>): JSONArray {
        val arr = JSONArray()
        problems.take(MAX_RECENT_PROBLEMS).forEach { arr.put(serializeProblem(it)) }
        return arr
    }

    private fun deserializeProblemList(rawJson: String): List<DetectedProblem> {
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    deserializeProblem(obj.toString())?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }
}
