package com.example.rio_player.ui.components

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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.example.rio_player.data.RioAchievementId
import com.example.rio_player.player.AchievementSoundPlayer
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.delay

/**
 * Compact, high-visibility Steam-style Achievement Unlocked floating toast card.
 * Rendered inside a top-level Compose [Popup] window so nothing in the UI
 * (overlays, snow, sheets, or top bars) can ever obscure it.
 */
@Composable
fun SteamAchievementUnlockPopup(
    achievement: RioAchievementId?,
    theme: PlayerThemeOption,
    onClaimNowClick: () -> Unit,
    modifier: Modifier = Modifier,
    displayDurationMs: Long = 5500L
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()

    var renderedAchievement by remember { mutableStateOf<RioAchievementId?>(null) }
    var isPopupWindowOpen by remember { mutableStateOf(false) }

    LaunchedEffect(achievement) {
        if (achievement != null) {
            renderedAchievement = achievement
            isPopupWindowOpen = true
            val soundResName = achievement.unlockSoundResName
            if (!soundResName.isNullOrBlank()) {
                AchievementSoundPlayer.playRawSound(context, soundResName)
            }
        } else if (isPopupWindowOpen) {
            delay(340L)
            isPopupWindowOpen = false
            renderedAchievement = null
        }
    }

    if (!isPopupWindowOpen) return

    Popup(
        alignment = Alignment.TopCenter,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            clippingEnabled = false
        )
    ) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                .zIndex(1000f),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedVisibility(
                visible = achievement != null,
                enter = slideInVertically(
                    initialOffsetY = { -it - 60 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(tween(220)),
                exit = slideOutVertically(
                    targetOffsetY = { -it - 60 },
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(220))
            ) {
                renderedAchievement?.let { ach ->
                    val pulseAnim = rememberInfiniteTransition(label = "SteamAchGlow")
                    val glowAlpha by pulseAnim.animateFloat(
                        initialValue = 0.65f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 900, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "steamGlowAlpha"
                    )
                    val shimmerShift by pulseAnim.animateFloat(
                        initialValue = -250f,
                        targetValue = 800f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 2200, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "steamShimmerShift"
                    )

                    val progressAnim = remember(ach) { Animatable(1f) }
                    LaunchedEffect(ach) {
                        val duration = if (ach.unlockSoundResName != null) 6500 else displayDurationMs.toInt()
                        progressAnim.snapTo(1f)
                        progressAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = duration, easing = LinearEasing)
                        )
                    }

                    val gold = Color(0xFFFFD54F)
                    val brightGold = Color(0xFFFFEA85)
                    val cardSurface = Color(0xFF0E1624)
                    val borderBrush = Brush.horizontalGradient(
                        colors = listOf(
                            brightGold.copy(alpha = glowAlpha),
                            theme.primaryColor,
                            gold.copy(alpha = glowAlpha)
                        )
                    )
                    val shimmerBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            gold.copy(alpha = 0.12f),
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        start = Offset(shimmerShift, 0f),
                        end = Offset(shimmerShift + 200f, 120f)
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardSurface,
                        border = BorderStroke(1.8.dp, borderBrush),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 360.dp)
                            .shadow(
                                elevation = 20.dp,
                                shape = RoundedCornerShape(16.dp),
                                ambientColor = gold,
                                spotColor = gold
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onClaimNowClick)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(borderBrush)
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                gold.copy(alpha = 0.18f),
                                                cardSurface,
                                                theme.primaryColor.copy(alpha = 0.15f)
                                            )
                                        )
                                    )
                                    .background(shimmerBrush)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Compact framed emblem
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.radialGradient(
                                                listOf(
                                                    gold.copy(alpha = 0.42f * glowAlpha),
                                                    Color(0xFF0A101B)
                                                )
                                            )
                                        )
                                        .border(1.6.dp, gold.copy(alpha = glowAlpha), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = ach.badgeEmoji, fontSize = 24.sp)
                                }

                                Spacer(modifier = Modifier.width(11.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = null,
                                            tint = brightGold,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (ach.isHiddenSecret) {
                                                "LOGRO SECRETO • +${ach.rewardXp} XP"
                                            } else {
                                                "LOGRO DESBLOQUEADO • +${ach.rewardXp} XP"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Black,
                                                fontFamily = FontFamily.Monospace,
                                                letterSpacing = 0.4.sp,
                                                fontSize = 9.5.sp
                                            ),
                                            color = brightGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = ach.displayTitle(context),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        text = if (ach.rewardTheme != null) {
                                            "Toca para reclamar tema 🎨"
                                        } else {
                                            "Toca para reclamar en Logros ⭐"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = Color(0xFFC5D5EA),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Compact circular golden action indicator
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(gold),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Reclamar",
                                        tint = Color(0xFF141006),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .background(Color.White.copy(alpha = 0.08f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progressAnim.value.coerceIn(0f, 1f))
                                        .height(2.5.dp)
                                        .background(borderBrush)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
