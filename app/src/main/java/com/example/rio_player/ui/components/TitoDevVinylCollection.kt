package com.example.rio_player.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.R
import com.example.rio_player.player.AudioVisualizerSnapshot
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Exclusive Pastel Pink & Starlight Red Panda Vinyl Collection for DEV_TITO (7 distinct pressings).
 */
enum class TitoDevVinylStyle(
    val displayName: String,
    val subtitle: String,
    val badgeLabel: String
) {
    SAKURA_STARLIGHT("Sakura Estelar", "Vinilo rosa sakura con constelaciones y brillo perlado", "SAKURA STAR LP"),
    ROSE_QUARTZ("Cuarzo Rosa Cristal", "Prensado translúcido cuarzo rosa con destellos diamante", "ROSE QUARTZ LP"),
    COTTON_NEBULA("Nebulosa Algodón", "Salpicado pastel algodón de azúcar, lavanda y cielo", "COTTON NEBULA"),
    STRAWBERRY_CREAM("Fresa y Crema", "Remolino vintage marmoleado crema vainilla y fresa", "BERRY CREAM LP"),
    PEARL_ROSE_GOLD("Oro Rosa Perla", "Edición metalizada oro rosa satinado con halo champán", "ROSE GOLD LP"),
    PASTEL_AURORA("Aurora Pastel", "Olas iridiscentes rosa bebé, durazno y menta suave", "PASTEL AURORA"),
    PIXEL_8BIT_PANDA("Panda 8-Bit Rosa", "Disco y panda rojo rosa pastel en pixel art retro", "8-BIT PINK LP")
}

private val TITO_STAR_UNIT_COS = FloatArray(10) { i -> cos((-90.0 + i * 36.0) * PI / 180.0).toFloat() }
private val TITO_STAR_UNIT_SIN = FloatArray(10) { i -> sin((-90.0 + i * 36.0) * PI / 180.0).toFloat() }

private val cachedPinkPandaSprites = ConcurrentHashMap<Int, ImageBitmap>()

// Pre-rendered 32x32 pixel-art pastel pink vinyl disc (1 drawImage instead of ~800 drawRects/frame!)
private val cachedTito8BitDiscBitmap: ImageBitmap by lazy {
    val grid = 32
    val mid = (grid - 1) / 2f
    val pixels = IntArray(grid * grid)
    for (gy in 0 until grid) {
        val dy = gy - mid
        for (gx in 0 until grid) {
            val dx = gx - mid
            val dist = sqrt(dx * dx + dy * dy) / (grid / 2f)
            if (dist <= 0.99f) {
                val pixelColor = when {
                    dist >= 0.92f -> if ((gx + gy) % 2 == 0) 0xFFFFA6C9.toInt() else 0xFFFFD6E8.toInt()
                    dist >= 0.87f -> 0xFF3D132B.toInt()
                    dist >= 0.34f -> {
                        val ringIdx = ((dist - 0.34f) * 20f).toInt()
                        val isSpecular = (gx < mid && gy < mid) && (gx + gy in 11..15)
                        val isSparkle = ((gx * 7 + gy * 13) % 29 == 0) && dist in 0.44f..0.82f
                        when {
                            isSparkle -> 0xFFFFF0F6.toInt()
                            isSpecular -> 0xFFFFC1E3.toInt()
                            ringIdx % 3 == 0 -> 0xFF591D3F.toInt()
                            ringIdx % 2 == 0 -> 0xFF2E0D21.toInt()
                            else -> 0xFF1F0816.toInt()
                        }
                    }
                    else -> 0xFF1A0712.toInt()
                }
                pixels[gy * grid + gx] = pixelColor
            }
        }
    }
    android.graphics.Bitmap.createBitmap(pixels, grid, grid, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
private fun rememberPixelatedPinkPandaBitmap(gridSize: Int = 24): ImageBitmap? {
    val context = LocalContext.current
    val existing = cachedPinkPandaSprites[gridSize]
    val state by produceState<ImageBitmap?>(initialValue = existing, context, gridSize) {
        if (value != null) return@produceState
        val built = withContext(Dispatchers.Default) {
            try {
                val opts = android.graphics.BitmapFactory.Options().apply { inScaled = false }
                val raw = android.graphics.BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.logo_tito_player_pink,
                    opts
                ) ?: return@withContext null

                val tiny = android.graphics.Bitmap.createScaledBitmap(raw, gridSize, gridSize, true)
                val out = android.graphics.Bitmap.createBitmap(gridSize, gridSize, android.graphics.Bitmap.Config.ARGB_8888)
                val half = (gridSize - 1) / 2f
                val maxR = gridSize * 0.49f

                for (y in 0 until gridSize) {
                    for (x in 0 until gridSize) {
                        val dx = x - half
                        val dy = y - half
                        val dist = sqrt(dx * dx + dy * dy)
                        if (dist > maxR) {
                            out.setPixel(x, y, android.graphics.Color.TRANSPARENT)
                        } else {
                            val px = tiny.getPixel(x, y)
                            val r = android.graphics.Color.red(px)
                            val g = android.graphics.Color.green(px)
                            val b = android.graphics.Color.blue(px)
                            val lum = (0.299f * r + 0.587f * g + 0.114f * b)
                            val quantized = when {
                                lum < 36f -> android.graphics.Color.rgb(20, 7, 16)
                                lum < 85f -> android.graphics.Color.rgb(92, 34, 66)
                                lum < 145f -> android.graphics.Color.rgb(228, 126, 168)
                                lum < 195f -> android.graphics.Color.rgb(255, 166, 201)
                                else -> android.graphics.Color.rgb(255, 224, 238)
                            }
                            out.setPixel(x, y, quantized)
                        }
                    }
                }
                tiny.recycle()
                raw.recycle()
                out.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
        if (built != null) {
            cachedPinkPandaSprites[gridSize] = built
            value = built
        }
    }
    return state
}

private fun DrawScope.drawTitoStar(
    path: Path,
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    path.reset()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + r * TITO_STAR_UNIT_COS[i]
        val y = center.y + r * TITO_STAR_UNIT_SIN[i]
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

/**
 * Spinning Pastel Pink Red Panda Vinyl Disc Emblem for DEV_TITO.
 * Hardware-cached via CompositingStrategy.Offscreen + drawWithCache so rotation is pure GPU blit!
 */
@Composable
fun TitoDevVinylEmblem(
    vinylStyle: TitoDevVinylStyle,
    rotationDegrees: Float,
    isPlaying: Boolean,
    visualizerSnapshot: AudioVisualizerSnapshot = AudioVisualizerSnapshot.SILENT,
    size: Dp = 152.dp,
    modifier: Modifier = Modifier,
    visualizerSnapshotProvider: (() -> AudioVisualizerSnapshot)? = null,
    rotationDegreesProvider: (() -> Float)? = null
) {
    val beatProvider: () -> Float = {
        val snap = visualizerSnapshotProvider?.invoke() ?: visualizerSnapshot
        if (isPlaying) snap.drumBeat else 0f
    }
    val subBassProvider: () -> Float = {
        val snap = visualizerSnapshotProvider?.invoke() ?: visualizerSnapshot
        if (isPlaying) snap.bassLevel else 0f
    }

    val isPixel8Bit = (vinylStyle == TitoDevVinylStyle.PIXEL_8BIT_PANDA)
    val pixelPandaBitmap = if (isPixel8Bit) rememberPixelatedPinkPandaBitmap(gridSize = 24) else null

    val ringStrokeThin = remember { Stroke(width = 2.6f) }
    val ringStrokeThick = remember { Stroke(width = 4.6f) }

    val primaryAccent = remember(vinylStyle) {
        when (vinylStyle) {
            TitoDevVinylStyle.SAKURA_STARLIGHT -> Color(0xFFFFA6C9)
            TitoDevVinylStyle.ROSE_QUARTZ -> Color(0xFFFFC1E3)
            TitoDevVinylStyle.COTTON_NEBULA -> Color(0xFFFFB6E6)
            TitoDevVinylStyle.STRAWBERRY_CREAM -> Color(0xFFFF9EBB)
            TitoDevVinylStyle.PEARL_ROSE_GOLD -> Color(0xFFFFD8C2)
            TitoDevVinylStyle.PASTEL_AURORA -> Color(0xFFFFB6D9)
            TitoDevVinylStyle.PIXEL_8BIT_PANDA -> Color(0xFFFFA6C9)
        }
    }

    val centerLabelColors = remember(vinylStyle) {
        when (vinylStyle) {
            TitoDevVinylStyle.PEARL_ROSE_GOLD -> listOf(Color(0xFFFFF3E6), Color(0xFFFFC4B5), Color(0xFFFFA6C9))
            TitoDevVinylStyle.COTTON_NEBULA -> listOf(Color(0xFFA8E6FF), Color(0xFFFFB6E6), Color(0xFFD1B3FF))
            TitoDevVinylStyle.PASTEL_AURORA -> listOf(Color(0xFFB5F5EC), Color(0xFFFFB6D9), Color(0xFFFFE5B4))
            TitoDevVinylStyle.STRAWBERRY_CREAM -> listOf(Color(0xFFFFF5E8), Color(0xFFFF9EBB), Color(0xFFFFD6E8))
            else -> listOf(Color(0xFFFFD6E8), Color(0xFFFFA6C9), Color(0xFFF48FB1))
        }
    }
    val centerLabelBorderBrush = remember(centerLabelColors) { Brush.sweepGradient(centerLabelColors) }

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val r = this.size.minDimension / 2f
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                onDrawBehind {
                    val beat = beatProvider()
                    val subBass = subBassProvider()
                    if (isPlaying && (beat > 0.04f || subBass > 0.05f)) {
                        drawCircle(
                            color = primaryAccent.copy(alpha = (0.14f + 0.22f * beat).coerceAtMost(0.42f)),
                            radius = r * (1.03f + 0.055f * beat),
                            center = c,
                            style = ringStrokeThick
                        )
                        drawCircle(
                            color = Color(0xFFFFF0F6).copy(alpha = (0.12f + 0.24f * subBass).coerceAtMost(0.40f)),
                            radius = r * (1.06f + 0.08f * subBass),
                            center = c,
                            style = ringStrokeThin
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Rotating hardware-cached vinyl disc
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = primaryAccent.copy(alpha = 0.50f),
                    spotColor = primaryAccent.copy(alpha = 0.65f)
                )
                .clip(CircleShape)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    rotationZ = rotationDegreesProvider?.invoke() ?: rotationDegrees
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val radius = this.size.minDimension / 2f
                        val center = Offset(this.size.width / 2f, this.size.height / 2f)
                        val dstIntSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt())

                        val discBaseBrush: Brush = when (vinylStyle) {
                            TitoDevVinylStyle.SAKURA_STARLIGHT -> Brush.radialGradient(
                                colors = listOf(Color(0xFF3E1530), Color(0xFF240B1C), Color(0xFF12050E)),
                                center = center,
                                radius = radius
                            )
                            TitoDevVinylStyle.ROSE_QUARTZ -> Brush.radialGradient(
                                colors = listOf(Color(0xFFFFD6E8), Color(0xFFF48FB1), Color(0xFFAD4E77), Color(0xFF4A1832)),
                                center = center,
                                radius = radius
                            )
                            TitoDevVinylStyle.COTTON_NEBULA -> Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFF2E1438),
                                    Color(0xFFFFA6C9),
                                    Color(0xFFB3E5FC),
                                    Color(0xFFD1B3FF),
                                    Color(0xFFFFC1E3),
                                    Color(0xFF2E1438)
                                ),
                                center = center
                            )
                            TitoDevVinylStyle.STRAWBERRY_CREAM -> Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFFFF3E6),
                                    Color(0xFFFF9EBB),
                                    Color(0xFFFFD6E8),
                                    Color(0xFFF06292),
                                    Color(0xFFFFF3E6)
                                ),
                                center = center
                            )
                            TitoDevVinylStyle.PEARL_ROSE_GOLD -> Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFFFE4D6),
                                    Color(0xFFE89EB8),
                                    Color(0xFFFFF5EE),
                                    Color(0xFFD4819B),
                                    Color(0xFFFFD0B8),
                                    Color(0xFFFFE4D6)
                                ),
                                center = center
                            )
                            TitoDevVinylStyle.PASTEL_AURORA -> Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFFFB6D9),
                                    Color(0xFFFFE0B2),
                                    Color(0xFFB2F2E8),
                                    Color(0xFFD1C4E9),
                                    Color(0xFFFFB6D9)
                                ),
                                center = center
                            )
                            TitoDevVinylStyle.PIXEL_8BIT_PANDA -> Brush.radialGradient(
                                colors = listOf(Color(0xFF2A0C1E), Color(0xFF140710)),
                                center = center,
                                radius = radius
                            )
                        }

                        val specularSheen = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.24f),
                                Color.Transparent,
                                Color.White.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = center
                        )
                        val rimBrush = Brush.sweepGradient(centerLabelColors, center = center)
                        val grooveStroke = Stroke(width = 1.15f)
                        val rimStroke = Stroke(width = radius * 0.055f)
                        val starPath = Path()

                        onDrawBehind {
                            if (isPixel8Bit) {
                                drawImage(
                                    image = cachedTito8BitDiscBitmap,
                                    dstOffset = IntOffset.Zero,
                                    dstSize = dstIntSize,
                                    filterQuality = FilterQuality.None
                                )
                            } else {
                                drawCircle(brush = discBaseBrush, radius = radius, center = center)

                                // Concentric micro-grooves
                                val isLightDisc = vinylStyle == TitoDevVinylStyle.STRAWBERRY_CREAM ||
                                    vinylStyle == TitoDevVinylStyle.PEARL_ROSE_GOLD ||
                                    vinylStyle == TitoDevVinylStyle.PASTEL_AURORA
                                val grooveBase = if (isLightDisc) Color(0xFF521836) else Color(0xFFFFD6E8)
                                for (g in 1..14) {
                                    val gr = radius * (0.37f + g * 0.041f)
                                    val alpha = if (g % 3 == 0) 0.22f else 0.10f
                                    drawCircle(color = grooveBase.copy(alpha = alpha), radius = gr, center = center, style = grooveStroke)
                                }

                                // Pressing-specific collector details
                                when (vinylStyle) {
                                    TitoDevVinylStyle.SAKURA_STARLIGHT -> {
                                        for (s in 0 until 8) {
                                            val ang = s * (PI / 4.0)
                                            val sr = radius * (if (s % 2 == 0) 0.74f else 0.58f)
                                            val sx = center.x + sr * cos(ang).toFloat()
                                            val sy = center.y + sr * sin(ang).toFloat()
                                            drawTitoStar(
                                                path = starPath,
                                                center = Offset(sx, sy),
                                                outerRadius = radius * 0.068f,
                                                innerRadius = radius * 0.030f,
                                                color = if (s % 2 == 0) Color(0xFFFFE5B4).copy(alpha = 0.78f) else Color(0xFFFFD6E8).copy(alpha = 0.75f)
                                            )
                                        }
                                    }
                                    TitoDevVinylStyle.ROSE_QUARTZ -> {
                                        for (f in 0 until 6) {
                                            val ang = f * (PI / 3.0) + 0.3
                                            val sx = center.x + radius * 0.68f * cos(ang).toFloat()
                                            val sy = center.y + radius * 0.68f * sin(ang).toFloat()
                                            drawTitoStar(
                                                path = starPath,
                                                center = Offset(sx, sy),
                                                outerRadius = radius * 0.055f,
                                                innerRadius = radius * 0.018f,
                                                color = Color.White.copy(alpha = 0.72f)
                                            )
                                        }
                                    }
                                    TitoDevVinylStyle.COTTON_NEBULA -> {
                                        val splatterColors = arrayOf(Color(0xFFFFD6E8), Color(0xFFA8E6FF), Color(0xFFD1B3FF), Color(0xFFFFF5E6))
                                        for (i in 0 until 16) {
                                            val ang = i * 0.78
                                            val dist = radius * (0.46f + (i % 5) * 0.095f)
                                            drawCircle(
                                                color = splatterColors[i % splatterColors.size].copy(alpha = 0.62f),
                                                radius = radius * (0.028f + (i % 3) * 0.012f),
                                                center = Offset(center.x + dist * cos(ang).toFloat(), center.y + dist * sin(ang).toFloat())
                                            )
                                        }
                                    }
                                    else -> Unit
                                }

                                // Soft vinyl sheen + outer rim
                                drawCircle(brush = specularSheen, radius = radius * 0.96f, center = center)
                                drawCircle(brush = rimBrush, radius = radius * 0.97f, center = center, style = rimStroke)
                            }
                        }
                    }
            )

            // Center label medallion with Pastel Pink Red Panda logo (or User's Pinned Icon!)
            val pinnedIcon = rememberActivePinnedIcon()
            val labelFraction = 0.44f
            Box(
                modifier = Modifier
                    .size(size * labelFraction)
                    .clip(CircleShape)
                    .background(Color(0xFF140710))
                    .border(2.2.dp, centerLabelBorderBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (pinnedIcon != null) {
                    Image(
                        painter = painterResource(id = pinnedIcon.iconDrawableRes),
                        contentDescription = pinnedIcon.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else if (isPixel8Bit && pixelPandaBitmap != null) {
                    Image(
                        bitmap = pixelPandaBitmap,
                        contentDescription = "Panda Rojo 8-Bit Rosa",
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.logo_tito_player_pink),
                        contentDescription = "Tito Dev Panda Rojo Rosa",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
                // Tiny vinyl spindle hole
                Box(
                    modifier = Modifier
                        .size(size * 0.052f)
                        .clip(CircleShape)
                        .background(Color(0xFF140710))
                        .border(1.dp, Color(0xFFFFD6E8).copy(alpha = 0.85f), CircleShape)
                )
            }
        }
    }
}

/**
 * Draw-phase-only live celestial stage animation behind TitoDevVinylEmblem (zero per-frame shaders!).
 */
@Composable
fun TitoDevVinylStageAnimation(
    vinylStyle: TitoDevVinylStyle,
    isPlaying: Boolean,
    visualizerSnapshot: AudioVisualizerSnapshot = AudioVisualizerSnapshot.SILENT,
    modifier: Modifier = Modifier,
    visualizerSnapshotProvider: (() -> AudioVisualizerSnapshot)? = null
) {
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canAnimateStage = perfState.canAnimateGeneral && isScreenActive && isPlaying

    if (!canAnimateStage) return

    val infiniteTransition = rememberInfiniteTransition(label = "TitoStageAnim")
    val orbitPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "TitoOrbitPhase"
    )
    val twinklePhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "TitoTwinklePhase"
    )

    val stageAccent = remember(vinylStyle) {
        when (vinylStyle) {
            TitoDevVinylStyle.COTTON_NEBULA -> Color(0xFFA8E6FF)
            TitoDevVinylStyle.PEARL_ROSE_GOLD -> Color(0xFFFFD8C2)
            TitoDevVinylStyle.PASTEL_AURORA -> Color(0xFFB2F2E8)
            else -> Color(0xFFFFA6C9)
        }
    }

    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val minD = minOf(w, h)
            val orbitStroke = Stroke(width = 1.4f)
            val starPath = Path()

            onDrawBehind {
                val orbit = orbitPhaseState.value
                val twinkle = twinklePhaseState.value
                val snap = visualizerSnapshotProvider?.invoke() ?: visualizerSnapshot
                val beat = snap.drumBeat

                // Subtle dual constellation orbit rings
                drawCircle(
                    color = Color(0xFFFFA6C9).copy(alpha = 0.14f + 0.12f * beat),
                    radius = minD * (0.37f + 0.018f * beat),
                    center = Offset(cx, cy),
                    style = orbitStroke
                )
                drawCircle(
                    color = stageAccent.copy(alpha = 0.11f + 0.10f * twinkle),
                    radius = minD * (0.44f + 0.014f * twinkle),
                    center = Offset(cx, cy),
                    style = orbitStroke
                )

                // 6 orbiting celestial pastel stars
                for (i in 0 until 6) {
                    val angle = orbit * 2.0 * PI + i * (PI / 3.0)
                    val orbitR = minD * (if (i % 2 == 0) 0.37f else 0.44f)
                    val sx = cx + orbitR * cos(angle).toFloat()
                    val sy = cy + orbitR * sin(angle).toFloat()
                    val tw = ((sin(twinkle * PI + i * 0.9) + 1.0) * 0.5).toFloat()
                    val starCol = when (i % 3) {
                        0 -> Color(0xFFFFD6E8)
                        1 -> stageAccent
                        else -> Color(0xFFFFE5B4)
                    }
                    drawTitoStar(
                        path = starPath,
                        center = Offset(sx, sy),
                        outerRadius = (6.5f + 3.5f * tw + 2.5f * beat),
                        innerRadius = (2.8f + 1.6f * tw),
                        color = starCol.copy(alpha = (0.42f + 0.42f * tw).coerceAtMost(0.92f))
                    )
                }

                // 8 soft drifting sakura stardust sparkles around corners
                for (j in 0 until 8) {
                    val fx = ((j * 41 + 13) % 88) / 100f + 0.06f
                    val fy = (((j * 29 + 19) % 82) / 100f + 0.08f - orbit * 0.15f + 1f) % 1f
                    val alpha = 0.18f + 0.38f * ((sin(twinkle * 2.0 * PI + j) + 1.0) * 0.5).toFloat()
                    drawCircle(
                        color = if (j % 2 == 0) Color(0xFFFFF0F6).copy(alpha = alpha) else stageAccent.copy(alpha = alpha),
                        radius = 2.4f + (j % 3) * 0.9f,
                        center = Offset(w * fx, h * fy)
                    )
                }
            }
        }
    )
}

/**
 * Complete Flagship Player Card for DEV_TITO (Pastel Pink Starlight Red Panda Developer Edition).
 */
@Composable
fun TitoDevAlbumArtCard(
    vinylStyle: TitoDevVinylStyle,
    isPlaying: Boolean,
    visualizerSnapshot: AudioVisualizerSnapshot = AudioVisualizerSnapshot.SILENT,
    emblemRotationDegrees: Float,
    animatedScale: Float,
    modifier: Modifier = Modifier,
    visualizerSnapshotProvider: (() -> AudioVisualizerSnapshot)? = null,
    emblemRotationProvider: (() -> Float)? = null
) {
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canAnimateCard = perfState.canAnimateGeneral && isScreenActive && isPlaying

    val cardBorderBrush = remember(vinylStyle) {
        val colors = when (vinylStyle) {
            TitoDevVinylStyle.COTTON_NEBULA -> listOf(Color(0xFFFFB6E6), Color(0xFFA8E6FF), Color(0xFFD1B3FF), Color(0xFFFFD6E8), Color(0xFFFFB6E6))
            TitoDevVinylStyle.PEARL_ROSE_GOLD -> listOf(Color(0xFFFFF3E6), Color(0xFFFFC4B5), Color(0xFFFFA6C9), Color(0xFFFFE5B4), Color(0xFFFFF3E6))
            TitoDevVinylStyle.PASTEL_AURORA -> listOf(Color(0xFFFFB6D9), Color(0xFFB2F2E8), Color(0xFFFFE0B2), Color(0xFFD1C4E9), Color(0xFFFFB6D9))
            else -> listOf(Color(0xFFFFD6E8), Color(0xFFFFA6C9), Color(0xFFF48FB1), Color(0xFFFFE5B4), Color(0xFFFFD6E8))
        }
        Brush.sweepGradient(colors = colors)
    }

    val topStripeBrush = remember(vinylStyle) {
        val colors = when (vinylStyle) {
            TitoDevVinylStyle.COTTON_NEBULA -> listOf(Color(0xFFFFA6C9), Color(0xFFA8E6FF), Color(0xFFD1B3FF), Color(0xFFFFA6C9))
            TitoDevVinylStyle.PEARL_ROSE_GOLD -> listOf(Color(0xFFE89EB8), Color(0xFFFFE4D6), Color(0xFFFFF5EE), Color(0xFFFFA6C9))
            else -> listOf(Color(0xFFF48FB1), Color(0xFFFFA6C9), Color(0xFFFFD6E8), Color(0xFFFFE5B4), Color(0xFFFFA6C9))
        }
        Brush.horizontalGradient(colors)
    }

    val cardBackdropBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF471835).copy(alpha = 0.72f),
                Color(0xFF230C1B).copy(alpha = 0.92f),
                Color(0xFF140710)
            )
        )
    }

    val pillBorderBrush = remember {
        Brush.horizontalGradient(listOf(Color(0xFFF48FB1), Color(0xFFFFD6E8), Color(0xFFF48FB1)))
    }

    val beatProvider: () -> Float = {
        (visualizerSnapshotProvider?.invoke() ?: visualizerSnapshot).drumBeat
    }

    Card(
        modifier = modifier
            .fillMaxWidth(0.85f)
            .aspectRatio(1f)
            .scale(animatedScale)
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = Color(0xFFFFA6C9).copy(alpha = 0.45f),
                spotColor = Color(0xFFF48FB1).copy(alpha = 0.55f)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A0915)),
        border = BorderStroke(width = 2.2.dp, brush = cardBorderBrush)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cardBackdropBrush)
            )

            TitoDevVinylStageAnimation(
                vinylStyle = vinylStyle,
                isPlaying = isPlaying,
                visualizerSnapshot = visualizerSnapshot,
                visualizerSnapshotProvider = visualizerSnapshotProvider,
                modifier = Modifier.fillMaxSize()
            )

            // Celestial Corner Brackets & 4 Glowing Corner Stars (zero-alloc drawWithCache!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val inset = 9.dp.toPx()
                        val arm = 14.dp.toPx()
                        val strokeW = 1.7.dp.toPx()
                        val starPath = Path()
                        val starR = 4.6.dp.toPx()
                        val starIn = 2.1.dp.toPx()
                        val starOff = inset + 5.dp.toPx()
                        val cornerStars = arrayOf(
                            Offset(starOff, starOff),
                            Offset(w - starOff, starOff),
                            Offset(starOff, h - starOff),
                            Offset(w - starOff, h - starOff)
                        )
                        onDrawBehind {
                            val liveBeat = beatProvider()
                            val alpha = (0.56f + 0.36f * liveBeat).coerceAtMost(0.95f)
                            val col = Color(0xFFFFB6D0).copy(alpha = alpha)
                            drawLine(col, Offset(inset, inset), Offset(inset + arm, inset), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(inset, inset), Offset(inset, inset + arm), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(w - inset - arm, inset), Offset(w - inset, inset), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(w - inset, inset), Offset(w - inset, inset + arm), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(inset, h - inset), Offset(inset + arm, h - inset), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(inset, h - inset - arm), Offset(inset, h - inset), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(w - inset - arm, h - inset), Offset(w - inset, h - inset), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(w - inset, h - inset - arm), Offset(w - inset, h - inset), strokeW, StrokeCap.Round)
                            val starCol = Color(0xFFFFE5B4).copy(alpha = (0.68f + 0.28f * liveBeat).coerceAtMost(1f))
                            for (pt in cornerStars) {
                                drawTitoStar(starPath, pt, starR, starIn, starCol)
                            }
                        }
                    }
            )

            // Bottom Pastel Pink LED Equalizer Visualizer
            BottomCardLedEqualizer(
                isPlaying = isPlaying,
                theme = PlayerThemeOption.DEV_TITO,
                visualizerSnapshot = visualizerSnapshot,
                visualizerSnapshotProvider = visualizerSnapshotProvider,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .align(Alignment.BottomCenter)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Shimmering Pastel Sakura Top Ribbon
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(topStripeBrush)
                ) {
                    if (canAnimateCard) {
                        TitoDevCardTopShimmer(modifier = Modifier.fillMaxSize())
                    }
                }

                // Header Telemetry Strip: Live Dot + TITO pill + Vinyl Style tag
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(0.75f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TitoDevCardLiveDot(active = canAnimateCard, isPlaying = isPlaying)
                        Text(
                            text = if (isPlaying) "STAR" else "IDLE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = if (isPlaying) Color(0xFFFFD6E8) else Color(0xFFFFA6C9).copy(alpha = 0.72f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF280D20),
                        border = BorderStroke(1.2.dp, pillBorderBrush)
                    ) {
                        Text(
                            text = "★ TITO 🌸",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = Color(0xFFFFF4F8),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1.1f),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF2E1024).copy(alpha = 0.90f),
                            border = BorderStroke(0.9.dp, Color(0xFFFFA6C9).copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = vinylStyle.badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    letterSpacing = 0.4.sp
                                ),
                                color = Color(0xFFFFD6E8),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Centerpiece: Spinning Pastel Pink Red Panda Vinyl Emblem
                TitoDevVinylEmblem(
                    vinylStyle = vinylStyle,
                    rotationDegrees = emblemRotationDegrees,
                    isPlaying = isPlaying,
                    visualizerSnapshot = visualizerSnapshot,
                    visualizerSnapshotProvider = visualizerSnapshotProvider,
                    rotationDegreesProvider = emblemRotationProvider,
                    size = 152.dp,
                    modifier = Modifier.graphicsLayer {
                        val sc = 1.0f + beatProvider() * 0.13f
                        scaleX = sc
                        scaleY = sc
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun TitoDevCardTopShimmer(modifier: Modifier = Modifier) {
    val cardAnim = rememberInfiniteTransition(label = "TitoDevTopShimmer")
    val barShimmerState = cardAnim.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "TitoDevTopBarShimmer"
    )
    Box(
        modifier = modifier.drawWithCache {
            val shimmerW = (size.width * 0.36f).coerceAtLeast(1f)
            val cachedShimmer = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color(0xFFFFF8FB).copy(alpha = 0.90f), Color.Transparent),
                startX = 0f,
                endX = shimmerW
            )
            onDrawBehind {
                val left = size.width * barShimmerState.value - shimmerW * 0.5f
                translate(left = left) {
                    drawRect(
                        brush = cachedShimmer,
                        size = Size(shimmerW, size.height)
                    )
                }
            }
        }
    )
}

@Composable
private fun TitoDevCardLiveDot(
    active: Boolean,
    isPlaying: Boolean
) {
    if (active) {
        val anim = rememberInfiniteTransition(label = "TitoCardLiveDot")
        val alphaState = anim.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "TitoLiveDotAlpha"
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer { alpha = alphaState.value }
                .clip(CircleShape)
                .background(Color(0xFFFFD6E8))
        )
    } else {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (isPlaying) Color(0xFFFFA6C9) else Color(0xFFFFA6C9).copy(alpha = 0.45f))
        )
    }
}
