package com.example.rio_player.ui.components

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.R
import com.example.rio_player.data.RioAchievementId
import com.example.rio_player.data.RioRpgProgress
import com.example.rio_player.player.PinnedAppIconOption
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.getCustomization
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class RewardCelebrationEvent(
    val id: String,
    val badgeTag: String,
    val title: String,
    val subtitle: String,
    val accentColors: List<Color>,
    @param:DrawableRes val iconDrawableRes: Int? = null,
    val emoji: String = "🏆",
    val xpBonusLabel: String? = null,
    val levelUpNote: String? = null,
    val rewardTheme: PlayerThemeOption? = null,
    val rewardPinnedIcon: PinnedAppIconOption? = null,
    val isIconAlreadyPinned: Boolean = false,
    val isCobaltVinylReward: Boolean = false
)

object RewardCelebrationFactory {

    fun forSpecialThemeAchievement(
        achievement: RioAchievementId,
        theme: PlayerThemeOption,
        leveledUpTo: RioRpgProgress? = null
    ): RewardCelebrationEvent {
        val colors = when (theme) {
            PlayerThemeOption.CHRISTMAS_NOEL -> listOf(
                Color(0xFFC62828),
                Color(0xFFFFD54F),
                Color(0xFF2E7D32),
                Color(0xFFFF8A65)
            )
            else -> theme.gradientColors.ifEmpty { listOf(theme.primaryColor, theme.secondaryColor) }
        }
        return RewardCelebrationEvent(
            id = "ach_theme_${achievement.name}_${System.currentTimeMillis()}",
            badgeTag = "TEMA ESPECIAL DESBLOQUEADO",
            title = theme.title,
            subtitle = "Recompensa permanente obtenida con \"${achievement.title}\". Ya puedes activarlo cuando quieras.",
            accentColors = colors,
            emoji = achievement.badgeEmoji,
            xpBonusLabel = "+${achievement.rewardXp} XP",
            levelUpNote = leveledUpTo?.let { "¡También subiste a Nivel ${it.level} • ${it.rankTitle}!" },
            rewardTheme = theme
        )
    }

    fun forLevelMilestone(
        newRpg: RioRpgProgress,
        currentTheme: PlayerThemeOption,
        pinnedIcon: PinnedAppIconOption? = null
    ): RewardCelebrationEvent {
        return when (newRpg.level) {
            20 -> RewardCelebrationEvent(
                id = "lvl_20_${System.currentTimeMillis()}",
                badgeTag = "ESPECIAL NIVEL 20 ALCANZADO",
                title = "KriX Zorro Flame 🦊",
                subtitle = "¡Llegaste a ${newRpg.rankTitle}! Desbloqueaste gratis el tema exclusivo KriX Zorro Flame (sin anuncios).",
                accentColors = listOf(Color(0xFFFF6F00), Color(0xFFFF3D00), Color(0xFFFFD54F)),
                emoji = "🦊",
                xpBonusLabel = "NIVEL 20",
                rewardTheme = PlayerThemeOption.KRIX_FOX
            )
            18 -> RewardCelebrationEvent(
                id = "lvl_18_${System.currentTimeMillis()}",
                badgeTag = "ESPECIAL NIVEL 18 ALCANZADO",
                title = "Estado de Red en Barra Superior 📡",
                subtitle = "¡Llegaste a ${newRpg.rankTitle}! Desbloqueaste el Estado de Red en vivo para la barra superior.",
                accentColors = listOf(Color(0xFF00E5FF), Color(0xFF26C6DA), Color(0xFF7C4DFF)),
                emoji = "📡",
                xpBonusLabel = "NIVEL 18"
            )
            15 -> RewardCelebrationEvent(
                id = "lvl_15_${System.currentTimeMillis()}",
                badgeTag = "ESPECIAL NIVEL 15 ALCANZADO",
                title = "Retro 64-Bit + MichX Verde",
                subtitle = "¡Llegaste a ${newRpg.rankTitle}! Desbloqueaste gratis el tema Retro 64-Bit (sin anuncios) y el ícono predefinido Mapache Neón Verde para tu app y vinilos.",
                accentColors = listOf(Color(0xFFFFD54F), Color(0xFFE040FB), Color(0xFF76FF03), Color(0xFF00E5FF)),
                iconDrawableRes = R.drawable.logo_mich_player,
                emoji = "👑",
                xpBonusLabel = "NIVEL 15",
                rewardTheme = PlayerThemeOption.NINTENDO_64,
                rewardPinnedIcon = PinnedAppIconOption.MICHX_GREEN,
                isIconAlreadyPinned = pinnedIcon == PinnedAppIconOption.MICHX_GREEN
            )
            13 -> RewardCelebrationEvent(
                id = "lvl_13_${System.currentTimeMillis()}",
                badgeTag = "ESPECIAL NIVEL 13 ALCANZADO",
                title = "Clima en Barra Superior 🌤️",
                subtitle = "¡Llegaste a ${newRpg.rankTitle}! Desbloqueaste el Clima en vivo para reemplazar la hora en la barra superior.",
                accentColors = listOf(Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFFFD54F)),
                emoji = "🌤️",
                xpBonusLabel = "NIVEL 13"
            )
            10 -> RewardCelebrationEvent(
                id = "lvl_10_${System.currentTimeMillis()}",
                badgeTag = "ESPECIAL NIVEL 10 ALCANZADO",
                title = "Avatar Foto / GIF Personalizado 🖼️",
                subtitle = "¡Llegaste a ${newRpg.rankTitle}! Ya puedes subir tus propias fotos y GIFs animados como foto de perfil.",
                accentColors = listOf(Color(0xFF00E5FF), Color(0xFFE040FB), Color(0xFFFFD54F)),
                emoji = "🖼️",
                xpBonusLabel = "NIVEL 10"
            )
            5 -> RewardCelebrationEvent(
                id = "lvl_5_${System.currentTimeMillis()}",
                badgeTag = "RECOMPENSA NIVEL 5",
                title = "Ícono Nutria River 🦦",
                subtitle = "¡Alcanzaste Nivel 5 • ${newRpg.rankTitle}! Desbloqueaste el ícono predefinido Nutria River: se conserva fijo al cambiar tema y gira en todos tus vinilos.",
                accentColors = listOf(Color(0xFFFF8A3D), Color(0xFFFFD54F), Color(0xFF00ACC1), Color(0xFFFF6D00)),
                iconDrawableRes = R.drawable.logo_nut_player,
                emoji = "🦦",
                xpBonusLabel = "NIVEL 5",
                rewardPinnedIcon = PinnedAppIconOption.NUTRIA_RIVER,
                isIconAlreadyPinned = pinnedIcon == PinnedAppIconOption.NUTRIA_RIVER
            )
            3 -> RewardCelebrationEvent(
                id = "lvl_3_${System.currentTimeMillis()}",
                badgeTag = "RECOMPENSA NIVEL 3",
                title = "Contador de FPS en Vivo ⚡",
                subtitle = "¡Alcanzaste Nivel 3 • ${newRpg.rankTitle}! Ya puedes reclamar el Contador de FPS en la pestaña Niveles para activarlo en Ajustes > Rendimiento.",
                accentColors = listOf(Color(0xFF00E5FF), Color(0xFFFFD54F), Color(0xFF00B8D4)),
                emoji = "⚡",
                xpBonusLabel = "NIVEL 3"
            )
            else -> RewardCelebrationEvent(
                id = "lvl_${newRpg.level}_${System.currentTimeMillis()}",
                badgeTag = "¡SUBISTE DE NIVEL!",
                title = "Nivel ${newRpg.level} • ${newRpg.rankTitle}",
                subtitle = "Ahora tienes acceso a los logros de Nivel ${newRpg.level}. ¡Sigue avanzando hacia las recompensas especiales!",
                accentColors = listOf(currentTheme.primaryColor, currentTheme.secondaryColor, Color(0xFFFFD54F)),
                emoji = newRpg.badgeEmoji,
                xpBonusLabel = "${newRpg.totalXp} XP"
            )
        }
    }

    fun forPinnedIconEquipped(option: PinnedAppIconOption): RewardCelebrationEvent {
        return when (option) {
            PinnedAppIconOption.NUTRIA_RIVER -> RewardCelebrationEvent(
                id = "pin_nutria_${System.currentTimeMillis()}",
                badgeTag = "RECOMPENSA NIVEL 5 ACTIVADA",
                title = "Nutria River 🦦",
                subtitle = "Ícono predefinido activado. Se mantendrá fijo en tu app al cambiar de tema y aparecerá en el centro de tus vinilos.",
                accentColors = listOf(Color(0xFFFF8A3D), Color(0xFFFFD54F), Color(0xFF00ACC1)),
                iconDrawableRes = R.drawable.logo_nut_player,
                emoji = "🦦",
                xpBonusLabel = "APP + VINILOS",
                rewardPinnedIcon = option,
                isIconAlreadyPinned = true
            )
            PinnedAppIconOption.MICHX_GREEN -> RewardCelebrationEvent(
                id = "pin_mich_${System.currentTimeMillis()}",
                badgeTag = "ESPECIAL NIVEL 10 ACTIVADO",
                title = "Mapache Neón Verde 🦝",
                subtitle = "Ícono predefinido activado. Se conservará al cambiar de tema y girará en el centro de todos los vinilos.",
                accentColors = listOf(Color(0xFF76FF03), Color(0xFF00E5FF), Color(0xFFE040FB), Color(0xFFFFD54F)),
                iconDrawableRes = R.drawable.logo_mich_player,
                emoji = "🦝",
                xpBonusLabel = "APP + VINILOS",
                rewardPinnedIcon = option,
                isIconAlreadyPinned = true
            )
            else -> RewardCelebrationEvent(
                id = "pin_${option.name}_${System.currentTimeMillis()}",
                badgeTag = "ÍCONO DE TIENDA ACTIVADO",
                title = option.displayName,
                subtitle = "Ícono predefinido activado. Se conservará al cambiar de tema y aparecerá en el centro de tus vinilos.",
                accentColors = listOf(Color(0xFF00D4FF), Color(0xFFE040FB), Color(0xFFFFD54F)),
                iconDrawableRes = option.iconDrawableRes,
                emoji = "✨",
                xpBonusLabel = "APP + VINILOS",
                rewardPinnedIcon = option,
                isIconAlreadyPinned = true
            )
        }
    }

    fun forAdThemeUnlocked(theme: PlayerThemeOption): RewardCelebrationEvent {
        val colors = theme.gradientColors.ifEmpty { listOf(theme.primaryColor, theme.secondaryColor) }
        return RewardCelebrationEvent(
            id = "ad_theme_${theme.name}_${System.currentTimeMillis()}",
            badgeTag = "TEMA DESBLOQUEADO 🎬",
            title = theme.title,
            subtitle = "¡Completaste los 3 anuncios! Este tema ya es tuyo para siempre. Puedes aplicarlo ahora mismo.",
            accentColors = colors,
            emoji = "🎨",
            xpBonusLabel = "3 / 3 ANUNCIOS",
            rewardTheme = theme
        )
    }

    fun forCobaltVinylUnlocked(
        currentTheme: PlayerThemeOption,
        leveledUpTo: RioRpgProgress? = null
    ): RewardCelebrationEvent {
        val colors = currentTheme.gradientColors.ifEmpty {
            listOf(Color(0xFF00D4FF), Color(0xFF1A75FF), Color(0xFFFFD54F))
        }
        return RewardCelebrationEvent(
            id = "vinyl_cobalt_${System.currentTimeMillis()}",
            badgeTag = "VINILO DESBLOQUEADO 💿",
            title = "Cobalto Neón (Adaptable)",
            subtitle = "¡Desbloqueaste tu primer vinilo y el botón de Vinilos (💿) en el reproductor! Se adapta a los colores de cualquier tema. Puedes activarlo o quitarlo tocando el botón 💿 debajo de la portada.",
            accentColors = colors,
            emoji = "💿",
            xpBonusLabel = "VINILO • TODOS LOS TEMAS",
            levelUpNote = leveledUpTo?.let { "¡También subiste a Nivel ${it.level} • ${it.rankTitle}!" },
            isCobaltVinylReward = true
        )
    }

    fun forLevel3FpsRewardClaimed(): RewardCelebrationEvent {
        return RewardCelebrationEvent(
            id = "lvl3_fps_claimed_${System.currentTimeMillis()}",
            badgeTag = "RECOMPENSA NIVEL 3 RECLAMADA",
            title = "Contador de FPS en Vivo ⚡",
            subtitle = "¡Recompensa desbloqueada! Ya puedes activar el contador de FPS en tiempo real en Ajustes > Rendimiento y Fluidez > Mostrar contador de FPS.",
            accentColors = listOf(Color(0xFF00E5FF), Color(0xFFFFD54F), Color(0xFF00B8D4), Color(0xFF69F0AE)),
            emoji = "⚡",
            xpBonusLabel = "RIO NIVEL 3"
        )
    }
}

private data class CelebrationParticle(
    val angleRad: Float,
    val speedFactor: Float,
    val sizeDp: Float,
    val colorIndex: Int,
    val isStar: Boolean,
    val spinSpeed: Float,
    val driftSeed: Float
)

private val CELEBRATION_PARTICLES: List<CelebrationParticle> = List(44) { idx ->
    val goldenAngle = idx * 2.3999632f // even golden-angle radial distribution
    CelebrationParticle(
        angleRad = goldenAngle,
        speedFactor = 0.42f + ((idx * 37) % 100) / 115f,
        sizeDp = 4.5f + ((idx * 19) % 7),
        colorIndex = idx % 4,
        isStar = idx % 3 == 0,
        spinSpeed = if (idx % 2 == 0) 220f else -190f,
        driftSeed = ((idx * 53) % 100) / 100f
    )
}

/**
 * Full-screen game-style celebration overlay for special achievement rewards (themes)
 * and RPG level milestone unlocks (Level 5 Nutria River, Level 10 Retro 64-Bit + MichX Green).
 */
@Composable
fun RewardUnlockCelebrationOverlay(
    event: RewardCelebrationEvent?,
    currentTheme: PlayerThemeOption,
    onApplyTheme: (PlayerThemeOption) -> Unit,
    onEquipPinnedIcon: (PinnedAppIconOption) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onEquipCobaltVinyl: (() -> Unit)? = null
) {
    val haptics = LocalHapticFeedback.current
    val customization = currentTheme.getCustomization()

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(animationSpec = tween(220)),
        exit = fadeOut(animationSpec = tween(200)),
        modifier = modifier.fillMaxSize()
    ) {
        val activeEvent = event ?: return@AnimatedVisibility
        val palette = remember(activeEvent) {
            if (activeEvent.accentColors.size >= 2) activeEvent.accentColors
            else listOf(currentTheme.primaryColor, currentTheme.secondaryColor, Color(0xFFFFD54F))
        }
        val primaryAccent = palette.first()

        // One-shot burst + spring card reveal + haptic feedback
        val burstProgress = remember(activeEvent.id) { Animatable(0f) }
        val shockwaveProgress = remember(activeEvent.id) { Animatable(0f) }
        val cardScale = remember(activeEvent.id) { Animatable(0.62f) }

        LaunchedEffect(activeEvent.id) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        LaunchedEffect(activeEvent.id) {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        LaunchedEffect(activeEvent.id) {
            shockwaveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
            )
        }
        LaunchedEffect(activeEvent.id) {
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2300, easing = FastOutSlowInEasing)
            )
        }

        // Continuous subtle aurora ray rotation + medallion breathing + border shimmer
        val infinite = rememberInfiniteTransition(label = "RewardUnlockLoop")
        val rayRotation by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "GodRaySpin"
        )
        val medallionPulse by infinite.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "MedallionPulse"
        )
        val twinklePhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "TwinklePhase"
        )

        val noRipple = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = noRipple,
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            // GPU Canvas: Sunburst God-Rays + Twin Expanding Shockwaves + 44 Exploding Confetti/Stars
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.44f
                val maxRadius = size.minDimension * 0.62f

                // 1. Ambient Radial Glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = 0.36f),
                            palette[1 % palette.size].copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = maxRadius * 1.15f
                    ),
                    radius = maxRadius * 1.15f,
                    center = Offset(cx, cy)
                )

                // 2. Rotating Sunburst Light Rays (12 soft beams)
                val rayCount = 12
                val rayPath = Path()
                rotate(degrees = rayRotation, pivot = Offset(cx, cy)) {
                    for (i in 0 until rayCount) {
                        val baseAngle = (i * (360f / rayCount)) * (PI / 180.0)
                        val spread = 9.5 * (PI / 180.0)
                        val rLen = maxRadius * (if (i % 2 == 0) 1.08f else 0.84f)
                        rayPath.reset()
                        rayPath.moveTo(cx, cy)
                        rayPath.lineTo(
                            cx + (cos(baseAngle - spread) * rLen).toFloat(),
                            cy + (sin(baseAngle - spread) * rLen).toFloat()
                        )
                        rayPath.lineTo(
                            cx + (cos(baseAngle + spread) * rLen).toFloat(),
                            cy + (sin(baseAngle + spread) * rLen).toFloat()
                        )
                        rayPath.close()
                        drawPath(
                            path = rayPath,
                            color = palette[i % palette.size].copy(alpha = if (i % 2 == 0) 0.13f else 0.08f)
                        )
                    }
                }

                // 3. Expanding Twin Shockwave Rings
                val sw = shockwaveProgress.value
                if (sw < 1f) {
                    val alpha1 = (1f - sw).coerceIn(0f, 1f) * 0.85f
                    drawCircle(
                        color = primaryAccent.copy(alpha = alpha1),
                        radius = 36.dp.toPx() + sw * maxRadius * 0.95f,
                        center = Offset(cx, cy),
                        style = Stroke(width = (5.dp.toPx() * (1f - sw * 0.65f)).coerceAtLeast(1.2f))
                    )
                    val sw2 = ((sw - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    if (sw2 > 0f) {
                        val alpha2 = (1f - sw2).coerceIn(0f, 1f) * 0.62f
                        drawCircle(
                            color = palette[1 % palette.size].copy(alpha = alpha2),
                            radius = 24.dp.toPx() + sw2 * maxRadius * 0.82f,
                            center = Offset(cx, cy),
                            style = Stroke(width = (3.dp.toPx() * (1f - sw2 * 0.6f)).coerceAtLeast(1f))
                        )
                    }
                }

                // 4. Exploding Confetti & Twinkling Starburst Particles
                val t = burstProgress.value
                val particleFade = when {
                    t < 0.72f -> 1f
                    else -> ((1f - t) / 0.28f).coerceIn(0f, 1f)
                }
                if (particleFade > 0.01f) {
                    val gravityPx = 115.dp.toPx() * t * t
                    CELEBRATION_PARTICLES.forEach { p ->
                        val dist = maxRadius * 0.98f * p.speedFactor * t
                        val px = cx + cos(p.angleRad) * dist
                        val py = cy + sin(p.angleRad) * dist + gravityPx * (0.45f + p.driftSeed * 0.7f)
                        val pColor = palette[p.colorIndex % palette.size].copy(alpha = particleFade * 0.92f)
                        val sz = p.sizeDp.dp.toPx()
                        if (p.isStar) {
                            // 4-point diamond sparkle
                            val starR = sz * (0.85f + 0.25f * sin(twinklePhase + p.driftSeed * 6f))
                            drawLine(
                                color = pColor,
                                start = Offset(px - starR, py),
                                end = Offset(px + starR, py),
                                strokeWidth = 2.dp.toPx()
                            )
                            drawLine(
                                color = pColor,
                                start = Offset(px, py - starR),
                                end = Offset(px, py + starR),
                                strokeWidth = 2.dp.toPx()
                            )
                        } else {
                            rotate(degrees = t * p.spinSpeed, pivot = Offset(px, py)) {
                                drawRect(
                                    color = pColor,
                                    topLeft = Offset(px - sz * 0.6f, py - sz * 0.35f),
                                    size = Size(sz * 1.2f, sz * 0.7f)
                                )
                            }
                        }
                    }
                }

                // 5. Gentle Ambient Twinkling Stars around the Card while visible
                for (s in 0 until 10) {
                    val ang = (s * 36f + rayRotation * 0.2f) * (PI / 180.0)
                    val ringR = maxRadius * (0.58f + (s % 3) * 0.14f)
                    val sx = cx + (cos(ang) * ringR).toFloat()
                    val sy = cy + (sin(ang) * ringR).toFloat()
                    val tw = ((sin(twinklePhase + s * 1.1f) + 1f) * 0.5f).coerceIn(0.15f, 0.95f)
                    val sr = 4.dp.toPx() * tw
                    val col = palette[s % palette.size].copy(alpha = tw * 0.8f)
                    drawLine(col, Offset(sx - sr, sy), Offset(sx + sr, sy), strokeWidth = 1.6.dp.toPx())
                    drawLine(col, Offset(sx, sy - sr), Offset(sx, sy + sr), strokeWidth = 1.6.dp.toPx())
                }
            }

            // Center Celebration Card (clicks inside do not dismiss backdrop accidentally)
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = currentTheme.cardContainerColor.copy(alpha = 0.96f),
                border = BorderStroke(
                    width = 2.dp,
                    brush = Brush.linearGradient(palette)
                ),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .graphicsLayer {
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    primaryAccent.copy(alpha = 0.22f),
                                    currentTheme.cardContainerColor
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top Special Tag Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primaryAccent.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.75f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = primaryAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = activeEvent.badgeTag,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.9.sp,
                                    fontFamily = customization.fontFamily
                                ),
                                color = primaryAccent
                            )
                        }
                    }

                    // Glowing Floating Reward Medallion
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .graphicsLayer {
                                scaleX = medallionPulse
                                scaleY = medallionPulse
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(primaryAccent.copy(alpha = 0.45f), Color.Transparent)
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .shadow(14.dp, CircleShape)
                                .clip(CircleShape)
                                .background(currentTheme.surfaceColor)
                                .border(
                                    width = 3.dp,
                                    brush = Brush.sweepGradient(palette + palette.first()),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (activeEvent.iconDrawableRes != null) {
                                Image(
                                    painter = painterResource(id = activeEvent.iconDrawableRes),
                                    contentDescription = activeEvent.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Text(text = activeEvent.emoji, fontSize = 44.sp)
                            }
                        }
                    }

                    // Title + XP/Milestone Chip
                    Text(
                        text = activeEvent.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!activeEvent.xpBonusLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = primaryAccent,
                        ) {
                            val onPrimary = if (primaryAccent.luminance() > 0.45f) Color.Black else Color.White
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = onPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = activeEvent.xpBonusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = onPrimary
                                )
                            }
                        }
                    }

                    Text(
                        text = activeEvent.subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                        color = currentTheme.textColorSecondary,
                        textAlign = TextAlign.Center
                    )

                    // Optional Theme Palette Preview Bar
                    activeEvent.rewardTheme?.let { themeReward ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        themeReward.gradientColors.ifEmpty {
                                            listOf(themeReward.primaryColor, themeReward.secondaryColor)
                                        }
                                    )
                                )
                        )
                    }

                    // Optional secondary Level-Up callout when a special achievement also leveled up!
                    if (!activeEvent.levelUpNote.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = currentTheme.primaryColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = activeEvent.levelUpNote,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Action Buttons (Apply Theme / Equip Icon / Dismiss)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (activeEvent.isCobaltVinylReward && onEquipCobaltVinyl != null) {
                            val btnBg = currentTheme.primaryColor
                            val btnFg = if (btnBg.luminance() > 0.45f) Color.Black else Color.White
                            Button(
                                onClick = {
                                    onEquipCobaltVinyl()
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = btnBg,
                                    contentColor = btnFg
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "💿 Equipar vinilo Cobalto Neón ahora",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                )
                            }
                        }

                        activeEvent.rewardTheme?.let { themeReward ->
                            val isActiveTheme = currentTheme == themeReward
                            val btnBg = if (themeReward == PlayerThemeOption.NINTENDO_64) Color(0xFF673AB7) else primaryAccent
                            val btnFg = if (btnBg.luminance() > 0.45f) Color.Black else Color.White
                            Button(
                                onClick = {
                                    if (!isActiveTheme) onApplyTheme(themeReward)
                                    onDismiss()
                                },
                                enabled = !isActiveTheme,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = btnBg,
                                    contentColor = btnFg
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isActiveTheme) "Tema ya activo ✅" else "Aplicar tema ${themeReward.title}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                )
                            }
                        }

                        activeEvent.rewardPinnedIcon?.let { iconOption ->
                            if (!activeEvent.isIconAlreadyPinned) {
                                val btnBg = primaryAccent
                                val btnFg = if (btnBg.luminance() > 0.45f) Color.Black else Color.White
                                Button(
                                    onClick = {
                                        onEquipPinnedIcon(iconOption)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = btnBg,
                                        contentColor = btnFg
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Equipar ${iconOption.displayName} (App y Vinilos)",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    )
                                }
                            }
                        }

                        val hasPrimaryAction = activeEvent.rewardTheme != null ||
                            (activeEvent.rewardPinnedIcon != null && !activeEvent.isIconAlreadyPinned)
                        if (hasPrimaryAction) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, currentTheme.textColorSecondary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Continuar",
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily,
                                    color = currentTheme.textColorPrimary
                                )
                            }
                        } else {
                            val btnFg = if (primaryAccent.luminance() > 0.45f) Color.Black else Color.White
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryAccent,
                                    contentColor = btnFg
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "¡Genial!",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
