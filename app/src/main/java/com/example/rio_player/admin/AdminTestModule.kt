package com.example.rio_player.admin

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.rio_player.BuildConfig
import com.example.rio_player.R
import com.example.rio_player.data.AppUpdateManager
import com.example.rio_player.player.AppAlertNotificationHelper
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.DetectedProblem
import com.example.rio_player.data.GoogleDriveBackupManager
import com.example.rio_player.data.PerformanceAlertReason
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.ReleaseInfo
import com.example.rio_player.data.RioAchievementId
import com.example.rio_player.data.RioAchievementsManager
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.LocalPerformanceController
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

private val ADMIN_ACCESS_PASSWORD = BuildConfig.ADMIN_ACCESS_PASSWORD

/**
 * Tracks whether Kris Admin Mode has been unlocked in the current app session so
 * admin testing controls (such as claiming/removing individual achievements) stay active across screens.
 */
object AdminSessionState {
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _forceMysteryTreeOnNav = MutableStateFlow(false)
    val forceMysteryTreeOnNav: StateFlow<Boolean> = _forceMysteryTreeOnNav.asStateFlow()

    fun setUnlocked(unlocked: Boolean) {
        _isUnlocked.value = unlocked
        if (!unlocked) {
            _forceMysteryTreeOnNav.value = false
        }
    }

    fun setForceMysteryTreeOnNav(enabled: Boolean) {
        _forceMysteryTreeOnNav.value = enabled
    }
}

@Composable
fun AdminFloatingButton(
    theme: PlayerThemeOption,
    onOpenWelcomeTest: (simulateMissingPermission: Boolean) -> Unit,
    onResetWelcomeFlag: () -> Unit,
    onOpenBugReportTest: () -> Unit = {},
    onPreviewPirateTokenAnimation: () -> Unit = {},
    onShowToast: (String) -> Unit
) {
    if (theme != PlayerThemeOption.DEV_KRIS) return

    val context = LocalContext.current
    val stateStore = remember { PlaybackStateStore(context) }
    val perfState = LocalPerformanceOptimization.current
    val perfController = LocalPerformanceController.current
    var isTempUnlocked by remember { mutableStateOf(stateStore.isTempAdminThemesUnlocked()) }
    var isTempIconsUnlocked by remember { mutableStateOf(stateStore.isTempAdminIconsUnlocked()) }

    val isAdminUnlocked by AdminSessionState.isUnlocked.collectAsState()
    val isForceMysteryTreeOnNav by AdminSessionState.forceMysteryTreeOnNav.collectAsState()
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showAdminPanelDialog by remember { mutableStateOf(false) }
    var showAchievementsManagerDialog by remember { mutableStateOf(false) }
    var showNotificationPreviewDialog by remember { mutableStateOf(false) }
    var previewUpdateRelease by remember { mutableStateOf<Pair<ReleaseInfo, String>?>(null) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingNotificationAction?.invoke()
        } else {
            onShowToast("Permiso de notificaciones denegado")
        }
        pendingNotificationAction = null
    }

    val runWithNotificationPermission: (() -> Unit) -> Unit = { action ->
        if (AppAlertNotificationHelper.hasNotificationPermission(context)) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val isScreenActive = com.example.rio_player.ui.performance.LocalScreenAnimationsActive.current
    val glowAlphaState = if (perfState.canAnimateGeneral && isScreenActive) {
        val pulseAnim = rememberInfiniteTransition(label = "KrisAdminBtnPulse")
        pulseAnim.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "KrisAdminGlowAlpha"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.55f) }
    }
    val adminHaloBrush = remember {
        Brush.radialGradient(
            listOf(
                Color(0xFF00E5FF).copy(alpha = 0.42f),
                Color(0xFF1A75FF).copy(alpha = 0.18f),
                Color.Transparent
            )
        )
    }

    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .graphicsLayer {
                    alpha = glowAlphaState.value
                }
                .clip(CircleShape)
                .background(adminHaloBrush)
        )
        Surface(
            onClick = {
                if (isAdminUnlocked) {
                    showAdminPanelDialog = true
                } else {
                    showPasswordDialog = true
                }
            },
            shape = CircleShape,
            color = Color(0xFF061630),
            border = BorderStroke(
                width = 1.6.dp,
                brush = Brush.sweepGradient(
                    listOf(Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFF7CE8FF), Color(0xFF00D4FF), Color(0xFF00F0FF))
                )
            ),
            modifier = Modifier
                .size(42.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = Color(0xFF00E5FF).copy(alpha = 0.65f),
                    spotColor = Color(0xFF1A75FF).copy(alpha = 0.75f)
                )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = "Modo Admin Kris",
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }

    if (showPasswordDialog) {
        AdminPasswordDialog(
            theme = theme,
            onDismiss = { showPasswordDialog = false },
            onPasswordVerified = {
                AdminSessionState.setUnlocked(true)
                showPasswordDialog = false
                showAdminPanelDialog = true
                onShowToast("Modo Admin desbloqueado (Kris)")
            }
        )
    }

    if (showAdminPanelDialog) {
        AdminPanelDialog(
            theme = theme,
            isTempUnlocked = isTempUnlocked,
            isTempIconsUnlocked = isTempIconsUnlocked,
            isForceMysteryTreeOnNav = isForceMysteryTreeOnNav,
            onDismiss = { showAdminPanelDialog = false },
            onLaunchWelcomeReal = {
                showAdminPanelDialog = false
                onOpenWelcomeTest(false)
            },
            onLaunchWelcomeNoPermission = {
                showAdminPanelDialog = false
                onOpenWelcomeTest(true)
            },
            onResetWelcomeNextStart = {
                onResetWelcomeFlag()
            },
            onToggleTempUnlockThemes = {
                val newState = !stateStore.isTempAdminThemesUnlocked()
                stateStore.setTempAdminThemesUnlocked(newState)
                isTempUnlocked = newState
                if (newState) {
                    onShowToast("Todos los temas desbloqueados temporalmente")
                } else {
                    onShowToast("Desbloqueo temporal de temas desactivado")
                }
            },
            onToggleTempUnlockIcons = {
                val newState = !stateStore.isTempAdminIconsUnlocked()
                stateStore.setTempAdminIconsUnlocked(newState)
                isTempIconsUnlocked = newState
                if (newState) {
                    onShowToast("Todos los íconos desbloqueados (Modo Admin)")
                } else {
                    onShowToast("Desbloqueo de íconos desactivado")
                }
            },
            onResetAllAchievements = {
                RioAchievementsManager.resetAllAchievementsToUnclaimed(context)
                onShowToast("Todos los logros restablecidos a NO reclamados (0 RP)")
            },
            onClaimAllAchievements = {
                RioAchievementsManager.claimAllAchievementsForTesting(context)
                onShowToast("Todos los logros marcados como RECLAMADOS (Rio Nivel Max)")
            },
            onOpenAchievementsManager = {
                RioAchievementsManager.ensureLoaded(context)
                showAdminPanelDialog = false
                showAchievementsManagerDialog = true
            },
            onPreviewPirateTokenAnimation = {
                showAdminPanelDialog = false
                onPreviewPirateTokenAnimation()
            },
            onToggleForceMysteryTreeOnNav = {
                val next = !isForceMysteryTreeOnNav
                AdminSessionState.setForceMysteryTreeOnNav(next)
                if (next) {
                    showAdminPanelDialog = false
                    onShowToast("🌳 Árbol Secreto 100% ACTIVO: cambia de sección en el nav para probarlo")
                } else {
                    onShowToast("🌳 Árbol Secreto vuelto a probabilidad normal (1 en 50)")
                }
            },
            onPreviewUpdateMultiVersion = {
                showAdminPanelDialog = false
                previewUpdateRelease = buildMockMultiVersionRelease() to "0.1.5"
            },
            onPreviewUpdateSingleVersion = {
                showAdminPanelDialog = false
                previewUpdateRelease = buildMockSingleVersionRelease() to "0.1.7"
            },
            onPreviewOptimizationLagAlert = {
                showAdminPanelDialog = false
                perfController.triggerTestLagAlert(PerformanceAlertReason.UI_STUTTER)
            },
            onPreviewOptimizationResourceAlert = {
                showAdminPanelDialog = false
                perfController.triggerTestLagAlert(PerformanceAlertReason.HIGH_MEMORY)
            },
            onPreviewOptimizationThermalAlert = {
                showAdminPanelDialog = false
                perfController.triggerTestLagAlert(PerformanceAlertReason.HIGH_THERMAL)
            },
            onOpenNotificationPreview = {
                showAdminPanelDialog = false
                showNotificationPreviewDialog = true
            },
            onPreviewBugReportDialog = {
                showAdminPanelDialog = false
                onOpenBugReportTest()
            },
            onSimulateDetectedProblem = {
                showAdminPanelDialog = false
                BugReportManager.triggerTestDetectedProblem()
            },
            onSimulateCrashAlertNow = {
                showAdminPanelDialog = false
                BugReportManager.triggerTestCrashAlertNow()
            },
            onTriggerRealTestCrash = {
                showAdminPanelDialog = false
                Handler(Looper.getMainLooper()).postDelayed({
                    throw RuntimeException("Crasheo de prueba provocado desde Modo Admin (Kris)")
                }, 150L)
            },
            onShareApk = {
                shareInstalledApk(context, onShowToast = { onShowToast(it) })
            },
            onLockAdmin = {
                AdminSessionState.setUnlocked(false)
                showAdminPanelDialog = false
                onShowToast("Modo Admin bloqueado")
            }
        )
    }

    if (showAchievementsManagerDialog) {
        AdminAchievementsManagerDialog(
            theme = theme,
            onDismiss = { showAchievementsManagerDialog = false },
            onPreviewPirateTokenAnimation = {
                showAchievementsManagerDialog = false
                onPreviewPirateTokenAnimation()
            },
            onShowToast = onShowToast
        )
    }

    if (showNotificationPreviewDialog) {
        AdminNotificationPreviewDialog(
            theme = theme,
            onDismiss = { showNotificationPreviewDialog = false },
            onSendCustomMessage = { title, message ->
                runWithNotificationPermission {
                    AppAlertNotificationHelper.showMessageNotification(
                        context = context,
                        title = title,
                        message = message,
                        theme = theme
                    )
                    onShowToast("Notificación enviada")
                }
            },
            onSendOptimizationNotice = {
                runWithNotificationPermission {
                    AppAlertNotificationHelper.showPerformanceAlertNotification(
                        context = context,
                        alert = com.example.rio_player.data.PerformanceAlertEvent(
                            reason = PerformanceAlertReason.UI_STUTTER,
                            metricDetailEs = "Aviso de prueba del Modo Admin",
                            metricDetailEn = "Admin preview alert"
                        ),
                        theme = theme
                    )
                    onShowToast("Notificación de optimización enviada")
                }
            }
        )
    }

    previewUpdateRelease?.let { (releaseInfo, currentVer) ->
        com.example.rio_player.ui.components.AppUpdateDialog(
            release = releaseInfo,
            currentVersion = currentVer,
            currentTheme = theme,
            onDismiss = { previewUpdateRelease = null }
        )
    }
}

private fun buildMockMultiVersionRelease(): ReleaseInfo {
    return ReleaseInfo(
        tagName = "v0.1.8",
        versionName = "0.1.8",
        releaseTitle = "Rio Player v0.1.8",
        changelog = "• [NUEVO] Modo Admin con ventana independiente y tabulación.\n• [NUEVO] Opción para borrar todos los datos locales y probar la app desde cero.",
        apkDownloadUrl = "https://github.com/CrisHDZ552/Rio_Player/releases/latest",
        apkFileName = "rio_player_v0.1.8.apk",
        apkSizeBytes = 15_800_000L,
        htmlUrl = "https://github.com/CrisHDZ552/Rio_Player/releases/latest"
    )
}

private fun buildMockSingleVersionRelease(): ReleaseInfo {
    return ReleaseInfo(
        tagName = "v0.1.8",
        versionName = "0.1.8",
        releaseTitle = "Rio Player v0.1.8",
        changelog = "• [MEJORA] Optimización de rendimiento y gestión de caché.",
        apkDownloadUrl = "https://github.com/CrisHDZ552/Rio_Player/releases/latest",
        apkFileName = "rio_player_v0.1.8.apk",
        apkSizeBytes = 15_800_000L,
        htmlUrl = "https://github.com/CrisHDZ552/Rio_Player/releases/latest"
    )
}

@Composable
private fun AdminPasswordDialog(
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onPasswordVerified: () -> Unit
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    var passwordInput by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Acceso Modo Admin",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Kris Dev Tools",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Introduce la contraseña maestra para desbloquear el panel de administración:",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = {
                        passwordInput = it
                        errorMessage = null
                    },
                    singleLine = true,
                    isError = errorMessage != null,
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                tint = theme.textColorSecondary
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.primaryColor,
                        unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.4f),
                        cursorColor = theme.primaryColor
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (passwordInput.trim() == ADMIN_ACCESS_PASSWORD) {
                        onPasswordVerified()
                    } else {
                        errorMessage = "Contraseña incorrecta. Acceso denegado."
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.primaryColor,
                    contentColor = onPrimaryColor
                )
            ) {
                Text(
                    text = "Desbloquear",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", fontFamily = customization.fontFamily, color = theme.textColorSecondary)
            }
        }
    )
}

@Composable
private fun AdminPanelDialog(
    theme: PlayerThemeOption,
    isTempUnlocked: Boolean,
    isTempIconsUnlocked: Boolean,
    isForceMysteryTreeOnNav: Boolean,
    onDismiss: () -> Unit,
    onLaunchWelcomeReal: () -> Unit,
    onLaunchWelcomeNoPermission: () -> Unit,
    onResetWelcomeNextStart: () -> Unit,
    onToggleTempUnlockThemes: () -> Unit,
    onToggleTempUnlockIcons: () -> Unit,
    onResetAllAchievements: () -> Unit,
    onClaimAllAchievements: () -> Unit,
    onOpenAchievementsManager: () -> Unit,
    onPreviewPirateTokenAnimation: () -> Unit,
    onToggleForceMysteryTreeOnNav: () -> Unit,
    onPreviewUpdateMultiVersion: () -> Unit,
    onPreviewUpdateSingleVersion: () -> Unit,
    onPreviewOptimizationLagAlert: () -> Unit,
    onPreviewOptimizationResourceAlert: () -> Unit,
    onPreviewOptimizationThermalAlert: () -> Unit,
    onOpenNotificationPreview: () -> Unit,
    onPreviewBugReportDialog: () -> Unit,
    onSimulateDetectedProblem: () -> Unit,
    onSimulateCrashAlertNow: () -> Unit,
    onTriggerRealTestCrash: () -> Unit,
    onShareApk: () -> Unit,
    onLockAdmin: () -> Unit
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()
    var selectedAdminTab by remember { mutableIntStateOf(0) }

    var showGoogleLinkedWarning by remember { mutableStateOf(false) }
    var showWipeConfirmDialog by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = theme.cardContainerColor,
            border = BorderStroke(1.5.dp, theme.primaryColor.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(theme.primaryColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = theme.primaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Modo Admin (Kris) ⚙️",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary
                            )
                            Text(
                                text = "Ventana independiente de pruebas (fácil de borrar)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                color = theme.primaryColor
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = theme.textColorSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3-Tab Selector Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminTabPill(
                        label = "Pruebas 🧪",
                        isSelected = selectedAdminTab == 0,
                        theme = theme,
                        onClick = { selectedAdminTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    AdminTabPill(
                        label = "Apariencia 🎨",
                        isSelected = selectedAdminTab == 1,
                        theme = theme,
                        onClick = { selectedAdminTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                    AdminTabPill(
                        label = "Reset y Datos ⚠️",
                        isSelected = selectedAdminTab == 2,
                        theme = theme,
                        onClick = { selectedAdminTab = 2 },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedAdminTab) {
                        0 -> {
                            AdminActionCard(
                                icon = Icons.Default.WavingHand,
                                title = "Probar ventana de bienvenida",
                                subtitle = "Abre la bienvenida ahora mismo (estado real de permisos)",
                                theme = theme,
                                onClick = onLaunchWelcomeReal
                            )

                            AdminActionCard(
                                icon = Icons.Default.PlayArrow,
                                title = "Simular bienvenida sin permiso",
                                subtitle = "Previsualiza el botón de pedir acceso a archivos aunque ya esté concedido",
                                theme = theme,
                                onClick = onLaunchWelcomeNoPermission
                            )

                            AdminActionCard(
                                icon = Icons.Default.RestartAlt,
                                title = "Restablecer bienvenida al abrir",
                                subtitle = "Vuelve a mostrarla automáticamente en el próximo inicio",
                                theme = theme,
                                onClick = onResetWelcomeNextStart
                            )

                            AdminActionCard(
                                icon = Icons.Default.History,
                                title = "Probar aviso de update (3 versiones)",
                                subtitle = "Abre la pantalla completa simulando v0.1.5 → v0.1.8 con cambios acumulados",
                                theme = theme,
                                onClick = onPreviewUpdateMultiVersion
                            )

                            AdminActionCard(
                                icon = Icons.Default.SystemUpdate,
                                title = "Probar aviso de update (1 versión)",
                                subtitle = "Abre la pantalla completa simulando una actualización directa v0.1.7 → v0.1.8",
                                theme = theme,
                                onClick = onPreviewUpdateSingleVersion
                            )

                            AdminActionCard(
                                icon = Icons.Default.Bolt,
                                title = "Probar aviso de optimización (trabas)",
                                subtitle = "Pausa todas las animaciones al instante (sin parar la música) y muestra el aviso de lag",
                                theme = theme,
                                onClick = onPreviewOptimizationLagAlert
                            )

                            AdminActionCard(
                                icon = Icons.Default.Speed,
                                title = "Probar aviso de alto consumo (RAM)",
                                subtitle = "Simula alto uso de memoria, pausa animaciones y muestra el aviso de optimización",
                                theme = theme,
                                onClick = onPreviewOptimizationResourceAlert
                            )

                            AdminActionCard(
                                icon = Icons.Default.WarningAmber,
                                title = "Probar aviso de sobrecalentamiento",
                                subtitle = "Simula temperatura elevada del dispositivo para probar el aviso y «No recordármelo»",
                                theme = theme,
                                onClick = onPreviewOptimizationThermalAlert
                            )

                            AdminActionCard(
                                icon = Icons.Default.NotificationsActive,
                                title = "Vista previa de notificación (barra)",
                                subtitle = "Envía una notificación real de mensaje o aviso a la barra de notificaciones",
                                theme = theme,
                                onClick = onOpenNotificationPreview
                            )

                            AdminActionCard(
                                icon = Icons.Default.BugReport,
                                title = "Probar reporte de fallos (Telegram)",
                                subtitle = "Abre la opción de reportar fallos con tu Telegram y vista previa técnica",
                                theme = theme,
                                onClick = onPreviewBugReportDialog
                            )

                            AdminActionCard(
                                icon = Icons.Default.WarningAmber,
                                title = "Simular problema detectado",
                                subtitle = "Muestra el aviso automático de fallo detectado que abre la opción de reporte",
                                theme = theme,
                                onClick = onSimulateDetectedProblem
                            )

                            AdminActionCard(
                                icon = Icons.Default.WarningAmber,
                                title = "Probar aviso de crasheo ahora",
                                subtitle = "Previsualiza el aviso que aparece al detectar un crasheo para enviar el reporte al desarrollador",
                                theme = theme,
                                onClick = onSimulateCrashAlertNow
                            )

                            AdminActionCard(
                                icon = Icons.Default.Bolt,
                                title = "Generar crasheo real de prueba 💥",
                                subtitle = "Provoca un cierre inesperado real de la app para probar la detección y reporte al volver a abrirla",
                                theme = theme,
                                onClick = onTriggerRealTestCrash
                            )

                            AdminActionCard(
                                icon = Icons.Default.Share,
                                title = "Compartir APK de Rio Player 📦",
                                subtitle = "Extrae el APK instalado y abre el menú para enviarlo por WhatsApp, Telegram, Quick Share o Gmail",
                                theme = theme,
                                onClick = onShareApk
                            )
                        }
                        1 -> {
                            AdminActionCard(
                                icon = if (isTempUnlocked) Icons.Default.LockOpen else Icons.Default.Palette,
                                title = if (isTempUnlocked) "Bloquear temas (Desbloqueo activo)" else "Desbloquear temas temporalmente",
                                subtitle = if (isTempUnlocked) "Toca para volver a bloquear los temas por anuncios" else "Toca para desbloquear temporalmente todos los temas con anuncios",
                                theme = theme,
                                onClick = onToggleTempUnlockThemes
                            )

                            AdminActionCard(
                                icon = if (isTempIconsUnlocked) Icons.Default.LockOpen else Icons.Default.Apps,
                                title = if (isTempIconsUnlocked) "Bloquear íconos (Desbloqueo activo)" else "Desbloquear todos los íconos (Modo Admin)",
                                subtitle = if (isTempIconsUnlocked) "Toca para restablecer los requisitos de nivel de íconos" else "Desbloquea instantáneamente Nutria River, MichX Verde y todos los íconos de la app",
                                theme = theme,
                                onClick = onToggleTempUnlockIcons
                            )

                            AdminActionCard(
                                icon = Icons.Default.RestartAlt,
                                title = "Restablecer logros (Marcar todos NO reclamados)",
                                subtitle = "Reinicia el progreso de logros a 0 RP para probar el reclamo desde Rio Nivel 1",
                                theme = theme,
                                onClick = onResetAllAchievements
                            )

                            AdminActionCard(
                                icon = Icons.Default.EmojiEvents,
                                title = "Completar todos los logros (Reclamar todos)",
                                subtitle = "Otorga todos los logros y suma los Rio Points máximos para probar Rio Nivel 15",
                                theme = theme,
                                onClick = onClaimAllAchievements
                            )

                            AdminActionCard(
                                icon = Icons.Default.Checklist,
                                title = "Gestionar logros uno por uno (Reclamar / Quitar) 🧪",
                                subtitle = "Reclama o quita cualquier logro individualmente para hacer pruebas (también disponible directo en Niveles y Logros)",
                                theme = theme,
                                onClick = onOpenAchievementsManager
                            )

                            AdminActionCard(
                                icon = Icons.Default.AutoAwesome,
                                title = "Probar animación Token Pirata (Fortnite + Audio) 🪙",
                                subtitle = "Lanza la animación mítica especial de Token Pirata con el audio has_conseguido_el_token_pirata",
                                theme = theme,
                                onClick = onPreviewPirateTokenAnimation
                            )

                            AdminActionCard(
                                icon = if (isForceMysteryTreeOnNav) Icons.Default.LockOpen else Icons.Default.AutoAwesome,
                                title = if (isForceMysteryTreeOnNav) {
                                    "Árbol Secreto 100% al cambiar sección (ACTIVO) 🌳"
                                } else {
                                    "Activar Árbol Secreto 100% al cambiar sección 🌳"
                                },
                                subtitle = if (isForceMysteryTreeOnNav) {
                                    "ACTIVO: Al pasar a otra sección (Inicio, Búsqueda, Carpetas, etc.) aparecerá el árbol al 100%. Toca para desactivar"
                                } else {
                                    "Al activarlo, cambiar de sección en la barra de navegación activará el Easter Egg del árbol y cofre al 100%"
                                },
                                theme = theme,
                                onClick = onToggleForceMysteryTreeOnNav
                            )
                        }
                        else -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFD32F2F).copy(alpha = 0.12f),
                                border = BorderStroke(1.2.dp, Color(0xFFFF5252).copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteForever,
                                            contentDescription = null,
                                            tint = Color(0xFFFF5252),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Borrar Datos de la App (Reset Completo) 🗑️",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = Color(0xFFFF5252)
                                        )
                                    }
                                    Text(
                                        text = "Elimina todas las preferencias, listas, historial y cachés locales para probar Rio Player como si fuera una instalación nueva desde cero.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                        color = theme.textColorSecondary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Button(
                                        onClick = {
                                            val isGoogleLinked = GoogleDriveBackupManager.accountState.value.isLinked
                                            if (isGoogleLinked) {
                                                showGoogleLinkedWarning = true
                                            } else {
                                                showWipeConfirmDialog = true
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFD32F2F),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Borrar Todos los Datos y Probar desde Cero 🗑️",
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = theme.textColorSecondary.copy(alpha = 0.16f))
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onLockAdmin,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = theme.textColorSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bloquear sesión Admin",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorSecondary
                    )
                }
            }
        }
    }

    if (showGoogleLinkedWarning) {
        AlertDialog(
            onDismissRequest = { showGoogleLinkedWarning = false },
            containerColor = theme.cardContainerColor,
            shape = customization.cardShape,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFFFD54F)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Desvincula tu cuenta de Google primero ⚠️",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                }
            },
            text = {
                Text(
                    text = "Para borrar los datos locales de prueba de forma segura, primero debes desvincular tu cuenta de Google (en Configuración > Copia en la Nube) para evitar sincronizaciones no deseadas.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { showGoogleLinkedWarning = false },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFD54F),
                        contentColor = Color.Black
                    )
                ) {
                    Text("Entendido", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                }
            }
        )
    }

    if (showWipeConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            containerColor = theme.cardContainerColor,
            shape = customization.cardShape,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = Color(0xFFFF5252)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "¿Borrar todos los datos de la app?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                }
            },
            text = {
                Text(
                    text = "Esta acción eliminará todas las listas, historial, configuraciones y cachés locales. Rio Player se reiniciará inmediatamente como si fuera una instalación totalmente nueva.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirmDialog = false
                        wipeAllAppDataAndRestart(context)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD32F2F),
                        contentColor = Color.White
                    )
                ) {
                    Text("Borrar todo y Reiniciar 🗑️", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirmDialog = false }) {
                    Text("Cancelar", color = theme.textColorSecondary, fontFamily = customization.fontFamily)
                }
            }
        )
    }
}

@Composable
private fun AdminNotificationPreviewDialog(
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onSendCustomMessage: (title: String, message: String) -> Unit,
    onSendOptimizationNotice: () -> Unit
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    var titleInput by remember { mutableStateOf("Nuevo aviso de Rio Player") }
    var messageInput by remember {
        mutableStateOf("¡Hola! Esta es una vista previa de cómo se ven los mensajes y avisos en tu barra de notificaciones.")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Vista previa de notificación",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Envía un aviso real a la barra del sistema",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = {
                        Text(
                            "Título de la notificación",
                            fontFamily = customization.fontFamily,
                            color = theme.textColorSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TextStyle(
                        color = theme.textColorPrimary,
                        fontFamily = customization.fontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.primaryColor,
                        unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.4f),
                        cursorColor = theme.primaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = messageInput,
                    onValueChange = { messageInput = it },
                    label = {
                        Text(
                            "Mensaje / texto de vista previa",
                            fontFamily = customization.fontFamily,
                            color = theme.textColorSecondary
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TextStyle(
                        color = theme.textColorPrimary,
                        fontFamily = customization.fontFamily
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.primaryColor,
                        unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.4f),
                        cursorColor = theme.primaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onSendCustomMessage(titleInput.trim(), messageInput.trim()) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.primaryColor,
                        contentColor = onPrimaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Enviar notificación de mensaje",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        )
                    )
                }

                OutlinedButton(
                    onClick = onSendOptimizationNotice,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Enviar notificación de optimización",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cerrar",
                    fontFamily = customization.fontFamily,
                    fontWeight = FontWeight.Bold,
                    color = theme.primaryColor
                )
            }
        }
    )
}

@Composable
private fun AdminActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    theme: PlayerThemeOption,
    onClick: () -> Unit
) {
    val customization = theme.getCustomization()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = theme.surfaceColor.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(theme.primaryColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = theme.primaryColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )
            }
        }
    }
}

@Composable
private fun AdminTabPill(
    label: String,
    isSelected: Boolean,
    theme: PlayerThemeOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) theme.primaryColor.copy(alpha = 0.28f) else theme.surfaceColor.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 0.8.dp,
            color = if (isSelected) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.25f)
        ),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = if (isSelected) theme.textColorPrimary else theme.textColorSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun wipeAllAppDataAndRestart(context: Context) {
    try {
        val appCtx = context.applicationContext

        // 1. Synchronously clear all SharedPreferences instances with commit() to flush Android's in-memory caches
        val knownPrefNames = listOf(
            "rio_player_playback_state",
            "rio_achievements_prefs",
            "rio_player_user_profile",
            "rio_player_playlists",
            "rio_performance_prefs",
            "rio_header_weather_prefs",
            "rio_app_update_prefs",
            "rio_welcome_prefs",
            "rio_downloader_taste_v1",
            "rio_bug_report_prefs"
        )
        for (prefName in knownPrefNames) {
            runCatching {
                appCtx.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .commit()
            }
        }

        // 2. Clear all SharedPreferences files on disk
        val prefsDir = File(appCtx.applicationInfo.dataDir, "shared_prefs")
        if (prefsDir.exists() && prefsDir.isDirectory) {
            prefsDir.listFiles()?.forEach { file ->
                runCatching { file.delete() }
            }
        }

        // 3. Clear all files in filesDir, cacheDir, and externalCacheDir
        runCatching {
            appCtx.filesDir.listFiles()?.forEach { file ->
                file.deleteRecursively()
            }
        }
        runCatching {
            appCtx.cacheDir.listFiles()?.forEach { file ->
                file.deleteRecursively()
            }
        }
        runCatching {
            appCtx.externalCacheDir?.listFiles()?.forEach { file ->
                file.deleteRecursively()
            }
        }

        // 4. Reset in-memory manager singletons
        runCatching { RioAchievementsManager.resetAllAchievementsToUnclaimed(appCtx) }

        // 5. Restart process cleanly as a brand new fresh launch
        val packageManager = appCtx.packageManager
        val launchIntent = packageManager.getLaunchIntentForPackage(appCtx.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        if (launchIntent != null) {
            appCtx.startActivity(launchIntent)
        }
        (context as? Activity)?.finishAffinity()

        // 6. Kill process after a short delay so OS recreates JVM process with clean memory
        Handler(Looper.getMainLooper()).postDelayed({
            android.os.Process.killProcess(android.os.Process.myPid())
        }, 180L)
    } catch (_: Exception) {
        (context as? Activity)?.recreate()
    }
}

fun shareInstalledApk(context: Context, onShowToast: (String) -> Unit) {
    try {
        val appCtx = context.applicationContext
        val srcApk = File(appCtx.applicationInfo.sourceDir)
        if (!srcApk.exists() || !srcApk.isFile) {
            onShowToast("No se pudo encontrar el archivo APK instalado")
            return
        }

        val versionName = AppUpdateManager.getInstalledVersionName(appCtx)
        val updatesDir = File(appCtx.cacheDir, "updates").apply { if (!exists()) mkdirs() }
        val targetApk = File(updatesDir, "RioPlayer_v$versionName.apk")

        srcApk.copyTo(targetApk, overwrite = true)

        val apkUri: Uri = FileProvider.getUriForFile(
            appCtx,
            "${appCtx.packageName}.fileprovider",
            targetApk
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_SUBJECT, "Rio Player v$versionName APK")
            putExtra(
                Intent.EXTRA_TEXT,
                "¡Prueba Rio Player v$versionName! 🎵 Reproductor de música personalizable con ecualizador, vinilos e historial."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Compartir APK de Rio Player vía...")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appCtx.startActivity(chooser)
        onShowToast("Preparando APK para compartir...")
    } catch (e: Exception) {
        onShowToast("Error al extraer APK: ${e.message}")
    }
}

@Composable
private fun AdminAchievementsManagerDialog(
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onPreviewPirateTokenAnimation: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()
    val achievementsState by RioAchievementsManager.state.collectAsState()
    val rpg = remember(achievementsState.claimedBonusXp) {
        RioAchievementsManager.computeRpgProgress(achievementsState.claimedBonusXp)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = theme.cardContainerColor,
            border = BorderStroke(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gestor de Logros (Admin) 🧪",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = Color(0xFF00E5FF)
                        )
                        Text(
                            text = "Rio Nv.${rpg.level} • ${rpg.totalXp} XP • ${achievementsState.claimedIds.size}/${RioAchievementId.entries.size} reclamados",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = theme.textColorPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = theme.textColorSecondary.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(RioAchievementId.entries, key = { it.name }) { ach ->
                        val isClaimed = achievementsState.claimedIds.contains(ach.name)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = theme.surfaceColor.copy(alpha = 0.85f),
                            border = BorderStroke(
                                1.dp,
                                if (isClaimed) Color(0xFF4CAF50).copy(alpha = 0.55f) else theme.primaryColor.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(text = ach.badgeEmoji, fontSize = 22.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ach.displayTitle(context),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Nv.${ach.requiredLevel} • +${ach.rewardXp} XP • ${if (isClaimed) "Reclamado ✅" else "No reclamado"}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                        color = if (isClaimed) Color(0xFF81C784) else theme.textColorSecondary
                                    )
                                }
                                if (ach == RioAchievementId.FORTNITE_PIRATE_TOKEN) {
                                    OutlinedButton(
                                        onClick = onPreviewPirateTokenAnimation,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.75f))
                                    ) {
                                        Text(
                                            text = "🪙",
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                                if (isClaimed) {
                                    OutlinedButton(
                                        onClick = {
                                            RioAchievementsManager.adminUnclaimAchievement(context, ach)
                                            onShowToast("Logro quitado: ${ach.displayTitle(context)}")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.75f))
                                    ) {
                                        Text(
                                            text = "Quitar",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = Color(0xFFFF5252)
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            RioAchievementsManager.adminForceClaimAchievement(context, ach)
                                            if (ach == RioAchievementId.FORTNITE_PIRATE_TOKEN) {
                                                onPreviewPirateTokenAnimation()
                                            } else {
                                                onShowToast("Logro reclamado: ${ach.displayTitle(context)} (+${ach.rewardXp} XP)")
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFFFD54F),
                                            contentColor = Color.Black
                                        )
                                    ) {
                                        Text(
                                            text = "Reclamar",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            )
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
}
