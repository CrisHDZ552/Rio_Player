package com.example.rio_player.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.R
import com.example.rio_player.data.AppLanguageManager
import com.example.rio_player.data.AppLanguageOption
import com.example.rio_player.data.AppUpdateManager
import com.example.rio_player.data.AvatarStorageManager
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.GoogleDriveBackupManager
import com.example.rio_player.data.GooglePendingAction
import com.example.rio_player.data.HeaderDisplayMode
import com.example.rio_player.data.HeaderWeatherManager
import com.example.rio_player.data.NetworkUsageManager
import com.example.rio_player.data.PerformanceOptimizationManager
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.ResolvedLanguage
import com.example.rio_player.data.UserProfileManager
import com.example.rio_player.data.WeatherLoadState
import com.example.rio_player.data.formatTemperature
import com.example.rio_player.data.resolveHeaderNetworkBadgeState
import com.example.rio_player.ui.i18n.LocalAppLanguage
import com.example.rio_player.ui.i18n.LocalAppLanguageOption
import com.example.rio_player.ui.i18n.LocalOnLanguageOptionChanged
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.MusicFolder
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.LocalPerformanceController
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import com.example.rio_player.ui.theme.Rio_PlayerTheme
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import com.example.rio_player.ui.theme.getSwitchColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

@Composable
fun UserAvatarView(
    avatarEmoji: String,
    avatarUriString: String?,
    modifier: Modifier = Modifier,
    sizeDp: Int = 48,
    textSizeSp: Int = 24,
    colorFilter: ColorFilter? = null
) {
    val context = LocalContext.current
    val profileManager = remember { UserProfileManager(context) }
    var bitmap by remember(avatarUriString) { mutableStateOf<ImageBitmap?>(null) }
    var isGifAvatar by remember(avatarUriString) {
        mutableStateOf(!avatarUriString.isNullOrEmpty() && avatarUriString.endsWith(".gif", ignoreCase = true))
    }
    var gifIntrinsicWidth by remember(avatarUriString) { mutableStateOf(1f) }
    var gifIntrinsicHeight by remember(avatarUriString) { mutableStateOf(1f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    val framingScale = remember(avatarUriString, isGifAvatar) { profileManager.getAvatarScale() }
    val framingNormX = remember(avatarUriString, isGifAvatar) { profileManager.getAvatarOffsetX() }
    val framingNormY = remember(avatarUriString, isGifAvatar) { profileManager.getAvatarOffsetY() }

    LaunchedEffect(avatarUriString) {
        if (!avatarUriString.isNullOrEmpty()) {
            val detectedGif = if (avatarUriString.endsWith(".gif", ignoreCase = true)) {
                true
            } else {
                withContext(Dispatchers.IO) {
                    AvatarStorageManager.isGifSource(context, avatarUriString)
                }
            }
            isGifAvatar = detectedGif
            if (detectedGif) {
                bitmap = null
            } else {
                val loadedBitmap = withContext(Dispatchers.IO) {
                    AvatarStorageManager.decodePreviewBitmap(context, avatarUriString, maxDimension = 512)
                }
                bitmap = loadedBitmap?.asImageBitmap()
            }
        } else {
            bitmap = null
            isGifAvatar = false
        }
    }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .onSizeChanged { boxSize = it }
            .then(modifier),
        contentAlignment = Alignment.Center
    ) {
        if (isGifAvatar && !avatarUriString.isNullOrEmpty()) {
            val side = boxSize.width.toFloat().coerceAtLeast(1f)
            val baseScale = max(side / gifIntrinsicWidth, side / gifIntrinsicHeight)
            val dispW = gifIntrinsicWidth * baseScale * framingScale
            val dispH = gifIntrinsicHeight * baseScale * framingScale
            val maxPanX = ((dispW - side) / 2f).coerceAtLeast(0f)
            val maxPanY = ((dispH - side) / 2f).coerceAtLeast(0f)
            val applyGrayscale = colorFilter != null

            LoopingGifView(
                sourceUriOrPath = avatarUriString,
                maxDimension = 280,
                isMonochrome = applyGrayscale,
                scale = framingScale,
                translationXPx = framingNormX * maxPanX,
                translationYPx = framingNormY * maxPanY,
                contentDescription = "Avatar GIF de Usuario",
                onIntrinsicSizeKnown = { w, h ->
                    gifIntrinsicWidth = w
                    gifIntrinsicHeight = h
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = "Avatar de Usuario",
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            if (colorFilter != null) {
                androidx.compose.foundation.Canvas(modifier = Modifier.size(sizeDp.dp)) {
                    val densityVal = density
                    val p = android.graphics.Paint()
                    p.textSize = textSizeSp * densityVal
                    p.textAlign = android.graphics.Paint.Align.CENTER
                    p.colorFilter = android.graphics.ColorMatrixColorFilter(
                        android.graphics.ColorMatrix().apply { setSaturation(0f) }
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        avatarEmoji,
                        size.width / 2f,
                        size.height / 2f + (textSizeSp * densityVal / 3.5f),
                        p
                    )
                }
            } else {
                Text(text = avatarEmoji, fontSize = textSizeSp.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentTheme: PlayerThemeOption,
    modifier: Modifier = Modifier,
    availableFolders: List<MusicFolder> = emptyList(),
    blockedFolders: Set<String> = emptySet(),
    seekStepSeconds: Int = 10,
    notificationControlMode: String = PlaybackStateStore.NOTIFICATION_MODE_SEEK,
    isCheckingUpdates: Boolean = false,
    onCheckForUpdatesClick: () -> Unit = {},
    onOpenBugReportClick: () -> Unit = {},
    onOpenThemesClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onProfileUpdated: (String, String, String?) -> Unit = { _, _, _ -> },
    onBlockedFoldersChanged: (Set<String>) -> Unit = {},
    onSeekStepChanged: (Int) -> Unit = {},
    onNotificationControlModeChanged: (String) -> Unit = {},
    onCloudBackupRestored: () -> Unit = {}
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val currentLanguage = LocalAppLanguage.current
    val selectedLanguageOption = LocalAppLanguageOption.current
    val onLanguageOptionChanged = LocalOnLanguageOptionChanged.current
    val isEnglishUi = currentLanguage == ResolvedLanguage.ENGLISH
    val systemLanguageLabel = remember(configuration, currentLanguage) {
        AppLanguageManager.getSystemLanguageLabel(configuration, currentLanguage)
    }
    val profileManager = remember { UserProfileManager(context) }

    var activeCategory by remember { mutableStateOf<SettingsCategory?>(null) }

    // Intercept system back button to navigate from a sub-screen back to the Settings Hub,
    // without blocking screens layered on top of Settings (such as ThemesScreen).
    val isScreenTopActive = LocalScreenAnimationsActive.current
    BackHandler(enabled = activeCategory != null && isScreenTopActive) {
        activeCategory = null
    }

    var userNameInput by remember { mutableStateOf(profileManager.getUserName()) }
    val initialUserNameOnOpen = remember { profileManager.getUserName().trim() }
    val latestUserNameRef = rememberUpdatedState(userNameInput)
    LaunchedEffect(userNameInput) {
        val trimmed = userNameInput.trim()
        if (trimmed.isNotEmpty() && !trimmed.equals(initialUserNameOnOpen, ignoreCase = false)) {
            kotlinx.coroutines.delay(1_200L)
            com.example.rio_player.data.PlaybackStateStore(context).markUsernameChanged()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            val trimmed = latestUserNameRef.value.trim()
            if (trimmed.isNotEmpty() && !trimmed.equals(initialUserNameOnOpen, ignoreCase = false)) {
                com.example.rio_player.data.PlaybackStateStore(context).markUsernameChanged()
            }
        }
    }
    var userAvatarInput by remember { mutableStateOf(profileManager.getUserAvatar()) }
    var userAvatarUriInput by remember { mutableStateOf(profileManager.getUserAvatarUri()) }
    var blockedFoldersSet by remember(blockedFolders) { mutableStateOf(blockedFolders) }
    val installedVersion = remember { AppUpdateManager.getInstalledVersionName(context) }
    val installedBuild = remember { AppUpdateManager.getInstalledVersionCode(context) }
    var autoCheckUpdates by remember { mutableStateOf(AppUpdateManager.isAutoCheckEnabled(context)) }
    var autoDetectBugPrompt by remember { mutableStateOf(BugReportManager.isAutoDetectPromptEnabled(context)) }
    val developerTelegramTarget = remember { BugReportManager.resolveTelegramTarget() }

    LaunchedEffect(context) {
        NetworkUsageManager.init(context)
        HeaderWeatherManager.init(context)
        GoogleDriveBackupManager.init(context)
    }
    val networkUsageSettings by NetworkUsageManager.settings.collectAsState()
    val activeNetworkTransport by HeaderWeatherManager.activeTransport.collectAsState()
    val weatherSettings by HeaderWeatherManager.settings.collectAsState()
    val weatherState by HeaderWeatherManager.weatherState.collectAsState()
    val weatherNetworkAvailability by HeaderWeatherManager.networkAvailability.collectAsState()
    val googleAccountState by GoogleDriveBackupManager.accountState.collectAsState()
    val googleActionState by GoogleDriveBackupManager.actionState.collectAsState()
    val cloudScope = rememberCoroutineScope()

    var pendingCropSource by remember { mutableStateOf<String?>(null) }
    var avatarRenderRefreshKey by remember { mutableIntStateOf(0) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCropSource = uri.toString()
        }
    }

    var highQualityAudio by remember { mutableStateOf(true) }
    var autoScanOnStart by remember { mutableStateOf(true) }
    val perfState = LocalPerformanceOptimization.current
    val perfController = LocalPerformanceController.current
    val perfSettings = perfState.settings
    var currentSeekStep by remember(seekStepSeconds) { mutableIntStateOf(seekStepSeconds) }
    var currentNotificationControlMode by remember(notificationControlMode) { mutableStateOf(notificationControlMode) }

    val syncLocalUiAfterCloudRestore: () -> Unit = {
        val restoredName = profileManager.getUserName()
        val restoredAvatar = profileManager.getUserAvatar()
        val restoredUri = profileManager.getUserAvatarUri()
        userNameInput = restoredName
        userAvatarInput = restoredAvatar
        userAvatarUriInput = restoredUri
        avatarRenderRefreshKey += 1
        onProfileUpdated(restoredName, restoredAvatar, restoredUri)

        val stateStore = PlaybackStateStore(context)
        blockedFoldersSet = stateStore.getBlockedFolders()
        currentSeekStep = stateStore.getSeekStepSeconds()
        currentNotificationControlMode = stateStore.getNotificationControlMode()

        onLanguageOptionChanged(AppLanguageManager.getSavedLanguage(context))
        perfController.updateSettings { PerformanceOptimizationManager.loadSettings(context) }
        onCloudBackupRestored()
    }

    val triggerGoogleCloudAction = rememberGoogleCloudActionLauncher(
        onRestoredSuccess = syncLocalUiAfterCloudRestore
    )

    val isMonochrome = currentTheme == PlayerThemeOption.MICHX_MONOCHROME
    val isKrisDev = currentTheme == PlayerThemeOption.DEV_KRIS
    val isMichDev = currentTheme == PlayerThemeOption.DEV_MICH
    val isTitoDev = currentTheme == PlayerThemeOption.DEV_TITO
    val isJoelDev = currentTheme == PlayerThemeOption.DEV_JOEL
    val customization = currentTheme.getCustomization()
    val switchColors = currentTheme.getSwitchColors()
    val onPrimaryColor = remember(currentTheme) {
        if (currentTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    val cardBorderColor = remember(currentTheme, customization) {
        (customization.borderColor ?: currentTheme.primaryColor).copy(alpha = 0.24f)
    }
    val dividerColor = currentTheme.textColorSecondary.copy(alpha = 0.14f)
    val blockedCount = remember(availableFolders, blockedFoldersSet) {
        availableFolders.count { folder ->
            blockedFoldersSet.contains(folder.name) || blockedFoldersSet.contains(folder.path)
        }
    }

    val topHighlightBrush = remember(currentTheme) {
        when {
            isKrisDev -> Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF1A75FF), Color(0xFF00F0FF), Color(0xFF1A75FF), Color.Transparent))
            isMichDev -> Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF7C4DFF), Color(0xFFFF5CFF), Color(0xFF7C4DFF), Color.Transparent))
            isTitoDev -> Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFF48FB1), Color(0xFFFFD6E8), Color(0xFFF48FB1), Color.Transparent))
            isJoelDev -> Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFB8173D), Color(0xFFFF8FA3), Color(0xFFB8173D), Color.Transparent))
            else -> null
        }
    }

    val screenTitle = when (activeCategory) {
        null -> tr("Configuración", "Settings")
        SettingsCategory.PROFILE -> tr("Mi Perfil", "My Profile")
        SettingsCategory.PERSONALIZATION -> tr("Personalización", "Personalization")
        SettingsCategory.PLAYBACK -> tr("Reproducción y Audio", "Playback & Audio")
        SettingsCategory.PERFORMANCE -> tr("Rendimiento y Fluidez", "Performance")
        SettingsCategory.GENERAL_LIBRARY -> tr("General y Biblioteca", "General & Library")
        SettingsCategory.NETWORK -> tr("Red y Datos", "Network & Data")
        SettingsCategory.SYSTEM -> tr("Sistema y Soporte", "System & Support")
    }
    val screenSubtitle = when (activeCategory) {
        null -> if (isMonochrome) "MichX Clásico B&W • v$installedVersion" else "${currentTheme.title} • v$installedVersion"
        else -> tr("Configuración", "Settings")
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = currentTheme.surfaceColor.copy(alpha = 1f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SpecialThemeBackgroundOverlay(theme = currentTheme)

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = currentTheme.surfaceColor.copy(alpha = 0.92f),
                topBar = {
                    TopAppBar(
                        title = {
                            AnimatedContent(
                                targetState = screenTitle to screenSubtitle,
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                                label = "settingsTopBarTitle"
                            ) { (titleText, subtitleText) ->
                                Column {
                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = subtitleText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    if (activeCategory != null) {
                                        activeCategory = null
                                    } else {
                                        onBackClick()
                                    }
                                },
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(currentTheme.cardContainerColor.copy(alpha = 0.85f))
                                    .border(1.dp, cardBorderColor, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = tr("Volver", "Back"),
                                    tint = currentTheme.textColorPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = currentTheme.cardContainerColor.copy(alpha = 0.96f)
                        )
                    )
                }
            ) { paddingValues ->
            AnimatedContent(
                targetState = activeCategory,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                transitionSpec = {
                    val enteringSubScreen = initialState == null && targetState != null
                    if (enteringSubScreen) {
                        (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(220)) { -it / 6 } + fadeOut(tween(160)))
                    } else {
                        (slideInHorizontally(tween(240)) { -it / 6 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(160)))
                    }
                },
                label = "settingsCategoryNavigation"
            ) { currentCategory ->
                when (currentCategory) {
                    null -> {
                        val networkBadgeState = remember(networkUsageSettings, activeNetworkTransport) {
                            resolveHeaderNetworkBadgeState(networkUsageSettings, activeNetworkTransport)
                        }
                        val activeSnapshot = (weatherState as? WeatherLoadState.Ready)?.snapshot
                        val personalizationBadge = when {
                            weatherSettings.displayMode == HeaderDisplayMode.WEATHER && !weatherNetworkAvailability.isOnlineAndAllowed -> "OFFLINE"
                            weatherSettings.displayMode == HeaderDisplayMode.WEATHER && activeSnapshot != null ->
                                formatTemperature(activeSnapshot.temperatureCelsius, weatherSettings.temperatureUnit)
                            weatherSettings.displayMode == HeaderDisplayMode.WEATHER -> tr("CLIMA", "WEATHER")
                            else -> tr("HORA", "CLOCK")
                        }
                        val performanceBadge = when {
                            perfSettings.isOptimizedMode -> tr("FRÍO", "COOL")
                            perfSettings.targetFpsLimit == PerformanceOptimizationManager.FPS_LIMIT_30 -> "30 FPS"
                            perfSettings.targetFpsLimit == PerformanceOptimizationManager.FPS_LIMIT_60 -> "60 FPS"
                            perfSettings.targetFpsLimit == PerformanceOptimizationManager.FPS_LIMIT_120 -> "120 FPS"
                            else -> "AUTO"
                        }
                        val languageBadge = when (selectedLanguageOption) {
                            AppLanguageOption.SYSTEM -> "AUTO"
                            AppLanguageOption.SPANISH -> "ES"
                            AppLanguageOption.ENGLISH -> "EN"
                        }
                        val accentPalette = remember(currentTheme) {
                            when {
                                isKrisDev -> listOf(
                                    Color(0xFF00F0FF),
                                    Color(0xFF00D4FF),
                                    Color(0xFF7CE8FF),
                                    Color(0xFF38B6FF),
                                    Color(0xFF00C2FF),
                                    Color(0xFF4D94FF)
                                )
                                isMichDev -> listOf(
                                    Color(0xFFFF5CFF),
                                    Color(0xFFE040FB),
                                    Color(0xFFB388FF),
                                    Color(0xFFEA80FC),
                                    Color(0xFF9D6BFF),
                                    Color(0xFFFF80FF)
                                )
                                isTitoDev -> listOf(
                                    Color(0xFFFFA6C9),
                                    Color(0xFFFFD6E8),
                                    Color(0xFFFFB8D2),
                                    Color(0xFFF48FB1),
                                    Color(0xFFFFE5B4),
                                    Color(0xFFFF8AB3)
                                )
                                isJoelDev -> listOf(
                                    Color(0xFFE5395B),
                                    Color(0xFFFF8FA3),
                                    Color(0xFFD81B48),
                                    Color(0xFFFFB3C1),
                                    Color(0xFFFFD180),
                                    Color(0xFFB8173D)
                                )
                                else -> listOf(
                                    currentTheme.primaryColor,
                                    Color(0xFFB388FF),
                                    Color(0xFF00E676),
                                    Color(0xFF40C4FF),
                                    Color(0xFF29B6F6),
                                    Color(0xFFFF8A80)
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // 1. HERO PROFILE CARD -> Opens Profile Sub-Screen
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(customization.cardShape)
                                        .clickable { activeCategory = SettingsCategory.PROFILE },
                                    shape = customization.cardShape,
                                    color = currentTheme.cardContainerColor,
                                    border = BorderStroke(1.dp, cardBorderColor),
                                    tonalElevation = 2.dp
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (topHighlightBrush != null) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(2.dp)
                                                    .background(topHighlightBrush)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = listOf(
                                                            currentTheme.primaryColor.copy(alpha = 0.16f),
                                                            Color.Transparent,
                                                            currentTheme.secondaryColor.copy(alpha = 0.09f)
                                                        )
                                                    )
                                                )
                                                .padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(contentAlignment = Alignment.BottomEnd) {
                                                androidx.compose.runtime.key(avatarRenderRefreshKey) {
                                                    UserAvatarView(
                                                        avatarEmoji = userAvatarInput,
                                                        avatarUriString = userAvatarUriInput,
                                                        sizeDp = 62,
                                                        textSizeSp = 30,
                                                        colorFilter = if (isMonochrome) {
                                                            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                                                        } else null,
                                                        modifier = Modifier
                                                            .background(currentTheme.primaryColor.copy(alpha = 0.22f))
                                                            .border(2.dp, currentTheme.primaryColor, CircleShape)
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(currentTheme.primaryColor)
                                                        .border(2.dp, currentTheme.cardContainerColor, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Edit,
                                                        contentDescription = tr("Editar perfil", "Edit profile"),
                                                        tint = onPrimaryColor,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(14.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = userNameInput.ifBlank { UserProfileManager.DEFAULT_NAME },
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                val avatarStatusSubtitle = when {
                                                    googleAccountState.isLinked -> {
                                                        val acct = googleAccountState.email ?: tr("Google vinculado", "Google linked")
                                                        tr("Google: $acct", "Google: $acct")
                                                    }
                                                    userAvatarUriInput.isNullOrEmpty() -> tr("Perfil local • Toca para personalizar", "Local profile • Tap to customize")
                                                    userAvatarUriInput!!.endsWith(".gif", ignoreCase = true) -> tr("GIF animado • Toca para editar", "Animated GIF • Tap to edit")
                                                    else -> tr("Foto guardada • Toca para editar", "Saved photo • Tap to edit")
                                                }
                                                Text(
                                                    text = avatarStatusSubtitle,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                    color = currentTheme.textColorSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = currentTheme.primaryColor.copy(alpha = 0.16f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(start = 11.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = tr("Perfil", "Profile"),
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
                                    }
                                }
                            }

                            // 2. QUICK 1-TAP ACTION PILLS (Temas + Modo sin conexión)
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Quick Jump: Themes
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onOpenThemesClick() },
                                        shape = RoundedCornerShape(16.dp),
                                        color = currentTheme.cardContainerColor,
                                        border = BorderStroke(1.dp, cardBorderColor)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Brush.linearGradient(currentTheme.gradientColors))
                                                    .border(1.dp, currentTheme.primaryColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Palette,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = tr("Temas", "Themes"),
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (isMonochrome) "MichX B&W" else currentTheme.title,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                    color = currentTheme.primaryColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    // Quick Toggle: App Offline Mode
                                    val isAppOffline = networkUsageSettings.isAllNetworkBlocked
                                    val offlineAccent = when {
                                        isMonochrome -> Color.White
                                        isAppOffline -> Color(0xFFFFB74D)
                                        else -> currentTheme.primaryColor
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                NetworkUsageManager.setBlockAllNetwork(context, !isAppOffline)
                                            },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isAppOffline && !isMonochrome) {
                                            Color(0xFFFFB74D).copy(alpha = 0.14f)
                                        } else {
                                            currentTheme.cardContainerColor
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isAppOffline) offlineAccent.copy(alpha = 0.5f) else cardBorderColor
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(offlineAccent.copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isAppOffline) Icons.Default.CloudOff else headerNetworkBadgeIcon(networkBadgeState),
                                                    contentDescription = null,
                                                    tint = offlineAccent,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isAppOffline) tr("Offline", "Offline") else tr("Conexión", "Network"),
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (isAppOffline) tr("Bloqueado", "Blocked") else networkBadgeState.getCompactLabel(isEnglishUi),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                    color = offlineAccent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. GROUP A: PERSONALIZACIÓN Y EXPERIENCIA
                            item {
                                SettingsSectionContainer(
                                    sectionLabel = tr("PERSONALIZACIÓN Y EXPERIENCIA", "PERSONALIZATION & EXPERIENCE"),
                                    theme = currentTheme,
                                    customization = customization,
                                    borderColor = cardBorderColor
                                ) {
                                    SettingsCategoryHubRow(
                                        icon = Icons.Default.Palette,
                                        iconAccent = accentPalette[0],
                                        title = tr("Personalización", "Personalization"),
                                        subtitle = tr("Temas, barra superior, clima y widgets", "Themes, header bar, weather & widgets"),
                                        badgeText = personalizationBadge,
                                        badgeTint = if (weatherSettings.displayMode == HeaderDisplayMode.WEATHER && !weatherNetworkAvailability.isOnlineAndAllowed) {
                                            Color(0xFFFFB74D)
                                        } else {
                                            accentPalette[0]
                                        },
                                        theme = currentTheme,
                                        customization = customization,
                                        onClick = { activeCategory = SettingsCategory.PERSONALIZATION }
                                    )

                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                                    SettingsCategoryHubRow(
                                        icon = Icons.Default.GraphicEq,
                                        iconAccent = accentPalette[1],
                                        title = tr("Reproducción y Audio", "Playback & Audio"),
                                        subtitle = tr("Salto rápido, controles, audio HD y vinilo", "Quick seek, controls, HD audio & vinyl"),
                                        badgeText = "±${currentSeekStep}s",
                                        badgeTint = accentPalette[1],
                                        theme = currentTheme,
                                        customization = customization,
                                        onClick = { activeCategory = SettingsCategory.PLAYBACK }
                                    )

                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                                    SettingsCategoryHubRow(
                                        icon = if (perfSettings.isOptimizedMode) Icons.Default.Bolt else Icons.Default.Speed,
                                        iconAccent = accentPalette[2],
                                        title = tr("Rendimiento y Fluidez", "Performance"),
                                        subtitle = tr("Animaciones, protección térmica y FPS", "Animations, thermal guard & FPS"),
                                        badgeText = performanceBadge,
                                        badgeTint = accentPalette[2],
                                        theme = currentTheme,
                                        customization = customization,
                                        onClick = { activeCategory = SettingsCategory.PERFORMANCE }
                                    )
                                }
                            }

                            // 4. GROUP B: AJUSTES GENERALES
                            item {
                                SettingsSectionContainer(
                                    sectionLabel = tr("AJUSTES GENERALES", "GENERAL SETTINGS"),
                                    theme = currentTheme,
                                    customization = customization,
                                    borderColor = cardBorderColor
                                ) {
                                    val librarySubtitle = if (blockedCount > 0) {
                                        tr(
                                            "Idioma • $blockedCount carpetas ocultas",
                                            "Language • $blockedCount hidden folders"
                                        )
                                    } else {
                                        tr(
                                            "Idioma, escaneo y carpetas de música",
                                            "Language, scanning & music folders"
                                        )
                                    }
                                    SettingsCategoryHubRow(
                                        icon = Icons.Default.Tune,
                                        iconAccent = accentPalette[3],
                                        title = tr("General y Biblioteca", "General & Library"),
                                        subtitle = librarySubtitle,
                                        badgeText = languageBadge,
                                        badgeTint = accentPalette[3],
                                        theme = currentTheme,
                                        customization = customization,
                                        onClick = { activeCategory = SettingsCategory.GENERAL_LIBRARY }
                                    )

                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                                    val networkAccent = if (!networkBadgeState.isOnlineAndAllowed && !isMonochrome) {
                                        Color(0xFFFFB74D)
                                    } else {
                                        accentPalette[4]
                                    }
                                    SettingsCategoryHubRow(
                                        icon = if (networkBadgeState.isOnlineAndAllowed) Icons.Default.Wifi else headerNetworkBadgeIcon(networkBadgeState),
                                        iconAccent = networkAccent,
                                        title = tr("Red y Datos", "Network & Data"),
                                        subtitle = tr("Modo sin conexión, Wi-Fi y datos móviles", "Offline mode, Wi-Fi & mobile data"),
                                        badgeText = if (networkBadgeState.isOnlineAndAllowed) {
                                            networkBadgeState.getCompactLabel(isEnglishUi)
                                        } else {
                                            tr("OFFLINE", "OFFLINE")
                                        },
                                        badgeTint = networkAccent,
                                        theme = currentTheme,
                                        customization = customization,
                                        onClick = { activeCategory = SettingsCategory.NETWORK }
                                    )

                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)

                                    SettingsCategoryHubRow(
                                        icon = Icons.Default.SystemUpdate,
                                        iconAccent = accentPalette[5],
                                        title = tr("Sistema y Soporte", "System & Support"),
                                        subtitle = tr("Actualizaciones, reportes de fallo y versión", "Updates, bug reports & version"),
                                        badgeText = "v$installedVersion",
                                        badgeTint = accentPalette[5],
                                        theme = currentTheme,
                                        customization = customization,
                                        onClick = { activeCategory = SettingsCategory.SYSTEM }
                                    )
                                }
                            }

                            // 5. FOOTER SIGNATURE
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

                    SettingsCategory.PROFILE -> {
                        SettingsProfileSubScreen(
                            currentTheme = currentTheme,
                            customization = customization,
                            cardBorderColor = cardBorderColor,
                            dividerColor = dividerColor,
                            onPrimaryColor = onPrimaryColor,
                            isMonochrome = isMonochrome,
                            isEnglishUi = isEnglishUi,
                            userNameInput = userNameInput,
                            userAvatarInput = userAvatarInput,
                            userAvatarUriInput = userAvatarUriInput,
                            avatarRenderRefreshKey = avatarRenderRefreshKey,
                            googleAccountState = googleAccountState,
                            googleActionState = googleActionState,
                            networkAvailability = weatherNetworkAvailability,
                            onUserNameChanged = { newName ->
                                userNameInput = newName
                                profileManager.saveUserName(newName)
                                onProfileUpdated(newName, userAvatarInput, userAvatarUriInput)
                            },
                            onPickPhotoOrGifClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onCropExistingClick = { pendingCropSource = userAvatarUriInput },
                            onRemoveAvatarUriClick = {
                                AvatarStorageManager.deleteStoredAvatars(context)
                                userAvatarUriInput = null
                                profileManager.saveUserAvatarUri(null)
                                onProfileUpdated(userNameInput, userAvatarInput, null)
                            },
                            onSelectEmojiPreset = { avatar ->
                                AvatarStorageManager.deleteStoredAvatars(context)
                                userAvatarInput = avatar
                                userAvatarUriInput = null
                                profileManager.saveUserAvatar(avatar)
                                profileManager.saveUserAvatarUri(null)
                                onProfileUpdated(userNameInput, avatar, null)
                            },
                            onLinkGoogleClick = { triggerGoogleCloudAction(GooglePendingAction.LINK_ONLY) },
                            onBackupToGoogleClick = { triggerGoogleCloudAction(GooglePendingAction.BACKUP_NOW) },
                            onRestoreFromGoogleClick = { triggerGoogleCloudAction(GooglePendingAction.RESTORE_NOW) },
                            onDeleteCloudBackupClick = { triggerGoogleCloudAction(GooglePendingAction.DELETE_REMOTE_BACKUP) },
                            onUnlinkGoogleClick = {
                                cloudScope.launch {
                                    GoogleDriveBackupManager.unlinkAccount(context)
                                }
                            }
                        )
                    }

                    SettingsCategory.PERSONALIZATION -> {
                        SettingsPersonalizationSubScreen(
                            currentTheme = currentTheme,
                            customization = customization,
                            cardBorderColor = cardBorderColor,
                            dividerColor = dividerColor,
                            onPrimaryColor = onPrimaryColor,
                            isMonochrome = isMonochrome,
                            currentLanguage = currentLanguage,
                            weatherSettings = weatherSettings,
                            weatherState = weatherState,
                            weatherNetworkAvailability = weatherNetworkAvailability,
                            networkUsageSettings = networkUsageSettings,
                            activeNetworkTransport = activeNetworkTransport,
                            onOpenThemesClick = onOpenThemesClick
                        )
                    }

                    SettingsCategory.PLAYBACK -> {
                        SettingsPlaybackSubScreen(
                            currentTheme = currentTheme,
                            customization = customization,
                            cardBorderColor = cardBorderColor,
                            dividerColor = dividerColor,
                            onPrimaryColor = onPrimaryColor,
                            switchColors = switchColors,
                            currentSeekStep = currentSeekStep,
                            currentNotificationControlMode = currentNotificationControlMode,
                            highQualityAudio = highQualityAudio,
                            onSeekStepSelected = { seconds ->
                                currentSeekStep = seconds
                                onSeekStepChanged(seconds)
                            },
                            onNotificationControlModeSelected = { mode ->
                                currentNotificationControlMode = mode
                                onNotificationControlModeChanged(mode)
                            },
                            onHighQualityAudioChanged = { highQualityAudio = it }
                        )
                    }

                    SettingsCategory.PERFORMANCE -> {
                        SettingsPerformanceSubScreen(
                            currentTheme = currentTheme,
                            customization = customization,
                            cardBorderColor = cardBorderColor,
                            dividerColor = dividerColor,
                            onPrimaryColor = onPrimaryColor,
                            switchColors = switchColors
                        )
                    }

                    SettingsCategory.GENERAL_LIBRARY -> {
                        SettingsGeneralLibrarySubScreen(
                            currentTheme = currentTheme,
                            customization = customization,
                            cardBorderColor = cardBorderColor,
                            dividerColor = dividerColor,
                            onPrimaryColor = onPrimaryColor,
                            isMonochrome = isMonochrome,
                            switchColors = switchColors,
                            selectedLanguageOption = selectedLanguageOption,
                            systemLanguageLabel = systemLanguageLabel,
                            onLanguageOptionChanged = onLanguageOptionChanged,
                            autoScanOnStart = autoScanOnStart,
                            onAutoScanChanged = { autoScanOnStart = it },
                            availableFolders = availableFolders,
                            blockedFoldersSet = blockedFoldersSet,
                            blockedCount = blockedCount,
                            onBlockedFoldersChanged = { updated ->
                                blockedFoldersSet = updated
                                onBlockedFoldersChanged(updated)
                            }
                        )
                    }

                    SettingsCategory.NETWORK -> {
                        SettingsNetworkSubScreen(
                            currentTheme = currentTheme,
                            customization = customization,
                            cardBorderColor = cardBorderColor,
                            dividerColor = dividerColor,
                            isMonochrome = isMonochrome,
                            switchColors = switchColors,
                            networkUsageSettings = networkUsageSettings,
                            activeNetworkTransport = activeNetworkTransport
                        )
                    }

                    SettingsCategory.SYSTEM -> {
                        SettingsSystemSubScreen(
                            currentTheme = currentTheme,
                            customization = customization,
                            cardBorderColor = cardBorderColor,
                            dividerColor = dividerColor,
                            onPrimaryColor = onPrimaryColor,
                            isMonochrome = isMonochrome,
                            switchColors = switchColors,
                            installedVersion = installedVersion,
                            installedBuild = installedBuild,
                            isCheckingUpdates = isCheckingUpdates,
                            autoCheckUpdates = autoCheckUpdates,
                            autoDetectBugPrompt = autoDetectBugPrompt,
                            developerTelegramHandle = developerTelegramTarget.displayHandle,
                            onCheckForUpdatesClick = onCheckForUpdatesClick,
                            onAutoCheckUpdatesChanged = { autoCheckUpdates = it },
                            onOpenBugReportClick = onOpenBugReportClick,
                            onAutoDetectBugPromptChanged = { autoDetectBugPrompt = it }
                        )
                    }
                }
            }
        }

        // Interactive Crop / GIF Framing Dialog
        pendingCropSource?.let { sourceUri ->
            AvatarCropDialog(
                sourceUriOrPath = sourceUri,
                theme = currentTheme,
                initialScale = if (sourceUri == userAvatarUriInput) profileManager.getAvatarScale() else 1f,
                initialNormX = if (sourceUri == userAvatarUriInput) profileManager.getAvatarOffsetX() else 0f,
                initialNormY = if (sourceUri == userAvatarUriInput) profileManager.getAvatarOffsetY() else 0f,
                onDismiss = { pendingCropSource = null },
                onSaved = { storedPath, isGif, savedScale, savedNormX, savedNormY ->
                    profileManager.saveUserAvatarUri(storedPath)
                    if (isGif) {
                        profileManager.saveAvatarFraming(savedScale, savedNormX, savedNormY)
                    } else {
                        profileManager.saveAvatarFraming(1f, 0f, 0f)
                    }
                    userAvatarUriInput = storedPath
                    avatarRenderRefreshKey += 1
                    onProfileUpdated(userNameInput, userAvatarInput, storedPath)
                    pendingCropSource = null
                }
            )
        }
    }
}
}

@Composable
fun ThemeItemCard(
    theme: PlayerThemeOption,
    isSelected: Boolean,
    isLocked: Boolean = false,
    onSelect: () -> Unit
) {
    val customization = theme.getCustomization()
    val isKrisDevCard = (theme == PlayerThemeOption.DEV_KRIS)
    val isMichDevCard = (theme == PlayerThemeOption.DEV_MICH)
    val isTitoDevCard = (theme == PlayerThemeOption.DEV_TITO)
    val isJoelDevCard = (theme == PlayerThemeOption.DEV_JOEL)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        shape = customization.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                androidx.compose.ui.graphics.lerp(theme.cardContainerColor, theme.primaryColor, 0.28f)
            } else {
                theme.cardContainerColor
            }
        ),
        border = when {
            isKrisDevCard -> BorderStroke(
                width = if (isSelected) 2.2.dp else 1.4.dp,
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF0040D8), Color(0xFF1A75FF), Color(0xFF00F0FF), Color(0xFF7CE8FF), Color(0xFF1A75FF))
                )
            )
            isMichDevCard -> BorderStroke(
                width = if (isSelected) 2.2.dp else 1.4.dp,
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF4A00E0), Color(0xFF7C4DFF), Color(0xFFFF5CFF), Color(0xFFE040FB), Color(0xFF7C4DFF))
                )
            )
            isTitoDevCard -> BorderStroke(
                width = if (isSelected) 2.2.dp else 1.4.dp,
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFFC25E8A), Color(0xFFF48FB1), Color(0xFFFFD6E8), Color(0xFFFFA6C9), Color(0xFFF48FB1))
                )
            )
            isJoelDevCard -> BorderStroke(
                width = if (isSelected) 2.2.dp else 1.4.dp,
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF7A0C26), Color(0xFFB8173D), Color(0xFFFF8FA3), Color(0xFFE5395B), Color(0xFFB8173D))
                )
            )
            isSelected -> BorderStroke(2.dp, theme.primaryColor)
            else -> null
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isKrisDevCard || isMichDevCard || isTitoDevCard || isJoelDevCard) {
                val topBarColors = when {
                    isKrisDevCard -> listOf(Color(0xFF0040D8), Color(0xFF1A75FF), Color(0xFF00F0FF), Color(0xFF7CE8FF), Color(0xFF1A75FF))
                    isTitoDevCard -> listOf(Color(0xFFC25E8A), Color(0xFFF48FB1), Color(0xFFFFD6E8), Color(0xFFFFA6C9), Color(0xFFF48FB1))
                    isJoelDevCard -> listOf(Color(0xFF7A0C26), Color(0xFFB8173D), Color(0xFFFF8FA3), Color(0xFFE5395B), Color(0xFFB8173D))
                    else -> listOf(Color(0xFF4A00E0), Color(0xFF7C4DFF), Color(0xFFFF5CFF), Color(0xFFE040FB), Color(0xFF7C4DFF))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Brush.horizontalGradient(topBarColors))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Gradient Circle Preview / Logo Preview for Riolu Theme
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .then(
                            if (isKrisDevCard) {
                                Modifier.border(
                                    width = 2.dp,
                                    brush = Brush.sweepGradient(listOf(Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFF7CE8FF), Color(0xFF00F0FF))),
                                    shape = CircleShape
                                )
                            } else if (isMichDevCard) {
                                Modifier.border(
                                    width = 2.dp,
                                    brush = Brush.sweepGradient(listOf(Color(0xFFFF5CFF), Color(0xFF7C4DFF), Color(0xFFE040FB), Color(0xFFFF5CFF))),
                                    shape = CircleShape
                                )
                            } else if (isTitoDevCard) {
                                Modifier.border(
                                    width = 2.dp,
                                    brush = Brush.sweepGradient(listOf(Color(0xFFFFD6E8), Color(0xFFF48FB1), Color(0xFFFFE5B4), Color(0xFFFFA6C9), Color(0xFFFFD6E8))),
                                    shape = CircleShape
                                )
                            } else if (isJoelDevCard) {
                                Modifier.border(
                                    width = 2.dp,
                                    brush = Brush.sweepGradient(listOf(Color(0xFFFFB3C1), Color(0xFFE5395B), Color(0xFFFFD180), Color(0xFFB8173D), Color(0xFFFFB3C1))),
                                    shape = CircleShape
                                )
                            } else {
                                Modifier
                            }
                        )
                        .background(Brush.linearGradient(theme.gradientColors)),
                    contentAlignment = Alignment.Center
                ) {
                    if (theme == PlayerThemeOption.KRIX_OTTER_BLUE || theme == PlayerThemeOption.DEV_KRIS) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_nut_player_blue),
                            contentDescription = "Nutria Azul Neón Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else if (theme == PlayerThemeOption.KRIX_RIOLU) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_rio_player),
                            contentDescription = "Riolu Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else if (theme == PlayerThemeOption.KRIX_OTTER) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_nut_player),
                            contentDescription = "Nutria Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else if (theme == PlayerThemeOption.MICHX_NEON_PURPLE || theme == PlayerThemeOption.DEV_MICH) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_mich_player_purple),
                            contentDescription = "MichX Purple Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else if (theme == PlayerThemeOption.MICHX_MONOCHROME) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_mich_player_bw),
                            contentDescription = "MichX B&W Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else if (theme.themeCategory == "MICHX") {
                        Image(
                            painter = painterResource(id = R.drawable.logo_mich_player),
                            contentDescription = "MichX Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else if (theme == PlayerThemeOption.KRIX_FOX) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_fox_player),
                            contentDescription = "Fox Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else if (theme == PlayerThemeOption.TITOX_RED_PANDA) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_tito_player),
                            contentDescription = "TitoX Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else if (theme == PlayerThemeOption.DEV_TITO) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_tito_player_pink),
                            contentDescription = "Tito Dev Pink Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else if (theme == PlayerThemeOption.DEV_JOEL) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_joel_player),
                            contentDescription = "Joel Dev Vaquita Granada Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else if (theme == PlayerThemeOption.ANGX_DELTARUNE || theme.themeCategory == "ANGX") {
                        Image(
                            painter = painterResource(id = R.drawable.logo_angx_deltarune),
                            contentDescription = "AngX Deltarune Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }

                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(if (theme.themeCategory != "STANDARD") Color.Black.copy(alpha = 0.45f) else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Seleccionado",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    } else if (isLocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (theme.requiredRpgLevel != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.Black.copy(alpha = 0.88f),
                                    border = BorderStroke(1.2.dp, Color(0xFFFFD54F))
                                ) {
                                    Text(
                                        text = "Nv.${theme.requiredRpgLevel}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = Color(0xFFFFD54F),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.88f),
                                    border = BorderStroke(1.2.dp, Color(0xFFFFD54F)),
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Bloqueado",
                                            tint = Color(0xFFFFD54F),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    if (theme.badgeText != null || isLocked) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            if (theme.badgeText != null) {
                                Surface(
                                    color = theme.primaryColor.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = theme.badgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (isLocked) {
                                val lockBadgeText = when {
                                    theme.requiredRpgLevel != null -> "ESPECIAL NV.${theme.requiredRpgLevel} ⭐"
                                    theme.requiredAchievementId != null -> "LOGRO 🎄"
                                    theme.requiresAds -> "CON ANUNCIOS 🎬"
                                    theme.requiredPassword != null -> "PROTEGIDO 🔒"
                                    else -> "BLOQUEADO 🔒"
                                }
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.2.dp, Color(0xFFFFD54F))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = Color(0xFFFFD54F),
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = lockBadgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = Color(0xFFFFD54F)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = theme.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = customization.fontFamily
                        ),
                        color = if (isSelected) theme.primaryColor else theme.textColorPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = theme.description,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    Rio_PlayerTheme(darkTheme = true) {
        SettingsScreen(
            currentTheme = PlayerThemeOption.KRIX_OTTER_BLUE,
            onOpenThemesClick = {},
            onBackClick = {}
        )
    }
}
