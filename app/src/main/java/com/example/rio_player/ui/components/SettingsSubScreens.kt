package com.example.rio_player.ui.components

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationImportant
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SignalCellularOff
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.luminance
import com.example.rio_player.data.AppLanguageManager
import com.example.rio_player.data.MAX_CLOUD_BACKUP_REMINDER_COUNT
import com.example.rio_player.ui.i18n.LocalOnLanguageOptionChanged
import com.example.rio_player.data.ActiveNetworkTransport
import com.example.rio_player.data.AppLanguageOption
import com.example.rio_player.data.AppUpdateManager
import com.example.rio_player.data.AvatarStorageManager
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.CloudSyncDecisionPrompt
import com.example.rio_player.data.DriveOperationResult
import com.example.rio_player.data.GoogleAccountState
import com.example.rio_player.data.GoogleAuthStartOutcome
import com.example.rio_player.data.GoogleBackupActionState
import com.example.rio_player.data.GoogleDriveBackupManager
import com.example.rio_player.data.GooglePendingAction
import com.example.rio_player.data.GoogleSyncControlMode
import com.example.rio_player.data.HeaderDisplayMode
import com.example.rio_player.data.HeaderLeftDisplayMode
import com.example.rio_player.data.HeaderNetworkBadgeState
import com.example.rio_player.data.HeaderWeatherManager
import com.example.rio_player.data.HeaderWeatherSettings
import com.example.rio_player.data.NetworkAccessDecision
import com.example.rio_player.data.NetworkUsageManager
import com.example.rio_player.data.NetworkUsageSettings
import com.example.rio_player.data.PerformanceOptimizationManager
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.RegionSearchResult
import com.example.rio_player.data.ResolvedLanguage
import com.example.rio_player.data.TemperatureUnit
import com.example.rio_player.data.UserProfileManager
import com.example.rio_player.data.WeatherCondition
import com.example.rio_player.data.WeatherLoadState
import com.example.rio_player.data.WeatherNetworkAvailability
import com.example.rio_player.data.WeatherRegion
import com.example.rio_player.data.WeatherSnapshot
import com.example.rio_player.data.evaluateNetworkPolicy
import com.example.rio_player.data.formatBackupSize
import com.example.rio_player.data.formatTemperature
import com.example.rio_player.data.resolveHeaderNetworkBadgeState
import com.example.rio_player.player.ShakeAction
import com.example.rio_player.player.ShakeGestureManager
import com.example.rio_player.player.ShakeSensitivity
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.MusicFolder
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.LocalPerformanceController
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.detectMaxDisplayRefreshRateHz
import com.example.rio_player.ui.theme.ThemeCustomization
import com.example.rio_player.ui.theme.getCustomization
import com.example.rio_player.ui.theme.getSwitchColors
import com.example.rio_player.widget.RioPlayerWidgetProvider
import com.example.rio_player.widget.RioPlaylistWidgetProvider
import kotlinx.coroutines.launch

internal enum class SettingsCategory {
    PROFILE,
    PERSONALIZATION,
    PLAYBACK,
    PERFORMANCE,
    GENERAL_LIBRARY,
    NETWORK,
    SYSTEM
}

/**
 * Shared Compose helper for Google OAuth AuthorizationClient + Drive appDataFolder actions,
 * used by both Settings > My Profile and WelcomeOnboardingOverlay.
 */
@Composable
internal fun rememberGoogleCloudActionLauncher(
    onRestoredSuccess: () -> Unit = {},
    onLinkSuccess: () -> Unit = {}
): (GooglePendingAction) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnRestoredSuccess by rememberUpdatedState(onRestoredSuccess)
    val currentOnLinkSuccess by rememberUpdatedState(onLinkSuccess)
    var pendingAction by remember { mutableStateOf<GooglePendingAction?>(null) }
    var pendingAllow401Retry by remember { mutableStateOf(false) }
    var consentLaunchedAtMs by remember { mutableStateOf(0L) }
    val launchActionRef = remember { mutableStateOf<((GooglePendingAction, Boolean) -> Unit)?>(null) }

    val executeWithToken: (GooglePendingAction, String, Boolean) -> Unit = { action, token, allow401Retry ->
        scope.launch {
            val result = when (action) {
                GooglePendingAction.LINK_ONLY -> {
                    GoogleDriveBackupManager.completeLinkingAndCheckCloud(
                        context = context,
                        accessToken = token,
                        suppressUnauthorizedError = allow401Retry
                    )
                }
                GooglePendingAction.BACKUP_NOW -> {
                    GoogleDriveBackupManager.performBackupToDrive(
                        context = context,
                        accessToken = token,
                        suppressUnauthorizedError = allow401Retry
                    )
                }
                GooglePendingAction.RESTORE_NOW -> {
                    GoogleDriveBackupManager.performRestoreFromDrive(
                        context = context,
                        accessToken = token,
                        suppressUnauthorizedError = allow401Retry
                    )
                }
                GooglePendingAction.DELETE_REMOTE_BACKUP -> {
                    GoogleDriveBackupManager.deleteRemoteBackup(
                        context = context,
                        accessToken = token,
                        suppressUnauthorizedError = allow401Retry
                    )
                }
            }
            when (result) {
                DriveOperationResult.SUCCESS -> {
                    when (action) {
                        GooglePendingAction.LINK_ONLY -> currentOnLinkSuccess()
                        GooglePendingAction.RESTORE_NOW -> currentOnRestoredSuccess()
                        else -> Unit
                    }
                }
                DriveOperationResult.UNAUTHORIZED_TOKEN_EXPIRED -> {
                    if (allow401Retry) {
                        // Cached Play Services token was evicted; re-request fresh auth/consent once automatically
                        launchActionRef.value?.invoke(action, false)
                    }
                }
                DriveOperationResult.FAILED -> Unit
            }
        }
    }

    val currentExecuteWithToken by rememberUpdatedState(executeWithToken)

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val action = pendingAction ?: GooglePendingAction.LINK_ONLY
        val retryAllowed = pendingAllow401Retry
        val elapsedMs = (System.currentTimeMillis() - consentLaunchedAtMs).coerceAtLeast(0L)
        pendingAction = null
        pendingAllow401Retry = false
        val tokenResult = GoogleDriveBackupManager.extractAccessTokenFromConsentResult(
            context = context,
            resultCode = activityResult.resultCode,
            data = activityResult.data,
            elapsedMs = elapsedMs
        )
        tokenResult.onSuccess { token ->
            currentExecuteWithToken(action, token, retryAllowed)
        }
    }

    val startAuthAndExecute: (GooglePendingAction, Boolean) -> Unit = remember(context, consentLauncher) {
        { action: GooglePendingAction, allow401Retry: Boolean ->
            if (allow401Retry) {
                GoogleDriveBackupManager.clearActionMessage()
            }
            scope.launch {
                when (val outcome = GoogleDriveBackupManager.requestAuthorization(context)) {
                    is GoogleAuthStartOutcome.Authorized -> {
                        currentExecuteWithToken(action, outcome.accessToken, allow401Retry)
                    }
                    is GoogleAuthStartOutcome.NeedsConsent -> {
                        pendingAction = action
                        pendingAllow401Retry = allow401Retry
                        consentLaunchedAtMs = System.currentTimeMillis()
                        try {
                            val req = IntentSenderRequest.Builder(outcome.pendingIntent.intentSender).build()
                            consentLauncher.launch(req)
                        } catch (e: Exception) {
                            pendingAction = null
                            pendingAllow401Retry = false
                            GoogleDriveBackupManager.reportActionError(
                                "No se pudo abrir el selector de cuenta de Google (${e.localizedMessage ?: "error"})."
                            )
                        }
                    }
                    is GoogleAuthStartOutcome.Offline,
                    is GoogleAuthStartOutcome.Error -> Unit // Already published into GoogleDriveBackupManager.actionState
                }
            }
        }
    }
    launchActionRef.value = startAuthAndExecute

    return remember(startAuthAndExecute) {
        { action: GooglePendingAction ->
            startAuthAndExecute(action, true)
        }
    }
}

@Composable
internal fun SettingsCategoryHubRow(
    icon: ImageVector,
    iconAccent: Color,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    badgeTint: Color? = null,
    theme: PlayerThemeOption,
    customization: ThemeCustomization,
    onClick: () -> Unit
) {
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val isGameBoy = theme == PlayerThemeOption.GAME_BOY_8BIT
    val effectiveAccent = when {
        isMonochrome -> Color.White
        isGameBoy -> theme.primaryColor
        else -> iconAccent
    }
    val resolvedBadgeTint = when {
        isMonochrome -> Color.White
        isGameBoy -> theme.primaryColor
        badgeTint != null -> badgeTint
        else -> theme.primaryColor
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            effectiveAccent.copy(alpha = 0.26f),
                            effectiveAccent.copy(alpha = 0.10f)
                        )
                    )
                )
                .border(1.dp, effectiveAccent.copy(alpha = 0.36f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = effectiveAccent,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (!badgeText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = resolvedBadgeTint.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, resolvedBadgeTint.copy(alpha = 0.35f))
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = resolvedBadgeTint,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = theme.textColorSecondary.copy(alpha = 0.75f),
            modifier = Modifier.size(20.dp)
        )
    }
}

// =========================================================================
// SUB-SCREEN 1: PERFIL
// =========================================================================
@Composable
internal fun SettingsProfileSubScreen(
    currentTheme: PlayerThemeOption,
    customization: ThemeCustomization,
    cardBorderColor: Color,
    dividerColor: Color,
    onPrimaryColor: Color,
    isMonochrome: Boolean,
    isEnglishUi: Boolean,
    userNameInput: String,
    userAvatarInput: String,
    userAvatarUriInput: String?,
    avatarRenderRefreshKey: Int,
    googleAccountState: GoogleAccountState,
    googleActionState: GoogleBackupActionState,
    networkAvailability: WeatherNetworkAvailability,
    onUserNameChanged: (String) -> Unit,
    onPickPhotoOrGifClick: () -> Unit,
    onCropExistingClick: () -> Unit,
    onRemoveAvatarUriClick: () -> Unit,
    onSelectEmojiPreset: (String) -> Unit,
    onLinkGoogleClick: () -> Unit,
    onBackupToGoogleClick: () -> Unit,
    onRestoreFromGoogleClick: () -> Unit,
    onDeleteCloudBackupClick: () -> Unit,
    onUnlinkGoogleClick: () -> Unit
) {
    val context = LocalContext.current
    val isOnline = networkAvailability.isOnlineAndAllowed
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showUnlinkConfirmDialog by remember { mutableStateOf(false) }
    var showDeleteCloudConfirmDialog by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = customization.cardShape,
                color = currentTheme.cardContainerColor,
                border = BorderStroke(1.dp, cardBorderColor),
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    currentTheme.primaryColor.copy(alpha = 0.16f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    androidx.compose.runtime.key(avatarRenderRefreshKey) {
                        UserAvatarView(
                            avatarEmoji = userAvatarInput,
                            avatarUriString = userAvatarUriInput,
                            sizeDp = 96,
                            textSizeSp = 44,
                            colorFilter = if (isMonochrome) {
                                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                            } else null,
                            modifier = Modifier
                                .background(currentTheme.primaryColor.copy(alpha = 0.22f))
                                .border(2.5.dp, currentTheme.primaryColor, CircleShape)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = userNameInput.ifBlank { UserProfileManager.DEFAULT_NAME },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val avatarStatusSubtitle = when {
                            userAvatarUriInput.isNullOrEmpty() -> tr("Avatar emoji local", "Local emoji avatar")
                            userAvatarUriInput.endsWith(".gif", ignoreCase = true) -> tr("Avatar GIF animado", "Animated GIF avatar")
                            else -> tr("Foto de perfil guardada", "Saved profile photo")
                        }
                        Text(
                            text = avatarStatusSubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )
                    }

                    val achievementsState by com.example.rio_player.data.RioAchievementsManager.state.collectAsState()
                    val currentRpgLevel = remember(achievementsState.claimedBonusXp) {
                        com.example.rio_player.data.RioAchievementsManager.computeRpgProgress(achievementsState.claimedBonusXp).level
                    }
                    val stateStore = remember(context) { com.example.rio_player.data.PlaybackStateStore(context) }
                    val isTempAdminUnlocked = remember { stateStore.isTempAdminThemesUnlocked() }
                    val isCustomPhotoUnlocked = (currentRpgLevel >= 10) || isTempAdminUnlocked

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isCustomPhotoUnlocked) {
                                    onPickPhotoOrGifClick()
                                } else {
                                    android.widget.Toast.makeText(
                                        context,
                                        "🔒 Subir Foto o GIF de Perfil requiere Rio Nivel 10 ✨",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCustomPhotoUnlocked) currentTheme.primaryColor else currentTheme.surfaceColor.copy(alpha = 0.5f),
                                contentColor = if (isCustomPhotoUnlocked) onPrimaryColor else currentTheme.textColorSecondary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isCustomPhotoUnlocked) Icons.Default.Image else Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isCustomPhotoUnlocked) tr("Foto o GIF", "Photo or GIF") else tr("Foto o GIF (Nv.10 🔒)", "Photo or GIF (Lvl 10 🔒)"),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        }

                        if (!userAvatarUriInput.isNullOrEmpty()) {
                            OutlinedButton(
                                onClick = onCropExistingClick,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Crop,
                                    contentDescription = tr("Recortar", "Crop"),
                                    tint = currentTheme.primaryColor,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = onRemoveAvatarUriClick,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                border = BorderStroke(1.dp, currentTheme.textColorSecondary.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = tr("Quitar", "Remove"),
                                    color = currentTheme.textColorPrimary,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = customization.fontFamily
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionContainer(
                sectionLabel = tr("NOMBRE Y AVATARES", "NAME & AVATARS"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = userNameInput,
                        onValueChange = onUserNameChanged,
                        label = {
                            Text(
                                tr("Nombre de usuario", "Username"),
                                fontFamily = customization.fontFamily,
                                color = currentTheme.textColorSecondary
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        textStyle = TextStyle(
                            color = currentTheme.textColorPrimary,
                            fontFamily = customization.fontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = currentTheme.primaryColor,
                            unfocusedBorderColor = currentTheme.textColorSecondary.copy(alpha = 0.35f),
                            cursorColor = currentTheme.primaryColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = tr("Avatares rápidos", "Quick avatars"),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorSecondary
                    )

                    val achievementsState by com.example.rio_player.data.RioAchievementsManager.state.collectAsState()
                    val currentRpgLevel = remember(achievementsState.claimedBonusXp) {
                        com.example.rio_player.data.RioAchievementsManager.computeRpgProgress(achievementsState.claimedBonusXp).level
                    }
                    val stateStore = remember(context) { com.example.rio_player.data.PlaybackStateStore(context) }
                    val isTempAdminUnlocked = remember { stateStore.isTempAdminThemesUnlocked() }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(UserProfileManager.AVATAR_PRESETS) { avatar ->
                            val reqLevel = UserProfileManager.getRequiredLevelForAvatar(avatar)
                            val isUnlocked = (currentRpgLevel >= reqLevel) || isTempAdminUnlocked
                            val isSelected = (avatar == userAvatarInput) && userAvatarUriInput.isNullOrEmpty()

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> currentTheme.primaryColor
                                            !isUnlocked -> currentTheme.surfaceColor.copy(alpha = 0.35f)
                                            else -> currentTheme.surfaceColor.copy(alpha = 0.65f)
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) currentTheme.primaryColor else dividerColor,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        if (isUnlocked) {
                                            onSelectEmojiPreset(avatar)
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                "Avatar \"$avatar\" bloqueado. Alcanza el Rio Nivel $reqLevel para desbloquearlo ✨",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isMonochrome) {
                                        androidx.compose.foundation.Canvas(modifier = Modifier.size(48.dp)) {
                                            val densityVal = density
                                            val p = android.graphics.Paint()
                                            p.textSize = 22 * densityVal
                                            p.textAlign = android.graphics.Paint.Align.CENTER
                                            p.colorFilter = android.graphics.ColorMatrixColorFilter(
                                                android.graphics.ColorMatrix().apply { setSaturation(if (isUnlocked) 0f else 0f) }
                                            )
                                            p.alpha = if (isUnlocked) 255 else 110
                                            drawContext.canvas.nativeCanvas.drawText(
                                                avatar,
                                                size.width / 2f,
                                                size.height / 2f + (22 * densityVal / 3.5f),
                                                p
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = avatar,
                                            fontSize = 22.sp,
                                            modifier = Modifier.graphicsLayer { alpha = if (isUnlocked) 1f else 0.38f }
                                        )
                                    }

                                    if (!isUnlocked) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.78f),
                                            border = BorderStroke(1.dp, Color(0xFFFFD54F)),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .offset(x = 2.dp, y = 2.dp)
                                        ) {
                                            Text(
                                                text = "Nv.$reqLevel",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFFFFD54F),
                                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 3. Respaldo opcional en Google Drive privado (appDataFolder) ---
        item {
            SettingsSectionContainer(
                sectionLabel = tr("RESPALDO EN GOOGLE (OPCIONAL)", "GOOGLE BACKUP (OPTIONAL)"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = if (googleAccountState.isLinked) Icons.Default.CloudDone else Icons.Default.Cloud,
                            theme = currentTheme
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (googleAccountState.isLinked) {
                                    googleAccountState.displayName?.takeIf { it.isNotBlank() }
                                        ?: tr("Cuenta de Google vinculada", "Google account linked")
                                } else {
                                    tr("Guardar copia en Google Drive", "Back up to Google Drive")
                                },
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (googleAccountState.isLinked) {
                                    googleAccountState.email ?: tr("Sesión conectada", "Connected account")
                                } else {
                                    tr(
                                        "Opcional. Respalda perfil, avatar, playlists, estadísticas, EQ y ajustes.",
                                        "Optional. Back up profile, avatar, playlists, stats, EQ & settings."
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (googleAccountState.isLinked) {
                                currentTheme.primaryColor.copy(alpha = 0.18f)
                            } else {
                                currentTheme.surfaceColor.copy(alpha = 0.8f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (googleAccountState.isLinked) currentTheme.primaryColor.copy(alpha = 0.45f) else dividerColor
                            )
                        ) {
                            Text(
                                text = if (googleAccountState.isLinked) tr("ACTIVA", "LINKED") else tr("OPCIONAL", "OPTIONAL"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = if (googleAccountState.isLinked) currentTheme.primaryColor else currentTheme.textColorSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Privacy note explaining hidden appDataFolder scope
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = currentTheme.surfaceColor.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, dividerColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (googleAccountState.isLinked) {
                                    if (googleAccountState.hasRemoteBackup) {
                                        val timeLabel = GoogleDriveBackupManager.formatLocalTimestamp(
                                            googleAccountState.lastBackupEpochMs,
                                            isEnglishUi
                                        )
                                        val sizeLabel = if (googleAccountState.remoteBackupSizeBytes > 0L) {
                                            " • ${formatBackupSize(googleAccountState.remoteBackupSizeBytes)}"
                                        } else ""
                                        if (timeLabel.isNotBlank()) {
                                            tr("Última copia: $timeLabel$sizeLabel", "Last backup: $timeLabel$sizeLabel")
                                        } else {
                                            tr("Copia detectada en Google Drive$sizeLabel", "Cloud backup found on Google Drive$sizeLabel")
                                        }
                                    } else {
                                        tr("Aún no has guardado una copia en Google Drive.", "No backup saved in Google Drive yet.")
                                    }
                                } else {
                                    tr(
                                        "No es obligatorio iniciar sesión. Rio Player solo usa su carpeta privada oculta (appData) y no puede ver tus demás archivos de Drive.",
                                        "Sign-in is completely optional. Rio Player only uses its private hidden appData folder and cannot see your other Drive files."
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorPrimary.copy(alpha = 0.9f)
                            )
                        }
                    }

                    // Offline warning banner when offline or data-blocked
                    if (!isOnline) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMonochrome) Color.White.copy(alpha = 0.1f) else Color(0xFFFFB74D).copy(alpha = 0.14f),
                            border = BorderStroke(
                                1.dp,
                                if (isMonochrome) Color.White.copy(alpha = 0.3f) else Color(0xFFFFB74D).copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = if (isMonochrome) Color.White else Color(0xFFFFB74D),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = HeaderWeatherManager.getOfflineExplanation(context, networkAvailability, isEnglishUi),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = currentTheme.textColorPrimary
                                )
                            }
                        }
                    }

                    // Status feedback banner (Success / Error)
                    when (googleActionState) {
                        is GoogleBackupActionState.Success -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = currentTheme.primaryColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = currentTheme.primaryColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = googleActionState.message,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                        color = currentTheme.textColorPrimary
                                    )
                                }
                            }
                        }
                        is GoogleBackupActionState.Error -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isMonochrome) Color.White.copy(alpha = 0.12f) else Color(0xFFFF5252).copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isMonochrome) Color.White.copy(alpha = 0.35f) else Color(0xFFFF5252).copy(alpha = 0.45f)
                                )
                            ) {
                                Text(
                                    text = googleActionState.message,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = if (isMonochrome) Color.White else Color(0xFFFF8A80),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                        else -> Unit
                    }

                    // Action Buttons
                    if (!googleAccountState.isLinked) {
                        Button(
                            onClick = onLinkGoogleClick,
                            enabled = isOnline && !googleActionState.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = currentTheme.primaryColor,
                                contentColor = onPrimaryColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (googleActionState is GoogleBackupActionState.Linking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = onPrimaryColor
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tr("Conectando con Google...", "Connecting to Google..."),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    )
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Cloud,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tr("Vincular con Google", "Link Google account"),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    )
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onBackupToGoogleClick,
                                enabled = isOnline && !googleActionState.isBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = currentTheme.primaryColor,
                                    contentColor = onPrimaryColor
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (googleActionState is GoogleBackupActionState.BackingUp) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = onPrimaryColor
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("Guardando", "Saving"),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        maxLines = 1
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.CloudUpload,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("Guardar cambios", "Save changes"),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { showRestoreConfirmDialog = true },
                                enabled = isOnline && !googleActionState.isBusy,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.55f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (googleActionState is GoogleBackupActionState.Restoring) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = currentTheme.primaryColor
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("Cargando", "Loading"),
                                        color = currentTheme.primaryColor,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        maxLines = 1
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.CloudDownload,
                                        contentDescription = null,
                                        tint = currentTheme.primaryColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("Cargar cambios", "Load changes"),
                                        color = currentTheme.primaryColor,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Sync Control Mode Selector: Automático / Preguntar / Manual
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(currentTheme.surfaceColor.copy(alpha = 0.5f))
                                .border(1.dp, dividerColor, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = tr("Control de respaldo (abrir y cerrar)", "Sync control (open & close)"),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                            Text(
                                text = when (googleAccountState.syncControlMode) {
                                    GoogleSyncControlMode.AUTO -> tr(
                                        "Guarda automáticamente con conexión y te pregunta si hay una copia más reciente en Drive.",
                                        "Auto-saves when online and asks if a newer copy exists in Drive."
                                    )
                                    GoogleSyncControlMode.ASK -> tr(
                                        "Al entrar con conexión te pregunta si quieres Guardar cambios o Cargar cambios.",
                                        "Asks on launch when online whether to Save changes or Load changes."
                                    )
                                    GoogleSyncControlMode.MANUAL -> tr(
                                        "Sin respaldo automático: solo guarda o carga cuando tú lo presiones aquí.",
                                        "No automatic sync: only saves or loads when you tap above."
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(currentTheme.cardContainerColor.copy(alpha = 0.7f))
                                    .border(1.dp, dividerColor, RoundedCornerShape(10.dp))
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                val modeOptions = listOf(
                                    GoogleSyncControlMode.AUTO to tr("Auto", "Auto"),
                                    GoogleSyncControlMode.ASK to tr("Preguntar", "Ask"),
                                    GoogleSyncControlMode.MANUAL to tr("Manual", "Manual")
                                )
                                modeOptions.forEach { (mode, label) ->
                                    val selected = googleAccountState.syncControlMode == mode
                                    val segBg by animateColorAsState(
                                        targetValue = if (selected) currentTheme.primaryColor else Color.Transparent,
                                        animationSpec = tween(160),
                                        label = "syncModeSegBg"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(segBg)
                                            .clickable {
                                                GoogleDriveBackupManager.setSyncControlMode(context, mode)
                                            }
                                            .padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = if (selected) onPrimaryColor else currentTheme.textColorSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { showUnlinkConfirmDialog = true },
                                enabled = !googleActionState.isBusy,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LinkOff,
                                    contentDescription = null,
                                    tint = currentTheme.textColorSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = tr("Desvincular", "Unlink"),
                                    color = currentTheme.textColorSecondary,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily)
                                )
                            }

                            if (googleAccountState.hasRemoteBackup) {
                                TextButton(
                                    onClick = { showDeleteCloudConfirmDialog = true },
                                    enabled = isOnline && !googleActionState.isBusy,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = if (isMonochrome) Color.White.copy(alpha = 0.75f) else Color(0xFFFF8A80),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tr("Borrar copia", "Delete backup"),
                                        color = if (isMonochrome) Color.White.copy(alpha = 0.75f) else Color(0xFFFF8A80),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRestoreConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            containerColor = currentTheme.cardContainerColor,
            titleContentColor = currentTheme.textColorPrimary,
            textContentColor = currentTheme.textColorSecondary,
            title = {
                Text(
                    text = tr("¿Restaurar copia desde Google?", "Restore backup from Google?"),
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                )
            },
            text = {
                Text(
                    text = tr(
                        "Se restaurarán tu perfil, avatar, playlists, estadísticas de escucha, perfiles de ecualizador, tema y ajustes desde tu Google Drive.",
                        "Your profile, avatar, playlists, listening stats, equalizer profiles, theme, and settings will be restored from Google Drive."
                    ),
                    fontFamily = customization.fontFamily
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirmDialog = false
                        onRestoreFromGoogleClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = currentTheme.primaryColor,
                        contentColor = onPrimaryColor
                    )
                ) {
                    Text(tr("Restaurar", "Restore"), fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirmDialog = false }) {
                    Text(tr("Cancelar", "Cancel"), color = currentTheme.textColorSecondary, fontFamily = customization.fontFamily)
                }
            }
        )
    }

    if (showUnlinkConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showUnlinkConfirmDialog = false },
            containerColor = currentTheme.cardContainerColor,
            titleContentColor = currentTheme.textColorPrimary,
            textContentColor = currentTheme.textColorSecondary,
            title = {
                Text(
                    text = tr("¿Desvincular cuenta de Google?", "Unlink Google account?"),
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                )
            },
            text = {
                Text(
                    text = tr(
                        "Tu música, perfil y ajustes locales NO se borrarán. Puedes volver a vincular tu cuenta cuando quieras.",
                        "Your local music, profile, and settings will NOT be deleted. You can link your account again anytime."
                    ),
                    fontFamily = customization.fontFamily
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnlinkConfirmDialog = false
                        onUnlinkGoogleClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = currentTheme.primaryColor,
                        contentColor = onPrimaryColor
                    )
                ) {
                    Text(tr("Desvincular", "Unlink"), fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlinkConfirmDialog = false }) {
                    Text(tr("Cancelar", "Cancel"), color = currentTheme.textColorSecondary, fontFamily = customization.fontFamily)
                }
            }
        )
    }

    if (showDeleteCloudConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteCloudConfirmDialog = false },
            containerColor = currentTheme.cardContainerColor,
            titleContentColor = currentTheme.textColorPrimary,
            textContentColor = currentTheme.textColorSecondary,
            title = {
                Text(
                    text = tr("¿Eliminar copia en Google Drive?", "Delete Google Drive backup?"),
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                )
            },
            text = {
                Text(
                    text = tr(
                        "Se borrará únicamente la copia guardada en Google Drive. Tus datos en este teléfono permanecerán intactos.",
                        "Only the cloud copy in Google Drive will be deleted. Data on this phone will stay untouched."
                    ),
                    fontFamily = customization.fontFamily
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteCloudConfirmDialog = false
                        onDeleteCloudBackupClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMonochrome) Color.White else Color(0xFFE53935),
                        contentColor = if (isMonochrome) Color.Black else Color.White
                    )
                ) {
                    Text(tr("Eliminar", "Delete"), fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCloudConfirmDialog = false }) {
                    Text(tr("Cancelar", "Cancel"), color = currentTheme.textColorSecondary, fontFamily = customization.fontFamily)
                }
            }
        )
    }
}

// =========================================================================
// SUB-SCREEN 2: PERSONALIZACIÓN (Temas, Barra superior/Clima, Widgets)
// =========================================================================
@Composable
internal fun SettingsPersonalizationSubScreen(
    currentTheme: PlayerThemeOption,
    customization: ThemeCustomization,
    cardBorderColor: Color,
    dividerColor: Color,
    onPrimaryColor: Color,
    isMonochrome: Boolean,
    currentLanguage: ResolvedLanguage,
    weatherSettings: HeaderWeatherSettings,
    weatherState: WeatherLoadState,
    weatherNetworkAvailability: WeatherNetworkAvailability,
    networkUsageSettings: NetworkUsageSettings,
    activeNetworkTransport: ActiveNetworkTransport,
    onOpenThemesClick: () -> Unit
) {
    val context = LocalContext.current
    val weatherScope = rememberCoroutineScope()
    val isEnglishUi = currentLanguage == ResolvedLanguage.ENGLISH

    var regionSearchQuery by remember { mutableStateOf("") }
    var isSearchingRegion by remember { mutableStateOf(false) }
    var regionSearchResults by remember { mutableStateOf<List<WeatherRegion>>(emptyList()) }
    var regionSearchError by remember { mutableStateOf<String?>(null) }
    var hasSearchedRegions by remember { mutableStateOf(false) }
    var isEditingRegion by remember(weatherSettings.region) {
        mutableStateOf(weatherSettings.region == null)
    }

    val isNetworkLeftSelected = weatherSettings.leftDisplayMode == HeaderLeftDisplayMode.NETWORK_STATUS
    val headerNetworkBadgeState = remember(networkUsageSettings, activeNetworkTransport) {
        resolveHeaderNetworkBadgeState(networkUsageSettings, activeNetworkTransport)
    }
    val isWeatherSelected = weatherSettings.displayMode == HeaderDisplayMode.WEATHER
    val isWeatherOnline = weatherNetworkAvailability.isOnlineAndAllowed
    val achievementsState by com.example.rio_player.data.RioAchievementsManager.state.collectAsState()
    val rpgLevelProgress = remember(achievementsState.claimedBonusXp) {
        com.example.rio_player.data.RioAchievementsManager.computeRpgProgress(achievementsState.claimedBonusXp)
    }
    val isHeaderWeatherUnlocked = rpgLevelProgress.isHeaderWeatherUnlocked
    val isHeaderNetworkStatusUnlocked = rpgLevelProgress.isHeaderNetworkStatusUnlocked
    val effectiveWeatherSelected = isHeaderWeatherUnlocked && isWeatherSelected
    val effectiveNetworkLeftSelected = isHeaderNetworkStatusUnlocked && isNetworkLeftSelected
    val savedRegion = weatherSettings.region
    val activeSnapshot = (weatherState as? WeatherLoadState.Ready)?.snapshot

    val triggerRegionSearch: () -> Unit = {
        val trimmed = regionSearchQuery.trim()
        if (trimmed.length < 2) {
            regionSearchError = tr(
                currentLanguage,
                "Escribe al menos 2 letras para buscar tu ciudad o región.",
                "Enter at least 2 letters to search your city or region."
            )
            regionSearchResults = emptyList()
            hasSearchedRegions = false
        } else if (!weatherNetworkAvailability.isOnlineAndAllowed) {
            regionSearchError = HeaderWeatherManager.getOfflineExplanation(
                context,
                weatherNetworkAvailability,
                isEnglishUi
            )
            regionSearchResults = emptyList()
            hasSearchedRegions = false
        } else {
            weatherScope.launch {
                isSearchingRegion = true
                regionSearchError = null
                hasSearchedRegions = false
                when (val result = HeaderWeatherManager.searchRegions(context, trimmed)) {
                    is RegionSearchResult.Success -> {
                        regionSearchResults = result.regions
                        hasSearchedRegions = true
                        if (result.regions.isEmpty()) {
                            regionSearchError = tr(
                                currentLanguage,
                                "No se encontraron regiones para \"$trimmed\".",
                                "No regions found for \"$trimmed\"."
                            )
                        }
                    }
                    is RegionSearchResult.Offline -> {
                        regionSearchResults = emptyList()
                        regionSearchError = result.message
                    }
                    is RegionSearchResult.Error -> {
                        regionSearchResults = emptyList()
                        regionSearchError = result.message
                    }
                }
                isSearchingRegion = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // --- 1. Temas y Estilos ---
        item {
            SettingsSectionContainer(
                sectionLabel = tr("APARIENCIA", "APPEARANCE"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenThemesClick() }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(currentTheme.gradientColors))
                            .border(1.dp, currentTheme.primaryColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Temas y Estilos", "Themes & Styles"),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                        Text(
                            text = if (isMonochrome) tr("Activo: MichX Clásico", "Active: MichX Classic") else tr("Activo: ${currentTheme.title}", "Active: ${currentTheme.title}"),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = customization.fontFamily,
                                fontWeight = FontWeight.Medium
                            ),
                            color = currentTheme.primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = currentTheme.primaryColor.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Cambiar", "Change"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // --- 2. Barra superior y clima ---
        item {
            SettingsSectionContainer(
                sectionLabel = tr("BARRA SUPERIOR Y CLIMA", "HEADER BAR & WEATHER"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = when {
                                !isWeatherSelected -> Icons.Default.AccessTime
                                !isWeatherOnline -> Icons.Default.CloudOff
                                else -> Icons.Default.WbSunny
                            },
                            theme = currentTheme
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Mostrar en barra superior", "Header bar display"),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                            val headerIndicatorSubtitle = when {
                                !isWeatherSelected -> tr(
                                    "Mostrando la hora en vivo junto a la batería",
                                    "Showing live clock next to the battery"
                                )
                                !isWeatherOnline -> tr(
                                    "Sin conexión • El clima no funciona offline",
                                    "Offline • Weather does not work offline"
                                )
                                savedRegion == null -> tr(
                                    "Elige tu región para obtener la temperatura",
                                    "Select your region to fetch the temperature"
                                )
                                activeSnapshot != null -> "${savedRegion.shortLabel} • ${activeSnapshot.condition.getLabel(isEnglishUi)}"
                                weatherState is WeatherLoadState.Loading -> tr(
                                    "Consultando clima de ${savedRegion.name}...",
                                    "Fetching weather for ${savedRegion.name}..."
                                )
                                else -> savedRegion.displayLabel
                            }
                            Text(
                                text = headerIndicatorSubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = if (isWeatherSelected && !isWeatherOnline && !isMonochrome) {
                                    Color(0xFFFFB74D)
                                } else {
                                    currentTheme.textColorSecondary
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = currentTheme.primaryColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.45f))
                        ) {
                            val badgeLabel = when {
                                !isWeatherSelected -> tr("HORA", "CLOCK")
                                !isWeatherOnline -> tr("OFFLINE", "OFFLINE")
                                activeSnapshot != null -> formatTemperature(
                                    activeSnapshot.temperatureCelsius,
                                    weatherSettings.temperatureUnit
                                )
                                else -> tr("CLIMA", "WEATHER")
                            }
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    HeaderIndicatorPreviewStrip(
                        isNetworkLeftMode = effectiveNetworkLeftSelected,
                        networkBadgeState = headerNetworkBadgeState,
                        isEnglish = isEnglishUi,
                        isWeatherMode = isWeatherSelected,
                        isWeatherOnline = isWeatherOnline,
                        snapshot = activeSnapshot,
                        temperatureUnit = weatherSettings.temperatureUnit,
                        theme = currentTheme,
                        fontFamily = customization.fontFamily
                    )

                    // Left-Side Selector: Salida de audio vs Estado de red
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tr("Lado izquierdo", "Left side"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(currentTheme.surfaceColor.copy(alpha = 0.7f))
                                .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val audioLeftBg by animateColorAsState(
                                targetValue = if (!effectiveNetworkLeftSelected) currentTheme.primaryColor else Color.Transparent,
                                animationSpec = tween(180),
                                label = "headerLeftAudioBg"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(audioLeftBg)
                                    .clickable {
                                        HeaderWeatherManager.setLeftDisplayMode(context, HeaderLeftDisplayMode.AUDIO_OUTPUT)
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Headphones,
                                        contentDescription = null,
                                        tint = if (!effectiveNetworkLeftSelected) onPrimaryColor else currentTheme.textColorSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tr("Audio", "Audio"),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (!effectiveNetworkLeftSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = if (!effectiveNetworkLeftSelected) onPrimaryColor else currentTheme.textColorSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            val networkLeftBg by animateColorAsState(
                                targetValue = if (effectiveNetworkLeftSelected) currentTheme.primaryColor else Color.Transparent,
                                animationSpec = tween(180),
                                label = "headerLeftNetworkBg"
                            )
                            val networkLeftLabelColor = when {
                                !isHeaderNetworkStatusUnlocked -> currentTheme.textColorSecondary.copy(alpha = 0.52f)
                                effectiveNetworkLeftSelected -> onPrimaryColor
                                else -> currentTheme.textColorSecondary
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(networkLeftBg)
                                    .clickable {
                                        if (!isHeaderNetworkStatusUnlocked) {
                                            android.widget.Toast.makeText(
                                                context,
                                                if (isEnglishUi) {
                                                    "🔒 Reach Rio Level 18 in Levels & Achievements to unlock Network Status on the top bar"
                                                } else {
                                                    "🔒 Alcanza Rio Nivel 18 en Niveles y Logros para desbloquear el Estado de red en la barra superior"
                                                },
                                                android.widget.Toast.LENGTH_LONG
                                            ).show()
                                        } else {
                                            HeaderWeatherManager.setLeftDisplayMode(context, HeaderLeftDisplayMode.NETWORK_STATUS)
                                        }
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isHeaderNetworkStatusUnlocked) headerNetworkBadgeIcon(headerNetworkBadgeState) else Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = networkLeftLabelColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isHeaderNetworkStatusUnlocked) tr("Estado de red", "Network") else tr("Red (Nv. 18)", "Network (Lv. 18)"),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (effectiveNetworkLeftSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = networkLeftLabelColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (!isHeaderNetworkStatusUnlocked) {
                            Text(
                                text = tr(
                                    "🔒 Recompensa especial de Rio Nivel 18: desbloquea mostrar el Estado de red en el lado izquierdo de la barra superior.",
                                    "🔒 Rio Level 18 special reward: unlocks showing Network Status on the left side of the top bar."
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorSecondary
                            )
                        } else if (effectiveNetworkLeftSelected) {
                            Text(
                                text = tr(
                                    "Toca el indicador de red arriba para activar o desactivar rápido el modo sin conexión.",
                                    "Tap the network badge on the top bar to quickly toggle app offline mode."
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorSecondary
                            )
                        }
                    }

                    // Right-Side Selector: Hora vs Clima
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tr("Lado derecho", "Right side"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorSecondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(currentTheme.surfaceColor.copy(alpha = 0.7f))
                                .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val clockBg by animateColorAsState(
                                targetValue = if (!effectiveWeatherSelected) currentTheme.primaryColor else Color.Transparent,
                                animationSpec = tween(180),
                                label = "headerClockBg"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(clockBg)
                                    .clickable {
                                        HeaderWeatherManager.setDisplayMode(context, HeaderDisplayMode.CLOCK)
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = null,
                                        tint = if (!effectiveWeatherSelected) onPrimaryColor else currentTheme.textColorSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tr("Hora", "Clock"),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (!effectiveWeatherSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = if (!effectiveWeatherSelected) onPrimaryColor else currentTheme.textColorSecondary
                                    )
                                }
                            }

                            val weatherBg by animateColorAsState(
                                targetValue = if (effectiveWeatherSelected) {
                                    if (isWeatherOnline) currentTheme.primaryColor else currentTheme.textColorSecondary.copy(alpha = 0.25f)
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(180),
                                label = "headerWeatherBg"
                            )
                            val weatherLabelColor = when {
                                !isHeaderWeatherUnlocked -> currentTheme.textColorSecondary.copy(alpha = 0.52f)
                                effectiveWeatherSelected && isWeatherOnline -> onPrimaryColor
                                !isWeatherOnline -> currentTheme.textColorSecondary.copy(alpha = 0.55f)
                                else -> currentTheme.textColorSecondary
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(weatherBg)
                                    .clickable {
                                        if (!isHeaderWeatherUnlocked) {
                                            android.widget.Toast.makeText(
                                                context,
                                                if (isEnglishUi) {
                                                    "🔒 Reach Rio Level 13 in Levels & Achievements to unlock Header Weather"
                                                } else {
                                                    "🔒 Alcanza Rio Nivel 13 en Niveles y Logros para desbloquear el Clima en la barra superior"
                                                },
                                                android.widget.Toast.LENGTH_LONG
                                            ).show()
                                        } else if (!isWeatherOnline) {
                                            android.widget.Toast.makeText(
                                                context,
                                                HeaderWeatherManager.getOfflineExplanation(
                                                    context,
                                                    weatherNetworkAvailability,
                                                    isEnglishUi
                                                ),
                                                android.widget.Toast.LENGTH_LONG
                                            ).show()
                                        } else {
                                            HeaderWeatherManager.setDisplayMode(context, HeaderDisplayMode.WEATHER)
                                        }
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            !isHeaderWeatherUnlocked -> Icons.Default.Lock
                                            isWeatherOnline -> Icons.Default.WbSunny
                                            else -> Icons.Default.CloudOff
                                        },
                                        contentDescription = null,
                                        tint = weatherLabelColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isHeaderWeatherUnlocked) tr("Clima", "Weather") else tr("Clima (Nv. 13)", "Weather (Lv. 13)"),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (effectiveWeatherSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = weatherLabelColor
                                    )
                                }
                            }
                        }
                        if (!isHeaderWeatherUnlocked) {
                            Text(
                                text = tr(
                                    "🔒 Recompensa especial de Rio Nivel 13: desbloquea cambiar la hora por el clima en la barra superior.",
                                    "🔒 Rio Level 13 special reward: unlocks replacing the clock with live weather on the top bar."
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorSecondary
                            )
                        }
                    }

                    // Offline / Blocked Network Warning Banner
                    AnimatedVisibility(
                        visible = !isWeatherOnline,
                        enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMonochrome) Color.White.copy(alpha = 0.1f) else Color(0xFFFFB74D).copy(alpha = 0.14f),
                            border = BorderStroke(
                                1.dp,
                                if (isMonochrome) Color.White.copy(alpha = 0.3f) else Color(0xFFFFB74D).copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = if (isMonochrome) Color.White else Color(0xFFFFB74D),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = HeaderWeatherManager.getOfflineExplanation(
                                        context,
                                        weatherNetworkAvailability,
                                        isEnglishUi
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = currentTheme.textColorPrimary
                                )
                            }
                        }
                    }
                }

                // Weather Unit + Region Picker
                AnimatedVisibility(
                    visible = isWeatherSelected,
                    enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Unidad de temperatura", "Temperature unit"),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorPrimary
                                )
                                Text(
                                    text = tr("Grados Celsius o Fahrenheit", "Celsius or Fahrenheit degrees"),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = currentTheme.textColorSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(currentTheme.surfaceColor.copy(alpha = 0.7f))
                                    .border(1.dp, dividerColor, RoundedCornerShape(10.dp))
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                TemperatureUnit.entries.forEach { unit ->
                                    val selected = weatherSettings.temperatureUnit == unit
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) currentTheme.primaryColor else Color.Transparent)
                                            .clickable { HeaderWeatherManager.setTemperatureUnit(context, unit) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = unit.symbol,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = if (selected) onPrimaryColor else currentTheme.textColorSecondary
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = currentTheme.primaryColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = tr("Región para el clima", "Weather region"),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )
                                }

                                if (savedRegion != null) {
                                    TextButton(
                                        onClick = {
                                            isEditingRegion = !isEditingRegion
                                            if (!isEditingRegion) {
                                                regionSearchError = null
                                                regionSearchResults = emptyList()
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = if (isEditingRegion) tr("Cancelar", "Cancel") else tr("Cambiar", "Change"),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.primaryColor
                                        )
                                    }
                                }
                            }

                            if (savedRegion != null) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = currentTheme.surfaceColor.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.3f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(currentTheme.primaryColor.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            when {
                                                !isWeatherOnline -> Icon(
                                                    imageVector = Icons.Default.CloudOff,
                                                    contentDescription = null,
                                                    tint = currentTheme.textColorSecondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                activeSnapshot != null -> WeatherConditionIcon(
                                                    condition = activeSnapshot.condition,
                                                    theme = currentTheme,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                weatherState is WeatherLoadState.Loading -> CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = currentTheme.primaryColor
                                                )
                                                else -> Icon(
                                                    imageVector = Icons.Default.LocationOn,
                                                    contentDescription = null,
                                                    tint = currentTheme.primaryColor,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = savedRegion.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val regionDetail = when {
                                                !isWeatherOnline -> tr("Sin conexión", "Offline")
                                                activeSnapshot != null -> "${formatTemperature(activeSnapshot.temperatureCelsius, weatherSettings.temperatureUnit)} • ${activeSnapshot.condition.getLabel(isEnglishUi)}"
                                                weatherState is WeatherLoadState.Loading -> tr("Actualizando...", "Updating...")
                                                weatherState is WeatherLoadState.Error -> weatherState.message
                                                else -> savedRegion.subtitleLabel.ifBlank { savedRegion.displayLabel }
                                            }
                                            Text(
                                                text = if (savedRegion.subtitleLabel.isNotBlank() && activeSnapshot != null) {
                                                    "$regionDetail • ${savedRegion.subtitleLabel}"
                                                } else {
                                                    regionDetail
                                                },
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                weatherScope.launch {
                                                    HeaderWeatherManager.refreshWeatherIfNeeded(context, force = true)
                                                }
                                            },
                                            enabled = isWeatherOnline && weatherState !is WeatherLoadState.Loading
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = tr("Actualizar clima", "Refresh weather"),
                                                tint = if (isWeatherOnline) currentTheme.primaryColor else currentTheme.textColorSecondary.copy(alpha = 0.45f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (isEditingRegion || savedRegion == null) {
                                OutlinedTextField(
                                    value = regionSearchQuery,
                                    onValueChange = {
                                        regionSearchQuery = it
                                        regionSearchError = null
                                    },
                                    enabled = isWeatherOnline && !isSearchingRegion,
                                    label = {
                                        Text(
                                            text = tr(
                                                "Ciudad o región (ej. Monterrey, Madrid)",
                                                "City or region (e.g. Mexico City, London)"
                                            ),
                                            fontFamily = customization.fontFamily,
                                            color = currentTheme.textColorSecondary
                                        )
                                    },
                                    trailingIcon = {
                                        if (regionSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = {
                                                regionSearchQuery = ""
                                                regionSearchResults = emptyList()
                                                regionSearchError = null
                                                hasSearchedRegions = false
                                            }) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = tr("Limpiar", "Clear"),
                                                    tint = currentTheme.textColorSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { triggerRegionSearch() }),
                                    shape = RoundedCornerShape(12.dp),
                                    textStyle = TextStyle(
                                        color = currentTheme.textColorPrimary,
                                        fontFamily = customization.fontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = currentTheme.primaryColor,
                                        unfocusedBorderColor = currentTheme.textColorSecondary.copy(alpha = 0.35f),
                                        cursorColor = currentTheme.primaryColor
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = triggerRegionSearch,
                                    enabled = isWeatherOnline && !isSearchingRegion && regionSearchQuery.trim().length >= 2,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = currentTheme.primaryColor,
                                        contentColor = onPrimaryColor
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isSearchingRegion) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = onPrimaryColor
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = tr("Buscando regiones...", "Searching regions..."),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            )
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = tr("Buscar región", "Search region"),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            )
                                        )
                                    }
                                }

                                if (!regionSearchError.isNullOrBlank()) {
                                    Text(
                                        text = regionSearchError!!,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                        color = if (isMonochrome) Color.White.copy(alpha = 0.8f) else Color(0xFFFF8A80)
                                    )
                                }

                                if (hasSearchedRegions && regionSearchResults.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(currentTheme.surfaceColor.copy(alpha = 0.55f))
                                            .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        regionSearchResults.forEachIndexed { idx, candidate ->
                                            val isCurrent = savedRegion?.isSameCoordinates(candidate) == true
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        HeaderWeatherManager.setRegion(context, candidate)
                                                        regionSearchQuery = ""
                                                        regionSearchResults = emptyList()
                                                        regionSearchError = null
                                                        hasSearchedRegions = false
                                                        isEditingRegion = false
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.LocationOn,
                                                    contentDescription = null,
                                                    tint = if (isCurrent) currentTheme.primaryColor else currentTheme.textColorSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = candidate.name,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = customization.fontFamily
                                                        ),
                                                        color = if (isCurrent) currentTheme.primaryColor else currentTheme.textColorPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (candidate.subtitleLabel.isNotBlank()) {
                                                        Text(
                                                            text = candidate.subtitleLabel,
                                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                            color = currentTheme.textColorSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                if (isCurrent) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = currentTheme.primaryColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            if (idx < regionSearchResults.lastIndex) {
                                                HorizontalDivider(color = dividerColor)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 3. Widgets de pantalla principal ---
        item {
            SettingsSectionContainer(
                sectionLabel = tr("WIDGETS DE INICIO", "HOME SCREEN WIDGETS"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val pinned = RioPlayerWidgetProvider.requestPinWidget(context)
                            if (!pinned) {
                                android.widget.Toast.makeText(
                                    context,
                                    tr(
                                        currentLanguage,
                                        "Mantén pulsada la pantalla de inicio > Widgets > Rio Player",
                                        "Long-press your home screen > Widgets > Rio Player"
                                    ),
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(icon = Icons.Default.Widgets, theme = currentTheme)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Widget de pantalla principal", "Home screen widget"),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                        Text(
                            text = tr(
                                "Se adapta automáticamente al tema activo",
                                "Automatically matches your active theme"
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = currentTheme.primaryColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = tr("Agregar", "Add"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.primaryColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val pinned = RioPlaylistWidgetProvider.requestPinWidget(context)
                            if (!pinned) {
                                android.widget.Toast.makeText(
                                    context,
                                    tr(
                                        currentLanguage,
                                        "Mantén pulsada la pantalla de inicio > Widgets > Rio Player • Cola actual",
                                        "Long-press your home screen > Widgets > Rio Player • Queue"
                                    ),
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(icon = Icons.AutoMirrored.Filled.QueueMusic, theme = currentTheme)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Widget de lista actual", "Current queue widget"),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                        Text(
                            text = tr(
                                "Muestra y reproduce canciones de tu cola actual",
                                "View and play tracks from your current queue"
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = currentTheme.primaryColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = tr("Agregar", "Add"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.primaryColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// SUB-SCREEN 3: REPRODUCCIÓN Y AUDIO
// =========================================================================
@Composable
internal fun SettingsPlaybackSubScreen(
    currentTheme: PlayerThemeOption,
    customization: ThemeCustomization,
    cardBorderColor: Color,
    dividerColor: Color,
    onPrimaryColor: Color,
    switchColors: SwitchColors,
    currentSeekStep: Int,
    currentNotificationControlMode: String,
    highQualityAudio: Boolean,
    onSeekStepSelected: (Int) -> Unit,
    onNotificationControlModeSelected: (String) -> Unit,
    onHighQualityAudioChanged: (Boolean) -> Unit
) {
    val perfState = LocalPerformanceOptimization.current
    val perfController = LocalPerformanceController.current
    val perfSettings = perfState.settings

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SettingsSectionContainer(
                sectionLabel = tr("CONTROLES Y SALTO", "CONTROLS & SEEK"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(icon = Icons.Default.FastForward, theme = currentTheme)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Salto rápido", "Quick seek"),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                            Text(
                                text = tr("Aplica en el reproductor y la barra de estado", "Applies to player and notification controls"),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = currentTheme.primaryColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${currentSeekStep}s",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(currentTheme.surfaceColor.copy(alpha = 0.7f))
                            .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(5, 10, 15, 30).forEach { seconds ->
                            val isSelected = currentSeekStep == seconds
                            val bgColor by animateColorAsState(
                                targetValue = if (isSelected) currentTheme.primaryColor else Color.Transparent,
                                animationSpec = tween(180),
                                label = "seekSegmentBg"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bgColor)
                                    .clickable { onSeekStepSelected(seconds) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${seconds}s",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = if (isSelected) onPrimaryColor else currentTheme.textColorSecondary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconBadge(icon = Icons.Default.Tune, theme = currentTheme)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Vista del reproductor", "Player controls view"),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                            Text(
                                text = tr("Elige entre todos los controles o el estilo clásico", "Choose between full controls or classic style"),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary
                            )
                        }
                    }

                    NotificationControlsPreviewStrip(
                        isSeekMode = currentNotificationControlMode != PlaybackStateStore.NOTIFICATION_MODE_MODES,
                        seekStepSeconds = currentSeekStep,
                        theme = currentTheme,
                        fontFamily = customization.fontFamily,
                        onPrimaryColor = onPrimaryColor
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NotificationModeOptionCard(
                            title = tr("Completo (±${currentSeekStep}s)", "Full (±${currentSeekStep}s)"),
                            subtitle = tr("Todos los modos", "All modes"),
                            firstIcon = Icons.Default.FastRewind,
                            secondIcon = Icons.Default.FastForward,
                            isSelected = currentNotificationControlMode != PlaybackStateStore.NOTIFICATION_MODE_MODES,
                            theme = currentTheme,
                            fontFamily = customization.fontFamily,
                            onPrimaryColor = onPrimaryColor,
                            modifier = Modifier.weight(1f),
                            onClick = { onNotificationControlModeSelected(PlaybackStateStore.NOTIFICATION_MODE_SEEK) }
                        )

                        NotificationModeOptionCard(
                            title = tr("Clásico", "Classic"),
                            subtitle = tr("Aleatorio / Repetir", "Shuffle / Repeat"),
                            firstIcon = Icons.Default.Shuffle,
                            secondIcon = Icons.Default.Repeat,
                            isSelected = currentNotificationControlMode == PlaybackStateStore.NOTIFICATION_MODE_MODES,
                            theme = currentTheme,
                            fontFamily = customization.fontFamily,
                            onPrimaryColor = onPrimaryColor,
                            modifier = Modifier.weight(1f),
                            onClick = { onNotificationControlModeSelected(PlaybackStateStore.NOTIFICATION_MODE_MODES) }
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionContainer(
                sectionLabel = tr("AUDIO Y DISCO", "AUDIO & DISC"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                SettingsToggleRow(
                    icon = Icons.Default.GraphicEq,
                    title = tr("Audio de Alta Fidelidad", "High-Fidelity Audio"),
                    subtitle = tr("Procesamiento y salida HD a 320 kbps", "HD processing and 320 kbps output"),
                    checked = highQualityAudio,
                    onCheckedChange = onHighQualityAudioChanged,
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                SettingsToggleRow(
                    icon = Icons.Default.Album,
                    title = tr("Animación de vinilo giratorio", "Spinning vinyl animation"),
                    subtitle = tr("Efecto de rotación del disco al reproducir", "Record rotation effect during playback"),
                    checked = perfSettings.animationsEnabled && perfSettings.vinylRotationEnabled,
                    onCheckedChange = { enabled ->
                        perfController.updateSettings { current ->
                            if (enabled && !current.animationsEnabled) {
                                current.copy(animationsEnabled = true, vinylRotationEnabled = true)
                            } else {
                                current.copy(vinylRotationEnabled = enabled)
                            }
                        }
                    },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )
            }
        }

        // Configurable Shake Gesture Section (Agitar el teléfono)
        item {
            val shakeContext = LocalContext.current
            val shakeSettings by ShakeGestureManager.settings.collectAsState()
            LaunchedEffect(shakeContext) {
                ShakeGestureManager.ensureLoaded(shakeContext)
            }

            SettingsSectionContainer(
                sectionLabel = tr("GESTO AL AGITAR (SHAKE)", "SHAKE GESTURE"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                SettingsToggleRow(
                    icon = Icons.Default.Vibration,
                    title = tr("Activar gesto al agitar", "Enable shake gesture"),
                    subtitle = if (shakeSettings.enabled) {
                        "Acción: ${shakeSettings.action.titleEs} • Sensibilidad ${shakeSettings.sensitivity.labelEs}"
                    } else {
                        "Agita tu teléfono para cambiar canción o ejecutar una acción rápida"
                    },
                    checked = shakeSettings.enabled,
                    onCheckedChange = { enabled ->
                        ShakeGestureManager.updateSettings(shakeContext) { it.copy(enabled = enabled) }
                    },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )

                AnimatedVisibility(
                    visible = shakeSettings.enabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(color = dividerColor)

                        Text(
                            text = "¿Qué hacer al agitar el teléfono?",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShakeAction.entries.forEach { option ->
                                val isSelected = shakeSettings.action == option
                                Surface(
                                    onClick = {
                                        ShakeGestureManager.updateSettings(shakeContext) { it.copy(action = option) }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) currentTheme.primaryColor.copy(alpha = 0.2f) else currentTheme.surfaceColor.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) currentTheme.primaryColor else dividerColor
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = option.titleEs,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (isSelected) currentTheme.primaryColor else currentTheme.textColorPrimary
                                            )
                                            Text(
                                                text = option.descriptionEs,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Sensibilidad del acelerómetro",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShakeSensitivity.entries.forEach { sens ->
                                val isChosen = shakeSettings.sensitivity == sens
                                Surface(
                                    onClick = {
                                        ShakeGestureManager.updateSettings(shakeContext) { it.copy(sensitivity = sens) }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isChosen) currentTheme.primaryColor else currentTheme.surfaceColor.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isChosen) currentTheme.primaryColor else dividerColor
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = sens.labelEs,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = if (isChosen) onPrimaryColor else currentTheme.textColorPrimary,
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SUB-SCREEN 4: RENDIMIENTO Y FLUIDEZ
// =========================================================================
@Composable
internal fun SettingsPerformanceSubScreen(
    currentTheme: PlayerThemeOption,
    customization: ThemeCustomization,
    cardBorderColor: Color,
    dividerColor: Color,
    onPrimaryColor: Color,
    switchColors: SwitchColors
) {
    val context = LocalContext.current
    val perfState = LocalPerformanceOptimization.current
    val perfController = LocalPerformanceController.current
    val perfSettings = perfState.settings
    val stateStore = remember(context) { PlaybackStateStore(context) }
    val achievementsState by com.example.rio_player.data.RioAchievementsManager.state.collectAsState()
    LaunchedEffect(context) {
        com.example.rio_player.data.RioAchievementsManager.ensureLoaded(context)
        stateStore.hasClaimedLevel3FpsReward()
    }
    val currentRpgLevel = remember(achievementsState.claimedBonusXp) {
        com.example.rio_player.data.RioAchievementsManager.computeRpgProgress(achievementsState.claimedBonusXp).level
    }
    val liveLevel3FpsClaimed by PlaybackStateStore.level3FpsRewardClaimedFlow.collectAsState()
    val isTempAdminUnlocked = remember(context) { stateStore.isTempAdminThemesUnlocked() }
    val isFpsCounterUnlocked = liveLevel3FpsClaimed || stateStore.hasClaimedLevel3FpsReward() || isTempAdminUnlocked
    val lockedFpsToastMsg = if (currentRpgLevel >= com.example.rio_player.data.RioAchievementsManager.SPECIAL_LEVEL_3_MILESTONE) {
        tr(
            "🎁 Ya eres Rio Nivel $currentRpgLevel: reclama el Contador de FPS en Niveles y Logros > Niveles",
            "🎁 Claim your FPS Counter reward in Levels & Achievements > Levels"
        )
    } else {
        tr(
            "🔒 Alcanza Rio Nivel 3 y reclama la recompensa en Niveles y Logros para desbloquear el Contador de FPS",
            "🔒 Reach Rio Level 3 and claim the reward in Levels & Achievements to unlock the FPS counter"
        )
    }
    val maxDisplayHz = remember(context) { detectMaxDisplayRefreshRateHz(context) }
    val fpsChoices = remember {
        listOf(
            PerformanceOptimizationManager.FPS_LIMIT_AUTO,
            PerformanceOptimizationManager.FPS_LIMIT_30,
            PerformanceOptimizationManager.FPS_LIMIT_60,
            PerformanceOptimizationManager.FPS_LIMIT_120
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SettingsSectionContainer(
                sectionLabel = tr("MODO DE RENDIMIENTO", "PERFORMANCE MODE"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (perfSettings.isOptimizedMode) currentTheme.primaryColor.copy(alpha = 0.12f)
                            else Color.Transparent
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = if (perfSettings.isOptimizedMode) Icons.Default.Bolt else Icons.Default.Speed,
                        theme = currentTheme
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (perfSettings.isOptimizedMode) {
                                tr("Modo optimizado activo", "Optimized mode active")
                            } else {
                                tr("Efectos visuales activos", "Visual effects active")
                            },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                        Text(
                            text = if (perfSettings.isOptimizedMode) {
                                tr(
                                    "Animaciones reducidas para ahorrar batería y RAM. La música nunca se detiene.",
                                    "Animations reduced to save battery and RAM. Music never stops."
                                )
                            } else {
                                tr(
                                    "Si la app se traba o consume mucho, pausará las animaciones y te avisará.",
                                    "If the app lags or uses heavy resources, it will pause animations and alert you."
                                )
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (perfSettings.isOptimizedMode) {
                        Button(
                            onClick = { perfController.restoreAllAnimations() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = currentTheme.primaryColor,
                                contentColor = onPrimaryColor
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Reactivar todas las animaciones", "Re-enable all animations"),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = { perfController.confirmOptimizeAndDisableAnimations() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Activar modo ultra-fluido (frío)", "Enable ultra-smooth cool mode"),
                                color = currentTheme.primaryColor,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionContainer(
                sectionLabel = tr("ANIMACIONES Y EFECTOS", "ANIMATIONS & EFFECTS"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                SettingsToggleRow(
                    icon = Icons.Default.AutoAwesome,
                    title = tr("Animaciones de la app", "App animations"),
                    subtitle = tr(
                        "Interruptor general para activar o desactivar todas las animaciones",
                        "Master toggle to enable or disable all animations"
                    ),
                    checked = perfSettings.animationsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) perfController.restoreAllAnimations()
                        else perfController.updateSettings { it.copy(animationsEnabled = false) }
                    },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                SettingsToggleRow(
                    icon = Icons.Default.Palette,
                    title = tr("Fondos animados y nieve", "Animated backgrounds & snow"),
                    subtitle = tr(
                        "Efectos neón, partículas de temas y nieve estacional",
                        "Neon effects, theme particles, and seasonal snowfall"
                    ),
                    checked = perfSettings.animationsEnabled && perfSettings.backgroundEffectsEnabled,
                    onCheckedChange = { enabled ->
                        perfController.updateSettings { current ->
                            if (enabled && !current.animationsEnabled) {
                                current.copy(animationsEnabled = true, backgroundEffectsEnabled = true)
                            } else {
                                current.copy(backgroundEffectsEnabled = enabled)
                            }
                        }
                    },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                SettingsToggleRow(
                    icon = Icons.Default.GraphicEq,
                    title = tr("Visualizador de audio en vivo", "Live audio visualizer"),
                    subtitle = tr(
                        "Barras de espectro a 60fps y halos al ritmo de la música",
                        "60fps spectrum bars and beat-reactive halos"
                    ),
                    checked = perfSettings.animationsEnabled && perfSettings.visualizerEnabled,
                    onCheckedChange = { enabled ->
                        perfController.updateSettings { current ->
                            if (enabled && !current.animationsEnabled) {
                                current.copy(animationsEnabled = true, visualizerEnabled = true)
                            } else {
                                current.copy(visualizerEnabled = enabled)
                            }
                        }
                    },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                SettingsToggleRow(
                    icon = Icons.Default.Gif,
                    title = tr("GIFs animados", "Animated GIFs"),
                    subtitle = tr(
                        "Si se desactiva, los avatares y portadas GIF quedan fijos",
                        "When off, GIF avatars and covers stay on a static frame"
                    ),
                    checked = perfSettings.animationsEnabled && perfSettings.gifAnimationsEnabled,
                    onCheckedChange = { enabled ->
                        perfController.updateSettings { current ->
                            if (enabled && !current.animationsEnabled) {
                                current.copy(animationsEnabled = true, gifAnimationsEnabled = true)
                            } else {
                                current.copy(gifAnimationsEnabled = enabled)
                            }
                        }
                    },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )
            }
        }

        item {
            SettingsSectionContainer(
                sectionLabel = tr("PROTECCIÓN Y FPS", "PROTECTION & FPS"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                SettingsToggleRow(
                    icon = Icons.Default.Shield,
                    title = tr("Avisos de trabas, consumo y calentamiento", "Lag, usage & overheating alerts"),
                    subtitle = tr(
                        "Avisa al detectar lag o sobrecalentamiento (reactívalo aquí si marcaste «No recordar»)",
                        "Alerts on lag or overheating (re-enable here if you selected \"Don't remind me\")"
                    ),
                    checked = perfSettings.autoLagProtectionEnabled,
                    onCheckedChange = { enabled ->
                        perfController.updateSettings { it.copy(autoLagProtectionEnabled = enabled) }
                    },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                SettingsToggleRow(
                    icon = Icons.Default.Bolt,
                    title = tr("Protección térmica anti-calentamiento", "Automatic thermal protection"),
                    subtitle = if (perfState.isThermalThrottling) {
                        tr(
                            "Enfriamiento activo ahora • Efectos reducidos automáticamente",
                            "Cooling active now • Effects automatically reduced"
                        )
                    } else {
                        tr(
                            "Reduce efectos visuales automáticamente si el móvil se calienta",
                            "Automatically eases visual effects if the phone warms up"
                        )
                    },
                    checked = perfSettings.thermalProtectionEnabled,
                    onCheckedChange = { enabled ->
                        perfController.updateSettings { it.copy(thermalProtectionEnabled = enabled) }
                    },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                SettingsToggleRow(
                    icon = Icons.Default.Speed,
                    title = if (isFpsCounterUnlocked) {
                        tr("Mostrar contador de FPS", "Show FPS counter")
                    } else {
                        tr("Mostrar contador de FPS (Nv. 3)", "Show FPS counter (Lv. 3)")
                    },
                    subtitle = when {
                        isFpsCounterUnlocked -> tr(
                            "Muestra los FPS en vivo en la esquina superior derecha",
                            "Shows live FPS in the top-right corner"
                        )
                        currentRpgLevel >= com.example.rio_player.data.RioAchievementsManager.SPECIAL_LEVEL_3_MILESTONE -> tr(
                            "🎁 Ya eres Rio Nivel $currentRpgLevel • Reclámalo en Niveles y Logros > Niveles",
                            "🎁 You reached Rio Level $currentRpgLevel • Claim it in Levels & Achievements"
                        )
                        else -> tr(
                            "🔒 Recompensa de Rio Nivel 3 • Sube a Nivel 3 y reclámala en Niveles y Logros",
                            "🔒 Rio Level 3 reward • Reach Level 3 and claim it in Levels & Achievements"
                        )
                    },
                    checked = isFpsCounterUnlocked && perfSettings.showFpsCounterEnabled,
                    onCheckedChange = { enabled ->
                        if (!isFpsCounterUnlocked) {
                            android.widget.Toast.makeText(context, lockedFpsToastMsg, android.widget.Toast.LENGTH_LONG).show()
                        } else {
                            perfController.updateSettings { it.copy(showFpsCounterEnabled = enabled) }
                        }
                    },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(icon = Icons.Default.Speed, theme = currentTheme)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Tasa de FPS objetivo", "Target FPS rate"),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                            Text(
                                text = when (perfSettings.targetFpsLimit) {
                                    PerformanceOptimizationManager.FPS_LIMIT_30 -> tr(
                                        "Modo ahorro 30 FPS • Pantalla hasta $maxDisplayHz Hz",
                                        "30 FPS battery saver • Display up to $maxDisplayHz Hz"
                                    )
                                    PerformanceOptimizationManager.FPS_LIMIT_60 -> tr(
                                        "Estándar 60 FPS • Pantalla hasta $maxDisplayHz Hz",
                                        "Standard 60 FPS • Display up to $maxDisplayHz Hz"
                                    )
                                    PerformanceOptimizationManager.FPS_LIMIT_120 -> if (maxDisplayHz >= 90) {
                                        tr("Máxima fluidez hasta $maxDisplayHz Hz", "Maximum smoothness up to $maxDisplayHz Hz")
                                    } else {
                                        tr("Tu pantalla soporta hasta $maxDisplayHz Hz", "Your display supports up to $maxDisplayHz Hz")
                                    }
                                    else -> tr(
                                        "Automático del sistema • Pantalla hasta $maxDisplayHz Hz",
                                        "System automatic • Display up to $maxDisplayHz Hz"
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        fpsChoices.forEach { choice ->
                            val isSelected = perfSettings.targetFpsLimit == choice
                            val label = when (choice) {
                                PerformanceOptimizationManager.FPS_LIMIT_AUTO -> tr("Auto", "Auto")
                                PerformanceOptimizationManager.FPS_LIMIT_30 -> "30 FPS"
                                PerformanceOptimizationManager.FPS_LIMIT_60 -> "60 FPS"
                                else -> "120 FPS"
                            }
                            Surface(
                                onClick = {
                                    perfController.updateSettings { it.copy(targetFpsLimit = choice) }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) currentTheme.primaryColor else currentTheme.surfaceColor.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.25.dp else 1.dp,
                                    color = if (isSelected) currentTheme.primaryColor else dividerColor
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = if (isSelected) onPrimaryColor else currentTheme.textColorPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SUB-SCREEN 5: GENERAL Y BIBLIOTECA (Idioma + Escaneo + Carpetas ocultas)
// =========================================================================
@Composable
internal fun SettingsGeneralLibrarySubScreen(
    currentTheme: PlayerThemeOption,
    customization: ThemeCustomization,
    cardBorderColor: Color,
    dividerColor: Color,
    onPrimaryColor: Color,
    isMonochrome: Boolean,
    switchColors: SwitchColors,
    selectedLanguageOption: AppLanguageOption,
    systemLanguageLabel: String,
    onLanguageOptionChanged: (AppLanguageOption) -> Unit,
    autoScanOnStart: Boolean,
    onAutoScanChanged: (Boolean) -> Unit,
    availableFolders: List<MusicFolder>,
    blockedFoldersSet: Set<String>,
    blockedCount: Int,
    onBlockedFoldersChanged: (Set<String>) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // --- 1. Idioma ---
        item {
            SettingsSectionContainer(
                sectionLabel = tr("IDIOMA", "LANGUAGE"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(icon = Icons.Default.Language, theme = currentTheme)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Idioma de la aplicación", "App language"),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                            val languageSubtitle = when (selectedLanguageOption) {
                                AppLanguageOption.SYSTEM -> tr(
                                    "Idioma del sistema ($systemLanguageLabel)",
                                    "System language ($systemLanguageLabel)"
                                )
                                AppLanguageOption.SPANISH -> tr("Español seleccionado manualmente", "Spanish selected manually")
                                AppLanguageOption.ENGLISH -> tr("Inglés seleccionado manualmente", "English selected manually")
                            }
                            Text(
                                text = languageSubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = currentTheme.primaryColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.45f))
                        ) {
                            val badgeText = when (selectedLanguageOption) {
                                AppLanguageOption.SYSTEM -> "AUTO"
                                AppLanguageOption.SPANISH -> "ES"
                                AppLanguageOption.ENGLISH -> "EN"
                            }
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(currentTheme.surfaceColor.copy(alpha = 0.7f))
                            .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val options = listOf(
                            AppLanguageOption.SYSTEM to tr("Sistema", "System"),
                            AppLanguageOption.SPANISH to "Español",
                            AppLanguageOption.ENGLISH to "English"
                        )
                        options.forEach { (option, label) ->
                            val isSelected = selectedLanguageOption == option
                            val bgColor by animateColorAsState(
                                targetValue = if (isSelected) currentTheme.primaryColor else Color.Transparent,
                                animationSpec = tween(180),
                                label = "languageSegmentBg"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bgColor)
                                    .clickable { onLanguageOptionChanged(option) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = if (isSelected) onPrimaryColor else currentTheme.textColorSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- 2. Biblioteca y Carpetas ---
        item {
            SettingsSectionContainer(
                sectionLabel = tr("BIBLIOTECA Y CARPETAS", "LIBRARY & FOLDERS"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                SettingsToggleRow(
                    icon = Icons.Default.LibraryMusic,
                    title = tr("Escaneo automático al iniciar", "Auto-scan on startup"),
                    subtitle = tr("Detecta nuevas pistas al abrir la app", "Detects new tracks when opening the app"),
                    checked = autoScanOnStart,
                    onCheckedChange = onAutoScanChanged,
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = if (blockedCount > 0) Icons.Default.FolderOff else Icons.Default.Folder,
                        theme = currentTheme
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Carpetas ocultas", "Hidden folders"),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                        Text(
                            text = when {
                                availableFolders.isEmpty() -> tr("Sin carpetas escaneadas todavía", "No scanned folders yet")
                                blockedCount == 0 -> tr("Todas visibles (${availableFolders.size} carpetas)", "All visible (${availableFolders.size} folders)")
                                else -> tr("$blockedCount de ${availableFolders.size} bloqueadas", "$blockedCount of ${availableFolders.size} hidden")
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = if (blockedCount > 0 && !isMonochrome) Color(0xFFFF7B7B) else currentTheme.textColorSecondary
                        )
                    }

                    if (blockedCount > 0) {
                        TextButton(
                            onClick = { onBlockedFoldersChanged(emptySet()) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = tr("Mostrar todas", "Show all"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(currentTheme.surfaceColor.copy(alpha = 0.55f))
                        .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (availableFolders.isEmpty()) {
                        Text(
                            text = tr("Escanea tu biblioteca para administrar carpetas aquí.", "Scan your library to manage folders here."),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        availableFolders.forEachIndexed { index, folder ->
                            val isFolderBlocked = blockedFoldersSet.contains(folder.name) || blockedFoldersSet.contains(folder.path)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = if (isFolderBlocked) currentTheme.textColorSecondary.copy(alpha = 0.6f) else currentTheme.textColorPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isFolderBlocked) {
                                            tr("Oculta • ${folder.songCount} pistas", "Hidden • ${folder.songCount} tracks")
                                        } else {
                                            tr("Visible • ${folder.songCount} pistas", "Visible • ${folder.songCount} tracks")
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                        color = if (isFolderBlocked) {
                                            if (isMonochrome) Color.White.copy(alpha = 0.7f) else Color(0xFFFF6E6E)
                                        } else currentTheme.textColorSecondary
                                    )
                                }

                                Switch(
                                    checked = isFolderBlocked,
                                    onCheckedChange = { shouldBlock ->
                                        val updated = blockedFoldersSet.toMutableSet()
                                        if (shouldBlock) {
                                            updated.add(folder.name)
                                            updated.add(folder.path)
                                        } else {
                                            updated.remove(folder.name)
                                            updated.remove(folder.path)
                                        }
                                        onBlockedFoldersChanged(updated)
                                    },
                                    colors = switchColors
                                )
                            }
                            if (index < availableFolders.lastIndex) {
                                HorizontalDivider(color = dividerColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SUB-SCREEN 6: RED Y DATOS
// =========================================================================
@Composable
internal fun SettingsNetworkSubScreen(
    currentTheme: PlayerThemeOption,
    customization: ThemeCustomization,
    cardBorderColor: Color,
    dividerColor: Color,
    isMonochrome: Boolean,
    switchColors: SwitchColors,
    networkUsageSettings: NetworkUsageSettings,
    activeNetworkTransport: ActiveNetworkTransport
) {
    val context = LocalContext.current
    val liveDecision = remember(networkUsageSettings, activeNetworkTransport) {
        evaluateNetworkPolicy(networkUsageSettings, activeNetworkTransport)
    }
    val statusHeadline = when {
        networkUsageSettings.isAllNetworkBlocked -> tr(
            "Uso de datos desactivado (Ambos bloqueados)",
            "Data usage disabled (Both blocked)"
        )
        networkUsageSettings.blockMobileData -> tr(
            "Datos móviles bloqueados • Solo Wi-Fi",
            "Mobile data blocked • Wi-Fi only"
        )
        networkUsageSettings.blockWifi -> tr(
            "Wi-Fi bloqueado • Solo datos móviles",
            "Wi-Fi blocked • Mobile data only"
        )
        else -> tr(
            "Uso de datos permitido (Wi-Fi y datos)",
            "Data usage allowed (Wi-Fi & mobile)"
        )
    }
    val activeTransportLabel = when (activeNetworkTransport) {
        ActiveNetworkTransport.WIFI -> "Wi-Fi"
        ActiveNetworkTransport.CELLULAR -> tr("Datos móviles", "Mobile data")
        ActiveNetworkTransport.OTHER -> tr("Otra red", "Other network")
        ActiveNetworkTransport.NONE -> tr("Sin conexión", "Offline")
    }
    val activeStateLabel = when {
        activeNetworkTransport == ActiveNetworkTransport.NONE -> tr(
            "Tu música local funciona sin internet",
            "Local music always works offline"
        )
        liveDecision is NetworkAccessDecision.Blocked -> tr(
            "Red actual: $activeTransportLabel • Bloqueada por la app",
            "Current network: $activeTransportLabel • Blocked by app"
        )
        else -> tr(
            "Red actual: $activeTransportLabel • Permitida",
            "Current network: $activeTransportLabel • Allowed"
        )
    }
    val statusBadgeIcon = when {
        networkUsageSettings.isAllNetworkBlocked -> Icons.Default.CloudOff
        networkUsageSettings.blockWifi -> Icons.Default.WifiOff
        networkUsageSettings.blockMobileData -> Icons.Default.SignalCellularOff
        else -> Icons.Default.Wifi
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SettingsSectionContainer(
                sectionLabel = tr("ESTADO ACTUAL", "CURRENT STATUS"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(icon = statusBadgeIcon, theme = currentTheme)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusHeadline,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                        Text(
                            text = activeStateLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = if (liveDecision is NetworkAccessDecision.Blocked && !isMonochrome) {
                                Color(0xFFFFB74D)
                            } else {
                                currentTheme.primaryColor
                            }
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionContainer(
                sectionLabel = tr("CONTROL DE CONEXIÓN", "CONNECTION CONTROL"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                SettingsToggleRow(
                    icon = Icons.Default.CloudOff,
                    title = tr("Desactivar uso de datos (Bloquear ambos)", "Disable data usage (Block both)"),
                    subtitle = tr(
                        "Bloquea datos móviles y Wi-Fi en toda la app (actualizaciones, descargas, vistas previas y clima)",
                        "Blocks both mobile data and Wi-Fi across the app (updates, downloads, previews & weather)"
                    ),
                    checked = networkUsageSettings.isAllNetworkBlocked,
                    onCheckedChange = { blocked -> NetworkUsageManager.setBlockAllNetwork(context, blocked) },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                SettingsToggleRow(
                    icon = Icons.Default.SignalCellularOff,
                    title = tr("Bloquear datos móviles", "Block mobile data"),
                    subtitle = tr(
                        "Impide que Rio Player use tus datos celulares (4G/5G)",
                        "Prevents Rio Player from using cellular data (4G/5G)"
                    ),
                    checked = networkUsageSettings.blockMobileData,
                    onCheckedChange = { blocked -> NetworkUsageManager.setBlockMobileData(context, blocked) },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                SettingsToggleRow(
                    icon = Icons.Default.WifiOff,
                    title = tr("Bloquear Wi-Fi", "Block Wi-Fi"),
                    subtitle = tr(
                        "Impide que Rio Player use conexiones Wi-Fi",
                        "Prevents Rio Player from using Wi-Fi networks"
                    ),
                    checked = networkUsageSettings.blockWifi,
                    onCheckedChange = { blocked -> NetworkUsageManager.setBlockWifi(context, blocked) },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )
            }
        }

        // Configurable Shake Gesture Section removed from Network subscreen (lives in Playback)
    }
}

// =========================================================================
// SUB-SCREEN 7: SISTEMA Y SOPORTE
// =========================================================================
@Composable
internal fun SettingsSystemSubScreen(
    currentTheme: PlayerThemeOption,
    customization: ThemeCustomization,
    cardBorderColor: Color,
    dividerColor: Color,
    onPrimaryColor: Color,
    isMonochrome: Boolean,
    switchColors: SwitchColors,
    installedVersion: String,
    installedBuild: Long,
    isCheckingUpdates: Boolean,
    autoCheckUpdates: Boolean,
    autoDetectBugPrompt: Boolean,
    developerTelegramHandle: String,
    onCheckForUpdatesClick: () -> Unit,
    onAutoCheckUpdatesChanged: (Boolean) -> Unit,
    onOpenBugReportClick: () -> Unit,
    onAutoDetectBugPromptChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SettingsSectionContainer(
                sectionLabel = tr("ACTUALIZACIONES", "UPDATES"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(icon = Icons.Default.SystemUpdate, theme = currentTheme)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rio Player v$installedVersion",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                        Text(
                            text = tr("Compilación #$installedBuild", "Build #$installedBuild"),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.primaryColor
                        )
                    }

                    Button(
                        onClick = onCheckForUpdatesClick,
                        enabled = !isCheckingUpdates,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = currentTheme.primaryColor,
                            contentColor = onPrimaryColor
                        )
                    ) {
                        if (isCheckingUpdates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = onPrimaryColor
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Buscando", "Checking"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        } else {
                            Text(
                                text = tr("Buscar", "Check"),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                SettingsToggleRow(
                    icon = Icons.Default.SystemUpdate,
                    title = tr("Comprobar al abrir la app", "Check on app launch"),
                    subtitle = tr("Avisa automáticamente si hay una nueva versión", "Automatically notifies when a new version is available"),
                    checked = autoCheckUpdates,
                    onCheckedChange = { enabled ->
                        onAutoCheckUpdatesChanged(enabled)
                        AppUpdateManager.setAutoCheckEnabled(context, enabled)
                    },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )
            }
        }

        item {
            SettingsSectionContainer(
                sectionLabel = tr("SOPORTE Y DIAGNÓSTICO", "SUPPORT & DIAGNOSTICS"),
                theme = currentTheme,
                customization = customization,
                borderColor = cardBorderColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenBugReportClick() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(icon = Icons.Default.BugReport, theme = currentTheme)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Reportar un fallo", "Report a bug"),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                        Text(
                            text = tr(
                                "Soporte directo por Telegram ($developerTelegramHandle)",
                                "Direct Telegram support ($developerTelegramHandle)"
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = currentTheme.primaryColor.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Reportar", "Report"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                SettingsToggleRow(
                    icon = Icons.Default.NotificationImportant,
                    title = tr("Detectar fallos automáticamente", "Auto-detect problems"),
                    subtitle = tr(
                        "Abre la opción de reporte por Telegram al detectar cierres o errores repetidos",
                        "Offers the Telegram bug report option when crashes or repeated errors occur"
                    ),
                    checked = autoDetectBugPrompt,
                    onCheckedChange = { enabled ->
                        onAutoDetectBugPromptChanged(enabled)
                        BugReportManager.setAutoDetectPromptEnabled(context, enabled)
                    },
                    theme = currentTheme,
                    fontFamily = customization.fontFamily,
                    switchColors = switchColors
                )
            }
        }

        item {
            SettingsFooterSignature(
                installedVersion = installedVersion,
                isMonochrome = isMonochrome,
                theme = currentTheme,
                customization = customization
            )
        }
    }
}

// =========================================================================
// SHARED SETTINGS BUILDING BLOCKS
// =========================================================================
@Composable
internal fun SettingsFooterSignature(
    installedVersion: String,
    isMonochrome: Boolean,
    theme: PlayerThemeOption,
    customization: ThemeCustomization
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "RIO PLAYER • v$installedVersion",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                fontFamily = customization.fontFamily
            ),
            color = theme.primaryColor.copy(alpha = 0.85f)
        )
        Text(
            text = if (isMonochrome) {
                tr("Hecho por Kris • Todos los derechos reservados", "Made by Kris • All rights reserved")
            } else {
                tr("Hecho con ❤️ por Kris 🦦 • Todos los derechos reservados", "Made with ❤️ by Kris 🦦 • All rights reserved")
            },
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
            color = theme.textColorSecondary.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun SettingsSectionContainer(
    sectionLabel: String,
    theme: PlayerThemeOption,
    customization: ThemeCustomization,
    borderColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 12.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(theme.primaryColor)
            )
            Text(
                text = sectionLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorSecondary
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = customization.cardShape,
            color = theme.cardContainerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

@Composable
internal fun SettingsIconBadge(
    icon: ImageVector,
    theme: PlayerThemeOption
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(theme.primaryColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = theme.primaryColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    theme: PlayerThemeOption,
    fontFamily: FontFamily,
    switchColors: SwitchColors
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon, theme = theme)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                ),
                color = theme.textColorPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                color = theme.textColorSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = switchColors
        )
    }
}

@Composable
internal fun HeaderIndicatorPreviewStrip(
    isNetworkLeftMode: Boolean,
    networkBadgeState: HeaderNetworkBadgeState,
    isEnglish: Boolean,
    isWeatherMode: Boolean,
    isWeatherOnline: Boolean,
    snapshot: WeatherSnapshot?,
    temperatureUnit: TemperatureUnit,
    theme: PlayerThemeOption,
    fontFamily: FontFamily
) {
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val leftChipColor = when {
        !isNetworkLeftMode -> theme.primaryColor
        networkBadgeState.isOnlineAndAllowed -> theme.primaryColor
        isMonochrome -> Color.White.copy(alpha = 0.85f)
        else -> Color(0xFFFFB74D)
    }
    val leftChipBg = if (isNetworkLeftMode && !networkBadgeState.isOnlineAndAllowed && !isMonochrome) {
        Color(0xFFFFB74D).copy(alpha = 0.16f)
    } else {
        theme.primaryColor.copy(alpha = 0.2f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = theme.surfaceColor.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(leftChipBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isNetworkLeftMode) headerNetworkBadgeIcon(networkBadgeState) else Icons.Default.Headphones,
                    contentDescription = null,
                    tint = leftChipColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isNetworkLeftMode) networkBadgeState.getCompactLabel(isEnglish) else tr("Audio", "Audio"),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    color = leftChipColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isWeatherMode) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "11:37:23",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
                        color = theme.textColorSecondary,
                        fontSize = 11.sp
                    )
                } else if (!isWeatherOnline) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = theme.textColorSecondary.copy(alpha = 0.75f),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = tr("Sin red", "Offline"),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
                        color = theme.textColorSecondary.copy(alpha = 0.75f),
                        fontSize = 11.sp
                    )
                } else {
                    val previewCondition = snapshot?.condition ?: WeatherCondition.RAIN
                    val previewTemp = snapshot?.temperatureCelsius ?: 22.0
                    WeatherConditionIcon(
                        condition = previewCondition,
                        theme = theme,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatTemperature(previewTemp, temperatureUnit),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = fontFamily
                        ),
                        color = theme.textColorPrimary,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Icon(
                    imageVector = Icons.Default.BatteryChargingFull,
                    contentDescription = null,
                    tint = theme.primaryColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "85%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    ),
                    color = theme.textColorPrimary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
internal fun NotificationControlsPreviewStrip(
    isSeekMode: Boolean,
    seekStepSeconds: Int,
    theme: PlayerThemeOption,
    fontFamily: FontFamily,
    onPrimaryColor: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = theme.surfaceColor.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSeekMode) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = null,
                    tint = theme.textColorSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FastRewind,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "-${seekStepSeconds}s",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        ),
                        color = theme.primaryColor
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = onPrimaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "+${seekStepSeconds}s",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        ),
                        color = theme.primaryColor
                    )
                }
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = null,
                    tint = theme.textColorSecondary,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = null,
                    tint = theme.primaryColor,
                    modifier = Modifier.size(20.dp)
                )
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = null,
                    tint = theme.textColorSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = onPrimaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = null,
                    tint = theme.textColorSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Icon(
                    imageVector = Icons.Default.Repeat,
                    contentDescription = null,
                    tint = theme.primaryColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun NotificationModeOptionCard(
    title: String,
    subtitle: String,
    firstIcon: ImageVector,
    secondIcon: ImageVector,
    isSelected: Boolean,
    theme: PlayerThemeOption,
    fontFamily: FontFamily,
    onPrimaryColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) theme.primaryColor.copy(alpha = 0.16f) else theme.surfaceColor.copy(alpha = 0.5f),
        animationSpec = tween(180),
        label = "notifModeBg"
    )
    val borderStrokeColor by animateColorAsState(
        targetValue = if (isSelected) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.18f),
        animationSpec = tween(180),
        label = "notifModeBorder"
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderStrokeColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = firstIcon,
                        contentDescription = null,
                        tint = if (isSelected) theme.primaryColor else theme.textColorSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Icon(
                        imageVector = secondIcon,
                        contentDescription = null,
                        tint = if (isSelected) theme.primaryColor else theme.textColorSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(theme.primaryColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = onPrimaryColor,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                ),
                color = if (isSelected) theme.textColorPrimary else theme.textColorPrimary.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
                color = theme.textColorSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Optional themed reminder dialog shown at most 3 times on app entry for users who have not
 * linked Google yet (unless they tap "Don't remind me again").
 */
@Composable
fun CloudBackupReminderDialog(
    theme: PlayerThemeOption,
    reminderNumber: Int,
    onDismiss: () -> Unit,
    onNeverRemindClick: () -> Unit,
    onCloudBackupRestored: () -> Unit
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    val googleAccountState by GoogleDriveBackupManager.accountState.collectAsState()
    val googleActionState by GoogleDriveBackupManager.actionState.collectAsState()
    val onLanguageOptionChanged = LocalOnLanguageOptionChanged.current
    val perfController = LocalPerformanceController.current
    var didBackupOrRestore by remember { mutableStateOf(false) }

    val triggerGoogleCloudAction = rememberGoogleCloudActionLauncher(
        onRestoredSuccess = {
            didBackupOrRestore = true
            onLanguageOptionChanged(AppLanguageManager.getSavedLanguage(context))
            perfController.updateSettings { PerformanceOptimizationManager.loadSettings(context) }
            onCloudBackupRestored()
            onDismiss()
        }
    )

    // Auto-close cleanly after a successful manual backup triggered from inside this dialog
    androidx.compose.runtime.LaunchedEffect(googleActionState, didBackupOrRestore) {
        if (didBackupOrRestore && googleActionState is GoogleBackupActionState.Success) {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = { if (!googleActionState.isBusy) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !googleActionState.isBusy,
            dismissOnClickOutside = !googleActionState.isBusy
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = customization.cardShape,
            color = theme.cardContainerColor,
            border = BorderStroke(1.2.dp, theme.primaryColor.copy(alpha = 0.45f)),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                theme.primaryColor.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Cloud Icon Badge
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.18f))
                        .border(1.5.dp, theme.primaryColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (googleAccountState.isLinked) Icons.Default.CloudDone else Icons.Default.Cloud,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Transparent Counter Pill (1/3 .. 3/3)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = theme.primaryColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.35f))
                ) {
                    val clamped = reminderNumber.coerceIn(1, MAX_CLOUD_BACKUP_REMINDER_COUNT)
                    Text(
                        text = if (googleAccountState.isLinked) {
                            tr("CUENTA VINCULADA", "ACCOUNT LINKED")
                        } else {
                            tr(
                                "AVISO $clamped DE $MAX_CLOUD_BACKUP_REMINDER_COUNT • OPCIONAL",
                                "REMINDER $clamped OF $MAX_CLOUD_BACKUP_REMINDER_COUNT • OPTIONAL"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = if (googleAccountState.isLinked) {
                        tr("¡Cuenta de Google conectada!", "Google account connected!")
                    } else {
                        tr("¿Guardar tus datos en la nube?", "Back up your data to the cloud?")
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = when {
                        googleAccountState.isLinked && googleAccountState.hasRemoteBackup -> tr(
                            "Encontramos una copia guardada en tu Google Drive (${googleAccountState.email ?: "Google"}). ¿Quieres restaurarla o guardar tu estado actual?",
                            "We found a backup in your Google Drive (${googleAccountState.email ?: "Google"}). Would you like to restore it or back up your current setup?"
                        )
                        googleAccountState.isLinked -> tr(
                            "Conectado como ${googleAccountState.email ?: "Google"}. Guarda tu primera copia ahora; después se respaldará automáticamente al abrir o cerrar la app con conexión.",
                            "Connected as ${googleAccountState.email ?: "Google"}. Save your first backup now; future backups will run automatically on open/close when online."
                        )
                        else -> tr(
                            "Vincula opcionalmente tu cuenta de Google para guardar tu perfil, avatar, playlists, estadísticas, ecualizador y temas en tu Google Drive privado.",
                            "Optionally link your Google account to save your profile, avatar, playlists, stats, equalizer, and themes to your private Google Drive."
                        )
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        lineHeight = 19.sp,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary,
                    textAlign = TextAlign.Center
                )

                val errorAction = googleActionState as? GoogleBackupActionState.Error
                if (errorAction != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isMonochrome) Color.White.copy(alpha = 0.12f) else Color(0xFFFF5252).copy(alpha = 0.15f),
                        border = BorderStroke(
                            1.dp,
                            if (isMonochrome) Color.White.copy(alpha = 0.35f) else Color(0xFFFF5252).copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = errorAction.message,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                            color = if (isMonochrome) Color.White else Color(0xFFFF8A80),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                if (!googleAccountState.isLinked) {
                    Button(
                        onClick = { triggerGoogleCloudAction(GooglePendingAction.LINK_ONLY) },
                        enabled = !googleActionState.isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.primaryColor,
                            contentColor = onPrimaryColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (googleActionState is GoogleBackupActionState.Linking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = onPrimaryColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Conectando...", "Connecting..."),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Cloud,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Vincular con Google", "Link with Google"),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !googleActionState.isBusy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr("Ahora no", "Not now"),
                            color = theme.textColorPrimary,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = customization.fontFamily
                            )
                        )
                    }

                    TextButton(
                        onClick = onNeverRemindClick,
                        enabled = !googleActionState.isBusy,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = tr("No volver a recordar", "Don't remind me again"),
                            color = theme.textColorSecondary,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily)
                        )
                    }
                } else {
                    if (googleAccountState.hasRemoteBackup) {
                        Button(
                            onClick = { triggerGoogleCloudAction(GooglePendingAction.RESTORE_NOW) },
                            enabled = !googleActionState.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primaryColor,
                                contentColor = onPrimaryColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Restaurar mi copia", "Restore my backup"),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                didBackupOrRestore = true
                                triggerGoogleCloudAction(GooglePendingAction.BACKUP_NOW)
                            },
                            enabled = !googleActionState.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                tint = theme.primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Guardar copia actual", "Save current backup"),
                                color = theme.primaryColor,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                didBackupOrRestore = true
                                triggerGoogleCloudAction(GooglePendingAction.BACKUP_NOW)
                            },
                            enabled = !googleActionState.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primaryColor,
                                contentColor = onPrimaryColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Guardar mi primera copia", "Save my first backup"),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        }
                    }

                    TextButton(
                        onClick = onDismiss,
                        enabled = !googleActionState.isBusy
                    ) {
                        Text(
                            text = tr("Listo", "Done"),
                            color = theme.textColorSecondary,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Sync Control Dialog letting a linked user choose whether to
 * Save local changes to Google Drive or Load cloud changes onto this phone.
 * Triggered either in ASK mode on app open, or automatically in AUTO mode when Drive
 * holds a newer backup from another device.
 */
@Composable
fun CloudSyncControlDialog(
    theme: PlayerThemeOption,
    prompt: CloudSyncDecisionPrompt,
    isEnglishUi: Boolean,
    onDismiss: () -> Unit,
    onCloudBackupRestored: () -> Unit,
    onCloudBackupSaved: () -> Unit
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    val googleActionState by GoogleDriveBackupManager.actionState.collectAsState()
    val onLanguageOptionChanged = LocalOnLanguageOptionChanged.current
    val perfController = LocalPerformanceController.current
    var pendingSaveAction by remember { mutableStateOf(false) }

    val triggerGoogleCloudAction = rememberGoogleCloudActionLauncher(
        onRestoredSuccess = {
            onLanguageOptionChanged(AppLanguageManager.getSavedLanguage(context))
            perfController.updateSettings { PerformanceOptimizationManager.loadSettings(context) }
            onCloudBackupRestored()
            onDismiss()
        }
    )

    androidx.compose.runtime.LaunchedEffect(googleActionState, pendingSaveAction) {
        if (pendingSaveAction && googleActionState is GoogleBackupActionState.Success) {
            pendingSaveAction = false
            onCloudBackupSaved()
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = { if (!googleActionState.isBusy) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !googleActionState.isBusy,
            dismissOnClickOutside = !googleActionState.isBusy
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = customization.cardShape,
            color = theme.cardContainerColor,
            border = BorderStroke(1.2.dp, theme.primaryColor.copy(alpha = 0.45f)),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                theme.primaryColor.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.18f))
                        .border(1.5.dp, theme.primaryColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(27.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = theme.primaryColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = if (prompt.isRemoteNewer) {
                            tr("COPIA MÁS RECIENTE EN DRIVE", "NEWER BACKUP IN DRIVE")
                        } else {
                            tr("CONTROL DE GOOGLE DRIVE", "GOOGLE DRIVE CONTROL")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = tr("¿Guardar o cargar cambios?", "Save or load changes?"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (prompt.isRemoteNewer) {
                        tr(
                            "Detectamos una copia más reciente en tu Google Drive. Elige si deseas cargar esos cambios aquí o guardar los datos actuales de este teléfono.",
                            "We detected a newer backup in your Google Drive. Choose whether to load those changes here or save this phone's current data."
                        )
                    } else {
                        tr(
                            "Elige si quieres subir tus cambios actuales a Google Drive o cargar tu última copia guardada.",
                            "Choose whether to upload your current changes to Google Drive or load your last saved backup."
                        )
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        lineHeight = 19.sp,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary,
                    textAlign = TextAlign.Center
                )

                // Remote vs Local summary strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = theme.surfaceColor.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.18f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val remoteStamp = GoogleDriveBackupManager.formatLocalTimestamp(prompt.remoteModifiedEpochMs, isEnglishUi)
                        val remoteSize = if (prompt.remoteSizeBytes > 0L) " • ${formatBackupSize(prompt.remoteSizeBytes)}" else ""
                        Text(
                            text = if (prompt.hasRemoteBackup) {
                                tr(
                                    "En Drive: ${remoteStamp.ifBlank { "Copia disponible" }}$remoteSize",
                                    "In Drive: ${remoteStamp.ifBlank { "Backup available" }}$remoteSize"
                                )
                            } else {
                                tr("En Drive: Sin copia todavía", "In Drive: No backup yet")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.primaryColor
                        )
                        val localStamp = GoogleDriveBackupManager.formatLocalTimestamp(prompt.localLastBackupEpochMs, isEnglishUi)
                        Text(
                            text = if (localStamp.isNotBlank()) {
                                tr("Último respaldo aquí: $localStamp", "Last synced here: $localStamp")
                            } else {
                                tr("Este dispositivo aún no ha sincronizado", "This device has not synced yet")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary
                        )
                    }
                }

                val errorAction = googleActionState as? GoogleBackupActionState.Error
                if (errorAction != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isMonochrome) Color.White.copy(alpha = 0.12f) else Color(0xFFFF5252).copy(alpha = 0.15f),
                        border = BorderStroke(
                            1.dp,
                            if (isMonochrome) Color.White.copy(alpha = 0.35f) else Color(0xFFFF5252).copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = errorAction.message,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                            color = if (isMonochrome) Color.White else Color(0xFFFF8A80),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                // Primary/Secondary buttons ordered intelligently: if remote is newer, highlight "Cargar cambios" first
                if (prompt.isRemoteNewer && prompt.hasRemoteBackup) {
                    Button(
                        onClick = { triggerGoogleCloudAction(GooglePendingAction.RESTORE_NOW) },
                        enabled = !googleActionState.isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.primaryColor,
                            contentColor = onPrimaryColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (googleActionState is GoogleBackupActionState.Restoring) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = onPrimaryColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Cargando cambios...", "Loading changes..."), fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                        } else {
                            Icon(imageVector = Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Cargar cambios (desde Drive)", "Load changes (from Drive)"), fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            pendingSaveAction = true
                            triggerGoogleCloudAction(GooglePendingAction.BACKUP_NOW)
                        },
                        enabled = !googleActionState.isBusy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (googleActionState is GoogleBackupActionState.BackingUp) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = theme.primaryColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Guardando cambios...", "Saving changes..."), color = theme.primaryColor, fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                        } else {
                            Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, tint = theme.primaryColor, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Guardar cambios (subir a Drive)", "Save changes (upload to Drive)"), color = theme.primaryColor, fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            pendingSaveAction = true
                            triggerGoogleCloudAction(GooglePendingAction.BACKUP_NOW)
                        },
                        enabled = !googleActionState.isBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.primaryColor,
                            contentColor = onPrimaryColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (googleActionState is GoogleBackupActionState.BackingUp) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = onPrimaryColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Guardando cambios...", "Saving changes..."), fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                        } else {
                            Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Guardar cambios (subir a Drive)", "Save changes (upload to Drive)"), fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                        }
                    }

                    if (prompt.hasRemoteBackup) {
                        OutlinedButton(
                            onClick = { triggerGoogleCloudAction(GooglePendingAction.RESTORE_NOW) },
                            enabled = !googleActionState.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (googleActionState is GoogleBackupActionState.Restoring) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = theme.primaryColor)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(tr("Cargando cambios...", "Loading changes..."), color = theme.primaryColor, fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                            } else {
                                Icon(imageVector = Icons.Default.CloudDownload, contentDescription = null, tint = theme.primaryColor, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(tr("Cargar cambios (desde Drive)", "Load changes (from Drive)"), color = theme.primaryColor, fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                            }
                        }
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    enabled = !googleActionState.isBusy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = tr("Ahora no", "Not now"),
                        color = theme.textColorSecondary,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily)
                    )
                }
            }
        }
    }
}
