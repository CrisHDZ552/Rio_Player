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
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.data.RioAchievementId
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Deltarune-inspired secret "Between Rooms" encounter featuring the mysterious crimson tree,
 * a subtle silhouette behind the trunk, and an interactive Geometry Dash-style secret chest.
 *
 * Rendered inside the main content area while [RioBottomNavigationBar] remains visible and locked.
 * Clicking the chest opens it, unlocks Mystery Mode ([SongSortMode.MYSTERY] / [ShuffleMode.MYSTERY]),
 * and awards the secret achievement "Has conseguido El Misterio".
 */
@Composable
fun MysteryTreeRoomScreen(
    theme: PlayerThemeOption,
    isAlreadyClaimed: Boolean,
    onChestOpened: () -> Unit,
    onContinueAndExit: (activateMysteryMode: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val customization = theme.getCustomization()

    var isChestOpened by remember { mutableStateOf(false) }

    // Block back navigation while trapped in the secret room until the chest is opened
    BackHandler(enabled = true) {
        if (isChestOpened) {
            onContinueAndExit(false)
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val chestShake = remember { Animatable(0f) }
    val lidOpenProgress = remember { Animatable(0f) }
    val shockwave = remember { Animatable(0f) }
    val rewardScale = remember { Animatable(0.8f) }

    LaunchedEffect(isChestOpened) {
        if (isChestOpened) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onChestOpened()

            // Quick dramatic rattle before lid pops open
            chestShake.animateTo(10f, tween(45))
            chestShake.animateTo(-10f, tween(45))
            chestShake.animateTo(7f, tween(45))
            chestShake.animateTo(-6f, tween(45))
            chestShake.animateTo(0f, tween(40))

            launch {
                lidOpenProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                shockwave.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
                )
            }
            launch {
                rewardScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "MysteryTreeRoom")
    val ambientPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambientPhase"
    )
    val treeSway by infinite.animateFloat(
        initialValue = -1.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "treeSway"
    )
    val chestPulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chestPulse"
    )
    val raysRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "raysRotation"
    )

    val mysteryGold = Color(0xFFFFD54F)
    val mysteryViolet = Color(0xFFBA68C8)
    val mysteryCyan = Color(0xFF40E0FF)
    val crimsonCanopyDark = Color(0xFF5A0B24)
    val crimsonCanopyMid = Color(0xFF9E193E)
    val crimsonCanopyBright = Color(0xFFD82E58)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF040208),
                        Color(0xFF10061A),
                        Color(0xFF07030D)
                    )
                )
            )
    ) {
        // Background eerie fireflies + post-open Geometry Dash-style golden sunburst
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft crimson mist behind the tree
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF6B1034).copy(alpha = 0.28f * chestPulse),
                        Color(0xFF28083B).copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.44f, h * 0.34f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.44f, h * 0.34f)
            )

            // Rotating light rays after opening the chest
            if (isChestOpened) {
                val burstCenter = Offset(w * 0.68f, h * 0.44f)
                val maxR = size.maxDimension * 0.62f
                rotate(degrees = raysRotation, pivot = burstCenter) {
                    val rayCount = 12
                    val step = 360f / rayCount
                    for (i in 0 until rayCount) {
                        val a1 = ((i * step - step * 0.2f) * PI / 180.0).toFloat()
                        val a2 = ((i * step + step * 0.2f) * PI / 180.0).toFloat()
                        val rayPath = Path().apply {
                            moveTo(burstCenter.x, burstCenter.y)
                            lineTo(burstCenter.x + cos(a1) * maxR, burstCenter.y + sin(a1) * maxR)
                            lineTo(burstCenter.x + cos(a2) * maxR, burstCenter.y + sin(a2) * maxR)
                            close()
                        }
                        drawPath(
                            path = rayPath,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    (if (i % 2 == 0) mysteryGold else mysteryCyan).copy(alpha = 0.22f * lidOpenProgress.value),
                                    Color.Transparent
                                ),
                                center = burstCenter,
                                radius = maxR
                            )
                        )
                    }
                }

                // Expanding shockwave ring
                if (shockwave.value in 0.01f..0.99f) {
                    val ringRadius = maxR * 0.72f * shockwave.value
                    drawCircle(
                        color = mysteryGold.copy(alpha = (1f - shockwave.value) * 0.75f),
                        radius = ringRadius,
                        center = burstCenter,
                        style = Stroke(width = (10f * (1f - shockwave.value)).coerceAtLeast(1.5f))
                    )
                }
            }

            // Floating eerie spores / fireflies
            for (i in 0 until 20) {
                val seedX = ((i * 73 + 19) % 100) / 100f
                val seedY = ((i * 41 + 7) % 100) / 100f
                val driftY = (seedY - ambientPhase * (0.28f + (i % 4) * 0.08f) + 1f) % 1f
                val driftX = seedX + sin((ambientPhase * 2f * PI + i).toDouble()).toFloat() * 0.025f
                val px = (driftX.coerceIn(0.02f, 0.98f)) * w
                val py = driftY * h
                val sparkColor = when {
                    isChestOpened && i % 3 == 0 -> mysteryGold
                    isChestOpened && i % 3 == 1 -> mysteryCyan
                    i % 2 == 0 -> crimsonCanopyBright
                    else -> mysteryViolet
                }
                drawCircle(
                    color = sparkColor.copy(alpha = 0.42f * (0.5f + 0.5f * sin((ambientPhase * 4f * PI + i).toDouble()).toFloat())),
                    radius = (2.5f + (i % 3) * 1.4f),
                    center = Offset(px, py)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Subtle top mysterious room tag
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF140B1F).copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (isChestOpened) mysteryGold else crimsonCanopyBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isChestOpened) "??? • EL MISTERIO" else "??? • ENTRE SALAS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        ),
                        color = if (isChestOpened) mysteryGold else Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive Scene: The Deltarune Tree + The Secret Chest beside it
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp),
                contentAlignment = Alignment.Center
            ) {
                // Ground + Tree + Subtle silhouette behind the trunk
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val groundY = h * 0.82f
                    val treeX = w * 0.37f

                    // Dark mysterious clearing patch
                    drawOval(
                        color = Color(0xFF1A0A22),
                        topLeft = Offset(w * 0.08f, groundY - 14f),
                        size = Size(w * 0.84f, 44f)
                    )
                    drawOval(
                        color = Color(0xFF2B1033).copy(alpha = 0.65f),
                        topLeft = Offset(w * 0.16f, groundY - 8f),
                        size = Size(w * 0.68f, 28f)
                    )

                    // Tree shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.62f),
                        topLeft = Offset(treeX - 72f, groundY - 6f),
                        size = Size(144f, 22f)
                    )

                    // Subtle mysterious silhouette peeking slightly from behind the right side of the trunk
                    // ("Well, there is a man here." — disappears once the chest is opened!)
                    if (!isChestOpened) {
                        val manX = treeX + 26f
                        val manY = groundY - 68f
                        drawOval(
                            color = Color(0xFF0A0612),
                            topLeft = Offset(manX - 11f, manY),
                            size = Size(24f, 64f)
                        )
                        drawCircle(
                            color = Color(0xFF0A0612),
                            radius = 12f,
                            center = Offset(manX + 2f, manY - 6f)
                        )
                        // Very faint glowing white pixel eyes peeking out
                        val eyeAlpha = 0.35f + 0.35f * chestPulse
                        drawCircle(
                            color = Color.White.copy(alpha = eyeAlpha),
                            radius = 2.1f,
                            center = Offset(manX + 4f, manY - 7f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = eyeAlpha),
                            radius = 2.1f,
                            center = Offset(manX + 10f, manY - 7f)
                        )
                    }

                    // Tree Trunk (pixel-inspired sturdy silhouette)
                    val trunkWidth = 42f
                    val trunkHeight = 112f
                    val trunkLeft = treeX - trunkWidth / 2f
                    val trunkTop = groundY - trunkHeight + 6f
                    drawRoundRect(
                        color = Color(0xFF3E1C2A),
                        topLeft = Offset(trunkLeft, trunkTop),
                        size = Size(trunkWidth, trunkHeight),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Trunk highlight & bark notches
                    drawRoundRect(
                        color = Color(0xFF59283B),
                        topLeft = Offset(trunkLeft + 5f, trunkTop + 4f),
                        size = Size(11f, trunkHeight - 10f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    // Roots
                    drawRoundRect(
                        color = Color(0xFF3E1C2A),
                        topLeft = Offset(trunkLeft - 14f, groundY - 12f),
                        size = Size(trunkWidth + 28f, 16f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )

                    // Swaying Crimson Canopy (Deltarune Scarlet Forest style)
                    rotate(degrees = treeSway, pivot = Offset(treeX, trunkTop + 10f)) {
                        // Back dark foliage layer
                        drawCircle(
                            color = crimsonCanopyDark,
                            radius = 74f,
                            center = Offset(treeX, trunkTop - 22f)
                        )
                        drawCircle(
                            color = crimsonCanopyDark,
                            radius = 54f,
                            center = Offset(treeX - 52f, trunkTop + 4f)
                        )
                        drawCircle(
                            color = crimsonCanopyDark,
                            radius = 54f,
                            center = Offset(treeX + 52f, trunkTop + 4f)
                        )

                        // Mid crimson foliage
                        drawCircle(
                            color = crimsonCanopyMid,
                            radius = 62f,
                            center = Offset(treeX, trunkTop - 32f)
                        )
                        drawCircle(
                            color = crimsonCanopyMid,
                            radius = 44f,
                            center = Offset(treeX - 44f, trunkTop - 4f)
                        )
                        drawCircle(
                            color = crimsonCanopyMid,
                            radius = 44f,
                            center = Offset(treeX + 44f, trunkTop - 4f)
                        )

                        // Bright top highlights
                        drawCircle(
                            color = crimsonCanopyBright,
                            radius = 36f,
                            center = Offset(treeX - 10f, trunkTop - 52f)
                        )
                        drawCircle(
                            color = crimsonCanopyBright.copy(alpha = 0.85f),
                            radius = 24f,
                            center = Offset(treeX + 26f, trunkTop - 34f)
                        )
                        drawCircle(
                            color = crimsonCanopyBright.copy(alpha = 0.75f),
                            radius = 22f,
                            center = Offset(treeX - 38f, trunkTop - 20f)
                        )
                    }
                }

                // Interactive Secret Chest positioned right beside the tree
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 26.dp, bottom = 36.dp)
                        .size(112.dp)
                        .graphicsLayer {
                            translationX = chestShake.value
                            val idleScale = if (!isChestOpened) 0.98f + 0.05f * chestPulse else 1.04f
                            scaleX = idleScale
                            scaleY = idleScale
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            enabled = !isChestOpened,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            isChestOpened = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cw = size.width
                        val ch = size.height
                        val open = lidOpenProgress.value

                        // Mystical aura behind chest
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    (if (isChestOpened) mysteryCyan else mysteryGold).copy(alpha = 0.45f * chestPulse),
                                    mysteryViolet.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(cw / 2f, ch * 0.56f),
                                radius = cw * 0.52f
                            ),
                            radius = cw * 0.52f,
                            center = Offset(cw / 2f, ch * 0.56f)
                        )

                        // Chest shadow
                        drawOval(
                            color = Color.Black.copy(alpha = 0.65f),
                            topLeft = Offset(cw * 0.14f, ch * 0.79f),
                            size = Size(cw * 0.72f, ch * 0.14f)
                        )

                        val boxLeft = cw * 0.18f
                        val boxWidth = cw * 0.64f
                        val baseTop = ch * 0.50f
                        val baseHeight = ch * 0.34f

                        // Glowing light beam pouring out of the open chest
                        if (open > 0.05f) {
                            val glowPath = Path().apply {
                                moveTo(boxLeft + 6f, baseTop + 4f)
                                lineTo(boxLeft - 14f, ch * 0.06f)
                                lineTo(boxLeft + boxWidth + 14f, ch * 0.06f)
                                lineTo(boxLeft + boxWidth - 6f, baseTop + 4f)
                                close()
                            }
                            drawPath(
                                path = glowPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        mysteryCyan.copy(alpha = 0.35f * open),
                                        mysteryGold.copy(alpha = 0.75f * open)
                                    ),
                                    startY = ch * 0.06f,
                                    endY = baseTop + 6f
                                )
                            )
                        }

                        // Chest Base (dark iron-purple wood with golden Geometry Dash trim)
                        drawRoundRect(
                            color = Color(0xFF2B1842),
                            topLeft = Offset(boxLeft, baseTop),
                            size = Size(boxWidth, baseHeight),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        drawRoundRect(
                            color = mysteryGold,
                            topLeft = Offset(boxLeft, baseTop),
                            size = Size(boxWidth, baseHeight),
                            cornerRadius = CornerRadius(8f, 8f),
                            style = Stroke(width = 4.5f)
                        )
                        // Vertical metallic bands on base
                        drawRect(
                            color = mysteryGold.copy(alpha = 0.85f),
                            topLeft = Offset(boxLeft + boxWidth * 0.22f, baseTop),
                            size = Size(5f, baseHeight)
                        )
                        drawRect(
                            color = mysteryGold.copy(alpha = 0.85f),
                            topLeft = Offset(boxLeft + boxWidth * 0.78f - 5f, baseTop),
                            size = Size(5f, baseHeight)
                        )

                        // Chest Lid (tilts upward & back when opened)
                        val lidHeight = ch * 0.22f
                        val lidTop = baseTop - lidHeight + 2f - (open * ch * 0.16f)
                        val lidTiltDeg = -22f * open
                        rotate(degrees = lidTiltDeg, pivot = Offset(boxLeft + boxWidth / 2f, baseTop)) {
                            drawRoundRect(
                                color = Color(0xFF3E225E),
                                topLeft = Offset(boxLeft - 3f, lidTop),
                                size = Size(boxWidth + 6f, lidHeight),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                            drawRoundRect(
                                color = mysteryGold,
                                topLeft = Offset(boxLeft - 3f, lidTop),
                                size = Size(boxWidth + 6f, lidHeight),
                                cornerRadius = CornerRadius(10f, 10f),
                                style = Stroke(width = 4.5f)
                            )
                            // Center golden clasp
                            drawRoundRect(
                                color = Color(0xFFFFF176),
                                topLeft = Offset(cw * 0.5f - 8f, lidTop + lidHeight - 10f),
                                size = Size(16f, 18f),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            // Glowing keyhole dot
                            drawCircle(
                                color = if (isChestOpened) mysteryCyan else Color(0xFF1A0B2E),
                                radius = 3.2f,
                                center = Offset(cw * 0.5f, lidTop + lidHeight - 1f)
                            )
                        }

                        // Floating "?" glyph above chest when still closed or newly opened
                        val qColor = if (isChestOpened) mysteryCyan else mysteryGold
                        val qY = if (isChestOpened) ch * 0.18f else ch * 0.16f - 4f * chestPulse
                        drawCircle(
                            color = qColor.copy(alpha = 0.18f * chestPulse),
                            radius = 16f,
                            center = Offset(cw * 0.5f, qY)
                        )
                        drawLine(
                            color = qColor,
                            start = Offset(cw * 0.5f, qY + 7f),
                            end = Offset(cw * 0.5f, qY + 10f),
                            strokeWidth = 3.5f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Floating "?" text or tap cue
                    if (!isChestOpened) {
                        Text(
                            text = "?",
                            color = mysteryGold,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Deltarune-style Retro Dialogue Box
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black,
                border = BorderStroke(2.5.dp, Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!isChestOpened) {
                        Text(
                            text = "* Bueno, hay un árbol aquí.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 20.sp
                            ),
                            color = Color.White
                        )
                        Text(
                            text = "* Junto a sus raíces brilla un cofre sellado. Toca el cofre para abrirlo...",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 18.sp
                            ),
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    } else {
                        Text(
                            text = "* Abriste el cofre junto al árbol...",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 20.sp
                            ),
                            color = mysteryGold
                        )
                        Text(
                            text = "* Al volver a mirar, ya no había nadie detrás del tronco.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 18.sp
                            ),
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Post-open Geometry Dash Secret Achievement & Unlock Banner
            AnimatedVisibility(
                visible = isChestOpened,
                enter = fadeIn(tween(320)) + scaleIn(
                    initialScale = 0.86f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut(tween(200))
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF150C26),
                    border = BorderStroke(
                        width = 1.6.dp,
                        brush = Brush.horizontalGradient(listOf(mysteryGold, mysteryCyan, mysteryViolet))
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = rewardScale.value
                            scaleY = rewardScale.value
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = mysteryGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "LOGRO SECRETO DESBLOQUEADO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp,
                                    fontFamily = customization.fontFamily
                                ),
                                color = mysteryGold
                            )
                        }

                        Text(
                            text = "Has conseguido El Misterio 🌳",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Función desbloqueada: Modo Misterio ❓\nTodas tus canciones pueden reproducirse de forma oculta y secreta.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = customization.fontFamily,
                                lineHeight = 17.sp
                            ),
                            color = Color.White.copy(alpha = 0.82f),
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = mysteryGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, mysteryGold.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (isAlreadyClaimed) {
                                    "✓ Logro ya reclamado • Modo Misterio activo"
                                } else {
                                    "+${RioAchievementId.SECRET_MYSTERY_TREE.rewardXp} XP ⭐ • Modo Misterio desbloqueado"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = mysteryGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = { onContinueAndExit(true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = mysteryGold,
                                contentColor = Color(0xFF140A1E)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Activar Modo Misterio ❓",
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            )
                        }

                        OutlinedButton(
                            onClick = { onContinueAndExit(false) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Volver a la música",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = customization.fontFamily
                            )
                        }
                    }
                }
            }

            if (!isChestOpened) {
                Text(
                    text = "🔒 Navegación bloqueada • Toca el cofre junto al árbol",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.4.sp
                    ),
                    color = Color.White.copy(alpha = 0.55f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                )
            }
        }
    }
}
