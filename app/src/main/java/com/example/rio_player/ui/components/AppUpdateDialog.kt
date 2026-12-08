package com.example.rio_player.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.rio_player.R
import com.example.rio_player.data.AppUpdateManager
import com.example.rio_player.data.ReleaseChangelogEntry
import com.example.rio_player.data.ReleaseInfo
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AppUpdateDialog(
    release: ReleaseInfo,
    currentVersion: String,
    currentTheme: PlayerThemeOption,
    onDismiss: () -> Unit,
    dialogTitleOverride: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customization = currentTheme.getCustomization()
    val isMonochrome = currentTheme == PlayerThemeOption.MICHX_MONOCHROME
    val onPrimaryColor = remember(currentTheme) {
        if (isMonochrome || currentTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var downloadedApkFile by remember(release.apkDownloadUrl) { mutableStateOf<File?>(null) }
    var needsInstallPermission by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val changelogEntries = remember(release) {
        release.includedReleases.ifEmpty {
            listOf(
                ReleaseChangelogEntry(
                    tagName = release.tagName,
                    versionName = release.versionName,
                    releaseTitle = release.releaseTitle,
                    changelog = release.changelog,
                    publishedAt = release.publishedAt
                )
            )
        }
    }

    val displayCurrentVersion = remember(currentVersion) {
        val trimmed = currentVersion.trim()
        if (trimmed.equals("No instalada", ignoreCase = true) || trimmed.isBlank()) {
            trimmed.ifBlank { "—" }
        } else if (trimmed.startsWith("v", ignoreCase = true)) {
            trimmed
        } else {
            "v$trimmed"
        }
    }

    val displayTargetVersion = remember(release.versionName) {
        val trimmed = release.versionName.trim()
        if (trimmed.startsWith("v", ignoreCase = true)) trimmed else "v$trimmed"
    }

    val apkSizeLabel = remember(release.apkSizeBytes) { AppUpdateManager.formatBytes(release.apkSizeBytes) }
    val latestDateLabel = remember(release.publishedAt) { AppUpdateManager.formatReleaseDate(release.publishedAt) }

    val tryLaunchInstaller: (File) -> Unit = { apkFile ->
        if (AppUpdateManager.canInstallPackages(context)) {
            needsInstallPermission = false
            val launched = AppUpdateManager.launchApkInstaller(context, apkFile)
            if (!launched) {
                errorMessage = "No se pudo abrir el instalador de Android para este archivo."
            }
        } else {
            needsInstallPermission = true
        }
    }

    val startDownload: () -> Unit = {
        errorMessage = null
        needsInstallPermission = false
        isDownloading = true
        downloadProgress = 0
        scope.launch {
            val result = AppUpdateManager.downloadUpdateApk(
                context = context,
                release = release,
                onProgress = { progress -> downloadProgress = progress }
            )
            isDownloading = false
            result.onSuccess { file ->
                downloadedApkFile = file
                tryLaunchInstaller(file)
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Error al descargar el APK."
            }
        }
    }

    val perfState = com.example.rio_player.ui.performance.LocalPerformanceOptimization.current
    val isScreenActive = com.example.rio_player.ui.performance.LocalScreenAnimationsActive.current
    val canAnimateHero = perfState.canAnimateGeneral && isScreenActive
    val infiniteTransition = if (canAnimateHero) rememberInfiniteTransition(label = "UpdateHeroAnim") else null
    val haloScaleState: State<Float> = if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "UpdateHaloScale"
        )
    } else {
        remember { mutableFloatStateOf(1.0f) }
    }
    val haloAlphaState: State<Float> = if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "UpdateHaloAlpha"
        )
    } else {
        remember { mutableFloatStateOf(0.75f) }
    }
    val updateHaloBrush = remember(currentTheme) {
        Brush.radialGradient(
            colors = listOf(
                currentTheme.primaryColor.copy(alpha = 0.55f),
                currentTheme.secondaryColor.copy(alpha = 0.20f),
                Color.Transparent
            )
        )
    }

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = false
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SpecialThemeBackgroundOverlay(theme = currentTheme)

            // Subtle ambient top radiance
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                currentTheme.primaryColor.copy(alpha = if (isMonochrome) 0.14f else 0.26f),
                                currentTheme.secondaryColor.copy(alpha = if (isMonochrome) 0.05f else 0.10f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // ── Top Floating Header ─────────────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = currentTheme.primaryColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "ACTUALIZACIÓN DISPONIBLE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                        }
                    }

                    if (!isDownloading) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(currentTheme.cardContainerColor.copy(alpha = 0.78f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cerrar",
                                tint = currentTheme.textColorPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // ── Scrollable Full-Screen Body ──────────────────────────────────
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Hero Emblem + Title + Version Journey Card
                    item(key = "update_hero") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(114.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(112.dp)
                                        .graphicsLayer {
                                            val s = haloScaleState.value
                                            scaleX = s
                                            scaleY = s
                                            alpha = haloAlphaState.value
                                        }
                                        .clip(CircleShape)
                                        .background(updateHaloBrush)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(86.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = 2.5.dp,
                                            brush = Brush.sweepGradient(
                                                if (isMonochrome) listOf(Color.White, Color.Gray, Color.White)
                                                else currentTheme.gradientColors
                                            ),
                                            shape = CircleShape
                                        )
                                        .shadow(14.dp, CircleShape)
                                        .background(currentTheme.cardContainerColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = resolveUpdateLogoRes(currentTheme)),
                                        contentDescription = "Logo Rio Player",
                                        contentScale = ContentScale.Crop,
                                        colorFilter = if (isMonochrome) {
                                            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                                        } else null,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 10.dp, bottom = 10.dp)
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(currentTheme.primaryColor)
                                        .border(2.dp, currentTheme.surfaceColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = null,
                                        tint = onPrimaryColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = dialogTitleOverride ?: "¡Nueva versión lista!",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (changelogEntries.size > 1) {
                                    "Hay ${changelogEntries.size} versiones nuevas con mejoras acumuladas desde tu instalación actual."
                                } else {
                                    "Actualiza para disfrutar las últimas mejoras, diseño renovado y correcciones."
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Version Upgrade Journey Card
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = currentTheme.cardContainerColor.copy(alpha = 0.86f),
                                border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.34f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "TU VERSIÓN",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    letterSpacing = 0.8.sp,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorSecondary
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = displayCurrentVersion,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(currentTheme.primaryColor.copy(alpha = 0.18f))
                                                .border(1.dp, currentTheme.primaryColor.copy(alpha = 0.45f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "ÚLTIMA VERSIÓN",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    letterSpacing = 0.8.sp,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.primaryColor
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = displayTargetVersion,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.primaryColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // Compact Metadata Badges
                                    if (changelogEntries.size > 1 || apkSizeLabel.isNotEmpty() || latestDateLabel.isNotEmpty()) {
                                        HorizontalDivider(color = currentTheme.textColorSecondary.copy(alpha = 0.14f))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (changelogEntries.size > 1) {
                                                UpdateMetaChip(
                                                    icon = Icons.Default.History,
                                                    text = "${changelogEntries.size} versiones",
                                                    accent = currentTheme.primaryColor,
                                                    theme = currentTheme
                                                )
                                            }
                                            if (apkSizeLabel.isNotEmpty()) {
                                                UpdateMetaChip(
                                                    icon = Icons.Default.Storage,
                                                    text = apkSizeLabel,
                                                    accent = currentTheme.textColorSecondary,
                                                    theme = currentTheme
                                                )
                                            }
                                            if (latestDateLabel.isNotEmpty()) {
                                                UpdateMetaChip(
                                                    icon = Icons.Default.Schedule,
                                                    text = latestDateLabel,
                                                    accent = currentTheme.textColorSecondary,
                                                    theme = currentTheme
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Dynamic Download / Ready / Permission / Error Status Card ──
                    item(key = "update_status_banners") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AnimatedVisibility(
                                visible = isDownloading,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = currentTheme.primaryColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.45f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.2.dp,
                                                    color = currentTheme.primaryColor
                                                )
                                                Text(
                                                    text = "Descargando paquete APK...",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary
                                                )
                                            }
                                            if (downloadProgress >= 0) {
                                                Text(
                                                    text = "$downloadProgress%",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.primaryColor
                                                )
                                            }
                                        }

                                        if (downloadProgress >= 0) {
                                            LinearProgressIndicator(
                                                progress = { downloadProgress / 100f },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(4.dp)),
                                                color = currentTheme.primaryColor,
                                                trackColor = currentTheme.surfaceColor.copy(alpha = 0.7f)
                                            )
                                            if (release.apkSizeBytes > 0L) {
                                                val doneBytes = (release.apkSizeBytes * downloadProgress) / 100L
                                                Text(
                                                    text = "${AppUpdateManager.formatBytes(doneBytes)} de $apkSizeLabel",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorSecondary
                                                )
                                            }
                                        } else {
                                            LinearProgressIndicator(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(8.dp)
                                                    .clip(RoundedCornerShape(4.dp)),
                                                color = currentTheme.primaryColor,
                                                trackColor = currentTheme.surfaceColor.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = !isDownloading && downloadedApkFile != null && !needsInstallPermission && errorMessage == null,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = currentTheme.primaryColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = currentTheme.primaryColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = "Descarga verificada y lista. Toca \"Instalar ahora\" si el instalador no se abrió automáticamente.",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.textColorPrimary
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = needsInstallPermission,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = currentTheme.primaryColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Security,
                                            contentDescription = null,
                                            tint = currentTheme.primaryColor,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(20.dp)
                                        )
                                        Text(
                                            text = "Android necesita permiso para \"Instalar aplicaciones desconocidas\" en Rio Player. Pulsa \"Dar permiso\", actívalo, vuelve aquí y toca \"Instalar ahora\".",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.textColorPrimary
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = errorMessage != null,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                val errorAccent = if (isMonochrome) Color.White else Color(0xFFFF5E78)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = errorAccent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, errorAccent.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = errorAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = errorMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.textColorPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ── Cumulative Changelog Section Header ──────────────────────
                    item(key = "changelog_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (changelogEntries.size > 1) {
                                    "CAMBIOS ACUMULADOS"
                                } else {
                                    "NOVEDADES DE ESTA VERSIÓN"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.1.sp,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorSecondary
                            )
                            Text(
                                text = if (changelogEntries.size == 1) "1 lanzamiento" else "${changelogEntries.size} lanzamientos",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor
                            )
                        }
                    }

                    // ── Multi-Version Timeline Cards ─────────────────────────────
                    itemsIndexed(
                        items = changelogEntries,
                        key = { idx, entry -> "${entry.tagName}_$idx" }
                    ) { index, entry ->
                        ReleaseTimelineCard(
                            entry = entry,
                            isLatest = index == 0,
                            isFirst = index == 0,
                            isLast = index == changelogEntries.lastIndex,
                            showTimelineRail = changelogEntries.size > 1,
                            theme = currentTheme
                        )
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // ── Sticky Bottom Action Dock ────────────────────────────────────
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = currentTheme.surfaceColor.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.18f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when {
                            needsInstallPermission && downloadedApkFile != null -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { AppUpdateManager.openUnknownSourcesSettings(context) },
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.2.dp, currentTheme.primaryColor.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                    ) {
                                        Text(
                                            text = "Dar permiso",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.primaryColor
                                        )
                                    }
                                    Button(
                                        onClick = { downloadedApkFile?.let { tryLaunchInstaller(it) } },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = currentTheme.primaryColor,
                                            contentColor = onPrimaryColor
                                        ),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(52.dp)
                                    ) {
                                        Text(
                                            text = "Instalar ahora",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            )
                                        )
                                    }
                                }
                            }

                            downloadedApkFile != null -> {
                                Button(
                                    onClick = { downloadedApkFile?.let { tryLaunchInstaller(it) } },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = currentTheme.primaryColor,
                                        contentColor = onPrimaryColor
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Instalar $displayTargetVersion ahora",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        )
                                    )
                                }
                            }

                            else -> {
                                Button(
                                    enabled = !isDownloading,
                                    onClick = startDownload,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = currentTheme.primaryColor,
                                        contentColor = onPrimaryColor,
                                        disabledContainerColor = currentTheme.primaryColor.copy(alpha = 0.35f),
                                        disabledContentColor = onPrimaryColor.copy(alpha = 0.75f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                ) {
                                    if (isDownloading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.2.dp,
                                            color = onPrimaryColor
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = if (downloadProgress >= 0) {
                                                "Descargando... $downloadProgress%"
                                            } else {
                                                "Descargando actualización..."
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            )
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (apkSizeLabel.isNotEmpty()) {
                                                "Descargar e instalar ($apkSizeLabel)"
                                            } else {
                                                "Descargar e instalar $displayTargetVersion"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        if (!isDownloading) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = onDismiss) {
                                    Text(
                                        text = "Más tarde",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorSecondary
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
private fun ReleaseTimelineCard(
    entry: ReleaseChangelogEntry,
    isLatest: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    showTimelineRail: Boolean,
    theme: PlayerThemeOption
) {
    val customization = theme.getCustomization()
    val dateLabel = remember(entry.publishedAt) { AppUpdateManager.formatReleaseDate(entry.publishedAt) }
    val versionDisplay = remember(entry.versionName) {
        val trimmed = entry.versionName.trim()
        if (trimmed.startsWith("v", ignoreCase = true)) trimmed else "v$trimmed"
    }
    val hasDistinctTitle = remember(entry.releaseTitle, entry.tagName, entry.versionName) {
        val t = entry.releaseTitle.trim()
        t.isNotEmpty() &&
            !t.equals(entry.tagName, ignoreCase = true) &&
            !t.equals(entry.versionName, ignoreCase = true) &&
            !t.equals("Versión ${entry.tagName}", ignoreCase = true) &&
            !t.equals("Version ${entry.tagName}", ignoreCase = true)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        if (showTimelineRail) {
            Column(
                modifier = Modifier
                    .width(24.dp)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(18.dp)
                        .background(
                            if (isFirst) Color.Transparent else theme.primaryColor.copy(alpha = 0.35f)
                        )
                )
                Box(
                    modifier = Modifier
                        .size(if (isLatest) 14.dp else 10.dp)
                        .clip(CircleShape)
                        .background(if (isLatest) theme.primaryColor else theme.cardContainerColor)
                        .border(
                            width = 2.dp,
                            color = if (isLatest) theme.primaryColor else theme.primaryColor.copy(alpha = 0.65f),
                            shape = CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(
                            if (isLast) Color.Transparent else theme.primaryColor.copy(alpha = 0.35f)
                        )
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 4.dp),
            shape = RoundedCornerShape(18.dp),
            color = if (isLatest) {
                theme.cardContainerColor.copy(alpha = 0.9f)
            } else {
                theme.cardContainerColor.copy(alpha = 0.68f)
            },
            border = BorderStroke(
                width = if (isLatest) 1.3.dp else 1.dp,
                color = if (isLatest) theme.primaryColor.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.10f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isLatest) theme.primaryColor.copy(alpha = 0.22f) else theme.surfaceColor.copy(alpha = 0.8f),
                            border = BorderStroke(
                                1.dp,
                                if (isLatest) theme.primaryColor.copy(alpha = 0.55f) else theme.textColorSecondary.copy(alpha = 0.25f)
                            )
                        ) {
                            Text(
                                text = versionDisplay,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = if (isLatest) theme.primaryColor else theme.textColorPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }

                        if (isLatest) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = theme.primaryColor
                            ) {
                                val badgeTextColor = if (theme == PlayerThemeOption.MICHX_MONOCHROME || theme.primaryColor.luminance() > 0.45f) {
                                    Color.Black
                                } else Color.White
                                Text(
                                    text = "ÚLTIMA",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.6.sp,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = badgeTextColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (dateLabel.isNotEmpty()) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorSecondary
                        )
                    }
                }

                if (hasDistinctTitle) {
                    Text(
                        text = entry.releaseTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                }

                FormattedReleaseChangelog(
                    rawChangelog = entry.changelog,
                    theme = theme
                )
            }
        }
    }
}

@Composable
private fun FormattedReleaseChangelog(
    rawChangelog: String,
    theme: PlayerThemeOption
) {
    val customization = theme.getCustomization()
    val lines = remember(rawChangelog) {
        rawChangelog
            .replace("\r\n", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() &&
                    !line.matches(Regex("""^[-*•]?\s*versionCode\s*[:=]\s*\d+.*$""", RegexOption.IGNORE_CASE))
            }
    }

    if (lines.isEmpty()) {
        Text(
            text = "Mejoras generales de estabilidad y rendimiento.",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
            color = theme.textColorSecondary
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEach { line ->
            when {
                line.startsWith("#") -> {
                    val heading = line.trimStart('#').trim()
                    if (heading.isNotEmpty()) {
                        Text(
                            text = parseInlineMarkdown(heading, theme.textColorPrimary),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.primaryColor,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                    val bulletContent = line.drop(2).trim()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(theme.primaryColor)
                        )
                        Text(
                            text = parseInlineMarkdown(bulletContent, theme.textColorPrimary),
                            style = MaterialTheme.typography.bodySmall.copy(
                                lineHeight = 19.sp,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                else -> {
                    Text(
                        text = parseInlineMarkdown(line, theme.textColorPrimary),
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 19.sp,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorSecondary
                    )
                }
            }
        }
    }
}

private val INLINE_BOLD_MARKDOWN_REGEX = Regex("""\*\*(.+?)\*\*""")

private fun parseInlineMarkdown(text: String, highlightColor: Color): AnnotatedString {
    val clean = text.replace("`", "")
    return buildAnnotatedString {
        var cursor = 0
        for (match in INLINE_BOLD_MARKDOWN_REGEX.findAll(clean)) {
            if (match.range.first > cursor) {
                append(clean.substring(cursor, match.range.first))
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = highlightColor)) {
                append(match.groupValues[1])
            }
            cursor = match.range.last + 1
        }
        if (cursor < clean.length) {
            append(clean.substring(cursor))
        }
    }
}

@Composable
private fun UpdateMetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    accent: Color,
    theme: PlayerThemeOption
) {
    val customization = theme.getCustomization()
    Surface(
        shape = RoundedCornerShape(50),
        color = theme.surfaceColor.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp)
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

private fun resolveUpdateLogoRes(theme: PlayerThemeOption): Int {
    return when {
        theme == PlayerThemeOption.KRIX_OTTER_BLUE || theme == PlayerThemeOption.DEV_KRIS -> R.drawable.logo_nut_player_blue
        theme == PlayerThemeOption.KRIX_RIOLU -> R.drawable.logo_rio_player
        theme == PlayerThemeOption.KRIX_OTTER -> R.drawable.logo_nut_player
        theme == PlayerThemeOption.KRIX_FOX -> R.drawable.logo_fox_player
        theme == PlayerThemeOption.TITOX_RED_PANDA -> R.drawable.logo_tito_player
        theme == PlayerThemeOption.DEV_TITO -> R.drawable.logo_tito_player_pink
        theme == PlayerThemeOption.DEV_JOEL -> R.drawable.logo_joel_player
        theme == PlayerThemeOption.ANGX_DELTARUNE || theme.themeCategory == "ANGX" -> R.drawable.logo_angx_deltarune
        theme == PlayerThemeOption.MICHX_NEON_PURPLE || theme == PlayerThemeOption.DEV_MICH -> R.drawable.logo_mich_player_purple
        theme == PlayerThemeOption.MICHX_MONOCHROME -> R.drawable.logo_mich_player_bw
        theme.themeCategory == "MICHX" -> R.drawable.logo_mich_player
        else -> R.drawable.logo_nut_player_blue
    }
}
