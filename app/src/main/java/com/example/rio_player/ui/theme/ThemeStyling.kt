package com.example.rio_player.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import java.util.EnumMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class TextureType {
    NONE, N64_CRT_POLYGON, GAMEBOY_LCD, CASSETTE_TAPE, KRIX_OTTER_BLUE_NEON, KRIS_DEV_CYBER_NEON, MICH_DEV_SYNTH_NEON, TITO_DEV_STARLIGHT_PINK, JOEL_DEV_GARNET_COWS, KRIX_OTTER_RIVER, KRIX_RIOLU_AURA, TITOX_RED_PANDA_FOREST, KRIX_FOX_FIRE, MICHX_MONOCHROME_BW, ANGX_DELTARUNE_FOUNTAIN, CHRISTMAS_WINTER_NIGHT
}

@Immutable
data class ThemeCustomization(
    val cardShape: CornerBasedShape,
    val borderWidth: Dp,
    val borderColor: Color?,
    val fontFamily: FontFamily,
    val showScanlines: Boolean,
    val showBevel: Boolean,
    val textureOverlayType: TextureType
)

private val DEFAULT_THEME_CUSTOMIZATION = ThemeCustomization(
    cardShape = RoundedCornerShape(16.dp),
    borderWidth = 0.dp,
    borderColor = null,
    fontFamily = FontFamily.Default,
    showScanlines = false,
    showBevel = false,
    textureOverlayType = TextureType.NONE
)

// Pre-allocated customization singletons per theme (eliminates per-row RoundedCornerShape & object churn!)
private val THEME_CUSTOMIZATION_CACHE: EnumMap<PlayerThemeOption, ThemeCustomization> = EnumMap<PlayerThemeOption, ThemeCustomization>(PlayerThemeOption::class.java).apply {
    put(PlayerThemeOption.ANGX_DELTARUNE, ThemeCustomization(RoundedCornerShape(4.dp), 2.dp, Color(0xFF29B6F6), FontFamily.Monospace, true, true, TextureType.ANGX_DELTARUNE_FOUNTAIN))
    put(PlayerThemeOption.CHRISTMAS_NOEL, ThemeCustomization(RoundedCornerShape(18.dp), 1.8.dp, Color(0xFFFFD54F), FontFamily.SansSerif, false, true, TextureType.CHRISTMAS_WINTER_NIGHT))
    put(PlayerThemeOption.KRIX_FOX, ThemeCustomization(RoundedCornerShape(20.dp), 2.dp, Color(0xFFFF6F00), FontFamily.SansSerif, true, true, TextureType.KRIX_FOX_FIRE))
    put(PlayerThemeOption.TITOX_RED_PANDA, ThemeCustomization(RoundedCornerShape(20.dp), 2.dp, Color(0xFFFF6D00), FontFamily.SansSerif, true, true, TextureType.TITOX_RED_PANDA_FOREST))
    put(PlayerThemeOption.KRIX_OTTER_BLUE, ThemeCustomization(RoundedCornerShape(20.dp), 2.dp, Color(0xFF1E84FF), FontFamily.SansSerif, true, true, TextureType.KRIX_OTTER_BLUE_NEON))
    put(PlayerThemeOption.KRIX_OTTER, ThemeCustomization(RoundedCornerShape(20.dp), 2.dp, Color(0xFFFFD54F), FontFamily.SansSerif, true, true, TextureType.KRIX_OTTER_RIVER))
    put(PlayerThemeOption.KRIX_RIOLU, ThemeCustomization(RoundedCornerShape(18.dp), 2.dp, Color(0xFF00E5FF), FontFamily.SansSerif, true, true, TextureType.KRIX_RIOLU_AURA))
    put(PlayerThemeOption.NINTENDO_64, ThemeCustomization(RoundedCornerShape(8.dp), 2.dp, Color(0xFFFFC107), FontFamily.Default, true, true, TextureType.N64_CRT_POLYGON))
    put(PlayerThemeOption.GAME_BOY_8BIT, ThemeCustomization(RoundedCornerShape(4.dp), 2.dp, Color(0xFF306230), FontFamily.Monospace, true, false, TextureType.GAMEBOY_LCD))
    put(PlayerThemeOption.CASSETTE_VINTAGE, ThemeCustomization(RoundedCornerShape(12.dp), 2.dp, Color(0xFF8D6E63), FontFamily.Serif, false, true, TextureType.CASSETTE_TAPE))
    put(PlayerThemeOption.MICHX_MONOCHROME, ThemeCustomization(RoundedCornerShape(12.dp), 2.dp, Color(0xFFFFFFFF), FontFamily.Monospace, true, true, TextureType.MICHX_MONOCHROME_BW))
    put(PlayerThemeOption.MICHX_NEON_PURPLE, ThemeCustomization(RoundedCornerShape(14.dp), 2.dp, Color(0xFFD500F9), FontFamily.Monospace, true, true, TextureType.NONE))
    put(PlayerThemeOption.DEV_MICH, ThemeCustomization(RoundedCornerShape(16.dp), 2.dp, Color(0xFFE040FB), FontFamily.Monospace, true, true, TextureType.MICH_DEV_SYNTH_NEON))
    put(PlayerThemeOption.DEV_KRIS, ThemeCustomization(RoundedCornerShape(16.dp), 2.dp, Color(0xFF00D4FF), FontFamily.Monospace, true, true, TextureType.KRIS_DEV_CYBER_NEON))
    put(PlayerThemeOption.DEV_TITO, ThemeCustomization(RoundedCornerShape(16.dp), 2.dp, Color(0xFFFFA6C9), FontFamily.Monospace, true, true, TextureType.TITO_DEV_STARLIGHT_PINK))
    put(PlayerThemeOption.DEV_JOEL, ThemeCustomization(RoundedCornerShape(16.dp), 2.dp, Color(0xFFE5395B), FontFamily.Monospace, true, true, TextureType.JOEL_DEV_GARNET_COWS))
}

fun PlayerThemeOption.getCustomization(): ThemeCustomization {
    return THEME_CUSTOMIZATION_CACHE[this] ?: DEFAULT_THEME_CUSTOMIZATION
}

@Composable
fun PlayerThemeOption.getSwitchColors(): SwitchColors {
    return when (this) {
        PlayerThemeOption.KRIX_OTTER_BLUE -> SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Color(0xFF1E84FF),
            checkedBorderColor = Color(0xFF00C2FF),
            uncheckedThumbColor = Color(0xFF7EB8FF),
            uncheckedTrackColor = Color(0xFF0A152B),
            uncheckedBorderColor = Color(0xFF1E84FF).copy(alpha = 0.45f)
        )
        PlayerThemeOption.DEV_KRIS -> SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF020714),
            checkedTrackColor = Color(0xFF00D4FF),
            checkedBorderColor = Color(0xFF7CE8FF),
            uncheckedThumbColor = Color(0xFF7CC4FF),
            uncheckedTrackColor = Color(0xFF07152B),
            uncheckedBorderColor = Color(0xFF1A75FF).copy(alpha = 0.65f)
        )
        PlayerThemeOption.MICHX_MONOCHROME -> SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF141414),
            checkedTrackColor = Color.White,
            checkedBorderColor = Color.White,
            uncheckedThumbColor = Color(0xFFB0B0B0),
            uncheckedTrackColor = Color(0xFF242424),
            uncheckedBorderColor = Color(0xFF555555)
        )
        PlayerThemeOption.MICHX_NEON_PURPLE -> SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Color(0xFFD500F9),
            checkedBorderColor = Color(0xFFD500F9),
            uncheckedThumbColor = Color(0xFFEA80FC),
            uncheckedTrackColor = Color(0xFF1E0A38),
            uncheckedBorderColor = Color(0xFFEA80FC).copy(alpha = 0.4f)
        )
        PlayerThemeOption.DEV_MICH -> SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF0A0216),
            checkedTrackColor = Color(0xFFE040FB),
            checkedBorderColor = Color(0xFFFF80FF),
            uncheckedThumbColor = Color(0xFFE699FF),
            uncheckedTrackColor = Color(0xFF17072E),
            uncheckedBorderColor = Color(0xFF7C4DFF).copy(alpha = 0.65f)
        )
        PlayerThemeOption.DEV_TITO -> SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF140710),
            checkedTrackColor = Color(0xFFFFA6C9),
            checkedBorderColor = Color(0xFFFFD6E8),
            uncheckedThumbColor = Color(0xFFFFB8D2),
            uncheckedTrackColor = Color(0xFF230E1C),
            uncheckedBorderColor = Color(0xFFF48FB1).copy(alpha = 0.65f)
        )
        PlayerThemeOption.DEV_JOEL -> SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF140508),
            checkedTrackColor = Color(0xFFE5395B),
            checkedBorderColor = Color(0xFFFF8FA3),
            uncheckedThumbColor = Color(0xFFFF9EB0),
            uncheckedTrackColor = Color(0xFF240A10),
            uncheckedBorderColor = Color(0xFFB8173D).copy(alpha = 0.68f)
        )
        PlayerThemeOption.CHRISTMAS_NOEL -> SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF071412),
            checkedTrackColor = Color(0xFFFFD54F),
            checkedBorderColor = Color(0xFFE53935),
            uncheckedThumbColor = Color(0xFFFFE0A3),
            uncheckedTrackColor = Color(0xFF102420),
            uncheckedBorderColor = Color(0xFF2E7D32).copy(alpha = 0.75f)
        )
        PlayerThemeOption.GAME_BOY_8BIT -> SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF0F380F),
            checkedTrackColor = Color(0xFF9BBC0F),
            checkedBorderColor = Color(0xFF8BAC0F),
            uncheckedThumbColor = Color(0xFF8BAC0F),
            uncheckedTrackColor = Color(0xFF306230),
            uncheckedBorderColor = Color(0xFF0F380F)
        )
        else -> SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = this.primaryColor,
            checkedBorderColor = this.primaryColor,
            uncheckedThumbColor = this.textColorSecondary,
            uncheckedTrackColor = this.cardContainerColor,
            uncheckedBorderColor = this.textColorSecondary.copy(alpha = 0.4f)
        )
    }
}

/**
 * Rasterizes static vector/gradient background layers ONCE into a scaled [ImageBitmap] inside
 * [drawWithCache], replacing 200+ stroked paths or full-screen radial fragment shaders with a single
 * ~0.15ms GPU textured quad per frame.
 */
private fun CacheDrawScope.bakeLayerToImageBitmap(
    scaleFactor: Float,
    block: DrawScope.() -> Unit
): ImageBitmap? {
    if (size.width <= 1f || size.height <= 1f) return null
    val w = (size.width * scaleFactor).roundToInt().coerceAtLeast(1)
    val h = (size.height * scaleFactor).roundToInt().coerceAtLeast(1)
    val bmp = ImageBitmap(w, h, ImageBitmapConfig.Argb8888)
    val canvas = Canvas(bmp)
    val drawScope = CanvasDrawScope()
    drawScope.draw(
        density = this,
        layoutDirection = layoutDirection,
        canvas = canvas,
        size = Size(w.toFloat(), h.toFloat())
    ) {
        block()
    }
    return bmp
}

/**
 * Custom Modifier for drawing retro scanlines baked ONCE into a tiny 4px-wide texture strip (~20 KB!)
 * stretched horizontally in 1 GPU quad (~0.05ms) instead of 200+ stroked vector lines per frame.
 */
fun Modifier.retroScanlines(
    enabled: Boolean,
    lineColor: Color = Color.Black.copy(alpha = 0.15f),
    lineSpacingPx: Float = 12f
): Modifier = if (!enabled) this else this.drawWithCache {
    val safeStep = lineSpacingPx.coerceAtLeast(4f)
    val dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
    val stripHeight = dstSize.height.coerceAtMost(2400).coerceAtLeast(1)
    val stripScaleY = stripHeight.toFloat() / dstSize.height.toFloat()
    val stripBmp = if (size.width > 1f && size.height > 1f) {
        val bmp = ImageBitmap(4, stripHeight, ImageBitmapConfig.Argb8888)
        val canvas = Canvas(bmp)
        val drawScope = CanvasDrawScope()
        drawScope.draw(
            density = this,
            layoutDirection = layoutDirection,
            canvas = canvas,
            size = Size(4f, stripHeight.toFloat())
        ) {
            var y = 0f
            val scaledStep = (safeStep * stripScaleY).coerceAtLeast(2f)
            val lineH = (2f * stripScaleY).coerceAtLeast(1f)
            while (y < stripHeight.toFloat()) {
                drawRect(color = lineColor, topLeft = Offset(0f, y), size = Size(4f, lineH))
                y += scaledStep
            }
        }
        bmp
    } else null

    onDrawWithContent {
        drawContent()
        if (stripBmp != null) {
            drawImage(image = stripBmp, dstSize = dstSize, filterQuality = FilterQuality.None)
        }
    }
}

/**
 * Draws static diagonal neon beams baked ONCE into a half-res texture (~0.15ms single GPU quad).
 */
private fun Modifier.cachedDiagonalBeams(
    color: Color,
    stepPx: Float,
    strokeWidth: Float = 3f
): Modifier = this.drawWithCache {
    val safeStep = stepPx.coerceAtLeast(12f)
    val dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
    val fullW = size.width
    val fullH = size.height
    val bakedBeams = bakeLayerToImageBitmap(scaleFactor = 0.5f) {
        val beamsPath = Path().apply {
            var x = -fullH
            val limit = fullW + fullH
            while (x < limit) {
                moveTo(x, 0f)
                lineTo(x + fullH, fullH)
                x += safeStep
            }
        }
        drawPath(path = beamsPath, color = color, style = Stroke(width = strokeWidth))
    }
    onDrawBehind {
        if (bakedBeams != null) {
            drawImage(image = bakedBeams, dstSize = dstSize, filterQuality = FilterQuality.Low)
        }
    }
}

private val KRIS_TRACK_COLUMNS = floatArrayOf(0.14f, 0.38f, 0.66f, 0.88f)
private val STAR5_UNIT_COS = FloatArray(10) { i -> cos((-90.0 + i * 36.0) * PI / 180.0).toFloat() }
private val STAR5_UNIT_SIN = FloatArray(10) { i -> sin((-90.0 + i * 36.0) * PI / 180.0).toFloat() }
private val ANGX_PALETTE = arrayOf(
    Color(0xFF29B6F6), // Azul
    Color(0xFFFFD600), // Amarillo
    Color(0xFFFF4DA6), // Rosa
    Color(0xFF00E676)  // Verde
)

/**
 * Exclusive Dynamic Pure Neon Blue Cyber-HUD Aurora Background Overlay for Kris Dev Theme.
 * Heavy full-screen layers (radial auras, coordinate grid, diagonal beams, scanlines) live in
 * static hardware-cached sibling layers so Skia NEVER re-rasterizes them per frame!
 * Only the lightweight moving pulses/scanline/particles redraw per frame.
 */
@Composable
fun KrisDevNeonBackgroundOverlay(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "KrisDevCyberNeonAnim")
    val pulseAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "KrisDevPulseAlpha"
    )
    val driftPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(7600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "KrisDevDriftPhase"
    )
    val scanSweepState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "KrisDevScanSweep"
    )
    val circuitPulseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "KrisDevCircuitPulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF020714))
    ) {
        // Layer 1: Pre-baked 1/4-res bilinear radial auras (~0.6 MB texture, 0 radial shaders per frame!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedAuras = bakeLayerToImageBitmap(scaleFactor = 0.25f) {
                        val auraTopLeft = Brush.radialGradient(
                            colors = listOf(Color(0xFF1A75FF).copy(alpha = 0.42f), Color(0xFF00C8FF).copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(width * 0.20f, height * 0.13f),
                            radius = (width * 0.84f).coerceAtLeast(1f)
                        )
                        val auraBottomRight = Brush.radialGradient(
                            colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.36f), Color(0xFF0066FF).copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(width * 0.82f, height * 0.85f),
                            radius = (width * 0.86f).coerceAtLeast(1f)
                        )
                        val auraCenter = Brush.radialGradient(
                            colors = listOf(Color(0xFF00D4FF).copy(alpha = 0.18f), Color(0xFF0040D8).copy(alpha = 0.10f), Color.Transparent),
                            center = Offset(width * 0.50f, height * 0.47f),
                            radius = (width * 0.64f).coerceAtLeast(1f)
                        )
                        val fullSize = Size(width, height)
                        drawRect(brush = auraTopLeft, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = auraBottomRight, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = auraCenter, topLeft = Offset.Zero, size = fullSize)
                    }
                    onDrawBehind {
                        if (bakedAuras != null) {
                            drawImage(
                                image = bakedAuras,
                                dstSize = dstSize,
                                alpha = pulseAlphaState.value,
                                filterQuality = FilterQuality.Low
                            )
                        }
                    }
                }
        )

        // Layer 2: Pre-baked 1/2-res static HUD grid, crosshairs, brackets, beams & scanlines (1 GPU quad, 0 per-frame vector paths!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedHud = bakeLayerToImageBitmap(scaleFactor = 0.5f) {
                        val gridStep = 88f
                        val gridPathV = Path().apply {
                            var gx = 0f
                            while (gx <= width) {
                                moveTo(gx, 0f)
                                lineTo(gx, height)
                                gx += gridStep
                            }
                        }
                        val gridPathH = Path().apply {
                            var gy = 0f
                            while (gy <= height) {
                                moveTo(0f, gy)
                                lineTo(width, gy)
                                gy += gridStep
                            }
                        }
                        val crossPath = Path().apply {
                            var ix = gridStep
                            var colIdx = 0
                            while (ix < width) {
                                var iy = gridStep
                                var rowIdx = 0
                                while (iy < height) {
                                    if ((colIdx + rowIdx) % 3 == 0) {
                                        moveTo(ix - 5f, iy)
                                        lineTo(ix + 5f, iy)
                                        moveTo(ix, iy - 5f)
                                        lineTo(ix, iy + 5f)
                                    }
                                    iy += gridStep
                                    rowIdx++
                                }
                                ix += gridStep
                                colIdx++
                            }
                        }
                        val beamsPath = Path().apply {
                            var bx = -height
                            val limit = width + height
                            while (bx < limit) {
                                moveTo(bx, 0f)
                                lineTo(bx + height, height)
                                bx += 56f
                            }
                        }
                        val gridStroke = Stroke(width = 1.1f)
                        val crossStroke = Stroke(width = 1.5f)
                        val gridColV = Color(0xFF00C8FF).copy(alpha = 0.048f)
                        val gridColH = Color(0xFF1A75FF).copy(alpha = 0.048f)
                        val crossCol = Color(0xFF00E5FF).copy(alpha = 0.10f)
                        val bracketCol = Color(0xFF00D4FF).copy(alpha = 0.28f)
                        val bracketInset = 18f
                        val bracketArm = 26f
                        val sw = 2.2f

                        drawPath(path = beamsPath, color = Color(0xFF00E5FF).copy(alpha = 0.05f), style = Stroke(width = 2.0f))
                        drawPath(path = gridPathV, color = gridColV, style = gridStroke)
                        drawPath(path = gridPathH, color = gridColH, style = gridStroke)
                        drawPath(path = crossPath, color = crossCol, style = crossStroke)
                        drawLine(bracketCol, Offset(bracketInset, bracketInset), Offset(bracketInset + bracketArm, bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, bracketInset), Offset(bracketInset, bracketInset + bracketArm), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset - bracketArm, bracketInset), Offset(width - bracketInset, bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset, bracketInset), Offset(width - bracketInset, bracketInset + bracketArm), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, height - bracketInset), Offset(bracketInset + bracketArm, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, height - bracketInset - bracketArm), Offset(bracketInset, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset - bracketArm, height - bracketInset), Offset(width - bracketInset, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset, height - bracketInset - bracketArm), Offset(width - bracketInset, height - bracketInset), sw, StrokeCap.Round)
                    }

                    onDrawBehind {
                        if (bakedHud != null) {
                            drawImage(image = bakedHud, dstSize = dstSize, filterQuality = FilterQuality.Low)
                        }
                    }
                }
                .retroScanlines(enabled = true, lineColor = Color(0xFF00D4FF).copy(alpha = 0.05f), lineSpacingPx = 12f)
        )

        // Layer 3: Ultra-light animated layer (only 4 tracks + 1 scanline + 12 tiny dots)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val scanLineBrush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFF00E5FF).copy(alpha = 0.24f),
                            Color(0xFFB8F6FF).copy(alpha = 0.36f),
                            Color(0xFF00E5FF).copy(alpha = 0.24f),
                            Color.Transparent
                        )
                    )
                    onDrawBehind {
                        val width = size.width
                        val height = size.height
                        val driftPhase = driftPhaseState.value
                        val scanSweep = scanSweepState.value
                        val circuitPulse = circuitPulseState.value

                        val tailLen = height * 0.12f
                        for (idx in KRIS_TRACK_COLUMNS.indices) {
                            val tx = width * KRIS_TRACK_COLUMNS[idx]
                            val headY = ((circuitPulse + idx * 0.27f) % 1.25f) * height
                            val startY = (headY - tailLen).coerceAtLeast(0f)
                            val endY = headY.coerceAtMost(height)
                            if (endY > startY) {
                                drawLine(
                                    color = Color(0xFF00E5FF).copy(alpha = 0.28f),
                                    start = Offset(tx, startY),
                                    end = Offset(tx, endY),
                                    strokeWidth = 2.0f,
                                    cap = StrokeCap.Round
                                )
                            }
                            if (headY in 0f..height) {
                                drawCircle(
                                    color = Color(0xFFB8F6FF).copy(alpha = 0.62f),
                                    radius = 2.6f,
                                    center = Offset(tx, headY)
                                )
                            }
                        }

                        val scanY = scanSweep * (height + 140f) - 70f
                        if (scanY in -70f..(height + 70f)) {
                            drawRect(
                                color = Color(0xFF00C8FF).copy(alpha = 0.045f),
                                topLeft = Offset(0f, (scanY - 44f).coerceAtLeast(0f)),
                                size = Size(width, 88f)
                            )
                        }
                        if (scanY in 0f..height) {
                            drawLine(
                                brush = scanLineBrush,
                                start = Offset(0f, scanY),
                                end = Offset(width, scanY),
                                strokeWidth = 1.6f
                            )
                        }

                        for (i in 0 until 12) {
                            val px = width * (((i * 37 + 13) % 94) / 100f + 0.03f)
                            val py = height * ((((i * 53 + 9) % 92) / 100f + 0.04f - driftPhase * 0.03f + 1f) % 1f)
                            val tw = ((sin(driftPhase * 2.0 * PI + i * 1.1) + 1.0) * 0.5).toFloat()
                            val sparkCol = if (i % 3 == 0) Color(0xFFB8F6FF) else if (i % 3 == 1) Color(0xFF00E5FF) else Color(0xFF40A9FF)
                            val r = 1.6f + (i % 3) * 0.9f
                            drawCircle(
                                color = sparkCol.copy(alpha = 0.18f + 0.40f * tw),
                                radius = r,
                                center = Offset(px, py)
                            )
                        }
                    }
                }
        )
    }
}

private fun DrawScope.drawFivePointPartyStar(
    reusablePath: Path,
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color,
    strokeStyle: Stroke? = null
) {
    reusablePath.rewind()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val px = center.x + STAR5_UNIT_COS[i] * r
        val py = center.y + STAR5_UNIT_SIN[i] * r
        if (i == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
    }
    reusablePath.close()
    if (strokeStyle != null) {
        drawPath(path = reusablePath, color = color, style = strokeStyle)
    } else {
        drawPath(path = reusablePath, color = color)
    }
}

private val PARTY_DICE_BORDER_STROKE = Stroke(width = 2.0f)

private fun DrawScope.drawFloatingPartyDice(
    center: Offset,
    cubeSize: Float,
    pips: Int,
    rotationDeg: Float,
    borderColor: Color,
    fillColor: Color,
    pipColor: Color
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val half = cubeSize / 2f
        val topLeft = Offset(center.x - half, center.y - half)
        val radius = CornerRadius(cubeSize * 0.22f, cubeSize * 0.22f)
        val cubeDim = Size(cubeSize, cubeSize)
        drawRoundRect(color = fillColor, topLeft = topLeft, size = cubeDim, cornerRadius = radius)
        drawRoundRect(color = borderColor, topLeft = topLeft, size = cubeDim, cornerRadius = radius, style = PARTY_DICE_BORDER_STROKE)
        val pipR = (cubeSize * 0.085f).coerceAtLeast(1.8f)
        val off = cubeSize * 0.24f
        val cx = center.x
        val cy = center.y
        when (pips) {
            1 -> drawCircle(pipColor, pipR, center)
            3 -> {
                drawCircle(pipColor, pipR, Offset(cx - off, cy - off))
                drawCircle(pipColor, pipR, center)
                drawCircle(pipColor, pipR, Offset(cx + off, cy + off))
            }
            4 -> {
                drawCircle(pipColor, pipR, Offset(cx - off, cy - off))
                drawCircle(pipColor, pipR, Offset(cx + off, cy - off))
                drawCircle(pipColor, pipR, Offset(cx - off, cy + off))
                drawCircle(pipColor, pipR, Offset(cx + off, cy + off))
            }
            5 -> {
                drawCircle(pipColor, pipR, Offset(cx - off, cy - off))
                drawCircle(pipColor, pipR, Offset(cx + off, cy - off))
                drawCircle(pipColor, pipR, center)
                drawCircle(pipColor, pipR, Offset(cx - off, cy + off))
                drawCircle(pipColor, pipR, Offset(cx + off, cy + off))
            }
            else -> {
                drawCircle(pipColor, pipR, Offset(cx - off, cy - off))
                drawCircle(pipColor, pipR, Offset(cx + off, cy - off))
                drawCircle(pipColor, pipR, Offset(cx - off, cy))
                drawCircle(pipColor, pipR, Offset(cx + off, cy))
                drawCircle(pipColor, pipR, Offset(cx - off, cy + off))
                drawCircle(pipColor, pipR, Offset(cx + off, cy + off))
            }
        }
    }
}

private val MICH_BOARD_X_FRACS = floatArrayOf(0.14f, 0.34f, 0.62f, 0.84f, 0.72f, 0.42f, 0.18f, 0.36f, 0.70f)
private val MICH_BOARD_Y_FRACS = floatArrayOf(0.16f, 0.24f, 0.21f, 0.33f, 0.52f, 0.58f, 0.67f, 0.80f, 0.86f)
private val MICH_BOARD_COLORS = arrayOf(
    Color(0xFF29B6F6), Color(0xFFE040FB), Color(0xFFFFD54F), Color(0xFFFF4081),
    Color(0xFF29B6F6), Color(0xFFE040FB), Color(0xFFFF4081), Color(0xFFFFD54F), Color(0xFF29B6F6)
)
private val MICH_BOARD_KINDS = intArrayOf(0, 2, 3, 1, 0, 2, 1, 3, 0)
private val MICH_SPACE_STROKE = Stroke(width = 2.2f)
private val MICH_VINYL_STROKE = Stroke(width = 1.6f)

/**
 * Exclusive Dynamic Purple Neon Vinyl + Festive Party Board Background Overlay for Mich Dev Theme.
 * Heavy full-screen layers (radial auras, vinyl grooves, dotted board tracks, scanlines) live in
 * static hardware-cached layers so Skia NEVER re-rasterizes them per frame!
 */
@Composable
fun MichDevNeonBackgroundOverlay(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "MichDevPartyVinylAnim")
    val pulseAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "MichDevPulseAlpha"
    )
    val driftPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(7800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "MichDevDriftPhase"
    )
    val starPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "MichDevStarPhase"
    )
    val starPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0216))
    ) {
        // Layer 1: Pre-baked 1/4-res bilinear radial auras (~0.6 MB texture, 0 radial shaders per frame!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedAuras = bakeLayerToImageBitmap(scaleFactor = 0.25f) {
                        val auraTopLeft = Brush.radialGradient(
                            colors = listOf(Color(0xFFD500F9).copy(alpha = 0.42f), Color(0xFFE040FB).copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(width * 0.21f, height * 0.13f),
                            radius = (width * 0.84f).coerceAtLeast(1f)
                        )
                        val auraBottomRight = Brush.radialGradient(
                            colors = listOf(Color(0xFF7C4DFF).copy(alpha = 0.40f), Color(0xFFFF2E97).copy(alpha = 0.15f), Color.Transparent),
                            center = Offset(width * 0.81f, height * 0.85f),
                            radius = (width * 0.86f).coerceAtLeast(1f)
                        )
                        val auraGold = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFD54F).copy(alpha = 0.22f), Color(0xFFE040FB).copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(width * 0.53f, height * 0.39f),
                            radius = (width * 0.56f).coerceAtLeast(1f)
                        )
                        val fullSize = Size(width, height)
                        drawRect(brush = auraTopLeft, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = auraBottomRight, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = auraGold, topLeft = Offset.Zero, size = fullSize)
                    }
                    onDrawBehind {
                        if (bakedAuras != null) {
                            drawImage(
                                image = bakedAuras,
                                dstSize = dstSize,
                                alpha = pulseAlphaState.value,
                                filterQuality = FilterQuality.Low
                            )
                        }
                    }
                }
        )

        // Layer 2: Pre-baked 1/2-res static vinyl grooves, board dots, corner brackets & scanlines (1 GPU quad!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedBoard = bakeLayerToImageBitmap(scaleFactor = 0.5f) {
                        val vinylCornerA = Offset(width * 0.96f, height * 0.14f)
                        val vinylCornerB = Offset(width * 0.04f, height * 0.86f)
                        val spaceOffsets = Array(MICH_BOARD_X_FRACS.size) { i ->
                            Offset(width * MICH_BOARD_X_FRACS[i], height * MICH_BOARD_Y_FRACS[i])
                        }
                        val dotCol = Color(0xFFEA80FC).copy(alpha = 0.13f)
                        val bracketCol = Color(0xFFE040FB).copy(alpha = 0.32f)
                        val cornerStarCol = Color(0xFFFFD54F).copy(alpha = 0.44f)
                        val bracketInset = 18f
                        val bracketArm = 26f
                        val sw = 2.2f
                        val staticStarPath = Path()

                        for (g in 1..6) {
                            val colA = if (g % 2 == 0) Color(0xFFE040FB) else Color(0xFF7C4DFF)
                            val colB = if (g % 2 == 0) Color(0xFF7C4DFF) else Color(0xFFE040FB)
                            drawCircle(color = colA.copy(alpha = 0.075f), radius = width * (0.14f + g * 0.05f), center = vinylCornerA, style = MICH_VINYL_STROKE)
                            drawCircle(color = colB.copy(alpha = 0.070f), radius = width * (0.16f + g * 0.052f), center = vinylCornerB, style = MICH_VINYL_STROKE)
                        }
                        for (i in 0 until spaceOffsets.lastIndex) {
                            val a = spaceOffsets[i]
                            val b = spaceOffsets[i + 1]
                            for (d in 1 until 6) {
                                val frac = d / 6f
                                drawCircle(
                                    color = dotCol,
                                    radius = 2.6f,
                                    center = Offset(a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac)
                                )
                            }
                        }
                        drawLine(bracketCol, Offset(bracketInset, bracketInset), Offset(bracketInset + bracketArm, bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, bracketInset), Offset(bracketInset, bracketInset + bracketArm), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset - bracketArm, bracketInset), Offset(width - bracketInset, bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset, bracketInset), Offset(width - bracketInset, bracketInset + bracketArm), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, height - bracketInset), Offset(bracketInset + bracketArm, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, height - bracketInset - bracketArm), Offset(bracketInset, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset - bracketArm, height - bracketInset), Offset(width - bracketInset, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset, height - bracketInset - bracketArm), Offset(width - bracketInset, height - bracketInset), sw, StrokeCap.Round)

                        drawFivePointPartyStar(staticStarPath, Offset(bracketInset + 7f, bracketInset + 7f), 4.5f, 2.1f, cornerStarCol)
                        drawFivePointPartyStar(staticStarPath, Offset(width - bracketInset - 7f, bracketInset + 7f), 4.5f, 2.1f, cornerStarCol)
                        drawFivePointPartyStar(staticStarPath, Offset(bracketInset + 7f, height - bracketInset - 7f), 4.5f, 2.1f, cornerStarCol)
                        drawFivePointPartyStar(staticStarPath, Offset(width - bracketInset - 7f, height - bracketInset - 7f), 4.5f, 2.1f, cornerStarCol)
                    }

                    onDrawBehind {
                        if (bakedBoard != null) {
                            drawImage(image = bakedBoard, dstSize = dstSize, filterQuality = FilterQuality.Low)
                        }
                    }
                }
                .retroScanlines(enabled = true, lineColor = Color(0xFFE040FB).copy(alpha = 0.05f), lineSpacingPx = 12f)
        )

        // Layer 3: Lightweight animated board spaces, 3 floating dice & 12 tiny stars
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val spaceOffsets = Array(MICH_BOARD_X_FRACS.size) { i ->
                        Offset(width * MICH_BOARD_X_FRACS[i], height * MICH_BOARD_Y_FRACS[i])
                    }
                    onDrawBehind {
                        val driftPhase = driftPhaseState.value
                        val starPhase = starPhaseState.value

                        for (idx in spaceOffsets.indices) {
                            val pos = spaceOffsets[idx]
                            val spaceColor = MICH_BOARD_COLORS[idx]
                            val kind = MICH_BOARD_KINDS[idx]
                            val spacePulse = ((sin(starPhase * 2.0 * PI + idx * 0.8) + 1.0) * 0.5).toFloat()
                            val spaceR = if (kind == 3) 20f else 15f
                            drawCircle(color = spaceColor.copy(alpha = 0.10f + 0.06f * spacePulse), radius = spaceR, center = pos)
                            drawCircle(color = spaceColor.copy(alpha = 0.24f + 0.12f * spacePulse), radius = spaceR, center = pos, style = MICH_SPACE_STROKE)
                            if (kind == 3) {
                                drawFivePointPartyStar(
                                    reusablePath = starPath,
                                    center = pos,
                                    outerRadius = 9.5f,
                                    innerRadius = 4.4f,
                                    color = Color(0xFFFFE082).copy(alpha = 0.34f + 0.18f * spacePulse)
                                )
                            } else {
                                drawCircle(color = Color.White.copy(alpha = 0.18f), radius = 3.5f, center = pos)
                            }
                        }

                        val sinDrift = sin(driftPhase * PI).toFloat()
                        val rotShift = (driftPhase - 0.5f) * 14f
                        drawFloatingPartyDice(
                            center = Offset(width * 0.84f, height * (0.18f + 0.015f * sinDrift)),
                            cubeSize = 34f,
                            pips = 5,
                            rotationDeg = 14f + rotShift,
                            borderColor = Color(0xFFFFD54F).copy(alpha = 0.30f),
                            fillColor = Color(0xFF1F083D).copy(alpha = 0.24f),
                            pipColor = Color(0xFFFFE082).copy(alpha = 0.38f)
                        )
                        drawFloatingPartyDice(
                            center = Offset(width * 0.15f, height * (0.44f - 0.018f * sinDrift)),
                            cubeSize = 30f,
                            pips = 3,
                            rotationDeg = -16f + rotShift,
                            borderColor = Color(0xFFE040FB).copy(alpha = 0.30f),
                            fillColor = Color(0xFF1F083D).copy(alpha = 0.24f),
                            pipColor = Color(0xFFFF80FF).copy(alpha = 0.38f)
                        )
                        drawFloatingPartyDice(
                            center = Offset(width * 0.86f, height * (0.72f + 0.016f * sinDrift)),
                            cubeSize = 36f,
                            pips = 6,
                            rotationDeg = 14f + rotShift,
                            borderColor = Color(0xFFE040FB).copy(alpha = 0.30f),
                            fillColor = Color(0xFF1F083D).copy(alpha = 0.24f),
                            pipColor = Color(0xFFFF80FF).copy(alpha = 0.38f)
                        )

                        for (i in 0 until 12) {
                            val px = width * (((i * 37 + 19) % 92) / 100f + 0.04f)
                            val py = height * ((((i * 53 + 11) % 90) / 100f + 0.05f - driftPhase * 0.025f + 1f) % 1f)
                            val tw = ((sin(starPhase * 2.0 * PI + i * 1.15) + 1.0) * 0.5).toFloat()
                            if (i % 3 == 0) {
                                val starCol = if (i % 2 == 0) Color(0xFFFFD54F) else Color(0xFFFF80FF)
                                drawFivePointPartyStar(
                                    reusablePath = starPath,
                                    center = Offset(px, py),
                                    outerRadius = 5.5f + 3.0f * tw,
                                    innerRadius = 2.6f + 1.3f * tw,
                                    color = starCol.copy(alpha = 0.20f + 0.32f * tw)
                                )
                            } else {
                                val confettiCol = when (i % 4) {
                                    0 -> Color(0xFFE040FB)
                                    1 -> Color(0xFFFFD54F)
                                    2 -> Color(0xFF7C4DFF)
                                    else -> Color(0xFFFF4081)
                                }
                                drawCircle(
                                    color = confettiCol.copy(alpha = 0.18f + 0.34f * tw),
                                    radius = 2.0f + (i % 3) * 0.8f,
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }
                }
        )
    }
}

/**
 * Exclusive Dynamic Pastel Pink & Starlight Red Panda Background Overlay for Tito Dev Theme.
 * Inspired by Mich Dev's festive silhouette, replacing floating dice with radiant rotating celestial stars!
 * Pre-baked 1/4-res radial auras + 1/2-res constellation/vinyl backdrop = < 0.4ms GPU per frame.
 */
private val TITO_STAR_X_FRACS = floatArrayOf(0.14f, 0.36f, 0.64f, 0.86f, 0.22f, 0.50f, 0.78f)
private val TITO_STAR_Y_FRACS = floatArrayOf(0.18f, 0.27f, 0.22f, 0.34f, 0.62f, 0.70f, 0.78f)
private val TITO_STAR_COLORS = arrayOf(
    Color(0xFFFFB6D0),
    Color(0xFFFFD6E8),
    Color(0xFFFFE5B4),
    Color(0xFFF48FB1),
    Color(0xFFFFC1E3),
    Color(0xFFFFD6E8),
    Color(0xFFFFA6C9)
)
private val TITO_VINYL_STROKE = Stroke(width = 1.3f)
private val TITO_STAR_RING_STROKE = Stroke(width = 1.8f)

private fun DrawScope.drawCelestialFloatingStar(
    reusablePath: Path,
    center: Offset,
    outerRadius: Float,
    rotationDeg: Float,
    glowColor: Color,
    fillColor: Color,
    coreColor: Color
) {
    // Soft luminous halo behind the star
    drawCircle(color = glowColor, radius = outerRadius * 1.45f, center = center)
    drawCircle(color = fillColor.copy(alpha = fillColor.alpha * 0.65f), radius = outerRadius * 1.05f, center = center, style = TITO_STAR_RING_STROKE)

    rotate(degrees = rotationDeg, pivot = center) {
        drawFivePointPartyStar(
            reusablePath = reusablePath,
            center = center,
            outerRadius = outerRadius,
            innerRadius = outerRadius * 0.46f,
            color = fillColor
        )
        drawFivePointPartyStar(
            reusablePath = reusablePath,
            center = center,
            outerRadius = outerRadius * 0.56f,
            innerRadius = outerRadius * 0.25f,
            color = coreColor
        )
    }
}

@Composable
fun TitoDevStarlightBackgroundOverlay(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "TitoDevStarlightAnim")
    val pulseAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "TitoDevPulseAlpha"
    )
    val driftPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(8200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "TitoDevDriftPhase"
    )
    val starPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "TitoDevStarPhase"
    )
    val starPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF140710))
    ) {
        // Layer 1: Pre-baked 1/4-res pastel sakura & rose-gold radial auras (~0.6 MB, 0 shaders/frame!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedAuras = bakeLayerToImageBitmap(scaleFactor = 0.25f) {
                        val auraTopLeft = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFA6C9).copy(alpha = 0.42f), Color(0xFFF48FB1).copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(width * 0.20f, height * 0.14f),
                            radius = (width * 0.85f).coerceAtLeast(1f)
                        )
                        val auraBottomRight = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF85B8).copy(alpha = 0.36f), Color(0xFFFFD6E8).copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(width * 0.82f, height * 0.84f),
                            radius = (width * 0.88f).coerceAtLeast(1f)
                        )
                        val auraChampagne = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFE5B4).copy(alpha = 0.20f), Color(0xFFFFA6C9).copy(alpha = 0.12f), Color.Transparent),
                            center = Offset(width * 0.52f, height * 0.42f),
                            radius = (width * 0.58f).coerceAtLeast(1f)
                        )
                        val fullSize = Size(width, height)
                        drawRect(brush = auraTopLeft, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = auraBottomRight, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = auraChampagne, topLeft = Offset.Zero, size = fullSize)
                    }
                    onDrawBehind {
                        if (bakedAuras != null) {
                            drawImage(
                                image = bakedAuras,
                                dstSize = dstSize,
                                alpha = pulseAlphaState.value,
                                filterQuality = FilterQuality.Low
                            )
                        }
                    }
                }
        )

        // Layer 2: Pre-baked 1/2-res static vinyl grooves, constellation lines, corner brackets & sakura scanlines
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedConstellation = bakeLayerToImageBitmap(scaleFactor = 0.5f) {
                        val vinylCornerA = Offset(width * 0.96f, height * 0.14f)
                        val vinylCornerB = Offset(width * 0.04f, height * 0.86f)
                        val starNodes = Array(TITO_STAR_X_FRACS.size) { i ->
                            Offset(width * TITO_STAR_X_FRACS[i], height * TITO_STAR_Y_FRACS[i])
                        }
                        val dotCol = Color(0xFFFFD6E8).copy(alpha = 0.14f)
                        val bracketCol = Color(0xFFFFA6C9).copy(alpha = 0.36f)
                        val cornerStarCol = Color(0xFFFFE5B4).copy(alpha = 0.50f)
                        val bracketInset = 18f
                        val bracketArm = 26f
                        val sw = 2.2f
                        val staticStarPath = Path()

                        for (g in 1..6) {
                            val colA = if (g % 2 == 0) Color(0xFFFFA6C9) else Color(0xFFFFD6E8)
                            val colB = if (g % 2 == 0) Color(0xFFF48FB1) else Color(0xFFFFB6D0)
                            drawCircle(color = colA.copy(alpha = 0.075f), radius = width * (0.14f + g * 0.05f), center = vinylCornerA, style = TITO_VINYL_STROKE)
                            drawCircle(color = colB.copy(alpha = 0.070f), radius = width * (0.16f + g * 0.052f), center = vinylCornerB, style = TITO_VINYL_STROKE)
                        }
                        // Dotted pastel constellation connecting lines
                        for (i in 0 until starNodes.lastIndex) {
                            val a = starNodes[i]
                            val b = starNodes[i + 1]
                            for (d in 1 until 6) {
                                val frac = d / 6f
                                drawCircle(
                                    color = dotCol,
                                    radius = 2.4f,
                                    center = Offset(a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac)
                                )
                            }
                        }
                        drawLine(bracketCol, Offset(bracketInset, bracketInset), Offset(bracketInset + bracketArm, bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, bracketInset), Offset(bracketInset, bracketInset + bracketArm), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset - bracketArm, bracketInset), Offset(width - bracketInset, bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset, bracketInset), Offset(width - bracketInset, bracketInset + bracketArm), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, height - bracketInset), Offset(bracketInset + bracketArm, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, height - bracketInset - bracketArm), Offset(bracketInset, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset - bracketArm, height - bracketInset), Offset(width - bracketInset, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset, height - bracketInset - bracketArm), Offset(width - bracketInset, height - bracketInset), sw, StrokeCap.Round)

                        drawFivePointPartyStar(staticStarPath, Offset(bracketInset + 7f, bracketInset + 7f), 5.0f, 2.2f, cornerStarCol)
                        drawFivePointPartyStar(staticStarPath, Offset(width - bracketInset - 7f, bracketInset + 7f), 5.0f, 2.2f, cornerStarCol)
                        drawFivePointPartyStar(staticStarPath, Offset(bracketInset + 7f, height - bracketInset - 7f), 5.0f, 2.2f, cornerStarCol)
                        drawFivePointPartyStar(staticStarPath, Offset(width - bracketInset - 7f, height - bracketInset - 7f), 5.0f, 2.2f, cornerStarCol)
                    }
                    onDrawBehind {
                        if (bakedConstellation != null) {
                            drawImage(image = bakedConstellation, dstSize = dstSize, filterQuality = FilterQuality.Low)
                        }
                    }
                }
                .retroScanlines(enabled = true, lineColor = Color(0xFFFFA6C9).copy(alpha = 0.045f), lineSpacingPx = 12f)
        )

        // Layer 3: Animated constellation nodes, 3 large radiant floating celestial STARS (replacing dice!), & twinkling stardust
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val starNodes = Array(TITO_STAR_X_FRACS.size) { i ->
                        Offset(width * TITO_STAR_X_FRACS[i], height * TITO_STAR_Y_FRACS[i])
                    }
                    onDrawBehind {
                        val driftPhase = driftPhaseState.value
                        val starPhase = starPhaseState.value

                        // Soft glowing constellation star medallions
                        for (idx in starNodes.indices) {
                            val pos = starNodes[idx]
                            val nodeCol = TITO_STAR_COLORS[idx]
                            val tw = ((sin(starPhase * 2.0 * PI + idx * 0.85) + 1.0) * 0.5).toFloat()
                            val r = if (idx % 3 == 0) 17f else 12f
                            drawCircle(color = nodeCol.copy(alpha = 0.09f + 0.06f * tw), radius = r, center = pos)
                            drawCircle(color = nodeCol.copy(alpha = 0.22f + 0.14f * tw), radius = r, center = pos, style = TITO_STAR_RING_STROKE)
                            drawFivePointPartyStar(
                                reusablePath = starPath,
                                center = pos,
                                outerRadius = if (idx % 3 == 0) 8.5f else 5.8f,
                                innerRadius = if (idx % 3 == 0) 3.8f else 2.6f,
                                color = Color(0xFFFFF0F6).copy(alpha = 0.34f + 0.24f * tw)
                            )
                        }

                        // 3 Floating Radiant Hero Celestial Stars (instead of Mich Dev's dice!)
                        val sinDrift = sin(driftPhase * PI).toFloat()
                        val rotShift = (driftPhase - 0.5f) * 26f
                        val heroPulse = ((sin(starPhase * 2.0 * PI) + 1.0) * 0.5).toFloat()

                        drawCelestialFloatingStar(
                            reusablePath = starPath,
                            center = Offset(width * 0.84f, height * (0.18f + 0.016f * sinDrift)),
                            outerRadius = 21f + 2.5f * heroPulse,
                            rotationDeg = 12f + rotShift,
                            glowColor = Color(0xFFFFA6C9).copy(alpha = 0.14f + 0.08f * heroPulse),
                            fillColor = Color(0xFFFFD6E8).copy(alpha = 0.34f + 0.14f * heroPulse),
                            coreColor = Color(0xFFFFF8FB).copy(alpha = 0.55f + 0.18f * heroPulse)
                        )
                        drawCelestialFloatingStar(
                            reusablePath = starPath,
                            center = Offset(width * 0.15f, height * (0.45f - 0.018f * sinDrift)),
                            outerRadius = 18f + 2.0f * (1f - heroPulse),
                            rotationDeg = -18f - rotShift,
                            glowColor = Color(0xFFFFE5B4).copy(alpha = 0.13f + 0.07f * (1f - heroPulse)),
                            fillColor = Color(0xFFFFB6D0).copy(alpha = 0.32f + 0.14f * (1f - heroPulse)),
                            coreColor = Color(0xFFFFF5E6).copy(alpha = 0.52f + 0.16f * (1f - heroPulse))
                        )
                        drawCelestialFloatingStar(
                            reusablePath = starPath,
                            center = Offset(width * 0.86f, height * (0.72f + 0.015f * sinDrift)),
                            outerRadius = 23f + 2.5f * heroPulse,
                            rotationDeg = 16f + rotShift * 0.8f,
                            glowColor = Color(0xFFF48FB1).copy(alpha = 0.15f + 0.08f * heroPulse),
                            fillColor = Color(0xFFFFC1E3).copy(alpha = 0.34f + 0.14f * heroPulse),
                            coreColor = Color(0xFFFFFFFF).copy(alpha = 0.55f + 0.18f * heroPulse)
                        )

                        // 14 twinkling celestial mini-stars & sakura sparkles drifting upward
                        for (i in 0 until 14) {
                            val px = width * (((i * 37 + 17) % 92) / 100f + 0.04f)
                            val py = height * ((((i * 53 + 13) % 90) / 100f + 0.05f - driftPhase * 0.028f + 1f) % 1f)
                            val tw = ((sin(starPhase * 2.0 * PI + i * 1.1) + 1.0) * 0.5).toFloat()
                            if (i % 2 == 0) {
                                val sCol = if (i % 4 == 0) Color(0xFFFFE5B4) else Color(0xFFFFD6E8)
                                drawFivePointPartyStar(
                                    reusablePath = starPath,
                                    center = Offset(px, py),
                                    outerRadius = 5.2f + 3.2f * tw,
                                    innerRadius = 2.3f + 1.4f * tw,
                                    color = sCol.copy(alpha = 0.22f + 0.36f * tw)
                                )
                            } else {
                                val sparkleCol = when (i % 3) {
                                    0 -> Color(0xFFFFA6C9)
                                    1 -> Color(0xFFFFF0F6)
                                    else -> Color(0xFFF48FB1)
                                }
                                drawCircle(
                                    color = sparkleCol.copy(alpha = 0.20f + 0.36f * tw),
                                    radius = 2.0f + (i % 3) * 0.8f,
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }
                }
        )
    }
}

/**
 * Exclusive Dynamic Garnet / Pomegranate Background Overlay with Cute Floating Vaquitas for Joel Dev Theme.
 * Inspired by Tito Dev's developer aesthetic, rendered in rich pomegranate-garnet tones with animated
 * little cows (vaquitas) replacing every star in the background!
 */
private val JOEL_COW_X_FRACS = floatArrayOf(0.14f, 0.36f, 0.64f, 0.86f, 0.22f, 0.50f, 0.78f)
private val JOEL_COW_Y_FRACS = floatArrayOf(0.18f, 0.27f, 0.22f, 0.34f, 0.62f, 0.70f, 0.78f)
private val JOEL_COW_COLORS = arrayOf(
    Color(0xFFE5395B),
    Color(0xFFFF8FA3),
    Color(0xFFD81B48),
    Color(0xFFFFB3C1),
    Color(0xFFC21842),
    Color(0xFFFF8FA3),
    Color(0xFFE5395B)
)
private val JOEL_VINYL_STROKE = Stroke(width = 1.3f)
private val JOEL_COW_RING_STROKE = Stroke(width = 1.8f)

internal fun DrawScope.drawCuteVaquitaHead(
    center: Offset,
    radius: Float,
    rotationDeg: Float = 0f,
    alpha: Float = 1f,
    showHalo: Boolean = false,
    haloColor: Color = Color(0xFFE5395B)
) {
    val safeAlpha = alpha.coerceIn(0f, 1f)
    if (safeAlpha <= 0.01f || radius <= 0.5f) return

    if (showHalo) {
        drawCircle(
            color = haloColor.copy(alpha = safeAlpha * 0.26f),
            radius = radius * 1.52f,
            center = center
        )
        drawCircle(
            color = Color(0xFFFF8FA3).copy(alpha = safeAlpha * 0.42f),
            radius = radius * 1.14f,
            center = center,
            style = JOEL_COW_RING_STROKE
        )
    }

    rotate(degrees = rotationDeg, pivot = center) {
        val cx = center.x
        val cy = center.y

        val hornColor = Color(0xFFF5E1C0).copy(alpha = safeAlpha)
        val coatColor = Color(0xFFFFF8F2).copy(alpha = safeAlpha)
        val spotColor = Color(0xFF4A0B1C).copy(alpha = safeAlpha)
        val earInnerColor = Color(0xFFFF8FA3).copy(alpha = safeAlpha)
        val snoutColor = Color(0xFFFF9EB0).copy(alpha = safeAlpha)
        val nostrilColor = Color(0xFF6E1028).copy(alpha = safeAlpha)
        val eyeColor = Color(0xFF1C060B).copy(alpha = safeAlpha)

        // Tiny curved horns
        drawOval(
            color = hornColor,
            topLeft = Offset(cx - radius * 0.56f, cy - radius * 0.96f),
            size = Size(radius * 0.30f, radius * 0.48f)
        )
        drawOval(
            color = hornColor,
            topLeft = Offset(cx + radius * 0.26f, cy - radius * 0.96f),
            size = Size(radius * 0.30f, radius * 0.48f)
        )

        // Floppy cow ears (outer cream + rosy inner)
        drawOval(
            color = coatColor,
            topLeft = Offset(cx - radius * 1.16f, cy - radius * 0.44f),
            size = Size(radius * 0.58f, radius * 0.38f)
        )
        drawOval(
            color = earInnerColor,
            topLeft = Offset(cx - radius * 1.04f, cy - radius * 0.36f),
            size = Size(radius * 0.36f, radius * 0.22f)
        )
        drawOval(
            color = coatColor,
            topLeft = Offset(cx + radius * 0.58f, cy - radius * 0.44f),
            size = Size(radius * 0.58f, radius * 0.38f)
        )
        drawOval(
            color = earInnerColor,
            topLeft = Offset(cx + radius * 0.68f, cy - radius * 0.36f),
            size = Size(radius * 0.36f, radius * 0.22f)
        )

        // Rounded creamy-white head
        drawOval(
            color = coatColor,
            topLeft = Offset(cx - radius * 0.68f, cy - radius * 0.72f),
            size = Size(radius * 1.36f, radius * 1.32f)
        )

        // Cute dark-garnet Holstein spots
        drawOval(
            color = spotColor,
            topLeft = Offset(cx - radius * 0.60f, cy - radius * 0.66f),
            size = Size(radius * 0.54f, radius * 0.48f)
        )
        drawOval(
            color = spotColor,
            topLeft = Offset(cx + radius * 0.22f, cy - radius * 0.26f),
            size = Size(radius * 0.42f, radius * 0.44f)
        )

        // Eyes (with sparkle dots when large enough)
        val eyeR = (radius * 0.11f).coerceAtLeast(1.0f)
        drawCircle(color = eyeColor, radius = eyeR, center = Offset(cx - radius * 0.28f, cy - radius * 0.08f))
        drawCircle(color = eyeColor, radius = eyeR, center = Offset(cx + radius * 0.28f, cy - radius * 0.08f))
        if (radius >= 9f) {
            val glintR = (radius * 0.04f).coerceAtLeast(0.7f)
            val glintCol = Color.White.copy(alpha = safeAlpha)
            drawCircle(color = glintCol, radius = glintR, center = Offset(cx - radius * 0.25f, cy - radius * 0.11f))
            drawCircle(color = glintCol, radius = glintR, center = Offset(cx + radius * 0.31f, cy - radius * 0.11f))
        }

        // Wide rosy pomegranate snout
        drawOval(
            color = snoutColor,
            topLeft = Offset(cx - radius * 0.58f, cy + radius * 0.08f),
            size = Size(radius * 1.16f, radius * 0.68f)
        )

        // Cute nostrils
        val nostrilW = (radius * 0.16f).coerceAtLeast(1.1f)
        val nostrilH = (radius * 0.22f).coerceAtLeast(1.4f)
        drawOval(
            color = nostrilColor,
            topLeft = Offset(cx - radius * 0.33f, cy + radius * 0.28f),
            size = Size(nostrilW, nostrilH)
        )
        drawOval(
            color = nostrilColor,
            topLeft = Offset(cx + radius * 0.17f, cy + radius * 0.28f),
            size = Size(nostrilW, nostrilH)
        )
    }
}

@Composable
fun JoelDevCowBackgroundOverlay(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "JoelDevGarnetCowsAnim")
    val pulseAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "JoelDevPulseAlpha"
    )
    val driftPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(8400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "JoelDevDriftPhase"
    )
    val cowPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "JoelDevCowPhase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF140508))
    ) {
        // Layer 1: Pre-baked 1/4-res garnet & pomegranate radial auras (~0.6 MB, 0 shaders/frame!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedAuras = bakeLayerToImageBitmap(scaleFactor = 0.25f) {
                        val auraTopLeft = Brush.radialGradient(
                            colors = listOf(Color(0xFFE5395B).copy(alpha = 0.44f), Color(0xFFB8173D).copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(width * 0.20f, height * 0.14f),
                            radius = (width * 0.85f).coerceAtLeast(1f)
                        )
                        val auraBottomRight = Brush.radialGradient(
                            colors = listOf(Color(0xFFC21842).copy(alpha = 0.40f), Color(0xFFFF8FA3).copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(width * 0.82f, height * 0.84f),
                            radius = (width * 0.88f).coerceAtLeast(1f)
                        )
                        val auraRubyCenter = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF8FA3).copy(alpha = 0.18f), Color(0xFF9B1130).copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(width * 0.52f, height * 0.42f),
                            radius = (width * 0.58f).coerceAtLeast(1f)
                        )
                        val fullSize = Size(width, height)
                        drawRect(brush = auraTopLeft, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = auraBottomRight, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = auraRubyCenter, topLeft = Offset.Zero, size = fullSize)
                    }
                    onDrawBehind {
                        if (bakedAuras != null) {
                            drawImage(
                                image = bakedAuras,
                                dstSize = dstSize,
                                alpha = pulseAlphaState.value,
                                filterQuality = FilterQuality.Low
                            )
                        }
                    }
                }
        )

        // Layer 2: Pre-baked 1/2-res static vinyl grooves, pasture connecting dots, corner brackets with tiny vaquitas & garnet scanlines
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedBackdrop = bakeLayerToImageBitmap(scaleFactor = 0.5f) {
                        val vinylCornerA = Offset(width * 0.96f, height * 0.14f)
                        val vinylCornerB = Offset(width * 0.04f, height * 0.86f)
                        val cowNodes = Array(JOEL_COW_X_FRACS.size) { i ->
                            Offset(width * JOEL_COW_X_FRACS[i], height * JOEL_COW_Y_FRACS[i])
                        }
                        val dotCol = Color(0xFFFFB3C1).copy(alpha = 0.15f)
                        val bracketCol = Color(0xFFE5395B).copy(alpha = 0.42f)
                        val bracketInset = 18f
                        val bracketArm = 26f
                        val sw = 2.2f

                        for (g in 1..6) {
                            val colA = if (g % 2 == 0) Color(0xFFE5395B) else Color(0xFFFF8FA3)
                            val colB = if (g % 2 == 0) Color(0xFFB8173D) else Color(0xFFD81B48)
                            drawCircle(color = colA.copy(alpha = 0.08f), radius = width * (0.14f + g * 0.05f), center = vinylCornerA, style = JOEL_VINYL_STROKE)
                            drawCircle(color = colB.copy(alpha = 0.075f), radius = width * (0.16f + g * 0.052f), center = vinylCornerB, style = JOEL_VINYL_STROKE)
                        }

                        // Dotted garnet pasture trails connecting cow medallions
                        for (i in 0 until cowNodes.lastIndex) {
                            val a = cowNodes[i]
                            val b = cowNodes[i + 1]
                            for (d in 1 until 6) {
                                val frac = d / 6f
                                drawCircle(
                                    color = dotCol,
                                    radius = 2.4f,
                                    center = Offset(a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac)
                                )
                            }
                        }

                        drawLine(bracketCol, Offset(bracketInset, bracketInset), Offset(bracketInset + bracketArm, bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, bracketInset), Offset(bracketInset, bracketInset + bracketArm), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset - bracketArm, bracketInset), Offset(width - bracketInset, bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset, bracketInset), Offset(width - bracketInset, bracketInset + bracketArm), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, height - bracketInset), Offset(bracketInset + bracketArm, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(bracketInset, height - bracketInset - bracketArm), Offset(bracketInset, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset - bracketArm, height - bracketInset), Offset(width - bracketInset, height - bracketInset), sw, StrokeCap.Round)
                        drawLine(bracketCol, Offset(width - bracketInset, height - bracketInset - bracketArm), Offset(width - bracketInset, height - bracketInset), sw, StrokeCap.Round)

                        // Tiny cute vaquitas tucked inside the 4 HUD corners (instead of stars!)
                        drawCuteVaquitaHead(Offset(bracketInset + 10f, bracketInset + 10f), radius = 6.2f, rotationDeg = -10f, alpha = 0.56f)
                        drawCuteVaquitaHead(Offset(width - bracketInset - 10f, bracketInset + 10f), radius = 6.2f, rotationDeg = 10f, alpha = 0.56f)
                        drawCuteVaquitaHead(Offset(bracketInset + 10f, height - bracketInset - 10f), radius = 6.2f, rotationDeg = 10f, alpha = 0.56f)
                        drawCuteVaquitaHead(Offset(width - bracketInset - 10f, height - bracketInset - 10f), radius = 6.2f, rotationDeg = -10f, alpha = 0.56f)
                    }
                    onDrawBehind {
                        if (bakedBackdrop != null) {
                            drawImage(image = bakedBackdrop, dstSize = dstSize, filterQuality = FilterQuality.Low)
                        }
                    }
                }
                .retroScanlines(enabled = true, lineColor = Color(0xFFE5395B).copy(alpha = 0.048f), lineSpacingPx = 12f)
        )

        // Layer 3: Animated vaquita medallions, 3 hero floating vaquitas, & drifting mini-vaquitas (NO stars!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val cowNodes = Array(JOEL_COW_X_FRACS.size) { i ->
                        Offset(width * JOEL_COW_X_FRACS[i], height * JOEL_COW_Y_FRACS[i])
                    }
                    onDrawBehind {
                        val driftPhase = driftPhaseState.value
                        val cowPhase = cowPhaseState.value

                        // Glowing garnet medallions holding cute animated mini-vaquitas
                        for (idx in cowNodes.indices) {
                            val pos = cowNodes[idx]
                            val nodeCol = JOEL_COW_COLORS[idx]
                            val tw = ((sin(cowPhase * 2.0 * PI + idx * 0.85) + 1.0) * 0.5).toFloat()
                            val r = if (idx % 3 == 0) 18f else 13f
                            drawCircle(color = nodeCol.copy(alpha = 0.10f + 0.07f * tw), radius = r, center = pos)
                            drawCircle(color = nodeCol.copy(alpha = 0.24f + 0.16f * tw), radius = r, center = pos, style = JOEL_COW_RING_STROKE)
                            drawCuteVaquitaHead(
                                center = pos,
                                radius = if (idx % 3 == 0) 9.8f else 7.2f,
                                rotationDeg = (tw - 0.5f) * 14f,
                                alpha = 0.42f + 0.26f * tw
                            )
                        }

                        // 3 Floating Hero Cute Vaquitas with soft garnet halos
                        val sinDrift = sin(driftPhase * PI).toFloat()
                        val swayDeg = (driftPhase - 0.5f) * 18f
                        val heroPulse = ((sin(cowPhase * 2.0 * PI) + 1.0) * 0.5).toFloat()

                        drawCuteVaquitaHead(
                            center = Offset(width * 0.84f, height * (0.18f + 0.016f * sinDrift)),
                            radius = 20f + 2.2f * heroPulse,
                            rotationDeg = 8f + swayDeg,
                            alpha = 0.50f + 0.18f * heroPulse,
                            showHalo = true,
                            haloColor = Color(0xFFE5395B)
                        )
                        drawCuteVaquitaHead(
                            center = Offset(width * 0.15f, height * (0.45f - 0.018f * sinDrift)),
                            radius = 18f + 1.8f * (1f - heroPulse),
                            rotationDeg = -10f - swayDeg,
                            alpha = 0.48f + 0.18f * (1f - heroPulse),
                            showHalo = true,
                            haloColor = Color(0xFFFF8FA3)
                        )
                        drawCuteVaquitaHead(
                            center = Offset(width * 0.86f, height * (0.72f + 0.015f * sinDrift)),
                            radius = 22f + 2.2f * heroPulse,
                            rotationDeg = 10f + swayDeg * 0.8f,
                            alpha = 0.52f + 0.18f * heroPulse,
                            showHalo = true,
                            haloColor = Color(0xFFB8173D)
                        )

                        // 14 drifting mini-vaquitas & garnet pomegranate pearls floating gently upward
                        for (i in 0 until 14) {
                            val px = width * (((i * 37 + 17) % 92) / 100f + 0.04f)
                            val py = height * ((((i * 53 + 13) % 90) / 100f + 0.05f - driftPhase * 0.028f + 1f) % 1f)
                            val tw = ((sin(cowPhase * 2.0 * PI + i * 1.1) + 1.0) * 0.5).toFloat()
                            if (i % 2 == 0) {
                                drawCuteVaquitaHead(
                                    center = Offset(px, py),
                                    radius = 5.8f + 2.6f * tw,
                                    rotationDeg = ((i % 3) - 1) * 12f + (tw - 0.5f) * 10f,
                                    alpha = 0.28f + 0.34f * tw
                                )
                            } else {
                                val pearlCol = when (i % 3) {
                                    0 -> Color(0xFFE5395B)
                                    1 -> Color(0xFFFFD6DE)
                                    else -> Color(0xFFFF8FA3)
                                }
                                drawCircle(
                                    color = pearlCol.copy(alpha = 0.22f + 0.36f * tw),
                                    radius = 2.1f + (i % 3) * 0.85f,
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }
                }
        )
    }
}

/**
 * Dynamic Pure Neon Blue Electric Aura Overlay for KriX Blue Otter Theme.
 * Hardware-cached offscreen radial layer + 100% static beams/scanlines = < 0.3ms GPU per frame!
 */
@Composable
fun OtterBlueNeonBackgroundOverlay(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "OtterBlueNeonAnim")
    val pulseAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "OtterBluePulseAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF040916))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedAuras = bakeLayerToImageBitmap(scaleFactor = 0.25f) {
                        val glowTopLeft = Brush.radialGradient(
                            colors = listOf(Color(0xFF1468FE).copy(alpha = 0.36f), Color.Transparent),
                            center = Offset(width * 0.2f, height * 0.14f),
                            radius = (width * 0.78f).coerceAtLeast(1f)
                        )
                        val glowBottomRight = Brush.radialGradient(
                            colors = listOf(Color(0xFF00B8FF).copy(alpha = 0.30f), Color.Transparent),
                            center = Offset(width * 0.85f, height * 0.82f),
                            radius = (width * 0.82f).coerceAtLeast(1f)
                        )
                        val glowCenter = Brush.radialGradient(
                            colors = listOf(Color(0xFF1E84FF).copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(width * 0.5f, height * 0.48f),
                            radius = (width * 0.52f).coerceAtLeast(1f)
                        )
                        val fullSize = Size(width, height)
                        drawRect(brush = glowTopLeft, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = glowBottomRight, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = glowCenter, topLeft = Offset.Zero, size = fullSize)
                    }
                    onDrawBehind {
                        if (bakedAuras != null) {
                            drawImage(
                                image = bakedAuras,
                                dstSize = dstSize,
                                alpha = pulseAlphaState.value,
                                filterQuality = FilterQuality.Low
                            )
                        }
                    }
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .cachedDiagonalBeams(color = Color(0xFF1E84FF).copy(alpha = 0.055f), stepPx = 52f)
                .retroScanlines(enabled = true, lineColor = Color(0xFF1E84FF).copy(alpha = 0.06f), lineSpacingPx = 12f)
        )
    }
}

/**
 * Dynamic Combat Aura Background Overlay for KriX Riolu Theme (pre-baked 1/4-res aura texture).
 */
@Composable
fun RioluAuraBackgroundOverlay(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "RioluAuraAnim")
    val pulseAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AuraPulseAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF080E16))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedAuras = bakeLayerToImageBitmap(scaleFactor = 0.25f) {
                        val glowCyan = Brush.radialGradient(
                            colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(width * 0.2f, height * 0.15f),
                            radius = (width * 0.7f).coerceAtLeast(1f)
                        )
                        val glowSapphire = Brush.radialGradient(
                            colors = listOf(Color(0xFF0077C6).copy(alpha = 0.34f), Color.Transparent),
                            center = Offset(width * 0.85f, height * 0.8f),
                            radius = (width * 0.8f).coerceAtLeast(1f)
                        )
                        val glowGold = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFC107).copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(width * 0.5f, height * 0.5f),
                            radius = (width * 0.45f).coerceAtLeast(1f)
                        )
                        val fullSize = Size(width, height)
                        drawRect(brush = glowCyan, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = glowSapphire, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = glowGold, topLeft = Offset.Zero, size = fullSize)
                    }
                    onDrawBehind {
                        if (bakedAuras != null) {
                            drawImage(
                                image = bakedAuras,
                                dstSize = dstSize,
                                alpha = pulseAlphaState.value,
                                filterQuality = FilterQuality.Low
                            )
                        }
                    }
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .cachedDiagonalBeams(color = Color(0xFF00E5FF).copy(alpha = 0.04f), stepPx = 54f)
                .retroScanlines(enabled = true, lineColor = Color(0xFF00E5FF).copy(alpha = 0.055f), lineSpacingPx = 12f)
        )
    }
}

/**
 * Dynamic Terracotta & Bamboo Forest Overlay for TitoX Red Panda Theme (pre-baked 1/4-res aura texture).
 */
@Composable
fun TitoXRedPandaBackgroundOverlay(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "TitoXAnim")
    val pulseAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "TitoXPulseAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1B0E09))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedAuras = bakeLayerToImageBitmap(scaleFactor = 0.25f) {
                        val glowFire = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF6D00).copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(width * 0.8f, height * 0.15f),
                            radius = (width * 0.7f).coerceAtLeast(1f)
                        )
                        val glowBamboo = Brush.radialGradient(
                            colors = listOf(Color(0xFF7CB342).copy(alpha = 0.34f), Color.Transparent),
                            center = Offset(width * 0.2f, height * 0.85f),
                            radius = (width * 0.75f).coerceAtLeast(1f)
                        )
                        val fullSize = Size(width, height)
                        drawRect(brush = glowFire, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = glowBamboo, topLeft = Offset.Zero, size = fullSize)
                    }
                    onDrawBehind {
                        if (bakedAuras != null) {
                            drawImage(
                                image = bakedAuras,
                                dstSize = dstSize,
                                alpha = pulseAlphaState.value,
                                filterQuality = FilterQuality.Low
                            )
                        }
                    }
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .cachedDiagonalBeams(color = Color(0xFFFF9100).copy(alpha = 0.04f), stepPx = 56f)
                .retroScanlines(enabled = true, lineColor = Color(0xFFFF6D00).copy(alpha = 0.055f), lineSpacingPx = 12f)
        )
    }
}

/**
 * Dynamic Neon Orange & Flame Overlay for KriX Fox Theme (pre-baked 1/4-res aura texture).
 */
@Composable
fun FoxFireBackgroundOverlay(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "FoxFireAnim")
    val pulseAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "FoxPulseAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF140A03))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
                    val bakedAuras = bakeLayerToImageBitmap(scaleFactor = 0.25f) {
                        val glowOrange = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF6F00).copy(alpha = 0.30f), Color.Transparent),
                            center = Offset(width * 0.25f, height * 0.15f),
                            radius = (width * 0.75f).coerceAtLeast(1f)
                        )
                        val glowScarlet = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF3D00).copy(alpha = 0.33f), Color.Transparent),
                            center = Offset(width * 0.8f, height * 0.85f),
                            radius = (width * 0.7f).coerceAtLeast(1f)
                        )
                        val fullSize = Size(width, height)
                        drawRect(brush = glowOrange, topLeft = Offset.Zero, size = fullSize)
                        drawRect(brush = glowScarlet, topLeft = Offset.Zero, size = fullSize)
                    }
                    onDrawBehind {
                        if (bakedAuras != null) {
                            drawImage(
                                image = bakedAuras,
                                dstSize = dstSize,
                                alpha = pulseAlphaState.value,
                                filterQuality = FilterQuality.Low
                            )
                        }
                    }
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .cachedDiagonalBeams(color = Color(0xFFFFAB00).copy(alpha = 0.05f), stepPx = 52f)
                .retroScanlines(enabled = true, lineColor = Color(0xFFFF6F00).copy(alpha = 0.065f), lineSpacingPx = 12f)
        )
    }
}

/**
 * Helper to smoothly cycle across Deltarune's 4 colors: Blue, Yellow, Pink, Green (zero allocations).
 */
fun sampleAngXDeltaruneColor(phase: Float): Color {
    val size = ANGX_PALETTE.size
    val wrapped = ((phase % size) + size) % size
    val index = wrapped.toInt()
    val nextIndex = (index + 1) % size
    val fraction = wrapped - index
    return lerp(ANGX_PALETTE[index], ANGX_PALETTE[nextIndex], fraction)
}

/**
 * Dynamic Dark Fountain & Battle Grid Background Overlay for AngX Deltarune Theme.
 * Draw-phase only (ZERO per-frame recompositions, cached grid & scanline Paths!).
 */
@Composable
fun AngXDeltaruneBackgroundOverlay(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "AngXDeltaruneAnim")
    val colorPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "AngXColorPhase"
    )
    val fountainPulseState = infiniteTransition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "FountainPulse"
    )
    val starPulseState = infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SaveStarPulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF07050F))
    ) {
        // Layer 1: Animated fountain glow & save-point stars (WITHOUT scanlines on same RenderNode!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val width = size.width
                    val height = size.height
                    val gridStep = 72f
                    val verticalGridPath = Path().apply {
                        var x = 0f
                        while (x <= width) {
                            moveTo(x, 0f)
                            lineTo(x, height)
                            x += gridStep
                        }
                    }
                    val horizontalGridPath = Path().apply {
                        var y = 0f
                        while (y <= height) {
                            moveTo(0f, y)
                            lineTo(width, y)
                            y += gridStep
                        }
                    }
                    val gridStroke = Stroke(width = 1.5f)
                    val fountainBrushes = Array(ANGX_PALETTE.size) { i ->
                        val cA = ANGX_PALETTE[i]
                        val cB = ANGX_PALETTE[(i + 1) % ANGX_PALETTE.size]
                        val cC = ANGX_PALETTE[(i + 2) % ANGX_PALETTE.size]
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                cA.copy(alpha = 0.52f),
                                cB.copy(alpha = 0.62f),
                                cC.copy(alpha = 0.52f),
                                Color.Transparent
                            ),
                            startX = width * 0.10f,
                            endX = width * 0.90f
                        )
                    }
                    val starCenters = arrayOf(
                        Offset(width * 0.14f, height * 0.24f),
                        Offset(width * 0.86f, height * 0.20f),
                        Offset(width * 0.78f, height * 0.56f),
                        Offset(width * 0.20f, height * 0.72f),
                        Offset(width * 0.88f, height * 0.88f)
                    )

                    onDrawBehind {
                        val colorPhase = colorPhaseState.value
                        val fountainPulse = fountainPulseState.value
                        val starPulse = starPulseState.value

                        val paletteSize = ANGX_PALETTE.size
                        val wrapped = ((colorPhase % paletteSize) + paletteSize) % paletteSize
                        val phaseIdx = wrapped.toInt()
                        val nextIdx = (phaseIdx + 1) % paletteSize
                        val frac = wrapped - phaseIdx

                        val colorA = sampleAngXDeltaruneColor(colorPhase)
                        val colorB = sampleAngXDeltaruneColor(colorPhase + 1f)
                        val colorC = sampleAngXDeltaruneColor(colorPhase + 2f)
                        val colorD = sampleAngXDeltaruneColor(colorPhase + 3f)

                        // Cross-fade two pre-cached horizontal gradient shaders (ZERO per-frame shader allocations!)
                        if (1f - frac > 0.01f) {
                            drawRect(brush = fountainBrushes[phaseIdx], alpha = fountainPulse * (1f - frac))
                        }
                        if (frac > 0.01f) {
                            drawRect(brush = fountainBrushes[nextIdx], alpha = fountainPulse * frac)
                        }

                        drawPath(path = verticalGridPath, color = colorA.copy(alpha = 0.09f), style = gridStroke)
                        drawPath(path = horizontalGridPath, color = colorC.copy(alpha = 0.08f), style = gridStroke)

                        for (idx in starCenters.indices) {
                            val center = starCenters[idx]
                            val radius = if (idx % 2 == 0) 11f else 8f
                            val alpha = if (idx % 2 == 0) starPulse * 0.65f else (1.2f - starPulse).coerceIn(0.25f, 0.65f)
                            val starBase = when (idx) {
                                0, 4 -> colorB
                                1 -> colorA
                                2 -> colorC
                                else -> colorD
                            }
                            val starColor = starBase.copy(alpha = alpha)
                            drawLine(starColor, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), strokeWidth = 2.5f)
                            drawLine(starColor, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), strokeWidth = 2.5f)
                        }
                    }
                }
        )
        // Layer 2: 100% STATIC scanlines (never re-rasterized per frame!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .retroScanlines(enabled = true, lineColor = Color(0xFF29B6F6).copy(alpha = 0.055f), lineSpacingPx = 12f)
        )
    }
}

/**
 * Background overlay for special themes.
 * Automatically renders a zero-cost static gradient whenever animations are disabled,
 * the app is in background, thermal protection is throttling, OR this screen is occluded by another overlay.
 */
@Composable
fun SpecialThemeBackgroundOverlay(
    theme: PlayerThemeOption,
    modifier: Modifier = Modifier
) {
    val canAnimateBackgrounds = LocalPerformanceOptimization.current.canAnimateBackgrounds &&
        LocalScreenAnimationsActive.current
    if (!canAnimateBackgrounds) {
        val staticBgBrush = remember(theme) {
            val base = theme.surfaceColor.copy(alpha = 1f)
            Brush.verticalGradient(
                colors = listOf(
                    lerp(base, theme.primaryColor, 0.08f),
                    base,
                    lerp(base, theme.secondaryColor, 0.06f)
                )
            )
        }
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(theme.surfaceColor.copy(alpha = 1f))
                .background(staticBgBrush)
        )
        return
    }
    val customization = theme.getCustomization()
    when (customization.textureOverlayType) {
        TextureType.ANGX_DELTARUNE_FOUNTAIN -> {
            AngXDeltaruneBackgroundOverlay(modifier = modifier)
        }
        TextureType.CHRISTMAS_WINTER_NIGHT -> {
            ChristmasWinterNightBackgroundOverlay(modifier = modifier)
        }
        TextureType.KRIX_FOX_FIRE -> {
            FoxFireBackgroundOverlay(modifier = modifier)
        }
        TextureType.TITOX_RED_PANDA_FOREST -> {
            TitoXRedPandaBackgroundOverlay(modifier = modifier)
        }
        TextureType.KRIX_OTTER_BLUE_NEON -> {
            OtterBlueNeonBackgroundOverlay(modifier = modifier)
        }
        TextureType.KRIS_DEV_CYBER_NEON -> {
            KrisDevNeonBackgroundOverlay(modifier = modifier)
        }
        TextureType.MICH_DEV_SYNTH_NEON -> {
            MichDevNeonBackgroundOverlay(modifier = modifier)
        }
        TextureType.TITO_DEV_STARLIGHT_PINK -> {
            TitoDevStarlightBackgroundOverlay(modifier = modifier)
        }
        TextureType.JOEL_DEV_GARNET_COWS -> {
            JoelDevCowBackgroundOverlay(modifier = modifier)
        }
        TextureType.KRIX_OTTER_RIVER -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(theme.surfaceColor)
                    .retroScanlines(enabled = true, lineColor = Color(0xFF00B4DB).copy(alpha = 0.08f), lineSpacingPx = 14f)
            )
        }
        TextureType.KRIX_RIOLU_AURA -> {
            RioluAuraBackgroundOverlay(modifier = modifier)
        }
        TextureType.N64_CRT_POLYGON -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(theme.surfaceColor)
                    .retroScanlines(enabled = true, lineColor = Color(0xFFFFC107).copy(alpha = 0.08f), lineSpacingPx = 10f)
            )
        }
        TextureType.GAMEBOY_LCD -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(theme.surfaceColor)
                    .retroScanlines(enabled = true, lineColor = Color(0xFF0F380F).copy(alpha = 0.12f), lineSpacingPx = 8f)
            )
        }
        TextureType.CASSETTE_TAPE -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(theme.surfaceColor)
                    .retroScanlines(enabled = true, lineColor = Color(0xFF8D6E63).copy(alpha = 0.05f), lineSpacingPx = 16f)
            )
        }
        TextureType.MICHX_MONOCHROME_BW -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .retroScanlines(enabled = true, lineColor = Color.White.copy(alpha = 0.08f), lineSpacingPx = 8f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val glow = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                                center = Offset(size.width * 0.5f, size.height * 0.3f),
                                radius = (size.width * 0.8f).coerceAtLeast(1f)
                            )
                            onDrawBehind {
                                drawCircle(brush = glow)
                            }
                        }
                )
            }
        }
        TextureType.NONE -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(theme.surfaceColor)
            ) {
                val primaryGlow = theme.primaryColor
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val glow = Brush.radialGradient(
                                colors = listOf(primaryGlow.copy(alpha = 0.12f), Color.Transparent),
                                center = Offset(size.width * 0.5f, size.height * 0.25f),
                                radius = (size.width * 0.75f).coerceAtLeast(1f)
                            )
                            onDrawBehind {
                                drawCircle(brush = glow)
                            }
                        }
                )
            }
        }
    }
}

/**
 * Special Seasonal Theme Background for [PlayerThemeOption.CHRISTMAS_NOEL] ("Noche Navideña 🎄").
 * Bakes the static winter pine night gradient, golden North Star aurora, and subtle evergreen treeline
 * once into a GPU texture, layered with gentle twinkling warm fairy bokeh lights and soft drifting snow.
 */
@Composable
private fun ChristmasWinterNightBackgroundOverlay(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "ChristmasNoelBg")
    val twinklePhase = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "christmasTwinkle"
    )
    val driftPhase = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "christmasDrift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val staticBg = bakeLayerToImageBitmap(0.5f) {
                    // Deep evergreen winter night vertical gradient
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0A221D),
                                Color(0xFF071412),
                                Color(0xFF150A0D)
                            )
                        )
                    )
                    // Warm golden North Star aurora at top
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFD54F).copy(alpha = 0.20f),
                                Color(0xFFE53935).copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.14f),
                            radius = size.width * 0.78f
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = size.width * 0.78f
                    )
                    // Subtle crimson hearth glow at bottom-right
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFC62828).copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.88f),
                            radius = size.width * 0.65f
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.88f),
                        radius = size.width * 0.65f
                    )
                    // Soft evergreen pine silhouettes along the bottom horizon
                    val baseY = size.height
                    val treeColor = Color(0xFF040D0B).copy(alpha = 0.82f)
                    val treePositions = floatArrayOf(0.08f, 0.22f, 0.37f, 0.64f, 0.79f, 0.93f)
                    val treeHeights = floatArrayOf(0.11f, 0.14f, 0.09f, 0.10f, 0.15f, 0.12f)
                    for (i in treePositions.indices) {
                        val cx = size.width * treePositions[i]
                        val h = size.height * treeHeights[i]
                        val halfW = h * 0.42f
                        val pinePath = Path().apply {
                            moveTo(cx, baseY - h)
                            lineTo(cx + halfW, baseY)
                            lineTo(cx - halfW, baseY)
                            close()
                        }
                        drawPath(pinePath, color = treeColor)
                    }
                }
                val dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
                val bokehColors = arrayOf(
                    Color(0xFFFFD54F),
                    Color(0xFFFF5252),
                    Color(0xFF69F0AE),
                    Color(0xFFFFF8E1)
                )

                onDrawBehind {
                    if (staticBg != null) {
                        drawImage(image = staticBg, dstSize = dstSize, filterQuality = FilterQuality.Low)
                    } else {
                        drawRect(Color(0xFF071412))
                    }

                    val t = twinklePhase.value
                    val d = driftPhase.value

                    // Soft twinkling fairy lights bokeh (10 warm festive orbs)
                    for (i in 0 until 10) {
                        val xFrac = ((i * 37 + 11) % 92 + 4) / 100f
                        val yFrac = ((i * 29 + 7) % 72 + 5) / 100f
                        val pulse = 0.35f + 0.65f * ((sin(t + i * 1.15f) + 1f) * 0.5f)
                        val orbColor = bokehColors[i % bokehColors.size]
                        val cx = size.width * xFrac
                        val cy = size.height * yFrac
                        val r = (10f + (i % 4) * 5f) * density
                        drawCircle(
                            color = orbColor.copy(alpha = 0.08f * pulse),
                            radius = r * 2.1f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = orbColor.copy(alpha = 0.24f * pulse),
                            radius = r * 0.45f,
                            center = Offset(cx, cy)
                        )
                    }

                    // Gentle drifting starlight snow dust (14 tiny flakes)
                    for (i in 0 until 14) {
                        val baseX = ((i * 53 + 17) % 96 + 2) / 100f
                        val speed = 0.7f + (i % 3) * 0.25f
                        val yFrac = ((i * 0.09f + d * speed) % 1f)
                        val sway = sin(t + i * 0.9f) * 14f * density
                        val cx = (size.width * baseX + sway).coerceIn(0f, size.width)
                        val cy = size.height * yFrac
                        val radius = (1.6f + (i % 3) * 0.8f) * density
                        drawCircle(
                            color = Color(0xFFFFFBF0).copy(alpha = 0.38f),
                            radius = radius,
                            center = Offset(cx, cy)
                        )
                    }
                }
            }
    )
}
