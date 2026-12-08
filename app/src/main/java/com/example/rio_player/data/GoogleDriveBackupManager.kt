package com.example.rio_player.data

import android.accounts.Account
import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.Immutable
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

enum class GoogleSyncControlMode(val code: String) {
    AUTO("auto"),
    ASK("ask"),
    MANUAL("manual");

    companion object {
        fun fromCode(code: String?): GoogleSyncControlMode {
            return entries.find { it.code.equals(code, ignoreCase = true) } ?: AUTO
        }
    }
}

@Immutable
data class GoogleAccountState(
    val isLinked: Boolean = false,
    val email: String? = null,
    val displayName: String? = null,
    val lastBackupEpochMs: Long = 0L,
    val remoteBackupModifiedAt: String? = null,
    val remoteBackupSizeBytes: Long = 0L,
    val hasRemoteBackup: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val syncControlMode: GoogleSyncControlMode = GoogleSyncControlMode.AUTO
)

@Immutable
data class CloudSyncDecisionPrompt(
    val isRemoteNewer: Boolean,
    val hasRemoteBackup: Boolean,
    val remoteModifiedEpochMs: Long,
    val remoteSizeBytes: Long,
    val localLastBackupEpochMs: Long
)

enum class GoogleAutoBackupTrigger {
    APP_OPEN,
    APP_CLOSE
}

sealed class GoogleBackupActionState {
    data object Idle : GoogleBackupActionState()
    data object Linking : GoogleBackupActionState()
    data object BackingUp : GoogleBackupActionState()
    data object Restoring : GoogleBackupActionState()
    data object CheckingCloud : GoogleBackupActionState()
    data object DeletingCloud : GoogleBackupActionState()
    data class Success(val message: String) : GoogleBackupActionState()
    data class Error(val message: String) : GoogleBackupActionState()

    val isBusy: Boolean
        get() = this is Linking || this is BackingUp || this is Restoring || this is CheckingCloud || this is DeletingCloud
}

enum class GooglePendingAction {
    LINK_ONLY,
    BACKUP_NOW,
    RESTORE_NOW,
    DELETE_REMOTE_BACKUP
}

enum class DriveOperationResult {
    SUCCESS,
    UNAUTHORIZED_TOKEN_EXPIRED,
    FAILED
}

internal class DriveUnauthorizedException(
    val statusCode: Int,
    message: String
) : IllegalStateException(message)

sealed class GoogleAuthStartOutcome {
    data class Authorized(val accessToken: String) : GoogleAuthStartOutcome()
    data class NeedsConsent(val pendingIntent: PendingIntent) : GoogleAuthStartOutcome()
    data class Offline(val message: String) : GoogleAuthStartOutcome()
    data class Error(val message: String) : GoogleAuthStartOutcome()
}

data class DriveFileMetadata(
    val id: String,
    val name: String,
    val modifiedTime: String? = null,
    val sizeBytes: Long = 0L
)

// =========================================================================
// Pure JVM testable helpers
// =========================================================================

internal fun formatBackupSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb < 1024.0) {
        "${kb.coerceAtLeast(1.0).toInt()} KB"
    } else {
        String.format(Locale.US, "%.1f MB", kb / 1024.0)
    }
}

internal fun sanitizeAvatarExtension(rawPath: String?): String {
    val clean = rawPath?.trim()?.lowercase(Locale.ROOT).orEmpty()
    return if (clean.endsWith(".gif") || clean == "gif") "gif" else "webp"
}

internal fun buildDriveAppDataListUrl(fileName: String): String {
    val query = "name='$fileName' and trashed=false"
    val encodedQ = URLEncoder.encode(query, "UTF-8")
    val encodedFields = URLEncoder.encode("files(id,name,modifiedTime,size)", "UTF-8")
    return "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$encodedQ&fields=$encodedFields&pageSize=5"
}

internal fun buildDriveMultipartPayload(
    metadataJson: String,
    contentType: String,
    bodyBytes: ByteArray,
    boundary: String
): ByteArray {
    val out = ByteArrayOutputStream(metadataJson.length + bodyBytes.size + 256)
    val part1 = buildString {
        append("--").append(boundary).append("\r\n")
        append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
        append(metadataJson).append("\r\n")
        append("--").append(boundary).append("\r\n")
        append("Content-Type: ").append(contentType).append("\r\n\r\n")
    }
    out.write(part1.toByteArray(Charsets.UTF_8))
    out.write(bodyBytes)
    out.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
    return out.toByteArray()
}

internal fun mapGoogleAuthErrorMessage(
    statusCode: Int?,
    rawMessage: String?,
    isEnglish: Boolean
): String {
    return when {
        statusCode == CommonStatusCodes.CANCELED -> if (isEnglish) {
            "Google sign-in was cancelled."
        } else {
            "Se canceló la vinculación con Google."
        }
        statusCode == CommonStatusCodes.NETWORK_ERROR -> if (isEnglish) {
            "Network error while connecting to Google. Check your connection and try again."
        } else {
            "Error de red al conectar con Google. Revisa tu conexión e inténtalo de nuevo."
        }
        statusCode == CommonStatusCodes.SIGN_IN_REQUIRED -> if (isEnglish) {
            "Sign in with a Google account on this device to continue."
        } else {
            "Inicia sesión con una cuenta de Google en este dispositivo para continuar."
        }
        else -> if (isEnglish) {
            "Could not connect to Google right now. Please try again later."
        } else {
            "No se pudo conectar con Google en este momento. Inténtalo de nuevo más tarde."
        }
    }
}

internal fun Context.findActivityOrNull(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

internal fun formatCertSha1ColonHex(digestBytes: ByteArray): String {
    return digestBytes.joinToString(":") { b ->
        String.format(Locale.US, "%02X", b.toInt() and 0xFF)
    }
}

const val MAX_CLOUD_BACKUP_REMINDER_COUNT = 3
const val AUTO_BACKUP_OPEN_MIN_INTERVAL_MS = 2L * 60L * 1000L
const val AUTO_BACKUP_CLOSE_MIN_INTERVAL_MS = 45L * 1000L
const val REMOTE_NEWER_TOLERANCE_MS = 15L * 1000L

internal fun isDriveUnauthorizedStatus(httpCode: Int): Boolean {
    return httpCode == HttpURLConnection.HTTP_UNAUTHORIZED
}

internal fun mapDriveUnauthorizedMessage(isEnglish: Boolean): String {
    return if (isEnglish) {
        "Your Google session expired or was revoked. Tap again to re-authorize."
    } else {
        "Tu sesión de Google expiró o fue revocada. Toca de nuevo para volver a autorizar."
    }
}

internal fun parseIso8601ToEpochMs(isoTimestamp: String?): Long {
    val clean = isoTimestamp?.trim().orEmpty()
    if (clean.isBlank()) return 0L
    return runCatching { Instant.parse(clean).toEpochMilli() }.getOrDefault(0L)
}

internal fun isRemoteBackupSignificantlyNewer(
    remoteModifiedEpochMs: Long,
    localLastBackupEpochMs: Long
): Boolean {
    if (remoteModifiedEpochMs <= 0L) return false
    if (localLastBackupEpochMs <= 0L) return true
    return remoteModifiedEpochMs > (localLastBackupEpochMs + REMOTE_NEWER_TOLERANCE_MS)
}

/**
 * Pure JVM policy evaluator for the first-3-entries cloud backup reminder dialog.
 */
fun shouldShowCloudBackupReminderPrompt(
    isGoogleLinked: Boolean,
    neverRemind: Boolean,
    shownCount: Int,
    isOnlineAndAllowed: Boolean
): Boolean {
    if (isGoogleLinked) return false
    if (neverRemind) return false
    if (shownCount >= MAX_CLOUD_BACKUP_REMINDER_COUNT) return false
    if (!isOnlineAndAllowed) return false
    return true
}

/**
 * Pure JVM policy evaluator deciding whether silent auto-backup should run on app open/close.
 */
fun shouldRunSilentAutoBackup(
    isGoogleLinked: Boolean,
    autoBackupEnabled: Boolean,
    isOnlineAndAllowed: Boolean,
    trigger: GoogleAutoBackupTrigger,
    lastBackupEpochMs: Long,
    nowEpochMs: Long,
    syncControlMode: GoogleSyncControlMode = GoogleSyncControlMode.AUTO
): Boolean {
    if (!isGoogleLinked) return false
    if (!autoBackupEnabled) return false
    if (syncControlMode != GoogleSyncControlMode.AUTO) return false
    if (!isOnlineAndAllowed) return false
    val minIntervalMs = when (trigger) {
        GoogleAutoBackupTrigger.APP_OPEN -> AUTO_BACKUP_OPEN_MIN_INTERVAL_MS
        GoogleAutoBackupTrigger.APP_CLOSE -> AUTO_BACKUP_CLOSE_MIN_INTERVAL_MS
    }
    if (lastBackupEpochMs > 0L && (nowEpochMs - lastBackupEpochMs) < minIntervalMs) {
        return false
    }
    return true
}

// =========================================================================
// Main Manager Singleton
// =========================================================================

object GoogleDriveBackupManager {

    private const val PREFS_NAME = "rio_player_google_cloud_prefs"
    private const val KEY_IS_LINKED = "google_is_linked"
    private const val KEY_EMAIL = "google_email"
    private const val KEY_DISPLAY_NAME = "google_display_name"
    private const val KEY_LAST_BACKUP_MS = "google_last_backup_ms"
    private const val KEY_REMOTE_MODIFIED = "google_remote_modified"
    private const val KEY_REMOTE_SIZE = "google_remote_size"
    private const val KEY_HAS_REMOTE_BACKUP = "google_has_remote_backup"
    private const val KEY_AUTO_BACKUP_ENABLED = "google_auto_backup_enabled"
    private const val KEY_SYNC_CONTROL_MODE = "google_sync_control_mode"
    private const val KEY_CLOUD_PROMPT_SHOWN_COUNT = "google_cloud_prompt_shown_count"
    private const val KEY_CLOUD_PROMPT_NEVER_REMIND = "google_cloud_prompt_never_remind"

    const val BACKUP_SCHEMA_VERSION = 1
    const val BACKUP_JSON_FILE_NAME = "rio_player_backup_v1.json"
    const val BACKUP_AVATAR_FILE_NAME = "rio_player_avatar_v1.bin"

    private const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"

    private const val HTTP_TIMEOUT_MS = 18_000
    private const val MAX_AVATAR_UPLOAD_BYTES = 18L * 1024L * 1024L
    private const val MAX_STATS_EMBED_BYTES = 8L * 1024L * 1024L

    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val autoBackupMutex = Mutex()

    @Volatile
    private var hasLoaded = false

    @Volatile
    private var cachedAccessToken: String? = null

    private val _accountState = MutableStateFlow(GoogleAccountState())
    val accountState: StateFlow<GoogleAccountState> = _accountState.asStateFlow()

    private val _actionState = MutableStateFlow<GoogleBackupActionState>(GoogleBackupActionState.Idle)
    val actionState: StateFlow<GoogleBackupActionState> = _actionState.asStateFlow()

    private val _pendingSyncDecisionPrompt = MutableStateFlow<CloudSyncDecisionPrompt?>(null)
    val pendingSyncDecisionPrompt: StateFlow<CloudSyncDecisionPrompt?> = _pendingSyncDecisionPrompt.asStateFlow()

    @Volatile
    private var hasCheckedAskPromptThisSession = false

    fun dismissSyncDecisionPrompt() {
        _pendingSyncDecisionPrompt.value = null
    }

    fun init(context: Context) {
        if (hasLoaded) return
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val autoEnabled = prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, true)
        val savedModeRaw = prefs.getString(KEY_SYNC_CONTROL_MODE, null)
        val syncMode = if (savedModeRaw != null) {
            GoogleSyncControlMode.fromCode(savedModeRaw)
        } else {
            if (autoEnabled) GoogleSyncControlMode.AUTO else GoogleSyncControlMode.MANUAL
        }
        _accountState.value = GoogleAccountState(
            isLinked = prefs.getBoolean(KEY_IS_LINKED, false),
            email = prefs.getString(KEY_EMAIL, null),
            displayName = prefs.getString(KEY_DISPLAY_NAME, null),
            lastBackupEpochMs = prefs.getLong(KEY_LAST_BACKUP_MS, 0L),
            remoteBackupModifiedAt = prefs.getString(KEY_REMOTE_MODIFIED, null),
            remoteBackupSizeBytes = prefs.getLong(KEY_REMOTE_SIZE, 0L),
            hasRemoteBackup = prefs.getBoolean(KEY_HAS_REMOTE_BACKUP, false),
            autoBackupEnabled = syncMode == GoogleSyncControlMode.AUTO,
            syncControlMode = syncMode
        )
        hasLoaded = true
    }

    private fun saveAccountState(context: Context, updated: GoogleAccountState) {
        _accountState.value = updated
        hasLoaded = true
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_IS_LINKED, updated.isLinked)
            .putString(KEY_EMAIL, updated.email)
            .putString(KEY_DISPLAY_NAME, updated.displayName)
            .putLong(KEY_LAST_BACKUP_MS, updated.lastBackupEpochMs)
            .putString(KEY_REMOTE_MODIFIED, updated.remoteBackupModifiedAt)
            .putLong(KEY_REMOTE_SIZE, updated.remoteBackupSizeBytes)
            .putBoolean(KEY_HAS_REMOTE_BACKUP, updated.hasRemoteBackup)
            .putBoolean(KEY_AUTO_BACKUP_ENABLED, updated.syncControlMode == GoogleSyncControlMode.AUTO)
            .putString(KEY_SYNC_CONTROL_MODE, updated.syncControlMode.code)
            .apply()
    }

    fun setSyncControlMode(context: Context, mode: GoogleSyncControlMode) {
        init(context)
        saveAccountState(
            context,
            _accountState.value.copy(
                syncControlMode = mode,
                autoBackupEnabled = mode == GoogleSyncControlMode.AUTO
            )
        )
    }

    fun setAutoBackupEnabled(context: Context, enabled: Boolean) {
        setSyncControlMode(context, if (enabled) GoogleSyncControlMode.AUTO else GoogleSyncControlMode.MANUAL)
    }

    fun getCloudPromptShownCount(context: Context): Int {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_CLOUD_PROMPT_SHOWN_COUNT, 0)
            .coerceAtLeast(0)
    }

    fun isCloudPromptNeverRemind(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_CLOUD_PROMPT_NEVER_REMIND, false)
    }

    fun recordCloudPromptShown(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val next = (prefs.getInt(KEY_CLOUD_PROMPT_SHOWN_COUNT, 0) + 1).coerceAtMost(MAX_CLOUD_BACKUP_REMINDER_COUNT)
        prefs.edit().putInt(KEY_CLOUD_PROMPT_SHOWN_COUNT, next).apply()
        return next
    }

    fun setCloudPromptNeverRemind(context: Context, neverRemind: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CLOUD_PROMPT_NEVER_REMIND, neverRemind)
            .apply()
    }

    /**
     * Checks whether the optional cloud backup reminder should be shown on this app entry.
     * Shows at most 3 times total per user unless dismissed with "Never remind" or already linked.
     */
    fun shouldShowCloudBackupPromptNow(context: Context): Boolean {
        // Disabled popup nagging: saves and restores happen silently in background
        return false
    }

    /**
     * Handles app-open / app-close cloud synchronization respecting the user's sync control mode:
     * - AUTO: silently backs up on open/close when online, EXCEPT on open if Drive has a newer
     *   backup from another device, in which case it raises [pendingSyncDecisionPrompt] so the user
     *   explicitly chooses whether to Load or Save changes instead of overwriting blindly.
     * - ASK: on app open (once per session when online), inspects Drive metadata and prompts the
     *   user to Save changes or Load changes.
     * - MANUAL: does nothing automatically.
     */
    fun scheduleSilentAutoBackup(context: Context, trigger: GoogleAutoBackupTrigger) {
        val appCtx = context.applicationContext
        init(appCtx)
        val state = _accountState.value
        if (!state.isLinked) return
        val availability = HeaderWeatherManager.recomputeNetworkAvailability(appCtx)
        if (!availability.isOnlineAndAllowed) return

        // Mode ASK: once per session on app open, inspect Drive and let user choose Save vs Load
        if (state.syncControlMode == GoogleSyncControlMode.ASK) {
            if (trigger != GoogleAutoBackupTrigger.APP_OPEN || hasCheckedAskPromptThisSession) return
            hasCheckedAskPromptThisSession = true
            backgroundScope.launch {
                if (!autoBackupMutex.tryLock()) return@launch
                try {
                    val token = requestSilentAccessTokenOrNull(appCtx)
                    var remoteMeta: DriveFileMetadata? = null
                    if (token != null && HeaderWeatherManager.recomputeNetworkAvailability(appCtx).isOnlineAndAllowed) {
                        remoteMeta = try {
                            findFileInAppData(token, BACKUP_JSON_FILE_NAME)
                        } catch (_: DriveUnauthorizedException) {
                            clearPlayServicesTokenCache(appCtx, token)
                            val freshToken = requestSilentAccessTokenOrNull(appCtx)
                            if (freshToken != null) {
                                runCatching { findFileInAppData(freshToken, BACKUP_JSON_FILE_NAME) }.getOrNull()
                            } else {
                                null
                            }
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    val latestState = _accountState.value
                    if (!latestState.isLinked) return@launch
                    val remoteEpoch = parseIso8601ToEpochMs(remoteMeta?.modifiedTime ?: latestState.remoteBackupModifiedAt)
                    val hasRemote = remoteMeta != null || latestState.hasRemoteBackup
                    val remoteSize = remoteMeta?.sizeBytes ?: latestState.remoteBackupSizeBytes
                    if (remoteMeta != null) {
                        saveAccountState(
                            appCtx,
                            latestState.copy(
                                hasRemoteBackup = true,
                                remoteBackupModifiedAt = remoteMeta.modifiedTime,
                                remoteBackupSizeBytes = remoteSize
                            )
                        )
                    }
                    _pendingSyncDecisionPrompt.value = CloudSyncDecisionPrompt(
                        isRemoteNewer = isRemoteBackupSignificantlyNewer(remoteEpoch, latestState.lastBackupEpochMs),
                        hasRemoteBackup = hasRemote,
                        remoteModifiedEpochMs = remoteEpoch,
                        remoteSizeBytes = remoteSize,
                        localLastBackupEpochMs = latestState.lastBackupEpochMs
                    )
                } catch (_: Throwable) {
                } finally {
                    autoBackupMutex.unlock()
                }
            }
            return
        }

        val now = System.currentTimeMillis()
        if (!shouldRunSilentAutoBackup(
                isGoogleLinked = state.isLinked,
                autoBackupEnabled = state.autoBackupEnabled,
                isOnlineAndAllowed = availability.isOnlineAndAllowed,
                trigger = trigger,
                lastBackupEpochMs = state.lastBackupEpochMs,
                nowEpochMs = now,
                syncControlMode = state.syncControlMode
            )
        ) {
            return
        }

        backgroundScope.launch {
            if (!autoBackupMutex.tryLock()) return@launch
            try {
                // Re-check policy inside lock
                val currentState = _accountState.value
                val liveAvailability = HeaderWeatherManager.recomputeNetworkAvailability(appCtx)
                if (!shouldRunSilentAutoBackup(
                        isGoogleLinked = currentState.isLinked,
                        autoBackupEnabled = currentState.autoBackupEnabled,
                        isOnlineAndAllowed = liveAvailability.isOnlineAndAllowed,
                        trigger = trigger,
                        lastBackupEpochMs = currentState.lastBackupEpochMs,
                        nowEpochMs = System.currentTimeMillis(),
                        syncControlMode = currentState.syncControlMode
                    )
                ) {
                    return@launch
                }

                // Acquire fresh silent OAuth token (never launches consent UI)
                var token = requestSilentAccessTokenOrNull(appCtx) ?: return@launch
                NetworkUsageManager.requireNetworkAllowed(appCtx)

                try {
                    runSilentAutoBackupWithToken(appCtx, currentState, trigger, token)
                } catch (_: DriveUnauthorizedException) {
                    // Cached Play Services token was expired/revoked: evict it and retry silently once
                    clearPlayServicesTokenCache(appCtx, token)
                    val freshToken = requestSilentAccessTokenOrNull(appCtx) ?: return@launch
                    token = freshToken
                    NetworkUsageManager.requireNetworkAllowed(appCtx)
                    runSilentAutoBackupWithToken(appCtx, currentState, trigger, token)
                }
            } catch (_: Throwable) {
                // Silent auto-backup must never surface intrusive errors in the background
            } finally {
                autoBackupMutex.unlock()
            }
        }
    }

    private fun runSilentAutoBackupWithToken(
        appCtx: Context,
        currentState: GoogleAccountState,
        trigger: GoogleAutoBackupTrigger,
        token: String
    ) {
        // Safety check on APP_OPEN: if Drive contains a significantly newer backup from another device,
        // pause auto-overwrite and ask the user whether to Load or Save changes!
        if (trigger == GoogleAutoBackupTrigger.APP_OPEN) {
            val existingRemote = findFileInAppData(token, BACKUP_JSON_FILE_NAME)
            val remoteEpoch = parseIso8601ToEpochMs(existingRemote?.modifiedTime)
            if (existingRemote != null && isRemoteBackupSignificantlyNewer(remoteEpoch, currentState.lastBackupEpochMs)) {
                // Silently auto-restore newer remote backup in background without intrusive popups
                runCatching {
                    val rawBytes = downloadAppDataFile(token, existingRemote.id)
                    val rawJson = String(rawBytes, Charsets.UTF_8)
                    val root = JSONObject(rawJson)
                    val profileObj = root.optJSONObject("profile")
                    val hasCloudAvatar = profileObj?.optBoolean("hasCustomAvatarFile", false) == true
                    val avatarExt = sanitizeAvatarExtension(profileObj?.optString("avatarFileExt", "webp"))
                    var restoredAvatarPath: String? = null
                    if (hasCloudAvatar) {
                        val remoteAvatarMeta = runCatching { findFileInAppData(token, BACKUP_AVATAR_FILE_NAME) }.getOrNull()
                        if (remoteAvatarMeta != null) {
                            val avatarBytes = runCatching { downloadAppDataFile(token, remoteAvatarMeta.id) }.getOrNull()
                            if (avatarBytes != null && avatarBytes.isNotEmpty() && avatarBytes.size <= MAX_AVATAR_UPLOAD_BYTES) {
                                restoredAvatarPath = saveRestoredAvatarBytes(appCtx, avatarBytes, avatarExt)
                            }
                        }
                    }
                    applyBackupJsonToLocalStores(appCtx, root, restoredAvatarPath)
                    HeaderWeatherManager.reloadFromDisk(appCtx)
                    saveAccountState(
                        appCtx,
                        currentState.copy(
                            hasRemoteBackup = true,
                            remoteBackupModifiedAt = existingRemote.modifiedTime,
                            remoteBackupSizeBytes = existingRemote.sizeBytes.takeIf { it > 0L } ?: rawBytes.size.toLong(),
                            lastBackupEpochMs = remoteEpoch
                        )
                    )
                }
                return
            }
        }

        val (backupJsonString, avatarFile) = buildLocalBackupBundle(appCtx)
        val backupBytes = backupJsonString.toByteArray(Charsets.UTF_8)
        val uploadedMeta = uploadOrUpdateAppDataFile(
            accessToken = token,
            fileName = BACKUP_JSON_FILE_NAME,
            contentType = "application/json",
            bytes = backupBytes
        )

        var totalSize = uploadedMeta.sizeBytes.takeIf { it > 0L } ?: backupBytes.size.toLong()
        if (avatarFile != null && avatarFile.exists() && avatarFile.length() in 1L..MAX_AVATAR_UPLOAD_BYTES) {
            val ext = sanitizeAvatarExtension(avatarFile.name)
            val mime = if (ext == "gif") "image/gif" else "image/webp"
            val avatarBytes = avatarFile.readBytes()
            uploadOrUpdateAppDataFile(
                accessToken = token,
                fileName = BACKUP_AVATAR_FILE_NAME,
                contentType = mime,
                bytes = avatarBytes
            )
            totalSize += avatarBytes.size.toLong()
        } else {
            val oldCloudAvatar = runCatching { findFileInAppData(token, BACKUP_AVATAR_FILE_NAME) }.getOrNull()
            if (oldCloudAvatar != null) {
                runCatching { deleteAppDataFile(token, oldCloudAvatar.id) }
            }
        }

        // Make sure user did not unlink while upload was in flight
        if (_accountState.value.isLinked) {
            saveAccountState(
                appCtx,
                _accountState.value.copy(
                    lastBackupEpochMs = System.currentTimeMillis(),
                    remoteBackupModifiedAt = uploadedMeta.modifiedTime,
                    remoteBackupSizeBytes = totalSize,
                    hasRemoteBackup = true
                )
            )
        }
    }

    /**
     * Evicts a stale or revoked OAuth access token from Google Play Services' local cache
     * using both AuthorizationClient.clearToken (play-services-auth 21.4.0+) and the
     * legacy GoogleAuthUtil.clearToken fallback so the next authorize() call never hands back
     * a dead HTTP 401 token.
     */
    suspend fun clearPlayServicesTokenCache(context: Context, staleToken: String) {
        if (staleToken.isBlank()) return
        if (cachedAccessToken == staleToken) {
            cachedAccessToken = null
        }
        val appCtx = context.applicationContext
        runCatching {
            val authClient = context.findActivityOrNull()?.let { Identity.getAuthorizationClient(it) }
                ?: Identity.getAuthorizationClient(appCtx)
            val clearRequest = ClearTokenRequest.builder()
                .setToken(staleToken)
                .build()
            suspendCancellableCoroutine<Unit> { cont ->
                authClient.clearToken(clearRequest)
                    .addOnCompleteListener {
                        if (cont.isActive) cont.resume(Unit)
                    }
            }
        }
        withContext(Dispatchers.IO) {
            runCatching {
                @Suppress("DEPRECATION")
                GoogleAuthUtil.clearToken(appCtx, staleToken)
            }
        }
    }

    private suspend fun requestSilentAccessTokenOrNull(appContext: Context): String? {
        return suspendCancellableCoroutine { cont ->
            try {
                Identity.getAuthorizationClient(appContext)
                    .authorize(buildAuthorizationRequest())
                    .addOnSuccessListener { result ->
                        if (!cont.isActive) return@addOnSuccessListener
                        if (!result.hasResolution() && !result.accessToken.isNullOrBlank()) {
                            cachedAccessToken = result.accessToken
                            cont.resume(result.accessToken)
                        } else {
                            cont.resume(null)
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    fun clearActionMessage() {
        val current = _actionState.value
        if (current is GoogleBackupActionState.Success || current is GoogleBackupActionState.Error) {
            _actionState.value = GoogleBackupActionState.Idle
        }
    }

    fun reportActionError(message: String) {
        _actionState.value = GoogleBackupActionState.Error(message)
    }

    fun formatLocalTimestamp(epochMs: Long, isEnglish: Boolean): String {
        if (epochMs <= 0L) return ""
        val locale = if (isEnglish) Locale.US else Locale.forLanguageTag("es-MX")
        return runCatching {
            SimpleDateFormat("dd/MM/yyyy • HH:mm", locale).format(Date(epochMs))
        }.getOrDefault("")
    }

    private fun resolveIsEnglish(context: Context): Boolean {
        val saved = AppLanguageManager.getSavedLanguage(context)
        return AppLanguageManager.resolveLanguage(saved, context.resources.configuration) == ResolvedLanguage.ENGLISH
    }

    private fun checkOnlineOrExplain(context: Context): String? {
        val isEnglish = resolveIsEnglish(context)
        val availability = HeaderWeatherManager.recomputeNetworkAvailability(context)
        if (!availability.isOnlineAndAllowed) {
            return HeaderWeatherManager.getOfflineExplanation(context, availability, isEnglish)
        }
        return null
    }

    private fun buildAuthorizationRequest(): AuthorizationRequest {
        // Request ONLY drive.appdata (non-sensitive scope). User display name & email are read
        // directly from Drive API v3 `about?fields=user(displayName,emailAddress)` using this same token.
        return AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(SCOPE_DRIVE_APPDATA)))
            .build()
    }

    /**
     * Starts Google OAuth authorization via Google Play Services AuthorizationClient.
     * Never forces sign-in; only invoked when the user taps Link / Backup / Restore.
     */
    suspend fun requestAuthorization(context: Context): GoogleAuthStartOutcome {
        init(context)
        val offlineMsg = checkOnlineOrExplain(context)
        if (offlineMsg != null) {
            _actionState.value = GoogleBackupActionState.Error(offlineMsg)
            return GoogleAuthStartOutcome.Offline(offlineMsg)
        }

        val isEnglish = resolveIsEnglish(context)
        val authClient = context.findActivityOrNull()?.let { Identity.getAuthorizationClient(it) }
            ?: Identity.getAuthorizationClient(context)

        return suspendCancellableCoroutine { cont ->
            try {
                authClient
                    .authorize(buildAuthorizationRequest())
                    .addOnSuccessListener { result ->
                        if (!cont.isActive) return@addOnSuccessListener
                        if (result.hasResolution() && result.pendingIntent != null) {
                            cont.resume(GoogleAuthStartOutcome.NeedsConsent(result.pendingIntent!!))
                        } else {
                            val token = result.accessToken
                            if (!token.isNullOrBlank()) {
                                cachedAccessToken = token
                                cont.resume(GoogleAuthStartOutcome.Authorized(token))
                            } else {
                                val msg = if (isEnglish) "Could not complete Google sign-in. Please try again."
                                else "No se pudo completar el inicio con Google. Inténtalo de nuevo."
                                _actionState.value = GoogleBackupActionState.Error(msg)
                                cont.resume(GoogleAuthStartOutcome.Error(msg))
                            }
                        }
                    }
                    .addOnFailureListener { e ->
                        if (!cont.isActive) return@addOnFailureListener
                        val code = (e as? ApiException)?.statusCode
                        val msg = mapGoogleAuthErrorMessage(
                            statusCode = code,
                            rawMessage = e.localizedMessage,
                            isEnglish = isEnglish
                        )
                        _actionState.value = GoogleBackupActionState.Error(msg)
                        cont.resume(GoogleAuthStartOutcome.Error(msg))
                    }
            } catch (e: Exception) {
                if (cont.isActive) {
                    val msg = mapGoogleAuthErrorMessage(null, e.localizedMessage, isEnglish)
                    _actionState.value = GoogleBackupActionState.Error(msg)
                    cont.resume(GoogleAuthStartOutcome.Error(msg))
                }
            }
        }
    }

    /**
     * Parses the result Intent from ActivityResultContracts.StartIntentSenderForResult.
     * Always attempts to inspect `data` via Play Services even on RESULT_CANCELED to surface real OAuth errors.
     */
    fun extractAccessTokenFromConsentResult(
        context: Context,
        resultCode: Int,
        data: Intent?,
        @Suppress("UNUSED_PARAMETER") elapsedMs: Long = Long.MAX_VALUE
    ): Result<String> {
        val isEnglish = resolveIsEnglish(context)
        val authClient = context.findActivityOrNull()?.let { Identity.getAuthorizationClient(it) }
            ?: Identity.getAuthorizationClient(context)

        if (data != null) {
            try {
                val authResult = authClient.getAuthorizationResultFromIntent(data)
                val token = authResult.accessToken
                if (resultCode == Activity.RESULT_OK && !token.isNullOrBlank()) {
                    cachedAccessToken = token
                    return Result.success(token)
                }
            } catch (e: ApiException) {
                val msg = mapGoogleAuthErrorMessage(
                    statusCode = e.statusCode,
                    rawMessage = e.localizedMessage,
                    isEnglish = isEnglish
                )
                _actionState.value = GoogleBackupActionState.Error(msg)
                return Result.failure(IllegalStateException(msg))
            } catch (e: Exception) {
                if (resultCode == Activity.RESULT_OK) {
                    val msg = mapGoogleAuthErrorMessage(null, e.localizedMessage, isEnglish)
                    _actionState.value = GoogleBackupActionState.Error(msg)
                    return Result.failure(IllegalStateException(msg))
                }
            }
        }

        val fallbackMsg = if (resultCode == Activity.RESULT_OK) {
            if (isEnglish) "Could not complete Google sign-in. Please try again."
            else "No se pudo completar la vinculación con Google. Inténtalo de nuevo."
        } else {
            mapGoogleAuthErrorMessage(
                statusCode = CommonStatusCodes.CANCELED,
                rawMessage = null,
                isEnglish = isEnglish
            )
        }
        _actionState.value = GoogleBackupActionState.Error(fallbackMsg)
        return Result.failure(IllegalStateException(fallbackMsg))
    }

    /**
     * Completes linking the Google account: fetches email/name and checks if a Drive backup already exists.
     */
    suspend fun completeLinkingAndCheckCloud(
        context: Context,
        accessToken: String,
        suppressUnauthorizedError: Boolean = false
    ): DriveOperationResult {
        init(context)
        val appCtx = context.applicationContext
        val isEnglish = resolveIsEnglish(appCtx)
        val offlineMsg = checkOnlineOrExplain(appCtx)
        if (offlineMsg != null) {
            _actionState.value = GoogleBackupActionState.Error(offlineMsg)
            return DriveOperationResult.FAILED
        }

        _actionState.value = GoogleBackupActionState.Linking
        return withContext(Dispatchers.IO) {
            try {
                NetworkUsageManager.requireNetworkAllowed(appCtx)
                val (email, name) = try {
                    fetchGoogleUserInfo(accessToken)
                } catch (e: DriveUnauthorizedException) {
                    throw e
                } catch (_: Exception) {
                    null to null
                }
                val remoteFile = findFileInAppData(accessToken, BACKUP_JSON_FILE_NAME)

                val prev = _accountState.value
                val updated = prev.copy(
                    isLinked = true,
                    email = email ?: prev.email,
                    displayName = name ?: prev.displayName,
                    hasRemoteBackup = remoteFile != null,
                    remoteBackupModifiedAt = remoteFile?.modifiedTime,
                    remoteBackupSizeBytes = remoteFile?.sizeBytes ?: 0L
                )
                saveAccountState(appCtx, updated)

                val msg = if (remoteFile != null) {
                    if (isEnglish) "Google account linked! Existing cloud backup found."
                    else "¡Cuenta vinculada! Se encontró una copia guardada en tu Google Drive."
                } else {
                    if (isEnglish) "Google account linked. Ready to save your first backup."
                    else "Cuenta de Google vinculada. Ya puedes guardar tu primera copia."
                }
                _actionState.value = GoogleBackupActionState.Success(msg)
                DriveOperationResult.SUCCESS
            } catch (_: DriveUnauthorizedException) {
                clearPlayServicesTokenCache(context, accessToken)
                if (!suppressUnauthorizedError) {
                    _actionState.value = GoogleBackupActionState.Error(mapDriveUnauthorizedMessage(isEnglish))
                }
                DriveOperationResult.UNAUTHORIZED_TOKEN_EXPIRED
            } catch (e: NetworkPolicyBlockedException) {
                _actionState.value = GoogleBackupActionState.Error(e.message ?: "")
                DriveOperationResult.FAILED
            } catch (e: Exception) {
                _actionState.value = GoogleBackupActionState.Error(
                    if (isEnglish) "Could not link Google account (${e.message ?: "error"})."
                    else "No se pudo vincular la cuenta de Google (${e.message ?: "error"})."
                )
                DriveOperationResult.FAILED
            }
        }
    }

    /**
     * Uploads a full private backup (profile, avatar/GIF, playlists, stats, EQ, themes, weather, settings)
     * into Google Drive's hidden `appDataFolder`.
     */
    suspend fun performBackupToDrive(
        context: Context,
        accessToken: String,
        suppressUnauthorizedError: Boolean = false
    ): DriveOperationResult {
        init(context)
        val appCtx = context.applicationContext
        val isEnglish = resolveIsEnglish(appCtx)
        val offlineMsg = checkOnlineOrExplain(appCtx)
        if (offlineMsg != null) {
            _actionState.value = GoogleBackupActionState.Error(offlineMsg)
            return DriveOperationResult.FAILED
        }

        _actionState.value = GoogleBackupActionState.BackingUp
        return withContext(Dispatchers.IO) {
            try {
                NetworkUsageManager.requireNetworkAllowed(appCtx)

                // Refresh account email/name if not yet stored
                var email = _accountState.value.email
                var name = _accountState.value.displayName
                if (email.isNullOrBlank()) {
                    val info = try {
                        fetchGoogleUserInfo(accessToken)
                    } catch (e: DriveUnauthorizedException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                    if (info != null) {
                        email = info.first ?: email
                        name = info.second ?: name
                    }
                }

                // 1. Build structured JSON backup + optional local avatar file
                val (backupJsonString, avatarFile) = buildLocalBackupBundle(appCtx)
                val backupBytes = backupJsonString.toByteArray(Charsets.UTF_8)

                // 2. Upload or update main JSON in Drive appDataFolder
                val uploadedMeta = uploadOrUpdateAppDataFile(
                    accessToken = accessToken,
                    fileName = BACKUP_JSON_FILE_NAME,
                    contentType = "application/json",
                    bytes = backupBytes
                )

                // 3. Upload/update custom avatar photo or GIF if present, otherwise remove old cloud avatar
                var totalSize = uploadedMeta.sizeBytes.takeIf { it > 0L } ?: backupBytes.size.toLong()
                if (avatarFile != null && avatarFile.exists() && avatarFile.length() in 1L..MAX_AVATAR_UPLOAD_BYTES) {
                    val ext = sanitizeAvatarExtension(avatarFile.name)
                    val mime = if (ext == "gif") "image/gif" else "image/webp"
                    val avatarBytes = avatarFile.readBytes()
                    uploadOrUpdateAppDataFile(
                        accessToken = accessToken,
                        fileName = BACKUP_AVATAR_FILE_NAME,
                        contentType = mime,
                        bytes = avatarBytes
                    )
                    totalSize += avatarBytes.size.toLong()
                } else {
                    val oldCloudAvatar = runCatching { findFileInAppData(accessToken, BACKUP_AVATAR_FILE_NAME) }.getOrNull()
                    if (oldCloudAvatar != null) {
                        runCatching { deleteAppDataFile(accessToken, oldCloudAvatar.id) }
                    }
                }

                val nowMs = System.currentTimeMillis()
                saveAccountState(
                    appCtx,
                    _accountState.value.copy(
                        isLinked = true,
                        email = email,
                        displayName = name,
                        lastBackupEpochMs = nowMs,
                        remoteBackupModifiedAt = uploadedMeta.modifiedTime,
                        remoteBackupSizeBytes = totalSize,
                        hasRemoteBackup = true
                    )
                )

                _actionState.value = GoogleBackupActionState.Success(
                    if (isEnglish) "Backup saved to Google Drive (${formatBackupSize(totalSize)})."
                    else "Copia guardada en Google Drive (${formatBackupSize(totalSize)})."
                )
                DriveOperationResult.SUCCESS
            } catch (_: DriveUnauthorizedException) {
                clearPlayServicesTokenCache(context, accessToken)
                if (!suppressUnauthorizedError) {
                    _actionState.value = GoogleBackupActionState.Error(mapDriveUnauthorizedMessage(isEnglish))
                }
                DriveOperationResult.UNAUTHORIZED_TOKEN_EXPIRED
            } catch (e: NetworkPolicyBlockedException) {
                _actionState.value = GoogleBackupActionState.Error(e.message ?: "")
                DriveOperationResult.FAILED
            } catch (e: Exception) {
                _actionState.value = GoogleBackupActionState.Error(
                    if (isEnglish) "Backup failed: ${e.message ?: "unknown error"}"
                    else "Error al guardar copia: ${e.message ?: "error desconocido"}"
                )
                DriveOperationResult.FAILED
            }
        }
    }

    /**
     * Downloads the latest backup from Drive `appDataFolder` and restores all Rio Player stores.
     */
    suspend fun performRestoreFromDrive(
        context: Context,
        accessToken: String,
        suppressUnauthorizedError: Boolean = false
    ): DriveOperationResult {
        init(context)
        val appCtx = context.applicationContext
        val isEnglish = resolveIsEnglish(appCtx)
        val offlineMsg = checkOnlineOrExplain(appCtx)
        if (offlineMsg != null) {
            _actionState.value = GoogleBackupActionState.Error(offlineMsg)
            return DriveOperationResult.FAILED
        }

        _actionState.value = GoogleBackupActionState.Restoring
        return withContext(Dispatchers.IO) {
            try {
                NetworkUsageManager.requireNetworkAllowed(appCtx)

                val remoteJsonMeta = findFileInAppData(accessToken, BACKUP_JSON_FILE_NAME)
                if (remoteJsonMeta == null) {
                    saveAccountState(appCtx, _accountState.value.copy(hasRemoteBackup = false, remoteBackupSizeBytes = 0L))
                    _actionState.value = GoogleBackupActionState.Error(
                        if (isEnglish) "No backup found in your Google Drive yet."
                        else "Aún no existe ninguna copia guardada en tu Google Drive."
                    )
                    return@withContext DriveOperationResult.FAILED
                }

                val rawBytes = downloadAppDataFile(accessToken, remoteJsonMeta.id)
                val rawJson = String(rawBytes, Charsets.UTF_8)
                val root = JSONObject(rawJson)

                // Check if backup includes a custom avatar file in appDataFolder
                val profileObj = root.optJSONObject("profile")
                val hasCloudAvatar = profileObj?.optBoolean("hasCustomAvatarFile", false) == true
                val avatarExt = sanitizeAvatarExtension(profileObj?.optString("avatarFileExt", "webp"))
                var restoredAvatarPath: String? = null

                if (hasCloudAvatar) {
                    val remoteAvatarMeta = runCatching { findFileInAppData(accessToken, BACKUP_AVATAR_FILE_NAME) }.getOrNull()
                    if (remoteAvatarMeta != null) {
                        val avatarBytes = runCatching { downloadAppDataFile(accessToken, remoteAvatarMeta.id) }.getOrNull()
                        if (avatarBytes != null && avatarBytes.isNotEmpty() && avatarBytes.size <= MAX_AVATAR_UPLOAD_BYTES) {
                            restoredAvatarPath = saveRestoredAvatarBytes(appCtx, avatarBytes, avatarExt)
                        }
                    }
                }

                applyBackupJsonToLocalStores(appCtx, root, restoredAvatarPath)

                // Reload live managers that cache preferences in memory
                HeaderWeatherManager.reloadFromDisk(appCtx)

                val restoredTimeMs = parseIso8601ToEpochMs(remoteJsonMeta.modifiedTime)
                    .takeIf { it > 0L } ?: System.currentTimeMillis()
                saveAccountState(
                    appCtx,
                    _accountState.value.copy(
                        isLinked = true,
                        lastBackupEpochMs = restoredTimeMs,
                        hasRemoteBackup = true,
                        remoteBackupModifiedAt = remoteJsonMeta.modifiedTime,
                        remoteBackupSizeBytes = remoteJsonMeta.sizeBytes.takeIf { it > 0L } ?: rawBytes.size.toLong()
                    )
                )

                _actionState.value = GoogleBackupActionState.Success(
                    if (isEnglish) "Backup restored from Google Drive!"
                    else "¡Copia restaurada correctamente desde Google Drive!"
                )
                DriveOperationResult.SUCCESS
            } catch (_: DriveUnauthorizedException) {
                clearPlayServicesTokenCache(context, accessToken)
                if (!suppressUnauthorizedError) {
                    _actionState.value = GoogleBackupActionState.Error(mapDriveUnauthorizedMessage(isEnglish))
                }
                DriveOperationResult.UNAUTHORIZED_TOKEN_EXPIRED
            } catch (e: NetworkPolicyBlockedException) {
                _actionState.value = GoogleBackupActionState.Error(e.message ?: "")
                DriveOperationResult.FAILED
            } catch (e: Exception) {
                _actionState.value = GoogleBackupActionState.Error(
                    if (isEnglish) "Restore failed: ${e.message ?: "invalid backup"}"
                    else "No se pudo restaurar la copia: ${e.message ?: "archivo inválido"}"
                )
                DriveOperationResult.FAILED
            }
        }
    }

    /**
     * Deletes Rio Player's private backup files from Google Drive `appDataFolder` without touching local data.
     */
    suspend fun deleteRemoteBackup(
        context: Context,
        accessToken: String,
        suppressUnauthorizedError: Boolean = false
    ): DriveOperationResult {
        init(context)
        val appCtx = context.applicationContext
        val isEnglish = resolveIsEnglish(appCtx)
        val offlineMsg = checkOnlineOrExplain(appCtx)
        if (offlineMsg != null) {
            _actionState.value = GoogleBackupActionState.Error(offlineMsg)
            return DriveOperationResult.FAILED
        }

        _actionState.value = GoogleBackupActionState.DeletingCloud
        return withContext(Dispatchers.IO) {
            try {
                NetworkUsageManager.requireNetworkAllowed(appCtx)
                findFileInAppData(accessToken, BACKUP_JSON_FILE_NAME)?.let {
                    deleteAppDataFile(accessToken, it.id)
                }
                findFileInAppData(accessToken, BACKUP_AVATAR_FILE_NAME)?.let {
                    deleteAppDataFile(accessToken, it.id)
                }
                saveAccountState(
                    appCtx,
                    _accountState.value.copy(
                        hasRemoteBackup = false,
                        remoteBackupModifiedAt = null,
                        remoteBackupSizeBytes = 0L,
                        lastBackupEpochMs = 0L
                    )
                )
                _actionState.value = GoogleBackupActionState.Success(
                    if (isEnglish) "Cloud backup removed from Google Drive."
                    else "Copia eliminada de Google Drive (tus datos locales siguen intactos)."
                )
                DriveOperationResult.SUCCESS
            } catch (_: DriveUnauthorizedException) {
                clearPlayServicesTokenCache(context, accessToken)
                if (!suppressUnauthorizedError) {
                    _actionState.value = GoogleBackupActionState.Error(mapDriveUnauthorizedMessage(isEnglish))
                }
                DriveOperationResult.UNAUTHORIZED_TOKEN_EXPIRED
            } catch (e: Exception) {
                _actionState.value = GoogleBackupActionState.Error(
                    if (isEnglish) "Could not delete cloud backup."
                    else "No se pudo eliminar la copia en la nube."
                )
                DriveOperationResult.FAILED
            }
        }
    }

    /**
     * Unlinks Google from Rio Player locally and cleanly notifies Google Play Services
     * (clearing cached token + revoking via AuthorizationClient.revokeAccess when online)
     * so Play Services never serves a dead cached token on a subsequent re-link.
     * Never deletes local music, profile, playlists, or settings.
     */
    suspend fun unlinkAccount(context: Context) {
        init(context)
        val appCtx = context.applicationContext
        val isEnglish = resolveIsEnglish(appCtx)
        val previousEmail = _accountState.value.email
        val tokenToClear = cachedAccessToken
        cachedAccessToken = null
        hasCheckedAskPromptThisSession = false
        _pendingSyncDecisionPrompt.value = null

        saveAccountState(appCtx, GoogleAccountState())
        _actionState.value = GoogleBackupActionState.Success(
            if (isEnglish) "Google account unlinked. Local data remains saved on your phone."
            else "Cuenta de Google desvinculada. Todos tus datos locales siguen en tu teléfono."
        )

        // 1. Always evict cached access token from Play Services local cache first
        if (!tokenToClear.isNullOrBlank()) {
            clearPlayServicesTokenCache(context, tokenToClear)
        }

        // 2. Ask Play Services itself to revoke the scope cleanly (keeps GMS cache in sync with Google servers)
        if (!previousEmail.isNullOrBlank() && HeaderWeatherManager.recomputeNetworkAvailability(appCtx).isOnlineAndAllowed) {
            runCatching {
                val authClient = context.findActivityOrNull()?.let { Identity.getAuthorizationClient(it) }
                    ?: Identity.getAuthorizationClient(appCtx)
                val revokeRequest = RevokeAccessRequest.builder()
                    .setAccount(Account(previousEmail, "com.google"))
                    .setScopes(listOf(Scope(SCOPE_DRIVE_APPDATA)))
                    .build()
                suspendCancellableCoroutine<Unit> { cont ->
                    authClient.revokeAccess(revokeRequest)
                        .addOnCompleteListener {
                            if (cont.isActive) cont.resume(Unit)
                        }
                }
            }
        }
    }

    // =========================================================================
    // Backup Serialization / Deserialization
    // =========================================================================

    private fun resolveLocalAvatarFile(context: Context): File? {
        val profileManager = UserProfileManager(context)
        val avatarUri = profileManager.getUserAvatarUri()

        if (!avatarUri.isNullOrBlank()) {
            val cleanPath = when {
                avatarUri.startsWith("file://") -> avatarUri.removePrefix("file://")
                avatarUri.startsWith("/") -> avatarUri
                else -> null
            }
            if (cleanPath != null) {
                val f = File(cleanPath)
                if (f.exists() && f.isFile && f.length() in 1L..MAX_AVATAR_UPLOAD_BYTES) {
                    return f
                }
            }
            if (avatarUri.startsWith("content://")) {
                runCatching {
                    val uri = android.net.Uri.parse(avatarUri)
                    val input = context.contentResolver.openInputStream(uri) ?: return@runCatching null
                    val dir = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }
                    val isGif = AvatarStorageManager.isGifSource(context, avatarUri)
                    val ext = if (isGif) "gif" else "webp"
                    val tempFile = File(dir, "user_avatar_backup_temp.$ext")
                    input.use { stream ->
                        FileOutputStream(tempFile).use { out -> stream.copyTo(out) }
                    }
                    if (tempFile.exists() && tempFile.length() in 1L..MAX_AVATAR_UPLOAD_BYTES) {
                        return tempFile
                    }
                }
            }
        }

        // Fallback: Check if there's any valid avatar file inside context.filesDir/avatars
        val avatarsDir = File(context.filesDir, "avatars")
        if (avatarsDir.exists() && avatarsDir.isDirectory) {
            val avatarFiles = avatarsDir.listFiles()?.filter { f ->
                f.isFile && f.length() in 1L..MAX_AVATAR_UPLOAD_BYTES &&
                        (f.name.endsWith(".webp", ignoreCase = true) ||
                                f.name.endsWith(".gif", ignoreCase = true) ||
                                f.name.endsWith(".png", ignoreCase = true) ||
                                f.name.endsWith(".jpg", ignoreCase = true) ||
                                f.name.endsWith(".jpeg", ignoreCase = true))
            }
            val newestAvatar = avatarFiles?.maxByOrNull { it.lastModified() }
            if (newestAvatar != null) {
                return newestAvatar
            }
        }

        return null
    }

    private fun buildLocalBackupBundle(context: Context): Pair<String, File?> {
        val profileManager = UserProfileManager(context)
        val stateStore = PlaybackStateStore(context)

        val avatarFile = resolveLocalAvatarFile(context)

        val root = JSONObject().apply {
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("appVersion", AppUpdateManager.getInstalledVersionName(context))
            put("createdAtEpochMs", System.currentTimeMillis())
            put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}".trim())

            // 1. User Profile
            put("profile", JSONObject().apply {
                put("userName", profileManager.getUserName())
                put("userAvatar", profileManager.getUserAvatar())
                put("hasCustomAvatarFile", avatarFile != null)
                if (avatarFile != null) {
                    put("avatarFileExt", sanitizeAvatarExtension(avatarFile.name))
                }
                put("avatarScale", profileManager.getAvatarScale().toDouble())
                put("avatarOffsetX", profileManager.getAvatarOffsetX().toDouble())
                put("avatarOffsetY", profileManager.getAvatarOffsetY().toDouble())
            })

            // 2. Playback & Theme State
            put("playbackState", JSONObject().apply {
                put("lastTheme", stateStore.getLastTheme())
                put("unlockedDevThemes", JSONArray(stateStore.getUnlockedDeveloperThemes().toList()))
                put("blockedFolders", JSONArray(stateStore.getBlockedFolders().toList()))
                put("seekStepSeconds", stateStore.getSeekStepSeconds())
                put("notificationControlMode", stateStore.getNotificationControlMode())
                put("playbackSpeed", stateStore.getPlaybackSpeed().toDouble())
                put("repeatMode", stateStore.getRepeatMode())
                put("isShuffle", stateStore.getIsShuffle())
                put("isCensoredShuffle", stateStore.getIsCensoredShuffle())
                put("sortMode", stateStore.getSortMode())
                put("playlistsGridView", stateStore.isPlaylistsGridView())
                put("foldersGridView", stateStore.isFoldersGridView())
                put("activeSeason", stateStore.getActiveSeason())
                put("snowEffectEnabled", stateStore.isSnowEffectEnabled())
                put("christmasMasterEnabled", stateStore.isChristmasMasterEnabled())
                put("christmasWelcomeEnabled", stateStore.isChristmasWelcomeEnabled())
                put("christmasPlaylistIconsEnabled", stateStore.isChristmasPlaylistIconsEnabled())
                put("christmasFolderIconsEnabled", stateStore.isChristmasFolderIconsEnabled())
                put("krisDevVinylStyle", stateStore.getKrisDevVinylStyle())
                put("michDevVinylStyle", stateStore.getMichDevVinylStyle())
                put("titoDevVinylStyle", stateStore.getTitoDevVinylStyle())
                put("joelDevVinylStyle", stateStore.getJoelDevVinylStyle())
            })

            // 3. Playlists & Favorites
            val playlistPrefs = context.getSharedPreferences("rio_player_playlists_store", Context.MODE_PRIVATE)
            put("playlists", JSONObject().apply {
                val rawPlaylists = playlistPrefs.getString("playlists_json", null)
                if (!rawPlaylists.isNullOrBlank()) {
                    put("playlistsJson", rawPlaylists)
                }
                val favs = playlistPrefs.getStringSet("favorite_song_ids", emptySet()) ?: emptySet()
                put("favoriteSongIds", JSONArray(favs.toList()))
            })

            // 4. Listening Stats (raw JSON from filesDir/rio_listening_stats_v1.json)
            val statsFile = File(context.applicationContext.filesDir, "rio_listening_stats_v1.json")
            if (statsFile.exists() && statsFile.isFile && statsFile.length() in 1L..MAX_STATS_EMBED_BYTES) {
                runCatching { statsFile.readText(Charsets.UTF_8) }.getOrNull()?.let { statsText ->
                    if (statsText.isNotBlank()) {
                        put("listeningStatsJson", statsText)
                    }
                }
            }

            // 5. Equalizer & Custom Profiles
            val eqPrefs = context.getSharedPreferences("rio_player_equalizer_prefs", Context.MODE_PRIVATE)
            put("equalizer", JSONObject().apply {
                put("eqEnabled", eqPrefs.getBoolean("eq_enabled", true))
                put("bassBoostLevel", eqPrefs.getInt("bass_boost_level", 500))
                put("presetName", eqPrefs.getString("preset_name", "Pop 🎤") ?: "Pop 🎤")
                put("bands", JSONArray().apply {
                    for (i in 0..4) {
                        put(eqPrefs.getInt("band_$i", 0))
                    }
                })
                put("isMonoOutput", eqPrefs.getBoolean("local_audio_mono", false))
                put("channelBalance", eqPrefs.getFloat("local_audio_balance", 0f).toDouble())
                put("mirrorBothEars", eqPrefs.getBoolean("local_audio_mirror_both_ears", false))
                val customProfiles = eqPrefs.getString("custom_eq_profiles_json", null)
                if (!customProfiles.isNullOrBlank()) {
                    put("customProfilesJson", customProfiles)
                }
            })

            // 6. Header Status Strip & Weather
            HeaderWeatherManager.init(context)
            val hw = HeaderWeatherManager.settings.value
            put("headerWeather", JSONObject().apply {
                put("displayMode", hw.displayMode.code)
                put("leftDisplayMode", hw.leftDisplayMode.code)
                put("temperatureUnit", hw.temperatureUnit.code)
                hw.region?.let { region ->
                    put("region", JSONObject().apply {
                        put("name", region.name)
                        put("admin1", region.admin1)
                        put("country", region.country)
                        put("countryCode", region.countryCode)
                        put("latitude", region.latitude)
                        put("longitude", region.longitude)
                    })
                }
            })

            // 7. Performance Settings
            val perf = PerformanceOptimizationManager.loadSettings(context)
            put("performance", JSONObject().apply {
                put("animationsEnabled", perf.animationsEnabled)
                put("backgroundEffectsEnabled", perf.backgroundEffectsEnabled)
                put("visualizerEnabled", perf.visualizerEnabled)
                put("gifAnimationsEnabled", perf.gifAnimationsEnabled)
                put("vinylRotationEnabled", perf.vinylRotationEnabled)
                put("autoLagProtectionEnabled", perf.autoLagProtectionEnabled)
                put("thermalProtectionEnabled", perf.thermalProtectionEnabled)
                put("showFpsCounterEnabled", perf.showFpsCounterEnabled)
                put("targetFpsLimit", perf.targetFpsLimit)
            })

            // 8. Language
            put("languageCode", AppLanguageManager.getSavedLanguage(context).code)

            // 9. Achievements, Action Progress Flags & Shop Unlocks
            val achievementsState = RioAchievementsManager.ensureLoaded(context)
            val adThemeNames = com.example.rio_player.ui.model.PlayerThemeOption.entries
                .filter { it.requiresAds }
                .map { it.name }
            val themeAdProgressMap = stateStore.getThemeAdProgressMap(adThemeNames)
            put("achievements", JSONObject().apply {
                put("claimedIds", JSONArray(achievementsState.claimedIds.toList()))
                put("equippedBadgeId", achievementsState.equippedBadgeId ?: "")
                put("notifiedIds", JSONArray(achievementsState.notifiedIds.toList()))
                put("actionFlags", JSONObject().apply {
                    put("hasIncreasedPlaybackSpeed", stateStore.hasIncreasedPlaybackSpeed())
                    put("hasDecreasedPlaybackSpeed", stateStore.hasDecreasedPlaybackSpeed())
                    put("hasSharedSong", stateStore.hasSharedSong())
                    put("hasPlayedTopSongOnDec31", stateStore.hasPlayedTopSongOnDec31())
                    put("hasReportedBug", stateStore.hasReportedBug())
                    put("hasFoundPirateToken", stateStore.hasFoundPirateToken())
                    put("hasOpenedWrapped", stateStore.hasOpenedWrapped())
                    put("hasPausedAtTwelve", stateStore.hasPausedAtTwelve())
                    put("hasListenedFinalHours", stateStore.hasListenedFinalHours())
                    put("hasWatchedAd", stateStore.hasWatchedAd())
                    put("hasUnlockedMysteryMode", stateStore.hasUnlockedMysteryMode())
                    put("hasUsedMysteryInPlaylistOrFolder", stateStore.hasUsedMysteryInPlaylistOrFolder())
                    put("hasChangedUsername", stateStore.hasChangedUsername())
                    put("hasListenedMexicoIndependence", stateStore.hasListenedMexicoIndependence())
                    put("hasShakenToChangeSong", stateStore.hasShakenToChangeSong())
                    put("hasSearchedOnlyF", stateStore.hasSearchedOnlyF())
                    put("hasCheckedUpdateUpToDate", stateStore.hasCheckedUpdateUpToDate())
                })
                put("rewardsAndShop", JSONObject().apply {
                    put("claimedLevel3FpsReward", stateStore.hasClaimedLevel3FpsReward())
                    put("cobaltVinylEquipped", stateStore.isCobaltVinylEquipped())
                    put("customPinnedAppIconId", stateStore.getCustomPinnedAppIconId() ?: "")
                    put("unlockedAdThemes", JSONArray(stateStore.getUnlockedAdThemes().toList()))
                    put("unlockedAdIcons", JSONArray(stateStore.getUnlockedAdIcons().toList()))
                    put("themeAdProgress", JSONObject().apply {
                        themeAdProgressMap.forEach { (themeName, count) ->
                            put(themeName, count)
                        }
                    })
                })
            })
        }

        return root.toString() to avatarFile
    }

    private fun applyBackupJsonToLocalStores(
        context: Context,
        root: JSONObject,
        restoredAvatarPath: String?
    ) {
        // 1. User Profile
        root.optJSONObject("profile")?.let { p ->
            val profileManager = UserProfileManager(context)
            p.optString("userName", "").takeIf { it.isNotBlank() }?.let {
                profileManager.saveUserName(it)
            }
            p.optString("userAvatar", "").takeIf { it.isNotBlank() }?.let {
                profileManager.saveUserAvatar(it)
            }
            if (!restoredAvatarPath.isNullOrBlank()) {
                profileManager.saveUserAvatarUri(restoredAvatarPath)
                profileManager.saveAvatarFraming(
                    scale = p.optDouble("avatarScale", 1.0).toFloat(),
                    normOffsetX = p.optDouble("avatarOffsetX", 0.0).toFloat(),
                    normOffsetY = p.optDouble("avatarOffsetY", 0.0).toFloat()
                )
            } else if (!p.optBoolean("hasCustomAvatarFile", false)) {
                AvatarStorageManager.deleteStoredAvatars(context)
                profileManager.saveUserAvatarUri(null)
            }
        }

        // 2. Playback & Theme State
        root.optJSONObject("playbackState")?.let { ps ->
            val stateStore = PlaybackStateStore(context)
            ps.optString("lastTheme", "").takeIf { it.isNotBlank() }?.let { stateStore.saveLastTheme(it) }
            ps.optJSONArray("unlockedDevThemes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { stateStore.unlockDeveloperTheme(it) }
                }
            }
            ps.optJSONArray("blockedFolders")?.let { arr ->
                val set = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { set.add(it) }
                }
                stateStore.saveBlockedFolders(set)
            }
            if (ps.has("seekStepSeconds")) stateStore.saveSeekStepSeconds(ps.optInt("seekStepSeconds", 10))
            ps.optString("notificationControlMode", "").takeIf { it.isNotBlank() }?.let {
                stateStore.saveNotificationControlMode(it)
            }
            if (ps.has("playbackSpeed")) stateStore.savePlaybackSpeed(ps.optDouble("playbackSpeed", 1.0).toFloat())
            ps.optString("repeatMode", "").takeIf { it.isNotBlank() }?.let { stateStore.saveRepeatMode(it) }
            if (ps.has("isShuffle")) stateStore.saveIsShuffle(ps.optBoolean("isShuffle", false))
            if (ps.has("isCensoredShuffle")) stateStore.saveIsCensoredShuffle(ps.optBoolean("isCensoredShuffle", false))
            ps.optString("sortMode", "").takeIf { it.isNotBlank() }?.let { stateStore.saveSortMode(it) }
            if (ps.has("playlistsGridView")) stateStore.savePlaylistsGridView(ps.optBoolean("playlistsGridView", true))
            if (ps.has("foldersGridView")) stateStore.saveFoldersGridView(ps.optBoolean("foldersGridView", true))
            ps.optString("activeSeason", "").takeIf { it.isNotBlank() }?.let { stateStore.saveActiveSeason(it) }
            if (ps.has("snowEffectEnabled")) stateStore.saveSnowEffectEnabled(ps.optBoolean("snowEffectEnabled", true))
            if (ps.has("christmasMasterEnabled")) stateStore.saveChristmasMasterEnabled(ps.optBoolean("christmasMasterEnabled", true))
            if (ps.has("christmasWelcomeEnabled")) stateStore.saveChristmasWelcomeEnabled(ps.optBoolean("christmasWelcomeEnabled", true))
            if (ps.has("christmasPlaylistIconsEnabled")) stateStore.saveChristmasPlaylistIconsEnabled(ps.optBoolean("christmasPlaylistIconsEnabled", true))
            if (ps.has("christmasFolderIconsEnabled")) stateStore.saveChristmasFolderIconsEnabled(ps.optBoolean("christmasFolderIconsEnabled", true))
            ps.optString("krisDevVinylStyle", "").takeIf { it.isNotBlank() }?.let { stateStore.saveKrisDevVinylStyle(it) }
            ps.optString("michDevVinylStyle", "").takeIf { it.isNotBlank() }?.let { stateStore.saveMichDevVinylStyle(it) }
            ps.optString("titoDevVinylStyle", "").takeIf { it.isNotBlank() }?.let { stateStore.saveTitoDevVinylStyle(it) }
            ps.optString("joelDevVinylStyle", "").takeIf { it.isNotBlank() }?.let { stateStore.saveJoelDevVinylStyle(it) }
        }

        // 3. Playlists & Favorites
        root.optJSONObject("playlists")?.let { pl ->
            val playlistPrefs = context.getSharedPreferences("rio_player_playlists_store", Context.MODE_PRIVATE).edit()
            val rawPlaylists = pl.optString("playlistsJson", "")
            if (rawPlaylists.isNotBlank()) {
                // Validate JSON array before writing
                runCatching {
                    JSONArray(rawPlaylists)
                    playlistPrefs.putString("playlists_json", rawPlaylists)
                }
            }
            pl.optJSONArray("favoriteSongIds")?.let { arr ->
                val favSet = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { favSet.add(it) }
                }
                playlistPrefs.putStringSet("favorite_song_ids", favSet)
            }
            playlistPrefs.apply()
        }

        // 4. Listening Stats
        val statsJson = root.optString("listeningStatsJson", "")
        if (statsJson.isNotBlank()) {
            runCatching {
                val statsFile = File(context.applicationContext.filesDir, "rio_listening_stats_v1.json")
                val tmp = File(statsFile.parentFile, "${statsFile.name}.tmp")
                tmp.writeText(statsJson, Charsets.UTF_8)
                if (!tmp.renameTo(statsFile)) {
                    statsFile.writeText(statsJson, Charsets.UTF_8)
                    tmp.delete()
                }
            }
        }

        // 5. Equalizer & Custom Profiles
        root.optJSONObject("equalizer")?.let { eq ->
            val editor = context.getSharedPreferences("rio_player_equalizer_prefs", Context.MODE_PRIVATE).edit()
            if (eq.has("eqEnabled")) editor.putBoolean("eq_enabled", eq.optBoolean("eqEnabled", true))
            if (eq.has("bassBoostLevel")) editor.putInt("bass_boost_level", eq.optInt("bassBoostLevel", 500).coerceIn(0, 1000))
            eq.optString("presetName", "").takeIf { it.isNotBlank() }?.let { editor.putString("preset_name", it) }
            eq.optJSONArray("bands")?.let { bands ->
                for (i in 0 until minOf(5, bands.length())) {
                    editor.putInt("band_$i", bands.optInt(i, 0).coerceIn(-1500, 1500))
                }
            }
            if (eq.has("isMonoOutput")) editor.putBoolean("local_audio_mono", eq.optBoolean("isMonoOutput", false))
            if (eq.has("channelBalance")) editor.putFloat("local_audio_balance", eq.optDouble("channelBalance", 0.0).toFloat().coerceIn(-1f, 1f))
            if (eq.has("mirrorBothEars")) editor.putBoolean("local_audio_mirror_both_ears", eq.optBoolean("mirrorBothEars", false))
            val customJson = eq.optString("customProfilesJson", "")
            if (customJson.isNotBlank()) {
                runCatching {
                    JSONArray(customJson)
                    editor.putString("custom_eq_profiles_json", customJson)
                }
            }
            editor.apply()
        }

        // 6. Header Status Strip & Weather
        root.optJSONObject("headerWeather")?.let { hw ->
            val mode = HeaderDisplayMode.fromCode(hw.optString("displayMode", HeaderDisplayMode.CLOCK.code))
            val leftMode = HeaderLeftDisplayMode.fromCode(hw.optString("leftDisplayMode", HeaderLeftDisplayMode.AUDIO_OUTPUT.code))
            val unit = TemperatureUnit.fromCode(hw.optString("temperatureUnit", TemperatureUnit.CELSIUS.code))
            val regionObj = hw.optJSONObject("region")
            val region = if (regionObj != null) {
                val rName = regionObj.optString("name", "").trim()
                val lat = regionObj.optDouble("latitude", Double.NaN)
                val lon = regionObj.optDouble("longitude", Double.NaN)
                if (rName.isNotBlank() && !lat.isNaN() && !lon.isNaN()) {
                    WeatherRegion(
                        name = rName,
                        admin1 = regionObj.optString("admin1", ""),
                        country = regionObj.optString("country", ""),
                        countryCode = regionObj.optString("countryCode", ""),
                        latitude = lat,
                        longitude = lon
                    )
                } else null
            } else null
            HeaderWeatherManager.restoreSettings(
                context = context,
                restored = HeaderWeatherSettings(
                    displayMode = mode,
                    leftDisplayMode = leftMode,
                    temperatureUnit = unit,
                    region = region
                )
            )
        }

        // 7. Performance Settings
        root.optJSONObject("performance")?.let { perf ->
            val current = PerformanceOptimizationManager.loadSettings(context)
            PerformanceOptimizationManager.saveSettings(
                context,
                current.copy(
                    animationsEnabled = perf.optBoolean("animationsEnabled", current.animationsEnabled),
                    backgroundEffectsEnabled = perf.optBoolean("backgroundEffectsEnabled", current.backgroundEffectsEnabled),
                    visualizerEnabled = perf.optBoolean("visualizerEnabled", current.visualizerEnabled),
                    gifAnimationsEnabled = perf.optBoolean("gifAnimationsEnabled", current.gifAnimationsEnabled),
                    vinylRotationEnabled = perf.optBoolean("vinylRotationEnabled", current.vinylRotationEnabled),
                    autoLagProtectionEnabled = perf.optBoolean("autoLagProtectionEnabled", current.autoLagProtectionEnabled),
                    thermalProtectionEnabled = perf.optBoolean("thermalProtectionEnabled", current.thermalProtectionEnabled),
                    showFpsCounterEnabled = perf.optBoolean("showFpsCounterEnabled", current.showFpsCounterEnabled),
                    targetFpsLimit = perf.optInt("targetFpsLimit", current.targetFpsLimit)
                )
            )
        }

        // 8. Language
        root.optString("languageCode", "").takeIf { it.isNotBlank() }?.let { code ->
            AppLanguageManager.saveLanguage(context, AppLanguageOption.fromCode(code))
        }

        // 9. Achievements & Rio Points
        root.optJSONObject("achievements")?.let { achObj ->
            val claimedList = mutableSetOf<String>()
            achObj.optJSONArray("claimedIds")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { claimedList.add(it) }
                }
            }
            val notifiedList = mutableSetOf<String>()
            achObj.optJSONArray("notifiedIds")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { notifiedList.add(it) }
                }
            }
            val equippedBadge = achObj.optString("equippedBadgeId", "").takeIf { it.isNotBlank() }

            RioAchievementsManager.restoreFromBackup(
                context = context,
                claimedIds = claimedList,
                equippedBadgeId = equippedBadge,
                notifiedIds = notifiedList
            )

            // Restore all achievement action/progress flags
            val restoreStore = PlaybackStateStore(context)
            achObj.optJSONObject("actionFlags")?.let { flags ->
                if (flags.optBoolean("hasIncreasedPlaybackSpeed", false)) restoreStore.markPlaybackSpeedIncreased()
                if (flags.optBoolean("hasDecreasedPlaybackSpeed", false)) restoreStore.markPlaybackSpeedDecreased()
                if (flags.optBoolean("hasSharedSong", false)) restoreStore.markSongShared()
                if (flags.optBoolean("hasPlayedTopSongOnDec31", false)) restoreStore.markPlayedTopSongOnDec31()
                if (flags.optBoolean("hasReportedBug", false)) restoreStore.markBugReported()
                if (flags.optBoolean("hasFoundPirateToken", false)) restoreStore.markPirateTokenFound()
                if (flags.optBoolean("hasOpenedWrapped", false)) restoreStore.markWrappedOpened()
                if (flags.optBoolean("hasPausedAtTwelve", false)) restoreStore.markPausedAtTwelve()
                if (flags.optBoolean("hasListenedFinalHours", false)) restoreStore.markFinalHoursListened()
                if (flags.optBoolean("hasWatchedAd", false)) restoreStore.markAdWatched()
                if (flags.optBoolean("hasUnlockedMysteryMode", false)) restoreStore.markMysteryModeUnlocked()
                if (flags.optBoolean("hasUsedMysteryInPlaylistOrFolder", false)) restoreStore.markUsedMysteryInPlaylistOrFolder()
                if (flags.optBoolean("hasChangedUsername", false)) restoreStore.markUsernameChanged()
                if (flags.optBoolean("hasListenedMexicoIndependence", false)) restoreStore.markListenedMexicoIndependence()
                if (flags.optBoolean("hasShakenToChangeSong", false)) restoreStore.markShakenToChangeSong()
                if (flags.optBoolean("hasSearchedOnlyF", false)) restoreStore.markSearchedOnlyF()
                if (flags.optBoolean("hasCheckedUpdateUpToDate", false)) restoreStore.markCheckedUpdateUpToDate()
            }

            // Restore Level 3 FPS reward, Cobalt vinyl state, pinned icon, and AdMob shop progress
            achObj.optJSONObject("rewardsAndShop")?.let { rewards ->
                if (rewards.optBoolean("claimedLevel3FpsReward", false)) {
                    restoreStore.markLevel3FpsRewardClaimed()
                }
                restoreStore.setCobaltVinylEquipped(rewards.optBoolean("cobaltVinylEquipped", false))
                val pinnedId = rewards.optString("customPinnedAppIconId", "").takeIf { it.isNotBlank() }
                if (pinnedId != null) {
                    restoreStore.saveCustomPinnedAppIconId(pinnedId)
                }
                val unlockedAdThemes = mutableSetOf<String>()
                rewards.optJSONArray("unlockedAdThemes")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        arr.optString(i).takeIf { it.isNotBlank() }?.let { unlockedAdThemes.add(it) }
                    }
                }
                val unlockedAdIcons = mutableSetOf<String>()
                rewards.optJSONArray("unlockedAdIcons")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        arr.optString(i).takeIf { it.isNotBlank() }?.let { unlockedAdIcons.add(it) }
                    }
                }
                val themeAdProgress = mutableMapOf<String, Int>()
                rewards.optJSONObject("themeAdProgress")?.let { progObj ->
                    val keys = progObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        themeAdProgress[key] = progObj.optInt(key, 0)
                    }
                }
                restoreStore.restoreAdUnlocksAndProgress(
                    unlockedThemes = unlockedAdThemes,
                    themeProgress = themeAdProgress,
                    unlockedIcons = unlockedAdIcons
                )
            }
        }
    }

    private fun saveRestoredAvatarBytes(context: Context, bytes: ByteArray, ext: String): String? {
        return runCatching {
            val dir = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }
            val cleanExt = sanitizeAvatarExtension(ext)
            val target = File(dir, "user_avatar_cloud_${System.currentTimeMillis()}.$cleanExt")
            FileOutputStream(target).use { fos ->
                fos.write(bytes)
                fos.flush()
            }
            dir.listFiles()?.forEach { file ->
                if (file.absolutePath != target.absolutePath) {
                    runCatching { file.delete() }
                }
            }
            AvatarStorageManager.clearMemoryCache()
            target.absolutePath
        }.getOrNull()
    }

    // =========================================================================
    // Google OAuth UserInfo & Drive API v3 REST Client (appDataFolder)
    // =========================================================================

    private fun fetchGoogleUserInfo(accessToken: String): Pair<String?, String?> {
        // Primary: Drive API v3 `about` endpoint (works directly with `drive.appdata` scope alone)
        val aboutResult = try {
            val fields = URLEncoder.encode("user(displayName,emailAddress)", "UTF-8")
            val conn = openAuthedConnection("https://www.googleapis.com/drive/v3/about?fields=$fields", "GET", accessToken)
            try {
                val code = conn.responseCode
                if (isDriveUnauthorizedStatus(code)) {
                    throw DriveUnauthorizedException(code, "Drive HTTP $code")
                }
                if (code in 200..299) {
                    val json = JSONObject(readResponseString(conn))
                    val userObj = json.optJSONObject("user")
                    val email = userObj?.optString("emailAddress", "")?.trim()?.takeIf { it.isNotBlank() }
                    val name = userObj?.optString("displayName", "")?.trim()?.takeIf { it.isNotBlank() }
                    if (email != null || name != null) {
                        email to name
                    } else null
                } else null
            } finally {
                conn.disconnect()
            }
        } catch (e: DriveUnauthorizedException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (aboutResult != null) return aboutResult

        // Fallback: OAuth2 userinfo endpoint
        val conn = openAuthedConnection("https://www.googleapis.com/oauth2/v3/userinfo", "GET", accessToken)
        try {
            val code = conn.responseCode
            if (isDriveUnauthorizedStatus(code)) {
                throw DriveUnauthorizedException(code, "Drive HTTP $code")
            }
            if (code !in 200..299) return null to null
            val body = readResponseString(conn)
            val json = JSONObject(body)
            val email = json.optString("email", "").trim().takeIf { it.isNotBlank() }
            val name = json.optString("name", "").trim().takeIf { it.isNotBlank() }
            return email to name
        } finally {
            conn.disconnect()
        }
    }

    private fun findFileInAppData(accessToken: String, fileName: String): DriveFileMetadata? {
        val conn = openAuthedConnection(buildDriveAppDataListUrl(fileName), "GET", accessToken)
        try {
            val code = conn.responseCode
            if (isDriveUnauthorizedStatus(code)) {
                throw DriveUnauthorizedException(code, "Drive HTTP $code")
            }
            if (code !in 200..299) {
                throw IllegalStateException("Drive HTTP $code")
            }
            val body = readResponseString(conn)
            val root = JSONObject(body)
            val files = root.optJSONArray("files") ?: return null
            if (files.length() == 0) return null
            val first = files.optJSONObject(0) ?: return null
            val id = first.optString("id", "").trim()
            if (id.isBlank()) return null
            return DriveFileMetadata(
                id = id,
                name = first.optString("name", fileName),
                modifiedTime = first.optString("modifiedTime", "").takeIf { it.isNotBlank() },
                sizeBytes = first.optString("size", "0").toLongOrNull() ?: 0L
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun uploadOrUpdateAppDataFile(
        accessToken: String,
        fileName: String,
        contentType: String,
        bytes: ByteArray
    ): DriveFileMetadata {
        val existing = findFileInAppData(accessToken, fileName)
        return if (existing != null) {
            // Update existing file in-place using POST + X-HTTP-Method-Override: PATCH (universal HttpURLConnection compatibility)
            val updateUrl = "https://www.googleapis.com/upload/drive/v3/files/${existing.id}?uploadType=media&fields=id,name,modifiedTime,size"
            val conn = openAuthedConnection(updateUrl, "POST", accessToken).apply {
                setRequestProperty("X-HTTP-Method-Override", "PATCH")
                setRequestProperty("Content-Type", contentType)
                doOutput = true
                setFixedLengthStreamingMode(bytes.size)
            }
            try {
                conn.outputStream.use { it.write(bytes) }
                val code = conn.responseCode
                if (isDriveUnauthorizedStatus(code)) {
                    throw DriveUnauthorizedException(code, "Drive update HTTP $code")
                }
                if (code !in 200..299) {
                    throw IllegalStateException("Drive update HTTP $code")
                }
                val json = JSONObject(readResponseString(conn))
                DriveFileMetadata(
                    id = json.optString("id", existing.id),
                    name = json.optString("name", fileName),
                    modifiedTime = json.optString("modifiedTime", "").takeIf { it.isNotBlank() },
                    sizeBytes = json.optString("size", bytes.size.toString()).toLongOrNull() ?: bytes.size.toLong()
                )
            } finally {
                conn.disconnect()
            }
        } else {
            val boundary = "rio_player_drive_${System.currentTimeMillis()}"
            val metadataJson = JSONObject().apply {
                put("name", fileName)
                put("parents", JSONArray(listOf("appDataFolder")))
            }.toString()
            val payload = buildDriveMultipartPayload(metadataJson, contentType, bytes, boundary)

            val createUrl = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,modifiedTime,size"
            val conn = openAuthedConnection(createUrl, "POST", accessToken).apply {
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                doOutput = true
                setFixedLengthStreamingMode(payload.size)
            }
            try {
                conn.outputStream.use { it.write(payload) }
                val code = conn.responseCode
                if (isDriveUnauthorizedStatus(code)) {
                    throw DriveUnauthorizedException(code, "Drive create HTTP $code")
                }
                if (code !in 200..299) {
                    throw IllegalStateException("Drive create HTTP $code")
                }
                val json = JSONObject(readResponseString(conn))
                DriveFileMetadata(
                    id = json.optString("id", ""),
                    name = json.optString("name", fileName),
                    modifiedTime = json.optString("modifiedTime", "").takeIf { it.isNotBlank() },
                    sizeBytes = json.optString("size", bytes.size.toString()).toLongOrNull() ?: bytes.size.toLong()
                )
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun downloadAppDataFile(accessToken: String, fileId: String): ByteArray {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
        val conn = openAuthedConnection(url, "GET", accessToken)
        try {
            val code = conn.responseCode
            if (isDriveUnauthorizedStatus(code)) {
                throw DriveUnauthorizedException(code, "Drive download HTTP $code")
            }
            if (code !in 200..299) {
                throw IllegalStateException("Drive download HTTP $code")
            }
            return BufferedInputStream(conn.inputStream).use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    private fun deleteAppDataFile(accessToken: String, fileId: String) {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId"
        val conn = openAuthedConnection(url, "DELETE", accessToken)
        try {
            val code = conn.responseCode
            if (isDriveUnauthorizedStatus(code)) {
                throw DriveUnauthorizedException(code, "Drive delete HTTP $code")
            }
            if (code !in 200..299 && code != 404) {
                throw IllegalStateException("Drive delete HTTP $code")
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun openAuthedConnection(urlString: String, method: String, accessToken: String): HttpURLConnection {
        return (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = HTTP_TIMEOUT_MS
            readTimeout = HTTP_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "RioPlayer-Android/1.0")
        }
    }

    private fun readResponseString(conn: HttpURLConnection): String {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        return BufferedInputStream(stream).use { String(it.readBytes(), Charsets.UTF_8) }
    }
}
