package com.example.rio_player.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.flow.StateFlow

@Composable
fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    currentSeconds: Int = 0,
    positionSecondsFlow: StateFlow<Int>? = null,
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    isCensored: Boolean = false,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canAnimateMini = perfState.canAnimateGeneral && isScreenActive

    val isChristmasActive = remember(context) {
        val store = PlaybackStateStore(context)
        store.isChristmasMasterEnabled() &&
            (SeasonalEventsManager.isChristmasSeasonActiveByCalendar() || store.isTempAdminThemesUnlocked())
    }

    val displayTitle = if (isCensored) {
        if (theme == PlayerThemeOption.MICHX_MONOCHROME) tr("Canción Sorpresa", "Surprise Song") else tr("🎵 Canción Sorpresa", "🎵 Surprise Song")
    } else {
        val rawTitle = if (theme == PlayerThemeOption.MICHX_MONOCHROME) song.title.replace("🎵", "").trim() else song.title
        if (isChristmasActive && !rawTitle.contains("🎄")) "$rawTitle 🎄" else rawTitle
    }
    val displayArtist = if (isCensored) tr("??? • MISTERIO", "??? • MYSTERY") else song.artist

    val isKrisDev = (theme == PlayerThemeOption.DEV_KRIS)
    val isMichDev = (theme == PlayerThemeOption.DEV_MICH)
    val isTitoDev = (theme == PlayerThemeOption.DEV_TITO)
    val isJoelDev = (theme == PlayerThemeOption.DEV_JOEL)
    val isDevNeon = isKrisDev || isMichDev || isTitoDev || isJoelDev

    val cardBorder = remember(theme, isChristmasActive, customization) {
        if (isChristmasActive) {
            BorderStroke(1.25.dp, Brush.horizontalGradient(listOf(Color(0xFFFF5252), Color(0xFFFFD700), Color(0xFF4CAF50))))
        } else if (isKrisDev) {
            BorderStroke(
                1.75.dp,
                Brush.horizontalGradient(
                    listOf(Color(0xFF0040D8), Color(0xFF00B8FF), Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFF0040D8))
                )
            )
        } else if (isMichDev) {
            BorderStroke(
                1.75.dp,
                Brush.horizontalGradient(
                    listOf(Color(0xFF4A00E0), Color(0xFF7C4DFF), Color(0xFFFF5CFF), Color(0xFFE040FB), Color(0xFF4A00E0))
                )
            )
        } else if (isTitoDev) {
            BorderStroke(
                1.75.dp,
                Brush.horizontalGradient(
                    listOf(Color(0xFFC25E8A), Color(0xFFF48FB1), Color(0xFFFFD6E8), Color(0xFFFFA6C9), Color(0xFFC25E8A))
                )
            )
        } else if (isJoelDev) {
            BorderStroke(
                1.75.dp,
                Brush.horizontalGradient(
                    listOf(Color(0xFF7A0C26), Color(0xFFB8173D), Color(0xFFFF8FA3), Color(0xFFE5395B), Color(0xFF7A0C26))
                )
            )
        } else {
            customization.borderColor?.let { BorderStroke(customization.borderWidth, it) }
                ?: BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.3f))
        }
    }

    val topBarBrush = remember(theme) {
        when (theme) {
            PlayerThemeOption.NINTENDO_64 -> Brush.horizontalGradient(
                listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF4CAF50), Color(0xFF1E88E5))
            )
            PlayerThemeOption.KRIX_OTTER_BLUE -> Brush.horizontalGradient(
                listOf(Color(0xFF00C2FF), Color(0xFF1468FE), Color(0xFF0040D8), Color(0xFF00C2FF))
            )
            PlayerThemeOption.DEV_KRIS -> Brush.horizontalGradient(
                listOf(Color(0xFF0040D8), Color(0xFF1A75FF), Color(0xFF00E5FF), Color(0xFF7CE8FF), Color(0xFF1A75FF), Color(0xFF0040D8))
            )
            PlayerThemeOption.DEV_MICH -> Brush.horizontalGradient(
                listOf(Color(0xFF4A00E0), Color(0xFF7C4DFF), Color(0xFFE040FB), Color(0xFFFF80FF), Color(0xFF7C4DFF), Color(0xFF4A00E0))
            )
            PlayerThemeOption.DEV_TITO -> Brush.horizontalGradient(
                listOf(Color(0xFFC25E8A), Color(0xFFF48FB1), Color(0xFFFFA6C9), Color(0xFFFFD6E8), Color(0xFFF48FB1), Color(0xFFC25E8A))
            )
            PlayerThemeOption.DEV_JOEL -> Brush.horizontalGradient(
                listOf(Color(0xFF7A0C26), Color(0xFFB8173D), Color(0xFFE5395B), Color(0xFFFF8FA3), Color(0xFFB8173D), Color(0xFF7A0C26))
            )
            PlayerThemeOption.ANGX_DELTARUNE -> Brush.horizontalGradient(
                listOf(Color(0xFF29B6F6), Color(0xFFFFD600), Color(0xFFFF4DA6), Color(0xFF00E676))
            )
            else -> null
        }
    }

    val thumbBorderBrush = remember(theme) {
        when {
            isKrisDev -> Brush.sweepGradient(listOf(Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFF7CE8FF), Color(0xFF00F0FF)))
            isMichDev -> Brush.sweepGradient(listOf(Color(0xFFFF5CFF), Color(0xFF7C4DFF), Color(0xFFE040FB), Color(0xFFFF5CFF)))
            isTitoDev -> Brush.sweepGradient(listOf(Color(0xFFFFD6E8), Color(0xFFF48FB1), Color(0xFFFFE5B4), Color(0xFFFFD6E8)))
            isJoelDev -> Brush.sweepGradient(listOf(Color(0xFFFFB3C1), Color(0xFFE5395B), Color(0xFFFFD180), Color(0xFFFFB3C1)))
            else -> null
        }
    }

    val thumbBgBrush = remember(theme, song.id) {
        when (theme) {
            PlayerThemeOption.GAME_BOY_8BIT -> Brush.linearGradient(listOf(Color(0xFF8BAC0F), Color(0xFF306230)))
            PlayerThemeOption.MICHX_MONOCHROME -> Brush.linearGradient(listOf(Color(0xFF454545), Color(0xFF1C1C1C)))
            else -> Brush.linearGradient(song.gradientColors)
        }
    }

    val playBtnBrush = remember(theme) {
        when {
            isKrisDev -> Brush.radialGradient(listOf(Color(0xFF7CE8FF), Color(0xFF00D4FF), Color(0xFF1A75FF)))
            isMichDev -> Brush.radialGradient(listOf(Color(0xFFFFD6FF), Color(0xFFE040FB), Color(0xFF7C4DFF)))
            isTitoDev -> Brush.radialGradient(listOf(Color(0xFFFFF5FA), Color(0xFFFFA6C9), Color(0xFFEC7FA9)))
            isJoelDev -> Brush.radialGradient(listOf(Color(0xFFFFD6DE), Color(0xFFE5395B), Color(0xFFB8173D)))
            else -> null
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable { onClick() },
        shape = customization.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = theme.cardContainerColor
        ),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDevNeon) 10.dp else 8.dp)
    ) {
        Column {
            if (topBarBrush != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (theme == PlayerThemeOption.KRIX_OTTER_BLUE) 3.5.dp else 4.dp)
                        .background(topBarBrush)
                ) {
                    if (isDevNeon && canAnimateMini && isPlaying) {
                        DevMiniTopShimmerCanvas(modifier = Modifier.matchParentSize())
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Song Gradient Artwork Thumbnail
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .then(
                            if (thumbBorderBrush != null) {
                                Modifier.border(
                                    width = 1.5.dp,
                                    brush = thumbBorderBrush,
                                    shape = RoundedCornerShape(8.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .background(thumbBgBrush),
                    contentAlignment = Alignment.Center
                ) {
                    if (!isCensored && !song.customCoverPath.isNullOrBlank()) {
                        CustomSongCoverImage(
                            coverPath = song.customCoverPath,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Song Title & Artist (marquee automatically pauses when hidden or animations disabled!)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (canAnimateMini) {
                            Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                repeatDelayMillis = 1200,
                                initialDelayMillis = 800,
                                velocity = 36.dp
                            )
                        } else {
                            Modifier
                        }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isDevNeon && isPlaying) {
                            DevMiniLivePulseDot(
                                dotColor = when {
                                    isKrisDev -> Color(0xFF00F0FF)
                                    isTitoDev -> Color(0xFFFFD6E8)
                                    isJoelDev -> Color(0xFFFF8FA3)
                                    else -> Color(0xFFFF5CFF)
                                },
                                animate = canAnimateMini
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = displayArtist,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (canAnimateMini) {
                                Modifier.basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    repeatDelayMillis = 1500,
                                    initialDelayMillis = 1000,
                                    velocity = 32.dp
                                )
                            } else {
                                Modifier
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Play / Pause Button
                IconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .then(
                            if (playBtnBrush != null) {
                                Modifier
                                    .background(playBtnBrush)
                                    .border(
                                        1.2.dp,
                                        when {
                                            isKrisDev -> Color(0xFFB8F6FF)
                                            isTitoDev -> Color(0xFFFFE4F0)
                                            isJoelDev -> Color(0xFFFFD6DE)
                                            else -> Color(0xFFFFB3FF)
                                        },
                                        CircleShape
                                    )
                            } else {
                                Modifier.background(theme.primaryColor)
                            }
                        )
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                        tint = when {
                            isKrisDev -> Color(0xFF020714)
                            isMichDev -> Color(0xFF0A0216)
                            isTitoDev -> Color(0xFF2B0B1E)
                            isJoelDev -> Color(0xFF1F060C)
                            else -> MaterialTheme.colorScheme.onPrimary
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Next Track Button
                IconButton(onClick = onNextClick) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Siguiente",
                        tint = theme.textColorPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // Isolated 4dp progress bar leaf — collects positionSecondsFlow locally so MiniPlayer NEVER recomposes per second!
            MiniPlayerProgressBar(
                positionSecondsFlow = positionSecondsFlow,
                fallbackSeconds = currentSeconds,
                durationSeconds = song.durationSeconds,
                primaryColor = theme.primaryColor
            )
        }
    }
}

@Composable
private fun DevMiniTopShimmerCanvas(modifier: Modifier = Modifier) {
    val miniShimmerTransition = rememberInfiniteTransition(label = "DevMiniShimmer")
    val shimmerFracState = miniShimmerTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "DevMiniShimmerFrac"
    )
    Box(
        modifier = modifier.drawWithCache {
            val shimmerW = (size.width * 0.32f).coerceAtLeast(1f)
            val cachedShimmer = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color.Transparent),
                startX = 0f,
                endX = shimmerW
            )
            onDrawBehind {
                val left = size.width * shimmerFracState.value - shimmerW * 0.5f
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

@Composable
private fun DevMiniLivePulseDot(
    dotColor: Color,
    animate: Boolean
) {
    if (animate) {
        val dotAnim = rememberInfiniteTransition(label = "DevMiniLiveDot")
        val alphaState = dotAnim.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "DevMiniDotAlpha"
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer { alpha = alphaState.value }
                .clip(CircleShape)
                .background(dotColor)
        )
    } else {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor.copy(alpha = 0.85f))
        )
    }
}

@Composable
private fun MiniPlayerProgressBar(
    positionSecondsFlow: StateFlow<Int>?,
    fallbackSeconds: Int,
    durationSeconds: Int,
    primaryColor: Color
) {
    val liveSeconds = positionSecondsFlow?.collectAsState()?.value ?: fallbackSeconds
    val progress = (liveSeconds.toFloat() / durationSeconds.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp),
        color = primaryColor,
        trackColor = primaryColor.copy(alpha = 0.25f)
    )
}
