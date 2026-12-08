package com.example.rio_player.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.R
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.theme.drawCuteVaquitaHead
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(
    theme: PlayerThemeOption,
    isChristmasMode: Boolean = false,
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canAnimateSplash = perfState.canAnimateGeneral && isScreenActive

    LaunchedEffect(Unit) {
        delay(2000)
        onSplashFinished()
    }

    val infiniteTransition = if (canAnimateSplash) rememberInfiniteTransition(label = "SplashAnimation") else null
    val pulseScaleState: State<Float> = if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "PulseScale"
        )
    } else {
        remember { mutableFloatStateOf(1.0f) }
    }

    val auraGlowAlphaState: State<Float> = if (infiniteTransition != null) {
        infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "AuraGlow"
        )
    } else {
        remember { mutableFloatStateOf(0.6f) }
    }

    val baseAuraBrush = remember(theme, isChristmasMode) {
        Brush.radialGradient(
            colors = if (isChristmasMode) {
                listOf(
                    Color(0xFFC62828).copy(alpha = 0.55f),
                    Color(0xFF2E7D32).copy(alpha = 0.32f),
                    theme.primaryColor.copy(alpha = 0.22f),
                    Color.Transparent
                )
            } else {
                listOf(
                    theme.primaryColor.copy(alpha = 0.85f),
                    theme.secondaryColor.copy(alpha = 0.25f),
                    Color.Transparent
                )
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.surfaceColor),
        contentAlignment = Alignment.Center
    ) {
        // Active Theme Background Texture Overlay
        SpecialThemeBackgroundOverlay(theme = theme)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // Theme Styled Logo Container with Christmas Hat / Decoration (layer-phase scale, 0 recomps!)
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .graphicsLayer {
                        val s = pulseScaleState.value
                        scaleX = s
                        scaleY = s
                    },
                contentAlignment = Alignment.Center
            ) {
                // Outer Radial Glow (layer-phase alpha, 0 Shader allocations!)
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .graphicsLayer {
                            alpha = auraGlowAlphaState.value
                        }
                        .clip(CircleShape)
                        .background(baseAuraBrush)
                )

                // Exclusive rotating Cyber-HUD ring for Kris Dev, Mich Dev, Tito Dev & Joel Dev Splash
                if ((theme == PlayerThemeOption.DEV_KRIS || theme == PlayerThemeOption.DEV_MICH || theme == PlayerThemeOption.DEV_TITO || theme == PlayerThemeOption.DEV_JOEL) && !isChristmasMode) {
                    val isKrisSplash = (theme == PlayerThemeOption.DEV_KRIS)
                    val isTitoSplash = (theme == PlayerThemeOption.DEV_TITO)
                    val isJoelSplash = (theme == PlayerThemeOption.DEV_JOEL)
                    val hudSpinState: State<Float> = if (infiniteTransition != null) {
                        infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(5200, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "DevSplashHudSpin"
                        )
                    } else {
                        remember { mutableFloatStateOf(0f) }
                    }
                    Canvas(modifier = Modifier.size(156.dp)) {
                        val c = center
                        val r = size.minDimension / 2f - 4.dp.toPx()
                        rotate(degrees = hudSpinState.value, pivot = c) {
                            for (i in 0 until 4) {
                                val arcCol = when {
                                    isKrisSplash -> if (i % 2 == 0) Color(0xFF00F0FF) else Color(0xFF1A75FF)
                                    isTitoSplash -> if (i % 2 == 0) Color(0xFFFFD6E8) else Color(0xFFF48FB1)
                                    isJoelSplash -> if (i % 2 == 0) Color(0xFFFF8FA3) else Color(0xFFE5395B)
                                    else -> if (i % 2 == 0) Color(0xFFFF5CFF) else Color(0xFF7C4DFF)
                                }
                                drawArc(
                                    color = arcCol.copy(alpha = 0.85f),
                                    startAngle = i * 90f + 12f,
                                    sweepAngle = 52f,
                                    useCenter = false,
                                    topLeft = Offset(c.x - r, c.y - r),
                                    size = Size(r * 2f, r * 2f),
                                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                                )
                                if (isJoelSplash) {
                                    // Orbiting cute mini vaquitas on Joel Dev Splash Ring
                                    val cowAng = (i * 90.0 - 6.0) * PI / 180.0
                                    val sx = c.x + (cos(cowAng) * r).toFloat()
                                    val sy = c.y + (sin(cowAng) * r).toFloat()
                                    drawCuteVaquitaHead(
                                        center = Offset(sx, sy),
                                        radius = 5.4.dp.toPx(),
                                        rotationDeg = -hudSpinState.value,
                                        alpha = 0.95f
                                    )
                                } else if (!isKrisSplash) {
                                    // Orbiting 5-point Stars on Mich Dev & Tito Dev Splash Rings
                                    val starAng = (i * 90.0 - 6.0) * PI / 180.0
                                    val sx = c.x + (cos(starAng) * r).toFloat()
                                    val sy = c.y + (sin(starAng) * r).toFloat()
                                    val sp = Path()
                                    val outerR = 4.6.dp.toPx()
                                    val innerR = 2.1.dp.toPx()
                                    for (k in 0 until 10) {
                                        val a = (-90.0 + k * 36.0) * PI / 180.0
                                        val rad = if (k % 2 == 0) outerR else innerR
                                        val px = sx + (cos(a) * rad).toFloat()
                                        val py = sy + (sin(a) * rad).toFloat()
                                        if (k == 0) sp.moveTo(px, py) else sp.lineTo(px, py)
                                    }
                                    sp.close()
                                    drawPath(sp, if (isTitoSplash) Color(0xFFFFE5B4) else Color(0xFFFFD54F))
                                }
                            }
                        }
                    }
                }

                // Central Image with Theme/Festive Border
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .clip(CircleShape)
                        .border(
                            width = 3.dp,
                            brush = Brush.sweepGradient(
                                if (isChristmasMode) {
                                    listOf(Color(0xFFFF5252), Color(0xFFFFD700), Color(0xFF4CAF50), theme.primaryColor)
                                } else {
                                    theme.gradientColors
                                }
                            ),
                            shape = CircleShape
                        )
                        .shadow(16.dp, CircleShape)
                        .background(theme.cardContainerColor),
                    contentAlignment = Alignment.Center
                ) {
                    val logoRes = when {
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
                    Image(
                        painter = painterResource(id = logoRes),
                        contentDescription = "Logo Rio Player",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // App Title styled with Selected Theme & Festive Accent
            Text(
                text = if (isChristmasMode) "RIO PLAYER 🎄❄️" else "RIO PLAYER",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily,
                    letterSpacing = 2.sp
                ),
                color = theme.textColorPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Badge text (Festive Badge in Christmas Mode)
            Surface(
                color = if (isChristmasMode) Color(0xFFC62828).copy(alpha = 0.35f) else theme.primaryColor.copy(alpha = 0.25f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.dp,
                    if (isChristmasMode) Color(0xFFFF5252).copy(alpha = 0.6f) else theme.primaryColor.copy(alpha = 0.5f)
                )
            ) {
                Text(
                    text = if (isChristmasMode) "¡FELICES FIESTAS! 🎄✨" else (theme.badgeText ?: theme.title.uppercase()),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            if (isChristmasMode) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Paz, Alegría y la Mejor Música 🎁✨",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = customization.fontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = theme.textColorSecondary
                )
            } else if (theme == PlayerThemeOption.DEV_KRIS) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "ELECTRIC NEON BLUE EDITION ⚡",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = customization.fontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    ),
                    color = Color(0xFF7CE8FF)
                )
            } else if (theme == PlayerThemeOption.DEV_MICH) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "PURPLE VINYL PARTY EDITION ★",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = customization.fontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    ),
                    color = Color(0xFFFFE082)
                )
            } else if (theme == PlayerThemeOption.DEV_TITO) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "PASTEL STARLIGHT PANDA EDITION 🌸",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = customization.fontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    ),
                    color = Color(0xFFFFD6E8)
                )
            } else if (theme == PlayerThemeOption.DEV_JOEL) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "GARNET VAQUITA DEV EDITION 🐮",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = customization.fontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    ),
                    color = Color(0xFFFFB3C1)
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Loading Progress Bar
            Box(
                modifier = Modifier.width(180.dp),
                contentAlignment = Alignment.Center
            ) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = if (isChristmasMode) Color(0xFFFF5252) else theme.primaryColor,
                    trackColor = theme.cardContainerColor
                )
            }
        }
    }
}
