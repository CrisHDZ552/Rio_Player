package com.example.rio_player.ui.components

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
// [ADMIN_MODULE_START] Borrar este import junto con el paquete com.example.rio_player.admin
import com.example.rio_player.admin.AdminFloatingButton
// [ADMIN_MODULE_END]
import com.example.rio_player.data.AppUpdateManager
import com.example.rio_player.data.AvatarStorageManager
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.GoogleDriveBackupManager
import com.example.rio_player.data.DetectedProblem
import com.example.rio_player.data.ListeningStatsSnapshot
import com.example.rio_player.data.LyricsStore
import com.example.rio_player.data.MusicCatalogDownloaderEngine
import com.example.rio_player.data.MusicRepository
import com.example.rio_player.data.NetworkAccessDecision
import com.example.rio_player.data.NetworkUsageManager
import com.example.rio_player.data.OnlinePlaylistStore
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.PlaylistStore
import com.example.rio_player.data.ProblemCategory
import com.example.rio_player.data.ProblemSeverity
import com.example.rio_player.data.ReleaseInfo
import com.example.rio_player.data.RioAchievementId
import com.example.rio_player.data.RioAchievementsManager
import com.example.rio_player.data.RioRpgProgress
import com.example.rio_player.data.SmartPlaylistEngine
import com.example.rio_player.data.SongMetadataOverrideStore
import com.example.rio_player.data.UpdateCheckResult
import com.example.rio_player.data.UserProfileManager
import com.example.rio_player.player.AudioPlayerManager
import com.example.rio_player.player.EqualizerPreset
import com.example.rio_player.player.ImportedSongPackage
import com.example.rio_player.player.MusicPlaybackService
import com.example.rio_player.player.ShakeAction
import com.example.rio_player.player.ShakeGestureManager
import com.example.rio_player.player.SongFileManager
import com.example.rio_player.player.SongFileOperationResult
import com.example.rio_player.player.SongPackageIO
import com.example.rio_player.ui.components.SeasonalEventsManager
import com.example.rio_player.ui.i18n.LocalAppLanguage
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.MusicFolder
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Playlist
import com.example.rio_player.ui.model.ShuffleMode
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.model.SongSortMode
import com.example.rio_player.ui.model.sampleFolders
import com.example.rio_player.ui.model.samplePlaylists
import com.example.rio_player.ui.model.sampleSongs
import com.example.rio_player.player.AppAlertNotificationHelper
import com.example.rio_player.ui.performance.LocalPerformanceController
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import com.example.rio_player.ui.theme.Rio_PlayerTheme
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import com.example.rio_player.ui.theme.responsiveTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private data class PendingSystemRename(
    val song: Song,
    val mediaUri: Uri,
    val newBaseName: String,
    val extension: String,
    val previousPath: String
)

enum class HomeTab(
    val title: String,
    val titleEn: String,
    val icon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Inicio", "Home", Icons.Default.Home, Icons.Outlined.Home),
    FOLDERS("Carpetas", "Folders", Icons.Default.Folder, Icons.Outlined.Folder),
    PLAYLISTS("Playlists", "Playlists", Icons.Default.LibraryMusic, Icons.Outlined.LibraryMusic),
    TOP_SONGS("Top", "Top", Icons.Default.EmojiEvents, Icons.Outlined.EmojiEvents),
    SEARCH("Buscar", "Search", Icons.Default.Search, Icons.Outlined.Search);

    @Composable
    fun localizedTitle(): String = tr(title, titleEn)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainHomeScreen(
    initialSongs: List<Song> = sampleSongs,
    folders: List<MusicFolder> = sampleFolders,
    playlists: List<Playlist> = samplePlaylists,
    pendingImportedEqProfile: EqualizerPreset? = null,
    onConsumeImportedEqProfile: () -> Unit = {},
    pendingImportedSongPackage: ImportedSongPackage? = null,
    onConsumeImportedSongPackage: () -> Unit = {},
    importEqErrorMessage: String? = null,
    onConsumeImportEqError: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = androidx.compose.ui.platform.LocalInspectionMode.current
    val repository = remember { MusicRepository(context) }
    val profileManager = remember { UserProfileManager(context) }
    val stateStore = remember { PlaybackStateStore(context) }
    val playlistStore = remember { PlaylistStore(context) }
    val onlinePlaylistStore = remember(isPreview) {
        if (!isPreview) OnlinePlaylistStore.getInstance(context) else null
    }
    val onlineSavedTracks by (onlinePlaylistStore?.tracks?.collectAsState() ?: remember { mutableStateOf(emptyList()) })

    val playerManager = remember(isPreview) {
        if (!isPreview) AudioPlayerManager.getInstance(context) else null
    }

    var userName by remember { mutableStateOf(if (isPreview) UserProfileManager.DEFAULT_NAME else profileManager.getUserName()) }
    var userAvatar by remember { mutableStateOf(if (isPreview) "🎧" else profileManager.getUserAvatar()) }
    var userAvatarUri by remember { mutableStateOf(if (isPreview) null else profileManager.getUserAvatarUri()) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val toastState = rememberRioToastState()

    var selectedTheme by remember {
        mutableStateOf(
            if (isPreview) PlayerThemeOption.KRIX_OTTER_BLUE
            else PlayerThemeOption.entries.find { it.name == stateStore.getLastTheme() } ?: PlayerThemeOption.KRIX_OTTER_BLUE
        )
    }

    var isSplashScreenVisible by remember {
        mutableStateOf(!isPreview && pendingImportedEqProfile == null && pendingImportedSongPackage == null)
    }
    var showWelcomeOnboarding by remember {
        mutableStateOf(
            !isPreview &&
                !stateStore.hasSeenWelcomeOnboarding() &&
                pendingImportedEqProfile == null &&
                pendingImportedSongPackage == null
        )
    }
    var welcomeSimulateMissingPermission by remember { mutableStateOf(false) }
    var isImportingSongPackage by remember { mutableStateOf(false) }

    var showBugReportDialog by remember { mutableStateOf(false) }
    var bugReportInitialProblem by remember { mutableStateOf<DetectedProblem?>(null) }
    var hasCheckedPendingCrash by remember { mutableStateOf(false) }
    var hasEvaluatedCloudPromptThisLaunch by remember { mutableStateOf(false) }
    var showCloudBackupReminderDialog by remember { mutableStateOf(false) }
    var cloudBackupReminderNumber by remember { mutableIntStateOf(1) }
    val pendingCloudSyncDecision by GoogleDriveBackupManager.pendingSyncDecisionPrompt.collectAsState()
    val activeAutoPromptProblem by BugReportManager.activeAutoPromptProblem.collectAsState()
    val pendingToastProblem by BugReportManager.pendingActionableToastProblem.collectAsState()
    val recentDetectedProblems by BugReportManager.recentProblems.collectAsState()
    val currentAppLanguage = LocalAppLanguage.current
    val reportActionLabel = tr("Reportar", "Report")

    val openBugReport: (DetectedProblem?) -> Unit = { problem ->
        bugReportInitialProblem = problem
        showBugReportDialog = true
    }

    val showErrorToastWithReport: (String, DetectedProblem) -> Unit = { errorMsg, problem ->
        toastState.showWithAction(
            message = errorMsg,
            actionLabel = reportActionLabel,
            durationMs = 5200L,
            onAction = { openBugReport(problem) }
        )
    }

    LaunchedEffect(pendingToastProblem, currentAppLanguage) {
        val problem = pendingToastProblem ?: return@LaunchedEffect
        val summary = if (currentAppLanguage == com.example.rio_player.data.ResolvedLanguage.ENGLISH) {
            problem.summaryEn.ifBlank { problem.titleEn }
        } else {
            problem.summaryEs.ifBlank { problem.titleEs }
        }
        showErrorToastWithReport(summary, problem)
        BugReportManager.consumeActionableToastProblem()
    }

    LaunchedEffect(isPreview, isSplashScreenVisible, showWelcomeOnboarding) {
        if (!isPreview && !isSplashScreenVisible && !showWelcomeOnboarding && !hasCheckedPendingCrash) {
            hasCheckedPendingCrash = true
            withContext(Dispatchers.IO) {
                BugReportManager.checkPendingCrashOnLaunch(context)
            }
        }
    }

    // Optional Cloud Backup Reminder: shows at most 3 times on app entry for unlinked users
    // (only when online and unless "Don't remind me again" was selected).
    LaunchedEffect(
        isPreview,
        isSplashScreenVisible,
        showWelcomeOnboarding,
        pendingImportedEqProfile,
        pendingImportedSongPackage,
        showBugReportDialog
    ) {
        if (!isPreview &&
            !hasEvaluatedCloudPromptThisLaunch &&
            !isSplashScreenVisible &&
            !showWelcomeOnboarding &&
            pendingImportedEqProfile == null &&
            pendingImportedSongPackage == null &&
            !showBugReportDialog
        ) {
            hasEvaluatedCloudPromptThisLaunch = true
            delay(900L)
            if (GoogleDriveBackupManager.shouldShowCloudBackupPromptNow(context)) {
                cloudBackupReminderNumber = GoogleDriveBackupManager.recordCloudPromptShown(context)
                showCloudBackupReminderDialog = true
            }
        }
    }

    LaunchedEffect(pendingImportedEqProfile, pendingImportedSongPackage) {
        if (pendingImportedEqProfile != null || pendingImportedSongPackage != null) {
            isSplashScreenVisible = false
        }
    }

    LaunchedEffect(importEqErrorMessage) {
        if (!importEqErrorMessage.isNullOrBlank()) {
            isSplashScreenVisible = false
            val problem = BugReportManager.recordProblem(
                context = context,
                category = ProblemCategory.FILE_OR_IMPORT,
                severity = ProblemSeverity.INFO_WARNING,
                titleEs = "Error al importar archivo",
                titleEn = "File import error",
                summaryEs = importEqErrorMessage,
                summaryEn = importEqErrorMessage,
                technicalDetails = "ImportError: $importEqErrorMessage"
            )
            showErrorToastWithReport(importEqErrorMessage, problem)
            onConsumeImportEqError()
        }
    }

    var isThemesScreenVisible by remember { mutableStateOf(false) }
    var isSeasonsScreenVisible by remember { mutableStateOf(false) }
    var isRioShopVisible by remember { mutableStateOf(false) }
    var rioShopInitialTab by remember { mutableIntStateOf(RIO_SHOP_TAB_RECOMMENDED) }
    var isAchievementsScreenVisible by remember { mutableStateOf(false) }
    var achievementsInitialTab by remember { mutableIntStateOf(ACHIEVEMENTS_TAB_QUESTS) }
    var isRioWrappedVisible by remember { mutableStateOf(false) }
    var isCarModeVisible by remember { mutableStateOf(false) }
    var songToEditMetadata by remember { mutableStateOf<Song?>(null) }
    var songToCutRingtone by remember { mutableStateOf<Song?>(null) }
    var activeSeason by remember { mutableStateOf(if (isPreview) "CHRISTMAS" else stateStore.getActiveSeason()) }
    var isSnowEnabled by remember { mutableStateOf(if (isPreview) true else stateStore.isSnowEffectEnabled()) }
    var isChristmasMasterEnabled by remember { mutableStateOf(if (isPreview) true else stateStore.isChristmasMasterEnabled()) }
    var isChristmasPlaylistIconsEnabled by remember { mutableStateOf(if (isPreview) true else stateStore.isChristmasPlaylistIconsEnabled()) }
    var isChristmasFolderIconsEnabled by remember { mutableStateOf(if (isPreview) true else stateStore.isChristmasFolderIconsEnabled()) }
    var isPlaylistsGridView by remember { mutableStateOf(if (isPreview) true else stateStore.isPlaylistsGridView()) }
    var isFoldersGridView by remember { mutableStateOf(if (isPreview) true else stateStore.isFoldersGridView()) }

    val isChristmasWindow = remember { SeasonalEventsManager.isChristmasSeasonActiveByCalendar() }
    val isTempAdminUnlocked = remember { stateStore.isTempAdminThemesUnlocked() }
    val isChristmasActiveEffective = isChristmasMasterEnabled && (isChristmasWindow || isTempAdminUnlocked)
    val isRioWrappedDecemberVisible = remember(isTempAdminUnlocked) {
        isRioWrappedDecemberActive(adminSeasonalOverride = isTempAdminUnlocked)
    }
    val currentWrappedYear = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
    remember(context, isPreview) {
        if (!isPreview) {
            RioAchievementsManager.ensureLoaded(context)
            com.example.rio_player.player.AppThemeIconManager.ensurePinnedIconLoaded(context)
        }
        true
    }
    val achievementsState by RioAchievementsManager.state.collectAsState()
    val liveCustomLyricsCount by LyricsStore.customLyricsCount.collectAsState()
    val shakeGestureSettings by ShakeGestureManager.settings.collectAsState()
    LaunchedEffect(context, isPreview) {
        if (!isPreview) {
            RioAchievementsManager.ensureLoaded(context)
            LyricsStore.getCustomLyricsSavedCount(context)
            ShakeGestureManager.ensureLoaded(context)
            playerManager?.listeningStatsStore?.ensureSnapshotFresh()
        }
    }
    val equippedBadgeEmoji = achievementsState.equippedAchievement?.badgeEmoji
    val liveStatsState = playerManager?.listeningStatsStore?.snapshot?.collectAsState()
    val liveListeningStats = liveStatsState?.value ?: ListeningStatsSnapshot()
    val decemberListenMs = remember(liveListeningStats, currentWrappedYear) {
        RioAchievementsManager.getDecemberListenMs(liveListeningStats, currentWrappedYear)
    }
    val isChristmasPlaylistIconsActive = isChristmasActiveEffective && isChristmasPlaylistIconsEnabled
    val isChristmasFolderIconsActive = isChristmasActiveEffective && isChristmasFolderIconsEnabled

    var isSettingsScreenVisible by remember { mutableStateOf(false) }
    var isEqualizerScreenVisible by remember { mutableStateOf(false) }
    var isDownloaderScreenVisible by remember { mutableStateOf(false) }
    var isRelatedAppsScreenVisible by remember { mutableStateOf(false) }
    var isAboutScreenVisible by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var seekStepSeconds by remember { mutableIntStateOf(if (isPreview) 10 else stateStore.getSeekStepSeconds()) }
    var notificationControlMode by remember {
        mutableStateOf(
            if (isPreview) PlaybackStateStore.NOTIFICATION_MODE_SEEK
            else stateStore.getNotificationControlMode()
        )
    }

    var availableUpdateRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateCurrentVersion by remember { mutableStateOf("") }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var hasAutoCheckedUpdates by remember { mutableStateOf(false) }

    val triggerManualUpdateCheck: () -> Unit = {
        if (!isPreview && !isCheckingUpdates) {
            isCheckingUpdates = true
            scope.launch {
                val result = AppUpdateManager.checkForUpdate(context)
                isCheckingUpdates = false
                when (result) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        availableUpdateRelease = result.release
                        updateCurrentVersion = result.currentVersion
                        showUpdateDialog = true
                    }
                    is UpdateCheckResult.UpToDate -> {
                        stateStore.markCheckedUpdateUpToDate()
                        toastState.show("Ya tienes la última versión (v${result.currentVersion})")
                    }
                    is UpdateCheckResult.NotConfigured -> {
                        toastState.show("No se encontró el servidor configurado para actualizaciones")
                    }
                    is UpdateCheckResult.NetworkBlocked -> {
                        toastState.show(result.message, durationMs = 3600L)
                    }
                    is UpdateCheckResult.Error -> {
                        val problem = BugReportManager.recordProblem(
                            context = context,
                            category = ProblemCategory.UPDATE_ERROR,
                            severity = ProblemSeverity.INFO_WARNING,
                            titleEs = "Error al buscar actualizaciones",
                            titleEn = "Update check failed",
                            summaryEs = result.message,
                            summaryEn = result.message,
                            technicalDetails = "UpdateCheckResult.Error: ${result.message}"
                        )
                        showErrorToastWithReport(result.message, problem)
                    }
                }
            }
        }
    }

    // Chequeo automático de actualizaciones al abrir o volver a primer plano (al minimizar y reabrir la app)
    val updateCheckLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var lastResumeUpdateCheckMs by remember { mutableStateOf(0L) }

    DisposableEffect(updateCheckLifecycleOwner, isPreview) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && !isPreview) {
                val now = System.currentTimeMillis()
                if (now - lastResumeUpdateCheckMs >= 3_000L) {
                    lastResumeUpdateCheckMs = now
                    if (AppUpdateManager.isAutoCheckEnabled(context)) {
                        scope.launch {
                            val result = AppUpdateManager.checkForUpdate(context)
                            if (result is UpdateCheckResult.UpdateAvailable) {
                                availableUpdateRelease = result.release
                                updateCurrentVersion = result.currentVersion
                                showUpdateDialog = true
                            }
                        }
                    }
                }
            }
        }
        updateCheckLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            updateCheckLifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Al abrir Apps Relacionadas, refresca en silencio si hay actualización disponible para mostrar "Actualizar"
    LaunchedEffect(isPreview, isRelatedAppsScreenVisible) {
        if (!isPreview && isRelatedAppsScreenVisible && availableUpdateRelease == null) {
            val result = AppUpdateManager.checkForUpdate(context)
            if (result is UpdateCheckResult.UpdateAvailable) {
                availableUpdateRelease = result.release
                updateCurrentVersion = result.currentVersion
            }
        }
    }

    var rawSongsList by remember { mutableStateOf(if (isPreview) initialSongs else emptyList()) }
    var storedPlaylists by remember {
        mutableStateOf(if (isPreview) playlists else playlistStore.getPlaylists())
    }
    var favoriteSongIds by remember {
        mutableStateOf(if (isPreview) emptySet() else playlistStore.getFavoriteSongIds())
    }
    var hasStoragePermission by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }

    var blockedFoldersSet by remember {
        mutableStateOf(if (isPreview) emptySet() else stateStore.getBlockedFolders())
    }

    // Exclude songs from blocked folders
    val visibleSongsList = remember(rawSongsList, blockedFoldersSet) {
        rawSongsList.filter { song ->
            !blockedFoldersSet.contains(song.folderName) &&
            !blockedFoldersSet.contains(song.folderPath)
        }
    }

    // Online tracks indexed by ID so any Playlist can contain local + online songs seamlessly
    val onlineSongsById = remember(onlineSavedTracks) {
        onlineSavedTracks.associate { it.id to it.toSong() }
    }
    val allManageableSongsList = remember(visibleSongsList, onlineSavedTracks) {
        if (onlineSavedTracks.isEmpty()) visibleSongsList
        else visibleSongsList + onlineSavedTracks.map { it.toSong() }
    }

    // One-time migration: if user previously saved tracks in the standalone "Playlist Online",
    // bring them into a real Playlist inside "Tus Listas de Reproducción" so nothing is lost.
    LaunchedEffect(onlineSavedTracks, isPreview) {
        if (isPreview || onlineSavedTracks.isEmpty() || playlistStore.hasMigratedStandaloneOnlineTracks()) return@LaunchedEffect
        val alreadyReferenced = HashSet<String>(favoriteSongIds)
        for (p in storedPlaylists) alreadyReferenced.addAll(p.songIds)
        val orphanIds = onlineSavedTracks.map { it.id }.filterNot { alreadyReferenced.contains(it) }
        if (orphanIds.isNotEmpty()) {
            val migratedPlaylist = Playlist(
                id = "online_saved_playlist",
                name = "Música Online",
                description = "Canciones online guardadas",
                songCount = orphanIds.size,
                gradientColors = listOf(Color(0xFF00B4DB), Color(0xFF0083B0)),
                songIds = orphanIds,
                onlineSongCount = orphanIds.size
            )
            val updated = storedPlaylists + migratedPlaylist
            storedPlaylists = updated
            playlistStore.savePlaylists(updated)
        }
        playlistStore.markStandaloneOnlineTracksMigrated()
    }

    // Synchronize playlists with favoriteSongIds, visibleSongsList & onlineSongsById (O(S) HashSet lookups)
    val activePlaylistsList = remember(storedPlaylists, favoriteSongIds, visibleSongsList, onlineSongsById) {
        val visibleIds = HashSet<String>(visibleSongsList.size * 2)
        for (song in visibleSongsList) visibleIds.add(song.id)
        storedPlaylists.map { p ->
            val effectiveIds = if (p.id == "favorites") favoriteSongIds.toList() else p.songIds
            var resolvedCount = 0
            var onlineCount = 0
            for (songId in effectiveIds) {
                if (visibleIds.contains(songId)) {
                    resolvedCount++
                } else if (onlineSongsById.containsKey(songId)) {
                    resolvedCount++
                    onlineCount++
                }
            }
            p.copy(
                songIds = effectiveIds,
                songCount = resolvedCount,
                onlineSongCount = onlineCount
            )
        }
    }

    val smartPlaylists = remember(visibleSongsList, liveListeningStats, onlineSongsById) {
        SmartPlaylistEngine.buildSmartPlaylists(
            librarySongs = visibleSongsList,
            statsSnapshot = liveListeningStats,
            onlineSongs = onlineSongsById.values.toList()
        )
    }

    val hasIncreasedSpeed = remember(achievementsState) { stateStore.hasIncreasedPlaybackSpeed() }
    val hasDecreasedSpeed = remember(achievementsState) { stateStore.hasDecreasedPlaybackSpeed() }
    val liveSharedSong by PlaybackStateStore.sharedSongFlow.collectAsState()
    val hasSharedSong = liveSharedSong || remember(achievementsState) { stateStore.hasSharedSong() }
    val livePlayedTopSongOnDec31 by PlaybackStateStore.playedTopSongOnDec31Flow.collectAsState()
    val hasPlayedTopSongOnDec31 = livePlayedTopSongOnDec31 || remember(achievementsState) { stateStore.hasPlayedTopSongOnDec31() }
    val liveReportedBug by PlaybackStateStore.reportedBugFlow.collectAsState()
    val hasReportedBug = liveReportedBug || remember(achievementsState) { stateStore.hasReportedBug() }
    val liveFoundPirateToken by PlaybackStateStore.pirateTokenFoundFlow.collectAsState()
    val hasFoundPirateToken = liveFoundPirateToken || remember(achievementsState) { stateStore.hasFoundPirateToken() }
    val liveOpenedWrapped by PlaybackStateStore.wrappedOpenedFlow.collectAsState()
    val hasOpenedWrapped = liveOpenedWrapped || remember(achievementsState) { stateStore.hasOpenedWrapped() }
    val livePausedAtTwelve by PlaybackStateStore.pausedAtTwelveFlow.collectAsState()
    val hasPausedAtTwelve = livePausedAtTwelve || remember(achievementsState) { stateStore.hasPausedAtTwelve() }
    val liveListenedFinalHours by PlaybackStateStore.finalHoursListenedFlow.collectAsState()
    val hasListenedFinalHours = liveListenedFinalHours || remember(achievementsState) { stateStore.hasListenedFinalHours() }
    val liveWatchedAd by PlaybackStateStore.adWatchedFlow.collectAsState()
    val hasWatchedAd = liveWatchedAd || remember(achievementsState) { stateStore.hasWatchedAd() }
    val liveUnlockedMysteryMode by PlaybackStateStore.mysteryModeUnlockedFlow.collectAsState()
    val hasUnlockedMysteryMode = liveUnlockedMysteryMode || remember(achievementsState) { stateStore.hasUnlockedMysteryMode() }
    val isMysteryModeUnlocked = hasUnlockedMysteryMode ||
        achievementsState.claimedIds.contains(RioAchievementId.SECRET_MYSTERY_TREE.name)
    val liveUsedMysteryInPlaylistOrFolder by PlaybackStateStore.usedMysteryInPlaylistOrFolderFlow.collectAsState()
    val hasUsedMysteryInPlaylistOrFolder = liveUsedMysteryInPlaylistOrFolder || remember(achievementsState) { stateStore.hasUsedMysteryInPlaylistOrFolder() }
    val liveChangedUsername by PlaybackStateStore.usernameChangedFlow.collectAsState()
    val hasChangedUsername = liveChangedUsername || remember(achievementsState) { stateStore.hasChangedUsername() }
    val liveListenedMexicoIndependence by PlaybackStateStore.mexicoIndependenceListenedFlow.collectAsState()
    val hasListenedMexicoIndependence = liveListenedMexicoIndependence || remember(achievementsState) { stateStore.hasListenedMexicoIndependence() }
    val liveShakenToChangeSong by PlaybackStateStore.shakenToChangeSongFlow.collectAsState()
    val hasShakenToChangeSong = liveShakenToChangeSong || remember(achievementsState) { stateStore.hasShakenToChangeSong() }
    val liveSearchedOnlyF by PlaybackStateStore.searchedOnlyFFlow.collectAsState()
    val hasSearchedOnlyF = liveSearchedOnlyF || remember(achievementsState) { stateStore.hasSearchedOnlyF() }
    val liveCheckedUpdateUpToDate by PlaybackStateStore.checkedUpdateUpToDateFlow.collectAsState()
    val hasCheckedUpdateUpToDate = liveCheckedUpdateUpToDate || remember(achievementsState) { stateStore.hasCheckedUpdateUpToDate() }
    val downloadedSongsCount = remember(context, achievementsState) {
        com.example.rio_player.data.DownloaderTasteProfileStore.getInstance(context).getDownloadedTrackCount()
    }

    // Real-time Achievement Progress, Claimable Counter Badge, and Steam-style Unlock Popup Queue
    val liveAchievementProgress = remember(
        liveListeningStats,
        storedPlaylists.size,
        favoriteSongIds.size,
        liveCustomLyricsCount,
        downloadedSongsCount,
        hasIncreasedSpeed,
        hasDecreasedSpeed,
        hasSharedSong,
        hasPlayedTopSongOnDec31,
        hasReportedBug,
        hasFoundPirateToken,
        hasOpenedWrapped,
        hasPausedAtTwelve,
        hasListenedFinalHours,
        hasWatchedAd,
        isMysteryModeUnlocked,
        hasUsedMysteryInPlaylistOrFolder,
        hasChangedUsername,
        hasListenedMexicoIndependence,
        hasShakenToChangeSong,
        hasSearchedOnlyF,
        hasCheckedUpdateUpToDate,
        achievementsState,
        currentWrappedYear
    ) {
        RioAchievementsManager.evaluateAll(
            snapshot = liveListeningStats,
            playlistsCount = storedPlaylists.size,
            customLyricsCount = liveCustomLyricsCount,
            state = achievementsState,
            year = currentWrappedYear,
            favoritesCount = favoriteSongIds.size,
            downloadedSongsCount = downloadedSongsCount,
            hasIncreasedSpeed = hasIncreasedSpeed,
            hasDecreasedSpeed = hasDecreasedSpeed,
            hasSharedSong = hasSharedSong,
            hasPlayedTopSongOnDec31 = hasPlayedTopSongOnDec31,
            hasReportedBug = hasReportedBug,
            hasFoundPirateToken = hasFoundPirateToken,
            hasOpenedWrapped = hasOpenedWrapped,
            hasPausedAtTwelve = hasPausedAtTwelve,
            hasListenedFinalHours = hasListenedFinalHours,
            hasWatchedAd = hasWatchedAd,
            hasUnlockedMysteryMode = isMysteryModeUnlocked,
            hasUsedMysteryInPlaylistOrFolder = hasUsedMysteryInPlaylistOrFolder,
            hasChangedUsername = hasChangedUsername,
            hasListenedMexicoIndependence = hasListenedMexicoIndependence,
            hasShakenToChangeSong = hasShakenToChangeSong,
            hasSearchedOnlyF = hasSearchedOnlyF,
            hasCheckedUpdateUpToDate = hasCheckedUpdateUpToDate
        )
    }
    val liveRpgProgress = remember(achievementsState.claimedBonusXp) {
        RioAchievementsManager.computeRpgProgress(
            claimedBonusXp = achievementsState.claimedBonusXp
        )
    }
    val claimableAchievementsCount = remember(liveAchievementProgress) {
        liveAchievementProgress.count { it.isClaimableNow }
    }
    val pendingSteamPopups = remember { androidx.compose.runtime.mutableStateListOf<RioAchievementId>() }
    var activeSteamPopup by remember { mutableStateOf<RioAchievementId?>(null) }
    var showPirateTokenOverlay by remember { mutableStateOf(false) }
    var isMysteryTreeRoomActive by remember { mutableStateOf(false) }
    var pendingMysteryDestinationTab by remember { mutableStateOf<HomeTab?>(null) }

    LaunchedEffect(liveAchievementProgress, achievementsState.notifiedIds, isPreview) {
        if (!isPreview && RioAchievementsManager.isLoaded) {
            val newlyUnlocked = RioAchievementsManager.findNewlyUnlockedToNotify(
                progressList = liveAchievementProgress,
                notifiedIds = achievementsState.notifiedIds
            )
            if (newlyUnlocked.isNotEmpty()) {
                RioAchievementsManager.markAchievementsNotified(context, newlyUnlocked)
                newlyUnlocked.forEach { ach ->
                    if (ach == RioAchievementId.FORTNITE_PIRATE_TOKEN) {
                        showPirateTokenOverlay = true
                    } else if (ach == RioAchievementId.SECRET_MYSTERY_TREE && isMysteryTreeRoomActive) {
                        // Celebrated directly inside MysteryTreeRoomScreen
                    } else if (!pendingSteamPopups.contains(ach) && activeSteamPopup != ach) {
                        pendingSteamPopups.add(ach)
                    }
                }
            }
        }
    }

    // 1. Dequeue next pending achievement popup when slot is free
    LaunchedEffect(pendingSteamPopups.size, activeSteamPopup) {
        if (activeSteamPopup == null && pendingSteamPopups.isNotEmpty()) {
            activeSteamPopup = pendingSteamPopups.removeAt(0)
        }
    }

    // 2. Auto-dismiss the visible popup after 5.5 seconds (6.5s for achievements with custom audio)
    LaunchedEffect(activeSteamPopup) {
        val shown = activeSteamPopup ?: return@LaunchedEffect
        val displayMs = if (shown.unlockSoundResName != null) 6500L else 5500L
        delay(displayMs)
        if (activeSteamPopup == shown) {
            activeSteamPopup = null
        }
    }

    fun pruneUnusedOnlineTracks(updatedPlaylists: List<Playlist>, updatedFavorites: Set<String>) {
        val store = onlinePlaylistStore ?: return
        val referencedIds = HashSet<String>(updatedFavorites)
        for (p in updatedPlaylists) referencedIds.addAll(p.songIds)
        store.pruneUnreferencedTracks(referencedIds)
    }

    fun openExternalOnlineSong(song: Song) {
        val targetUrl = song.onlineUrl?.trim().takeIf { !it.isNullOrBlank() } ?: song.streamUrl?.trim()
        if (targetUrl.isNullOrBlank() || (!targetUrl.startsWith("http://") && !targetUrl.startsWith("https://"))) {
            toastState.show("Enlace online no disponible para \"${song.title}\"")
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val sourceLabel = song.onlineSourceLabel?.takeIf { it.isNotBlank() } ?: "Online"
            toastState.show("Abriendo en $sourceLabel: ${song.title}")
        }.onFailure {
            toastState.show("No se pudo abrir el enlace externo")
        }
    }

    // Unfiltered scanned folders (used for Settings so blocked folders can always be unblocked)
    val allScannedFoldersList = remember(rawSongsList, folders, isPreview) {
        if (isPreview || rawSongsList.isEmpty()) folders else repository.getFoldersFromSongs(rawSongsList)
    }

    // Filtered folders (excluding blocked folders, used for Folders tab)
    val visibleFoldersList = remember(allScannedFoldersList, blockedFoldersSet) {
        allScannedFoldersList.filter { folder ->
            !blockedFoldersSet.contains(folder.name) &&
            !blockedFoldersSet.contains(folder.path)
        }
    }

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var folderPendingCopyToPlaylist by remember { mutableStateOf<Pair<MusicFolder, List<Song>>?>(null) }
    var folderForNewPlaylistEditor by remember { mutableStateOf<Pair<MusicFolder, List<Song>>?>(null) }
    var playlistToEdit by remember { mutableStateOf<Playlist?>(null) }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }
    var playlistForAddSongs by remember { mutableStateOf<Playlist?>(null) }
    var selectedSongToAddToPlaylist by remember { mutableStateOf<Song?>(null) }
    var selectedFolderDetail by remember { mutableStateOf<MusicFolder?>(null) }
    var selectedPlaylistDetail by remember { mutableStateOf<Playlist?>(null) }

    var selectedTab by remember { mutableStateOf(HomeTab.HOME) }
    var playbackQueue by remember { mutableStateOf<List<Song>>(if (isPreview) initialSongs else emptyList()) }
    var activeQueueSourceSongs by remember { mutableStateOf<List<Song>?>(null) }
    var activeQueueLabel by remember { mutableStateOf<String?>(null) }
    var currentQueueIndex by remember { mutableIntStateOf(0) }
    var isFullPlayerVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSearchScope by remember { mutableStateOf(SearchScope.ALL) }

    // Secret achievement: "Press F to Pay Respects" when searching ONLY the letter "F"
    LaunchedEffect(searchQuery, hasSearchedOnlyF) {
        if (!hasSearchedOnlyF && searchQuery.trim().equals("F", ignoreCase = true)) {
            delay(1100L)
            stateStore.markSearchedOnlyF()
        }
    }

    var repeatMode by remember {
        mutableStateOf(
            if (isPreview) RepeatState.ALL
            else when (stateStore.getRepeatMode()) {
                "ONE" -> RepeatState.ONE
                "OFF" -> RepeatState.OFF
                "SEGMENT" -> RepeatState.SEGMENT
                else -> RepeatState.ALL
            }
        )
    }

    var segmentStartSeconds by remember {
        mutableIntStateOf(if (isPreview) 0 else stateStore.getSegmentStartSeconds())
    }
    var segmentEndSeconds by remember {
        mutableIntStateOf(if (isPreview) 30 else stateStore.getSegmentEndSeconds())
    }

    var playbackSpeed by remember {
        mutableFloatStateOf(if (isPreview) 1.0f else stateStore.getPlaybackSpeed())
    }

    var currentSortMode by remember {
        mutableStateOf(
            if (isPreview) SongSortMode.ALPHABETICAL
            else try {
                val restored = SongSortMode.valueOf(stateStore.getSortMode())
                if (restored == SongSortMode.MYSTERY && !isMysteryModeUnlocked) {
                    SongSortMode.ALPHABETICAL
                } else {
                    restored
                }
            } catch (_: Exception) {
                SongSortMode.ALPHABETICAL
            }
        )
    }

    var shuffleMode by remember {
        mutableStateOf(
            if (isPreview) ShuffleMode.OFF
            else when {
                isMysteryModeUnlocked && (currentSortMode == SongSortMode.MYSTERY || stateStore.getIsCensoredShuffle()) -> ShuffleMode.MYSTERY
                stateStore.getIsShuffle() || currentSortMode == SongSortMode.RANDOM_SHUFFLE -> ShuffleMode.SHUFFLE
                else -> ShuffleMode.OFF
            }
        )
    }

    var lastSequentialSortMode by remember {
        mutableStateOf(
            if (currentSortMode == SongSortMode.REVERSE_ALPHABETICAL) {
                SongSortMode.REVERSE_ALPHABETICAL
            } else {
                SongSortMode.ALPHABETICAL
            }
        )
    }

    val isMysteryMode = isMysteryModeUnlocked && ((shuffleMode == ShuffleMode.MYSTERY) || (currentSortMode == SongSortMode.MYSTERY))

    fun buildSequentialQueue(songs: List<Song>, sortMode: SongSortMode): List<Song> {
        val unique = songs.distinctBy { it.id }
        return when (sortMode) {
            SongSortMode.REVERSE_ALPHABETICAL -> unique.sortedByDescending { it.title.lowercase() }
            else -> unique.sortedBy { it.title.lowercase() }
        }
    }

    fun buildShuffledQueue(
        songs: List<Song>,
        anchorSongId: String? = null,
        avoidFirstSongId: String? = null
    ): List<Song> {
        val unique = songs.distinctBy { it.id }
        if (unique.size <= 1) return unique
        val anchor = anchorSongId?.let { id -> unique.find { it.id == id } }
        if (anchor != null) {
            return listOf(anchor) + unique.filter { it.id != anchor.id }.shuffled()
        }
        val shuffled = unique.shuffled().toMutableList()
        if (avoidFirstSongId != null && shuffled.first().id == avoidFirstSongId) {
            val swapIndex = (1 until shuffled.size).random()
            val first = shuffled[0]
            shuffled[0] = shuffled[swapIndex]
            shuffled[swapIndex] = first
        }
        return shuffled
    }

    val effectiveQueue = if (playbackQueue.isNotEmpty()) playbackQueue else visibleSongsList
    val safeQueueIndex = currentQueueIndex.coerceIn(0, (effectiveQueue.size - 1).coerceAtLeast(0))

    val currentSong = effectiveQueue.getOrElse(safeQueueIndex) {
        visibleSongsList.firstOrNull() ?: Song("default", "Sin canción seleccionada", "---", "---", 0, listOf(Color.Gray, Color.DarkGray))
    }

    val currentVisibleSongIndex = remember(visibleSongsList, currentSong.id) {
        visibleSongsList.indexOfFirst { it.id == currentSong.id }.coerceAtLeast(0)
    }

    fun syncPlayerQueueAndModes(
        queue: List<Song>,
        index: Int,
        activeShuffle: ShuffleMode = shuffleMode,
        activeRepeat: RepeatState = repeatMode
    ) {
        if (!isPreview && queue.isNotEmpty()) {
            val safeIdx = index.coerceIn(0, queue.lastIndex)
            playerManager?.updatePlaylist(queue, safeIdx, selectedTheme)
            playerManager?.updatePlaybackModes(
                repeatMode = activeRepeat.name,
                isShuffle = (activeShuffle != ShuffleMode.OFF),
                isCensored = (activeShuffle == ShuffleMode.MYSTERY)
            )
        }
    }

    val applyShuffleMode: (ShuffleMode) -> Unit = { requestedMode ->
        val newMode = if (requestedMode == ShuffleMode.MYSTERY && !isMysteryModeUnlocked) {
            ShuffleMode.OFF
        } else {
            requestedMode
        }
        val sourceSongs = activeQueueSourceSongs?.takeIf { it.isNotEmpty() } ?: visibleSongsList
        val anchorId = currentSong.id.takeIf { it.isNotBlank() && it != "default" }
        shuffleMode = newMode
        when (newMode) {
            ShuffleMode.OFF -> {
                val targetSort = lastSequentialSortMode
                currentSortMode = targetSort
                val ordered = if (activeQueueSourceSongs != null) {
                    sourceSongs.distinctBy { it.id }
                } else {
                    buildSequentialQueue(sourceSongs, targetSort)
                }
                val newIdx = ordered.indexOfFirst { it.id == anchorId }.coerceAtLeast(0)
                playbackQueue = ordered
                currentQueueIndex = newIdx
                stateStore.saveIsShuffle(false)
                stateStore.saveIsCensoredShuffle(false)
                stateStore.saveSortMode(targetSort.name)
                syncPlayerQueueAndModes(ordered, newIdx, ShuffleMode.OFF)
            }
            ShuffleMode.SHUFFLE -> {
                currentSortMode = SongSortMode.RANDOM_SHUFFLE
                val shuffled = buildShuffledQueue(sourceSongs, anchorSongId = anchorId)
                playbackQueue = shuffled
                currentQueueIndex = 0
                stateStore.saveIsShuffle(true)
                stateStore.saveIsCensoredShuffle(false)
                stateStore.saveSortMode(SongSortMode.RANDOM_SHUFFLE.name)
                syncPlayerQueueAndModes(shuffled, 0, ShuffleMode.SHUFFLE)
            }
            ShuffleMode.MYSTERY -> {
                currentSortMode = SongSortMode.MYSTERY
                val shuffled = buildShuffledQueue(sourceSongs, anchorSongId = anchorId)
                playbackQueue = shuffled
                currentQueueIndex = 0
                stateStore.saveIsShuffle(true)
                stateStore.saveIsCensoredShuffle(true)
                stateStore.saveSortMode(SongSortMode.MYSTERY.name)
                syncPlayerQueueAndModes(shuffled, 0, ShuffleMode.MYSTERY)
            }
        }
    }

    val onSelectSortMode: (SongSortMode) -> Unit = { mode ->
        if (mode == SongSortMode.MYSTERY && !isMysteryModeUnlocked) {
            toastState.show("🔒 ??? — Modo secreto bloqueado")
        } else {
        val sourceSongs = activeQueueSourceSongs?.takeIf { it.isNotEmpty() } ?: visibleSongsList
        currentSortMode = mode
        stateStore.saveSortMode(mode.name)
        val anchorId = currentSong.id.takeIf { it.isNotBlank() && it != "default" }
        when (mode) {
            SongSortMode.ALPHABETICAL, SongSortMode.REVERSE_ALPHABETICAL -> {
                lastSequentialSortMode = mode
                shuffleMode = ShuffleMode.OFF
                val ordered = buildSequentialQueue(sourceSongs, mode)
                val newIdx = ordered.indexOfFirst { it.id == anchorId }.coerceAtLeast(0)
                playbackQueue = ordered
                currentQueueIndex = newIdx
                stateStore.saveIsShuffle(false)
                stateStore.saveIsCensoredShuffle(false)
                syncPlayerQueueAndModes(ordered, newIdx, ShuffleMode.OFF)
            }
            SongSortMode.RANDOM_SHUFFLE -> {
                shuffleMode = ShuffleMode.SHUFFLE
                val shuffled = buildShuffledQueue(sourceSongs, anchorSongId = anchorId)
                playbackQueue = shuffled
                currentQueueIndex = 0
                stateStore.saveIsShuffle(true)
                stateStore.saveIsCensoredShuffle(false)
                syncPlayerQueueAndModes(shuffled, 0, ShuffleMode.SHUFFLE)
            }
            SongSortMode.MYSTERY -> {
                shuffleMode = ShuffleMode.MYSTERY
                val shuffled = buildShuffledQueue(sourceSongs, anchorSongId = anchorId)
                playbackQueue = shuffled
                currentQueueIndex = 0
                stateStore.saveIsShuffle(true)
                stateStore.saveIsCensoredShuffle(true)
                syncPlayerQueueAndModes(shuffled, 0, ShuffleMode.MYSTERY)
            }
        }
        toastState.show(mode.snackbarText)
        }
    }

    val onCycleSortMode: () -> Unit = {
        onSelectSortMode(currentSortMode.next(includeMystery = isMysteryModeUnlocked))
    }

    LaunchedEffect(isMysteryModeUnlocked) {
        if (!isMysteryModeUnlocked && (currentSortMode == SongSortMode.MYSTERY || shuffleMode == ShuffleMode.MYSTERY)) {
            applyShuffleMode(ShuffleMode.OFF)
        }
    }

    // Achievement "It's a me, <userName>": using Mystery Mode with a playlist or folder
    LaunchedEffect(isMysteryMode, selectedFolderDetail, selectedPlaylistDetail, activeQueueSourceSongs) {
        if (isMysteryMode && !hasUsedMysteryInPlaylistOrFolder &&
            (selectedFolderDetail != null || selectedPlaylistDetail != null || activeQueueSourceSongs != null)
        ) {
            stateStore.markUsedMysteryInPlaylistOrFolder()
        }
    }

    val forceMysteryTreeOnNav by com.example.rio_player.admin.AdminSessionState.forceMysteryTreeOnNav.collectAsState()

    val handleNavTabSelection: (HomeTab) -> Unit = { tab ->
        if (!isMysteryTreeRoomActive) {
            val shouldTrigger = if (forceMysteryTreeOnNav) {
                tab != selectedTab && !isPreview
            } else {
                tab != selectedTab && !isPreview && !isMysteryModeUnlocked && RioAchievementsManager.rollForMysteryTree()
            }
            if (shouldTrigger) {
                pendingMysteryDestinationTab = tab
                isMysteryTreeRoomActive = true
            } else {
                selectedTab = tab
            }
        }
    }

    val resetQueueToFullLibrary: () -> Unit = {
        val anchorId = currentSong.id.takeIf { it.isNotBlank() && it != "default" }
        activeQueueSourceSongs = null
        activeQueueLabel = null
        val rebuilt = if (shuffleMode != ShuffleMode.OFF) {
            buildShuffledQueue(visibleSongsList, anchorSongId = anchorId)
        } else {
            buildSequentialQueue(visibleSongsList, lastSequentialSortMode)
        }
        val newIdx = rebuilt.indexOfFirst { it.id == anchorId }.coerceAtLeast(0)
        playbackQueue = rebuilt
        currentQueueIndex = newIdx
        syncPlayerQueueAndModes(rebuilt, newIdx, shuffleMode)
        toastState.show("Cola restaurada a toda la biblioteca")
    }

    val playSongWithContext: (Song, List<Song>, String?, ShuffleMode?, Boolean) -> Unit = { targetSong, contextSongs, queueLabel, forceShuffle, showQueueToast ->
        val cleanContext = contextSongs.distinctBy { it.id }.ifEmpty { visibleSongsList.distinctBy { it.id } }
        val normalizedSource = if (cleanContext.any { it.id == targetSong.id }) cleanContext else listOf(targetSong) + cleanContext
        val currentQueueIds = effectiveQueue.map { it.id }.toSet()
        val incomingIds = normalizedSource.map { it.id }.toSet()
        val isSameContext = (activeQueueLabel == queueLabel) && (currentQueueIds == incomingIds)
        val isCurrentlyLoadedSong = (targetSong.id == currentSong.id) && (playerManager?.currentSong?.value?.id == targetSong.id)

        val resolvedShuffle = forceShuffle ?: shuffleMode
        if (forceShuffle != null) {
            shuffleMode = forceShuffle
            when (forceShuffle) {
                ShuffleMode.OFF -> {
                    currentSortMode = lastSequentialSortMode
                    stateStore.saveIsShuffle(false)
                    stateStore.saveIsCensoredShuffle(false)
                    stateStore.saveSortMode(lastSequentialSortMode.name)
                }
                ShuffleMode.SHUFFLE -> {
                    currentSortMode = SongSortMode.RANDOM_SHUFFLE
                    stateStore.saveIsShuffle(true)
                    stateStore.saveIsCensoredShuffle(false)
                    stateStore.saveSortMode(SongSortMode.RANDOM_SHUFFLE.name)
                }
                ShuffleMode.MYSTERY -> {
                    currentSortMode = SongSortMode.MYSTERY
                    stateStore.saveIsShuffle(true)
                    stateStore.saveIsCensoredShuffle(true)
                    stateStore.saveSortMode(SongSortMode.MYSTERY.name)
                }
            }
        }

        if (isCurrentlyLoadedSong && isSameContext && forceShuffle == null) {
            playerManager?.togglePlayPause(targetSong, selectedTheme)
        } else if (isSameContext && forceShuffle == null && resolvedShuffle == ShuffleMode.OFF &&
            effectiveQueue.any { it.id == targetSong.id }
        ) {
            // Fast path: switching tracks within the exact same ordered queue without re-sorting the full library!
            val existingIdx = effectiveQueue.indexOfFirst { it.id == targetSong.id }.coerceAtLeast(0)
            currentQueueIndex = existingIdx
            playerManager?.playSong(effectiveQueue[existingIdx], selectedTheme)
        } else {
            val newQueue = if (resolvedShuffle != ShuffleMode.OFF) {
                buildShuffledQueue(normalizedSource, anchorSongId = targetSong.id)
            } else if (queueLabel == null) {
                buildSequentialQueue(normalizedSource, lastSequentialSortMode)
            } else {
                normalizedSource
            }
            val targetIdx = newQueue.indexOfFirst { it.id == targetSong.id }.coerceAtLeast(0)

            activeQueueSourceSongs = if (queueLabel != null) normalizedSource else null
            activeQueueLabel = queueLabel
            playbackQueue = newQueue
            currentQueueIndex = targetIdx
            syncPlayerQueueAndModes(newQueue, targetIdx, resolvedShuffle)

            if (isCurrentlyLoadedSong && forceShuffle == null) {
                if (playerManager?.isPlaying?.value != true) {
                    playerManager?.togglePlayPause(newQueue[targetIdx], selectedTheme)
                }
            } else {
                playerManager?.playSong(newQueue[targetIdx], selectedTheme)
            }

            if (showQueueToast && queueLabel != null && newQueue.size > 1) {
                val modePrefix = if (resolvedShuffle != ShuffleMode.OFF) "Cola aleatoria" else "Cola de reproducción"
                toastState.show("$modePrefix: ${newQueue.size} temas ($queueLabel)")
            }
        }
    }

    val playAtQueueIndex: (Int) -> Unit = { targetIndex ->
        if (effectiveQueue.isNotEmpty()) {
            val safeIdx = targetIndex.coerceIn(0, effectiveQueue.lastIndex)
            currentQueueIndex = safeIdx
            playerManager?.playSong(effectiveQueue[safeIdx], selectedTheme)
        }
    }

    val advanceToNextTrack: (Boolean) -> Unit = { isAutoEnd ->
        if (effectiveQueue.isNotEmpty()) {
            val curIdx = currentQueueIndex.coerceIn(0, effectiveQueue.lastIndex)
            when {
                isAutoEnd && repeatMode == RepeatState.ONE -> {
                    playerManager?.playSong(effectiveQueue[curIdx], selectedTheme)
                }
                isAutoEnd && repeatMode == RepeatState.SEGMENT -> {
                    playerManager?.playSong(effectiveQueue[curIdx], selectedTheme)
                    if (segmentStartSeconds > 0) {
                        playerManager?.seekToSeconds(segmentStartSeconds)
                    }
                }
                isAutoEnd && repeatMode == RepeatState.OFF -> {
                    if (curIdx < effectiveQueue.lastIndex) {
                        val nextIdx = curIdx + 1
                        currentQueueIndex = nextIdx
                        playerManager?.playSong(effectiveQueue[nextIdx], selectedTheme)
                    }
                }
                else -> {
                    // RepeatState.ALL auto-advance OR manual Next button
                    if (curIdx < effectiveQueue.lastIndex) {
                        val nextIdx = curIdx + 1
                        currentQueueIndex = nextIdx
                        playerManager?.playSong(effectiveQueue[nextIdx], selectedTheme)
                    } else if (shuffleMode != ShuffleMode.OFF && effectiveQueue.size > 1) {
                        // Start a brand-new shuffled cycle without repeating the track that just ended
                        val lastPlayedId = effectiveQueue[curIdx].id
                        val reshuffled = buildShuffledQueue(effectiveQueue, avoidFirstSongId = lastPlayedId)
                        playbackQueue = reshuffled
                        currentQueueIndex = 0
                        syncPlayerQueueAndModes(reshuffled, 0)
                        playerManager?.playSong(reshuffled[0], selectedTheme)
                    } else {
                        currentQueueIndex = 0
                        playerManager?.playSong(effectiveQueue[0], selectedTheme)
                    }
                }
            }
        }
    }

    val playNextInQueue: () -> Unit = {
        advanceToNextTrack(false)
    }

    val playPreviousInQueue: () -> Unit = {
        if (playerManager != null && playerManager.currentPositionSeconds.value > 3) {
            playerManager.seekToSeconds(0)
        } else if (effectiveQueue.isNotEmpty()) {
            val curIdx = currentQueueIndex.coerceIn(0, effectiveQueue.lastIndex)
            val prevIdx = if (curIdx > 0) curIdx - 1 else effectiveQueue.lastIndex
            currentQueueIndex = prevIdx
            playerManager?.playSong(effectiveQueue[prevIdx], selectedTheme)
        }
    }

    val selectSongFromLibrary: (Song) -> Unit = { targetSong ->
        playSongWithContext(targetSong, visibleSongsList, null, null, false)
    }

    // Long-press Song Options & Real File Operations state (Rename, Copy, Share, Details, Delete)
    var songForContextMenu by remember { mutableStateOf<Song?>(null) }
    var songContextMenuPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var songToRename by remember { mutableStateOf<Song?>(null) }
    var isRenamingSong by remember { mutableStateOf(false) }
    var pendingSystemRename by remember { mutableStateOf<PendingSystemRename?>(null) }
    var songToCopy by remember { mutableStateOf<Song?>(null) }
    var isCopyingSong by remember { mutableStateOf(false) }
    var songToDelete by remember { mutableStateOf<Song?>(null) }
    var isDeletingSong by remember { mutableStateOf(false) }
    var pendingSystemDeleteSong by remember { mutableStateOf<Song?>(null) }
    var songForFileDetails by remember { mutableStateOf<Song?>(null) }

    val playSongNextInQueue: (Song) -> Unit = { targetSong ->
        val curList = effectiveQueue.toMutableList()
        if (curList.isEmpty()) {
            playSongWithContext(targetSong, visibleSongsList, null, null, false)
        } else {
            val activeId = currentSong.id
            if (targetSong.id == activeId) {
                toastState.show("Esta canción ya está sonando ahora")
            } else {
                val existingIdx = curList.indexOfFirst { it.id == targetSong.id }
                var insertIdx = (safeQueueIndex + 1).coerceIn(0, curList.size)
                if (existingIdx >= 0) {
                    curList.removeAt(existingIdx)
                    if (existingIdx < insertIdx) {
                        insertIdx = (insertIdx - 1).coerceAtLeast(0)
                    }
                }
                curList.add(insertIdx.coerceIn(0, curList.size), targetSong)
                val newActiveIdx = curList.indexOfFirst { it.id == activeId }.coerceAtLeast(0)
                playbackQueue = curList
                currentQueueIndex = newActiveIdx
                syncPlayerQueueAndModes(curList, newActiveIdx)
                val shownTitle = if (isMysteryMode) "Canción Sorpresa" else targetSong.title
                toastState.show("\"$shownTitle\" se reproducirá a continuación")
            }
        }
    }

    val finalizeSongDeleted: (Song) -> Unit = { deletedSong ->
        val wasCurrentSong = (currentSong.id == deletedSong.id) ||
            (playerManager?.currentSong?.value?.id == deletedSong.id)
        if (wasCurrentSong) {
            playerManager?.pauseImmediately()
        }

        val updatedFavs = favoriteSongIds - deletedSong.id
        favoriteSongIds = updatedFavs
        playlistStore.saveFavoriteSongIds(updatedFavs)

        val updatedPlaylists = storedPlaylists.map { p ->
            if (p.songIds.contains(deletedSong.id)) {
                val newIds = p.songIds.filterNot { it == deletedSong.id }
                p.copy(songIds = newIds, songCount = newIds.size)
            } else p
        }
        storedPlaylists = updatedPlaylists
        playlistStore.savePlaylists(updatedPlaylists)

        val remainingQueue = playbackQueue.filterNot { it.id == deletedSong.id }
        playbackQueue = remainingQueue
        activeQueueSourceSongs = activeQueueSourceSongs?.filterNot { it.id == deletedSong.id }?.takeIf { it.isNotEmpty() }
        if (activeQueueSourceSongs == null) activeQueueLabel = null
        rawSongsList = rawSongsList.filterNot { it.id == deletedSong.id }

        if (wasCurrentSong) {
            val nextFallback = remainingQueue.getOrNull(currentQueueIndex.coerceIn(0, (remainingQueue.size - 1).coerceAtLeast(0)))
            if (nextFallback != null) {
                currentQueueIndex = remainingQueue.indexOfFirst { it.id == nextFallback.id }.coerceAtLeast(0)
                playerManager?.setInitialSong(nextFallback, 0)
                playerManager?.updatePlaylist(remainingQueue, currentQueueIndex, selectedTheme)
            } else {
                currentQueueIndex = 0
                playerManager?.updateNotification(null, false, selectedTheme, isMysteryMode)
            }
        }

        scope.launch {
            delay(200)
            val refreshed = withContext(Dispatchers.IO) {
                repository.scanLocalAudioFiles()
            }
            // Filter out deletedSong just in case MediaStore still returns a briefly cached entry
            rawSongsList = refreshed.filterNot { it.id == deletedSong.id }
        }
    }

    val finalizeSongRenamed: (Song, String?, String, String?) -> Unit = { originalSong, newId, newTitle, newFilePath ->
        val resolvedId = newId?.takeIf { it.isNotBlank() } ?: originalSong.id
        val resolvedPath = newFilePath?.takeIf { it.isNotBlank() } ?: originalSong.filePath
        val updatedSong = originalSong.copy(
            id = resolvedId,
            title = newTitle,
            filePath = resolvedPath
        )

        rawSongsList = rawSongsList.map { if (it.id == originalSong.id) updatedSong else it }
        playbackQueue = playbackQueue.map { if (it.id == originalSong.id) updatedSong else it }
        activeQueueSourceSongs = activeQueueSourceSongs?.map { if (it.id == originalSong.id) updatedSong else it }

        if (resolvedId != originalSong.id) {
            if (favoriteSongIds.contains(originalSong.id)) {
                val migratedFavs = (favoriteSongIds - originalSong.id) + resolvedId
                favoriteSongIds = migratedFavs
                playlistStore.saveFavoriteSongIds(migratedFavs)
            }
            val migratedPlaylists = storedPlaylists.map { p ->
                if (p.songIds.contains(originalSong.id)) {
                    val newIds = p.songIds.map { if (it == originalSong.id) resolvedId else it }.distinct()
                    p.copy(songIds = newIds, songCount = newIds.size)
                } else p
            }
            storedPlaylists = migratedPlaylists
            playlistStore.savePlaylists(migratedPlaylists)
        }

        if (currentSong.id == originalSong.id || playerManager?.currentSong?.value?.id == originalSong.id) {
            val livePos = playerManager?.currentPositionSeconds?.value ?: 0
            val livePlaying = playerManager?.isPlaying?.value == true
            playerManager?.setInitialSong(updatedSong, livePos)
            playerManager?.updateNotification(updatedSong, livePlaying, selectedTheme, isMysteryMode)
        }

        playerManager?.listeningStatsStore?.updateSongMetadataOnRename(
            oldSongId = originalSong.id,
            newSongId = resolvedId,
            newTitle = newTitle,
            newFilePath = resolvedPath
        )

        scope.launch {
            delay(250)
            val refreshed = withContext(Dispatchers.IO) {
                repository.scanLocalAudioFiles()
            }
            rawSongsList = refreshed.map { scanned ->
                if (scanned.id == resolvedId) {
                    scanned.copy(title = newTitle, filePath = resolvedPath.ifBlank { scanned.filePath })
                } else scanned
            }
        }
    }

    // Native Android 11+ MediaStore delete approval launcher
    val deleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val target = pendingSystemDeleteSong
        pendingSystemDeleteSong = null
        isDeletingSong = false
        songToDelete = null
        if (result.resultCode == Activity.RESULT_OK && target != null) {
            finalizeSongDeleted(target)
            toastState.show("\"${target.title}\" eliminada de los archivos")
        } else if (target != null) {
            toastState.show("Eliminación cancelada")
        }
    }

    // Native Android 11+ MediaStore write approval launcher for renaming files owned by other apps
    val renameWriteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val pending = pendingSystemRename
        pendingSystemRename = null
        if (result.resultCode == Activity.RESULT_OK && pending != null) {
            isRenamingSong = true
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    SongFileManager.completeMediaStoreRenameAfterApproval(
                        context = context,
                        mediaUri = pending.mediaUri,
                        desiredNewName = pending.newBaseName,
                        extension = pending.extension,
                        previousPath = pending.previousPath
                    )
                }
                isRenamingSong = false
                songToRename = null
                when (res) {
                    is SongFileOperationResult.Success -> {
                        finalizeSongRenamed(
                            pending.song,
                            res.updatedSongId,
                            res.updatedTitle ?: pending.newBaseName,
                            res.updatedFilePath
                        )
                        toastState.show(res.message)
                    }
                    is SongFileOperationResult.Failure -> {
                        val problem = BugReportManager.recordProblem(
                            context = context,
                            category = ProblemCategory.FILE_OR_IMPORT,
                            severity = ProblemSeverity.INFO_WARNING,
                            titleEs = "Error al renombrar canción",
                            titleEn = "Rename song failed",
                            summaryEs = res.errorMessage,
                            summaryEn = res.errorMessage,
                            technicalDetails = "Operation: RenameSong\nError: ${res.errorMessage}"
                        )
                        showErrorToastWithReport(res.errorMessage, problem)
                    }
                    is SongFileOperationResult.NeedsSystemApproval -> toastState.show("No se obtuvo permiso para renombrar")
                }
            }
        } else {
            isRenamingSong = false
            songToRename = null
            if (pending != null) {
                toastState.show("Cambio de nombre cancelado")
            }
        }
    }

    // System SAF folder picker for "Copiar en -> Elegir otra carpeta del dispositivo..."
    val copyDocumentTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        val targetSong = songToCopy
        if (treeUri != null && targetSong != null) {
            isCopyingSong = true
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    SongFileManager.copySongToDocumentTree(context, targetSong, treeUri)
                }
                isCopyingSong = false
                songToCopy = null
                when (res) {
                    is SongFileOperationResult.Success -> {
                        val refreshed = withContext(Dispatchers.IO) {
                            repository.scanLocalAudioFiles()
                        }
                        rawSongsList = refreshed
                        toastState.show(res.message)
                    }
                    is SongFileOperationResult.Failure -> {
                        val problem = BugReportManager.recordProblem(
                            context = context,
                            category = ProblemCategory.FILE_OR_IMPORT,
                            severity = ProblemSeverity.INFO_WARNING,
                            titleEs = "Error al copiar canción",
                            titleEn = "Copy song failed",
                            summaryEs = res.errorMessage,
                            summaryEn = res.errorMessage,
                            technicalDetails = "Operation: CopySongSAF\nError: ${res.errorMessage}"
                        )
                        showErrorToastWithReport(res.errorMessage, problem)
                    }
                    is SongFileOperationResult.NeedsSystemApproval -> Unit
                }
            }
        }
    }

    val isPlayingState = playerManager?.isPlaying?.collectAsState()
    val isPlaying = isPlayingState?.value ?: false

    val visualizerEngine = playerManager?.visualizerEngine
    val positionSecondsFlow = playerManager?.currentPositionSeconds

    val activePlayerSongState = playerManager?.currentSong?.collectAsState()
    val activePlayerSong = activePlayerSongState?.value

    // Keep UI index synchronized when song changes in background (notification / headset / auto-next)
    LaunchedEffect(activePlayerSong?.id, effectiveQueue) {
        if (!isPreview && activePlayerSong != null && effectiveQueue.isNotEmpty()) {
            val foundIndex = effectiveQueue.indexOfFirst { it.id == activePlayerSong.id }
            if (foundIndex >= 0 && foundIndex != currentQueueIndex) {
                currentQueueIndex = foundIndex
            }
        }
    }

    // Build / reconcile playbackQueue & restore saved song index and position on cold launch
    LaunchedEffect(visibleSongsList) {
        if (!isPreview) {
            if (visibleSongsList.isEmpty()) {
                playbackQueue = emptyList()
                activeQueueSourceSongs = null
                activeQueueLabel = null
                currentQueueIndex = 0
            } else {
                val visibleById = visibleSongsList.associateBy { it.id }
                val alreadyLoaded = playerManager?.currentSong?.value
                val hasAlreadyLoaded = alreadyLoaded != null && alreadyLoaded.id.isNotBlank() && alreadyLoaded.id != "default"
                val currentQueuedId = playbackQueue.getOrNull(currentQueueIndex)?.id
                val targetSongId = when {
                    hasAlreadyLoaded -> alreadyLoaded?.id
                    currentQueuedId != null && visibleById.containsKey(currentQueuedId) -> currentQueuedId
                    else -> stateStore.getLastSongId()
                }

                // Preserve active Search/Artist/Playlist/Folder subset queues instead of overwriting them on resume!
                val currentSubsetSource = activeQueueSourceSongs
                if (currentSubsetSource != null) {
                    val refreshedSource = currentSubsetSource.mapNotNull { visibleById[it.id] }
                    if (refreshedSource.isNotEmpty()) {
                        activeQueueSourceSongs = refreshedSource
                        val refreshedQueue = playbackQueue.mapNotNull { visibleById[it.id] }
                            .ifEmpty {
                                if (shuffleMode != ShuffleMode.OFF) {
                                    buildShuffledQueue(refreshedSource, anchorSongId = targetSongId)
                                } else {
                                    refreshedSource
                                }
                            }
                        val resolvedIndex = if (targetSongId != null) {
                            refreshedQueue.indexOfFirst { it.id == targetSongId }.coerceAtLeast(0)
                        } else {
                            currentQueueIndex.coerceIn(0, refreshedQueue.lastIndex)
                        }
                        playbackQueue = refreshedQueue
                        currentQueueIndex = resolvedIndex
                        return@LaunchedEffect
                    } else {
                        // All songs from subset were deleted from storage -> fall back to full library
                        activeQueueSourceSongs = null
                        activeQueueLabel = null
                    }
                }

                val newQueue = if (shuffleMode == ShuffleMode.OFF) {
                    buildSequentialQueue(visibleSongsList, lastSequentialSortMode)
                } else if (playbackQueue.isNotEmpty()) {
                    val preserved = playbackQueue.mapNotNull { visibleById[it.id] }
                    val preservedIds = preserved.map { it.id }.toSet()
                    val added = visibleSongsList.filter { !preservedIds.contains(it.id) }.shuffled()
                    (preserved + added).ifEmpty { buildShuffledQueue(visibleSongsList, anchorSongId = targetSongId) }
                } else {
                    buildShuffledQueue(visibleSongsList, anchorSongId = targetSongId)
                }

                val foundIndex = if (targetSongId != null) newQueue.indexOfFirst { it.id == targetSongId } else -1
                val resolvedIndex = if (foundIndex >= 0) {
                    foundIndex
                } else {
                    stateStore.getLastSongIndex().coerceIn(0, newQueue.lastIndex)
                }

                playbackQueue = newQueue
                currentQueueIndex = resolvedIndex

                if (!hasAlreadyLoaded) {
                    val lastPos = stateStore.getLastPositionSeconds()
                    val restoredSong = newQueue.getOrNull(resolvedIndex)
                    if (restoredSong != null) {
                        playerManager?.setInitialSong(restoredSong, lastPos)
                    }
                    if (lastPos > 0) {
                        playerManager?.seekToSeconds(lastPos)
                    }
                }
            }
        }
    }

    // Keep background AudioPlayerManager playlist, modes, and theme in sync ONLY when queue/modes/theme
    // actually change — NOT on every safeQueueIndex increment (eliminates redundant Main-Thread queue syncs on skip!)
    LaunchedEffect(effectiveQueue, selectedTheme, repeatMode, shuffleMode, isMysteryMode, seekStepSeconds, notificationControlMode) {
        if (!isPreview) {
            playerManager?.updateSeekStepSeconds(seekStepSeconds)
            playerManager?.updateNotificationControlMode(notificationControlMode)
            if (effectiveQueue.isNotEmpty()) {
                playerManager?.updatePlaylist(effectiveQueue, safeQueueIndex, selectedTheme)
                playerManager?.updatePlaybackModes(
                    repeatMode = repeatMode.name,
                    isShuffle = (shuffleMode != ShuffleMode.OFF),
                    isCensored = isMysteryMode
                )
            }
        }
    }

    // Save playback metadata in a single batched transaction only when track or modes actually change
    LaunchedEffect(safeQueueIndex, currentSong.id, repeatMode, shuffleMode, currentSortMode) {
        if (!isPreview) {
            val songId = if (effectiveQueue.isNotEmpty()) effectiveQueue.getOrNull(safeQueueIndex)?.id else null
            stateStore.savePlaybackMetadataBatch(
                songId = songId,
                songIndex = if (effectiveQueue.isNotEmpty()) safeQueueIndex else null,
                repeatMode = repeatMode.name,
                isShuffle = (shuffleMode != ShuffleMode.OFF),
                isCensored = (shuffleMode == ShuffleMode.MYSTERY),
                sortMode = currentSortMode.name
            )
        }
    }

    // Save selected theme & refresh widgets ONLY when selectedTheme actually changes (never every second!)
    LaunchedEffect(selectedTheme) {
        if (!isPreview) {
            stateStore.saveLastTheme(selectedTheme.name)
        }
    }

    // Persist playback position throttled (every 5s) without recomposing MainHomeScreen or updating widgets
    LaunchedEffect(playerManager, isPreview) {
        if (!isPreview && playerManager != null) {
            var lastSavedAtMs = 0L
            var lastSavedSec = -1
            playerManager.currentPositionSeconds.collect { sec ->
                val nowMs = android.os.SystemClock.elapsedRealtime()
                if (sec != lastSavedSec && (nowMs - lastSavedAtMs >= 5_000L || sec == 0)) {
                    lastSavedSec = sec
                    lastSavedAtMs = nowMs
                    stateStore.saveLastPositionSeconds(sec)
                }
            }
        }
    }

    // Load per-song saved A-B Segment Loop preferences whenever active song changes
    LaunchedEffect(currentSong.id) {
        if (!isPreview && currentSong.id.isNotEmpty()) {
            val hasSavedLoop = stateStore.getSongSegmentEnabled(currentSong.id)
            val savedStart = stateStore.getSongSegmentStart(currentSong.id)
            val savedEnd = stateStore.getSongSegmentEnd(currentSong.id, currentSong.durationSeconds)

            segmentStartSeconds = savedStart
            segmentEndSeconds = savedEnd

            if (hasSavedLoop) {
                repeatMode = RepeatState.SEGMENT
                stateStore.saveRepeatMode(RepeatState.SEGMENT.name)
            } else if (repeatMode == RepeatState.SEGMENT) {
                repeatMode = RepeatState.OFF
                stateStore.saveRepeatMode(RepeatState.OFF.name)
            }
        }
    }

    // Sync A-B Segment Loop state with player
    LaunchedEffect(playerManager, repeatMode, segmentStartSeconds, segmentEndSeconds, safeQueueIndex) {
        if (!isPreview && playerManager != null) {
            if (repeatMode == RepeatState.SEGMENT) {
                val start = segmentStartSeconds
                val duration = currentSong.durationSeconds.coerceAtLeast(1)
                val end = if (segmentEndSeconds > start) segmentEndSeconds.coerceAtMost(duration) else (duration / 2).coerceAtLeast(15)
                playerManager.setSegmentLoop(true, start, end)
            } else {
                playerManager.disableSegmentLoop()
            }
        }
    }

    // Sync saved playback speed with player
    LaunchedEffect(playerManager, playbackSpeed) {
        if (!isPreview) {
            playerManager?.setPlaybackSpeed(playbackSpeed)
        }
    }

    // Always-fresh callback holders so AudioPlayerManager listeners NEVER capture stale state/queues!
    val latestOnSongEnded by rememberUpdatedState(newValue = { advanceToNextTrack(true) })
    val latestOnNext by rememberUpdatedState(newValue = { advanceToNextTrack(false) })
    val latestOnPrevious by rememberUpdatedState(newValue = { playPreviousInQueue() })
    val latestOnPlaybackError by rememberUpdatedState(newValue = { message: String ->
        val recordedProblem = BugReportManager.recentProblems.value.firstOrNull {
            it.category == ProblemCategory.PLAYBACK_ERROR &&
                (System.currentTimeMillis() - it.timestampMs) < 10_000L
        } ?: BugReportManager.recordProblem(
            context = context,
            category = ProblemCategory.PLAYBACK_ERROR,
            severity = ProblemSeverity.INFO_WARNING,
            titleEs = "Error de reproducción",
            titleEn = "Playback error",
            summaryEs = message,
            summaryEn = message,
            technicalDetails = "PlaybackErrorMessage: $message"
        )
        showErrorToastWithReport(message, recordedProblem)
    })
    val latestOnNetworkBlocked by rememberUpdatedState(newValue = { message: String ->
        toastState.show(message, durationMs = 3600L)
    })
    val latestOnShuffleToggled by rememberUpdatedState(newValue = { enabled: Boolean ->
        if (enabled) {
            if (shuffleMode == ShuffleMode.OFF) {
                applyShuffleMode(ShuffleMode.SHUFFLE)
            }
        } else {
            applyShuffleMode(ShuffleMode.OFF)
        }
    })
    val latestOnRepeatToggled by rememberUpdatedState(newValue = { modeName: String ->
        val nextMode = when (modeName) {
            "ONE" -> RepeatState.ONE
            "ALL" -> RepeatState.ALL
            "SEGMENT" -> RepeatState.SEGMENT
            else -> RepeatState.OFF
        }
        repeatMode = nextMode
        stateStore.saveRepeatMode(nextMode.name)
    })
    val latestOnQueueReshuffled by rememberUpdatedState(newValue = { newQueue: List<Song>, newIdx: Int ->
        playbackQueue = newQueue
        currentQueueIndex = newIdx.coerceIn(0, (newQueue.size - 1).coerceAtLeast(0))
    })

    // Bind all AudioPlayerManager listeners once through rememberUpdatedState proxies
    LaunchedEffect(playerManager) {
        playerManager?.onSongEndedListener = { latestOnSongEnded() }
        playerManager?.onNextListener = { latestOnNext() }
        playerManager?.onPreviousListener = { latestOnPrevious() }
        playerManager?.onPlaybackErrorListener = { msg -> latestOnPlaybackError(msg) }
        playerManager?.onNetworkBlockedListener = { msg -> latestOnNetworkBlocked(msg) }
        playerManager?.onShuffleToggledListener = { enabled -> latestOnShuffleToggled(enabled) }
        playerManager?.onRepeatToggledListener = { modeName -> latestOnRepeatToggled(modeName) }
        playerManager?.onQueueReshuffledListener = { newQueue, newIdx -> latestOnQueueReshuffled(newQueue, newIdx) }
    }

    // Sync System Background Media Notification ONLY when theme or mystery mode changes
    // (AudioPlayerManager already updates the notification asynchronously on every song/play-state change!)
    LaunchedEffect(selectedTheme, isMysteryMode) {
        if (!isPreview && effectiveQueue.isNotEmpty() && (isPlaying || MusicPlaybackService.isInForeground)) {
            playerManager?.updateNotification(
                song = currentSong,
                isPlaying = isPlaying,
                theme = selectedTheme,
                isCensored = isMysteryMode
            )
        }
    }

    val permissionToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val isLibraryScanRunning = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    val lastLibraryScanMsRef = remember { longArrayOf(0L) }
    val triggerAsyncLibraryScan: (Boolean, (() -> Unit)?) -> Unit = { force, onFinished ->
        val nowMs = android.os.SystemClock.elapsedRealtime()
        val elapsedSinceLast = nowMs - lastLibraryScanMsRef[0]
        if (!isPreview && (force || elapsedSinceLast >= 25_000L || rawSongsList.isEmpty())) {
            if (isLibraryScanRunning.compareAndSet(false, true)) {
                scope.launch(Dispatchers.IO) {
                    try {
                        val scanned = repository.scanLocalAudioFiles()
                        lastLibraryScanMsRef[0] = android.os.SystemClock.elapsedRealtime()
                        withContext(Dispatchers.Main) {
                            if (scanned != rawSongsList) {
                                rawSongsList = scanned
                            }
                            onFinished?.invoke()
                        }
                    } catch (e: Exception) {
                        val problem = BugReportManager.recordProblem(
                            context = context,
                            category = ProblemCategory.FILE_OR_IMPORT,
                            severity = ProblemSeverity.INFO_WARNING,
                            titleEs = "Error al escanear biblioteca",
                            titleEn = "Library scan error",
                            summaryEs = "No se pudo escanear la música del dispositivo (${e.javaClass.simpleName}).",
                            summaryEn = "Could not scan device music (${e.javaClass.simpleName}).",
                            technicalDetails = "Operation: scanLocalAudioFiles",
                            throwable = e
                        )
                        withContext(Dispatchers.Main) {
                            showErrorToastWithReport(problem.summaryEs, problem)
                            onFinished?.invoke()
                        }
                    } finally {
                        isLibraryScanRunning.set(false)
                    }
                }
            } else {
                onFinished?.invoke()
            }
        } else {
            onFinished?.invoke()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasStoragePermission = isGranted
        if (isGranted) {
            triggerAsyncLibraryScan(true, null)
        }
    }

    // Automatically scan & update music list on resume (cooldown-throttled) and save position on background
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && !isPreview) {
                val isGranted = ContextCompat.checkSelfPermission(
                    context,
                    permissionToRequest
                ) == PackageManager.PERMISSION_GRANTED
                hasStoragePermission = isGranted
                if (isGranted) {
                    triggerAsyncLibraryScan(false, null)
                }
            } else if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP && !isPreview) {
                playerManager?.currentPositionSeconds?.value?.let { sec ->
                    stateStore.saveLastPositionSeconds(sec)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Request notification permission on Android 13+ once welcome & splash finish
    LaunchedEffect(isSplashScreenVisible, showWelcomeOnboarding) {
        if (!isPreview && !isSplashScreenVisible && !showWelcomeOnboarding && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotifPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotifPerm) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Auto-check storage permissions on start (deduplicated with ON_RESUME via triggerAsyncLibraryScan)
    LaunchedEffect(Unit) {
        if (!isPreview) {
            val isGranted = ContextCompat.checkSelfPermission(
                context,
                permissionToRequest
            ) == PackageManager.PERMISSION_GRANTED

            hasStoragePermission = isGranted
            if (isGranted) {
                triggerAsyncLibraryScan(false, null)
            }
        }
    }

    // Detach only UI-bound listeners on dispose so background playback & notification keep running
    DisposableEffect(playerManager) {
        onDispose {
            playerManager?.onPlaybackErrorListener = null
            playerManager?.onNetworkBlockedListener = null
            playerManager?.onSongEndedListener = null
            playerManager?.onNextListener = null
            playerManager?.onPreviousListener = null
            playerManager?.onShuffleToggledListener = null
            playerManager?.onRepeatToggledListener = null
            playerManager?.onQueueReshuffledListener = null
        }
    }

    // Lifecycle-scoped Accelerometer Shake Gesture listener (zero sensor usage when disabled!)
    val latestShakeSettings by androidx.compose.runtime.rememberUpdatedState(shakeGestureSettings)
    val latestShakeActionHandler by androidx.compose.runtime.rememberUpdatedState(newValue = {
        when (latestShakeSettings.action) {
            ShakeAction.NEXT_SONG -> {
                playNextInQueue()
                stateStore.markShakenToChangeSong()
                toastState.show("📳 Siguiente canción")
            }
            ShakeAction.PREVIOUS_SONG -> {
                playPreviousInQueue()
                stateStore.markShakenToChangeSong()
                toastState.show("📳 Canción anterior")
            }
            ShakeAction.PLAY_PAUSE -> {
                playerManager?.togglePlayPause(currentSong, selectedTheme)
                toastState.show(if (isPlaying) "📳 Pausado" else "📳 Reproduciendo")
            }
            ShakeAction.SHUFFLE_RANDOM -> {
                if (visibleSongsList.isNotEmpty()) {
                    val randomSong = visibleSongsList.random()
                    selectSongFromLibrary(randomSong)
                    stateStore.markShakenToChangeSong()
                    toastState.show("📳 Aleatoria: ${randomSong.title}")
                }
            }
            ShakeAction.TOGGLE_FAVORITE -> {
                val nextFav = !favoriteSongIds.contains(currentSong.id)
                val updatedFavs = if (nextFav) favoriteSongIds + currentSong.id else favoriteSongIds - currentSong.id
                favoriteSongIds = updatedFavs
                playlistStore.saveFavoriteSongIds(updatedFavs)
                toastState.show(if (nextFav) "📳 Añadida a Favoritos ❤️" else "📳 Quitada de Favoritos")
            }
            ShakeAction.OPEN_CAR_MODE -> {
                isCarModeVisible = true
                toastState.show("📳 Modo Auto activado 🚗")
            }
        }
    })
    DisposableEffect(context, isPreview, shakeGestureSettings.enabled) {
        if (isPreview || !shakeGestureSettings.enabled) {
            onDispose {}
        } else {
            val unregister = ShakeGestureManager.registerListener(
                context = context,
                sensitivityProvider = { latestShakeSettings.sensitivity },
                onShakeDetected = { latestShakeActionHandler() }
            )
            onDispose { unregister() }
        }
    }

    // Handle System Back Gesture/Button smoothly
    androidx.activity.compose.BackHandler(enabled = true) {
        if (showWelcomeOnboarding) {
            welcomeSimulateMissingPermission = false
            stateStore.setHasSeenWelcomeOnboarding(true)
            showWelcomeOnboarding = false
        } else if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else if (isCarModeVisible) {
            isCarModeVisible = false
        } else if (isRioWrappedVisible) {
            isRioWrappedVisible = false
        } else if (isFullPlayerVisible) {
            isFullPlayerVisible = false
        } else if (isThemesScreenVisible) {
            isThemesScreenVisible = false
        } else if (isSeasonsScreenVisible) {
            isSeasonsScreenVisible = false
        } else if (isRioShopVisible) {
            isRioShopVisible = false
        } else if (isAchievementsScreenVisible) {
            isAchievementsScreenVisible = false
        } else if (isDownloaderScreenVisible) {
            isDownloaderScreenVisible = false
        } else if (isRelatedAppsScreenVisible) {
            isRelatedAppsScreenVisible = false
        } else if (selectedFolderDetail != null) {
            selectedFolderDetail = null
        } else if (selectedPlaylistDetail != null) {
            selectedPlaylistDetail = null
        } else if (isSettingsScreenVisible) {
            isSettingsScreenVisible = false
        } else if (isEqualizerScreenVisible) {
            isEqualizerScreenVisible = false
        } else if (isAboutScreenVisible) {
            isAboutScreenVisible = false
        } else {
            showExitDialog = true
        }
    }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isMonospaceTheme = selectedTheme.getCustomization().fontFamily == FontFamily.Monospace
    val activeTypography = remember(screenWidthDp, isMonospaceTheme) {
        responsiveTypography(screenWidthDp = screenWidthDp, isMonospace = isMonospaceTheme)
    }

    val isDrawerVisible by remember(drawerState) {
        derivedStateOf {
            drawerState.currentValue != DrawerValue.Closed || drawerState.targetValue != DrawerValue.Closed
        }
    }

    val isCoveredByOpaqueScreen = isFullPlayerVisible ||
        isCarModeVisible ||
        isRioWrappedVisible ||
        isSettingsScreenVisible ||
        isEqualizerScreenVisible ||
        isThemesScreenVisible ||
        isSeasonsScreenVisible ||
        isRioShopVisible ||
        isAchievementsScreenVisible ||
        isDownloaderScreenVisible ||
        isRelatedAppsScreenVisible ||
        isAboutScreenVisible ||
        selectedFolderDetail != null ||
        selectedPlaylistDetail != null ||
        isSplashScreenVisible ||
        showWelcomeOnboarding ||
        showUpdateDialog

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = activeTypography
    ) {
    // CompositionLocalProvider with LayoutDirection.Rtl makes the ModalNavigationDrawer open from the RIGHT
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = !isCoveredByOpaqueScreen && !isMysteryTreeRoomActive,
            drawerContent = {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Ltr,
                    LocalScreenAnimationsActive provides isDrawerVisible
                ) {
                    SidebarContent(
                        selectedTab = selectedTab,
                        currentTheme = selectedTheme,
                        userName = userName,
                        userAvatar = userAvatar,
                        userAvatarUri = userAvatarUri,
                        equippedBadgeEmoji = equippedBadgeEmoji,
                        rpgLevelLabel = "⭐ Nv.${liveRpgProgress.level} • ${liveRpgProgress.rankTitle}",
                        rpgProgress = liveRpgProgress,
                        claimableAchievementsCount = claimableAchievementsCount,
                        isChristmasActive = isChristmasActiveEffective,
                        showRioWrapped = isRioWrappedDecemberVisible,
                        onOpenLevelsClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            achievementsInitialTab = ACHIEVEMENTS_TAB_LEVELS
                            isAchievementsScreenVisible = true
                        },
                        onOpenAchievementsClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            achievementsInitialTab = ACHIEVEMENTS_TAB_QUESTS
                            isAchievementsScreenVisible = true
                        },
                        onTabSelect = { tab ->
                            handleNavTabSelection(tab)
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                        },
                        onCarModeClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            isCarModeVisible = true
                        },
                        onRioWrappedClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            isRioWrappedVisible = true
                        },
                        onThemesClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            isThemesScreenVisible = true
                        },
                        onSeasonsClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            isSeasonsScreenVisible = true
                        },
                        onSettingsClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            isSettingsScreenVisible = true
                        },
                        onEqualizerClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            isEqualizerScreenVisible = true
                        },
                        onDownloaderClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            isDownloaderScreenVisible = true
                        },
                        onRelatedAppsClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            isRelatedAppsScreenVisible = true
                        },
                        onBugReportClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            openBugReport(null)
                        },
                        detectedProblemsCount = recentDetectedProblems.size,
                        onAboutClick = {
                            scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                            isAboutScreenVisible = true
                        }
                    )
                }
            }
        ) {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalChristmasPlaylistIconsActive provides isChristmasPlaylistIconsActive,
                LocalChristmasFolderIconsActive provides isChristmasFolderIconsActive
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val isHomeSurfaceActive = !isCoveredByOpaqueScreen && !isDrawerVisible
                    if (!isCoveredByOpaqueScreen) {
                        CompositionLocalProvider(LocalScreenAnimationsActive provides isHomeSurfaceActive) {
                            SpecialThemeBackgroundOverlay(theme = selectedTheme)
                        }
                    }

                    CompositionLocalProvider(LocalScreenAnimationsActive provides isHomeSurfaceActive) {
                    Scaffold(
                        topBar = {
                            if (!isMysteryTreeRoomActive) {
                            Column {
                                // Top Electric Gradient Bar for N64 and KriX Riolu Themes
                                if (selectedTheme == PlayerThemeOption.NINTENDO_64) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF4CAF50), Color(0xFF1E88E5))
                                                )
                                            )
                                    )
                                } else if (selectedTheme == PlayerThemeOption.KRIX_OTTER_BLUE) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF00C2FF), Color(0xFF1468FE), Color(0xFF0040D8), Color(0xFF00C2FF))
                                                )
                                            )
                                    )
                                } else if (selectedTheme == PlayerThemeOption.KRIX_RIOLU) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF00E5FF), Color(0xFFFFC107), Color(0xFF0077C6), Color(0xFF00E5FF))
                                                )
                                            )
                                    )
                                } else if (selectedTheme == PlayerThemeOption.DEV_KRIS || selectedTheme == PlayerThemeOption.DEV_MICH || selectedTheme == PlayerThemeOption.DEV_TITO || selectedTheme == PlayerThemeOption.DEV_JOEL) {
                                    DevHomeTopShimmerBar(theme = selectedTheme)
                                } else if (selectedTheme == PlayerThemeOption.ANGX_DELTARUNE) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF29B6F6), Color(0xFFFFD600), Color(0xFFFF4DA6), Color(0xFF00E676))
                                                )
                                            )
                                    )
                                } else if (selectedTheme == PlayerThemeOption.CHRISTMAS_NOEL) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFFC62828), Color(0xFFFFD54F), Color(0xFF2E7D32), Color(0xFFFFD54F), Color(0xFFC62828))
                                                )
                                            )
                                    )
                                }

                                TopAppBar(
                                    title = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = selectedTheme.primaryColor,
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isChristmasActiveEffective) "Rio Player 🎄❄️" else "Rio Player",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = selectedTheme.getCustomization().fontFamily
                                                ),
                                                color = selectedTheme.textColorPrimary,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = {
                                                rioShopInitialTab = RIO_SHOP_TAB_RECOMMENDED
                                                isRioShopVisible = true
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ShoppingCart,
                                                contentDescription = "Rio Shop 🛒",
                                                tint = selectedTheme.primaryColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        IconButton(onClick = { selectedTab = HomeTab.SEARCH }) {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = "Buscar",
                                                tint = selectedTheme.textColorPrimary
                                            )
                                        }
                                        // Botón para abrir el Sidebar / Panel Lateral desde el lado DERECHO
                                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                            Icon(
                                                imageVector = Icons.Default.Menu,
                                                contentDescription = "Abrir panel lateral",
                                                tint = selectedTheme.textColorPrimary
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = Color.Transparent
                                    )
                                )

                                // Header Status Bar (Audio Output Device Selector, Real Battery %, Clock)
                                HeaderStatusStrip(theme = selectedTheme, isChristmasActive = isChristmasActiveEffective)
                            }
                            }
                        },
                        bottomBar = {
                            Column {
                                // Mini Player displayed above Bottom Navigation
                                if (visibleSongsList.isNotEmpty() && !isMysteryTreeRoomActive) {
                                    MiniPlayer(
                                        song = currentSong,
                                        isPlaying = isPlaying,
                                        currentSeconds = 0,
                                        positionSecondsFlow = positionSecondsFlow,
                                        theme = selectedTheme,
                                        isCensored = isMysteryMode,
                                        onPlayPauseClick = { playerManager?.togglePlayPause(currentSong, selectedTheme) },
                                        onNextClick = playNextInQueue,
                                        onClick = { isFullPlayerVisible = true }
                                    )
                                }

                                // Floating Theme-Adaptive Studio Navigation Dock
                                RioBottomNavigationBar(
                                    selectedTab = selectedTab,
                                    onTabSelected = handleNavTabSelection,
                                    theme = selectedTheme,
                                    isLocked = isMysteryTreeRoomActive,
                                    onLockedTabTap = {
                                        toastState.show("🔒 Los botones están sellados... abre el cofre junto al árbol")
                                    }
                                )
                            }
                        },
                        containerColor = Color.Transparent
                    ) { paddingValues ->
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                            color = Color.Transparent
                        ) {
                            if (isMysteryTreeRoomActive) {
                                MysteryTreeRoomScreen(
                                    theme = selectedTheme,
                                    isAlreadyClaimed = achievementsState.claimedIds.contains(RioAchievementId.SECRET_MYSTERY_TREE.name),
                                    onChestOpened = {
                                        stateStore.markMysteryModeUnlocked()
                                    },
                                    onContinueAndExit = { activateMysteryMode ->
                                        stateStore.markMysteryModeUnlocked()
                                        val claimedNow = RioAchievementsManager.claimAchievement(
                                            context = context,
                                            achievement = RioAchievementId.SECRET_MYSTERY_TREE,
                                            isCurrentlyUnlocked = true
                                        )
                                        val destination = pendingMysteryDestinationTab
                                        pendingMysteryDestinationTab = null
                                        isMysteryTreeRoomActive = false
                                        if (destination != null) {
                                            selectedTab = destination
                                        }
                                        if (activateMysteryMode) {
                                            onSelectSortMode(SongSortMode.MYSTERY)
                                        } else if (claimedNow) {
                                            toastState.show("🌳 ¡Has conseguido El Misterio! +${RioAchievementId.SECRET_MYSTERY_TREE.rewardXp} XP ⭐")
                                        }
                                    }
                                )
                            } else when (selectedTab) {
                                HomeTab.HOME -> HomeContent(
                                    songs = visibleSongsList,
                                    playlists = activePlaylistsList,
                                    currentSongIndex = currentVisibleSongIndex,
                                    isPlaying = isPlaying,
                                    hasPermission = hasStoragePermission,
                                    isRefreshing = isRefreshing,
                                    userName = userName,
                                    userAvatar = userAvatar,
                                    userAvatarUri = userAvatarUri,
                                    equippedBadgeEmoji = equippedBadgeEmoji,
                                    rpgProgress = liveRpgProgress,
                                    claimableAchievementsCount = claimableAchievementsCount,
                                    onOpenLevelsClick = {
                                        achievementsInitialTab = ACHIEVEMENTS_TAB_LEVELS
                                        isAchievementsScreenVisible = true
                                    },
                                    onOpenAchievementsClick = {
                                        achievementsInitialTab = ACHIEVEMENTS_TAB_QUESTS
                                        isAchievementsScreenVisible = true
                                    },
                                    sortMode = currentSortMode,
                                    isMysteryModeUnlocked = isMysteryModeUnlocked,
                                    playbackQueue = effectiveQueue,
                                    theme = selectedTheme,
                                    isChristmasActive = isChristmasActiveEffective,
                                    showRioWrappedBanner = isRioWrappedDecemberVisible,
                                    wrappedYear = currentWrappedYear,
                                    decemberListenMs = decemberListenMs,
                                    onOpenRioWrapped = { isRioWrappedVisible = true },
                                    onRefresh = {
                                        isRefreshing = true
                                        triggerAsyncLibraryScan(true) {
                                            isRefreshing = false
                                            toastState.show("Biblioteca de música actualizada ✨")
                                        }
                                    },
                                    onRequestPermission = { permissionLauncher.launch(permissionToRequest) },
                                    onSongSelect = selectSongFromLibrary,
                                    onPlaylistClick = { playlist ->
                                        selectedPlaylistDetail = playlist
                                    },
                                    onAddToPlaylistClick = { song ->
                                        selectedSongToAddToPlaylist = song
                                    },
                                    onSongLongClick = { song ->
                                        songContextMenuPlaylist = null
                                        songForContextMenu = song
                                    },
                                    onCycleSortMode = onCycleSortMode,
                                    onSelectSortMode = onSelectSortMode
                                )

                                HomeTab.FOLDERS -> FoldersContent(
                                    folders = visibleFoldersList,
                                    theme = selectedTheme,
                                    isGridView = isFoldersGridView,
                                    onToggleViewMode = { useGrid ->
                                        isFoldersGridView = useGrid
                                        stateStore.saveFoldersGridView(useGrid)
                                    },
                                    onFolderClick = { folder ->
                                        selectedFolderDetail = folder
                                    },
                                    onCopyFolderToPlaylistClick = { folder ->
                                        val matchingSongs = visibleSongsList.filter { s ->
                                            s.folderName.equals(folder.name, ignoreCase = true) ||
                                                s.folderPath.equals(folder.path, ignoreCase = true)
                                        }.sortedBy { it.title.lowercase() }
                                        if (matchingSongs.isEmpty()) {
                                            toastState.show("Esta carpeta no tiene canciones disponibles")
                                        } else {
                                            folderPendingCopyToPlaylist = folder to matchingSongs
                                        }
                                    }
                                )

                                HomeTab.PLAYLISTS -> PlaylistsContent(
                                    playlists = activePlaylistsList,
                                    smartPlaylists = smartPlaylists,
                                    theme = selectedTheme,
                                    isGridView = isPlaylistsGridView,
                                    onToggleViewMode = { useGrid ->
                                        isPlaylistsGridView = useGrid
                                        stateStore.savePlaylistsGridView(useGrid)
                                    },
                                    onPlaylistClick = { playlist ->
                                        selectedPlaylistDetail = playlist
                                    },
                                    onCreateNewPlaylistClick = { showCreatePlaylistDialog = true },
                                    onEditPlaylistClick = { playlist ->
                                        playlistToEdit = playlist
                                    },
                                    onDeletePlaylistClick = { playlist ->
                                        playlistToDelete = playlist
                                    }
                                )

                                HomeTab.TOP_SONGS -> TopSongsContent(
                                    statsSnapshot = ListeningStatsSnapshot(),
                                    listeningStatsStore = playerManager?.listeningStatsStore,
                                    librarySongs = rawSongsList,
                                    activeCurrentSongId = currentSong.id,
                                    isPlaying = isPlaying,
                                    isCensored = isMysteryMode,
                                    theme = selectedTheme,
                                    onOpenTopSong = { song, rankedQueue ->
                                        val alreadyPlayingTarget = (currentSong.id == song.id && isPlaying)
                                        if (!alreadyPlayingTarget) {
                                            playSongWithContext(
                                                song,
                                                rankedQueue.ifEmpty { visibleSongsList },
                                                "Top Canciones",
                                                ShuffleMode.OFF,
                                                false
                                            )
                                        }
                                        isFullPlayerVisible = true
                                    },
                                    onShuffleTopSongs = { rankedQueue ->
                                        if (rankedQueue.isNotEmpty()) {
                                            playSongWithContext(
                                                rankedQueue.random(),
                                                rankedQueue,
                                                "Top Canciones",
                                                ShuffleMode.SHUFFLE,
                                                false
                                            )
                                            isFullPlayerVisible = true
                                            toastState.show("Reproduciendo Top Canciones en aleatorio")
                                        }
                                    },
                                    onSongLongClick = { song ->
                                        songContextMenuPlaylist = null
                                        songForContextMenu = song
                                    },
                                    onMissingSongTap = { entry ->
                                        toastState.show("\"${entry.title}\" ya no está en el almacenamiento del dispositivo")
                                    },
                                    onClearStatsConfirm = {
                                        playerManager?.listeningStatsStore?.clearAllStats()
                                        toastState.show("Estadísticas de escucha reiniciadas")
                                    }
                                )

                                HomeTab.SEARCH -> SearchContent(
                                    songs = visibleSongsList,
                                    searchQuery = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    selectedScope = selectedSearchScope,
                                    onScopeSelect = { selectedSearchScope = it },
                                    activeCurrentSongId = currentSong.id,
                                    activeQueueLabel = activeQueueLabel,
                                    sortMode = currentSortMode,
                                    shuffleMode = shuffleMode,
                                    theme = selectedTheme,
                                    isPlaying = isPlaying,
                                    onCycleSortMode = onCycleSortMode,
                                    onSelectSortMode = onSelectSortMode,
                                    onPlaySearchResult = { song, resultQueue, queueLabel, forceShuffle ->
                                        playSongWithContext(
                                            song,
                                            resultQueue,
                                            queueLabel,
                                            forceShuffle,
                                            queueLabel != null
                                        )
                                    },
                                    onResetQueueToLibrary = resetQueueToFullLibrary,
                                    onAddToPlaylistClick = { song ->
                                        selectedSongToAddToPlaylist = song
                                    },
                                    onSongLongClick = { song ->
                                        songContextMenuPlaylist = null
                                        songForContextMenu = song
                                    }
                                )
                            }
                        }
                    }
                    }

                    // Pantalla de Configuración (Settings Screen)
                    AnimatedVisibility(
                        visible = isSettingsScreenVisible,
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    ) {
                        CompositionLocalProvider(LocalScreenAnimationsActive provides !isThemesScreenVisible) {
                        SettingsScreen(
                            currentTheme = selectedTheme,
                            availableFolders = allScannedFoldersList, // Pass ALL scanned folders so blocked ones stay in Settings and can be unblocked!
                            blockedFolders = blockedFoldersSet,
                            seekStepSeconds = seekStepSeconds,
                            notificationControlMode = notificationControlMode,
                            isCheckingUpdates = isCheckingUpdates,
                            onCheckForUpdatesClick = triggerManualUpdateCheck,
                            onOpenBugReportClick = { openBugReport(null) },
                            onOpenThemesClick = { isThemesScreenVisible = true },
                            onBackClick = { isSettingsScreenVisible = false },
                            onProfileUpdated = { newName, newAvatar, newUri ->
                                userName = newName
                                userAvatar = newAvatar
                                userAvatarUri = newUri
                            },
                            onBlockedFoldersChanged = { updatedSet ->
                                blockedFoldersSet = updatedSet
                                stateStore.saveBlockedFolders(updatedSet)
                                toastState.show("Carpetas bloqueadas actualizadas")
                            },
                            onSeekStepChanged = { newStep ->
                                seekStepSeconds = newStep
                                stateStore.saveSeekStepSeconds(newStep)
                                playerManager?.updateSeekStepSeconds(newStep)
                            },
                            onNotificationControlModeChanged = { newMode ->
                                notificationControlMode = newMode
                                stateStore.saveNotificationControlMode(newMode)
                                playerManager?.updateNotificationControlMode(newMode)
                            },
                            onCloudBackupRestored = {
                                userName = profileManager.getUserName()
                                userAvatar = profileManager.getUserAvatar()
                                userAvatarUri = profileManager.getUserAvatarUri()
                                selectedTheme = PlayerThemeOption.entries.find { it.name == stateStore.getLastTheme() } ?: selectedTheme
                                storedPlaylists = playlistStore.getPlaylists()
                                favoriteSongIds = playlistStore.getFavoriteSongIds()
                                blockedFoldersSet = stateStore.getBlockedFolders()
                                seekStepSeconds = stateStore.getSeekStepSeconds()
                                notificationControlMode = stateStore.getNotificationControlMode()
                                playerManager?.updateSeekStepSeconds(seekStepSeconds)
                                playerManager?.updateNotificationControlMode(notificationControlMode)
                                playerManager?.equalizerManager?.reloadFromPrefs()
                                playerManager?.listeningStatsStore?.reloadFromDisk()
                                toastState.show(
                                    tr(
                                        currentAppLanguage,
                                        "Copia restaurada desde Google Drive",
                                        "Backup restored from Google Drive"
                                    )
                                )
                            }
                        )
                        }
                    }

                    // Pantalla Dedicada para Personalización de Temas
                    AnimatedVisibility(
                        visible = isThemesScreenVisible,
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    ) {
                        ThemesScreen(
                            currentTheme = selectedTheme,
                            onThemeSelect = { selectedTheme = it },
                            onBackClick = { isThemesScreenVisible = false },
                            onOpenRioShop = {
                                isThemesScreenVisible = false
                                achievementsInitialTab = ACHIEVEMENTS_TAB_QUESTS
                                isAchievementsScreenVisible = true
                            },
                            onOpenLevels = {
                                isThemesScreenVisible = false
                                achievementsInitialTab = ACHIEVEMENTS_TAB_LEVELS
                                isAchievementsScreenVisible = true
                            }
                        )
                    }

                    // Pantalla Dedicada para Temporadas del Año (Navidad, etc.)
                    AnimatedVisibility(
                        visible = isSeasonsScreenVisible,
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    ) {
                        SeasonsScreen(
                            currentTheme = selectedTheme,
                            isSnowEnabled = isSnowEnabled,
                            onSnowEnabledChanged = { enabled ->
                                isSnowEnabled = enabled
                                stateStore.saveSnowEffectEnabled(enabled)
                            },
                            isChristmasPlaylistIconsEnabled = isChristmasPlaylistIconsEnabled,
                            onChristmasPlaylistIconsChanged = { enabled ->
                                isChristmasPlaylistIconsEnabled = enabled
                                stateStore.saveChristmasPlaylistIconsEnabled(enabled)
                            },
                            isChristmasFolderIconsEnabled = isChristmasFolderIconsEnabled,
                            onChristmasFolderIconsChanged = { enabled ->
                                isChristmasFolderIconsEnabled = enabled
                                stateStore.saveChristmasFolderIconsEnabled(enabled)
                            },
                            onChristmasMasterChanged = { masterEnabled ->
                                isChristmasMasterEnabled = masterEnabled
                                stateStore.saveChristmasMasterEnabled(masterEnabled)
                            },
                            onBackClick = { isSeasonsScreenVisible = false }
                        )
                    }

                    // Pantalla Dedicada Rio Shop 🛒 (Catálogo de Recompensas y Desbloqueables)
                    AnimatedVisibility(
                        visible = isRioShopVisible,
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    ) {
                        RioShopScreen(
                            currentTheme = selectedTheme,
                            onBackClick = { isRioShopVisible = false },
                            statsSnapshot = liveListeningStats,
                            playlistsCount = storedPlaylists.size,
                            favoritesCount = favoriteSongIds.size,
                            initialTab = rioShopInitialTab,
                            onApplyTheme = { newTheme ->
                                selectedTheme = newTheme
                                stateStore.saveLastTheme(newTheme.name)
                                playerManager?.refreshNotificationArtwork()
                                toastState.show("Tema \"${newTheme.title}\" activado ✨")
                            },
                            onOpenAchievementsScreen = { targetTab ->
                                isRioShopVisible = false
                                achievementsInitialTab = targetTab
                                isAchievementsScreenVisible = true
                            }
                        )
                    }

                    // Ventana Independiente de Niveles RPG y Logros 🏆 (fuera de Rio Shop)
                    AnimatedVisibility(
                        visible = isAchievementsScreenVisible,
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    ) {
                        RioAchievementsScreen(
                            currentTheme = selectedTheme,
                            statsSnapshot = liveListeningStats,
                            playlistsCount = storedPlaylists.size,
                            favoritesCount = favoriteSongIds.size,
                            initialTab = achievementsInitialTab,
                            onApplyTheme = { newTheme ->
                                selectedTheme = newTheme
                                stateStore.saveLastTheme(newTheme.name)
                                playerManager?.refreshNotificationArtwork()
                                toastState.show("Tema \"${newTheme.title}\" activado ✨")
                            },
                            onBackClick = { isAchievementsScreenVisible = false }
                        )
                    }

                    // Experiencia Rio Wrapped (Edición Diciembre)
                    AnimatedVisibility(
                        visible = isRioWrappedVisible,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        RioWrappedScreen(
                            statsSnapshot = liveListeningStats,
                            librarySongs = rawSongsList,
                            userName = userName,
                            currentTheme = selectedTheme,
                            onPlaySongClick = { song ->
                                isRioWrappedVisible = false
                                selectSongFromLibrary(song)
                                isFullPlayerVisible = true
                            },
                            onBackClick = { isRioWrappedVisible = false }
                        )
                    }



                    // Pantalla de Buscador y Descargador MP3 (Audio Downloader Screen)
                    AnimatedVisibility(
                        visible = isDownloaderScreenVisible,
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    ) {
                        AudioDownloaderScreen(
                            currentTheme = selectedTheme,
                            playerManager = playerManager,
                            playlists = activePlaylistsList,
                            onSaveOnlineTrackToPlaylist = { track, targetPlaylist ->
                                onlinePlaylistStore?.saveFromDownloadableTrack(track)
                                if (targetPlaylist.id == "favorites") {
                                    val updatedFavs = favoriteSongIds + track.id
                                    favoriteSongIds = updatedFavs
                                    playlistStore.saveFavoriteSongIds(updatedFavs)
                                } else {
                                    val updatedList = storedPlaylists.map { p ->
                                        if (p.id == targetPlaylist.id) {
                                            if (p.songIds.contains(track.id)) p
                                            else {
                                                val newIds = p.songIds + track.id
                                                p.copy(songIds = newIds, songCount = newIds.size)
                                            }
                                        } else p
                                    }
                                    storedPlaylists = updatedList
                                    playlistStore.savePlaylists(updatedList)
                                }
                            },
                            onRemoveOnlineTrackFromPlaylist = { trackId, targetPlaylist ->
                                var nextFavs = favoriteSongIds
                                var nextPlaylists = storedPlaylists
                                if (targetPlaylist.id == "favorites") {
                                    nextFavs = favoriteSongIds - trackId
                                    favoriteSongIds = nextFavs
                                    playlistStore.saveFavoriteSongIds(nextFavs)
                                } else {
                                    nextPlaylists = storedPlaylists.map { p ->
                                        if (p.id == targetPlaylist.id) {
                                            val newIds = p.songIds.filterNot { it == trackId }
                                            p.copy(songIds = newIds, songCount = newIds.size)
                                        } else p
                                    }
                                    storedPlaylists = nextPlaylists
                                    playlistStore.savePlaylists(nextPlaylists)
                                }
                                pruneUnusedOnlineTracks(nextPlaylists, nextFavs)
                            },
                            onCreatePlaylistAndAddOnlineTrack = { id, name, description, gradient, coverPath, track ->
                                onlinePlaylistStore?.saveFromDownloadableTrack(track)
                                val newPlaylist = Playlist(
                                    id = id,
                                    name = name,
                                    description = description,
                                    songCount = 1,
                                    gradientColors = gradient,
                                    songIds = listOf(track.id),
                                    coverImagePath = coverPath,
                                    onlineSongCount = 1
                                )
                                val updatedList = storedPlaylists + newPlaylist
                                storedPlaylists = updatedList
                                playlistStore.savePlaylists(updatedList)
                            },
                            onOpenPlaylistsClick = {
                                isDownloaderScreenVisible = false
                                selectedTab = HomeTab.PLAYLISTS
                            },
                            onBackClick = { isDownloaderScreenVisible = false },
                            onReportBugClick = { problem -> openBugReport(problem) },
                            onDownloadCompleted = {
                                isRefreshing = true
                                triggerAsyncLibraryScan(true) {
                                    isRefreshing = false
                                }
                            }
                        )
                    }

                    // Pantalla de Apps Relacionadas
                    AnimatedVisibility(
                        visible = isRelatedAppsScreenVisible,
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    ) {
                        RelatedAppsScreen(
                            currentTheme = selectedTheme,
                            hasUpdateAvailable = availableUpdateRelease != null,
                            onUpdateClick = {
                                if (availableUpdateRelease != null) {
                                    showUpdateDialog = true
                                } else {
                                    triggerManualUpdateCheck()
                                }
                            },
                            onBackClick = { isRelatedAppsScreenVisible = false }
                        )
                    }

                    // Pantalla Completa "Acerca de" (About Screen)
                    AnimatedVisibility(
                        visible = isAboutScreenVisible,
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    ) {
                        AboutScreen(
                            currentTheme = selectedTheme,
                            onBackClick = { isAboutScreenVisible = false },
                            isCheckingUpdates = isCheckingUpdates,
                            onCheckForUpdatesClick = triggerManualUpdateCheck,
                            onReportBugClick = { openBugReport(null) }
                        )
                    }

                    // Pantalla Completa Dedicada para Detalle de Carpeta
                    AnimatedVisibility(
                        visible = selectedFolderDetail != null,
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    ) {
                        selectedFolderDetail?.let { folder ->
                            val folderSongs = remember(folder, visibleSongsList) {
                                visibleSongsList.filter { s ->
                                    s.folderName.equals(folder.name, ignoreCase = true) ||
                                            s.folderPath.equals(folder.path, ignoreCase = true)
                                }.ifEmpty { visibleSongsList }
                            }
                            val folderQueueLabel = "Carpeta: ${folder.name}"
                            CompositionLocalProvider(LocalScreenAnimationsActive provides (!isFullPlayerVisible && !isEqualizerScreenVisible)) {
                            FolderDetailScreen(
                                folder = folder,
                                songs = folderSongs,
                                isPlaying = isPlaying,
                                currentPositionSeconds = 0,
                                positionSecondsFlow = positionSecondsFlow,
                                theme = selectedTheme,
                                sortMode = currentSortMode,
                                activeCurrentSong = currentSong,
                                onBackClick = { selectedFolderDetail = null },
                                onSongSelect = { song ->
                                    playSongWithContext(
                                        song,
                                        folderSongs,
                                        folderQueueLabel,
                                        null,
                                        true
                                    )
                                },
                                onPlayAllSequentialClick = { list ->
                                    if (list.isNotEmpty()) {
                                        playSongWithContext(
                                            list.first(),
                                            list,
                                            folderQueueLabel,
                                            ShuffleMode.OFF,
                                            false
                                        )
                                        toastState.show("Reproduciendo carpeta (${list.size} temas)")
                                    }
                                },
                                onShufflePlayClick = { list ->
                                    if (list.isNotEmpty()) {
                                        playSongWithContext(
                                            list.random(),
                                            list,
                                            folderQueueLabel,
                                            ShuffleMode.SHUFFLE,
                                            false
                                        )
                                        toastState.show("Reproduciendo carpeta en aleatorio (${list.size} temas)")
                                    }
                                },
                                onSearchInFolderClick = {
                                    selectedSearchScope = SearchScope.FOLDER
                                    searchQuery = folder.name
                                    selectedFolderDetail = null
                                    selectedTab = HomeTab.SEARCH
                                },
                                onPlayPauseToggle = { playerManager?.togglePlayPause(currentSong, selectedTheme) },
                                onNextClick = playNextInQueue,
                                onMiniPlayerClick = { isFullPlayerVisible = true },
                                onAddToPlaylistClick = { song ->
                                    selectedSongToAddToPlaylist = song
                                },
                                onCopyFolderToPlaylistClick = { orderedSongs ->
                                    if (orderedSongs.isEmpty()) {
                                        toastState.show("Esta carpeta no tiene canciones disponibles")
                                    } else {
                                        folderPendingCopyToPlaylist = folder to orderedSongs
                                    }
                                },
                                onSongLongClick = { song ->
                                    songContextMenuPlaylist = null
                                    songForContextMenu = song
                                },
                                onCycleSortMode = onCycleSortMode
                            )
                            }
                        }
                    }

                    // Pantalla Completa Dedicada para Detalle de Playlist (Flagship Redesign)
                    AnimatedVisibility(
                        visible = selectedPlaylistDetail != null,
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    ) {
                        selectedPlaylistDetail?.let { targetPlaylist ->
                            val playlist = activePlaylistsList.find { it.id == targetPlaylist.id }
                                ?: smartPlaylists.find { it.id == targetPlaylist.id }
                                ?: targetPlaylist
                            val playlistSongs = remember(playlist, visibleSongsList, favoriteSongIds, onlineSongsById) {
                                if (playlist.isSmart) {
                                    val byId = visibleSongsList.associateBy { it.id }
                                    playlist.songIds.mapNotNull { id -> byId[id] ?: onlineSongsById[id] }
                                } else {
                                    val idsSet = if (playlist.id == "favorites") favoriteSongIds else playlist.songIds.toHashSet()
                                    val localMatches = visibleSongsList.filter { idsSet.contains(it.id) }
                                    val localIdSet = localMatches.mapTo(HashSet()) { it.id }
                                    val orderedOnlineIds = if (playlist.id == "favorites") favoriteSongIds.toList() else playlist.songIds
                                    val onlineMatches = orderedOnlineIds.mapNotNull { id ->
                                        if (!localIdSet.contains(id)) onlineSongsById[id] else null
                                    }.distinctBy { it.id }
                                    localMatches + onlineMatches
                                }
                            }

                            val playlistDisplayLabel = "Playlist: ${cleanPlaylistDisplayName(playlist.name, selectedTheme)}"
                            val playSelectedFromPlaylist: (Song, List<Song>, ShuffleMode?) -> Unit = { chosenSong, allInPlaylist, forcedShuffle ->
                                if (chosenSong.isExternalOnlyOnline) {
                                    openExternalOnlineSong(chosenSong)
                                } else {
                                    val playableQueue = allInPlaylist.filterNot { it.isExternalOnlyOnline }
                                    if (chosenSong.isOnline) {
                                        val netCheck = NetworkUsageManager.checkNetworkAllowed(context)
                                        if (netCheck is NetworkAccessDecision.Blocked) {
                                            toastState.show(NetworkUsageManager.getBlockedMessage(context, netCheck.reason), durationMs = 3600L)
                                        } else {
                                            scope.launch {
                                                val rawStream = chosenSong.streamUrl.orEmpty()
                                                val resolved = if (rawStream.isNotBlank()) {
                                                    MusicCatalogDownloaderEngine.fetchDirectAudioStream(rawStream)
                                                } else null
                                                val readySong = if (resolved != null && resolved.url.startsWith("http")) {
                                                    chosenSong.copy(
                                                        streamUrl = resolved.url,
                                                        durationSeconds = resolved.durationSeconds
                                                            ?.takeIf { it > 0 }
                                                            ?: chosenSong.durationSeconds
                                                    )
                                                } else chosenSong
                                                val readyQueue = playableQueue.map { if (it.id == readySong.id) readySong else it }
                                                    .ifEmpty { listOf(readySong) }
                                                playSongWithContext(
                                                    readySong,
                                                    readyQueue,
                                                    playlistDisplayLabel,
                                                    forcedShuffle,
                                                    false
                                                )
                                            }
                                        }
                                    } else {
                                        playSongWithContext(
                                            chosenSong,
                                            playableQueue.ifEmpty { listOf(chosenSong) },
                                            playlistDisplayLabel,
                                            forcedShuffle,
                                            false
                                        )
                                    }
                                }
                            }
                            CompositionLocalProvider(LocalScreenAnimationsActive provides (!isFullPlayerVisible && !isEqualizerScreenVisible)) {
                            PlaylistDetailScreen(
                                playlist = playlist,
                                songs = playlistSongs,
                                isPlaying = isPlaying,
                                currentPositionSeconds = 0,
                                positionSecondsFlow = positionSecondsFlow,
                                theme = selectedTheme,
                                sortMode = currentSortMode,
                                activeCurrentSong = currentSong,
                                onBackClick = { selectedPlaylistDetail = null },
                                onSongSelect = { song ->
                                    playSelectedFromPlaylist(song, playlistSongs, null)
                                },
                                onShufflePlayClick = { list ->
                                    val playable = list.filterNot { it.isExternalOnlyOnline }
                                    if (playable.isNotEmpty()) {
                                        playSelectedFromPlaylist(playable.random(), list, ShuffleMode.SHUFFLE)
                                        toastState.show("Reproduciendo playlist en aleatorio (${playable.size} temas)")
                                    } else if (list.isNotEmpty()) {
                                        openExternalOnlineSong(list.random())
                                    }
                                },
                                onEditPlaylistClick = { playlistToEdit = playlist },
                                onDeletePlaylistClick = { playlistToDelete = playlist },
                                onAddSongsClick = { playlistForAddSongs = playlist },
                                onRemoveSongClick = { songToRemove ->
                                    var nextFavs = favoriteSongIds
                                    if (playlist.id == "favorites") {
                                        nextFavs = favoriteSongIds - songToRemove.id
                                        favoriteSongIds = nextFavs
                                        playlistStore.saveFavoriteSongIds(nextFavs)
                                    }
                                    val updatedList = storedPlaylists.map { p ->
                                        if (p.id == playlist.id) {
                                            val newIds = p.songIds.filterNot { it == songToRemove.id }
                                            p.copy(songIds = newIds, songCount = newIds.size)
                                        } else p
                                    }
                                    storedPlaylists = updatedList
                                    playlistStore.savePlaylists(updatedList)
                                    if (songToRemove.isOnline) {
                                        pruneUnusedOnlineTracks(updatedList, nextFavs)
                                    }
                                    val removedTitle = if (isMysteryMode) "Canción Sorpresa" else songToRemove.title
                                    toastState.show("\"$removedTitle\" quitada de la playlist")
                                },
                                onPlayPauseToggle = { playerManager?.togglePlayPause(currentSong, selectedTheme) },
                                onNextClick = playNextInQueue,
                                onMiniPlayerClick = { isFullPlayerVisible = true },
                                onSongLongClick = { song ->
                                    songContextMenuPlaylist = playlist
                                    songForContextMenu = song
                                },
                                onCycleSortMode = onCycleSortMode
                            )
                            }
                        }
                    }

                    // Full Screen Player Modal with Slide In Animation (Placed LAST to ensure it renders on top of all screens!)
                    AnimatedVisibility(
                        visible = isFullPlayerVisible,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        CompositionLocalProvider(LocalScreenAnimationsActive provides !isEqualizerScreenVisible) {
                        MusicPlayerScreen(
                            songs = effectiveQueue,
                            currentSongIndex = safeQueueIndex,
                            isPlaying = isPlaying,
                            visualizerEngine = visualizerEngine,
                            currentPositionSeconds = 0,
                            positionSecondsFlow = positionSecondsFlow,
                            shuffleMode = shuffleMode,
                            repeatState = repeatMode,
                            playbackSpeed = playbackSpeed,
                            seekStepSeconds = seekStepSeconds,
                            useFullControlsLayout = (notificationControlMode != PlaybackStateStore.NOTIFICATION_MODE_MODES),
                            segmentStartSeconds = segmentStartSeconds,
                            segmentEndSeconds = segmentEndSeconds,
                            currentTheme = selectedTheme,
                            isCensored = isMysteryMode,
                            isMysteryModeUnlocked = isMysteryModeUnlocked,
                            favoriteSongIds = favoriteSongIds,
                            queueSourceLabel = activeQueueLabel,
                            onResetQueueToLibrary = if (activeQueueLabel != null) resetQueueToFullLibrary else null,
                            onBackClick = { isFullPlayerVisible = false },
                            onPlayPauseToggle = { playerManager?.togglePlayPause(currentSong, selectedTheme) },
                            onSeek = { seconds -> playerManager?.seekToSeconds(seconds) },
                            positionMsProvider = { playerManager?.getCurrentPositionMs() ?: 0L },
                            onSeekMillis = { ms -> playerManager?.seekToMillis(ms) },
                            onPreviousClick = playPreviousInQueue,
                            onNextClick = playNextInQueue,
                            onSongSelect = playAtQueueIndex,
                            onShuffleToggle = {
                                applyShuffleMode(shuffleMode.next(includeMystery = isMysteryModeUnlocked))
                            },
                            onPlaybackSpeedChange = { newSpeed ->
                                val clamped = newSpeed.coerceIn(0.5f, 10.0f)
                                playbackSpeed = clamped
                                stateStore.savePlaybackSpeed(clamped)
                                playerManager?.setPlaybackSpeed(clamped)
                            },
                            onFavoriteToggle = { song, isFav ->
                                val updated = if (isFav) favoriteSongIds + song.id else favoriteSongIds - song.id
                                favoriteSongIds = updated
                                playlistStore.saveFavoriteSongIds(updated)
                            },
                            onAddToPlaylistClick = { song ->
                                isFullPlayerVisible = false
                                selectedSongToAddToPlaylist = song
                            },
                            onOpenEqualizerClick = {
                                isEqualizerScreenVisible = true
                            },
                            onMichDevVinylChanged = {
                                playerManager?.refreshNotificationArtwork()
                            },
                            onOpenRioShop = {
                                isFullPlayerVisible = false
                                isRioShopVisible = true
                            },
                            onOpenCarModeClick = {
                                isCarModeVisible = true
                            },
                            onEditSongMetadataClick = { song ->
                                songToEditMetadata = song
                            },
                            onCutRingtoneClick = { song ->
                                songToCutRingtone = song
                            },
                            onRepeatToggle = {
                                val nextMode = when (repeatMode) {
                                    RepeatState.OFF -> RepeatState.ALL
                                    RepeatState.ALL -> RepeatState.ONE
                                    RepeatState.ONE -> RepeatState.SEGMENT
                                    RepeatState.SEGMENT -> RepeatState.OFF
                                }
                                repeatMode = nextMode
                                stateStore.saveRepeatMode(nextMode.name)
                                playerManager?.updatePlaybackModes(
                                    repeatMode = nextMode.name,
                                    isShuffle = (shuffleMode != ShuffleMode.OFF),
                                    isCensored = isMysteryMode
                                )
                                if (currentSong.id.isNotEmpty()) {
                                    val isSeg = (nextMode == RepeatState.SEGMENT)
                                    stateStore.saveSongSegmentConfig(currentSong.id, isSeg, segmentStartSeconds, segmentEndSeconds)
                                }
                            },
                            onSegmentLoopChange = { enabled, start, end ->
                                segmentStartSeconds = start
                                segmentEndSeconds = end
                                stateStore.saveSegmentStartSeconds(start)
                                stateStore.saveSegmentEndSeconds(end)
                                if (currentSong.id.isNotEmpty()) {
                                    stateStore.saveSongSegmentConfig(currentSong.id, enabled, start, end)
                                }
                                if (enabled) {
                                    repeatMode = RepeatState.SEGMENT
                                    stateStore.saveRepeatMode(RepeatState.SEGMENT.name)
                                } else {
                                    if (repeatMode == RepeatState.SEGMENT) {
                                        repeatMode = RepeatState.OFF
                                        stateStore.saveRepeatMode(RepeatState.OFF.name)
                                    }
                                }
                            }
                        )
                        }
                    }

                    // Pantalla de Ecualizador Completa (Equalizer Overlay - Renders on top of Full Player!)
                    AnimatedVisibility(
                        visible = isEqualizerScreenVisible,
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    ) {
                        EqualizerScreen(
                            currentTheme = selectedTheme,
                            equalizerManager = playerManager?.equalizerManager,
                            onBackClick = { isEqualizerScreenVisible = false }
                        )
                    }

                    // Dialog para Importar Canción (.riosong recibido desde mensajería / archivos)
                    if (pendingImportedSongPackage != null) {
                        ImportSongPackageDialog(
                            songPackage = pendingImportedSongPackage,
                            availableFolders = allScannedFoldersList,
                            theme = selectedTheme,
                            isImporting = isImportingSongPackage,
                            onDismiss = {
                                if (!isImportingSongPackage) {
                                    onConsumeImportedSongPackage()
                                }
                            },
                            onConfirmImport = { targetFolder ->
                                isImportingSongPackage = true
                                val pkgToImport = pendingImportedSongPackage
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        SongPackageIO.extractSongToFolder(
                                            context = context,
                                            pkg = pkgToImport,
                                            targetFolder = targetFolder
                                        )
                                    }
                                    isImportingSongPackage = false
                                    onConsumeImportedSongPackage()
                                    if (result.success) {
                                        val refreshed = withContext(Dispatchers.IO) {
                                            repository.scanLocalAudioFiles()
                                        }
                                        rawSongsList = refreshed
                                        toastState.show(
                                            "\"${result.savedFileName}\" importada en /${result.savedFolderDisplay}"
                                        )
                                    } else {
                                        val errMsg = result.errorMessage ?: "No se pudo importar la canción"
                                        val problem = BugReportManager.recordProblem(
                                            context = context,
                                            category = ProblemCategory.FILE_OR_IMPORT,
                                            severity = ProblemSeverity.INFO_WARNING,
                                            titleEs = "Error al importar .riosong",
                                            titleEn = "Failed to import .riosong",
                                            summaryEs = errMsg,
                                            summaryEn = errMsg,
                                            technicalDetails = "Operation: ExtractRioSong\nError: $errMsg"
                                        )
                                        showErrorToastWithReport(errMsg, problem)
                                    }
                                }
                            }
                        )
                    }

                    // Dialog para Importar Perfil de Ecualizador (.rioeq recibido desde mensajería / archivos)
                    if (pendingImportedEqProfile != null) {
                        ImportEqualizerProfileDialog(
                            profile = pendingImportedEqProfile,
                            theme = selectedTheme,
                            alreadyExistsCheck = { name ->
                                playerManager?.equalizerManager?.hasCustomProfileWithName(name) == true
                            },
                            onDismiss = onConsumeImportedEqProfile,
                            onConfirmImport = { finalName ->
                                val saved = playerManager?.equalizerManager?.importCustomProfile(
                                    profile = pendingImportedEqProfile.copy(name = finalName),
                                    applyImmediately = true
                                )
                                onConsumeImportedEqProfile()
                                isEqualizerScreenVisible = true
                                toastState.show(
                                    "Perfil EQ \"${saved?.name ?: finalName}\" importado y aplicado"
                                )
                            }
                        )
                    }

                    // Dialog para Copiar Carpeta a una Nueva Playlist o a una Playlist Existente
                    folderPendingCopyToPlaylist?.let { (sourceFolder, sourceSongs) ->
                        CopyFolderToPlaylistDialog(
                            folder = sourceFolder,
                            folderSongs = sourceSongs,
                            existingPlaylists = storedPlaylists,
                            theme = selectedTheme,
                            onDismiss = { folderPendingCopyToPlaylist = null },
                            onCreateNewPlaylistFromFolder = {
                                folderPendingCopyToPlaylist = null
                                folderForNewPlaylistEditor = sourceFolder to sourceSongs
                            },
                            onCopyIntoExistingPlaylist = { targetPlaylist ->
                                val (updatedPlaylist, addedCount) = PlaylistStore.mergeFolderSongsIntoPlaylist(
                                    playlist = targetPlaylist,
                                    folderSongs = sourceSongs
                                )
                                if (addedCount > 0) {
                                    val updatedList = storedPlaylists.map { p ->
                                        if (p.id == targetPlaylist.id) updatedPlaylist else p
                                    }
                                    storedPlaylists = updatedList
                                    playlistStore.savePlaylists(updatedList)
                                    if (selectedPlaylistDetail?.id == targetPlaylist.id) {
                                        selectedPlaylistDetail = updatedPlaylist
                                    }
                                    val songWord = if (addedCount == 1) "canción" else "canciones"
                                    toastState.show("Se agregaron $addedCount $songWord de \"${sourceFolder.name}\" a \"${targetPlaylist.name}\" ✨")
                                } else {
                                    toastState.show("Todas las canciones de \"${sourceFolder.name}\" ya estaban en \"${targetPlaylist.name}\"")
                                }
                                folderPendingCopyToPlaylist = null
                            }
                        )
                    }

                    // Dialog Unificado para Crear o Editar Playlist (incluye portada imagen/GIF y creación desde carpeta)
                    if (showCreatePlaylistDialog || playlistToEdit != null || folderForNewPlaylistEditor != null) {
                        val editingTarget = playlistToEdit
                        val folderSource = if (editingTarget == null) folderForNewPlaylistEditor else null
                        PlaylistEditorDialog(
                            existingPlaylist = editingTarget,
                            theme = selectedTheme,
                            initialName = folderSource?.first?.name.orEmpty(),
                            initialDescription = folderSource?.let { (f, list) ->
                                val label = if (list.size == 1) "1 canción" else "${list.size} canciones"
                                "Basada en la carpeta ${f.name} ($label)"
                            }.orEmpty(),
                            sourceBannerText = folderSource?.let { (f, list) ->
                                val label = if (list.size == 1) "1 canción" else "${list.size} canciones"
                                "📁 Se copiarán $label de \"${f.name}\" a esta nueva playlist"
                            },
                            onDismiss = {
                                showCreatePlaylistDialog = false
                                playlistToEdit = null
                                folderForNewPlaylistEditor = null
                            },
                            onSave = { id, name, description, gradient, coverPath ->
                                if (editingTarget != null) {
                                    val updatedList = storedPlaylists.map { p ->
                                        if (p.id == editingTarget.id) {
                                            p.copy(
                                                name = name,
                                                description = description,
                                                gradientColors = gradient,
                                                coverImagePath = coverPath
                                            )
                                        } else p
                                    }
                                    storedPlaylists = updatedList
                                    playlistStore.savePlaylists(updatedList)
                                    if (selectedPlaylistDetail?.id == editingTarget.id) {
                                        selectedPlaylistDetail = updatedList.find { it.id == editingTarget.id }
                                    }
                                    playlistToEdit = null
                                    toastState.show("Playlist \"$name\" actualizada")
                                } else if (folderSource != null) {
                                    val newPlaylist = PlaylistStore.buildPlaylistFromFolder(
                                        id = id,
                                        name = name,
                                        description = description,
                                        folderSongs = folderSource.second,
                                        gradientColors = gradient,
                                        coverImagePath = coverPath
                                    )
                                    val updatedList = storedPlaylists + newPlaylist
                                    storedPlaylists = updatedList
                                    playlistStore.savePlaylists(updatedList)
                                    folderForNewPlaylistEditor = null
                                    showCreatePlaylistDialog = false
                                    selectedFolderDetail = null
                                    selectedPlaylistDetail = newPlaylist
                                    toastState.show("Playlist \"$name\" creada con ${newPlaylist.songIds.size} canciones 📁✨")
                                } else {
                                    val newPlaylist = Playlist(
                                        id = id,
                                        name = name,
                                        description = description,
                                        songCount = 0,
                                        gradientColors = gradient,
                                        songIds = emptyList(),
                                        coverImagePath = coverPath
                                    )
                                    val updatedList = storedPlaylists + newPlaylist
                                    storedPlaylists = updatedList
                                    playlistStore.savePlaylists(updatedList)
                                    showCreatePlaylistDialog = false
                                    toastState.show("Playlist \"$name\" creada")
                                }
                            }
                        )
                    }

                    // Dialog de Confirmación para Eliminar Playlist
                    playlistToDelete?.let { targetToDelete ->
                        DeletePlaylistConfirmDialog(
                            playlist = targetToDelete,
                            theme = selectedTheme,
                            onDismiss = { playlistToDelete = null },
                            onConfirmDelete = {
                                AvatarStorageManager.deletePlaylistCover(targetToDelete.coverImagePath)
                                val updatedList = storedPlaylists.filterNot { it.id == targetToDelete.id }
                                storedPlaylists = updatedList
                                playlistStore.savePlaylists(updatedList)
                                pruneUnusedOnlineTracks(updatedList, favoriteSongIds)
                                if (selectedPlaylistDetail?.id == targetToDelete.id) {
                                    selectedPlaylistDetail = null
                                }
                                val deletedName = cleanPlaylistDisplayName(targetToDelete.name, selectedTheme)
                                playlistToDelete = null
                                toastState.show("Playlist \"$deletedName\" eliminada")
                            }
                        )
                    }

                    // BottomSheet para Gestionar (Añadir/Quitar) Múltiples Canciones en una Playlist
                    playlistForAddSongs?.let { targetPlaylist ->
                        val liveTarget = activePlaylistsList.find { it.id == targetPlaylist.id } ?: targetPlaylist
                        val initialIds = if (liveTarget.id == "favorites") {
                            favoriteSongIds
                        } else {
                            liveTarget.songIds.toSet()
                        }
                        PlaylistAddSongsSheet(
                            playlist = liveTarget,
                            allSongs = allManageableSongsList,
                            currentSongIds = initialIds,
                            theme = selectedTheme,
                            isCensored = isMysteryMode,
                            onDismiss = { playlistForAddSongs = null },
                            onSaveSelection = { selectedIdsSet ->
                                var nextFavs = favoriteSongIds
                                if (liveTarget.id == "favorites") {
                                    nextFavs = selectedIdsSet
                                    favoriteSongIds = selectedIdsSet
                                    playlistStore.saveFavoriteSongIds(selectedIdsSet)
                                }
                                val orderedIds = selectedIdsSet.toList()
                                val updatedList = storedPlaylists.map { p ->
                                    if (p.id == liveTarget.id) {
                                        p.copy(
                                            songIds = orderedIds,
                                            songCount = orderedIds.size
                                        )
                                    } else p
                                }
                                storedPlaylists = updatedList
                                playlistStore.savePlaylists(updatedList)
                                pruneUnusedOnlineTracks(updatedList, nextFavs)
                                playlistForAddSongs = null
                                toastState.show("Lista actualizada (${orderedIds.size} canciones)")
                            }
                        )
                    }

                    // BottomSheet de Opciones Extra al dejar presionada cualquier canción
                    songForContextMenu?.let { targetSong ->
                        val activePlaylistCtx = songContextMenuPlaylist
                        val isFav = favoriteSongIds.contains(targetSong.id)
                        SongLongPressOptionsSheet(
                            song = targetSong,
                            isFavorite = isFav,
                            theme = selectedTheme,
                            isCensored = isMysteryMode,
                            showRemoveFromPlaylist = activePlaylistCtx != null,
                            onDismiss = {
                                songForContextMenu = null
                                songContextMenuPlaylist = null
                            },
                            onPlayNextClick = {
                                songForContextMenu = null
                                songContextMenuPlaylist = null
                                playSongNextInQueue(targetSong)
                            },
                            onAddToPlaylistClick = {
                                songForContextMenu = null
                                songContextMenuPlaylist = null
                                selectedSongToAddToPlaylist = targetSong
                            },
                            onRemoveFromPlaylistClick = activePlaylistCtx?.let { pl ->
                                {
                                    songForContextMenu = null
                                    songContextMenuPlaylist = null
                                    var nextFavs = favoriteSongIds
                                    if (pl.id == "favorites") {
                                        nextFavs = favoriteSongIds - targetSong.id
                                        favoriteSongIds = nextFavs
                                        playlistStore.saveFavoriteSongIds(nextFavs)
                                    }
                                    val updatedList = storedPlaylists.map { p ->
                                        if (p.id == pl.id) {
                                            val newIds = p.songIds.filterNot { it == targetSong.id }
                                            p.copy(songIds = newIds, songCount = newIds.size)
                                        } else p
                                    }
                                    storedPlaylists = updatedList
                                    playlistStore.savePlaylists(updatedList)
                                    if (targetSong.isOnline) {
                                        pruneUnusedOnlineTracks(updatedList, nextFavs)
                                    }
                                    val removedTitle = if (isMysteryMode) "Canción Sorpresa" else targetSong.title
                                    toastState.show("\"$removedTitle\" quitada de la playlist")
                                }
                            },
                            onToggleFavoriteClick = {
                                val nextFav = !isFav
                                val updatedFavs = if (nextFav) favoriteSongIds + targetSong.id else favoriteSongIds - targetSong.id
                                favoriteSongIds = updatedFavs
                                playlistStore.saveFavoriteSongIds(updatedFavs)
                                val favTitle = if (isMysteryMode) "Canción Sorpresa" else targetSong.title
                                toastState.show(if (nextFav) "Añadida \"$favTitle\" a Favoritos" else "\"$favTitle\" quitada de Favoritos")
                            },
                            onEditMetadataClick = {
                                songForContextMenu = null
                                songContextMenuPlaylist = null
                                songToEditMetadata = targetSong
                            },
                            onCutRingtoneClick = {
                                songForContextMenu = null
                                songContextMenuPlaylist = null
                                songToCutRingtone = targetSong
                            },
                            onRenameClick = {
                                songForContextMenu = null
                                songContextMenuPlaylist = null
                                songToRename = targetSong
                            },
                            onCopyToClick = {
                                songForContextMenu = null
                                songContextMenuPlaylist = null
                                songToCopy = targetSong
                            },
                            onShareAudioClick = {
                                songForContextMenu = null
                                songContextMenuPlaylist = null
                                scope.launch {
                                    val shareRes = withContext(Dispatchers.IO) {
                                        SongFileManager.shareOriginalAudioFile(context, targetSong)
                                    }
                                    if (!shareRes.success && !shareRes.errorMessage.isNullOrBlank()) {
                                        toastState.show(shareRes.errorMessage)
                                    }
                                }
                            },
                            onShareRioSongClick = {
                                songForContextMenu = null
                                songContextMenuPlaylist = null
                                scope.launch {
                                    val (pkgFile, err) = withContext(Dispatchers.IO) {
                                        SongPackageIO.createSongPackageFile(
                                            context = context,
                                            song = targetSong,
                                            sharedBy = userName
                                        )
                                    }
                                    if (pkgFile != null) {
                                        val res = SongPackageIO.launchShareChooserForPackage(context, pkgFile, targetSong.title)
                                        if (!res.success && !res.errorMessage.isNullOrBlank()) {
                                            toastState.show(res.errorMessage)
                                        }
                                    } else {
                                        toastState.show(err ?: "No se pudo preparar el archivo .riosong")
                                    }
                                }
                            },
                            onDetailsClick = {
                                songForContextMenu = null
                                songContextMenuPlaylist = null
                                songForFileDetails = targetSong
                            },
                            onDeleteFileClick = {
                                songForContextMenu = null
                                songContextMenuPlaylist = null
                                songToDelete = targetSong
                            }
                        )
                    }

                    // Pantalla Completa de Modo Auto / Conducción (Car Mode)
                    AnimatedVisibility(
                        visible = isCarModeVisible,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        val nextCarSong = remember(effectiveQueue, safeQueueIndex) {
                            if (effectiveQueue.size > 1) {
                                effectiveQueue[(safeQueueIndex + 1) % effectiveQueue.size]
                            } else {
                                null
                            }
                        }
                        CarModeScreen(
                            song = currentSong,
                            isPlaying = isPlaying,
                            positionSecondsFlow = positionSecondsFlow,
                            fallbackPositionSeconds = 0,
                            isFavorite = favoriteSongIds.contains(currentSong.id),
                            shuffleMode = shuffleMode,
                            repeatState = repeatMode,
                            theme = selectedTheme,
                            isCensored = isMysteryMode,
                            visualizerEngine = visualizerEngine,
                            playbackSpeed = playbackSpeed,
                            nextSong = nextCarSong,
                            onSeek = { seconds -> playerManager?.seekToSeconds(seconds) },
                            onPlayPauseToggle = { playerManager?.togglePlayPause(currentSong, selectedTheme) },
                            onPreviousClick = playPreviousInQueue,
                            onNextClick = playNextInQueue,
                            onFavoriteToggle = {
                                val nextFav = !favoriteSongIds.contains(currentSong.id)
                                val updated = if (nextFav) favoriteSongIds + currentSong.id else favoriteSongIds - currentSong.id
                                favoriteSongIds = updated
                                playlistStore.saveFavoriteSongIds(updated)
                            },
                            onShuffleToggle = { applyShuffleMode(shuffleMode.next(includeMystery = isMysteryModeUnlocked)) },
                            onRepeatToggle = {
                                val nextMode = when (repeatMode) {
                                    RepeatState.OFF -> RepeatState.ALL
                                    RepeatState.ALL -> RepeatState.ONE
                                    RepeatState.ONE -> RepeatState.SEGMENT
                                    RepeatState.SEGMENT -> RepeatState.OFF
                                }
                                repeatMode = nextMode
                                stateStore.saveRepeatMode(nextMode.name)
                                playerManager?.updatePlaybackModes(
                                    repeatMode = nextMode.name,
                                    isShuffle = (shuffleMode != ShuffleMode.OFF),
                                    isCensored = (shuffleMode == ShuffleMode.MYSTERY)
                                )
                            },
                            onExitCarMode = { isCarModeVisible = false }
                        )
                    }

                    // Sheet: Editor de Metadatos y Portada Personalizada
                    songToEditMetadata?.let { editTarget ->
                        SongMetadataEditorSheet(
                            song = editTarget,
                            theme = selectedTheme,
                            onDismiss = { songToEditMetadata = null },
                            onSaved = { updatedSong ->
                                rawSongsList = rawSongsList.map { if (it.id == updatedSong.id) updatedSong else it }
                                activeQueueSourceSongs = activeQueueSourceSongs?.map { if (it.id == updatedSong.id) updatedSong else it }
                                songToEditMetadata = null
                                toastState.show("Metadatos y portada guardados ✅")
                            },
                            onResetOriginal = { _ ->
                                songToEditMetadata = null
                                triggerAsyncLibraryScan(true) {
                                    toastState.show("Metadatos originales restaurados")
                                }
                            }
                        )
                    }

                    // Sheet: Cortador de Tonos (Ringtone Maker)
                    songToCutRingtone?.let { cutTarget ->
                        RingtoneCutterSheet(
                            song = cutTarget,
                            theme = selectedTheme,
                            onPauseMainPlayer = { playerManager?.pauseImmediately() },
                            onDismiss = { songToCutRingtone = null },
                            onRingtoneSavedToast = { msg -> toastState.show(msg) }
                        )
                    }

                    // Dialog: Cambiar nombre de canción en archivos
                    songToRename?.let { targetSong ->
                        RenameSongDialog(
                            song = targetSong,
                            theme = selectedTheme,
                            isProcessing = isRenamingSong,
                            onDismiss = {
                                if (!isRenamingSong) songToRename = null
                            },
                            onConfirmRename = { newBaseName, ext, previousPath ->
                                isRenamingSong = true
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        SongFileManager.requestOrExecuteRename(context, targetSong, newBaseName)
                                    }
                                    when (res) {
                                        is SongFileOperationResult.Success -> {
                                            isRenamingSong = false
                                            songToRename = null
                                            finalizeSongRenamed(
                                                targetSong,
                                                res.updatedSongId,
                                                res.updatedTitle ?: newBaseName,
                                                res.updatedFilePath
                                            )
                                            toastState.show(res.message)
                                        }
                                        is SongFileOperationResult.NeedsSystemApproval -> {
                                            pendingSystemRename = PendingSystemRename(
                                                song = targetSong,
                                                mediaUri = res.mediaUri,
                                                newBaseName = newBaseName,
                                                extension = ext,
                                                previousPath = previousPath
                                            )
                                            try {
                                                renameWriteRequestLauncher.launch(
                                                    IntentSenderRequest.Builder(res.pendingIntent.intentSender).build()
                                                )
                                            } catch (_: Exception) {
                                                pendingSystemRename = null
                                                isRenamingSong = false
                                                toastState.show("No se pudo abrir el permiso de escritura")
                                            }
                                        }
                                        is SongFileOperationResult.Failure -> {
                                            isRenamingSong = false
                                            toastState.show(res.errorMessage)
                                        }
                                    }
                                }
                            }
                        )
                    }

                    // Dialog: Copiar canción en otra carpeta
                    songToCopy?.let { targetSong ->
                        CopySongToFolderDialog(
                            song = targetSong,
                            availableFolders = allScannedFoldersList,
                            theme = selectedTheme,
                            isCopying = isCopyingSong,
                            onDismiss = {
                                if (!isCopyingSong) songToCopy = null
                            },
                            onConfirmCopyToFolder = { targetFolder ->
                                isCopyingSong = true
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        SongFileManager.copySongToFolder(context, targetSong, targetFolder)
                                    }
                                    isCopyingSong = false
                                    songToCopy = null
                                    when (res) {
                                        is SongFileOperationResult.Success -> {
                                            val refreshed = withContext(Dispatchers.IO) {
                                                repository.scanLocalAudioFiles()
                                            }
                                            rawSongsList = refreshed
                                            toastState.show(res.message)
                                        }
                                        is SongFileOperationResult.Failure -> {
                                            val problem = BugReportManager.recordProblem(
                                                context = context,
                                                category = ProblemCategory.FILE_OR_IMPORT,
                                                severity = ProblemSeverity.INFO_WARNING,
                                                titleEs = "Error al copiar canción",
                                                titleEn = "Copy song failed",
                                                summaryEs = res.errorMessage,
                                                summaryEn = res.errorMessage,
                                                technicalDetails = "Operation: CopySongToFolder\nError: ${res.errorMessage}"
                                            )
                                            showErrorToastWithReport(res.errorMessage, problem)
                                        }
                                        is SongFileOperationResult.NeedsSystemApproval -> Unit
                                    }
                                }
                            },
                            onPickSystemFolderClick = {
                                try {
                                    copyDocumentTreeLauncher.launch(null)
                                } catch (_: Exception) {
                                    toastState.show("No se pudo abrir el selector de carpetas del sistema")
                                }
                            }
                        )
                    }

                    // Dialog: Confirmar borrado permanente de canción del almacenamiento
                    songToDelete?.let { targetSong ->
                        DeleteSongConfirmDialog(
                            song = targetSong,
                            theme = selectedTheme,
                            isDeleting = isDeletingSong,
                            onDismiss = {
                                if (!isDeletingSong) songToDelete = null
                            },
                            onConfirmDelete = {
                                isDeletingSong = true
                                if (currentSong.id == targetSong.id || playerManager?.currentSong?.value?.id == targetSong.id) {
                                    playerManager?.pauseImmediately()
                                }
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        SongFileManager.requestOrExecuteDelete(context, targetSong)
                                    }
                                    when (res) {
                                        is SongFileOperationResult.Success -> {
                                            isDeletingSong = false
                                            songToDelete = null
                                            finalizeSongDeleted(targetSong)
                                            toastState.show(res.message)
                                        }
                                        is SongFileOperationResult.NeedsSystemApproval -> {
                                            pendingSystemDeleteSong = targetSong
                                            try {
                                                deleteRequestLauncher.launch(
                                                    IntentSenderRequest.Builder(res.pendingIntent.intentSender).build()
                                                )
                                            } catch (_: Exception) {
                                                pendingSystemDeleteSong = null
                                                isDeletingSong = false
                                                toastState.show("No se pudo abrir la confirmación del sistema")
                                            }
                                        }
                                        is SongFileOperationResult.Failure -> {
                                            isDeletingSong = false
                                            songToDelete = null
                                            val problem = BugReportManager.recordProblem(
                                                context = context,
                                                category = ProblemCategory.FILE_OR_IMPORT,
                                                severity = ProblemSeverity.INFO_WARNING,
                                                titleEs = "Error al eliminar canción",
                                                titleEn = "Delete song failed",
                                                summaryEs = res.errorMessage,
                                                summaryEn = res.errorMessage,
                                                technicalDetails = "Operation: DeleteSong\nError: ${res.errorMessage}"
                                            )
                                            showErrorToastWithReport(res.errorMessage, problem)
                                        }
                                    }
                                }
                            }
                        )
                    }

                    // Dialog: Detalles del archivo de audio
                    songForFileDetails?.let { targetSong ->
                        SongFileDetailsDialog(
                            song = targetSong,
                            theme = selectedTheme,
                            onDismiss = { songForFileDetails = null },
                            onCopyPathClick = { pathText ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Ruta de canción", pathText))
                                toastState.show("Ruta copiada al portapapeles")
                            }
                        )
                    }

                    // BottomSheet para Añadir Canción a Playlist
                    selectedSongToAddToPlaylist?.let { targetSong ->
                        AddToPlaylistSheet(
                            song = targetSong,
                            playlists = activePlaylistsList,
                            theme = selectedTheme,
                            isCensored = isMysteryMode,
                            onDismiss = { selectedSongToAddToPlaylist = null },
                            onPlaylistSelect = { targetPlaylist ->
                                if (targetPlaylist.id == "favorites") {
                                    val updatedFavs = favoriteSongIds + targetSong.id
                                    favoriteSongIds = updatedFavs
                                    playlistStore.saveFavoriteSongIds(updatedFavs)
                                }
                                val updatedList = storedPlaylists.map { p ->
                                    if (p.id == targetPlaylist.id) {
                                        val newIds = (p.songIds + targetSong.id).distinct()
                                        p.copy(
                                            songCount = newIds.size,
                                            songIds = newIds
                                        )
                                    } else {
                                        p
                                    }
                                }
                                storedPlaylists = updatedList
                                playlistStore.savePlaylists(updatedList)

                                val songTitle = if (isMysteryMode) "Canción Sorpresa" else targetSong.title
                                val playlistName = cleanPlaylistDisplayName(targetPlaylist.name, selectedTheme)
                                selectedSongToAddToPlaylist = null
                                toastState.show("Añadida \"$songTitle\" a $playlistName")
                            },
                            onCreateNewClick = {
                                selectedSongToAddToPlaylist = null
                                showCreatePlaylistDialog = true
                            }
                        )
                    }

                    // Exit Confirmation Dialog
                    if (showExitDialog) {
                        AlertDialog(
                            onDismissRequest = { showExitDialog = false },
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = selectedTheme.primaryColor)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "¿Salir de Rio Player?",
                                        color = selectedTheme.textColorPrimary,
                                        fontFamily = selectedTheme.getCustomization().fontFamily
                                    )
                                }
                            },
                            text = {
                                Text(
                                    text = "¿Estás seguro de que deseas salir de la aplicación? La música continuará en segundo plano si se está reproduciendo.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = selectedTheme.getCustomization().fontFamily),
                                    color = selectedTheme.textColorSecondary
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showExitDialog = false
                                        (context as? android.app.Activity)?.finish()
                                    }
                                ) {
                                    Text("Salir", fontFamily = selectedTheme.getCustomization().fontFamily)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showExitDialog = false }) {
                                    Text("Cancelar", fontFamily = selectedTheme.getCustomization().fontFamily)
                                }
                            },
                            containerColor = selectedTheme.cardContainerColor
                        )
                    }

                    // Diálogo de Actualización de la App (GitHub Releases)
                    if (showUpdateDialog && availableUpdateRelease != null) {
                        AppUpdateDialog(
                            release = availableUpdateRelease!!,
                            currentVersion = updateCurrentVersion.ifBlank { AppUpdateManager.getInstalledVersionName(context) },
                            currentTheme = selectedTheme,
                            onDismiss = { showUpdateDialog = false }
                        )
                    }

                    // Aviso de Optimización cuando se detectan trabas o alto consumo
                    // (las animaciones ya se pausaron al instante sin detener la música)
                    val performanceState = LocalPerformanceOptimization.current
                    val performanceController = LocalPerformanceController.current
                    // Run 2048-point audio FFT ONLY when RESUMED, full-screen player is visible & unobstructed, playing, and enabled
                    val homeLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                    DisposableEffect(
                        homeLifecycleOwner,
                        playerManager,
                        isFullPlayerVisible,
                        isEqualizerScreenVisible,
                        isPlaying,
                        performanceState.canAnimateVisualizer
                    ) {
                        val updateAnalysisState = {
                            val isResumed = homeLifecycleOwner.lifecycle.currentState
                                .isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
                            playerManager?.visualizerEngine?.isAnalysisActive =
                                isResumed &&
                                    isFullPlayerVisible &&
                                    !isEqualizerScreenVisible &&
                                    isPlaying &&
                                    performanceState.canAnimateVisualizer
                        }
                        updateAnalysisState()
                        val observer = androidx.lifecycle.LifecycleEventObserver { _, _ ->
                            updateAnalysisState()
                        }
                        homeLifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            homeLifecycleOwner.lifecycle.removeObserver(observer)
                            playerManager?.visualizerEngine?.isAnalysisActive = false
                        }
                    }
                    LaunchedEffect(performanceState.activeAlert) {
                        val activeAlert = performanceState.activeAlert ?: return@LaunchedEffect
                        AppAlertNotificationHelper.showPerformanceAlertNotification(
                            context = context,
                            alert = activeAlert,
                            theme = selectedTheme
                        )
                    }
                    val activeScreenName = when {
                        isFullPlayerVisible -> "FullPlayer"
                        isSettingsScreenVisible -> "Settings"
                        isEqualizerScreenVisible -> "Equalizer"
                        isThemesScreenVisible -> "Themes"
                        isSeasonsScreenVisible -> "Seasons"
                        isRioShopVisible -> "RioShop"
                        isAchievementsScreenVisible -> "Achievements"
                        isDownloaderScreenVisible -> "AudioDownloader"
                        isRelatedAppsScreenVisible -> "RelatedApps"
                        isAboutScreenVisible -> "About"
                        selectedFolderDetail != null -> "FolderDetail"
                        selectedPlaylistDetail != null -> "PlaylistDetail"
                        else -> "Home:${selectedTab.name}"
                    }
                    LaunchedEffect(selectedTheme, activeScreenName) {
                        BugReportManager.updateRuntimeContext(
                            themeName = selectedTheme.name,
                            screenName = activeScreenName
                        )
                    }

                    performanceState.activeAlert?.let { activePerfAlert ->
                        val optimizedToastMsg = tr(
                            "Animaciones desactivadas para optimizar. Puedes reactivarlas en Ajustes > Optimización.",
                            "Animations disabled to optimize. You can re-enable them in Settings > Optimization."
                        )
                        val mutedAlertToastMsg = tr(
                            "No volveremos a mostrarte este aviso. Puedes reactivarlo en Ajustes > Optimización.",
                            "We won't show this alert again. You can re-enable it in Settings > Optimization."
                        )
                        PerformanceAlertDialog(
                            alert = activePerfAlert,
                            currentTheme = selectedTheme,
                            onConfirmOptimize = { dontRemindAgain ->
                                performanceController.confirmOptimizeAndDisableAnimations(dontRemindAgain)
                                toastState.show(if (dontRemindAgain) mutedAlertToastMsg else optimizedToastMsg)
                            },
                            onKeepAnimations = { dontRemindAgain ->
                                performanceController.dismissAlertAndResumeAnimations(dontRemindAgain)
                                if (dontRemindAgain) {
                                    toastState.show(mutedAlertToastMsg)
                                }
                            },
                            onOpenOptimizationSettings = {
                                performanceController.dismissAlertAndResumeAnimations()
                                isFullPlayerVisible = false
                                isEqualizerScreenVisible = false
                                isThemesScreenVisible = false
                                isSeasonsScreenVisible = false
                                isRioShopVisible = false
                                isAchievementsScreenVisible = false
                                isDownloaderScreenVisible = false
                                isRelatedAppsScreenVisible = false
                                isAboutScreenVisible = false
                                isSettingsScreenVisible = true
                            },
                            onReportProblemClick = {
                                performanceController.dismissAlertAndResumeAnimations()
                                val perfProblem = DetectedProblem(
                                    category = ProblemCategory.PERFORMANCE,
                                    severity = ProblemSeverity.INFO_WARNING,
                                    titleEs = "Problema de rendimiento (${activePerfAlert.reason.name})",
                                    titleEn = "Performance issue (${activePerfAlert.reason.name})",
                                    summaryEs = activePerfAlert.metricDetailEs,
                                    summaryEn = activePerfAlert.metricDetailEn,
                                    technicalDetails = "Reason: ${activePerfAlert.reason.name}\nMetricEs: ${activePerfAlert.metricDetailEs}\nMetricEn: ${activePerfAlert.metricDetailEn}\nScreen: $activeScreenName"
                                )
                                openBugReport(perfProblem)
                            }
                        )
                    }

                    // Aviso automático cuando se detecta un cierre inesperado o un fallo crítico/repetido
                    val detectedPrompt = activeAutoPromptProblem
                    if (detectedPrompt != null &&
                        !isSplashScreenVisible &&
                        !showWelcomeOnboarding &&
                        !showUpdateDialog &&
                        !showBugReportDialog &&
                        performanceState.activeAlert == null
                    ) {
                        DetectedProblemPromptDialog(
                            problem = detectedPrompt,
                            currentTheme = selectedTheme,
                            onOpenBugReport = {
                                BugReportManager.dismissAutoPrompt(context)
                                openBugReport(detectedPrompt)
                            },
                            onDismiss = {
                                BugReportManager.dismissAutoPrompt(context)
                            }
                        )
                    }

                    // Diálogo principal de Reportar Fallo (muestra el Telegram del desarrollador y adjunta diagnóstico)
                    if (showBugReportDialog) {
                        BugReportDialog(
                            currentTheme = selectedTheme,
                            initialProblem = bugReportInitialProblem,
                            onDismiss = {
                                showBugReportDialog = false
                                bugReportInitialProblem = null
                            },
                            onShowToast = { msg -> toastState.show(msg) }
                        )
                    }

                    // Aviso flotante instantáneo (sin cola) siempre visible por encima de overlays
                    val isSubScreenOverlayOpen = isFullPlayerVisible ||
                        isSettingsScreenVisible ||
                        isEqualizerScreenVisible ||
                        isThemesScreenVisible ||
                        isSeasonsScreenVisible ||
                        isRioShopVisible ||
                        isAchievementsScreenVisible ||
                        isDownloaderScreenVisible ||
                        isRelatedAppsScreenVisible ||
                        isAboutScreenVisible
                    RioToastHost(
                        toastState = toastState,
                        theme = selectedTheme,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = if (isSubScreenOverlayOpen) 14.dp else 132.dp)
                    )

                    // Steam-style Achievement Unlocked Popup (floats in a top-level Popup window above everything!)
                    SteamAchievementUnlockPopup(
                        achievement = activeSteamPopup,
                        theme = selectedTheme,
                        onClaimNowClick = {
                            activeSteamPopup = null
                            isFullPlayerVisible = false
                            isCarModeVisible = false
                            achievementsInitialTab = ACHIEVEMENTS_TAB_QUESTS
                            isAchievementsScreenVisible = true
                        }
                    )

                    // Animación mítica especial estilo Fortnite al conseguir el Token Pirata (1/10,000 al cambiar canción)
                    PirateTokenUnlockOverlay(
                        visible = showPirateTokenOverlay,
                        isAlreadyClaimed = achievementsState.claimedIds.contains(RioAchievementId.FORTNITE_PIRATE_TOKEN.name),
                        theme = selectedTheme,
                        onClaimNowClick = {
                            RioAchievementsManager.claimAchievement(
                                context = context,
                                achievement = RioAchievementId.FORTNITE_PIRATE_TOKEN,
                                isCurrentlyUnlocked = true
                            )
                            showPirateTokenOverlay = false
                            toastState.show("🪙 ¡Token Pirata reclamado! +${RioAchievementId.FORTNITE_PIRATE_TOKEN.rewardXp} XP ⭐")
                        },
                        onDismiss = { showPirateTokenOverlay = false }
                    )

                    val shouldShowSnow = isChristmasActiveEffective && isSnowEnabled

                    // Animación de Nieve Cayendo en Tiempo Real (Especial de Navidad 🎄❄️)
                    if (shouldShowSnow) {
                        SnowfallOverlay(modifier = Modifier.fillMaxSize())
                    }

                    // Botón flotante exclusivo para el Modo Admin (únicamente visible con el tema Kris Dev)
                    if (selectedTheme == PlayerThemeOption.DEV_KRIS && !isFullPlayerVisible && !isSubScreenOverlayOpen) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(bottom = if (visibleSongsList.isNotEmpty()) 138.dp else 84.dp, end = 16.dp)
                        ) {
                            AdminFloatingButton(
                                theme = selectedTheme,
                                onOpenWelcomeTest = { simulateMissing ->
                                    welcomeSimulateMissingPermission = simulateMissing
                                    showWelcomeOnboarding = true
                                },
                                onResetWelcomeFlag = {
                                    stateStore.setHasSeenWelcomeOnboarding(false)
                                    toastState.show("Bienvenida restablecida para el próximo inicio")
                                },
                                onOpenBugReportTest = {
                                    openBugReport(null)
                                },
                                onPreviewPirateTokenAnimation = {
                                    showPirateTokenOverlay = true
                                },
                                onShowToast = { msg -> toastState.show(msg) }
                            )
                        }
                    }

                    // Ventana de Bienvenida Beta + Solicitud de Permiso de Acceso a Archivos
                    AnimatedVisibility(
                        visible = !isSplashScreenVisible &&
                            showWelcomeOnboarding &&
                            pendingImportedEqProfile == null &&
                            pendingImportedSongPackage == null,
                        enter = fadeIn(animationSpec = tween(320)),
                        exit = fadeOut(animationSpec = tween(260))
                    ) {
                        WelcomeOnboardingOverlay(
                            theme = selectedTheme,
                            hasStoragePermission = hasStoragePermission && !welcomeSimulateMissingPermission,
                            onRequestStoragePermission = {
                                welcomeSimulateMissingPermission = false
                                permissionLauncher.launch(permissionToRequest)
                            },
                            onFinishWelcome = {
                                welcomeSimulateMissingPermission = false
                                stateStore.setHasSeenWelcomeOnboarding(true)
                                showWelcomeOnboarding = false
                                if (hasStoragePermission) {
                                    scope.launch(Dispatchers.IO) {
                                        val scanned = repository.scanLocalAudioFiles()
                                        withContext(Dispatchers.Main) {
                                            rawSongsList = scanned
                                        }
                                    }
                                }
                            },
                            onCloudBackupRestored = {
                                userName = profileManager.getUserName()
                                userAvatar = profileManager.getUserAvatar()
                                userAvatarUri = profileManager.getUserAvatarUri()
                                selectedTheme = PlayerThemeOption.entries.find { it.name == stateStore.getLastTheme() } ?: selectedTheme
                                storedPlaylists = playlistStore.getPlaylists()
                                favoriteSongIds = playlistStore.getFavoriteSongIds()
                                blockedFoldersSet = stateStore.getBlockedFolders()
                                seekStepSeconds = stateStore.getSeekStepSeconds()
                                notificationControlMode = stateStore.getNotificationControlMode()
                                playerManager?.updateSeekStepSeconds(seekStepSeconds)
                                playerManager?.updateNotificationControlMode(notificationControlMode)
                                playerManager?.equalizerManager?.reloadFromPrefs()
                                playerManager?.listeningStatsStore?.reloadFromDisk()
                                toastState.show(
                                    tr(
                                        currentAppLanguage,
                                        "Copia restaurada desde Google Drive",
                                        "Backup restored from Google Drive"
                                    )
                                )
                            }
                        )
                    }

                    // Pantalla de Apertura (Splash Screen) con el Tema Seleccionado (soporta Modo Navideño)
                    AnimatedVisibility(
                        visible = isSplashScreenVisible,
                        enter = fadeIn(),
                        exit = fadeOut(animationSpec = tween(500))
                    ) {
                        val isChristmasSplashMode = isChristmasActiveEffective && stateStore.isChristmasWelcomeEnabled()
                        SplashScreen(
                            theme = selectedTheme,
                            isChristmasMode = isChristmasSplashMode,
                            onSplashFinished = { isSplashScreenVisible = false }
                        )
                    }

                    // Diálogo de control Guardar cambios / Cargar cambios (en modo Preguntar o si Drive tiene una copia más reciente)
                    val activeSyncPrompt = pendingCloudSyncDecision
                    if (!isSplashScreenVisible &&
                        !showWelcomeOnboarding &&
                        !showCloudBackupReminderDialog &&
                        activeSyncPrompt != null
                    ) {
                        CloudSyncControlDialog(
                            theme = selectedTheme,
                            prompt = activeSyncPrompt,
                            isEnglishUi = currentAppLanguage == com.example.rio_player.data.ResolvedLanguage.ENGLISH,
                            onDismiss = { GoogleDriveBackupManager.dismissSyncDecisionPrompt() },
                            onCloudBackupRestored = {
                                userName = profileManager.getUserName()
                                userAvatar = profileManager.getUserAvatar()
                                userAvatarUri = profileManager.getUserAvatarUri()
                                selectedTheme = PlayerThemeOption.entries.find { it.name == stateStore.getLastTheme() } ?: selectedTheme
                                storedPlaylists = playlistStore.getPlaylists()
                                favoriteSongIds = playlistStore.getFavoriteSongIds()
                                blockedFoldersSet = stateStore.getBlockedFolders()
                                seekStepSeconds = stateStore.getSeekStepSeconds()
                                notificationControlMode = stateStore.getNotificationControlMode()
                                playerManager?.updateSeekStepSeconds(seekStepSeconds)
                                playerManager?.updateNotificationControlMode(notificationControlMode)
                                playerManager?.equalizerManager?.reloadFromPrefs()
                                playerManager?.listeningStatsStore?.reloadFromDisk()
                                toastState.show(
                                    tr(
                                        currentAppLanguage,
                                        "Cambios cargados desde Google Drive",
                                        "Changes loaded from Google Drive"
                                    )
                                )
                            },
                            onCloudBackupSaved = {
                                toastState.show(
                                    tr(
                                        currentAppLanguage,
                                        "Cambios guardados en Google Drive",
                                        "Changes saved to Google Drive"
                                    )
                                )
                            }
                        )
                    }

                    // Aviso opcional de respaldo en Google Drive (solo primeras 3 entradas salvo "No volver a recordar")
                    if (showCloudBackupReminderDialog) {
                        CloudBackupReminderDialog(
                            theme = selectedTheme,
                            reminderNumber = cloudBackupReminderNumber,
                            onDismiss = { showCloudBackupReminderDialog = false },
                            onNeverRemindClick = {
                                GoogleDriveBackupManager.setCloudPromptNeverRemind(context, true)
                                showCloudBackupReminderDialog = false
                            },
                            onCloudBackupRestored = {
                                userName = profileManager.getUserName()
                                userAvatar = profileManager.getUserAvatar()
                                userAvatarUri = profileManager.getUserAvatarUri()
                                selectedTheme = PlayerThemeOption.entries.find { it.name == stateStore.getLastTheme() } ?: selectedTheme
                                storedPlaylists = playlistStore.getPlaylists()
                                favoriteSongIds = playlistStore.getFavoriteSongIds()
                                blockedFoldersSet = stateStore.getBlockedFolders()
                                seekStepSeconds = stateStore.getSeekStepSeconds()
                                notificationControlMode = stateStore.getNotificationControlMode()
                                playerManager?.updateSeekStepSeconds(seekStepSeconds)
                                playerManager?.updateNotificationControlMode(notificationControlMode)
                                playerManager?.equalizerManager?.reloadFromPrefs()
                                playerManager?.listeningStatsStore?.reloadFromDisk()
                                toastState.show(
                                    tr(
                                        currentAppLanguage,
                                        "Copia restaurada desde Google Drive",
                                        "Backup restored from Google Drive"
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun DevHomeTopShimmerBar(theme: PlayerThemeOption) {
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canAnimateTopBar = perfState.canAnimateGeneral && isScreenActive
    val barBrush = remember(theme) {
        val barColors = when (theme) {
            PlayerThemeOption.DEV_KRIS -> listOf(
                Color(0xFF0040D8),
                Color(0xFF1A75FF),
                Color(0xFF00E5FF),
                Color(0xFF7CE8FF),
                Color(0xFF1A75FF),
                Color(0xFF0040D8)
            )
            PlayerThemeOption.DEV_TITO -> listOf(
                Color(0xFFC25E8A),
                Color(0xFFF48FB1),
                Color(0xFFFFA6C9),
                Color(0xFFFFD6E8),
                Color(0xFFF48FB1),
                Color(0xFFC25E8A)
            )
            PlayerThemeOption.DEV_JOEL -> listOf(
                Color(0xFF7A0C26),
                Color(0xFFB8173D),
                Color(0xFFE5395B),
                Color(0xFFFF8FA3),
                Color(0xFFB8173D),
                Color(0xFF7A0C26)
            )
            else -> listOf(
                Color(0xFF4A00E0),
                Color(0xFF7C4DFF),
                Color(0xFFE040FB),
                Color(0xFFFF80FF),
                Color(0xFF7C4DFF),
                Color(0xFF4A00E0)
            )
        }
        Brush.horizontalGradient(barColors)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
            .background(barBrush)
    ) {
        if (canAnimateTopBar) {
            val homeBarAnim = rememberInfiniteTransition(label = "DevHomeTopBar")
            val shimmerState: State<Float> = homeBarAnim.animateFloat(
                initialValue = -0.3f,
                targetValue = 1.3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "DevHomeShimmerX"
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val shimmerW = (size.width * 0.32f).coerceAtLeast(1f)
                        val cachedShimmer = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color.Transparent),
                            startX = 0f,
                            endX = shimmerW
                        )
                        onDrawBehind {
                            val left = size.width * shimmerState.value - shimmerW * 0.5f
                            translate(left = left) {
                                drawRect(
                                    brush = cachedShimmer,
                                    size = androidx.compose.ui.geometry.Size(shimmerW, size.height)
                                )
                            }
                        }
                    }
            )
        }
    }
}

@Composable
fun SidebarContent(
    selectedTab: HomeTab,
    currentTheme: PlayerThemeOption,
    userName: String = UserProfileManager.DEFAULT_NAME,
    userAvatar: String = "🎧",
    userAvatarUri: String? = null,
    equippedBadgeEmoji: String? = null,
    rpgLevelLabel: String? = null,
    rpgProgress: RioRpgProgress = RioAchievementsManager.computeRpgProgress(0L),
    claimableAchievementsCount: Int = 0,
    isChristmasActive: Boolean = false,
    showRioWrapped: Boolean = false,
    onOpenLevelsClick: () -> Unit = {},
    onOpenAchievementsClick: () -> Unit = {},
    onTabSelect: (HomeTab) -> Unit,
    onCarModeClick: () -> Unit = {},
    onRioWrappedClick: () -> Unit = {},
    onThemesClick: () -> Unit = {},
    onSeasonsClick: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onEqualizerClick: () -> Unit = {},
    onDownloaderClick: () -> Unit = {},
    onRelatedAppsClick: () -> Unit = {},
    onBugReportClick: () -> Unit = {},
    detectedProblemsCount: Int = 0,
    onAboutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val customization = currentTheme.getCustomization()
    val sidebarContext = LocalContext.current
    val dynamicAppVersion = remember(sidebarContext) {
        AppUpdateManager.getInstalledVersionName(sidebarContext)
    }
    val devThemeShortTag = remember(currentTheme) {
        when (currentTheme) {
            PlayerThemeOption.DEV_KRIS -> "KRIS DEV ⚡"
            PlayerThemeOption.DEV_MICH -> "MICH DEV ★"
            PlayerThemeOption.DEV_TITO -> "TITO DEV 🌸"
            PlayerThemeOption.DEV_JOEL -> "JOEL DEV 🐮"
            else -> null
        }
    }

    val drawerItemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = currentTheme.primaryColor.copy(alpha = 0.28f),
        selectedIconColor = currentTheme.primaryColor,
        selectedTextColor = currentTheme.primaryColor,
        unselectedIconColor = currentTheme.textColorSecondary,
        unselectedTextColor = currentTheme.textColorPrimary
    )

    ModalDrawerSheet(
        modifier = modifier,
        drawerContainerColor = currentTheme.cardContainerColor,
        drawerShape = customization.cardShape
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SpecialThemeBackgroundOverlay(theme = currentTheme)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Card con Avatar, Nombre y Distintivo (toca para abrir Niveles RPG ⭐)
                Card(
                    onClick = onOpenLevelsClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = customization.cardShape,
                    colors = CardDefaults.cardColors(containerColor = currentTheme.primaryColor.copy(alpha = 0.12f))
                ) {
                    Column {
                        // Bar de Acento N64, Nutria Azul Neón o Línea de Color
                        if (currentTheme == PlayerThemeOption.NINTENDO_64) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF4CAF50), Color(0xFF1E88E5))
                                        )
                                    )
                            )
                        } else if (currentTheme == PlayerThemeOption.KRIX_OTTER_BLUE) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF00C2FF), Color(0xFF1468FE), Color(0xFF0040D8), Color(0xFF00C2FF))
                                        )
                                    )
                            )
                        } else if (currentTheme == PlayerThemeOption.DEV_KRIS) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.5.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF0040D8), Color(0xFF1A75FF), Color(0xFF00F0FF), Color(0xFF7CE8FF), Color(0xFF1A75FF))
                                        )
                                    )
                            )
                        } else if (currentTheme == PlayerThemeOption.DEV_MICH) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.5.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF4A00E0), Color(0xFF7C4DFF), Color(0xFFFF5CFF), Color(0xFFE040FB), Color(0xFF7C4DFF))
                                        )
                                    )
                            )
                        } else if (currentTheme == PlayerThemeOption.DEV_TITO) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.5.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFC25E8A), Color(0xFFF48FB1), Color(0xFFFFD6E8), Color(0xFFFFA6C9), Color(0xFFF48FB1))
                                        )
                                    )
                            )
                        } else if (currentTheme == PlayerThemeOption.DEV_JOEL) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.5.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF7A0C26), Color(0xFFB8173D), Color(0xFFFF8FA3), Color(0xFFE5395B), Color(0xFFB8173D))
                                        )
                                    )
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(currentTheme.primaryColor)
                            )
                        }

                        // Zona superior limpia: Avatar (con Nv.) + Nombre + Versión dinámica (y etiqueta Dev compacta)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                UserAvatarView(
                                    avatarEmoji = userAvatar,
                                    avatarUriString = userAvatarUri,
                                    sizeDp = 50,
                                    textSizeSp = 24,
                                    colorFilter = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .then(
                                            when (currentTheme) {
                                                PlayerThemeOption.DEV_KRIS -> Modifier.border(
                                                    width = 2.dp,
                                                    brush = Brush.sweepGradient(listOf(Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFF7CE8FF), Color(0xFF00F0FF))),
                                                    shape = CircleShape
                                                )
                                                PlayerThemeOption.DEV_MICH -> Modifier.border(
                                                    width = 2.dp,
                                                    brush = Brush.sweepGradient(listOf(Color(0xFFFF5CFF), Color(0xFF7C4DFF), Color(0xFFE040FB), Color(0xFFFF5CFF))),
                                                    shape = CircleShape
                                                )
                                                PlayerThemeOption.DEV_TITO -> Modifier.border(
                                                    width = 2.dp,
                                                    brush = Brush.sweepGradient(listOf(Color(0xFFFFD6E8), Color(0xFFF48FB1), Color(0xFFFFE5B4), Color(0xFFFFA6C9), Color(0xFFFFD6E8))),
                                                    shape = CircleShape
                                                )
                                                PlayerThemeOption.DEV_JOEL -> Modifier.border(
                                                    width = 2.dp,
                                                    brush = Brush.sweepGradient(listOf(Color(0xFFFFB3C1), Color(0xFFE5395B), Color(0xFFFFD180), Color(0xFFB8173D), Color(0xFFFFB3C1))),
                                                    shape = CircleShape
                                                )
                                                else -> Modifier.border(
                                                    width = 1.5.dp,
                                                    color = currentTheme.primaryColor.copy(alpha = 0.65f),
                                                    shape = CircleShape
                                                )
                                            }
                                        )
                                        .background(currentTheme.primaryColor.copy(alpha = 0.25f))
                                )
                                val onPrimaryBadgeText = if (currentTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                                Surface(
                                    color = currentTheme.primaryColor,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, currentTheme.surfaceColor),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .offset(y = 5.dp)
                                ) {
                                    Text(
                                        text = "Nv.${rpgProgress.level}",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = onPrimaryBadgeText,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (!equippedBadgeEmoji.isNullOrBlank()) "$userName $equippedBadgeEmoji" else userName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isChristmasActive) {
                                        Text(
                                            text = "🎄",
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                                Text(
                                    text = if (devThemeShortTag != null) {
                                        "Rio Player v$dynamicAppVersion • $devThemeShortTag"
                                    } else {
                                        "Rio Player v$dynamicAppVersion"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.primaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(
                            color = currentTheme.primaryColor.copy(alpha = 0.16f),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )

                        // Franja RPG compacta (tocar la tarjeta abre Niveles)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = currentTheme.primaryColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Rio Nv.${rpgProgress.level} • ${rpgProgress.rankTitle}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.primaryColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${rpgProgress.pointsIntoCurrentLevel}/${rpgProgress.pointsNeededForNextLevel} RP ›",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorSecondary,
                                    maxLines = 1
                                )
                            }
                            LinearProgressIndicator(
                                progress = { rpgProgress.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                                color = currentTheme.primaryColor,
                                trackColor = currentTheme.textColorSecondary.copy(alpha = 0.22f)
                            )
                        }
                    }
                }

                // Sección 1: NAVEGACIÓN 🧭
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) tr("NAVEGACIÓN", "NAVIGATION") else tr("NAVEGACIÓN 🧭", "NAVIGATION 🧭"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.primaryColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    HomeTab.entries.forEach { tab ->
                        val tabLabel = tab.localizedTitle()
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    tabLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal,
                                        fontFamily = customization.fontFamily
                                    )
                                )
                            },
                            selected = selectedTab == tab,
                            onClick = { onTabSelect(tab) },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tabLabel) },
                            shape = customization.cardShape,
                            colors = drawerItemColors
                        )
                    }
                }

                HorizontalDivider(color = currentTheme.primaryColor.copy(alpha = 0.15f))

                // Sección 2: HERRAMIENTAS Y MÚSICA 🎛️
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) tr("HERRAMIENTAS Y MÚSICA", "TOOLS & MUSIC") else tr("HERRAMIENTAS Y MÚSICA 🎛️", "TOOLS & MUSIC 🎛️"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.primaryColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    // Ecualizador
                    NavigationDrawerItem(
                        label = {
                            Text(
                                tr("Ecualizador", "Equalizer"),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily)
                            )
                        },
                        selected = false,
                        onClick = onEqualizerClick,
                        icon = { Icon(imageVector = Icons.Default.GraphicEq, contentDescription = tr("Ecualizador", "Equalizer")) },
                        shape = customization.cardShape,
                        colors = drawerItemColors
                    )

                    // Descargar MP3 (BETA)
                    NavigationDrawerItem(
                        label = {
                            Text(
                                tr("Descargar MP3", "Download MP3"),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily)
                            )
                        },
                        badge = {
                            Surface(
                                color = currentTheme.primaryColor.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "BETA",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.primaryColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        },
                        selected = false,
                        onClick = onDownloaderClick,
                        icon = { Icon(imageVector = Icons.Default.Download, contentDescription = tr("Descargar MP3", "Download MP3")) },
                        shape = customization.cardShape,
                        colors = drawerItemColors
                    )

                    // Modo Auto / Conducción 🚗
                    NavigationDrawerItem(
                        label = {
                            Text(
                                tr("Modo Auto", "Car Mode"),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily)
                            )
                        },
                        selected = false,
                        onClick = onCarModeClick,
                        icon = { Icon(imageVector = Icons.Default.DirectionsCar, contentDescription = tr("Modo Auto", "Car Mode")) },
                        shape = customization.cardShape,
                        colors = drawerItemColors
                    )

                    // Logros RPG (acceso directo a la ventana independiente de Logros)
                    NavigationDrawerItem(
                        label = {
                            Text(
                                tr("Logros", "Achievements"),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily)
                            )
                        },
                        badge = {
                            val badgeTextOnPrimary = if (currentTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                            if (claimableAchievementsCount > 0) {
                                Surface(
                                    color = currentTheme.primaryColor,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "$claimableAchievementsCount",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Black,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = badgeTextOnPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    color = currentTheme.primaryColor.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Nv.${rpgProgress.level}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.primaryColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        },
                        selected = false,
                        onClick = onOpenAchievementsClick,
                        icon = { Icon(imageVector = Icons.Default.EmojiEvents, contentDescription = tr("Logros", "Achievements")) },
                        shape = customization.cardShape,
                        colors = drawerItemColors
                    )

                    // Rio Wrapped (visible en Diciembre)
                    if (showRioWrapped) {
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    "Rio Wrapped",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily)
                                )
                            },
                            badge = {
                                Surface(
                                    color = currentTheme.primaryColor.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "DIC",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.primaryColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            },
                            selected = false,
                            onClick = onRioWrappedClick,
                            icon = { Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "Rio Wrapped") },
                            shape = customization.cardShape,
                            colors = drawerItemColors
                        )
                    }
                }

                HorizontalDivider(color = currentTheme.primaryColor.copy(alpha = 0.15f))

                // Sección 3: PERSONALIZACIÓN Y AJUSTES ⚙️
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) tr("PERSONALIZACIÓN Y AJUSTES", "CUSTOMIZATION & SETTINGS") else tr("PERSONALIZACIÓN Y AJUSTES ⚙️", "CUSTOMIZATION & SETTINGS ⚙️"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.primaryColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    // Temas 🎨
                    NavigationDrawerItem(
                        label = {
                            Text(
                                tr("Temas", "Themes"),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily)
                            )
                        },
                        selected = false,
                        onClick = onThemesClick,
                        icon = { Icon(imageVector = Icons.Default.Palette, contentDescription = tr("Temas", "Themes")) },
                        shape = customization.cardShape,
                        colors = drawerItemColors
                    )

                    // Temporadas 🎄❄️
                    NavigationDrawerItem(
                        label = {
                            Text(
                                tr("Temporadas", "Seasons"),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily)
                            )
                        },
                        selected = false,
                        onClick = onSeasonsClick,
                        icon = { Icon(imageVector = Icons.Default.AcUnit, contentDescription = tr("Temporadas", "Seasons")) },
                        shape = customization.cardShape,
                        colors = drawerItemColors
                    )

                    // Configuración
                    NavigationDrawerItem(
                        label = {
                            Text(
                                tr("Configuración", "Settings"),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily)
                            )
                        },
                        selected = false,
                        onClick = onSettingsClick,
                        icon = { Icon(imageVector = Icons.Default.Settings, contentDescription = tr("Configuración", "Settings")) },
                        shape = customization.cardShape,
                        colors = drawerItemColors
                    )

                    // Apps Relacionadas 📱
                    NavigationDrawerItem(
                        label = {
                            Text(
                                tr("Apps Relacionadas", "Related Apps"),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily)
                            )
                        },
                        selected = false,
                        onClick = onRelatedAppsClick,
                        icon = { Icon(imageVector = Icons.Default.Apps, contentDescription = tr("Apps Relacionadas", "Related Apps")) },
                        shape = customization.cardShape,
                        colors = drawerItemColors
                    )

                    // Reportar Fallos (Telegram) 🐞
                    NavigationDrawerItem(
                        label = {
                            Text(
                                tr("Reportar fallo", "Report a bug"),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily)
                            )
                        },
                        badge = if (detectedProblemsCount > 0) {
                            {
                                val badgeAccent = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) {
                                    Color.White
                                } else {
                                    Color(0xFFFFB74D)
                                }
                                Surface(
                                    color = badgeAccent.copy(alpha = 0.24f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = detectedProblemsCount.coerceAtMost(9).toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = badgeAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        } else null,
                        selected = false,
                        onClick = onBugReportClick,
                        icon = { Icon(imageVector = Icons.Default.BugReport, contentDescription = tr("Reportar fallo", "Report a bug")) },
                        shape = customization.cardShape,
                        colors = drawerItemColors
                    )

                    // Acerca de
                    NavigationDrawerItem(
                        label = {
                            Text(
                                tr("Acerca de", "About"),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily)
                            )
                        },
                        selected = false,
                        onClick = onAboutClick,
                        icon = { Icon(imageVector = Icons.Default.Info, contentDescription = tr("Acerca de", "About")) },
                        shape = customization.cardShape,
                        colors = drawerItemColors
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Footer con Créditos
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) {
                            tr("Hecho por Kris • Todos los derechos Reservados", "Made by Kris • All rights reserved")
                        } else {
                            tr("Hecho con ❤️ por Kris 🦦 Todos los derechos Reservados", "Made with ❤️ by Kris 🦦 All rights reserved")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = currentTheme.textColorSecondary.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeWelcomeRpgHeader(
    userName: String,
    userAvatar: String,
    userAvatarUri: String?,
    equippedBadgeEmoji: String?,
    rpgProgress: RioRpgProgress,
    claimableAchievementsCount: Int,
    theme: PlayerThemeOption,
    onOpenLevelsClick: () -> Unit,
    onOpenAchievementsClick: () -> Unit
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Avatar clickable -> abre directamente la sección de Niveles RPG
            Box(
                modifier = Modifier.clickable(onClick = onOpenLevelsClick),
                contentAlignment = Alignment.Center
            ) {
                UserAvatarView(
                    avatarEmoji = userAvatar,
                    avatarUriString = userAvatarUri,
                    sizeDp = 56,
                    textSizeSp = 26,
                    colorFilter = if (theme == PlayerThemeOption.MICHX_MONOCHROME) {
                        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                    } else {
                        null
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            color = theme.primaryColor.copy(alpha = 0.78f),
                            shape = CircleShape
                        )
                        .background(theme.primaryColor.copy(alpha = 0.25f))
                )
                Surface(
                    color = theme.primaryColor,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.2.dp, theme.surfaceColor),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 6.dp)
                ) {
                    Text(
                        text = "Nv.${rpgProgress.level}",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = onPrimaryColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (!equippedBadgeEmoji.isNullOrBlank()) {
                        "¡Hola de nuevo, $userName $equippedBadgeEmoji!"
                    } else {
                        "¡Hola de nuevo, $userName!"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "¿Qué deseas escuchar hoy?",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = if (theme.isSpecialTheme) theme.primaryColor else theme.textColorPrimary
                )
            }
        }

        // Barra compacta de Nivel RPG (toca para abrir Niveles) + Acceso directo a Logros (colores del tema)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onOpenLevelsClick,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = theme.cardContainerColor.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.48f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = theme.primaryColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Rio Nv.${rpgProgress.level} • ${rpgProgress.rankTitle}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${rpgProgress.pointsIntoCurrentLevel}/${rpgProgress.pointsNeededForNextLevel} RP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorSecondary,
                            maxLines = 1
                        )
                    }
                    LinearProgressIndicator(
                        progress = { rpgProgress.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                        color = theme.primaryColor,
                        trackColor = theme.textColorSecondary.copy(alpha = 0.22f)
                    )
                }
            }

            Surface(
                onClick = onOpenAchievementsClick,
                shape = RoundedCornerShape(14.dp),
                color = if (claimableAchievementsCount > 0) {
                    theme.primaryColor.copy(alpha = 0.22f)
                } else {
                    theme.cardContainerColor.copy(alpha = 0.72f)
                },
                border = BorderStroke(
                    width = if (claimableAchievementsCount > 0) 1.4.dp else 1.dp,
                    color = theme.primaryColor.copy(alpha = if (claimableAchievementsCount > 0) 0.9f else 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = tr("Logros", "Achievements"),
                        tint = theme.primaryColor,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = tr("Logros", "Achievements"),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = if (claimableAchievementsCount > 0) {
                            theme.primaryColor
                        } else {
                            theme.textColorPrimary
                        },
                        maxLines = 1
                    )
                    if (claimableAchievementsCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = theme.primaryColor
                        ) {
                            Text(
                                text = if (claimableAchievementsCount > 9) "9+" else "$claimableAchievementsCount",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = onPrimaryColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    songs: List<Song>,
    playlists: List<Playlist>,
    currentSongIndex: Int,
    isPlaying: Boolean,
    hasPermission: Boolean,
    isRefreshing: Boolean,
    userName: String = UserProfileManager.DEFAULT_NAME,
    userAvatar: String = "🎧",
    userAvatarUri: String? = null,
    equippedBadgeEmoji: String? = null,
    rpgProgress: RioRpgProgress = RioAchievementsManager.computeRpgProgress(0L),
    claimableAchievementsCount: Int = 0,
    onOpenLevelsClick: () -> Unit = {},
    onOpenAchievementsClick: () -> Unit = {},
    sortMode: SongSortMode = SongSortMode.ALPHABETICAL,
    isMysteryModeUnlocked: Boolean = true,
    playbackQueue: List<Song> = songs,
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    isChristmasActive: Boolean = false,
    showRioWrappedBanner: Boolean = false,
    wrappedYear: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR),
    decemberListenMs: Long = 0L,
    onOpenRioWrapped: () -> Unit = {},
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    onSongSelect: (Song) -> Unit,
    onPlaylistClick: (Playlist) -> Unit = {},
    onAddToPlaylistClick: (Song) -> Unit = {},
    onSongLongClick: (Song) -> Unit = {},
    onCycleSortMode: () -> Unit = {},
    onSelectSortMode: (SongSortMode) -> Unit = {}
) {
    val customization = theme.getCustomization()

    val fallbackShuffleOrder = remember(songs, sortMode) {
        if (sortMode == SongSortMode.RANDOM_SHUFFLE || sortMode == SongSortMode.MYSTERY) {
            songs.shuffled()
        } else {
            emptyList()
        }
    }

    val displaySongs = remember(songs, sortMode, playbackQueue, fallbackShuffleOrder) {
        when (sortMode) {
            SongSortMode.ALPHABETICAL -> songs.sortedBy { it.title.lowercase() }
            SongSortMode.REVERSE_ALPHABETICAL -> songs.sortedByDescending { it.title.lowercase() }
            SongSortMode.RANDOM_SHUFFLE,
            SongSortMode.MYSTERY -> {
                val queueMatchesSongs = if (playbackQueue.size == songs.size) {
                    val songIds = HashSet<String>(songs.size * 2)
                    for (s in songs) songIds.add(s.id)
                    playbackQueue.all { songIds.contains(it.id) }
                } else {
                    false
                }
                if (queueMatchesSongs) {
                    playbackQueue
                } else {
                    fallbackShuffleOrder.ifEmpty { songs }
                }
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            // Permission Request Banner if Storage permission is pending
            if (!hasPermission) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = customization.cardShape,
                        colors = CardDefaults.cardColors(
                            containerColor = theme.cardContainerColor
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "🎵 Buscar música del dispositivo",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Concede acceso a los archivos de audio de tu dispositivo para cargar y reproducir tus canciones guardadas.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                                color = theme.textColorSecondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onRequestPermission) {
                                Text(
                                    "Escanear música local",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily)
                                )
                            }
                        }
                    }
                }
            }

            // Welcome Header with Personalized User Name, Clickable Avatar -> Niveles ⭐, RPG Level Bar & Logros 🏆 Shortcut
            item {
                HomeWelcomeRpgHeader(
                    userName = userName,
                    userAvatar = userAvatar,
                    userAvatarUri = userAvatarUri,
                    equippedBadgeEmoji = equippedBadgeEmoji,
                    rpgProgress = rpgProgress,
                    claimableAchievementsCount = claimableAchievementsCount,
                    theme = theme,
                    onOpenLevelsClick = onOpenLevelsClick,
                    onOpenAchievementsClick = onOpenAchievementsClick
                )
            }

            if (showRioWrappedBanner) {
                item(key = "rio_wrapped_december_banner") {
                    RioWrappedDecemberBannerCard(
                        year = wrappedYear,
                        decemberListenMs = decemberListenMs,
                        theme = theme,
                        onOpenWrappedClick = onOpenRioWrapped
                    )
                }
            }

            if (isChristmasActive) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = customization.cardShape,
                        colors = CardDefaults.cardColors(
                            containerColor = theme.primaryColor.copy(alpha = 0.18f)
                        ),
                        border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(Color(0xFFFF5252), Color(0xFFFFD700), Color(0xFF4CAF50))))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFC62828).copy(alpha = 0.25f))
                                    .border(1.dp, Color(0xFFFF5252), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "🎄", fontSize = 22.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = Color(0xFFC62828).copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "ESPECIAL DE NAVIDAD 🎅",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "¡Felices Fiestas y Próspero Año Nuevo!",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorPrimary
                                )
                                Text(
                                    text = "Que la música llene de paz y alegría tus mejores momentos.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = theme.textColorSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Quick Mixes Carousel
            item {
                Column {
                    Text(
                        text = tr("Listas para ti", "Playlists for you"),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(playlists, key = { it.id }, contentType = { "playlist_card" }) { playlist ->
                            PlaylistCard(
                                playlist = playlist,
                                theme = theme,
                                onClick = { onPlaylistClick(playlist) }
                            )
                        }
                    }
                }
            }

            // Section Title: All Songs with Blind Random Button
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = tr("Todas las canciones", "All songs"),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                        Text(
                            text = tr("${songs.size} temas", "${songs.size} tracks"),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary
                        )
                    }

                    // Organization & Sort Button (🔤 Orden Alfabético, 🔠 Invertido, 🎲 Al Azar, ❓ Misterioso)
                    var isSortMenuExpanded by remember { mutableStateOf(false) }

                    Box {
                        IconButton(
                            onClick = {
                                onCycleSortMode()
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (sortMode != SongSortMode.ALPHABETICAL) {
                                        if (theme == PlayerThemeOption.MICHX_MONOCHROME) Color.White else theme.primaryColor
                                    } else theme.cardContainerColor
                                )
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (theme == PlayerThemeOption.MICHX_MONOCHROME) {
                                    androidx.compose.foundation.Canvas(modifier = Modifier.size(44.dp)) {
                                        val densityVal = density
                                        val p = android.graphics.Paint()
                                        p.textSize = 22 * densityVal
                                        p.textAlign = android.graphics.Paint.Align.CENTER
                                        p.colorFilter = android.graphics.ColorMatrixColorFilter(
                                            android.graphics.ColorMatrix().apply { setSaturation(0f) }
                                        )
                                        drawContext.canvas.nativeCanvas.drawText(
                                            sortMode.iconText,
                                            size.width / 2f,
                                            size.height / 2f + (22 * densityVal / 3.5f),
                                            p
                                        )
                                    }
                                } else {
                                    Text(
                                        text = sortMode.iconText,
                                        fontSize = 22.sp
                                    )
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = isSortMenuExpanded,
                            onDismissRequest = { isSortMenuExpanded = false },
                            modifier = Modifier.background(theme.cardContainerColor)
                        ) {
                            SongSortMode.entries
                                .filter { it != SongSortMode.MYSTERY || isMysteryModeUnlocked }
                                .forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(text = mode.iconText, fontSize = 20.sp)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (mode == sortMode) FontWeight.Bold else FontWeight.Normal,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (mode == sortMode) theme.primaryColor else theme.textColorPrimary
                                            )
                                        }
                                    },
                                    onClick = {
                                        isSortMenuExpanded = false
                                        onSelectSortMode(mode)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Empty State Card when permission is granted but 0 local audio files found
            if (hasPermission && songs.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = customization.cardShape,
                        colors = CardDefaults.cardColors(
                            containerColor = theme.cardContainerColor
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(24.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = theme.primaryColor,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Sin canciones encontradas",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "No se encontraron archivos de audio en el almacenamiento. Descarga o transfiere canciones MP3 y desliza hacia abajo para actualizar.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                                color = theme.textColorSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Real Song List Items (Sorted according to active SongSortMode)
            val activeSongId = songs.getOrNull(currentSongIndex)?.id
            itemsIndexed(
                items = displaySongs,
                key = { _, song -> song.id },
                contentType = { _, _ -> "song_row" }
            ) { _, song ->
                val isSelected = song.id == activeSongId
                SongListItem(
                    song = song,
                    isSelected = isSelected,
                    isPlaying = isPlaying && isSelected,
                    theme = theme,
                    isCensored = (sortMode == SongSortMode.MYSTERY),
                    onClick = { onSongSelect(song) },
                    onLongClick = { onSongLongClick(song) },
                    onAddToPlaylistClick = { onAddToPlaylistClick(song) }
                )
            }
        }
    }
}

@Composable
private fun GridListModeToggleButton(
    isGridView: Boolean,
    theme: PlayerThemeOption,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = theme.cardContainerColor.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isGridView) theme.primaryColor else Color.Transparent)
                    .clickable { if (!isGridView) onToggle(true) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = "Vista en cuadrícula",
                    tint = if (isGridView) onPrimaryColor else theme.textColorSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (!isGridView) theme.primaryColor else Color.Transparent)
                    .clickable { if (isGridView) onToggle(false) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ViewList,
                    contentDescription = "Vista en lista",
                    tint = if (!isGridView) onPrimaryColor else theme.textColorSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun FoldersContent(
    folders: List<MusicFolder>,
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    isGridView: Boolean = true,
    onToggleViewMode: (Boolean) -> Unit = {},
    onFolderClick: (MusicFolder) -> Unit,
    onCopyFolderToPlaylistClick: (MusicFolder) -> Unit = {}
) {
    val customization = theme.getCustomization()
    val isChristmasFolderActive = LocalChristmasFolderIconsActive.current
    val isMonochrome = (theme == PlayerThemeOption.MICHX_MONOCHROME)
    val totalAudioFilesCount = remember(folders) { folders.sumOf { it.songCount } }

    val explorerCardBorder = when {
        isChristmasFolderActive && !isMonochrome -> BorderStroke(
            1.25.dp,
            Brush.horizontalGradient(listOf(Color(0xFFFF5252), Color(0xFFFFD700), Color(0xFF4CAF50)))
        )
        isChristmasFolderActive -> BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
        else -> null
    }

    if (isGridView) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(2) }) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = customization.cardShape,
                    colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
                    border = explorerCardBorder
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isChristmasFolderActive) Icons.Default.Park else Icons.Default.Folder,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = if (isChristmasFolderActive) "Explorador de Almacenamiento 🎄" else "Explorador de Almacenamiento",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$totalAudioFilesCount archivos de audio encontrados",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                                color = theme.textColorSecondary
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isChristmasFolderActive) "Carpetas Locales ❄️" else "Carpetas Locales",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    GridListModeToggleButton(
                        isGridView = true,
                        theme = theme,
                        onToggle = onToggleViewMode
                    )
                }
            }

            items(folders, key = { it.id }) { folder ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onFolderClick(folder) },
                    shape = customization.cardShape,
                    colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
                    border = if (isChristmasFolderActive && !isMonochrome) {
                        BorderStroke(1.dp, Color(0xFFFFE082).copy(alpha = 0.28f))
                    } else {
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    }
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.08f)
                        ) {
                            FolderCoverArtwork(
                                folder = folder,
                                theme = theme,
                                cornerRadius = 0.dp,
                                iconSize = 42.dp,
                                modifier = Modifier.fillMaxSize()
                            )

                            Surface(
                                onClick = { onCopyFolderToPlaylistClick(folder) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(32.dp),
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                        contentDescription = "Copiar carpeta a playlist",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Text(
                                    text = "${folder.sizeMb} MB",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (folder.songCount == 1) "1 tema" else "${folder.songCount} temas",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                                color = theme.textColorSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = customization.cardShape,
                    colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
                    border = explorerCardBorder
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isChristmasFolderActive) Icons.Default.Park else Icons.Default.Folder,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = if (isChristmasFolderActive) "Explorador de Almacenamiento 🎄" else "Explorador de Almacenamiento",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$totalAudioFilesCount archivos de audio encontrados",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                                color = theme.textColorSecondary
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isChristmasFolderActive) "Carpetas Locales ❄️" else "Carpetas Locales",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    GridListModeToggleButton(
                        isGridView = false,
                        theme = theme,
                        onToggle = onToggleViewMode
                    )
                }
            }

            items(folders, key = { it.id }) { folder ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onFolderClick(folder) },
                    shape = customization.cardShape,
                    colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
                    border = if (isChristmasFolderActive && !isMonochrome) {
                        BorderStroke(1.dp, Color(0xFFFFE082).copy(alpha = 0.25f))
                    } else {
                        null
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .then(
                                    if (isChristmasFolderActive) {
                                        Modifier.border(
                                            width = 1.2.dp,
                                            brush = if (isMonochrome) {
                                                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.25f)))
                                            } else {
                                                Brush.linearGradient(listOf(Color(0xFFFFE082), Color(0xFFFF8A80), Color(0xFFA5D6A7)))
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .background(
                                    if (isMonochrome) Color.White.copy(alpha = 0.15f)
                                    else folder.iconColor.copy(alpha = 0.22f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isChristmasFolderActive) christmasFolderIconFor(folder.id) else Icons.Default.Folder,
                                contentDescription = null,
                                tint = when {
                                    isMonochrome -> Color.White
                                    isChristmasFolderActive -> Color(0xFFFFF8E1)
                                    else -> folder.iconColor
                                },
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = folder.path,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = theme.textColorSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${folder.songCount} temas",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary
                            )
                            Text(
                                text = "${folder.sizeMb} MB",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = theme.textColorSecondary
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        IconButton(
                            onClick = { onCopyFolderToPlaylistClick(folder) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = "Copiar carpeta a playlist",
                                tint = theme.primaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistsContent(
    playlists: List<Playlist>,
    smartPlaylists: List<Playlist> = emptyList(),
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    isGridView: Boolean = true,
    onToggleViewMode: (Boolean) -> Unit = {},
    onPlaylistClick: (Playlist) -> Unit,
    onCreateNewPlaylistClick: () -> Unit = {},
    onEditPlaylistClick: (Playlist) -> Unit = {},
    onDeletePlaylistClick: (Playlist) -> Unit = {}
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tus Listas de Reproducción",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val onlinePlaylistsCount = remember(playlists) { playlists.count { it.hasOnlineSongs } }
                val playlistsSubtitle = remember(playlists.size, onlinePlaylistsCount) {
                    buildString {
                        append(if (playlists.size == 1) "1 playlist guardada" else "${playlists.size} playlists guardadas")
                        if (onlinePlaylistsCount > 0) {
                            append(" • ")
                            append(if (onlinePlaylistsCount == 1) "1 con música online" else "$onlinePlaylistsCount con música online")
                        }
                    }
                }
                Text(
                    text = playlistsSubtitle,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            GridListModeToggleButton(
                isGridView = isGridView,
                theme = theme,
                onToggle = onToggleViewMode
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onCreateNewPlaylistClick,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(theme.primaryColor)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Nueva Lista",
                    tint = onPrimaryColor
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Automatic Smart Playlists Strip (Listas Inteligentes)
        if (smartPlaylists.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Listas Inteligentes Automáticas",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 6.dp)
                ) {
                    items(smartPlaylists, key = { it.id }) { smart ->
                        Surface(
                            onClick = { onPlaylistClick(smart) },
                            shape = RoundedCornerShape(16.dp),
                            color = theme.cardContainerColor.copy(alpha = 0.92f),
                            border = BorderStroke(1.2.dp, smart.gradientColors.first().copy(alpha = 0.65f)),
                            modifier = Modifier.width(168.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        Brush.linearGradient(
                                            smart.gradientColors.map { it.copy(alpha = 0.24f) }
                                        )
                                    )
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = smart.name,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${smart.songCount} ${if (smart.songCount == 1) "canción" else "canciones"}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.primaryColor
                                    )
                                    Text(
                                        text = smart.description.removePrefix("Automática • "),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (playlists.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = theme.cardContainerColor.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(theme.primaryColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LibraryMusic,
                                contentDescription = null,
                                tint = theme.primaryColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = "Sin playlists todavía",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                        Text(
                            text = "Crea tus listas con portada personalizada (imagen o GIF) para organizar tu música.",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onCreateNewPlaylistClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primaryColor,
                                contentColor = onPrimaryColor
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Crear mi primera playlist",
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            )
                        }
                    }
                }
            }
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    var showCardMenu by remember(playlist.id) { mutableStateOf(false) }
                    val gridDisplayName = cleanPlaylistDisplayName(playlist.name, theme)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlaylistClick(playlist) },
                        shape = customization.cardShape,
                        colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.08f)
                            ) {
                                PlaylistCoverArtwork(
                                    playlist = playlist,
                                    theme = theme,
                                    cornerRadius = 0.dp,
                                    iconSize = 42.dp,
                                    showGifBadge = true,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Top-left Online badge whenever playlist contains at least 1 online song
                                if (playlist.hasOnlineSongs) {
                                    OnlinePlaylistBadgePill(
                                        theme = theme,
                                        overImage = true,
                                        compact = true,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                    )
                                }

                                // Top-right frosted options button (Edit / Delete)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                ) {
                                    IconButton(
                                        onClick = { showCardMenu = true },
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.48f))
                                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Opciones de playlist",
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showCardMenu,
                                        onDismissRequest = { showCardMenu = false },
                                        containerColor = theme.cardContainerColor
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Editar y portada",
                                                    fontFamily = customization.fontFamily,
                                                    color = theme.textColorPrimary
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = null,
                                                    tint = theme.primaryColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                showCardMenu = false
                                                onEditPlaylistClick(playlist)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Eliminar",
                                                    fontFamily = customization.fontFamily,
                                                    color = Color(0xFFFF5E78),
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFF5E78),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                showCardMenu = false
                                                onDeletePlaylistClick(playlist)
                                            }
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = gridDisplayName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = formatPlaylistSongCountSubtitle(playlist),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                                    color = theme.textColorSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    var showRowMenu by remember(playlist.id) { mutableStateOf(false) }
                    val rowDisplayName = cleanPlaylistDisplayName(playlist.name, theme)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlaylistClick(playlist) },
                        shape = customization.cardShape,
                        colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlaylistCoverArtwork(
                                playlist = playlist,
                                theme = theme,
                                cornerRadius = 12.dp,
                                iconSize = 24.dp,
                                showGifBadge = true,
                                modifier = Modifier.size(56.dp)
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = rowDisplayName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (playlist.hasOnlineSongs) {
                                        OnlinePlaylistBadgePill(theme = theme, compact = true)
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = formatPlaylistSongCountSubtitle(playlist),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = theme.textColorSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showRowMenu = true },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Opciones de playlist",
                                        tint = theme.textColorSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showRowMenu,
                                    onDismissRequest = { showRowMenu = false },
                                    containerColor = theme.cardContainerColor
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Editar y portada",
                                                fontFamily = customization.fontFamily,
                                                color = theme.textColorPrimary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = null,
                                                tint = theme.primaryColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showRowMenu = false
                                            onEditPlaylistClick(playlist)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Eliminar",
                                                fontFamily = customization.fontFamily,
                                                color = Color(0xFFFF5E78),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = null,
                                                tint = Color(0xFFFF5E78),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showRowMenu = false
                                            onDeletePlaylistClick(playlist)
                                        }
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

@Composable
fun PlaylistCard(
    playlist: Playlist,
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    onClick: () -> Unit = {}
) {
    val customization = theme.getCustomization()
    val cardDisplayName = cleanPlaylistDisplayName(playlist.name, theme)

    Card(
        modifier = Modifier
            .width(146.dp)
            .height(166.dp)
            .clickable { onClick() },
        shape = customization.cardShape,
        colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            PlaylistCoverArtwork(
                playlist = playlist,
                theme = theme,
                cornerRadius = 0.dp,
                iconSize = 36.dp,
                showGifBadge = true,
                modifier = Modifier.fillMaxSize()
            )
            // Legibility gradient scrim at bottom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.82f)
                            )
                        )
                    )
            )
            if (playlist.hasOnlineSongs) {
                OnlinePlaylistBadgePill(
                    theme = theme,
                    overImage = true,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = cardDisplayName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatPlaylistSongCountSubtitle(playlist),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongListItem(
    song: Song,
    isSelected: Boolean,
    isPlaying: Boolean,
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    isCensored: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onAddToPlaylistClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    val haptic = LocalHapticFeedback.current

    val displayTitle = if (isCensored) {
        if (theme == PlayerThemeOption.MICHX_MONOCHROME) "Canción Sorpresa" else "🎵 Canción Sorpresa"
    } else {
        if (theme == PlayerThemeOption.MICHX_MONOCHROME) song.title.replace("🎵", "").trim() else song.title
    }
    val displayArtist = if (isCensored) "??? • MISTERIO" else "${song.artist} • ${song.album}"
    val displayTime = if (isCensored) "??:??" else song.formatTime(song.durationSeconds)

    val songGradientBrush = remember(song.id, theme) {
        val colors = if (theme == PlayerThemeOption.MICHX_MONOCHROME) {
            listOf(Color(0xFF454545), Color(0xFF1C1C1C))
        } else {
            song.gradientColors
        }
        Brush.linearGradient(colors)
    }

    val isKrisDevActive = (theme == PlayerThemeOption.DEV_KRIS && isSelected)
    val isMichDevActive = (theme == PlayerThemeOption.DEV_MICH && isSelected)
    val isTitoDevActive = (theme == PlayerThemeOption.DEV_TITO && isSelected)
    val isJoelDevActive = (theme == PlayerThemeOption.DEV_JOEL && isSelected)
    val isDevNeonActive = isKrisDevActive || isMichDevActive || isTitoDevActive || isJoelDevActive
    val devRowBgBrush = remember(theme, isDevNeonActive) {
        if (!isDevNeonActive) null else Brush.horizontalGradient(
            when {
                isKrisDevActive -> listOf(
                    Color(0xFF00D4FF).copy(alpha = 0.24f),
                    Color(0xFF1A75FF).copy(alpha = 0.14f),
                    Color(0xFF07152B).copy(alpha = 0.72f)
                )
                isTitoDevActive -> listOf(
                    Color(0xFFFFA6C9).copy(alpha = 0.26f),
                    Color(0xFFF48FB1).copy(alpha = 0.15f),
                    Color(0xFF230E1C).copy(alpha = 0.78f)
                )
                isJoelDevActive -> listOf(
                    Color(0xFFE5395B).copy(alpha = 0.26f),
                    Color(0xFFB8173D).copy(alpha = 0.16f),
                    Color(0xFF240A10).copy(alpha = 0.80f)
                )
                else -> listOf(
                    Color(0xFFE040FB).copy(alpha = 0.24f),
                    Color(0xFF7C4DFF).copy(alpha = 0.15f),
                    Color(0xFF17072E).copy(alpha = 0.76f)
                )
            }
        )
    }
    val devRowBorderBrush = remember(theme, isDevNeonActive) {
        if (!isDevNeonActive) null else Brush.horizontalGradient(
            when {
                isKrisDevActive -> listOf(Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFF00D4FF).copy(alpha = 0.55f))
                isTitoDevActive -> listOf(Color(0xFFFFD6E8), Color(0xFFFFA6C9), Color(0xFFF48FB1).copy(alpha = 0.60f))
                isJoelDevActive -> listOf(Color(0xFFFFB3C1), Color(0xFFE5395B), Color(0xFFB8173D).copy(alpha = 0.62f))
                else -> listOf(Color(0xFFFF5CFF), Color(0xFF7C4DFF), Color(0xFFE040FB).copy(alpha = 0.58f))
            }
        )
    }
    val devPillBarBrush = remember(theme, isDevNeonActive) {
        if (!isDevNeonActive) null else Brush.verticalGradient(
            when {
                isKrisDevActive -> listOf(Color(0xFFB8F6FF), Color(0xFF00D4FF), Color(0xFF1A75FF))
                isTitoDevActive -> listOf(Color(0xFFFFF0F6), Color(0xFFFFA6C9), Color(0xFFF48FB1))
                isJoelDevActive -> listOf(Color(0xFFFFD6DE), Color(0xFFE5395B), Color(0xFFB8173D))
                else -> listOf(Color(0xFFFFD54F), Color(0xFFE040FB), Color(0xFF7C4DFF))
            }
        )
    }
    val devThumbRimBrush = remember(theme, isDevNeonActive) {
        if (!isDevNeonActive) null else Brush.sweepGradient(
            when {
                isKrisDevActive -> listOf(Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFF00F0FF))
                isTitoDevActive -> listOf(Color(0xFFFFD6E8), Color(0xFFF48FB1), Color(0xFFFFE5B4), Color(0xFFFFD6E8))
                isJoelDevActive -> listOf(Color(0xFFFFB3C1), Color(0xFFE5395B), Color(0xFFFFD180), Color(0xFFFFB3C1))
                else -> listOf(Color(0xFFFF5CFF), Color(0xFF7C4DFF), Color(0xFFFF5CFF))
            }
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(customization.cardShape)
            .then(
                if (devRowBgBrush != null && devRowBorderBrush != null) {
                    Modifier
                        .background(devRowBgBrush)
                        .border(
                            width = 1.25.dp,
                            brush = devRowBorderBrush,
                            shape = customization.cardShape
                        )
                } else {
                    Modifier.background(
                        if (isSelected) {
                            if (theme == PlayerThemeOption.MICHX_MONOCHROME) Color.White.copy(alpha = 0.22f)
                            else theme.primaryColor.copy(alpha = 0.25f)
                        } else Color.Transparent
                    )
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (devPillBarBrush != null) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(devPillBarBrush)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .then(
                    if (devThumbRimBrush != null) {
                        Modifier.border(
                            width = 1.4.dp,
                            brush = devThumbRimBrush,
                            shape = RoundedCornerShape(10.dp)
                        )
                    } else {
                        Modifier
                    }
                )
                .background(songGradientBrush),
            contentAlignment = Alignment.Center
        ) {
            if (!isCensored && !song.customCoverPath.isNullOrBlank()) {
                CustomSongCoverImage(
                    coverPath = song.customCoverPath,
                    modifier = Modifier.matchParentSize()
                )
            }
            if (isCensored) {
                @Suppress("DEPRECATION")
                Icon(
                    imageVector = Icons.Default.HelpOutline,
                    contentDescription = "Canción Sorpresa",
                    tint = theme.primaryColor,
                    modifier = Modifier.size(24.dp)
                )
            } else if (isSelected && isPlaying) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = "Reproduciendo",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            } else if (isSelected) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Seleccionado",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = customization.fontFamily
                ),
                color = if (isSelected) theme.primaryColor else theme.textColorPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = displayArtist,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                color = theme.textColorSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = displayTime,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
            color = theme.textColorSecondary
        )

        IconButton(onClick = onAddToPlaylistClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                contentDescription = "Agregar a playlist",
                tint = theme.textColorSecondary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    song: Song,
    playlists: List<Playlist>,
    theme: PlayerThemeOption,
    isCensored: Boolean = false,
    onDismiss: () -> Unit,
    onPlaylistSelect: (Playlist) -> Unit,
    onCreateNewClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customization = theme.getCustomization()
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.cardContainerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Añadir a Playlist",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = if (isCensored) "Canción Sorpresa" else song.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onCreateNewClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Crear nueva", tint = onPrimaryColor)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    val alreadyAdded = playlist.songIds.contains(song.id)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlaylistSelect(playlist) },
                        shape = customization.cardShape,
                        colors = CardDefaults.cardColors(
                            containerColor = if (alreadyAdded) {
                                theme.primaryColor.copy(alpha = 0.14f)
                            } else {
                                theme.surfaceColor.copy(alpha = 0.55f)
                            }
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (alreadyAdded) theme.primaryColor.copy(alpha = 0.4f) else Color.Transparent
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlaylistCoverArtwork(
                                playlist = playlist,
                                theme = theme,
                                cornerRadius = 10.dp,
                                iconSize = 20.dp,
                                modifier = Modifier.size(46.dp)
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = cleanPlaylistDisplayName(playlist.name, theme),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (playlist.hasOnlineSongs) {
                                        OnlinePlaylistBadgePill(theme = theme, compact = true)
                                    }
                                }
                                Text(
                                    text = formatPlaylistSongCountSubtitle(playlist),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = theme.textColorSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                imageVector = if (alreadyAdded) Icons.Default.Check else Icons.Default.Add,
                                contentDescription = if (alreadyAdded) "Ya añadida" else "Añadir",
                                tint = theme.primaryColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainHomeScreenPreview() {
    Rio_PlayerTheme(darkTheme = true) {
        MainHomeScreen()
    }
}
