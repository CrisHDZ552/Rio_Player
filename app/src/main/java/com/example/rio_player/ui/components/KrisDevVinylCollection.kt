package com.example.rio_player.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class KrisDevVinylStyle(
    val displayName: String,
    val subtitle: String,
    val badgeLabel: String
) {
    CYBER_COBALT("Cobalto Neón", "Vinilo obsidiana • Aro azul neón eléctrico", "CYBER BLUE LP"),
    MATRIX_EMERALD("Código Ciberazul", "Lluvia de datos en azul neón cristalino", "CYBER CODE LP"),
    AURORA_BOREALIS("Aurora Ártica", "Olas iridiscentes azul glaciar y zafiro", "ARCTIC AURORA"),
    REACTOR_PLASMA("Reactor Arc Azul", "Núcleo eléctrico plasma azul sobrecargado", "ARC REACTOR LP"),
    TITANIUM_CIRCUIT("Circuito Ciber-PCB", "Edición metálica titanio • Pistas azul neón", "CYBER PCB LP"),
    OCEAN_NEBULA("Nebulosa Abisal", "Salpicado galáctico cian neón y zafiro", "ABYSS NEBULA"),
    PIXEL_8BIT_OTTER("Vinilo 8-Bit Nutria", "Disco y nutria azul neón en pixel art retro", "8-BIT BLUE LP")
}

private val cachedBlueOtterSprites = ConcurrentHashMap<Int, ImageBitmap>()

// Pre-rendered 32x32 static pixel-art vinyl disc (turns ~760 drawRect + 1024 sqrt calls/frame into 1 drawImage!)
private val cachedKris8BitDiscBitmap: ImageBitmap by lazy {
    val grid = 32
    val mid = (grid - 1) / 2f
    val pixels = IntArray(grid * grid)
    for (gy in 0 until grid) {
        val dy = gy - mid
        val rowOff = gy * grid
        for (gx in 0 until grid) {
            val dx = gx - mid
            val dist = sqrt(dx * dx + dy * dy)
            if (dist > 15.6f) continue
            pixels[rowOff + gx] = when {
                dist > 14.35f -> when ((gx + gy) % 4) {
                    0 -> 0xFFB8F6FF.toInt()
                    1, 2 -> 0xFF00D4FF.toInt()
                    else -> 0xFF1A75FF.toInt()
                }
                dist in 6.75f..7.85f -> if ((gx + gy) % 3 == 0) 0xFF00F0FF.toInt() else 0xFF1A75FF.toInt()
                dist < 6.75f -> if ((gx + gy) % 2 == 0) 0xFF041733.toInt() else 0xFF020D22.toInt()
                else -> {
                    val isTopLeftSheen = (dx < -2f && dy < -2f && abs(dx - dy) < 2.2f && dist in 9.0f..13.5f)
                    val isBottomRightSheen = (dx > 2f && dy > 2f && abs(dx - dy) < 2.2f && dist in 9.0f..13.5f)
                    val ringBand = dist.toInt()
                    when {
                        isTopLeftSheen -> if (ringBand % 2 == 0) 0xD1B8F6FF.toInt() else 0xC700E5FF.toInt()
                        isBottomRightSheen -> 0xB81A75FF.toInt()
                        ringBand == 11 -> 0xFF020816.toInt()
                        ringBand % 2 == 0 -> 0xFF0B244D.toInt()
                        else -> 0xFF041128.toInt()
                    }
                }
            }
        }
    }
    android.graphics.Bitmap.createBitmap(pixels, grid, grid, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
private fun rememberPixelatedBlueOtterSprite(gridSize: Int = 22): ImageBitmap? {
    val context = LocalContext.current
    val existing = cachedBlueOtterSprites[gridSize]
    if (existing != null) return existing

    val spriteState = produceState<ImageBitmap?>(initialValue = null, context, gridSize) {
        value = withContext(Dispatchers.Default) {
            cachedBlueOtterSprites[gridSize] ?: try {
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 }
                val raw = android.graphics.BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.ic_launcher_otter_blue_art,
                    opts
                ) ?: return@withContext null

                val w = raw.width
                val h = raw.height
                val rawPixels = IntArray(w * h)
                raw.getPixels(rawPixels, 0, w, 0, 0, w, h)
                raw.recycle()

                var minX = w; var minY = h; var maxX = 0; var maxY = 0
                for (y in 0 until h) {
                    val rowOff = y * w
                    for (x in 0 until w) {
                        if (((rawPixels[rowOff + x] ushr 24) and 0xFF) > 40) {
                            if (x < minX) minX = x; if (x > maxX) maxX = x
                            if (y < minY) minY = y; if (y > maxY) maxY = y
                        }
                    }
                }
                if (maxX <= minX || maxY <= minY) {
                    minX = 0; minY = 0; maxX = w - 1; maxY = h - 1
                }

                val cropW = (maxX - minX + 1).coerceAtLeast(1)
                val cropH = (maxY - minY + 1).coerceAtLeast(1)
                val side = maxOf(cropW, cropH)
                val offX = minX - (side - cropW) / 2
                val offY = minY - (side - cropH) / 2

                val outPixels = IntArray(gridSize * gridSize)
                for (py in 0 until gridSize) {
                    val srcY = (offY + ((py + 0.5f) / gridSize) * side).toInt().coerceIn(0, h - 1)
                    val srcRow = srcY * w
                    val outRow = py * gridSize
                    for (px in 0 until gridSize) {
                        val srcX = (offX + ((px + 0.5f) / gridSize) * side).toInt().coerceIn(0, w - 1)
                        val pixel = rawPixels[srcRow + srcX]
                        val alpha = (pixel ushr 24) and 0xFF
                        outPixels[outRow + px] = if (alpha > 95) {
                            val r = (pixel ushr 16) and 0xFF
                            val g = (pixel ushr 8) and 0xFF
                            val b = pixel and 0xFF
                            val lum = (r * 3 + g * 5 + b * 2) / 10
                            when {
                                lum > 195 -> 0xFFB8F6FF.toInt()
                                lum > 145 -> 0xFF00E5FF.toInt()
                                lum > 92 -> 0xFF1A75FF.toInt()
                                else -> 0xFF062366.toInt()
                            }
                        } else {
                            0x00000000
                        }
                    }
                }
                android.graphics.Bitmap.createBitmap(outPixels, gridSize, gridSize, android.graphics.Bitmap.Config.ARGB_8888)
                    .asImageBitmap()
                    .also { cachedBlueOtterSprites[gridSize] = it }
            } catch (_: Exception) {
                null
            }
        }
    }
    return spriteState.value
}

@Composable
private fun KrisDev8BitVinylContent(
    rotationDegrees: Float,
    rotationProvider: (() -> Float)? = null,
    discSize: Dp,
    drumBeat: Float = 0f,
    drumBeatProvider: (() -> Float)? = null,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haloSize = discSize + 14.dp
    val pinnedIcon = rememberActivePinnedIcon()
    val otterSprite = rememberPixelatedBlueOtterSprite(gridSize = 22)
    val haloBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF00E5FF).copy(alpha = 0.72f),
                Color(0xFF1A75FF).copy(alpha = 0.52f),
                Color.Transparent
            )
        )
    }

    Box(
        modifier = modifier.size(haloSize),
        contentAlignment = Alignment.Center
    ) {
        // Draw-phase only halo & beat shockwave (zero recompositions, zero structural tree churn!)
        Box(
            modifier = Modifier
                .size(haloSize)
                .graphicsLayer {
                    val beat = if (isPlaying) (drumBeatProvider?.invoke() ?: drumBeat).coerceIn(0f, 1f) else 0f
                    val sc = 0.96f + beat * 0.24f
                    scaleX = sc
                    scaleY = sc
                    alpha = (0.58f + beat * 0.42f).coerceIn(0f, 1f)
                }
                .clip(CircleShape)
                .background(haloBrush)
        )

        Box(
            modifier = Modifier
                .size(discSize + 8.dp)
                .drawBehind {
                    val beat = if (isPlaying) (drumBeatProvider?.invoke() ?: drumBeat).coerceIn(0f, 1f) else 0f
                    if (beat > 0.08f) {
                        val r = (size.minDimension / 2f) * (1.0f + beat * 0.14f)
                        drawCircle(
                            color = Color(0xFF80F0FF).copy(alpha = (beat * 0.72f).coerceIn(0f, 0.78f)),
                            radius = r,
                            style = Stroke(width = (1.6f + beat * 2.0f).dp.toPx())
                        )
                    }
                }
        )

        Canvas(
            modifier = Modifier
                .size(discSize)
                .graphicsLayer {
                    val rawRot = rotationProvider?.invoke() ?: rotationDegrees
                    rotationZ = ((rawRot / 6f).toInt() * 6f)
                }
        ) {
            val side = size.minDimension.toInt().coerceAtLeast(1)
            val offsetX = ((size.width - side) / 2f).toInt()
            val offsetY = ((size.height - side) / 2f).toInt()
            drawImage(
                image = cachedKris8BitDiscBitmap,
                dstOffset = IntOffset(offsetX, offsetY),
                dstSize = IntSize(side, side),
                filterQuality = FilterQuality.None
            )

            if (pinnedIcon == null && otterSprite != null) {
                val spriteSide = (size.minDimension * 0.35f).toInt().coerceAtLeast(1)
                val topLeftX = ((size.width - spriteSide) / 2f).toInt()
                val topLeftY = ((size.height - spriteSide) / 2f).toInt()
                drawImage(
                    image = otterSprite,
                    dstOffset = IntOffset(topLeftX, topLeftY),
                    dstSize = IntSize(spriteSide, spriteSide),
                    filterQuality = FilterQuality.None
                )
            }
        }
        if (pinnedIcon != null) {
            Image(
                painter = painterResource(id = pinnedIcon.iconDrawableRes),
                contentDescription = pinnedIcon.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(discSize * 0.40f)
                    .graphicsLayer {
                        val rawRot = rotationProvider?.invoke() ?: rotationDegrees
                        rotationZ = ((rawRot / 6f).toInt() * 6f)
                    }
                    .clip(CircleShape)
                    .border(1.5.dp, Color(0xFF00E5FF), CircleShape)
            )
        }
    }
}

@Composable
fun KrisDevVinylEmblem(
    rotationDegrees: Float,
    vinylStyle: KrisDevVinylStyle = KrisDevVinylStyle.CYBER_COBALT,
    discSize: Dp = 176.dp,
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    rotationProvider: (() -> Float)? = null,
    drumBeatProvider: (() -> Float)? = null
) {
    if (vinylStyle == KrisDevVinylStyle.PIXEL_8BIT_OTTER) {
        KrisDev8BitVinylContent(
            rotationDegrees = rotationDegrees,
            rotationProvider = rotationProvider,
            discSize = discSize,
            drumBeat = drumBeat,
            drumBeatProvider = drumBeatProvider,
            isPlaying = isPlaying,
            modifier = modifier
        )
        return
    }

    val haloSize = discSize + 14.dp
    val labelSize = discSize * 0.432f

    val beat = if (isPlaying) drumBeat.coerceIn(0f, 1f) else 0f
    val auraGlowScale = 0.96f + (beat * 0.24f)
    val haloGain = 0.60f + (beat * 0.52f)

    val haloColors = when (vinylStyle) {
        KrisDevVinylStyle.CYBER_COBALT -> listOf(
            Color(0xFF00D4FF).copy(alpha = (0.52f * haloGain).coerceAtMost(0.90f)),
            Color(0xFF1A75FF).copy(alpha = (0.36f * haloGain).coerceAtMost(0.74f)),
            Color.Transparent
        )
        KrisDevVinylStyle.MATRIX_EMERALD -> listOf(
            Color(0xFF00F0FF).copy(alpha = (0.54f * haloGain).coerceAtMost(0.90f)),
            Color(0xFF0066FF).copy(alpha = (0.34f * haloGain).coerceAtMost(0.72f)),
            Color.Transparent
        )
        KrisDevVinylStyle.AURORA_BOREALIS -> listOf(
            Color(0xFF80F0FF).copy(alpha = (0.50f * haloGain).coerceAtMost(0.88f)),
            Color(0xFF2979FF).copy(alpha = (0.36f * haloGain).coerceAtMost(0.72f)),
            Color.Transparent
        )
        KrisDevVinylStyle.REACTOR_PLASMA -> listOf(
            Color(0xFFB8F6FF).copy(alpha = (0.52f * haloGain).coerceAtMost(0.90f)),
            Color(0xFF00B8FF).copy(alpha = (0.38f * haloGain).coerceAtMost(0.76f)),
            Color.Transparent
        )
        KrisDevVinylStyle.TITANIUM_CIRCUIT -> listOf(
            Color(0xFF7CE8FF).copy(alpha = (0.48f * haloGain).coerceAtMost(0.88f)),
            Color(0xFF1A75FF).copy(alpha = (0.32f * haloGain).coerceAtMost(0.70f)),
            Color.Transparent
        )
        KrisDevVinylStyle.OCEAN_NEBULA -> listOf(
            Color(0xFF00E5FF).copy(alpha = (0.52f * haloGain).coerceAtMost(0.90f)),
            Color(0xFF0040D8).copy(alpha = (0.38f * haloGain).coerceAtMost(0.74f)),
            Color.Transparent
        )
        KrisDevVinylStyle.PIXEL_8BIT_OTTER -> listOf(
            Color(0xFF00E5FF).copy(alpha = (0.48f * haloGain).coerceAtMost(0.88f)),
            Color(0xFF1A75FF).copy(alpha = (0.36f * haloGain).coerceAtMost(0.74f)),
            Color.Transparent
        )
    }

    val beatRingColor = when (vinylStyle) {
        KrisDevVinylStyle.REACTOR_PLASMA,
        KrisDevVinylStyle.AURORA_BOREALIS -> Color(0xFFB8F6FF)
        KrisDevVinylStyle.TITANIUM_CIRCUIT -> Color(0xFF7CE8FF)
        else -> Color(0xFF00E5FF)
    }

    val labelBorderColors = when (vinylStyle) {
        KrisDevVinylStyle.MATRIX_EMERALD -> listOf(Color(0xFF00F0FF), Color(0xFF00B8FF), Color(0xFF1A75FF), Color(0xFF00F0FF))
        KrisDevVinylStyle.AURORA_BOREALIS -> listOf(Color(0xFFB8F6FF), Color(0xFF00E5FF), Color(0xFF2979FF), Color(0xFF7CE8FF), Color(0xFFB8F6FF))
        KrisDevVinylStyle.REACTOR_PLASMA -> listOf(Color(0xFFFFFFFF), Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFF00E5FF), Color(0xFFFFFFFF))
        KrisDevVinylStyle.TITANIUM_CIRCUIT -> listOf(Color(0xFFD6F4FF), Color(0xFF00D4FF), Color(0xFF1A75FF), Color(0xFFD6F4FF))
        else -> listOf(Color(0xFF00F0FF), Color(0xFF00C8FF), Color(0xFF1A75FF), Color(0xFF0040D8), Color(0xFF00F0FF))
    }

    val haloBrush = remember(vinylStyle) {
        Brush.radialGradient(colors = haloColors)
    }
    Box(
        modifier = modifier.size(haloSize),
        contentAlignment = Alignment.Center
    ) {
        // Ambient radial neon blue halo (GPU layer scale/alpha — zero recompositions!)
        Box(
            modifier = Modifier
                .size(haloSize)
                .graphicsLayer {
                    val liveBeat = if (isPlaying) (drumBeatProvider?.invoke() ?: drumBeat).coerceIn(0f, 1f) else 0f
                    val sc = 0.96f + liveBeat * 0.24f
                    scaleX = sc
                    scaleY = sc
                    alpha = (0.58f + liveBeat * 0.42f).coerceIn(0f, 1f)
                }
                .clip(CircleShape)
                .background(haloBrush)
        )

        // Dual beat-reactive electric shockwave rings drawn in draw phase (zero structural node churn!)
        Box(
            modifier = Modifier
                .size(discSize + 14.dp)
                .drawBehind {
                    val liveBeat = if (isPlaying) (drumBeatProvider?.invoke() ?: drumBeat).coerceIn(0f, 1f) else 0f
                    if (liveBeat > 0.08f) {
                        val half = size.minDimension / 2f
                        drawCircle(
                            color = beatRingColor.copy(alpha = (liveBeat * 0.68f).coerceIn(0f, 0.76f)),
                            radius = (half - 3.dp.toPx()) * (1.0f + liveBeat * 0.14f),
                            style = Stroke(width = (1.6f + liveBeat * 2.0f).dp.toPx())
                        )
                        drawCircle(
                            color = Color(0xFF1A75FF).copy(alpha = (liveBeat * 0.45f).coerceIn(0f, 0.52f)),
                            radius = half * (1.0f + liveBeat * 0.22f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
        )

        // Shadow sits OUTSIDE graphicsLayer rotation; Offscreen caches vinyl grooves + gradients in GPU texture!
        Box(
            modifier = Modifier
                .size(discSize)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = Color(0xFF00D4FF).copy(alpha = 0.50f),
                    spotColor = Color(0xFF1A75FF).copy(alpha = 0.60f)
                )
                .graphicsLayer {
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                    rotationZ = rotationProvider?.invoke() ?: rotationDegrees
                }
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val c = center

                // 1. Collector Neon-Blue Vinyl Disc Body
                when (vinylStyle) {
                    KrisDevVinylStyle.CYBER_COBALT -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF0D2140), Color(0xFF061329), Color(0xFF020816), Color(0xFF0A1D3D)),
                                center = c,
                                radius = radius
                            ),
                            radius = radius,
                            center = c
                        )
                    }
                    KrisDevVinylStyle.MATRIX_EMERALD -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF00295E), Color(0xFF0057B8), Color(0xFF00387A), Color(0xFF021636)),
                                center = c,
                                radius = radius
                            ),
                            radius = radius,
                            center = c
                        )
                    }
                    KrisDevVinylStyle.AURORA_BOREALIS -> {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFF062147),
                                    Color(0xFF005C99),
                                    Color(0xFF003DA6),
                                    Color(0xFF0077CC),
                                    Color(0xFF0A2E75),
                                    Color(0xFF062147)
                                ),
                                center = c
                            ),
                            radius = radius,
                            center = c
                        )
                    }
                    KrisDevVinylStyle.REACTOR_PLASMA -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF004FB8), Color(0xFF052254), Color(0xFF03102E), Color(0xFF003B8C)),
                                center = c,
                                radius = radius
                            ),
                            radius = radius,
                            center = c
                        )
                    }
                    KrisDevVinylStyle.TITANIUM_CIRCUIT -> {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFF102033),
                                    Color(0xFF28486E),
                                    Color(0xFF13263D),
                                    Color(0xFF1F3E63),
                                    Color(0xFF102033)
                                ),
                                center = c
                            ),
                            radius = radius,
                            center = c
                        )
                    }
                    KrisDevVinylStyle.OCEAN_NEBULA -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF041D42), Color(0xFF02112B), Color(0xFF062957), Color(0xFF020A1A)),
                                center = c,
                                radius = radius
                            ),
                            radius = radius,
                            center = c
                        )
                    }
                    KrisDevVinylStyle.PIXEL_8BIT_OTTER -> Unit
                }

                // 2. Specular Electric-Blue Studio Sheen
                val sheenColors = when (vinylStyle) {
                    KrisDevVinylStyle.MATRIX_EMERALD -> listOf(
                        Color.Transparent,
                        Color(0xFF00F0FF).copy(alpha = 0.30f),
                        Color.Transparent,
                        Color(0xFF1A75FF).copy(alpha = 0.28f),
                        Color.Transparent
                    )
                    KrisDevVinylStyle.AURORA_BOREALIS -> listOf(
                        Color.Transparent,
                        Color(0xFFB8F6FF).copy(alpha = 0.36f),
                        Color(0xFF00D4FF).copy(alpha = 0.28f),
                        Color.Transparent,
                        Color(0xFF2979FF).copy(alpha = 0.32f),
                        Color.Transparent
                    )
                    KrisDevVinylStyle.TITANIUM_CIRCUIT -> listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.24f),
                        Color(0xFF00D4FF).copy(alpha = 0.22f),
                        Color.Transparent,
                        Color(0xFF1A75FF).copy(alpha = 0.22f),
                        Color.Transparent
                    )
                    else -> listOf(
                        Color.Transparent,
                        Color(0xFF00F0FF).copy(alpha = 0.24f),
                        Color.Transparent,
                        Color(0xFF1A75FF).copy(alpha = 0.22f),
                        Color.Transparent
                    )
                }
                drawCircle(
                    brush = Brush.sweepGradient(colors = sheenColors, center = c),
                    radius = radius * 0.96f,
                    center = c
                )

                // 3. Intricate Per-Style Collector Surface Patterns
                when (vinylStyle) {
                    KrisDevVinylStyle.CYBER_COBALT -> {
                        for (i in 0 until 4) {
                            val arcR = radius * (0.64f + (i % 2) * 0.16f)
                            val col = if (i % 2 == 0) Color(0xFF00F0FF) else Color(0xFF1A75FF)
                            drawArc(
                                color = col.copy(alpha = 0.36f),
                                startAngle = i * 90f + 15f,
                                sweepAngle = 38f,
                                useCenter = false,
                                topLeft = Offset(c.x - arcR, c.y - arcR),
                                size = Size(arcR * 2f, arcR * 2f),
                                style = Stroke(width = 1.9f * density, cap = StrokeCap.Round)
                            )
                        }
                    }
                    KrisDevVinylStyle.MATRIX_EMERALD -> {
                        for (i in 0 until 10) {
                            val startDeg = i * 36f
                            val arcR = radius * (0.56f + (i % 4) * 0.09f)
                            val col = if (i % 2 == 0) Color(0xFF00F0FF) else Color(0xFF40A9FF)
                            drawArc(
                                color = col.copy(alpha = 0.45f),
                                startAngle = startDeg,
                                sweepAngle = 16f,
                                useCenter = false,
                                topLeft = Offset(c.x - arcR, c.y - arcR),
                                size = Size(arcR * 2f, arcR * 2f),
                                style = Stroke(width = 1.8f * density, cap = StrokeCap.Round)
                            )
                        }
                    }
                    KrisDevVinylStyle.OCEAN_NEBULA -> {
                        val splatterSpecs = listOf(
                            Triple(0.08f, 0.72f, Color(0xFF00F0FF)),
                            Triple(0.32f, 0.80f, Color(0xFF1A75FF)),
                            Triple(0.62f, 0.68f, Color(0xFFB8F6FF)),
                            Triple(1.12f, 0.82f, Color(0xFF00B8FF)),
                            Triple(1.65f, 0.74f, Color(0xFF00E5FF)),
                            Triple(2.15f, 0.78f, Color(0xFF2979FF)),
                            Triple(2.70f, 0.67f, Color(0xFF80F0FF)),
                            Triple(3.30f, 0.84f, Color(0xFF00C8FF)),
                            Triple(4.05f, 0.72f, Color(0xFF00F0FF)),
                            Triple(4.85f, 0.79f, Color(0xFF1A75FF)),
                            Triple(5.55f, 0.69f, Color(0xFF7CE8FF)),
                            Triple(5.95f, 0.83f, Color(0xFFB8F6FF))
                        )
                        splatterSpecs.forEachIndexed { idx, (ang, rFrac, col) ->
                            val dist = radius * rFrac
                            val px = c.x + cos(ang) * dist
                            val py = c.y + sin(ang) * dist
                            drawCircle(
                                color = col.copy(alpha = 0.48f),
                                radius = radius * (if (idx % 2 == 0) 0.055f else 0.036f),
                                center = Offset(px, py)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.42f),
                                radius = radius * 0.014f,
                                center = Offset(px, py)
                            )
                        }
                    }
                    KrisDevVinylStyle.TITANIUM_CIRCUIT -> {
                        for (i in 0 until 12) {
                            val ang = (i * 30.0) * PI / 180.0
                            val r1 = radius * 0.49f
                            val r2 = radius * (if (i % 2 == 0) 0.87f else 0.74f)
                            val col = if (i % 2 == 0) Color(0xFF00E5FF) else Color(0xFF40A9FF)
                            val p1 = Offset(c.x + (cos(ang) * r1).toFloat(), c.y + (sin(ang) * r1).toFloat())
                            val p2 = Offset(c.x + (cos(ang) * r2).toFloat(), c.y + (sin(ang) * r2).toFloat())
                            drawLine(col.copy(alpha = 0.46f), p1, p2, strokeWidth = 1.5f * density, cap = StrokeCap.Round)
                            drawCircle(Color(0xFFB8F6FF).copy(alpha = 0.82f), radius = 2.3f * density, center = p2)
                        }
                    }
                    KrisDevVinylStyle.REACTOR_PLASMA -> {
                        for (i in 0 until 8) {
                            val startDeg = i * 45f
                            val col = if (i % 2 == 0) Color(0xFFB8F6FF) else Color(0xFF00D4FF)
                            val arcR = radius * (0.60f + (i % 3) * 0.11f)
                            drawArc(
                                color = col.copy(alpha = 0.58f),
                                startAngle = startDeg,
                                sweepAngle = 24f,
                                useCenter = false,
                                topLeft = Offset(c.x - arcR, c.y - arcR),
                                size = Size(arcR * 2f, arcR * 2f),
                                style = Stroke(width = 2.6f * density, cap = StrokeCap.Round)
                            )
                            // Radial Arc-Reactor coil spokes
                            val rad = (startDeg + 12f) * PI / 180.0
                            val p1 = Offset(c.x + (cos(rad) * radius * 0.48f).toFloat(), c.y + (sin(rad) * radius * 0.48f).toFloat())
                            val p2 = Offset(c.x + (cos(rad) * radius * 0.86f).toFloat(), c.y + (sin(rad) * radius * 0.86f).toFloat())
                            drawLine(Color(0xFF00E5FF).copy(alpha = 0.28f), p1, p2, strokeWidth = 1.2f * density)
                        }
                    }
                    else -> Unit
                }

                // 4. Concentric Micro-Grooves in Electric Neon Blue
                val grooveCount = 16
                val minGrooveR = radius * 0.48f
                val maxGrooveR = radius * 0.92f
                val step = (maxGrooveR - minGrooveR) / grooveCount
                for (i in 0..grooveCount) {
                    val r = minGrooveR + i * step
                    val isSeparator = (i == 5 || i == 11)
                    val grooveColor = when {
                        isSeparator -> Color.Black.copy(alpha = 0.65f)
                        i % 2 == 0 -> Color(0xFF00E5FF).copy(alpha = 0.16f)
                        else -> Color(0xFF1A75FF).copy(alpha = 0.17f)
                    }
                    drawCircle(
                        color = grooveColor,
                        radius = r,
                        center = c,
                        style = Stroke(width = if (isSeparator) 1.5f * density else 0.85f * density)
                    )
                }

                // 5. Precision Rim Telemetry Micro-Ticks (24 around circumference)
                for (t in 0 until 24) {
                    val ang = (t * 15.0) * PI / 180.0
                    val isMajor = (t % 6 == 0)
                    val innerR = radius * (if (isMajor) 0.885f else 0.915f)
                    val outerR = radius * 0.955f
                    drawLine(
                        color = (if (isMajor) Color(0xFFB8F6FF) else Color(0xFF00D4FF)).copy(alpha = if (isMajor) 0.68f else 0.34f),
                        start = Offset(c.x + (cos(ang) * innerR).toFloat(), c.y + (sin(ang) * innerR).toFloat()),
                        end = Offset(c.x + (cos(ang) * outerR).toFloat(), c.y + (sin(ang) * outerR).toFloat()),
                        strokeWidth = (if (isMajor) 1.6f else 1.0f) * density,
                        cap = StrokeCap.Round
                    )
                }

                // 6. Outer Luminous Electric Neon Blue Sweep Rim
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF00F0FF),
                            Color(0xFF00B8FF),
                            Color(0xFF1A75FF),
                            Color(0xFF7CE8FF),
                            Color(0xFF0040D8),
                            Color(0xFF00F0FF)
                        ),
                        center = c
                    ),
                    radius = radius - 1.5f * density,
                    center = c,
                    style = Stroke(width = 2.7f * density)
                )
            }

            // 7. Center Label with Blue Otter Emblem (or User's Pinned Icon!)
            val pinnedIcon = rememberActivePinnedIcon()
            Box(
                modifier = Modifier
                    .size(labelSize)
                    .clip(CircleShape)
                    .border(
                        width = 2.5.dp,
                        brush = Brush.sweepGradient(colors = labelBorderColors),
                        shape = CircleShape
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF0A2B57),
                                Color(0xFF04142E),
                                Color(0xFF020816)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (pinnedIcon != null) {
                    Image(
                        painter = painterResource(id = pinnedIcon.iconDrawableRes),
                        contentDescription = pinnedIcon.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_otter_blue_art),
                        contentDescription = "Nutria Azul Kris Dev",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    )
                }
            }
        }
    }
}

private val KRIS_AURORA_COLORS = arrayOf(Color(0xFFB8F6FF), Color(0xFF00E5FF), Color(0xFF1A75FF), Color(0xFF0040D8))
private val KRIS_CIRCUIT_X1 = floatArrayOf(0f, 1f, 0f, 1f, 0.12f, 0.88f, 0.88f, 0.12f)
private val KRIS_CIRCUIT_Y1 = floatArrayOf(0.16f, 0.18f, 0.82f, 0.80f, 0f, 1f, 0f, 1f)
private val KRIS_CIRCUIT_X2 = floatArrayOf(0.22f, 0.78f, 0.24f, 0.76f, 0.12f, 0.88f, 0.88f, 0.12f)
private val KRIS_CIRCUIT_Y2 = floatArrayOf(0.16f, 0.18f, 0.82f, 0.80f, 0.38f, 0.62f, 0.34f, 0.64f)
private val KRIS_CIRCUIT_X3 = floatArrayOf(0.32f, 0.68f, 0.34f, 0.66f, 0.24f, 0.76f, 0.76f, 0.24f)
private val KRIS_CIRCUIT_Y3 = floatArrayOf(0.28f, 0.30f, 0.70f, 0.68f, 0.47f, 0.53f, 0.43f, 0.55f)

/**
 * 7 Bespoke Pure Electric Neon Blue Stage Animations behind the spinning Kris Dev vinyl.
 * - Zero Compose recompositions per frame (all infiniteTransition values read ONLY inside Canvas)
 * - Stops completely when paused, backgrounded, occluded, or when animations are disabled
 * - Zero per-frame Path, List, or loop-Shader allocations
 */
@Composable
fun KrisDevVinylStageAnimation(
    vinylStyle: KrisDevVinylStyle,
    isPlaying: Boolean,
    visualizerSnapshot: AudioVisualizerSnapshot = AudioVisualizerSnapshot.SILENT,
    visualizerSnapshotProvider: (() -> AudioVisualizerSnapshot)? = null,
    modifier: Modifier = Modifier
) {
    val canAnimate = LocalPerformanceOptimization.current.canAnimateVinyl &&
        LocalScreenAnimationsActive.current &&
        isPlaying
    if (!canAnimate) return

    val intensityState = animateFloatAsState(
        targetValue = 1.0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "KrisDevStageIntensity"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "KrisDevStageAnim")
    val phaseFastState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "KrisPhaseFast"
    )
    val phaseMediumState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "KrisPhaseMedium"
    )
    val slowAngleState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "KrisSlowAngle"
    )
    val reusablePath = remember { Path() }

    Canvas(modifier = modifier) {
        val snap = visualizerSnapshotProvider?.invoke() ?: visualizerSnapshot
        val drumBeat = snap.drumBeat.coerceIn(0f, 1f)
        val bands = snap.bands
        val phaseFast = phaseFastState.value
        val phaseMedium = phaseMediumState.value
        val slowAngle = slowAngleState.value
        val intensity = intensityState.value

        when (vinylStyle) {
            KrisDevVinylStyle.CYBER_COBALT -> drawCyberCobaltStage(slowAngle, phaseFast, drumBeat, bands, intensity)
            KrisDevVinylStyle.MATRIX_EMERALD -> drawMatrixEmeraldStage(phaseFast, phaseMedium, drumBeat, intensity)
            KrisDevVinylStyle.AURORA_BOREALIS -> drawAuroraBorealisStage(reusablePath, phaseMedium, drumBeat, intensity)
            KrisDevVinylStyle.REACTOR_PLASMA -> drawReactorPlasmaStage(slowAngle, phaseFast, drumBeat, intensity)
            KrisDevVinylStyle.TITANIUM_CIRCUIT -> drawTitaniumCircuitStage(phaseFast, drumBeat, intensity)
            KrisDevVinylStyle.OCEAN_NEBULA -> drawOceanNebulaStage(phaseFast, phaseMedium, drumBeat, intensity)
            KrisDevVinylStyle.PIXEL_8BIT_OTTER -> drawPixel8BitOtterStage(phaseMedium, drumBeat, bands, intensity)
        }
    }
}

private fun DrawScope.drawCyberCobaltStage(
    slowAngle: Float,
    phaseFast: Float,
    drumBeat: Float,
    bands: FloatArray,
    intensity: Float
) {
    val c = center
    val minDim = size.minDimension
    val baseRadius = minDim * 0.30f
    val maxRadius = minDim * 0.56f

    // 1. Rotating Segmented Cyber-HUD Outer Telemetry Ring
    rotate(degrees = slowAngle * 0.6f, pivot = c) {
        val hudR = minDim * 0.445f
        for (i in 0 until 6) {
            drawArc(
                color = (if (i % 2 == 0) Color(0xFF00E5FF) else Color(0xFF1A75FF)).copy(alpha = (0.18f + 0.22f * drumBeat) * intensity),
                startAngle = i * 60f + 8f,
                sweepAngle = 36f,
                useCenter = false,
                topLeft = Offset(c.x - hudR, c.y - hudR),
                size = Size(hudR * 2f, hudR * 2f),
                style = Stroke(width = 1.6f * density, cap = StrokeCap.Round)
            )
        }
    }

    // 2. Triple electric neon-blue sonar shockwaves (brighten dynamically on drum hits)
    for (i in 0 until 3) {
        val p = (phaseFast + i / 3f) % 1f
        val r = baseRadius + (maxRadius - baseRadius) * p
        val alpha = (1f - p) * (1f - p) * (0.30f + 0.36f * drumBeat) * intensity
        val col = when (i % 3) {
            0 -> Color(0xFF00F0FF)
            1 -> Color(0xFF1A75FF)
            else -> Color(0xFF7CE8FF)
        }
        drawCircle(
            color = col.copy(alpha = alpha),
            radius = r,
            center = c,
            style = Stroke(width = ((1.8f + 1.5f * drumBeat) * (1f - p * 0.5f)).coerceAtLeast(0.8f) * density)
        )
    }

    // 3. 40 radial electric neon-blue equalizer bars driven directly by real 20-band FFT spectrum
    val barCount = 40
    val innerBarR = minDim * 0.332f
    val maxBarLen = minDim * 0.088f
    for (i in 0 until barCount) {
        val theta = (i.toDouble() / barCount) * 2.0 * PI
        val mirroredIdx = if (i < 20) i else (barCount - 1 - i)
        val amp = bands.getOrElse(mirroredIdx) { 0f }.coerceIn(0f, 1f)
        val len = if (amp > 0.015f) maxBarLen * (0.14f + 0.86f * amp) else 2.2f * density
        val cosT = cos(theta).toFloat()
        val sinT = sin(theta).toFloat()
        val col = when {
            amp > 0.72f -> Color(0xFFB8F6FF)
            i % 2 == 0 -> Color(0xFF00E5FF)
            else -> Color(0xFF1A75FF)
        }
        val alpha = if (amp > 0.015f) (0.38f + 0.56f * amp) else 0.15f * intensity
        drawLine(
            color = col.copy(alpha = alpha),
            start = Offset(c.x + cosT * innerBarR, c.y + sinT * innerBarR),
            end = Offset(c.x + cosT * (innerBarR + len), c.y + sinT * (innerBarR + len)),
            strokeWidth = 2.1f * density,
            cap = StrokeCap.Round
        )
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF00D4FF).copy(alpha = (0.08f + 0.20f * drumBeat) * intensity), Color.Transparent),
            center = c,
            radius = minDim * (0.48f + 0.06f * drumBeat)
        ),
        radius = minDim * (0.48f + 0.06f * drumBeat),
        center = c
    )
}

private fun DrawScope.drawMatrixEmeraldStage(phaseFast: Float, phaseMedium: Float, pulse: Float, intensity: Float) {
    val w = size.width
    val h = size.height
    val columns = 16
    val colSpacing = w / columns
    val tailColor = Color(0xFF1A75FF).copy(alpha = 0.24f * intensity)
    val headTrailColor = Color(0xFF00E5FF).copy(alpha = 0.62f * intensity)

    // Falling Cyber-Blue digital rain neon streams (2-segment translucent strokes — eliminates 16 Shaders/frame!)
    for (col in 0 until columns) {
        val speedMul = if (col % 3 == 0) 2f else 1f
        val offsetSeed = ((col * 37) % 100) / 100f
        val yHead = (((phaseMedium * speedMul) + offsetSeed) % 1.25f) * h
        val trailLen = h * (0.19f + (col % 4) * 0.05f)
        val x = col * colSpacing + colSpacing * 0.5f
        val startY = (yHead - trailLen).coerceAtLeast(0f)
        val midY = (yHead - trailLen * 0.45f).coerceIn(startY, h)
        val endY = yHead.coerceAtMost(h)

        if (midY > startY) {
            drawLine(color = tailColor, start = Offset(x, startY), end = Offset(x, midY), strokeWidth = 2.0f * density, cap = StrokeCap.Round)
        }
        if (endY > midY) {
            drawLine(color = headTrailColor, start = Offset(x, midY), end = Offset(x, endY), strokeWidth = 2.2f * density, cap = StrokeCap.Round)
        }
        if (yHead in 0f..h) {
            val headCenter = Offset(x, yHead)
            drawCircle(
                color = (if (col % 3 == 0) Color(0xFFFFFFFF) else Color(0xFFB8F6FF)).copy(alpha = 0.86f * intensity),
                radius = 2.5f * density,
                center = headCenter
            )
            drawCircle(
                color = Color(0xFF00D4FF).copy(alpha = 0.30f * intensity),
                radius = 5.5f * density,
                center = headCenter
            )
        }
    }

    // Glowing neon-blue cyber perspective grid along bottom
    val horizonY = h * 0.62f
    for (row in 0..5) {
        val t = ((row / 6f) + phaseFast * 0.22f) % 1f
        val y = horizonY + (h - horizonY) * (t * t)
        drawLine(
            color = Color(0xFF00D4FF).copy(alpha = (0.14f + 0.24f * t) * intensity),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.2f * density
        )
    }

    drawRect(
        color = Color(0xFF00D4FF).copy(alpha = (0.04f + 0.05f * pulse) * intensity)
    )
}

private fun DrawScope.drawAuroraBorealisStage(reusablePath: Path, phaseMedium: Float, pulse: Float, intensity: Float) {
    val w = size.width
    val h = size.height
    val wideStroke = Stroke(width = 16f * density, cap = StrokeCap.Round)
    val thinStroke = Stroke(width = 3.0f * density, cap = StrokeCap.Round)

    // 4 flowing glacial neon-blue Aurora ribbons across the stage (reusing single Path!)
    for (idx in KRIS_AURORA_COLORS.indices) {
        val col = KRIS_AURORA_COLORS[idx]
        reusablePath.rewind()
        val baseY = h * (0.20f + idx * 0.20f)
        val amp = h * 0.072f
        val phase = phaseMedium * 2.0 * PI + idx * 1.4
        val steps = 22
        for (s in 0..steps) {
            val frac = s / steps.toFloat()
            val x = frac * w
            val y = baseY + (sin(frac * 2.5 * PI + phase) * amp).toFloat()
            if (s == 0) reusablePath.moveTo(x, y) else reusablePath.lineTo(x, y)
        }
        drawPath(path = reusablePath, color = col.copy(alpha = (0.16f + 0.14f * pulse) * intensity), style = wideStroke)
        drawPath(path = reusablePath, color = col.copy(alpha = (0.34f + 0.22f * pulse) * intensity), style = thinStroke)
    }

    // Shimmering 4-point glacial northern stars
    for (i in 0 until 16) {
        val sx = w * (((i * 29 + 11) % 92) / 100f + 0.04f)
        val sy = h * (((i * 43 + 7) % 88) / 100f + 0.06f)
        val tw = (sin(phaseMedium * 4.0 * PI + i) * 0.5 + 0.5).toFloat()
        val starCol = if (i % 2 == 0) Color(0xFFB8F6FF) else Color(0xFF00E5FF)
        val arm = (2.6f + 3.0f * tw) * density
        val a = (0.24f + 0.66f * tw) * intensity
        drawLine(starCol.copy(alpha = a), Offset(sx - arm, sy), Offset(sx + arm, sy), strokeWidth = 1.4f * density, cap = StrokeCap.Round)
        drawLine(starCol.copy(alpha = a), Offset(sx, sy - arm), Offset(sx, sy + arm), strokeWidth = 1.4f * density, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawReactorPlasmaStage(slowAngle: Float, phaseFast: Float, pulse: Float, intensity: Float) {
    val c = center
    val minDim = size.minDimension

    // Outer heavy Arc-Reactor plasma segments
    rotate(degrees = slowAngle, pivot = c) {
        val rOuter = minDim * 0.45f
        for (i in 0 until 4) {
            val col = if (i % 2 == 0) Color(0xFF00F0FF) else Color(0xFF1A75FF)
            drawArc(
                color = col.copy(alpha = (0.38f + 0.26f * pulse) * intensity),
                startAngle = i * 90f,
                sweepAngle = 54f,
                useCenter = false,
                topLeft = Offset(c.x - rOuter, c.y - rOuter),
                size = Size(rOuter * 2f, rOuter * 2f),
                style = Stroke(width = 3.4f * density, cap = StrokeCap.Round)
            )
        }
    }

    // Middle dashed telemetry ring
    rotate(degrees = -slowAngle * 1.15f, pivot = c) {
        val rMid = minDim * 0.405f
        for (i in 0 until 12) {
            drawArc(
                color = Color(0xFF7CE8FF).copy(alpha = (0.22f + 0.24f * pulse) * intensity),
                startAngle = i * 30f,
                sweepAngle = 14f,
                useCenter = false,
                topLeft = Offset(c.x - rMid, c.y - rMid),
                size = Size(rMid * 2f, rMid * 2f),
                style = Stroke(width = 1.6f * density, cap = StrokeCap.Round)
            )
        }
    }

    // Inner counter-rotating high-voltage arcs
    rotate(degrees = slowAngle * 1.8f, pivot = c) {
        val rInner = minDim * 0.365f
        for (i in 0 until 6) {
            val col = if (i % 2 == 0) Color(0xFFB8F6FF) else Color(0xFF00B8FF)
            drawArc(
                color = col.copy(alpha = (0.34f + 0.30f * pulse) * intensity),
                startAngle = i * 60f,
                sweepAngle = 28f,
                useCenter = false,
                topLeft = Offset(c.x - rInner, c.y - rInner),
                size = Size(rInner * 2f, rInner * 2f),
                style = Stroke(width = 2.4f * density, cap = StrokeCap.Round)
            )
        }
    }

    // Orbiting high-voltage electric plasma sparks with glow halos
    for (i in 0 until 10) {
        val ang = phaseFast * 2.0 * PI + i * (2.0 * PI / 10.0)
        val r = minDim * (0.385f + (i % 2) * 0.065f)
        val px = c.x + (cos(ang) * r).toFloat()
        val py = c.y + (sin(ang) * r).toFloat()
        val col = if (i % 2 == 0) Color(0xFFB8F6FF) else Color(0xFF00E5FF)
        drawCircle(
            color = col.copy(alpha = 0.24f * intensity),
            radius = 6.5f * density,
            center = Offset(px, py)
        )
        drawCircle(
            color = col.copy(alpha = 0.82f * intensity),
            radius = 2.8f * density,
            center = Offset(px, py)
        )
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF00E5FF).copy(alpha = (0.08f + 0.22f * pulse) * intensity), Color.Transparent),
            center = c,
            radius = minDim * 0.48f
        ),
        radius = minDim * 0.48f,
        center = c
    )
}

private fun DrawScope.drawTitaniumCircuitStage(phaseFast: Float, pulse: Float, intensity: Float) {
    val w = size.width
    val h = size.height
    val c = center

    // 8 Glowing Electric-Blue PCB circuit pathways radiating from edges toward center (zero List allocations!)
    for (idx in KRIS_CIRCUIT_X1.indices) {
        val p0 = Offset(w * KRIS_CIRCUIT_X1[idx], h * KRIS_CIRCUIT_Y1[idx])
        val p1 = Offset(w * KRIS_CIRCUIT_X2[idx], h * KRIS_CIRCUIT_Y2[idx])
        val p2 = Offset(w * KRIS_CIRCUIT_X3[idx], h * KRIS_CIRCUIT_Y3[idx])
        val col = if (idx % 2 == 0) Color(0xFF00E5FF) else Color(0xFF1A75FF)
        val lineCol = col.copy(alpha = 0.32f * intensity)
        drawLine(lineCol, p0, p1, strokeWidth = 2.0f * density, cap = StrokeCap.Round)
        drawLine(lineCol, p1, p2, strokeWidth = 2.0f * density, cap = StrokeCap.Round)

        val padCol = col.copy(alpha = (0.45f + 0.32f * pulse) * intensity)
        drawCircle(padCol, 3.2f * density, p1)
        drawCircle(Color(0xFF020714), 1.3f * density, p1)
        drawCircle(padCol, 3.2f * density, p2)
        drawCircle(Color(0xFF020714), 1.3f * density, p2)

        val segProg = ((phaseFast + idx * 0.13f) % 1f) * 2f
        val a = if (segProg < 1f) p0 else p1
        val b = if (segProg < 1f) p1 else p2
        val localT = if (segProg < 1f) segProg else (segProg - 1f)
        val dotPos = Offset(a.x + (b.x - a.x) * localT, a.y + (b.y - a.y) * localT)
        drawCircle(col.copy(alpha = 0.46f * intensity), 7.5f * density, dotPos)
        drawCircle(Color(0xFFEAF7FF).copy(alpha = 0.90f * intensity), 3.2f * density, dotPos)
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF00D4FF).copy(alpha = 0.12f * pulse * intensity), Color.Transparent),
            center = c,
            radius = size.minDimension * 0.46f
        ),
        radius = size.minDimension * 0.46f,
        center = c
    )
}

private fun DrawScope.drawOceanNebulaStage(phaseFast: Float, phaseMedium: Float, pulse: Float, intensity: Float) {
    val c = center
    val minDim = size.minDimension

    // 22 Swirling bioluminescent neon-blue & ice-cyan orbs
    for (i in 0 until 22) {
        val baseAngle = i * (2.0 * PI / 22.0) + phaseMedium * 2.0 * PI * (if (i % 2 == 0) 1.0 else -0.75)
        val orbitR = minDim * (0.30f + (i % 5) * 0.045f)
        val ox = c.x + (cos(baseAngle) * orbitR).toFloat()
        val oy = c.y + (sin(baseAngle) * orbitR).toFloat()
        val col = when (i % 3) {
            0 -> Color(0xFFB8F6FF)
            1 -> Color(0xFF00E5FF)
            else -> Color(0xFF1A75FF)
        }
        val r = (1.9f + (i % 3) * 1.3f) * density
        drawCircle(
            color = col.copy(alpha = 0.16f * intensity),
            radius = r * 2.7f,
            center = Offset(ox, oy)
        )
        drawCircle(
            color = col.copy(alpha = (0.38f + 0.48f * pulse) * intensity),
            radius = r,
            center = Offset(ox, oy)
        )
    }

    // Double breathing cosmic neon-blue nebula rings
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                Color(0xFF1A75FF).copy(alpha = 0.30f * intensity),
                Color(0xFF00F0FF).copy(alpha = 0.34f * intensity),
                Color(0xFF00B8FF).copy(alpha = 0.28f * intensity),
                Color(0xFF1A75FF).copy(alpha = 0.30f * intensity)
            ),
            center = c
        ),
        radius = minDim * (0.405f + 0.02f * sin(phaseFast * 2.0 * PI).toFloat()),
        center = c,
        style = Stroke(width = 3.2f * density)
    )
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                Color(0xFF00E5FF).copy(alpha = 0.22f * intensity),
                Color(0xFF0040D8).copy(alpha = 0.24f * intensity),
                Color(0xFF7CE8FF).copy(alpha = 0.26f * intensity),
                Color(0xFF00E5FF).copy(alpha = 0.22f * intensity)
            ),
            center = c
        ),
        radius = minDim * (0.455f - 0.018f * sin(phaseFast * 2.0 * PI).toFloat()),
        center = c,
        style = Stroke(width = 1.6f * density)
    )
}

private fun DrawScope.drawPixel8BitOtterStage(
    phaseMedium: Float,
    drumBeat: Float,
    bands: FloatArray,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val px = (size.minDimension / 42f).coerceAtLeast(3f)

    // Electric neon-blue CRT pixel scanlines
    var y = 0f
    while (y < h) {
        drawRect(
            color = Color(0xFF00D4FF).copy(alpha = 0.055f * intensity),
            topLeft = Offset(0f, y),
            size = Size(w, px * 0.38f)
        )
        y += px * 1.4f
    }

    // Chunky 8-bit corner HUD brackets (Electric Cyan, flash crisply with real drum beats)
    val margin = px * 1.5f
    val arm = px * 3.5f
    val bracketCol = Color(0xFF00E5FF).copy(alpha = (0.45f + 0.45f * drumBeat) * intensity)
    drawRect(bracketCol, Offset(margin, margin), Size(arm, px))
    drawRect(bracketCol, Offset(margin, margin), Size(px, arm))
    drawRect(bracketCol, Offset(w - margin - arm, margin), Size(arm, px))
    drawRect(bracketCol, Offset(w - margin - px, margin), Size(px, arm))
    drawRect(bracketCol, Offset(margin, h - margin - px), Size(arm, px))
    drawRect(bracketCol, Offset(margin, h - margin - arm), Size(px, arm))
    drawRect(bracketCol, Offset(w - margin - arm, h - margin - px), Size(arm, px))
    drawRect(bracketCol, Offset(w - margin - px, h - margin - arm), Size(px, arm))

    // Bottom 8-bit stepped equalizer blocks driven strictly by real FFT bands (0 blocks in silence!)
    val bars = 12
    val barW = (w - margin * 2f) / bars
    val bandCount = bands.size.coerceAtLeast(1)
    for (b in 0 until bars) {
        val startBand = (b * bandCount) / bars
        val endBand = (((b + 1) * bandCount) / bars).coerceAtLeast(startBand + 1).coerceAtMost(bandCount)
        var level = 0f
        for (k in startBand until endBand) {
            if (bands[k] > level) level = bands[k]
        }
        val blocks = if (level > 0.02f) {
            (level * 5f).roundToInt().coerceIn(1, 5)
        } else {
            0
        }
        for (lv in 0 until blocks) {
            val blockCol = when {
                lv >= 4 -> Color(0xFFEAF7FF)
                lv >= 3 -> Color(0xFF80F0FF)
                b % 2 == 0 -> Color(0xFF00E5FF)
                else -> Color(0xFF1A75FF)
            }
            drawRect(
                color = blockCol.copy(alpha = 0.34f * intensity),
                topLeft = Offset(margin + b * barW + px * 0.35f, h - margin - (lv + 1) * (px * 1.15f)),
                size = Size((barW - px * 0.7f).coerceAtLeast(px), px * 0.85f)
            )
        }
    }

    // Floating 8-bit electric-blue pixel plus sparkles
    val sparkles = listOf(
        Pair(0.14f, 0.22f),
        Pair(0.84f, 0.26f),
        Pair(0.16f, 0.70f),
        Pair(0.82f, 0.68f)
    )
    sparkles.forEachIndexed { idx, (fx, fy) ->
        val driftY = (((phaseMedium + idx * 0.25f) % 1f) - 0.5f) * px * 4f
        val sx = w * fx
        val sy = h * fy + driftY
        val sCol = if (idx % 2 == 0) Color(0xFFB8F6FF) else Color(0xFF00D4FF)
        val sAlpha = (0.34f + 0.54f * drumBeat) * intensity
        drawRect(sCol.copy(alpha = sAlpha), Offset(sx - px, sy), Size(px * 3f, px))
        drawRect(sCol.copy(alpha = sAlpha), Offset(sx, sy - px), Size(px, px * 3f))
    }
}

/**
 * Complete Flagship Player Card for DEV_KRIS (Pure Electric Neon Blue Cyber-HUD Developer Edition).
 */
@Composable
fun KrisDevAlbumArtCard(
    vinylStyle: KrisDevVinylStyle,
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
    val canAnimateHud = perfState.canAnimateGeneral && isScreenActive && isPlaying

    val cardBorderBrush = remember(vinylStyle) {
        val cardBorderColors = when (vinylStyle) {
            KrisDevVinylStyle.MATRIX_EMERALD -> listOf(Color(0xFF00F0FF), Color(0xFF00B8FF), Color(0xFF1A75FF), Color(0xFF0040D8), Color(0xFF00F0FF))
            KrisDevVinylStyle.AURORA_BOREALIS -> listOf(Color(0xFFB8F6FF), Color(0xFF00E5FF), Color(0xFF2979FF), Color(0xFF7CE8FF), Color(0xFFB8F6FF))
            KrisDevVinylStyle.REACTOR_PLASMA -> listOf(Color(0xFFFFFFFF), Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFF00C8FF), Color(0xFFFFFFFF))
            KrisDevVinylStyle.TITANIUM_CIRCUIT -> listOf(Color(0xFFD6F4FF), Color(0xFF00D4FF), Color(0xFF1A75FF), Color(0xFF7CE8FF), Color(0xFFD6F4FF))
            KrisDevVinylStyle.PIXEL_8BIT_OTTER -> listOf(Color(0xFF00F0FF), Color(0xFF00B8FF), Color(0xFF1A75FF), Color(0xFFB8F6FF), Color(0xFF00F0FF))
            else -> listOf(Color(0xFF00F0FF), Color(0xFF00C8FF), Color(0xFF1A75FF), Color(0xFF0040D8), Color(0xFF00F0FF))
        }
        Brush.sweepGradient(colors = cardBorderColors)
    }

    val topStripeBrush = remember(vinylStyle) {
        val topStripeColors = when (vinylStyle) {
            KrisDevVinylStyle.AURORA_BOREALIS -> listOf(Color(0xFF1A75FF), Color(0xFF00E5FF), Color(0xFFB8F6FF), Color(0xFF00B8FF))
            KrisDevVinylStyle.REACTOR_PLASMA -> listOf(Color(0xFF0040D8), Color(0xFF00E5FF), Color(0xFFFFFFFF), Color(0xFF1A75FF))
            KrisDevVinylStyle.TITANIUM_CIRCUIT -> listOf(Color(0xFF1A75FF), Color(0xFF7CE8FF), Color(0xFF00D4FF), Color(0xFF1A75FF))
            else -> listOf(Color(0xFF0040D8), Color(0xFF1A75FF), Color(0xFF00E5FF), Color(0xFF7CE8FF), Color(0xFF1A75FF))
        }
        Brush.horizontalGradient(topStripeColors)
    }

    val cardBackdropBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF0B2552).copy(alpha = 0.72f),
                Color(0xFF051229).copy(alpha = 0.90f),
                Color(0xFF020816)
            )
        )
    }

    val krisPillBorderBrush = remember {
        Brush.horizontalGradient(listOf(Color(0xFF1A75FF), Color(0xFF00F0FF), Color(0xFF1A75FF)))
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
                ambientColor = Color(0xFF00E5FF).copy(alpha = 0.45f),
                spotColor = Color(0xFF1A75FF).copy(alpha = 0.55f)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF041024)),
        border = BorderStroke(width = 2.2.dp, brush = cardBorderBrush)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle deep cobalt-to-midnight vertical backdrop inside card
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cardBackdropBrush)
            )

            // Bespoke Pure Electric Neon Blue live stage animation behind the spinning vinyl (draw-phase only!)
            KrisDevVinylStageAnimation(
                vinylStyle = vinylStyle,
                isPlaying = isPlaying,
                visualizerSnapshot = visualizerSnapshot,
                visualizerSnapshotProvider = visualizerSnapshotProvider,
                modifier = Modifier.fillMaxSize()
            )

            // Precision Cyber-HUD Corner Reticles & Side Telemetry Ticks (draw-phase only!)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val inset = 9.dp.toPx()
                val arm = 14.dp.toPx()
                val strokeW = 1.7.dp.toPx()
                val liveBeat = beatProvider()
                val hudAlpha = (0.56f + 0.34f * liveBeat).coerceAtMost(0.95f)
                val hudColor = Color(0xFF00E5FF).copy(alpha = hudAlpha)

                drawLine(hudColor, Offset(inset, inset), Offset(inset + arm, inset), strokeW, StrokeCap.Round)
                drawLine(hudColor, Offset(inset, inset), Offset(inset, inset + arm), strokeW, StrokeCap.Round)
                drawLine(hudColor, Offset(w - inset - arm, inset), Offset(w - inset, inset), strokeW, StrokeCap.Round)
                drawLine(hudColor, Offset(w - inset, inset), Offset(w - inset, inset + arm), strokeW, StrokeCap.Round)
                drawLine(hudColor, Offset(inset, h - inset), Offset(inset + arm, h - inset), strokeW, StrokeCap.Round)
                drawLine(hudColor, Offset(inset, h - inset - arm), Offset(inset, h - inset), strokeW, StrokeCap.Round)
                drawLine(hudColor, Offset(w - inset - arm, h - inset), Offset(w - inset, h - inset), strokeW, StrokeCap.Round)
                drawLine(hudColor, Offset(w - inset, h - inset - arm), Offset(w - inset, h - inset), strokeW, StrokeCap.Round)

                val tickCount = 7
                val startY = h * 0.32f
                val endY = h * 0.68f
                val stepY = (endY - startY) / (tickCount - 1)
                for (i in 0 until tickCount) {
                    val ty = startY + i * stepY
                    val isCenterTick = (i == tickCount / 2)
                    val tickLen = if (isCenterTick) 7.dp.toPx() else 4.dp.toPx()
                    val tColor = if (isCenterTick) Color(0xFFB8F6FF).copy(alpha = 0.72f) else Color(0xFF00B8FF).copy(alpha = 0.38f)
                    drawLine(tColor, Offset(inset, ty), Offset(inset + tickLen, ty), 1.3.dp.toPx(), StrokeCap.Round)
                    drawLine(tColor, Offset(w - inset - tickLen, ty), Offset(w - inset, ty), 1.3.dp.toPx(), StrokeCap.Round)
                }
            }

            // Bottom Background Stacked Electric Neon Blue LED Equalizer Visualizer (draw-phase only!)
            BottomCardLedEqualizer(
                isPlaying = isPlaying,
                theme = PlayerThemeOption.DEV_KRIS,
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
                // Shimmering Neon-Blue Energy Bar (isolated Canvas — zero card recompositions!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(topStripeBrush)
                ) {
                    if (canAnimateHud) {
                        KrisDevCardTopShimmer(modifier = Modifier.fillMaxSize())
                    }
                }

                // Cyber-HUD Header Telemetry Strip: Live LED + KRIS pill + Vinyl Style tag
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
                        KrisDevCardLiveDot(
                            active = canAnimateHud,
                            isPlaying = isPlaying,
                            activeColor = Color(0xFF00F0FF),
                            idleColor = Color(0xFF4C7BB3)
                        )
                        Text(
                            text = if (isPlaying) "LIVE" else "IDLE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = if (isPlaying) Color(0xFF80F0FF) else Color(0xFF5D8EC4),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Surface(
                        color = Color(0xFF00D4FF).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(width = 1.dp, brush = krisPillBorderBrush)
                    ) {
                        Text(
                            text = "⚡ KRIS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = Color(0xFFB8F6FF),
                            letterSpacing = 1.2.sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1.25f),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = vinylStyle.badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = Color(0xFF7CC4FF),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                KrisDevVinylEmblem(
                    rotationDegrees = emblemRotationDegrees,
                    rotationProvider = emblemRotationProvider,
                    vinylStyle = vinylStyle,
                    drumBeat = visualizerSnapshot.drumBeat,
                    drumBeatProvider = beatProvider,
                    isPlaying = isPlaying,
                    modifier = Modifier.graphicsLayer {
                        val sc = 1.0f + beatProvider() * 0.135f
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
private fun KrisDevCardTopShimmer(modifier: Modifier = Modifier) {
    val cardAnim = rememberInfiniteTransition(label = "KrisDevTopShimmer")
    val barShimmerState = cardAnim.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "KrisDevTopBarShimmer"
    )
    Box(
        modifier = modifier.drawWithCache {
            val shimmerW = (size.width * 0.36f).coerceAtLeast(1f)
            val cachedShimmer = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.85f), Color.Transparent),
                startX = 0f,
                endX = shimmerW
            )
            onDrawBehind {
                val left = size.width * barShimmerState.value - shimmerW * 0.5f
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
private fun KrisDevCardLiveDot(
    active: Boolean,
    isPlaying: Boolean,
    activeColor: Color,
    idleColor: Color
) {
    if (active) {
        val pulse = rememberInfiniteTransition(label = "KrisDevHudPulseAnim")
        val alphaState = pulse.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "KrisDevHudPulse"
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer { alpha = alphaState.value }
                .clip(CircleShape)
                .background(activeColor)
        )
    } else {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (isPlaying) activeColor else idleColor)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KrisDevVinylSelectorSheet(
    selectedStyle: KrisDevVinylStyle,
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onSelectStyle: (KrisDevVinylStyle) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customization = theme.getCustomization()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.cardContainerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1A75FF).copy(alpha = 0.34f), Color(0xFF00E5FF).copy(alpha = 0.28f))
                            )
                        )
                        .border(1.2.dp, Color(0xFF00D4FF).copy(alpha = 0.75f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Album,
                        contentDescription = null,
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Colección Kris ⚡",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Vinilos azul neón eléctrico exclusivos",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(KrisDevVinylStyle.entries, key = { it.name }) { style ->
                    val isSelected = (style == selectedStyle)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            Color(0xFF00D4FF).copy(alpha = 0.16f)
                        } else {
                            theme.surfaceColor.copy(alpha = 0.68f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            brush = if (isSelected) {
                                Brush.horizontalGradient(listOf(Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFF00D4FF)))
                            } else {
                                Brush.horizontalGradient(listOf(Color(0xFF00D4FF).copy(alpha = 0.24f), Color(0xFF1A75FF).copy(alpha = 0.20f)))
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectStyle(style) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KrisDevVinylEmblem(
                                rotationDegrees = 0f,
                                vinylStyle = style,
                                discSize = 54.dp
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = if (isSelected) Color(0xFF00E5FF) else theme.textColorPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = style.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = theme.textColorSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF00D4FF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Seleccionado",
                                        tint = Color(0xFF020714),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
