package com.example.rio_player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.getCustomization

@Composable
fun RioBottomNavigationBar(
    selectedTab: HomeTab,
    onTabSelected: (HomeTab) -> Unit,
    theme: PlayerThemeOption,
    isLocked: Boolean = false,
    onLockedTabTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val lockShakeOffset = remember { Animatable(0f) }
    val tabs = HomeTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    val isGameBoy = (theme == PlayerThemeOption.GAME_BOY_8BIT)
    val isMonochrome = (theme == PlayerThemeOption.MICHX_MONOCHROME)
    val isPixelBox = (isGameBoy || theme == PlayerThemeOption.ANGX_DELTARUNE)
    val isRetroMedium = (theme == PlayerThemeOption.NINTENDO_64 || theme == PlayerThemeOption.CASSETTE_VINTAGE)

    val dockShape = remember(isPixelBox, isRetroMedium) {
        when {
            isPixelBox -> RoundedCornerShape(8.dp)
            isRetroMedium -> RoundedCornerShape(16.dp)
            else -> RoundedCornerShape(26.dp)
        }
    }

    val capsuleShape = remember(isPixelBox, isRetroMedium) {
        when {
            isPixelBox -> RoundedCornerShape(5.dp)
            isRetroMedium -> RoundedCornerShape(12.dp)
            else -> RoundedCornerShape(20.dp)
        }
    }

    val dockBorderBrush = remember(theme) {
        when {
            isGameBoy -> Brush.horizontalGradient(listOf(Color(0xFF0F380F), Color(0xFF0F380F)))
            isMonochrome -> Brush.horizontalGradient(
                listOf(Color.White.copy(alpha = 0.72f), Color(0xFF707070), Color.White.copy(alpha = 0.72f))
            )
            theme == PlayerThemeOption.ANGX_DELTARUNE -> Brush.horizontalGradient(
                listOf(Color(0xFF29B6F6), Color(0xFFFFD600), Color(0xFFFF4DA6), Color(0xFF00E676))
            )
            theme == PlayerThemeOption.NINTENDO_64 -> Brush.horizontalGradient(
                listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF4CAF50), Color(0xFF1E88E5))
            )
            theme == PlayerThemeOption.DEV_KRIS -> Brush.horizontalGradient(
                listOf(Color(0xFF0040D8), Color(0xFF1A75FF), Color(0xFF00F0FF), Color(0xFF7CE8FF), Color(0xFF1A75FF), Color(0xFF0040D8))
            )
            theme == PlayerThemeOption.DEV_MICH -> Brush.horizontalGradient(
                listOf(Color(0xFF4A00E0), Color(0xFF7C4DFF), Color(0xFFFF5CFF), Color(0xFFE040FB), Color(0xFF7C4DFF), Color(0xFF4A00E0))
            )
            theme == PlayerThemeOption.DEV_TITO -> Brush.horizontalGradient(
                listOf(Color(0xFFC25E8A), Color(0xFFF48FB1), Color(0xFFFFD6E8), Color(0xFFFFA6C9), Color(0xFFF48FB1), Color(0xFFC25E8A))
            )
            theme == PlayerThemeOption.DEV_JOEL -> Brush.horizontalGradient(
                listOf(Color(0xFF7A0C26), Color(0xFFB8173D), Color(0xFFFF8FA3), Color(0xFFE5395B), Color(0xFFB8173D), Color(0xFF7A0C26))
            )
            else -> Brush.horizontalGradient(
                listOf(
                    theme.primaryColor.copy(alpha = 0.62f),
                    theme.secondaryColor.copy(alpha = 0.34f),
                    theme.primaryColor.copy(alpha = 0.62f)
                )
            )
        }
    }

    val topAccentBrush = remember(theme) {
        when (theme) {
            PlayerThemeOption.NINTENDO_64 -> Brush.horizontalGradient(
                listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF4CAF50), Color(0xFF1E88E5))
            )
            PlayerThemeOption.ANGX_DELTARUNE -> Brush.horizontalGradient(
                listOf(Color(0xFF29B6F6), Color(0xFFFFD600), Color(0xFFFF4DA6), Color(0xFF00E676))
            )
            PlayerThemeOption.KRIX_OTTER_BLUE -> Brush.horizontalGradient(
                listOf(Color.Transparent, Color(0xFF00C2FF), Color(0xFF1468FE), Color(0xFF00C2FF), Color.Transparent)
            )
            PlayerThemeOption.DEV_KRIS -> Brush.horizontalGradient(
                listOf(Color.Transparent, Color(0xFF1A75FF), Color(0xFF00E5FF), Color(0xFFB8F6FF), Color(0xFF00E5FF), Color(0xFF1A75FF), Color.Transparent)
            )
            PlayerThemeOption.MICHX_NEON_PURPLE -> Brush.horizontalGradient(
                listOf(Color.Transparent, Color(0xFFD500F9), Color(0xFF7C4DFF), Color(0xFFD500F9), Color.Transparent)
            )
            PlayerThemeOption.DEV_MICH -> Brush.horizontalGradient(
                listOf(Color.Transparent, Color(0xFF7C4DFF), Color(0xFFE040FB), Color(0xFFFFD6FF), Color(0xFFE040FB), Color(0xFF7C4DFF), Color.Transparent)
            )
            PlayerThemeOption.DEV_TITO -> Brush.horizontalGradient(
                listOf(Color.Transparent, Color(0xFFF48FB1), Color(0xFFFFA6C9), Color(0xFFFFF0F6), Color(0xFFFFA6C9), Color(0xFFF48FB1), Color.Transparent)
            )
            PlayerThemeOption.DEV_JOEL -> Brush.horizontalGradient(
                listOf(Color.Transparent, Color(0xFFB8173D), Color(0xFFE5395B), Color(0xFFFFD6DE), Color(0xFFE5395B), Color(0xFFB8173D), Color.Transparent)
            )
            PlayerThemeOption.MICHX_MONOCHROME -> Brush.horizontalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color.Transparent)
            )
            PlayerThemeOption.GAME_BOY_8BIT -> Brush.horizontalGradient(
                listOf(Color(0xFF0F380F), Color(0xFF306230), Color(0xFF0F380F))
            )
            else -> Brush.horizontalGradient(
                listOf(Color.Transparent, theme.primaryColor.copy(alpha = 0.72f), theme.secondaryColor.copy(alpha = 0.55f), Color.Transparent)
            )
        }
    }

    val dockBackgroundBrush = remember(theme) {
        when {
            isGameBoy -> Brush.verticalGradient(
                listOf(Color(0xFF9BBC0F), Color(0xFF8BAC0F))
            )
            isMonochrome -> Brush.verticalGradient(
                listOf(Color(0xFF1A1A1A), Color(0xFF0C0C0C))
            )
            else -> Brush.verticalGradient(
                listOf(
                    theme.cardContainerColor.copy(alpha = 0.96f),
                    theme.surfaceColor.copy(alpha = 0.97f)
                )
            )
        }
    }

    val capsuleBgBrush = remember(theme) {
        when {
            isGameBoy -> Brush.verticalGradient(
                listOf(Color(0xFF0F380F), Color(0xFF1A4B1A))
            )
            isMonochrome -> Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.11f)
                )
            )
            else -> Brush.verticalGradient(
                listOf(
                    theme.primaryColor.copy(alpha = 0.28f),
                    theme.secondaryColor.copy(alpha = 0.14f)
                )
            )
        }
    }

    val capsuleBorderBrush = remember(theme) {
        when {
            isGameBoy -> Brush.horizontalGradient(listOf(Color(0xFF0F380F), Color(0xFF0F380F)))
            isMonochrome -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.52f), Color.White.copy(alpha = 0.52f)))
            theme == PlayerThemeOption.DEV_KRIS -> Brush.horizontalGradient(
                listOf(Color(0xFF1A75FF), Color(0xFF00F0FF), Color(0xFF1A75FF))
            )
            theme == PlayerThemeOption.DEV_MICH -> Brush.horizontalGradient(
                listOf(Color(0xFF7C4DFF), Color(0xFFFF5CFF), Color(0xFF7C4DFF))
            )
            theme == PlayerThemeOption.DEV_TITO -> Brush.horizontalGradient(
                listOf(Color(0xFFF48FB1), Color(0xFFFFD6E8), Color(0xFFF48FB1))
            )
            theme == PlayerThemeOption.DEV_JOEL -> Brush.horizontalGradient(
                listOf(Color(0xFFB8173D), Color(0xFFFF8FA3), Color(0xFFB8173D))
            )
            else -> Brush.horizontalGradient(listOf(theme.primaryColor.copy(alpha = 0.55f), theme.primaryColor.copy(alpha = 0.55f)))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 10.dp)
    ) {
        Surface(
            shape = dockShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = if (isPixelBox || isLocked) 2.dp else 1.25.dp,
                brush = if (isLocked) {
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF9E193E).copy(alpha = 0.8f),
                            Color(0xFF4A184D).copy(alpha = 0.85f),
                            Color(0xFF9E193E).copy(alpha = 0.8f)
                        )
                    )
                } else {
                    dockBorderBrush
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .graphicsLayer {
                    translationX = lockShakeOffset.value
                    alpha = if (isLocked) 0.68f else 1f
                }
                .shadow(
                    elevation = if (isPixelBox) 4.dp else 14.dp,
                    shape = dockShape,
                    ambientColor = if (isLocked) Color(0xFF9E193E).copy(alpha = 0.45f) else theme.primaryColor.copy(alpha = 0.45f),
                    spotColor = if (isLocked) Color(0xFF9E193E).copy(alpha = 0.5f) else theme.primaryColor.copy(alpha = 0.5f)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(dockBackgroundBrush)
            ) {
                // Subtle signature theme sheen along the top edge of the dock
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .align(Alignment.TopCenter)
                        .background(topAccentBrush)
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (tabs.size >= 5) 4.dp else 6.dp, vertical = 6.dp)
                ) {
                    val slotWidth = maxWidth / tabs.size
                    val indicatorOffsetXState = animateDpAsState(
                        targetValue = slotWidth * selectedIndex,
                        animationSpec = spring(
                            dampingRatio = 0.74f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "NavDockIndicatorOffset"
                    )

                    // Smoothly gliding active capsule indicator (deferred layout-phase offset!)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(indicatorOffsetXState.value.roundToPx(), 0) }
                            .width(slotWidth)
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(capsuleShape)
                                .background(capsuleBgBrush)
                                .border(
                                    width = if (theme == PlayerThemeOption.DEV_KRIS || theme == PlayerThemeOption.DEV_MICH || theme == PlayerThemeOption.DEV_TITO || theme == PlayerThemeOption.DEV_JOEL) 1.3.dp else 1.dp,
                                    brush = capsuleBorderBrush,
                                    shape = capsuleShape
                                )
                        ) {
                            // Top glowing LED accent pill inside active capsule
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 2.dp)
                                    .width(if (theme == PlayerThemeOption.DEV_KRIS || theme == PlayerThemeOption.DEV_MICH || theme == PlayerThemeOption.DEV_TITO || theme == PlayerThemeOption.DEV_JOEL) 28.dp else 22.dp)
                                    .height(if (theme == PlayerThemeOption.DEV_KRIS || theme == PlayerThemeOption.DEV_MICH || theme == PlayerThemeOption.DEV_TITO || theme == PlayerThemeOption.DEV_JOEL) 3.dp else 2.5.dp)
                                    .clip(if (isPixelBox) RoundedCornerShape(1.dp) else CircleShape)
                                    .background(
                                        when {
                                            isGameBoy -> Color(0xFF9BBC0F)
                                            isMonochrome -> Color.White
                                            theme == PlayerThemeOption.DEV_KRIS -> Color(0xFF80F0FF)
                                            theme == PlayerThemeOption.DEV_MICH -> Color(0xFFFFB3FF)
                                            theme == PlayerThemeOption.DEV_TITO -> Color(0xFFFFD6E8)
                                            theme == PlayerThemeOption.DEV_JOEL -> Color(0xFFFFB3C1)
                                            else -> theme.primaryColor
                                        }
                                    )
                            )
                        }
                    }

                    // Interactive Tab Slots
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEach { tab ->
                            val isSelected = (tab == selectedTab)
                            val interactionSource = remember { MutableInteractionSource() }

                            val iconScaleState = animateFloatAsState(
                                targetValue = if (isSelected) 1.12f else 0.96f,
                                animationSpec = spring(
                                    dampingRatio = 0.62f,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                label = "NavIconScale_${tab.name}"
                            )
                            val iconLiftState = animateDpAsState(
                                targetValue = if (isSelected) (-1).dp else 0.dp,
                                animationSpec = spring(
                                    dampingRatio = 0.7f,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "NavIconLift_${tab.name}"
                            )

                            val targetContentColor = when {
                                isLocked -> Color(0xFF8C7E96).copy(alpha = 0.72f)
                                isSelected && isGameBoy -> Color(0xFF9BBC0F)
                                isSelected && isMonochrome -> Color.White
                                isSelected -> theme.primaryColor
                                isGameBoy -> Color(0xFF0F380F).copy(alpha = 0.72f)
                                else -> theme.textColorSecondary.copy(alpha = 0.80f)
                            }
                            val contentColor by animateColorAsState(
                                targetValue = targetContentColor,
                                animationSpec = tween(180),
                                label = "NavColor_${tab.name}"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(capsuleShape)
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        if (isLocked) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scope.launch {
                                                lockShakeOffset.animateTo(8f, tween(40))
                                                lockShakeOffset.animateTo(-8f, tween(40))
                                                lockShakeOffset.animateTo(5f, tween(40))
                                                lockShakeOffset.animateTo(0f, tween(40))
                                            }
                                            onLockedTabTap()
                                        } else {
                                            onTabSelected(tab)
                                        }
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(
                                        imageVector = if (isSelected) tab.icon else tab.unselectedIcon,
                                        contentDescription = tab.localizedTitle(),
                                        tint = contentColor,
                                        modifier = Modifier
                                            .size(if (tabs.size >= 5) 21.dp else 22.dp)
                                            .graphicsLayer {
                                                val sc = if (isLocked) 0.94f else iconScaleState.value
                                                scaleX = sc
                                                scaleY = sc
                                                translationY = if (isLocked) 0f else iconLiftState.value.toPx()
                                            }
                                    )
                                    if (isLocked) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = Color(0xFFD82E58),
                                            modifier = Modifier
                                                .size(10.dp)
                                                .offset(x = 4.dp, y = (-2).dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tab.localizedTitle(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (tabs.size >= 5) 10.sp else 11.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        fontFamily = customization.fontFamily,
                                        letterSpacing = if (isSelected && tabs.size < 5) 0.25.sp else 0.sp
                                    ),
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
