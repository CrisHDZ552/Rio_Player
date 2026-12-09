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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.core.content.ContextCompat
import com.example.rio_player.R
import com.example.rio_player.player.AudioVisualizerSnapshot
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import com.example.rio_player.ui.theme.drawCuteVaquitaHead
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Exclusive Garnet / Pomegranate Cow Vinyl Collection for DEV_JOEL (7 distinct pressings).
 */
enum class JoelDevVinylStyle(
    val displayName: String,
    val subtitle: String,
    val badgeLabel: String
) {
    GARNET_PASTURE("Granada Vaquita", "Vinilo granada profundo con manchitas y brillo rubí", "GARNET COW LP"),
    RUBY_CRYSTAL("Rubí Granada", "Prensado translúcido granate cristal con destellos rosados", "RUBY GARNET"),
    MILK_AND_SPOTS("Vaquita Clásica", "Marmoleado crema láctea con manchas granate oscuro", "MILK & SPOTS"),
    WINE_VELVET("Terciopelo Vino", "Edición oscura borgoña aterciopelada con reflejo carmesí", "WINE VELVET"),
    POMEGRANATE_GOLD("Granada Dorada", "Prensado granate real con acentos oro y cencerro cálido", "GARNET GOLD"),
    ROSE_GARNET_AURORA("Aurora Granate", "Olas iridiscentes granada, coral rosa y crema perlado", "GARNET AURORA"),
    PIXEL_8BIT_COW("Vaquita 8-Bit", "Disco y vaquita granada en pixel art retro de 8-bits", "8-BIT COW LP")
}

private val cachedGarnetCowSprites = ConcurrentHashMap<Int, ImageBitmap>()

// Pre-rendered 32x32 pixel-art garnet vinyl disc (1 drawImage instead of ~800 drawRects/frame!)
private val cachedJoel8BitDiscBitmap: ImageBitmap by lazy {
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
                    dist >= 0.92f -> if ((gx + gy) % 2 == 0) 0xFFE5395B.toInt() else 0xFFFF8FA3.toInt()
                    dist >= 0.87f -> 0xFF4A0B1C.toInt()
                    dist >= 0.34f -> {
                        val ringIdx = ((dist - 0.34f) * 20f).toInt()
                        val isSpecular = (gx < mid && gy < mid) && (gx + gy in 11..15)
                        val isSpot = ((gx * 7 + gy * 13) % 29 == 0) && dist in 0.44f..0.82f
                        when {
                            isSpot -> 0xFFFFF8F2.toInt()
                            isSpecular -> 0xFFFF8FA3.toInt()
                            ringIdx % 3 == 0 -> 0xFF6B0F28.toInt()
                            ringIdx % 2 == 0 -> 0xFF360814.toInt()
                            else -> 0xFF21050C.toInt()
                        }
                    }
                    else -> 0xFF140508.toInt()
                }
                pixels[gy * grid + gx] = pixelColor
            }
        }
    }
    android.graphics.Bitmap.createBitmap(pixels, grid, grid, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
private fun rememberPixelatedGarnetCowBitmap(gridSize: Int = 24): ImageBitmap? {
    val context = LocalContext.current
    val existing = cachedGarnetCowSprites[gridSize]
    val state by produceState<ImageBitmap?>(initialValue = existing, context, gridSize) {
        if (value != null) return@produceState
        val built = withContext(Dispatchers.Default) {
            try {
                val opts = android.graphics.BitmapFactory.Options().apply { inScaled = false }
                val raw = android.graphics.BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.logo_joel_player,
                    opts
                ) ?: return@withContext null
                val tiny = android.graphics.Bitmap.createScaledBitmap(raw, gridSize, gridSize, true)

                val out = android.graphics.Bitmap.createBitmap(
                    gridSize,
                    gridSize,
                    android.graphics.Bitmap.Config.ARGB_8888
                )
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
                                lum < 38f -> android.graphics.Color.rgb(20, 5, 8)
                                lum < 92f -> android.graphics.Color.rgb(92, 16, 37)
                                lum < 152f -> android.graphics.Color.rgb(229, 57, 91)
                                lum < 210f -> android.graphics.Color.rgb(255, 158, 176)
                                else -> android.graphics.Color.rgb(255, 248, 242)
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
            cachedGarnetCowSprites[gridSize] = built
            value = built
        }
    }
    return state
}

/**
 * Spinning Garnet Cow Vinyl Disc Emblem for DEV_JOEL.
 * Hardware-cached via CompositingStrategy.Offscreen + drawWithCache so rotation is pure GPU blit!
 */
@Composable
fun JoelDevVinylEmblem(
    vinylStyle: JoelDevVinylStyle,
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

    val isPixel8Bit = (vinylStyle == JoelDevVinylStyle.PIXEL_8BIT_COW)
    val pixelCowBitmap = if (isPixel8Bit) rememberPixelatedGarnetCowBitmap(gridSize = 24) else null

    val ringStrokeThin = remember { Stroke(width = 2.6f) }
    val ringStrokeThick = remember { Stroke(width = 4.6f) }

    val primaryAccent = remember(vinylStyle) {
        when (vinylStyle) {
            JoelDevVinylStyle.GARNET_PASTURE -> Color(0xFFE5395B)
            JoelDevVinylStyle.RUBY_CRYSTAL -> Color(0xFFFF6B86)
            JoelDevVinylStyle.MILK_AND_SPOTS -> Color(0xFFFFF0E8)
            JoelDevVinylStyle.WINE_VELVET -> Color(0xFFC21842)
            JoelDevVinylStyle.POMEGRANATE_GOLD -> Color(0xFFFFD180)
            JoelDevVinylStyle.ROSE_GARNET_AURORA -> Color(0xFFFF8FA3)
            JoelDevVinylStyle.PIXEL_8BIT_COW -> Color(0xFFE5395B)
        }
    }

    val centerLabelColors = remember(vinylStyle) {
        when (vinylStyle) {
            JoelDevVinylStyle.POMEGRANATE_GOLD -> listOf(Color(0xFFFFF3E0), Color(0xFFFFD180), Color(0xFFE5395B))
            JoelDevVinylStyle.MILK_AND_SPOTS -> listOf(Color(0xFFFFF8F2), Color(0xFFFF9EB0), Color(0xFFB8173D))
            JoelDevVinylStyle.ROSE_GARNET_AURORA -> listOf(Color(0xFFFFD6DE), Color(0xFFE5395B), Color(0xFFFFD180))
            JoelDevVinylStyle.WINE_VELVET -> listOf(Color(0xFFFF8FA3), Color(0xFFB8173D), Color(0xFF7A0C26))
            else -> listOf(Color(0xFFFFB3C1), Color(0xFFE5395B), Color(0xFFB8173D))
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
                            color = primaryAccent.copy(alpha = (0.15f + 0.24f * beat).coerceAtMost(0.45f)),
                            radius = r * (1.03f + 0.055f * beat),
                            center = c,
                            style = ringStrokeThick
                        )
                        drawCircle(
                            color = Color(0xFFFFD6DE).copy(alpha = (0.12f + 0.24f * subBass).coerceAtMost(0.42f)),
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
                            JoelDevVinylStyle.GARNET_PASTURE -> Brush.radialGradient(
                                colors = listOf(Color(0xFF4D0C1E), Color(0xFF2B0711), Color(0xFF140508)),
                                center = center,
                                radius = radius
                            )
                            JoelDevVinylStyle.RUBY_CRYSTAL -> Brush.radialGradient(
                                colors = listOf(Color(0xFFFF8FA3), Color(0xFFE5395B), Color(0xFF9B1130), Color(0xFF450817)),
                                center = center,
                                radius = radius
                            )
                            JoelDevVinylStyle.MILK_AND_SPOTS -> Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFFFF8F2),
                                    Color(0xFFFFD6DE),
                                    Color(0xFF520D1F),
                                    Color(0xFFFFF8F2),
                                    Color(0xFFFF9EB0),
                                    Color(0xFFFFF8F2)
                                ),
                                center = center
                            )
                            JoelDevVinylStyle.WINE_VELVET -> Brush.radialGradient(
                                colors = listOf(Color(0xFF70102A), Color(0xFF3B0816), Color(0xFF1A050A)),
                                center = center,
                                radius = radius
                            )
                            JoelDevVinylStyle.POMEGRANATE_GOLD -> Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFFFE4B5),
                                    Color(0xFFD81B48),
                                    Color(0xFFFFF3E0),
                                    Color(0xFF8E102E),
                                    Color(0xFFFFD180),
                                    Color(0xFFFFE4B5)
                                ),
                                center = center
                            )
                            JoelDevVinylStyle.ROSE_GARNET_AURORA -> Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFFF8FA3),
                                    Color(0xFFE5395B),
                                    Color(0xFFFFD180),
                                    Color(0xFFB8173D),
                                    Color(0xFFFF8FA3)
                                ),
                                center = center
                            )
                            JoelDevVinylStyle.PIXEL_8BIT_COW -> Brush.radialGradient(
                                colors = listOf(Color(0xFF330815), Color(0xFF140508)),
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

                        onDrawBehind {
                            if (isPixel8Bit) {
                                drawImage(
                                    image = cachedJoel8BitDiscBitmap,
                                    dstOffset = IntOffset.Zero,
                                    dstSize = dstIntSize,
                                    filterQuality = FilterQuality.None
                                )
                            } else {
                                drawCircle(brush = discBaseBrush, radius = radius, center = center)

                                // Concentric micro-grooves
                                val isLightDisc = vinylStyle == JoelDevVinylStyle.MILK_AND_SPOTS ||
                                    vinylStyle == JoelDevVinylStyle.POMEGRANATE_GOLD
                                val grooveBase = if (isLightDisc) Color(0xFF520D1F) else Color(0xFFFFB3C1)
                                for (g in 1..14) {
                                    val gr = radius * (0.37f + g * 0.041f)
                                    val alpha = if (g % 3 == 0) 0.22f else 0.10f
                                    drawCircle(color = grooveBase.copy(alpha = alpha), radius = gr, center = center, style = grooveStroke)
                                }

                                // Pressing-specific collector details (cow spots & mini vaquitas!)
                                when (vinylStyle) {
                                    JoelDevVinylStyle.GARNET_PASTURE -> {
                                        for (s in 0 until 6) {
                                            val ang = s * (PI / 3.0)
                                            val sr = radius * (if (s % 2 == 0) 0.72f else 0.62f)
                                            val sx = center.x + sr * cos(ang).toFloat()
                                            val sy = center.y + sr * sin(ang).toFloat()
                                            drawCuteVaquitaHead(
                                                center = Offset(sx, sy),
                                                radius = radius * 0.072f,
                                                rotationDeg = (s * 60f),
                                                alpha = 0.78f
                                            )
                                        }
                                    }
                                    JoelDevVinylStyle.RUBY_CRYSTAL -> {
                                        for (f in 0 until 8) {
                                            val ang = f * (PI / 4.0) + 0.2
                                            val sx = center.x + radius * 0.68f * cos(ang).toFloat()
                                            val sy = center.y + radius * 0.68f * sin(ang).toFloat()
                                            drawCircle(
                                                color = Color(0xFFFFF8F2).copy(alpha = 0.65f),
                                                radius = radius * 0.036f,
                                                center = Offset(sx, sy)
                                            )
                                        }
                                    }
                                    JoelDevVinylStyle.MILK_AND_SPOTS -> {
                                        // Holstein dark-garnet cow spots stamped around the creamy pressing
                                        for (i in 0 until 12) {
                                            val ang = i * 0.55
                                            val dist = radius * (0.50f + (i % 4) * 0.105f)
                                            drawCircle(
                                                color = Color(0xFF4A0B1C).copy(alpha = 0.52f),
                                                radius = radius * (0.042f + (i % 3) * 0.018f),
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

            // Center label medallion with Garnet Cow logo (or User's Pinned Icon!)
            val pinnedIcon = rememberActivePinnedIcon()
            val labelFraction = 0.44f
            Box(
                modifier = Modifier
                    .size(size * labelFraction)
                    .clip(CircleShape)
                    .background(Color(0xFF140508))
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
                } else if (isPixel8Bit && pixelCowBitmap != null) {
                    Image(
                        bitmap = pixelCowBitmap,
                        contentDescription = "Vaquita 8-Bit Granada",
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.logo_joel_player),
                        contentDescription = "Joel Dev Vaquita Granada",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
                // Tiny vinyl spindle hole
                Box(
                    modifier = Modifier
                        .size(size * 0.052f)
                        .clip(CircleShape)
                        .background(Color(0xFF140508))
                        .border(1.dp, Color(0xFFFFB3C1).copy(alpha = 0.85f), CircleShape)
                )
            }
        }
    }
}

/**
 * Draw-phase-only live garnet vaquita stage animation behind JoelDevVinylEmblem (zero per-frame shaders!).
 */
@Composable
fun JoelDevVinylStageAnimation(
    vinylStyle: JoelDevVinylStyle,
    isPlaying: Boolean,
    visualizerSnapshot: AudioVisualizerSnapshot = AudioVisualizerSnapshot.SILENT,
    modifier: Modifier = Modifier,
    visualizerSnapshotProvider: (() -> AudioVisualizerSnapshot)? = null
) {
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canAnimateStage = perfState.canAnimateGeneral && isScreenActive && isPlaying

    if (!canAnimateStage) return

    val infiniteTransition = rememberInfiniteTransition(label = "JoelStageAnim")
    val orbitPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "JoelOrbitPhase"
    )
    val bouncePhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "JoelBouncePhase"
    )

    val stageAccent = remember(vinylStyle) {
        when (vinylStyle) {
            JoelDevVinylStyle.POMEGRANATE_GOLD -> Color(0xFFFFD180)
            JoelDevVinylStyle.MILK_AND_SPOTS -> Color(0xFFFFF0E8)
            JoelDevVinylStyle.ROSE_GARNET_AURORA -> Color(0xFFFF8FA3)
            else -> Color(0xFFE5395B)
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

            onDrawBehind {
                val orbit = orbitPhaseState.value
                val bounce = bouncePhaseState.value
                val snap = visualizerSnapshotProvider?.invoke() ?: visualizerSnapshot
                val beat = snap.drumBeat

                // Subtle dual garnet orbit rings
                drawCircle(
                    color = Color(0xFFE5395B).copy(alpha = 0.16f + 0.14f * beat),
                    radius = minD * (0.37f + 0.018f * beat),
                    center = Offset(cx, cy),
                    style = orbitStroke
                )
                drawCircle(
                    color = stageAccent.copy(alpha = 0.12f + 0.10f * bounce),
                    radius = minD * (0.44f + 0.014f * bounce),
                    center = Offset(cx, cy),
                    style = orbitStroke
                )

                // 6 orbiting cute mini vaquitas around the vinyl!
                for (i in 0 until 6) {
                    val angle = orbit * 2.0 * PI + i * (PI / 3.0)
                    val orbitR = minD * (if (i % 2 == 0) 0.37f else 0.44f)
                    val sx = cx + orbitR * cos(angle).toFloat()
                    val sy = cy + orbitR * sin(angle).toFloat()
                    val tw = ((sin(bounce * PI + i * 0.9) + 1.0) * 0.5).toFloat()
                    drawCuteVaquitaHead(
                        center = Offset(sx, sy),
                        radius = (7.2f + 2.4f * tw + 2.2f * beat),
                        rotationDeg = ((tw - 0.5f) * 18f),
                        alpha = (0.52f + 0.38f * tw).coerceAtMost(0.95f)
                    )
                }

                // 8 soft drifting pomegranate ruby pearls around corners
                for (j in 0 until 8) {
                    val fx = ((j * 41 + 13) % 88) / 100f + 0.06f
                    val fy = (((j * 29 + 19) % 82) / 100f + 0.08f - orbit * 0.15f + 1f) % 1f
                    val alpha = 0.20f + 0.38f * ((sin(bounce * 2.0 * PI + j) + 1.0) * 0.5).toFloat()
                    drawCircle(
                        color = if (j % 2 == 0) Color(0xFFFFD6DE).copy(alpha = alpha) else stageAccent.copy(alpha = alpha),
                        radius = 2.4f + (j % 3) * 0.9f,
                        center = Offset(w * fx, h * fy)
                    )
                }
            }
        }
    )
}

/**
 * Complete Flagship Player Card for DEV_JOEL (Garnet Cow Developer Edition).
 */
@Composable
fun JoelDevAlbumArtCard(
    vinylStyle: JoelDevVinylStyle,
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
            JoelDevVinylStyle.POMEGRANATE_GOLD -> listOf(Color(0xFFFFF3E0), Color(0xFFFFD180), Color(0xFFE5395B), Color(0xFFB8173D), Color(0xFFFFF3E0))
            JoelDevVinylStyle.MILK_AND_SPOTS -> listOf(Color(0xFFFFF8F2), Color(0xFFFF9EB0), Color(0xFFE5395B), Color(0xFF7A0C26), Color(0xFFFFF8F2))
            else -> listOf(Color(0xFFFFB3C1), Color(0xFFE5395B), Color(0xFFB8173D), Color(0xFFFF8FA3), Color(0xFFFFB3C1))
        }
        Brush.sweepGradient(colors = colors)
    }

    val topStripeBrush = remember(vinylStyle) {
        val colors = when (vinylStyle) {
            JoelDevVinylStyle.POMEGRANATE_GOLD -> listOf(Color(0xFFB8173D), Color(0xFFE5395B), Color(0xFFFFD180), Color(0xFFE5395B))
            JoelDevVinylStyle.MILK_AND_SPOTS -> listOf(Color(0xFFB8173D), Color(0xFFFF9EB0), Color(0xFFFFF8F2), Color(0xFFE5395B))
            else -> listOf(Color(0xFF8E102E), Color(0xFFE5395B), Color(0xFFFFB3C1), Color(0xFFE5395B), Color(0xFFB8173D))
        }
        Brush.horizontalGradient(colors)
    }

    val cardBackdropBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF4D0D1F).copy(alpha = 0.74f),
                Color(0xFF260710).copy(alpha = 0.92f),
                Color(0xFF140508)
            )
        )
    }

    val pillBorderBrush = remember {
        Brush.horizontalGradient(listOf(Color(0xFFB8173D), Color(0xFFFFB3C1), Color(0xFFB8173D)))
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
                ambientColor = Color(0xFFE5395B).copy(alpha = 0.45f),
                spotColor = Color(0xFFB8173D).copy(alpha = 0.58f)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A060B)),
        border = BorderStroke(width = 2.2.dp, brush = cardBorderBrush)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cardBackdropBrush)
            )

            JoelDevVinylStageAnimation(
                vinylStyle = vinylStyle,
                isPlaying = isPlaying,
                visualizerSnapshot = visualizerSnapshot,
                visualizerSnapshotProvider = visualizerSnapshotProvider,
                modifier = Modifier.fillMaxSize()
            )

            // Garnet Corner Brackets & 4 Cute Corner Vaquitas (zero-alloc drawWithCache!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val inset = 9.dp.toPx()
                        val arm = 14.dp.toPx()
                        val strokeW = 1.7.dp.toPx()
                        val cowR = 5.4.dp.toPx()
                        val cowOff = inset + 6.5.dp.toPx()
                        val cornerCows = arrayOf(
                            Offset(cowOff, cowOff),
                            Offset(w - cowOff, cowOff),
                            Offset(cowOff, h - cowOff),
                            Offset(w - cowOff, h - cowOff)
                        )
                        onDrawBehind {
                            val liveBeat = beatProvider()
                            val alpha = (0.58f + 0.36f * liveBeat).coerceAtMost(0.95f)
                            val col = Color(0xFFFF8FA3).copy(alpha = alpha)
                            drawLine(col, Offset(inset, inset), Offset(inset + arm, inset), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(inset, inset), Offset(inset, inset + arm), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(w - inset - arm, inset), Offset(w - inset, inset), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(w - inset, inset), Offset(w - inset, inset + arm), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(inset, h - inset), Offset(inset + arm, h - inset), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(inset, h - inset - arm), Offset(inset, h - inset), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(w - inset - arm, h - inset), Offset(w - inset, h - inset), strokeW, StrokeCap.Round)
                            drawLine(col, Offset(w - inset, h - inset - arm), Offset(w - inset, h - inset), strokeW, StrokeCap.Round)
                            val cowAlpha = (0.72f + 0.25f * liveBeat).coerceAtMost(1f)
                            for (pt in cornerCows) {
                                drawCuteVaquitaHead(center = pt, radius = cowR, alpha = cowAlpha)
                            }
                        }
                    }
            )

            // Bottom Garnet LED Equalizer Visualizer
            BottomCardLedEqualizer(
                isPlaying = isPlaying,
                theme = PlayerThemeOption.DEV_JOEL,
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
                // Shimmering Garnet Top Ribbon
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(topStripeBrush)
                ) {
                    if (canAnimateCard) {
                        JoelDevCardTopShimmer(modifier = Modifier.fillMaxSize())
                    }
                }

                // Header Telemetry Strip: Live Dot + JOEL DEV pill + Vinyl Style tag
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
                        JoelDevCardLiveDot(active = canAnimateCard, isPlaying = isPlaying)
                        Text(
                            text = if (isPlaying) "MOO" else "IDLE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = if (isPlaying) Color(0xFFFFD6DE) else Color(0xFFFF8FA3).copy(alpha = 0.72f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF2B0A13),
                        border = BorderStroke(1.2.dp, pillBorderBrush)
                    ) {
                        Text(
                            text = "🐮 JOEL DEV",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = Color(0xFFFFF4F6),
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
                            color = Color(0xFF330C17).copy(alpha = 0.90f),
                            border = BorderStroke(0.9.dp, Color(0xFFE5395B).copy(alpha = 0.62f))
                        ) {
                            Text(
                                text = vinylStyle.badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    letterSpacing = 0.4.sp
                                ),
                                color = Color(0xFFFFD6DE),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Centerpiece: Spinning Garnet Cow Vinyl Emblem
                JoelDevVinylEmblem(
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
private fun JoelDevCardTopShimmer(modifier: Modifier = Modifier) {
    val cardAnim = rememberInfiniteTransition(label = "JoelDevTopShimmer")
    val barShimmerState = cardAnim.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "JoelDevTopBarShimmer"
    )
    Box(
        modifier = modifier.drawWithCache {
            val shimmerW = (size.width * 0.36f).coerceAtLeast(1f)
            val cachedShimmer = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color(0xFFFFF4F6).copy(alpha = 0.90f), Color.Transparent),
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
private fun JoelDevCardLiveDot(
    active: Boolean,
    isPlaying: Boolean
) {
    if (active) {
        val anim = rememberInfiniteTransition(label = "JoelCardLiveDot")
        val alphaState = anim.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "JoelLiveDotAlpha"
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer { alpha = alphaState.value }
                .clip(CircleShape)
                .background(Color(0xFFFFB3C1))
        )
    } else {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (isPlaying) Color(0xFFE5395B) else Color(0xFFE5395B).copy(alpha = 0.45f))
        )
    }
}
