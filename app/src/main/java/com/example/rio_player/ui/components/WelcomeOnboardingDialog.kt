package com.example.rio_player.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.R
import com.example.rio_player.data.AppLanguageManager
import com.example.rio_player.data.AppUpdateManager
import com.example.rio_player.data.GoogleAccountState
import com.example.rio_player.data.GoogleBackupActionState
import com.example.rio_player.data.GoogleDriveBackupManager
import com.example.rio_player.data.GooglePendingAction
import com.example.rio_player.data.HeaderWeatherManager
import com.example.rio_player.data.PerformanceOptimizationManager
import com.example.rio_player.data.ResolvedLanguage
import com.example.rio_player.data.WeatherNetworkAvailability
import com.example.rio_player.ui.i18n.LocalAppLanguage
import com.example.rio_player.ui.i18n.LocalOnLanguageOptionChanged
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.LocalPerformanceController
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun WelcomeOnboardingOverlay(
    theme: PlayerThemeOption,
    hasStoragePermission: Boolean,
    onRequestStoragePermission: () -> Unit,
    onFinishWelcome: () -> Unit,
    onCloudBackupRestored: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customization = theme.getCustomization()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val isEnglishUi = LocalAppLanguage.current == ResolvedLanguage.ENGLISH
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    val versionName = remember { AppUpdateManager.getInstalledVersionName(context) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })

    LaunchedEffect(context) {
        HeaderWeatherManager.init(context)
        GoogleDriveBackupManager.init(context)
    }
    val googleAccountState by GoogleDriveBackupManager.accountState.collectAsState()
    val googleActionState by GoogleDriveBackupManager.actionState.collectAsState()
    val weatherNetworkAvailability by HeaderWeatherManager.networkAvailability.collectAsState()
    var hasRestoredInWelcome by remember { mutableStateOf(false) }

    val onLanguageOptionChanged = LocalOnLanguageOptionChanged.current
    val perfController = LocalPerformanceController.current
    val triggerGoogleCloudAction = rememberGoogleCloudActionLauncher(
        onRestoredSuccess = {
            hasRestoredInWelcome = true
            onLanguageOptionChanged(AppLanguageManager.getSavedLanguage(context))
            perfController.updateSettings { PerformanceOptimizationManager.loadSettings(context) }
            onCloudBackupRestored()
            scope.launch { pagerState.animateScrollToPage(3) }
        }
    )
    val perfState = com.example.rio_player.ui.performance.LocalPerformanceOptimization.current
    val isScreenActive = com.example.rio_player.ui.performance.LocalScreenAnimationsActive.current
    val canAnimateWelcome = perfState.canAnimateGeneral && isScreenActive

    val infiniteTransition = if (canAnimateWelcome) rememberInfiniteTransition(label = "welcomeAmbient") else null
    val pulseState: androidx.compose.runtime.State<Float> = if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ambientPulse"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.5f) }
    }
    val wavePhaseState: androidx.compose.runtime.State<Float> = if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavePhase"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }
    val pulseProvider: () -> Float = { pulseState.value }
    val wavePhaseProvider: () -> Float = { wavePhaseState.value }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.surfaceColor)
    ) {
        SpecialThemeBackgroundOverlay(theme = theme)

        // Cinematic ambient spotlight canvas (draw-phase read, zero recompositions)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pulse = pulseProvider()
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        theme.primaryColor.copy(alpha = 0.22f + pulse * 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.24f),
                    radius = w * (0.72f + pulse * 0.1f)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        theme.secondaryColor.copy(alpha = 0.16f + (1f - pulse) * 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.82f),
                    radius = w * 0.65f
                )
            )
        }

        // Deep gradient vignette for ultra-crisp contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.20f),
                            Color.Black.copy(alpha = 0.62f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // =========================================================================
            // TOP BAR: Live BETA pill + Skip shortcut to permission step
            // =========================================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = theme.cardContainerColor.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .graphicsLayer { alpha = 0.55f + pulseProvider() * 0.45f }
                                .clip(CircleShape)
                                .background(theme.primaryColor)
                        )
                        Text(
                            text = "BETA • v$versionName",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.1.sp,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.primaryColor
                        )
                    }
                }

                if (pagerState.currentPage < 3) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(3) }
                            },
                        shape = RoundedCornerShape(50),
                        color = theme.cardContainerColor.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = tr("Saltar", "Skip"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            // =========================================================================
            // CENTER STAGE: 4 Fluid Onboarding Slides
            // =========================================================================
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                when (page) {
                    0 -> WelcomeSlideHeroBeta(
                        theme = theme,
                        isMonochrome = isMonochrome,
                        versionName = versionName,
                        pulseProvider = pulseProvider,
                        wavePhaseProvider = wavePhaseProvider
                    )
                    1 -> WelcomeSlideBentoFeatures(
                        theme = theme,
                        wavePhaseProvider = wavePhaseProvider
                    )
                    2 -> WelcomeSlideGoogleCloud(
                        theme = theme,
                        isMonochrome = isMonochrome,
                        isEnglishUi = isEnglishUi,
                        googleAccountState = googleAccountState,
                        googleActionState = googleActionState,
                        networkAvailability = weatherNetworkAvailability,
                        hasRestoredInWelcome = hasRestoredInWelcome,
                        pulseProvider = pulseProvider
                    )
                    else -> WelcomeSlidePermissions(
                        theme = theme,
                        isMonochrome = isMonochrome,
                        hasStoragePermission = hasStoragePermission,
                        pulseProvider = pulseProvider
                    )
                }
            }

            // =========================================================================
            // BOTTOM DOCK: Animated Page Indicators + Hero CTA Button
            // =========================================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Expanding pill page indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { index ->
                        val isCurrent = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (isCurrent) 28.dp else 8.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "pagerDotW"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (isCurrent) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.35f),
                            animationSpec = tween(220),
                            label = "pagerDotColor"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                        )
                    }
                }

                // Dynamic Bottom CTA
                when (pagerState.currentPage) {
                    0, 1 -> {
                        Button(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(vertical = 15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primaryColor,
                                contentColor = onPrimaryColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (pagerState.currentPage == 0) tr("Explorar novedades", "Explore features") else tr("Siguiente", "Next"),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    2 -> {
                        val isOnline = weatherNetworkAvailability.isOnlineAndAllowed
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!googleAccountState.isLinked) {
                                Button(
                                    onClick = { triggerGoogleCloudAction(GooglePendingAction.LINK_ONLY) },
                                    enabled = isOnline && !googleActionState.isBusy,
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(vertical = 15.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = theme.primaryColor,
                                        contentColor = onPrimaryColor
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (googleActionState is GoogleBackupActionState.Linking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = onPrimaryColor
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = tr("Conectando con Google...", "Connecting to Google..."),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            )
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isOnline) Icons.Default.Cloud else Icons.Default.CloudOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isOnline) tr("Iniciar sesión con Google", "Sign in with Google")
                                            else tr("Sin conexión disponible", "Offline right now"),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            )
                                        )
                                    }
                                }

                                TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(3) } }) {
                                    Text(
                                        text = tr("Continuar sin iniciar sesión", "Continue without signing in"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                                        color = theme.textColorSecondary
                                    )
                                }
                            } else if (googleAccountState.hasRemoteBackup && !hasRestoredInWelcome) {
                                Button(
                                    onClick = { triggerGoogleCloudAction(GooglePendingAction.RESTORE_NOW) },
                                    enabled = isOnline && !googleActionState.isBusy,
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(vertical = 15.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = theme.primaryColor,
                                        contentColor = onPrimaryColor
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (googleActionState is GoogleBackupActionState.Restoring) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = onPrimaryColor
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = tr("Restaurando copia...", "Restoring backup..."),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            )
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.CloudDownload,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = tr("Restaurar mi copia de Drive", "Restore my Drive backup"),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            )
                                        )
                                    }
                                }

                                TextButton(onClick = { scope.launch { pagerState.animateScrollToPage(3) } }) {
                                    Text(
                                        text = tr("Continuar sin restaurar", "Continue without restoring"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                                        color = theme.textColorSecondary
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { scope.launch { pagerState.animateScrollToPage(3) } },
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(vertical = 15.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = theme.primaryColor,
                                        contentColor = onPrimaryColor
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = tr("Continuar", "Continue"),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!hasStoragePermission) {
                                Button(
                                    onClick = onRequestStoragePermission,
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(vertical = 15.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = theme.primaryColor,
                                        contentColor = onPrimaryColor
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Conceder acceso a archivos",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        )
                                    )
                                }

                                TextButton(onClick = onFinishWelcome) {
                                    Text(
                                        text = "Continuar sin permiso por ahora",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorSecondary
                                    )
                                }
                            } else {
                                Button(
                                    onClick = onFinishWelcome,
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(vertical = 15.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = theme.primaryColor,
                                        contentColor = onPrimaryColor
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Entrar a Rio Player",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp)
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
private fun WelcomeSlideHeroBeta(
    theme: PlayerThemeOption,
    isMonochrome: Boolean,
    versionName: String,
    pulseProvider: () -> Float,
    wavePhaseProvider: () -> Float
) {
    val customization = theme.getCustomization()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Animated Concentric Aura + Full-bleed App Emblem
        Box(
            modifier = Modifier.size(188.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pulse = pulseProvider()
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f

                // Outer breathing halo
                drawCircle(
                    color = theme.primaryColor.copy(alpha = 0.08f + pulse * 0.10f),
                    radius = maxR * (0.86f + pulse * 0.12f),
                    center = center
                )
                drawCircle(
                    color = theme.primaryColor.copy(alpha = 0.22f + pulse * 0.16f),
                    radius = maxR * (0.72f + pulse * 0.06f),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = theme.primaryColor.copy(alpha = 0.45f),
                    radius = maxR * 0.62f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(theme.gradientColors))
                    .border(2.5.dp, theme.primaryColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val logoRes = resolveThemeLogo(theme)
                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = "Rio Player",
                    contentScale = ContentScale.Crop,
                    colorFilter = if (isMonochrome) {
                        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                    } else null,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(1.12f)
                        .clip(CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Subtle live soundwave divider
        Canvas(
            modifier = Modifier
                .width(150.dp)
                .height(22.dp)
        ) {
            val wavePhase = wavePhaseProvider()
            val bars = 15
            val gap = size.width / bars
            val barW = (gap * 0.46f).coerceAtLeast(2.dp.toPx())
            for (i in 0 until bars) {
                val centerFactor = 1f - abs((i - bars / 2f) / (bars / 2f))
                val anim = (sin(wavePhase + i * 0.65f) + 1f) * 0.5f
                val barH = (size.height * (0.22f + 0.78f * centerFactor * anim)).coerceAtLeast(4.dp.toPx())
                val x = i * gap + (gap - barW) / 2f
                val y = (size.height - barH) / 2f
                drawRoundRect(
                    color = theme.primaryColor.copy(alpha = 0.45f + 0.55f * centerFactor),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW, barW)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "BIENVENIDO A",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.sp,
                fontFamily = customization.fontFamily
            ),
            color = theme.primaryColor
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Rio Player",
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.Black,
                fontFamily = customization.fontFamily
            ),
            color = theme.textColorPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Sleek Beta Highlight Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = theme.cardContainerColor.copy(alpha = 0.82f),
            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(theme.primaryColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Compilación de prueba (v$versionName)",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Estás probando una versión Beta en desarrollo activo. Algunas funciones se siguen puliendo y pueden recibir cambios o mejoras en próximas actualizaciones.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 18.sp,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeSlideBentoFeatures(
    theme: PlayerThemeOption,
    wavePhaseProvider: () -> Float
) {
    val customization = theme.getCustomization()
    val wavePath = remember { Path() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Animated Flowing Audio Wave Hero Strip (reusable Path, draw-phase read)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            shape = RoundedCornerShape(20.dp),
            color = theme.cardContainerColor.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.32f))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val wavePhase = wavePhaseProvider()
                val w = size.width
                val h = size.height
                val midY = h / 2f

                fun drawWave(phaseOffset: Float, ampRatio: Float, freq: Float, color: Color, strokeDp: Float) {
                    wavePath.rewind()
                    val steps = 48
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val x = t * w
                        val env = sin(t * PI).toFloat()
                        val y = midY + sin(t * freq * PI.toFloat() + wavePhase + phaseOffset) * (h * ampRatio) * env
                        if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    }
                    drawPath(
                        path = wavePath,
                        color = color,
                        style = Stroke(width = strokeDp.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                drawWave(0f, 0.32f, 3.2f, theme.primaryColor, 3f)
                drawWave(1.6f, 0.22f, 4.4f, theme.secondaryColor.copy(alpha = 0.65f), 2f)
                drawWave(3.1f, 0.14f, 2.4f, theme.primaryColor.copy(alpha = 0.35f), 1.5f)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Diseñado para tu música",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Black,
                fontFamily = customization.fontFamily
            ),
            color = theme.textColorPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Control total del sonido, carpetas y estilo en un solo lugar",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
            color = theme.textColorSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 2x2 Sleek Bento Grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WelcomeBentoCard(
                    icon = Icons.Default.GraphicEq,
                    title = "Consola EQ",
                    subtitle = "Perillas giratorias y perfiles .rioeq",
                    theme = theme,
                    modifier = Modifier.weight(1f)
                )
                WelcomeBentoCard(
                    icon = Icons.Default.Headphones,
                    title = "Estéreo y Mono",
                    subtitle = "Balance y enfoque en ambos oídos",
                    theme = theme,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WelcomeBentoCard(
                    icon = Icons.Default.Share,
                    title = "Modo .riosong",
                    subtitle = "Comparte canciones en formato original",
                    theme = theme,
                    modifier = Modifier.weight(1f)
                )
                WelcomeBentoCard(
                    icon = Icons.Default.Palette,
                    title = "Temas y GIFs",
                    subtitle = "Estilos únicos y avatar animado",
                    theme = theme,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WelcomeBentoCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    theme: PlayerThemeOption,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    Surface(
        modifier = modifier.height(114.dp),
        shape = RoundedCornerShape(18.dp),
        color = theme.cardContainerColor.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.24f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            theme.primaryColor.copy(alpha = 0.11f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.primaryColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = theme.primaryColor,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        lineHeight = 14.sp,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WelcomeSlideGoogleCloud(
    theme: PlayerThemeOption,
    isMonochrome: Boolean,
    isEnglishUi: Boolean,
    googleAccountState: GoogleAccountState,
    googleActionState: GoogleBackupActionState,
    networkAvailability: WeatherNetworkAvailability,
    hasRestoredInWelcome: Boolean,
    pulseProvider: () -> Float
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()
    val isLinked = googleAccountState.isLinked
    val accentColor by animateColorAsState(
        targetValue = if (isLinked) {
            if (isMonochrome) Color.White else Color(0xFF4CAF50)
        } else {
            theme.primaryColor
        },
        animationSpec = tween(350),
        label = "welcomeCloudAccent"
    )
    val orbScale by animateFloatAsState(
        targetValue = if (isLinked) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "welcomeCloudScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Animated Cloud Orb
        Box(
            modifier = Modifier
                .size(152.dp)
                .scale(orbScale),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pulse = pulseProvider()
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f
                drawCircle(
                    color = accentColor.copy(alpha = 0.10f + pulse * 0.10f),
                    radius = maxR * (0.85f + pulse * 0.12f),
                    center = center
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.35f),
                    radius = maxR * 0.68f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.2f))
                    .border(2.5.dp, accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = isLinked,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.7f)) togetherWith fadeOut(tween(150))
                    },
                    label = "welcomeCloudIconSwap"
                ) { linked ->
                    Icon(
                        imageVector = if (linked) Icons.Default.CloudDone else Icons.Default.Cloud,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Live Status Pill
        Surface(
            shape = RoundedCornerShape(50),
            color = accentColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
        ) {
            Text(
                text = when {
                    hasRestoredInWelcome -> tr("COPIA RESTAURADA", "BACKUP RESTORED")
                    isLinked -> tr("CUENTA VINCULADA", "ACCOUNT LINKED")
                    else -> tr("OPCIONAL • GOOGLE DRIVE", "OPTIONAL • GOOGLE DRIVE")
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.3.sp,
                    fontFamily = customization.fontFamily
                ),
                color = accentColor,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = when {
                hasRestoredInWelcome -> tr("¡Tus datos volvieron!", "Your data is back!")
                isLinked -> googleAccountState.displayName?.takeIf { it.isNotBlank() }
                    ?: tr("¡Cuenta conectada!", "Account connected!")
                else -> tr("Respalda tus datos", "Back up your data")
            },
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Black,
                fontFamily = customization.fontFamily
            ),
            color = theme.textColorPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = when {
                hasRestoredInWelcome -> tr(
                    "Se restauraron tu perfil, playlists, estadísticas, temas y ajustes desde Google Drive.",
                    "Your profile, playlists, stats, themes, and settings were restored from Google Drive."
                )
                isLinked && googleAccountState.hasRemoteBackup -> tr(
                    "Conectado como ${googleAccountState.email ?: "Google"}. Encontramos una copia guardada lista para restaurar.",
                    "Signed in as ${googleAccountState.email ?: "Google"}. We found a cloud backup ready to restore."
                )
                isLinked -> tr(
                    "Conectado como ${googleAccountState.email ?: "Google"}. Podrás guardar y restaurar tus copias desde Ajustes → Mi Perfil.",
                    "Signed in as ${googleAccountState.email ?: "Google"}. You can back up and restore anytime in Settings → My Profile."
                )
                else -> tr(
                    "Inicia sesión opcionalmente con Google para guardar o recuperar tu perfil, playlists, estadísticas, ecualizador y temas en tu Drive privado.",
                    "Optionally sign in with Google to save or restore your profile, playlists, stats, equalizer, and themes in your private Drive."
                )
            },
            style = MaterialTheme.typography.bodyMedium.copy(
                lineHeight = 20.sp,
                fontFamily = customization.fontFamily
            ),
            color = theme.textColorSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        )

        if (!networkAvailability.isOnlineAndAllowed) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (isMonochrome) Color.White.copy(alpha = 0.1f) else Color(0xFFFFB74D).copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    if (isMonochrome) Color.White.copy(alpha = 0.3f) else Color(0xFFFFB74D).copy(alpha = 0.45f)
                )
            ) {
                Text(
                    text = HeaderWeatherManager.getOfflineExplanation(context, networkAvailability, isEnglishUi),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        } else if (googleActionState is GoogleBackupActionState.Error) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (isMonochrome) Color.White.copy(alpha = 0.12f) else Color(0xFFFF5252).copy(alpha = 0.16f),
                border = BorderStroke(
                    1.dp,
                    if (isMonochrome) Color.White.copy(alpha = 0.35f) else Color(0xFFFF5252).copy(alpha = 0.45f)
                )
            ) {
                Text(
                    text = googleActionState.message,
                    style = MaterialTheme.typography.labelSmall.copy(
                        lineHeight = 16.sp,
                        fontFamily = customization.fontFamily
                    ),
                    color = if (isMonochrome) Color.White else Color(0xFFFF8A80),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrustMicroPill(
                    icon = Icons.Default.Lock,
                    text = tr("Carpeta privada", "Private folder"),
                    theme = theme
                )
                TrustMicroPill(
                    icon = Icons.Default.Cloud,
                    text = tr("100% opcional", "100% optional"),
                    theme = theme
                )
            }
        }
    }
}

@Composable
private fun WelcomeSlidePermissions(
    theme: PlayerThemeOption,
    isMonochrome: Boolean,
    hasStoragePermission: Boolean,
    pulseProvider: () -> Float
) {
    val customization = theme.getCustomization()
    val accentColor by animateColorAsState(
        targetValue = if (hasStoragePermission) {
            if (isMonochrome) Color.White else Color(0xFF4CAF50)
        } else {
            theme.primaryColor
        },
        animationSpec = tween(350),
        label = "permAccent"
    )
    val orbScale by animateFloatAsState(
        targetValue = if (hasStoragePermission) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "permScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Animated Permission Orb
        Box(
            modifier = Modifier
                .size(164.dp)
                .scale(orbScale),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pulse = pulseProvider()
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f
                drawCircle(
                    color = accentColor.copy(alpha = 0.10f + pulse * 0.10f),
                    radius = maxR * (0.85f + pulse * 0.12f),
                    center = center
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.35f),
                    radius = maxR * 0.68f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.2f))
                    .border(2.5.dp, accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = hasStoragePermission,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.7f)) togetherWith fadeOut(tween(150))
                    },
                    label = "permIconSwap"
                ) { granted ->
                    Icon(
                        imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Live Status Pill
        Surface(
            shape = RoundedCornerShape(50),
            color = accentColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
        ) {
            Text(
                text = if (hasStoragePermission) "ACCESO CONCEDIDO" else "PERMISO REQUERIDO",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp,
                    fontFamily = customization.fontFamily
                ),
                color = accentColor,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = if (hasStoragePermission) "¡Todo listo para sonar!" else "Conecta tu biblioteca",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Black,
                fontFamily = customization.fontFamily
            ),
            color = theme.textColorPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (hasStoragePermission) {
                "Rio Player ya tiene acceso a tus archivos de audio locales. Tus carpetas y canciones están listas para reproducirse."
            } else {
                "Para encontrar tus carpetas, portadas y archivos de música en el dispositivo necesitamos permiso de lectura de audio."
            },
            style = MaterialTheme.typography.bodyMedium.copy(
                lineHeight = 21.sp,
                fontFamily = customization.fontFamily
            ),
            color = theme.textColorSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Privacy / Trust Micro Badges
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrustMicroPill(
                icon = Icons.Default.Lock,
                text = "100% local",
                theme = theme
            )
            TrustMicroPill(
                icon = Icons.Default.MusicNote,
                text = "Solo archivos de audio",
                theme = theme
            )
        }
    }
}

@Composable
private fun TrustMicroPill(
    icon: ImageVector,
    text: String,
    theme: PlayerThemeOption
) {
    val customization = theme.getCustomization()
    Surface(
        shape = RoundedCornerShape(50),
        color = theme.cardContainerColor.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = theme.primaryColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorPrimary
            )
        }
    }
}

private fun resolveThemeLogo(theme: PlayerThemeOption): Int {
    return when {
        theme == PlayerThemeOption.KRIX_OTTER_BLUE || theme == PlayerThemeOption.DEV_KRIS -> R.drawable.logo_nut_player_blue
        theme == PlayerThemeOption.KRIX_RIOLU -> R.drawable.logo_rio_player
        theme == PlayerThemeOption.MICHX_MONOCHROME -> R.drawable.logo_mich_player_bw
        theme == PlayerThemeOption.MICHX_NEON_PURPLE || theme == PlayerThemeOption.DEV_MICH -> R.drawable.logo_mich_player_purple
        theme.themeCategory == "MICHX" -> R.drawable.logo_mich_player
        theme == PlayerThemeOption.KRIX_OTTER -> R.drawable.logo_nut_player
        theme == PlayerThemeOption.KRIX_FOX -> R.drawable.logo_fox_player
        theme == PlayerThemeOption.TITOX_RED_PANDA -> R.drawable.logo_tito_player
        theme == PlayerThemeOption.DEV_TITO -> R.drawable.logo_tito_player_pink
        theme == PlayerThemeOption.DEV_JOEL -> R.drawable.logo_joel_player
        theme == PlayerThemeOption.ANGX_DELTARUNE -> R.drawable.logo_angx_deltarune
        else -> R.drawable.logo_nut_player_blue
    }
}
