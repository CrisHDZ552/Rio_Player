package com.example.rio_player.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.data.RioAchievementId
import com.example.rio_player.player.AchievementSoundPlayer
import com.example.rio_player.player.AudioPlayerManager
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen Fortnite-inspired mythic unlock overlay for the ultra-rare
 * "¡Has conseguido el Token Pirata!" achievement (1 in 10,000 drop on foreground song switch).
 * Features golden sunburst rays, expanding shockwave rings, a 3D-spinning metallic Pirate Token
 * medallion with glossy shimmer, floating golden sparks, skewed mythic banner, and custom audio.
 */
@Composable
fun PirateTokenUnlockOverlay(
    visible: Boolean,
    isAlreadyClaimed: Boolean,
    theme: PlayerThemeOption,
    onClaimNowClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val customization = theme.getCustomization()

    BackHandler(enabled = visible, onBack = onDismiss)

    val shockwave = remember { Animatable(0f) }
    val coinScale = remember { Animatable(0.15f) }
    val coinFlipY = remember { Animatable(-540f) }
    val bannerAlpha = remember { Animatable(0f) }
    val bannerSlideY = remember { Animatable(90f) }

    LaunchedEffect(visible) {
        if (visible) {
            // Pause background music so the Pirate Token fanfare plays cleanly without background audio
            try {
                AudioPlayerManager.getInstance(context).pauseImmediately()
            } catch (_: Exception) {}

            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val soundName = RioAchievementId.FORTNITE_PIRATE_TOKEN.unlockSoundResName
                ?: "has_conseguido_el_token_pirata"
            AchievementSoundPlayer.playRawSound(context, soundName, volume = 0.35f)

            shockwave.snapTo(0f)
            coinScale.snapTo(0.15f)
            coinFlipY.snapTo(-540f)
            bannerAlpha.snapTo(0f)
            bannerSlideY.snapTo(90f)

            launch {
                shockwave.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
                )
            }
            launch {
                coinScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
            launch {
                coinFlipY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 980, easing = FastOutSlowInEasing)
                )
            }
            launch {
                bannerAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, delayMillis = 220)
                )
            }
            launch {
                bannerSlideY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(280)),
        modifier = modifier.fillMaxSize()
    ) {
        val infinite = rememberInfiniteTransition(label = "PirateTokenMythic")
        val raysRotation by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "raysRotation"
        )
        val shimmerProgress by infinite.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "coinShimmer"
        )
        val floatPhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sparksPhase"
        )
        val auraPulse by infinite.animateFloat(
            initialValue = 0.72f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "auraPulse"
        )

        val mythicGold = Color(0xFFFFD54F)
        val mythicAmber = Color(0xFFFF8F00)
        val mythicBright = Color(0xFFFFF8C5)
        val pirateNavy = Color(0xFF070E1C)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF3E2908).copy(alpha = 0.94f),
                            Color(0xFF10192D).copy(alpha = 0.96f),
                            Color(0xFF04070F).copy(alpha = 0.98f)
                        )
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) {
            // 1. Background Fortnite Mythic Sunburst Rays, Expanding Shockwave & Treasure Sparks
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.39f)
                val maxRadius = size.maxDimension * 0.85f

                // Rotating 16 mythic golden sunburst beams
                rotate(degrees = raysRotation, pivot = center) {
                    val rayCount = 16
                    val angleStep = 360f / rayCount
                    for (i in 0 until rayCount) {
                        val startDeg = i * angleStep
                        val halfWidth = angleStep * 0.24f
                        val a1 = ((startDeg - halfWidth) * PI / 180.0).toFloat()
                        val a2 = ((startDeg + halfWidth) * PI / 180.0).toFloat()
                        val path = Path().apply {
                            moveTo(center.x, center.y)
                            lineTo(center.x + cos(a1) * maxRadius, center.y + sin(a1) * maxRadius)
                            lineTo(center.x + cos(a2) * maxRadius, center.y + sin(a2) * maxRadius)
                            close()
                        }
                        drawPath(
                            path = path,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    mythicGold.copy(alpha = (if (i % 2 == 0) 0.26f else 0.14f) * auraPulse),
                                    mythicAmber.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = maxRadius
                            )
                        )
                    }
                }

                // Expanding impact shockwave rings
                val sw = shockwave.value
                if (sw in 0.01f..0.99f) {
                    val ringRadius = size.minDimension * (0.14f + sw * 1.15f)
                    val ringAlpha = (1f - sw).coerceIn(0f, 1f)
                    drawCircle(
                        color = mythicBright.copy(alpha = ringAlpha * 0.72f),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (16f * (1f - sw)).coerceAtLeast(2f))
                    )
                    drawCircle(
                        color = mythicAmber.copy(alpha = ringAlpha * 0.45f),
                        radius = ringRadius * 0.76f,
                        center = center,
                        style = Stroke(width = (8f * (1f - sw)).coerceAtLeast(1.5f))
                    )
                }

                // Floating golden treasure sparks & orbiting doubloon glints
                val sparkCount = 26
                for (i in 0 until sparkCount) {
                    val seed = i * 37.3f
                    val progress = (floatPhase + (i / sparkCount.toFloat())) % 1f
                    val angle = ((seed + raysRotation * 0.5f) * PI / 180.0).toFloat()
                    val dist = size.minDimension * (0.16f + progress * 0.46f)
                    val px = center.x + cos(angle) * dist
                    val py = center.y + sin(angle) * dist - progress * 45f
                    val alpha = sin(progress * PI).toFloat().coerceIn(0f, 1f)
                    val radius = if (i % 3 == 0) 7.5f else 4.2f
                    drawCircle(
                        color = (if (i % 2 == 0) mythicBright else mythicGold).copy(alpha = alpha * 0.85f),
                        radius = radius,
                        center = Offset(px, py)
                    )
                }
            }

            // 2. Foreground Mythic Pirate Token Medallion + Fortnite Skewed Banner
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Giant Metallic 3D-Flipping Pirate Shop Token Medallion
                Box(
                    modifier = Modifier
                        .size(196.dp)
                        .graphicsLayer {
                            scaleX = coinScale.value
                            scaleY = coinScale.value
                            rotationY = coinFlipY.value
                            cameraDistance = 14f * density
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f

                        // Outer mythic glow aura
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    mythicGold.copy(alpha = 0.58f * auraPulse),
                                    mythicAmber.copy(alpha = 0.22f * auraPulse),
                                    Color.Transparent
                                ),
                                center = c,
                                radius = r * 1.15f
                            ),
                            radius = r * 1.15f,
                            center = c
                        )

                        // Outer metallic gold bevel rim
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    mythicBright,
                                    mythicGold,
                                    mythicAmber,
                                    Color(0xFFB35C00),
                                    mythicGold,
                                    mythicBright
                                ),
                                center = c
                            ),
                            radius = r * 0.86f,
                            center = c
                        )

                        // Coin edge milled notches (24 pirate doubloon teeth)
                        val teeth = 24
                        for (t in 0 until teeth) {
                            val a = (t * (360.0 / teeth) * PI / 180.0).toFloat()
                            val p1 = Offset(c.x + cos(a) * r * 0.77f, c.y + sin(a) * r * 0.77f)
                            val p2 = Offset(c.x + cos(a) * r * 0.83f, c.y + sin(a) * r * 0.83f)
                            drawLine(
                                color = Color(0xFF5D3200).copy(alpha = 0.72f),
                                start = p1,
                                end = p2,
                                strokeWidth = 4f,
                                cap = StrokeCap.Round
                            )
                        }

                        // Inner deep obsidian-gold medallion core
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF3A2404),
                                    Color(0xFF151C2E),
                                    pirateNavy
                                ),
                                center = c,
                                radius = r * 0.72f
                            ),
                            radius = r * 0.72f,
                            center = c
                        )

                        // Inner embossed golden ring
                        drawCircle(
                            color = mythicGold.copy(alpha = 0.92f),
                            radius = r * 0.72f,
                            center = c,
                            style = Stroke(width = 4.5f)
                        )
                        drawCircle(
                            color = mythicBright.copy(alpha = 0.45f),
                            radius = r * 0.62f,
                            center = c,
                            style = Stroke(width = 1.8f)
                        )

                        // Diagonal glossy light sweep across coin
                        val sweepStart = Offset(
                            x = size.width * (shimmerProgress - 0.35f),
                            y = size.height * (shimmerProgress - 0.35f)
                        )
                        val sweepEnd = Offset(
                            x = size.width * (shimmerProgress + 0.35f),
                            y = size.height * (shimmerProgress + 0.35f)
                        )
                        drawCircle(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                start = sweepStart,
                                end = sweepEnd
                            ),
                            radius = r * 0.85f,
                            center = c
                        )
                    }

                    // Center Pirate Crest Emblem
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "🏴‍☠️",
                            fontSize = 54.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = mythicGold.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, mythicGold.copy(alpha = 0.85f))
                        ) {
                            Text(
                                text = "TOKEN PIRATA",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.1.sp,
                                    fontFamily = customization.fontFamily
                                ),
                                color = mythicBright,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Fortnite-style Skewed Mythic Banner
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = bannerAlpha.value
                            translationY = bannerSlideY.value
                        }
                ) {
                    // Angled Mythic Rarity Header Tag
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = mythicGold,
                        modifier = Modifier
                            .graphicsLayer { rotationZ = -2.4f }
                            .shadow(10.dp, RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF2B1600),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "LOGRO MÍTICO • 1 EN 10,000",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp,
                                    fontFamily = customization.fontFamily
                                ),
                                color = Color(0xFF2B1600)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Main Fortnite-style Angled Title Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0E172A).copy(alpha = 0.94f),
                        border = BorderStroke(
                            width = 2.2.dp,
                            brush = Brush.horizontalGradient(listOf(mythicAmber, mythicBright, mythicGold, mythicAmber))
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { rotationZ = -1.2f }
                            .shadow(18.dp, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            mythicGold.copy(alpha = 0.16f),
                                            Color.Transparent,
                                            mythicAmber.copy(alpha = 0.10f)
                                        )
                                    )
                                )
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "¡HAS CONSEGUIDO EL TOKEN PIRATA!",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp,
                                    fontFamily = customization.fontFamily
                                ),
                                color = mythicBright,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "¡Botín legendario encontrado al cambiar de canción en Rio Player!",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = Color(0xFFD6E2F5),
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = mythicGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, mythicGold.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = "🪙 Insignia Token Pirata  •  +500 XP ⭐",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = mythicGold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Action Buttons
                    if (!isAlreadyClaimed) {
                        Button(
                            onClick = onClaimNowClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = mythicGold,
                                contentColor = Color(0xFF1D1000)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Reclamar Token Pirata (+500 XP ⭐)",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Cerrar (reclamar luego en Logros)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = mythicGold,
                                contentColor = Color(0xFF1D1000)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "🪙 ¡Épico! Cerrar vista previa",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Black,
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
