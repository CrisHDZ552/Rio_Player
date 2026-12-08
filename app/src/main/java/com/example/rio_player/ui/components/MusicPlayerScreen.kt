package com.example.rio_player.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.R
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.UserProfileManager
import com.example.rio_player.player.AudioVisualizerEngine
import com.example.rio_player.player.AudioVisualizerSnapshot
import com.example.rio_player.player.SongPackageIO
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.ShuffleMode
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.model.sampleSongs
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import com.example.rio_player.ui.theme.Rio_PlayerTheme
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import com.example.rio_player.ui.theme.getSwitchColors
import com.example.rio_player.ui.theme.retroScanlines
import com.example.rio_player.ui.theme.sampleAngXDeltaruneColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.roundToInt

@Composable
private fun MascotAuraHalo(
    haloSize: androidx.compose.ui.unit.Dp,
    baseBrush: Brush,
    isPlaying: Boolean,
    drumBeat: Float,
    drumBeatProvider: (() -> Float)?
) {
    Box(
        modifier = Modifier
            .size(haloSize)
            .graphicsLayer {
                val rawBeat = if (isPlaying) (drumBeatProvider?.invoke() ?: drumBeat).coerceIn(0f, 1f) else 0f
                val s = 0.96f + (rawBeat * 0.24f)
                scaleX = s
                scaleY = s
                alpha = 0.58f + (rawBeat * 0.42f)
            }
            .clip(CircleShape)
            .background(baseBrush)
    )
}

@Composable
internal fun rememberActivePinnedIcon(): com.example.rio_player.player.PinnedAppIconOption? {
    val ctx = LocalContext.current
    val isInspection = androidx.compose.ui.platform.LocalInspectionMode.current
    remember(ctx, isInspection) {
        if (!isInspection) com.example.rio_player.player.AppThemeIconManager.ensurePinnedIconLoaded(ctx)
        true
    }
    val pinned by com.example.rio_player.player.AppThemeIconManager.pinnedIconState.collectAsState()
    return pinned
}

@Composable
fun RioluAuraEmblem(
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    drumBeatProvider: (() -> Float)? = null
) {
    val haloBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF00E5FF).copy(alpha = 0.50f),
                Color(0xFFFFC107).copy(alpha = 0.28f),
                Color.Transparent
            )
        )
    }
    val borderBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                Color(0xFF00E5FF),
                Color(0xFFFFC107),
                Color(0xFF0077C6),
                Color(0xFF00E5FF)
            )
        )
    }

    Box(
        modifier = modifier.size(155.dp),
        contentAlignment = Alignment.Center
    ) {
        MascotAuraHalo(155.dp, haloBrush, isPlaying, drumBeat, drumBeatProvider)

        // Central Emblem with Dual Sweep Gradient Border
        val pinnedIcon = rememberActivePinnedIcon()
        Box(
            modifier = Modifier
                .size(142.dp)
                .shadow(14.dp, CircleShape)
                .clip(CircleShape)
                .border(width = 3.5.dp, brush = borderBrush, shape = CircleShape)
                .background(Color(0xFF080E16)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = pinnedIcon?.iconDrawableRes ?: R.drawable.logo_rio_player),
                contentDescription = "Logo KriX Riolu",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun OtterBlueNeonEmblem(
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    drumBeatProvider: (() -> Float)? = null
) {
    val haloBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF1468FE).copy(alpha = 0.62f),
                Color(0xFF00C2FF).copy(alpha = 0.34f),
                Color.Transparent
            )
        )
    }
    val borderBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                Color(0xFF00C2FF),
                Color(0xFF1468FE),
                Color(0xFF0040D8),
                Color(0xFF00C2FF)
            )
        )
    }

    Box(
        modifier = modifier.size(158.dp),
        contentAlignment = Alignment.Center
    ) {
        MascotAuraHalo(158.dp, haloBrush, isPlaying, drumBeat, drumBeatProvider)

        // Central Emblem with Electric Neon Blue Sweep Border
        val pinnedIcon = rememberActivePinnedIcon()
        Box(
            modifier = Modifier
                .size(144.dp)
                .shadow(16.dp, CircleShape)
                .clip(CircleShape)
                .border(width = 3.5.dp, brush = borderBrush, shape = CircleShape)
                .background(Color(0xFF040916)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = pinnedIcon?.iconDrawableRes ?: R.drawable.logo_nut_player_blue),
                contentDescription = "Logo KriX Nutria Azul Neón",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun OtterEmblem(
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    drumBeatProvider: (() -> Float)? = null
) {
    val haloBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFB300).copy(alpha = 0.50f),
                Color(0xFF00ACC1).copy(alpha = 0.28f),
                Color.Transparent
            )
        )
    }
    val borderBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                Color(0xFFFFB300),
                Color(0xFF00ACC1),
                Color(0xFF8D6E63),
                Color(0xFFFFB300)
            )
        )
    }

    Box(
        modifier = modifier.size(155.dp),
        contentAlignment = Alignment.Center
    ) {
        MascotAuraHalo(155.dp, haloBrush, isPlaying, drumBeat, drumBeatProvider)

        // Central Emblem with Dual Sweep Gradient Border
        val pinnedIcon = rememberActivePinnedIcon()
        Box(
            modifier = Modifier
                .size(142.dp)
                .shadow(14.dp, CircleShape)
                .clip(CircleShape)
                .border(width = 3.5.dp, brush = borderBrush, shape = CircleShape)
                .background(Color(0xFF1A1009)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = pinnedIcon?.iconDrawableRes ?: R.drawable.logo_nut_player),
                contentDescription = "Logo KriX Nutria",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun MichXEmblem(
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    drumBeatProvider: (() -> Float)? = null
) {
    val haloBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFC107).copy(alpha = 0.50f),
                Color(0xFFE040FB).copy(alpha = 0.28f),
                Color.Transparent
            )
        )
    }
    val borderBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                Color(0xFFFFC107),
                Color(0xFFE040FB),
                Color(0xFF009688),
                Color(0xFFFFC107)
            )
        )
    }

    Box(
        modifier = modifier.size(155.dp),
        contentAlignment = Alignment.Center
    ) {
        MascotAuraHalo(155.dp, haloBrush, isPlaying, drumBeat, drumBeatProvider)

        // Central Emblem with Polygon / Retro Sweep Gradient Border
        val pinnedIcon = rememberActivePinnedIcon()
        Box(
            modifier = Modifier
                .size(142.dp)
                .shadow(14.dp, CircleShape)
                .clip(CircleShape)
                .border(width = 3.5.dp, brush = borderBrush, shape = CircleShape)
                .background(Color(0xFF160826)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = pinnedIcon?.iconDrawableRes ?: R.drawable.logo_mich_player),
                contentDescription = "Logo MichX",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun MichXMonochromeEmblem(
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    drumBeatProvider: (() -> Float)? = null
) {
    val haloBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f),
                Color.Gray.copy(alpha = 0.18f),
                Color.Transparent
            )
        )
    }

    Box(
        modifier = modifier.size(155.dp),
        contentAlignment = Alignment.Center
    ) {
        MascotAuraHalo(155.dp, haloBrush, isPlaying, drumBeat, drumBeatProvider)

        // Central Emblem with White Border & Raccoon Logo in Grayscale
        val pinnedIcon = rememberActivePinnedIcon()
        Box(
            modifier = Modifier
                .size(142.dp)
                .shadow(14.dp, CircleShape)
                .clip(CircleShape)
                .border(width = 3.5.dp, color = Color.White, shape = CircleShape)
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = pinnedIcon?.iconDrawableRes ?: R.drawable.logo_mich_player_bw),
                contentDescription = "Logo MichX B&W Raccoon",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun MichXPurpleEmblem(
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    drumBeatProvider: (() -> Float)? = null
) {
    val haloBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFFD500F9).copy(alpha = 0.50f),
                Color(0xFF7C4DFF).copy(alpha = 0.28f),
                Color.Transparent
            )
        )
    }
    val borderBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                Color(0xFFE040FB),
                Color(0xFFD500F9),
                Color(0xFF7C4DFF),
                Color(0xFFE040FB)
            )
        )
    }

    Box(
        modifier = modifier.size(155.dp),
        contentAlignment = Alignment.Center
    ) {
        MascotAuraHalo(155.dp, haloBrush, isPlaying, drumBeat, drumBeatProvider)

        // Central Emblem with Purple Neon Border & Raccoon Logo in Purple
        Box(
            modifier = Modifier
                .size(142.dp)
                .shadow(14.dp, CircleShape)
                .clip(CircleShape)
                .border(width = 3.5.dp, brush = borderBrush, shape = CircleShape)
                .background(Color(0xFF1E0A38)),
            contentAlignment = Alignment.Center
        ) {
            val pinnedIcon = rememberActivePinnedIcon()
            Image(
                painter = painterResource(id = pinnedIcon?.iconDrawableRes ?: R.drawable.logo_mich_player_purple),
                contentDescription = "Logo MichX Purple Raccoon",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

enum class MichDevVinylStyle(
    val displayName: String,
    val subtitle: String,
    val badgeLabel: String
) {
    PARTY_STAR_BOARD("Fiesta Estelar", "Vinilo púrpura de tablero • Dados y estrellas", "PARTY STAR LP"),
    OBSIDIAN_NEON("Clásico Obsidiana", "Vinilo negro brillante • Aro neón", "OBSIDIAN LP"),
    SYNTHWAVE_PURPLE("Púrpura Translúcido", "Prensado violeta cristalino", "ULTRAVIOLET LP"),
    GOLD_PLATINUM("Disco de Oro", "Edición dorada 24K de colección", "GOLD 24K LP"),
    HOLOGRAPHIC_PRISM("Holográfico Prisma", "Brillo iridiscente multicolor", "PRISM HOLO LP"),
    GALAXY_SPLATTER("Galaxia Splatter", "Salpicado cósmico neón", "GALAXY SPLATTER"),
    FROSTED_WHITE("Blanco Perla", "Vinilo marfil edición limitada", "PEARL WHITE LP"),
    PIXEL_8BIT("Vinilo 8-Bit Pixel", "Disco y mapache pixel art retro", "8-BIT PIXEL LP")
}

private val cachedMichRaccoonSprites = ConcurrentHashMap<Int, ImageBitmap>()

private val cachedMich8BitDiscBitmap: ImageBitmap by lazy {
    val grid = 32
    val mid = (grid - 1) / 2f
    val pixels = IntArray(grid * grid)
    for (gy in 0 until grid) {
        for (gx in 0 until grid) {
            val dx = gx - mid
            val dy = gy - mid
            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
            if (dist > 15.6f) continue

            val argb: Int = when {
                dist > 14.35f -> if ((gx + gy) % 4 == 0) 0xFF00E5FF.toInt() else 0xFFD500F9.toInt()
                dist in 6.75f..7.85f -> if ((gx + gy) % 3 == 0) 0xFF00E5FF.toInt() else 0xFFE040FB.toInt()
                dist < 6.75f -> if ((gx + gy) % 2 == 0) 0xFF150626.toInt() else 0xFF110520.toInt()
                else -> {
                    val isTopLeftSheen = (dx < -2f && dy < -2f && kotlin.math.abs(dx - dy) < 2.2f && dist in 9.0f..13.5f)
                    val isBottomRightSheen = (dx > 2f && dy > 2f && kotlin.math.abs(dx - dy) < 2.2f && dist in 9.0f..13.5f)
                    val ringBand = dist.toInt()
                    when {
                        isTopLeftSheen -> if (ringBand % 2 == 0) 0xB8FFFFFF.toInt() else 0xBF00E5FF.toInt()
                        isBottomRightSheen -> 0xA6E040FB.toInt()
                        ringBand == 11 -> 0xFF05030A.toInt()
                        ringBand % 2 == 0 -> 0xFF281745.toInt()
                        else -> 0xFF0D0818.toInt()
                    }
                }
            }
            pixels[gy * grid + gx] = argb
        }
    }
    android.graphics.Bitmap.createBitmap(pixels, grid, grid, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}

private val MICH_PARTY_SPACE_PALETTE = arrayOf(
    Color(0xFF29B6F6),
    Color(0xFFE040FB),
    Color(0xFFFF4081),
    Color(0xFFFFD54F)
)

private val MICH_GALAXY_SPLATTER_STARTS = floatArrayOf(-15f, 38f, 88f, 142f, 205f, 264f, 312f)
private val MICH_GALAXY_SPLATTER_SWEEPS = floatArrayOf(24f, 18f, 28f, 22f, 30f, 20f, 16f)
private val MICH_GALAXY_SPLATTER_COLORS = arrayOf(
    Color(0xFFFF2E97).copy(alpha = 0.55f),
    Color(0xFF00D4FF).copy(alpha = 0.52f),
    Color(0xFFB388FF).copy(alpha = 0.50f),
    Color(0xFFFF4081).copy(alpha = 0.48f),
    Color(0xFF00E5FF).copy(alpha = 0.46f),
    Color(0xFFE040FB).copy(alpha = 0.58f),
    Color(0xFFFFFFFF).copy(alpha = 0.35f)
)
private val MICH_GALAXY_STAR_ANGLES = doubleArrayOf(18.0, 62.0, 115.0, 174.0, 228.0, 286.0, 336.0, 48.0, 196.0, 304.0)

@Composable
private fun rememberPixelatedMichRaccoonSprite(gridSize: Int = 22): ImageBitmap? {
    val context = LocalContext.current
    var sprite by remember(gridSize) { mutableStateOf(cachedMichRaccoonSprites[gridSize]) }
    LaunchedEffect(context, gridSize) {
        if (sprite != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.Default) {
            cachedMichRaccoonSprites[gridSize]?.let { return@withContext it }
            try {
                val opts = android.graphics.BitmapFactory.Options().apply {
                    inSampleSize = 4
                }
                val raw = android.graphics.BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.ic_launcher_michx_purple_art,
                    opts
                ) ?: return@withContext null

                val w = raw.width
                val h = raw.height
                val rawPixels = IntArray(w * h)
                raw.getPixels(rawPixels, 0, w, 0, 0, w, h)
                raw.recycle()

                var minX = w
                var minY = h
                var maxX = 0
                var maxY = 0
                for (y in 0 until h step 2) {
                    val rowOff = y * w
                    for (x in 0 until w step 2) {
                        val alpha = (rawPixels[rowOff + x] ushr 24) and 0xFF
                        if (alpha > 40) {
                            if (x < minX) minX = x
                            if (x > maxX) maxX = x
                            if (y < minY) minY = y
                            if (y > maxY) maxY = y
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
                    val dstRow = py * gridSize
                    for (px in 0 until gridSize) {
                        val srcX = (offX + ((px + 0.5f) / gridSize) * side).toInt().coerceIn(0, w - 1)
                        val pixel = rawPixels[srcRow + srcX]
                        val alpha = (pixel ushr 24) and 0xFF
                        outPixels[dstRow + px] = if (alpha > 95) {
                            val r = (pixel ushr 16) and 0xFF
                            val b = pixel and 0xFF
                            val lum = (r + b) / 2
                            when {
                                py < gridSize / 3 && lum > 175 -> 0xFFE040FB.toInt()
                                lum > 140 -> 0xFFB800FF.toInt()
                                else -> 0xFF7C00D8.toInt()
                            }
                        } else {
                            0x00000000
                        }
                    }
                }
                val img = android.graphics.Bitmap.createBitmap(
                    outPixels,
                    gridSize,
                    gridSize,
                    android.graphics.Bitmap.Config.ARGB_8888
                ).asImageBitmap()
                cachedMichRaccoonSprites[gridSize] = img
                img
            } catch (_: Exception) {
                null
            }
        }
        sprite = loaded
    }
    return sprite
}

@Composable
private fun MichDev8BitVinylContent(
    rotationDegrees: Float,
    discSize: androidx.compose.ui.unit.Dp,
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    rotationProvider: (() -> Float)? = null,
    drumBeatProvider: (() -> Float)? = null
) {
    val haloSize = discSize + 12.dp
    val pinnedIcon = rememberActivePinnedIcon()
    val raccoonSprite = rememberPixelatedMichRaccoonSprite(gridSize = 22)
    val baseHaloBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF00E5FF).copy(alpha = 0.42f),
                Color(0xFFD500F9).copy(alpha = 0.34f),
                Color.Transparent
            )
        )
    }

    Box(
        modifier = modifier
            .size(haloSize)
            .drawBehind {
                val beat = if (isPlaying) (drumBeatProvider?.invoke() ?: drumBeat).coerceIn(0f, 1f) else 0f
                if (beat > 0.08f) {
                    val ringRadius = (discSize.toPx() * 0.5f + 4.dp.toPx()) * (1.0f + beat * 0.14f)
                    drawCircle(
                        color = Color(0xFF00E5FF).copy(alpha = (beat * 0.65f).coerceIn(0f, 0.72f)),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (1.6f + beat * 2.0f).dp.toPx())
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Neon Arcade Halo behind the 8-bit vinyl (layer-phase scale/alpha, zero recompositions)
        Box(
            modifier = Modifier
                .size(haloSize)
                .graphicsLayer {
                    val beat = if (isPlaying) (drumBeatProvider?.invoke() ?: drumBeat).coerceIn(0f, 1f) else 0f
                    val s = 0.96f + (beat * 0.24f)
                    scaleX = s
                    scaleY = s
                    alpha = (0.56f + beat * 0.52f).coerceIn(0.4f, 1f)
                }
                .clip(CircleShape)
                .background(baseHaloBrush)
        )

        // Pre-rendered 32x32 Pixel-Art Vinyl Disc + Nearest-Neighbor 8-Bit Raccoon Sprite (2 drawImage calls vs ~760 drawRect!)
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .size(discSize)
                .graphicsLayer {
                    val rawAngle = rotationProvider?.invoke() ?: rotationDegrees
                    rotationZ = ((rawAngle / 6f).toInt() * 6f)
                }
        ) {
            val sidePx = size.minDimension.toInt().coerceAtLeast(1)
            val dx = ((size.width - sidePx) / 2f).toInt()
            val dy = ((size.height - sidePx) / 2f).toInt()
            drawImage(
                image = cachedMich8BitDiscBitmap,
                dstOffset = androidx.compose.ui.unit.IntOffset(dx, dy),
                dstSize = androidx.compose.ui.unit.IntSize(sidePx, sidePx),
                filterQuality = FilterQuality.None
            )

            // Crisp nearest-neighbor 8-bit Raccoon sprite centered inside the pixelated label (unless user pinned a custom icon)
            if (pinnedIcon == null && raccoonSprite != null) {
                val spriteSide = (size.minDimension * 0.34f).toInt().coerceAtLeast(1)
                val topLeftX = ((size.width - spriteSide) / 2f).toInt()
                val topLeftY = ((size.height - spriteSide) / 2f).toInt()
                drawImage(
                    image = raccoonSprite,
                    dstOffset = androidx.compose.ui.unit.IntOffset(topLeftX, topLeftY),
                    dstSize = androidx.compose.ui.unit.IntSize(spriteSide, spriteSide),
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
                        val rawAngle = rotationProvider?.invoke() ?: rotationDegrees
                        rotationZ = ((rawAngle / 6f).toInt() * 6f)
                    }
                    .clip(CircleShape)
                    .border(1.5.dp, Color(0xFF00E5FF), CircleShape)
            )
        }
    }
}

@Composable
fun MichDevVinylEmblem(
    rotationDegrees: Float,
    vinylStyle: MichDevVinylStyle = MichDevVinylStyle.OBSIDIAN_NEON,
    discSize: androidx.compose.ui.unit.Dp = 176.dp,
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    rotationProvider: (() -> Float)? = null,
    drumBeatProvider: (() -> Float)? = null
) {
    if (vinylStyle == MichDevVinylStyle.PIXEL_8BIT) {
        MichDev8BitVinylContent(
            rotationDegrees = rotationDegrees,
            discSize = discSize,
            drumBeat = drumBeat,
            isPlaying = isPlaying,
            modifier = modifier,
            rotationProvider = rotationProvider,
            drumBeatProvider = drumBeatProvider
        )
        return
    }

    val haloSize = discSize + 12.dp
    val labelSize = discSize * 0.432f

    val haloBrush = remember(vinylStyle) {
        val colors = when (vinylStyle) {
            MichDevVinylStyle.PARTY_STAR_BOARD -> listOf(Color(0xFFE040FB).copy(alpha = 0.54f), Color(0xFFFFD54F).copy(alpha = 0.36f), Color.Transparent)
            MichDevVinylStyle.OBSIDIAN_NEON -> listOf(Color(0xFFD500F9).copy(alpha = 0.48f), Color(0xFF7C4DFF).copy(alpha = 0.28f), Color.Transparent)
            MichDevVinylStyle.SYNTHWAVE_PURPLE -> listOf(Color(0xFFE040FB).copy(alpha = 0.54f), Color(0xFFAA00FF).copy(alpha = 0.30f), Color.Transparent)
            MichDevVinylStyle.GOLD_PLATINUM -> listOf(Color(0xFFFFD54F).copy(alpha = 0.52f), Color(0xFFFFAB00).copy(alpha = 0.28f), Color.Transparent)
            MichDevVinylStyle.HOLOGRAPHIC_PRISM -> listOf(Color(0xFF00E5FF).copy(alpha = 0.48f), Color(0xFFE040FB).copy(alpha = 0.32f), Color.Transparent)
            MichDevVinylStyle.GALAXY_SPLATTER -> listOf(Color(0xFFFF2E97).copy(alpha = 0.48f), Color(0xFF00D4FF).copy(alpha = 0.30f), Color.Transparent)
            MichDevVinylStyle.FROSTED_WHITE -> listOf(Color(0xFFE1BEE7).copy(alpha = 0.48f), Color(0xFFD500F9).copy(alpha = 0.26f), Color.Transparent)
            MichDevVinylStyle.PIXEL_8BIT -> listOf(Color(0xFF00E5FF).copy(alpha = 0.42f), Color(0xFFD500F9).copy(alpha = 0.32f), Color.Transparent)
        }
        Brush.radialGradient(colors = colors)
    }

    val beatRingColor = when (vinylStyle) {
        MichDevVinylStyle.PARTY_STAR_BOARD,
        MichDevVinylStyle.GOLD_PLATINUM -> Color(0xFFFFD54F)
        MichDevVinylStyle.HOLOGRAPHIC_PRISM -> Color(0xFF00E5FF)
        MichDevVinylStyle.GALAXY_SPLATTER -> Color(0xFFFF2E97)
        MichDevVinylStyle.FROSTED_WHITE -> Color(0xFFE1BEE7)
        else -> Color(0xFFE040FB)
    }

    val labelBorderBrush = remember(vinylStyle) {
        val labelBorderColors = when (vinylStyle) {
            MichDevVinylStyle.PARTY_STAR_BOARD -> listOf(Color(0xFFFFD54F), Color(0xFFE040FB), Color(0xFF29B6F6), Color(0xFFFF4081), Color(0xFFFFD54F))
            MichDevVinylStyle.GOLD_PLATINUM -> listOf(Color(0xFFFFE082), Color(0xFFFFB300), Color(0xFFE040FB), Color(0xFFFFE082))
            MichDevVinylStyle.HOLOGRAPHIC_PRISM -> listOf(Color(0xFF00E5FF), Color(0xFFE040FB), Color(0xFFFF4081), Color(0xFF7C4DFF), Color(0xFF00E5FF))
            MichDevVinylStyle.GALAXY_SPLATTER -> listOf(Color(0xFFFF2E97), Color(0xFFB388FF), Color(0xFF00D4FF), Color(0xFFFF2E97))
            else -> listOf(Color(0xFFE040FB), Color(0xFFD500F9), Color(0xFF7C4DFF), Color(0xFFE040FB))
        }
        Brush.sweepGradient(colors = labelBorderColors)
    }

    val labelBgBrush = remember(vinylStyle) {
        val labelBgColors = when (vinylStyle) {
            MichDevVinylStyle.FROSTED_WHITE -> listOf(Color(0xFF1A092E), Color(0xFF0C0417), Color(0xFF05020A))
            MichDevVinylStyle.GOLD_PLATINUM -> listOf(Color(0xFF241138), Color(0xFF120720), Color(0xFF080311))
            else -> listOf(Color(0xFF280D47), Color(0xFF140624), Color(0xFF0A0314))
        }
        Brush.radialGradient(colors = labelBgColors)
    }

    val bodyStops = remember(vinylStyle) {
        when (vinylStyle) {
            MichDevVinylStyle.PARTY_STAR_BOARD -> arrayOf(
                0.00f to Color(0xFF2B0059),
                0.45f to Color(0xFF42067D),
                0.60f to Color(0xFF240347),
                0.76f to Color(0xFF53099E),
                0.90f to Color(0xFF28044D),
                1.00f to Color(0xFF15022B)
            )
            MichDevVinylStyle.OBSIDIAN_NEON -> arrayOf(
                0.00f to Color(0xFF150924),
                0.44f to Color(0xFF101016),
                0.50f to Color(0xFF0A0A0E),
                0.66f to Color(0xFF16131E),
                0.78f to Color(0xFF09090D),
                0.92f to Color(0xFF15121D),
                1.00f to Color(0xFF060609)
            )
            MichDevVinylStyle.SYNTHWAVE_PURPLE -> arrayOf(
                0.00f to Color(0xFF29004D),
                0.46f to Color(0xFF3E0078),
                0.58f to Color(0xFF5A00A8),
                0.72f to Color(0xFF350068),
                0.86f to Color(0xFF6A00C9),
                1.00f to Color(0xFF230042)
            )
            MichDevVinylStyle.GOLD_PLATINUM -> arrayOf(
                0.00f to Color(0xFF6B4700),
                0.46f to Color(0xFFB87F0A),
                0.58f to Color(0xFFFFD54F),
                0.72f to Color(0xFFC48B0E),
                0.86f to Color(0xFFFFE082),
                1.00f to Color(0xFF8C5B00)
            )
            MichDevVinylStyle.HOLOGRAPHIC_PRISM -> arrayOf(
                0.00f to Color(0xFF121024),
                0.46f to Color(0xFF1A1633),
                0.62f to Color(0xFF1E2B42),
                0.76f to Color(0xFF2D1742),
                0.90f to Color(0xFF15273B),
                1.00f to Color(0xFF0B0A18)
            )
            MichDevVinylStyle.GALAXY_SPLATTER -> arrayOf(
                0.00f to Color(0xFF0C0524),
                0.48f to Color(0xFF130836),
                0.68f to Color(0xFF0A041E),
                0.85f to Color(0xFF1B0A47),
                1.00f to Color(0xFF060214)
            )
            MichDevVinylStyle.FROSTED_WHITE -> arrayOf(
                0.00f to Color(0xFFD5CBE6),
                0.46f to Color(0xFFEBE5F5),
                0.62f to Color(0xFFF6F2FC),
                0.78f to Color(0xFFD8CEE8),
                0.92f to Color(0xFFF1ECF9),
                1.00f to Color(0xFFC7BADB)
            )
            MichDevVinylStyle.PIXEL_8BIT -> arrayOf(
                0.00f to Color(0xFF150924),
                1.00f to Color(0xFF060609)
            )
        }
    }

    val sheenStops = remember(vinylStyle) {
        when (vinylStyle) {
            MichDevVinylStyle.GOLD_PLATINUM -> arrayOf(
                0.00f to Color.Transparent,
                0.08f to Color.White.copy(alpha = 0.30f),
                0.15f to Color(0xFFFFE082).copy(alpha = 0.24f),
                0.23f to Color.Transparent,
                0.50f to Color.Transparent,
                0.58f to Color.White.copy(alpha = 0.26f),
                0.65f to Color(0xFFFFD54F).copy(alpha = 0.22f),
                0.73f to Color.Transparent,
                1.00f to Color.Transparent
            )
            MichDevVinylStyle.HOLOGRAPHIC_PRISM -> arrayOf(
                0.00f to Color.Transparent,
                0.07f to Color(0xFF00E5FF).copy(alpha = 0.32f),
                0.14f to Color(0xFFE040FB).copy(alpha = 0.30f),
                0.22f to Color.Transparent,
                0.48f to Color.Transparent,
                0.57f to Color(0xFFFF4081).copy(alpha = 0.28f),
                0.64f to Color(0xFF18FFFF).copy(alpha = 0.30f),
                0.73f to Color.Transparent,
                1.00f to Color.Transparent
            )
            MichDevVinylStyle.FROSTED_WHITE -> arrayOf(
                0.00f to Color.Transparent,
                0.09f to Color.White.copy(alpha = 0.42f),
                0.16f to Color(0xFFE040FB).copy(alpha = 0.14f),
                0.24f to Color.Transparent,
                0.50f to Color.Transparent,
                0.59f to Color.White.copy(alpha = 0.36f),
                0.66f to Color(0xFF7C4DFF).copy(alpha = 0.12f),
                0.74f to Color.Transparent,
                1.00f to Color.Transparent
            )
            else -> arrayOf(
                0.00f to Color.Transparent,
                0.09f to Color.White.copy(alpha = 0.14f),
                0.15f to Color(0xFFE040FB).copy(alpha = 0.18f),
                0.22f to Color.Transparent,
                0.50f to Color.Transparent,
                0.59f to Color.White.copy(alpha = 0.12f),
                0.65f to Color(0xFF7C4DFF).copy(alpha = 0.16f),
                0.72f to Color.Transparent,
                1.00f to Color.Transparent
            )
        }
    }

    Box(
        modifier = modifier
            .size(haloSize)
            .drawBehind {
                val beat = if (isPlaying) (drumBeatProvider?.invoke() ?: drumBeat).coerceIn(0f, 1f) else 0f
                if (beat > 0.08f) {
                    val ringRadius = (discSize.toPx() * 0.5f + 4.dp.toPx()) * (1.0f + beat * 0.14f)
                    drawCircle(
                        color = beatRingColor.copy(alpha = (beat * 0.62f).coerceIn(0f, 0.70f)),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (1.6f + beat * 2.0f).dp.toPx())
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer Ambient Pulsing Halo (layer-phase scale/alpha, zero recompositions)
        Box(
            modifier = Modifier
                .size(haloSize)
                .graphicsLayer {
                    val beat = if (isPlaying) (drumBeatProvider?.invoke() ?: drumBeat).coerceIn(0f, 1f) else 0f
                    val s = 0.96f + (beat * 0.24f)
                    scaleX = s
                    scaleY = s
                    alpha = (0.56f + beat * 0.52f).coerceIn(0.4f, 1f)
                }
                .clip(CircleShape)
                .background(haloBrush)
        )

        // Shadow sits OUTSIDE graphicsLayer rotation; Offscreen caches the 24 vinyl grooves + gradients in GPU texture!
        Box(
            modifier = Modifier
                .size(discSize)
                .shadow(16.dp, CircleShape)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    rotationZ = rotationProvider?.invoke() ?: rotationDegrees
                }
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = this.center
                val strokeScale = (size.minDimension / 460f).coerceIn(0.45f, 1.15f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = bodyStops,
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )

                // 2. Special Pressing Accents (Party Board Ring, Galaxy Splatter, or Holographic Prism)
                if (vinylStyle == MichDevVinylStyle.PARTY_STAR_BOARD) {
                    val boardTrackR = radius * 0.74f
                    drawCircle(
                        color = Color(0xFFFFD54F).copy(alpha = 0.24f),
                        radius = boardTrackR,
                        center = center,
                        style = Stroke(width = (1.6f * strokeScale).dp.toPx().coerceAtLeast(1f))
                    )
                    for (i in 0 until 12) {
                        val rad = (i * 30.0) * PI / 180.0
                        val sx = center.x + (cos(rad) * boardTrackR).toFloat()
                        val sy = center.y + (sin(rad) * boardTrackR).toFloat()
                        val spaceCol = MICH_PARTY_SPACE_PALETTE[i % MICH_PARTY_SPACE_PALETTE.size]
                        val tileR = (if (i % 4 == 3) 6.0f else 4.6f) * strokeScale * density.coerceAtMost(3f) * 0.62f
                        drawCircle(
                            color = spaceCol.copy(alpha = 0.62f),
                            radius = tileR,
                            center = androidx.compose.ui.geometry.Offset(sx, sy)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f),
                            radius = tileR * 0.42f,
                            center = androidx.compose.ui.geometry.Offset(sx, sy)
                        )
                    }
                } else if (vinylStyle == MichDevVinylStyle.GALAXY_SPLATTER) {
                    val arcStroke = Stroke(width = (10f * strokeScale).dp.toPx().coerceAtLeast(3f))
                    for (idx in MICH_GALAXY_SPLATTER_STARTS.indices) {
                        val bandFrac = 0.56f + (idx % 3) * 0.14f
                        val rBand = radius * bandFrac
                        drawArc(
                            color = MICH_GALAXY_SPLATTER_COLORS[idx],
                            startAngle = MICH_GALAXY_SPLATTER_STARTS[idx],
                            sweepAngle = MICH_GALAXY_SPLATTER_SWEEPS[idx],
                            useCenter = false,
                            topLeft = androidx.compose.ui.geometry.Offset(center.x - rBand, center.y - rBand),
                            size = androidx.compose.ui.geometry.Size(rBand * 2f, rBand * 2f),
                            style = arcStroke
                        )
                    }
                    val dotRadius = (2.2f * strokeScale).dp.toPx().coerceAtLeast(1.5f)
                    for (idx in MICH_GALAXY_STAR_ANGLES.indices) {
                        val rad = Math.toRadians(MICH_GALAXY_STAR_ANGLES[idx])
                        val dist = radius * (0.55f + (idx % 4) * 0.10f)
                        val sx = center.x + (cos(rad) * dist).toFloat()
                        val sy = center.y + (sin(rad) * dist).toFloat()
                        val dotCol = when (idx % 3) {
                            0 -> Color.White.copy(alpha = 0.78f)
                            1 -> Color(0xFF00E5FF).copy(alpha = 0.85f)
                            else -> Color(0xFFFF4081).copy(alpha = 0.85f)
                        }
                        drawCircle(color = dotCol, radius = dotRadius, center = androidx.compose.ui.geometry.Offset(sx, sy))
                    }
                } else if (vinylStyle == MichDevVinylStyle.HOLOGRAPHIC_PRISM) {
                    val prismBrush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFFE040FB).copy(alpha = 0.24f),
                            0.20f to Color(0xFF00E5FF).copy(alpha = 0.28f),
                            0.40f to Color(0xFF7C4DFF).copy(alpha = 0.24f),
                            0.60f to Color(0xFFFF4081).copy(alpha = 0.26f),
                            0.80f to Color(0xFF18FFFF).copy(alpha = 0.26f),
                            1.00f to Color(0xFFE040FB).copy(alpha = 0.24f)
                        ),
                        center = center
                    )
                    drawCircle(brush = prismBrush, radius = radius * 0.96f, center = center)
                }

                // 3. Concentric LP Micro-Grooves & Track Separators
                val grooveStart = radius * 0.49f
                val grooveEnd = radius * 0.955f
                val grooveCount = 24
                val dividerColor = when (vinylStyle) {
                    MichDevVinylStyle.FROSTED_WHITE -> Color(0xFF8E7BA8).copy(alpha = 0.35f)
                    MichDevVinylStyle.GOLD_PLATINUM -> Color(0xFF5A3B00).copy(alpha = 0.45f)
                    else -> Color(0xFF040407)
                }
                val dividerStroke = Stroke(width = (2.0f * strokeScale).dp.toPx().coerceAtLeast(1.2f))
                val grooveStroke = Stroke(width = (0.85f * strokeScale).dp.toPx().coerceAtLeast(0.6f))

                for (i in 0 until grooveCount) {
                    val t = i.toFloat() / (grooveCount - 1).toFloat()
                    val r = grooveStart + (grooveEnd - grooveStart) * t
                    if (i == 8 || i == 16) {
                        drawCircle(
                            color = dividerColor,
                            radius = r,
                            center = center,
                            style = dividerStroke
                        )
                    } else {
                        val strokeColor = when (vinylStyle) {
                            MichDevVinylStyle.PARTY_STAR_BOARD -> when {
                                i % 4 == 0 -> Color(0xFFFFD54F).copy(alpha = 0.24f)
                                i % 2 == 0 -> Color(0xFFE040FB).copy(alpha = 0.24f)
                                else -> Color(0xFF1A0033).copy(alpha = 0.45f)
                            }
                            MichDevVinylStyle.OBSIDIAN_NEON -> when {
                                i % 4 == 0 -> Color(0xFFE040FB).copy(alpha = 0.14f)
                                i % 2 == 0 -> Color.White.copy(alpha = 0.085f)
                                else -> Color.Black.copy(alpha = 0.45f)
                            }
                            MichDevVinylStyle.SYNTHWAVE_PURPLE -> when {
                                i % 3 == 0 -> Color(0xFFEA80FC).copy(alpha = 0.28f)
                                i % 2 == 0 -> Color.White.copy(alpha = 0.12f)
                                else -> Color(0xFF1A0033).copy(alpha = 0.45f)
                            }
                            MichDevVinylStyle.GOLD_PLATINUM -> when {
                                i % 3 == 0 -> Color(0xFFFFF8E1).copy(alpha = 0.34f)
                                i % 2 == 0 -> Color(0xFF704800).copy(alpha = 0.35f)
                                else -> Color(0xFFFFD54F).copy(alpha = 0.22f)
                            }
                            MichDevVinylStyle.HOLOGRAPHIC_PRISM -> when {
                                i % 4 == 0 -> Color(0xFF00E5FF).copy(alpha = 0.24f)
                                i % 2 == 0 -> Color(0xFFE040FB).copy(alpha = 0.18f)
                                else -> Color.Black.copy(alpha = 0.38f)
                            }
                            MichDevVinylStyle.GALAXY_SPLATTER -> when {
                                i % 4 == 0 -> Color(0xFFB388FF).copy(alpha = 0.20f)
                                i % 2 == 0 -> Color.White.copy(alpha = 0.09f)
                                else -> Color.Black.copy(alpha = 0.42f)
                            }
                            MichDevVinylStyle.FROSTED_WHITE -> when {
                                i % 4 == 0 -> Color(0xFF9C27B0).copy(alpha = 0.18f)
                                i % 2 == 0 -> Color(0xFF6A5885).copy(alpha = 0.22f)
                                else -> Color.White.copy(alpha = 0.55f)
                            }
                            MichDevVinylStyle.PIXEL_8BIT -> Color(0xFF281745)
                        }
                        drawCircle(
                            color = strokeColor,
                            radius = r,
                            center = center,
                            style = grooveStroke
                        )
                    }
                }

                // 4. Asymmetric Rotating Highlight Arcs
                val glintColorA = when (vinylStyle) {
                    MichDevVinylStyle.PARTY_STAR_BOARD -> Color(0xFFFFE082).copy(alpha = 0.46f)
                    MichDevVinylStyle.GOLD_PLATINUM -> Color(0xFFFFF8E1).copy(alpha = 0.45f)
                    MichDevVinylStyle.HOLOGRAPHIC_PRISM -> Color(0xFF00E5FF).copy(alpha = 0.42f)
                    MichDevVinylStyle.FROSTED_WHITE -> Color(0xFFD500F9).copy(alpha = 0.30f)
                    else -> Color(0xFFE040FB).copy(alpha = 0.32f)
                }
                val glintColorB = when (vinylStyle) {
                    MichDevVinylStyle.PARTY_STAR_BOARD -> Color(0xFFFF5CFF).copy(alpha = 0.42f)
                    MichDevVinylStyle.GOLD_PLATINUM -> Color(0xFFFFAB00).copy(alpha = 0.40f)
                    MichDevVinylStyle.HOLOGRAPHIC_PRISM -> Color(0xFFFF4081).copy(alpha = 0.38f)
                    else -> Color(0xFF7C4DFF).copy(alpha = 0.30f)
                }
                val glintStroke = Stroke(width = (1.6f * strokeScale).dp.toPx().coerceAtLeast(1f))
                val glintTopLeft = androidx.compose.ui.geometry.Offset(radius * 0.14f, radius * 0.14f)
                val glintSize = androidx.compose.ui.geometry.Size(radius * 1.72f, radius * 1.72f)
                drawArc(
                    color = glintColorA,
                    startAngle = -28f,
                    sweepAngle = 42f,
                    useCenter = false,
                    topLeft = glintTopLeft,
                    size = glintSize,
                    style = glintStroke
                )
                drawArc(
                    color = glintColorB,
                    startAngle = 152f,
                    sweepAngle = 42f,
                    useCenter = false,
                    topLeft = glintTopLeft,
                    size = glintSize,
                    style = glintStroke
                )

                // Run-out dead-wax separator ring around center label
                val rimAccent = when (vinylStyle) {
                    MichDevVinylStyle.PARTY_STAR_BOARD,
                    MichDevVinylStyle.GOLD_PLATINUM -> Color(0xFFFFD54F)
                    MichDevVinylStyle.HOLOGRAPHIC_PRISM -> Color(0xFF00E5FF)
                    MichDevVinylStyle.GALAXY_SPLATTER -> Color(0xFFFF2E97)
                    else -> Color(0xFFD500F9)
                }
                drawCircle(
                    color = rimAccent.copy(alpha = 0.36f),
                    radius = radius * 0.46f,
                    center = center,
                    style = Stroke(width = (1.0f * strokeScale).dp.toPx().coerceAtLeast(0.8f))
                )

                // Outer beveled vinyl rim
                drawCircle(
                    color = rimAccent.copy(alpha = 0.68f),
                    radius = radius - 1.dp.toPx(),
                    center = center,
                    style = glintStroke
                )
            }

            // Center Vinyl Record Label with Purple Raccoon Emblem (or User's Pinned Icon!)
            val pinnedIcon = rememberActivePinnedIcon()
            Box(
                modifier = Modifier
                    .size(labelSize)
                    .clip(CircleShape)
                    .background(labelBgBrush)
                    .border(
                        width = if (discSize > 120.dp) 2.dp else 1.3.dp,
                        brush = labelBorderBrush,
                        shape = CircleShape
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
                        painter = painterResource(id = R.drawable.ic_launcher_michx_purple_art),
                        contentDescription = "Mapache en centro de vinilo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(1.36f)
                    )
                }
            }
        }

        // Stationary Anisotropic Vinyl Sheen Overlay
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .size(discSize)
                .clip(CircleShape)
        ) {
            val radius = size.minDimension / 2f
            val sheenBrush = Brush.sweepGradient(colorStops = sheenStops, center = center)
            val grooveMidRadius = radius * 0.72f
            val grooveBandWidth = radius * 0.50f
            drawCircle(
                brush = sheenBrush,
                radius = grooveMidRadius,
                center = center,
                style = Stroke(width = grooveBandWidth)
            )
        }
    }
}

@Composable
fun FoxEmblem(
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    drumBeatProvider: (() -> Float)? = null
) {
    val haloBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFFFF6F00).copy(alpha = 0.50f),
                Color(0xFFFF3D00).copy(alpha = 0.28f),
                Color.Transparent
            )
        )
    }
    val borderBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                Color(0xFFFF6F00),
                Color(0xFFFF3D00),
                Color(0xFFFFAB00),
                Color(0xFFFF6F00)
            )
        )
    }

    Box(
        modifier = modifier.size(155.dp),
        contentAlignment = Alignment.Center
    ) {
        MascotAuraHalo(155.dp, haloBrush, isPlaying, drumBeat, drumBeatProvider)

        Box(
            modifier = Modifier
                .size(142.dp)
                .shadow(14.dp, CircleShape)
                .clip(CircleShape)
                .border(width = 3.5.dp, brush = borderBrush, shape = CircleShape)
                .background(Color(0xFF140A03)),
            contentAlignment = Alignment.Center
        ) {
            val pinnedIcon = rememberActivePinnedIcon()
            Image(
                painter = painterResource(id = pinnedIcon?.iconDrawableRes ?: R.drawable.logo_fox_player),
                contentDescription = "Logo KriX Fox",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun TitoXEmblem(
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    drumBeatProvider: (() -> Float)? = null
) {
    val haloBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFFFF6D00).copy(alpha = 0.50f),
                Color(0xFF7CB342).copy(alpha = 0.28f),
                Color.Transparent
            )
        )
    }
    val borderBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                Color(0xFFFF6D00),
                Color(0xFF7CB342),
                Color(0xFFFF9100),
                Color(0xFFFF6D00)
            )
        )
    }

    Box(
        modifier = modifier.size(155.dp),
        contentAlignment = Alignment.Center
    ) {
        MascotAuraHalo(155.dp, haloBrush, isPlaying, drumBeat, drumBeatProvider)

        Box(
            modifier = Modifier
                .size(142.dp)
                .shadow(14.dp, CircleShape)
                .clip(CircleShape)
                .border(width = 3.5.dp, brush = borderBrush, shape = CircleShape)
                .background(Color(0xFF1B0E09)),
            contentAlignment = Alignment.Center
        ) {
            val pinnedIcon = rememberActivePinnedIcon()
            Image(
                painter = painterResource(id = pinnedIcon?.iconDrawableRes ?: R.drawable.logo_tito_player),
                contentDescription = "Logo TitoX Red Panda",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun AngXEmblem(
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    drumBeatProvider: (() -> Float)? = null
) {
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canAnimate = perfState.canAnimateGeneral && isScreenActive

    val colorPhaseState: State<Float> = if (canAnimate) {
        val infiniteTransition = rememberInfiniteTransition(label = "AngXDeltarunePulse")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(8000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "AngXEmblemPhase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Box(
        modifier = modifier.size(158.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer Pulsing Aura drawn purely in Canvas draw-phase (zero recompositions)
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .size(158.dp)
                .graphicsLayer {
                    val beat = if (isPlaying) (drumBeatProvider?.invoke() ?: drumBeat).coerceIn(0f, 1f) else 0f
                    val s = 0.96f + (beat * 0.24f)
                    scaleX = s
                    scaleY = s
                    alpha = 0.58f + (beat * 0.42f)
                }
        ) {
            val phase = colorPhaseState.value
            val c1 = sampleAngXDeltaruneColor(phase)
            val c2 = sampleAngXDeltaruneColor(phase + 1f)
            val c3 = sampleAngXDeltaruneColor(phase + 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c1.copy(alpha = 0.52f),
                        c2.copy(alpha = 0.30f),
                        c3.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension / 2f
                ),
                radius = size.minDimension / 2f,
                center = center
            )
        }

        // Central Deltarune Emblem with draw-phase 4-Color Sweep Gradient Border
        Box(
            modifier = Modifier
                .size(142.dp)
                .shadow(14.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF07050F)),
            contentAlignment = Alignment.Center
        ) {
            val pinnedIcon = rememberActivePinnedIcon()
            Image(
                painter = painterResource(id = pinnedIcon?.iconDrawableRes ?: R.drawable.logo_angx_deltarune),
                contentDescription = "Logo AngX Deltarune",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val phase = colorPhaseState.value
                val c1 = sampleAngXDeltaruneColor(phase)
                val c2 = sampleAngXDeltaruneColor(phase + 1f)
                val c3 = sampleAngXDeltaruneColor(phase + 2f)
                val c4 = sampleAngXDeltaruneColor(phase + 3f)
                val strokePx = 3.dp.toPx()
                val half = strokePx / 2f
                drawRoundRect(
                    brush = Brush.sweepGradient(colors = listOf(c1, c2, c3, c4, c1), center = center),
                    topLeft = androidx.compose.ui.geometry.Offset(half, half),
                    size = androidx.compose.ui.geometry.Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = strokePx)
                )
            }
        }
    }
}

@Composable
fun StandardThemeEmblem(
    theme: PlayerThemeOption,
    drumBeat: Float = 0f,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
    drumBeatProvider: (() -> Float)? = null
) {
    val haloBrush = remember(theme) {
        Brush.radialGradient(
            colors = listOf(
                theme.primaryColor.copy(alpha = 0.50f),
                theme.secondaryColor.copy(alpha = 0.24f),
                Color.Transparent
            )
        )
    }
    val borderBrush = remember(theme) {
        Brush.sweepGradient(
            colors = listOf(
                theme.primaryColor,
                theme.secondaryColor,
                theme.primaryColor
            )
        )
    }

    Box(
        modifier = modifier.size(155.dp),
        contentAlignment = Alignment.Center
    ) {
        MascotAuraHalo(155.dp, haloBrush, isPlaying, drumBeat, drumBeatProvider)

        Box(
            modifier = Modifier
                .size(142.dp)
                .shadow(14.dp, CircleShape)
                .clip(CircleShape)
                .border(width = 3.5.dp, brush = borderBrush, shape = CircleShape)
                .background(theme.surfaceColor),
            contentAlignment = Alignment.Center
        ) {
            val pinnedIcon = rememberActivePinnedIcon()
            Image(
                painter = painterResource(id = pinnedIcon?.iconDrawableRes ?: R.drawable.logo_nut_player_blue),
                contentDescription = "Logo Rio Player",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

/**
 * Real-time 20-band FFT Stacked LED Equalizer Visualizer rendered at the bottom of the Album Card for ALL themes.
 * Reads [visualizerSnapshotProvider] strictly inside the Canvas draw phase so 30fps visualizer updates
 * cause ZERO Compose recompositions.
 */
@Composable
fun BottomCardLedEqualizer(
    isPlaying: Boolean,
    theme: PlayerThemeOption,
    visualizerSnapshot: AudioVisualizerSnapshot = AudioVisualizerSnapshot.SILENT,
    modifier: Modifier = Modifier,
    visualizerSnapshotProvider: (() -> AudioVisualizerSnapshot)? = null
) {
    val segmentCount = 10
    val ledPalette = remember(theme) {
        Array(segmentCount) { s ->
            val fraction = s.toFloat() / (segmentCount - 1).coerceAtLeast(1)
            when (theme) {
                PlayerThemeOption.DEV_KRIS -> when {
                    fraction < 0.18f -> Color(0xFF0040D8)
                    fraction < 0.35f -> Color(0xFF1A75FF)
                    fraction < 0.52f -> Color(0xFF00A8FF)
                    fraction < 0.70f -> Color(0xFF00D4FF)
                    fraction < 0.88f -> Color(0xFF7CE8FF)
                    else -> Color(0xFFEAF7FF)
                }
                PlayerThemeOption.DEV_MICH -> when {
                    fraction < 0.18f -> Color(0xFF4A00E0)
                    fraction < 0.35f -> Color(0xFF7C4DFF)
                    fraction < 0.52f -> Color(0xFFAA00FF)
                    fraction < 0.70f -> Color(0xFFE040FB)
                    fraction < 0.88f -> Color(0xFFFF5CFF)
                    else -> Color(0xFFFFD54F)
                }
                PlayerThemeOption.DEV_TITO -> when {
                    fraction < 0.18f -> Color(0xFFC25E8A)
                    fraction < 0.35f -> Color(0xFFEC7FA9)
                    fraction < 0.52f -> Color(0xFFF48FB1)
                    fraction < 0.70f -> Color(0xFFFFA6C9)
                    fraction < 0.88f -> Color(0xFFFFD6E8)
                    else -> Color(0xFFFFF0F6)
                }
                PlayerThemeOption.DEV_JOEL -> when {
                    fraction < 0.18f -> Color(0xFF7A0C26)
                    fraction < 0.35f -> Color(0xFFA61436)
                    fraction < 0.52f -> Color(0xFFD81B48)
                    fraction < 0.70f -> Color(0xFFE5395B)
                    fraction < 0.88f -> Color(0xFFFF8FA3)
                    else -> Color(0xFFFFD6DE)
                }
                else -> when {
                    fraction < 0.18f -> Color(0xFF00E5FF)
                    fraction < 0.35f -> Color(0xFF2979FF)
                    fraction < 0.52f -> Color(0xFFD500F9)
                    fraction < 0.70f -> Color(0xFFFF1744)
                    fraction < 0.88f -> Color(0xFFFF9100)
                    else -> Color(0xFF00E676)
                }
            }
        }
    }
    val litAlpha = if (isPlaying) 0.90f else 0.55f
    val peakCapColor = remember(isPlaying) { Color.White.copy(alpha = if (isPlaying) 0.88f else 0.45f) }
    val litColors = remember(ledPalette, isPlaying) { Array(segmentCount) { s -> ledPalette[s].copy(alpha = litAlpha) } }
    val unlitTint = remember(theme) {
        when (theme) {
            PlayerThemeOption.DEV_KRIS -> Color(0xFF00C8FF).copy(alpha = 0.07f)
            PlayerThemeOption.DEV_MICH -> Color(0xFFE040FB).copy(alpha = 0.07f)
            PlayerThemeOption.DEV_TITO -> Color(0xFFFFA6C9).copy(alpha = 0.08f)
            PlayerThemeOption.DEV_JOEL -> Color(0xFFE5395B).copy(alpha = 0.08f)
            else -> Color.White.copy(alpha = 0.06f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
            .drawWithCache {
                val w = size.width
                val h = size.height
                val barCount = AudioVisualizerSnapshot.BAND_COUNT
                val marginX = w * 0.05f
                val usableW = w - (2f * marginX)
                val colWidth = usableW / barCount.toFloat()
                val blockW = colWidth * 0.68f
                val gapX = colWidth * 0.32f

                val segH = (h * 0.88f) / segmentCount.toFloat()
                val blockH = segH * 0.68f
                val gapY = segH * 0.32f
                val blockSize = androidx.compose.ui.geometry.Size(blockW, blockH)
                val peakSize = androidx.compose.ui.geometry.Size(blockW, blockH * 0.55f)

                val colXs = FloatArray(barCount) { col -> marginX + col * colWidth + (gapX / 2f) }
                val segYs = FloatArray(segmentCount) { s -> h - ((s + 1) * segH) + (gapY / 2f) }

                // Pre-build all 200 unlit LED cells into ONE static Path (1 drawPath vs 200 drawRoundRect!)
                val unlitGridPath = Path().apply {
                    for (col in 0 until barCount) {
                        val x = colXs[col]
                        for (s in 0 until segmentCount) {
                            val y = segYs[s]
                            addRect(androidx.compose.ui.geometry.Rect(x, y, x + blockW, y + blockH))
                        }
                    }
                }

                onDrawBehind {
                    drawPath(path = unlitGridPath, color = unlitTint)

                    val snap = visualizerSnapshotProvider?.invoke() ?: visualizerSnapshot
                    val bands = snap.bands
                    val peaks = snap.peaks

                    for (col in 0 until barCount) {
                        val level = if (col < bands.size) bands[col].coerceIn(0f, 1f) else 0f
                        val peakLevel = if (col < peaks.size) peaks[col].coerceIn(0f, 1f) else 0f

                        val activeCount = if (level > 0.015f) {
                            (level * segmentCount).roundToInt().coerceIn(1, segmentCount)
                        } else {
                            0
                        }
                        val peakSegIndex = if (peakLevel > 0.05f) {
                            ((peakLevel * segmentCount).roundToInt() - 1).coerceIn(0, segmentCount - 1)
                        } else {
                            -1
                        }
                        if (activeCount == 0 && peakSegIndex < 0) continue

                        val colX = colXs[col]
                        for (s in 0 until activeCount) {
                            drawRect(
                                color = litColors[s],
                                topLeft = androidx.compose.ui.geometry.Offset(colX, segYs[s]),
                                size = blockSize
                            )
                        }
                        if (peakSegIndex >= 0 && (peakSegIndex >= activeCount || activeCount >= 3)) {
                            drawRect(
                                color = peakCapColor,
                                topLeft = androidx.compose.ui.geometry.Offset(colX, segYs[peakSegIndex]),
                                size = peakSize
                            )
                        }
                    }
                }
            }
    )
}

/**
 * Custom media control button that handles single taps AND long-press hold-to-seek.
 * On long press: pauses music immediately, continuously seeks backward/forward by 1s every 110ms,
 * and resumes audio playback from the release point when released.
 */
@Composable
fun HoldToSeekIconButton(
    onClick: () -> Unit,
    onHoldSeekStep: ((Int) -> Unit)?,
    isPlaying: Boolean,
    onPlayPauseToggle: () -> Unit,
    isForward: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnHoldSeekStep by rememberUpdatedState(onHoldSeekStep)
    val currentIsPlaying by rememberUpdatedState(isPlaying)
    val currentOnPlayPauseToggle by rememberUpdatedState(onPlayPauseToggle)

    var isPressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (isPressed) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f) else Color.Transparent)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                coroutineScope {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            isPressed = true
                            var isLongPress = false
                            var wasPlayingBeforeHold = false

                            val seekJob = launch {
                                delay(280) // 280ms long-press threshold
                                isLongPress = true
                                wasPlayingBeforeHold = currentIsPlaying

                                // 1. Pause playback when long-press starts
                                if (wasPlayingBeforeHold) {
                                    currentOnPlayPauseToggle()
                                }

                                // 2. Continuously step 1s every 110ms while held
                                val step = if (isForward) 1 else -1
                                val stepAction = currentOnHoldSeekStep
                                while (isActive) {
                                    if (stepAction != null) {
                                        stepAction(step)
                                    } else {
                                        currentOnClick()
                                    }
                                    delay(110)
                                }
                            }

                            val up = waitForUpOrCancellation()
                            seekJob.cancel()
                            isPressed = false

                            if (isLongPress) {
                                // 3. Resume playback on release from where it was left
                                if (wasPlayingBeforeHold) {
                                    currentOnPlayPauseToggle()
                                }
                            } else {
                                // Short tap click
                                if (up != null) {
                                    currentOnClick()
                                }
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

enum class RepeatState {
    OFF, ALL, ONE, SEGMENT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPlayerScreen(
    modifier: Modifier = Modifier,
    songs: List<Song> = sampleSongs,
    currentSongIndex: Int = 0,
    isPlaying: Boolean = false,
    visualizerEngine: AudioVisualizerEngine? = null,
    currentPositionSeconds: Int = 0,
    positionSecondsFlow: StateFlow<Int>? = null,
    shuffleMode: ShuffleMode = ShuffleMode.OFF,
    repeatState: RepeatState = RepeatState.OFF,
    playbackSpeed: Float = 1.0f,
    seekStepSeconds: Int = 10,
    useFullControlsLayout: Boolean = true,
    segmentStartSeconds: Int = 0,
    segmentEndSeconds: Int = 30,
    currentTheme: PlayerThemeOption = PlayerThemeOption.KRIX_OTTER_BLUE,
    isCensored: Boolean = (shuffleMode == ShuffleMode.MYSTERY),
    isMysteryModeUnlocked: Boolean = true,
    favoriteSongIds: Set<String> = emptySet(),
    queueSourceLabel: String? = null,
    onResetQueueToLibrary: (() -> Unit)? = null,
    onBackClick: () -> Unit = {},
    onPlayPauseToggle: () -> Unit = {},
    onSeek: (Int) -> Unit = {},
    positionMsProvider: (() -> Long)? = null,
    onSeekMillis: ((Long) -> Unit)? = null,
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onSongSelect: (Int) -> Unit = {},
    onShuffleToggle: () -> Unit = {},
    onPlaybackSpeedChange: (Float) -> Unit = {},
    onFavoriteToggle: (Song, Boolean) -> Unit = { _, _ -> },
    onAddToPlaylistClick: (Song) -> Unit = {},
    onOpenEqualizerClick: () -> Unit = {},
    onRepeatToggle: () -> Unit = {},
    onSegmentLoopChange: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onMichDevVinylChanged: () -> Unit = {},
    onOpenRioShop: () -> Unit = {},
    onOpenCarModeClick: () -> Unit = {},
    onEditSongMetadataClick: (Song) -> Unit = {},
    onCutRingtoneClick: (Song) -> Unit = {}
) {
    val context = LocalContext.current
    val playerScope = rememberCoroutineScope()
    val stateStore = remember(context) { PlaybackStateStore(context) }
    var isPackagingSong by remember { mutableStateOf(false) }
    var showLockedVinylDialog by remember { mutableStateOf(false) }

    var selectedMichDevVinyl by remember {
        mutableStateOf(
            MichDevVinylStyle.entries.find { it.name == stateStore.getMichDevVinylStyle() }
                ?: MichDevVinylStyle.PARTY_STAR_BOARD
        )
    }
    var selectedKrisDevVinyl by remember {
        mutableStateOf(
            KrisDevVinylStyle.entries.find { it.name == stateStore.getKrisDevVinylStyle() }
                ?: KrisDevVinylStyle.CYBER_COBALT
        )
    }
    var selectedTitoDevVinyl by remember {
        mutableStateOf(
            TitoDevVinylStyle.entries.find { it.name == stateStore.getTitoDevVinylStyle() }
                ?: TitoDevVinylStyle.SAKURA_STARLIGHT
        )
    }
    var selectedJoelDevVinyl by remember {
        mutableStateOf(
            JoelDevVinylStyle.entries.find { it.name == stateStore.getJoelDevVinylStyle() }
                ?: JoelDevVinylStyle.GARNET_PASTURE
        )
    }
    var showVinylSelectorSheet by remember { mutableStateOf(false) }
    val isAdminSessionUnlocked by com.example.rio_player.admin.AdminSessionState.isUnlocked.collectAsState()
    val isTempAdminUnlocked = remember(context) { stateStore.isTempAdminThemesUnlocked() }
    val isAdminAllVinylsUnlocked = isAdminSessionUnlocked || isTempAdminUnlocked
    val playerAchievementsState by com.example.rio_player.data.RioAchievementsManager.state.collectAsState()
    LaunchedEffect(context) {
        com.example.rio_player.data.RioAchievementsManager.ensureLoaded(context)
        stateStore.isCobaltVinylEquipped()
    }
    val hasUnlockedCobaltVinyl = playerAchievementsState.claimedIds.contains(
        com.example.rio_player.data.RioAchievementId.ITS_A_ME_USERNAME.name
    )
    remember(context) {
        stateStore.isCobaltVinylEquipped()
        true
    }
    val isCobaltVinylEquipped by PlaybackStateStore.cobaltVinylEquippedFlow.collectAsState()
    val showVinylButton = isAdminAllVinylsUnlocked || hasUnlockedCobaltVinyl

    val currentSong = songs.getOrElse(currentSongIndex) {
        songs.firstOrNull() ?: sampleSongs.first()
    }

    // Smooth playback position isolated in State objects (NEVER read in root composition!) so
    // the 6,000-line MusicPlayerScreen does NOT recompose 30 times per second.
    val latestReportedSecondsState = remember { mutableIntStateOf(positionSecondsFlow?.value ?: currentPositionSeconds) }
    val latestDurationSeconds by rememberUpdatedState(currentSong.durationSeconds.coerceAtLeast(1))
    val scrubbingPositionState = remember(currentSong.id) { mutableStateOf<Float?>(null) }
    val smoothPlaybackSecState = remember(currentSong.id) {
        mutableFloatStateOf((positionSecondsFlow?.value ?: currentPositionSeconds).toFloat())
    }

    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canSmoothSync = perfState.canAnimateVinyl

    LaunchedEffect(currentSong.id, positionSecondsFlow, isPlaying, canSmoothSync) {
        if (positionSecondsFlow != null) {
            positionSecondsFlow.collect { sec ->
                latestReportedSecondsState.intValue = sec
                if (scrubbingPositionState.value == null) {
                    val maxSec = latestDurationSeconds.toFloat().coerceAtLeast(1f)
                    val reported = sec.toFloat().coerceIn(0f, maxSec)
                    if (!isPlaying || !canSmoothSync || kotlin.math.abs(smoothPlaybackSecState.floatValue - reported) > 1.35f) {
                        smoothPlaybackSecState.floatValue = reported
                    }
                }
            }
        }
    }

    LaunchedEffect(currentSong.id, currentPositionSeconds, positionSecondsFlow, isPlaying, canSmoothSync) {
        if (positionSecondsFlow == null) {
            latestReportedSecondsState.intValue = currentPositionSeconds
            if (scrubbingPositionState.value == null) {
                val maxSec = currentSong.durationSeconds.toFloat().coerceAtLeast(1f)
                val reported = currentPositionSeconds.toFloat().coerceIn(0f, maxSec)
                if (!isPlaying || !canSmoothSync || kotlin.math.abs(smoothPlaybackSecState.floatValue - reported) > 1.35f) {
                    smoothPlaybackSecState.floatValue = reported
                }
            }
        }
    }

    // Sleep between frames via delay(stepMs) instead of waking on every 120Hz VSync
    LaunchedEffect(currentSong.id, isPlaying, playbackSpeed, canSmoothSync, isScreenActive, perfState.preferredAnimationStepMs) {
        if (isPlaying && canSmoothSync && isScreenActive) {
            val stepMs = perfState.preferredAnimationStepMs
            var lastFrameNanos = withFrameNanos { it }
            while (true) {
                delay(stepMs)
                val nowNanos = withFrameNanos { it }
                val elapsedNanos = nowNanos - lastFrameNanos
                val dtSec = (elapsedNanos / 1_000_000_000f).coerceIn(0f, 0.12f)
                lastFrameNanos = nowNanos
                if (scrubbingPositionState.value == null) {
                    val maxSec = latestDurationSeconds.toFloat().coerceAtLeast(1f)
                    val next = (smoothPlaybackSecState.floatValue + dtSec * playbackSpeed).coerceIn(0f, maxSec)
                    val reported = latestReportedSecondsState.intValue.toFloat().coerceIn(0f, maxSec)
                    val drift = reported - next
                    smoothPlaybackSecState.floatValue = when {
                        kotlin.math.abs(drift) > 1.45f -> reported
                        drift > 0.25f -> (next + drift * 0.08f).coerceIn(0f, maxSec)
                        drift < -0.95f -> (next + drift * 0.08f).coerceIn(0f, maxSec)
                        else -> next
                    }
                }
            }
        }
    }

    // Lambda providers: smooth 30Hz for graphicsLayer vinyl rotation, 1Hz (+ live finger scrub) for Material3 Slider!
    val syncedPositionProvider: () -> Float = {
        (scrubbingPositionState.value ?: smoothPlaybackSecState.floatValue)
            .coerceIn(0f, latestDurationSeconds.toFloat().coerceAtLeast(1f))
    }
    val sliderPositionProvider: () -> Float = {
        (scrubbingPositionState.value ?: latestReportedSecondsState.intValue.toFloat())
            .coerceIn(0f, latestDurationSeconds.toFloat().coerceAtLeast(1f))
    }
    val isScrubbingProvider: () -> Boolean = { scrubbingPositionState.value != null }

    var isFavorite by remember(currentSong.id, favoriteSongIds) {
        mutableStateOf(favoriteSongIds.contains(currentSong.id))
    }
    var showPlaylistSheet by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showSegmentLoopSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var shuffleFeedbackBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(shuffleFeedbackBanner) {
        if (shuffleFeedbackBanner != null) {
            delay(1800)
            shuffleFeedbackBanner = null
        }
    }

    val backgroundBrush = remember(currentTheme) {
        val base = currentTheme.surfaceColor.copy(alpha = 1f)
        Brush.verticalGradient(
            colors = listOf(
                androidx.compose.ui.graphics.lerp(base, currentTheme.primaryColor, 0.22f),
                androidx.compose.ui.graphics.lerp(base, currentTheme.secondaryColor, 0.10f),
                base
            )
        )
    }

    val isChristmasActive = remember(context) {
        stateStore.isChristmasMasterEnabled() &&
            (SeasonalEventsManager.isChristmasSeasonActiveByCalendar() || stateStore.isTempAdminThemesUnlocked())
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = currentTheme.surfaceColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
        ) {
            // Texture Background Overlay for Special/Retro Themes
            SpecialThemeBackgroundOverlay(theme = currentTheme)

            val config = LocalConfiguration.current
            val isCompactHeight = config.screenHeightDp < 700
            val horizontalPad = if (config.screenWidthDp < 360) 14.dp else 20.dp
            val verticalPad = if (isCompactHeight) 10.dp else 16.dp
            val maxArtSize = (minOf(config.screenWidthDp * 0.78f, config.screenHeightDp * 0.36f)).coerceIn(200f, 320f).dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = horizontalPad, vertical = verticalPad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Top Navigation Bar
                    PlayerTopBar(
                        albumName = if (isCensored) "??? • MISTERIO" else currentSong.album,
                        theme = currentTheme,
                        onCollapseClick = onBackClick,
                        onMoreClick = { showOptionsMenu = true }
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Header Status Strip (Audio Output Device Selector, Real Battery %, Clock)
                    HeaderStatusStrip(theme = currentTheme)
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 12.dp))

                // Album Art display transformed according to the active theme (N64 / GameBoy / Cassette / Standard)
                AlbumArtCard(
                    song = currentSong,
                    isPlaying = isPlaying,
                    visualizerEngine = visualizerEngine,
                    playbackSpeed = playbackSpeed,
                    theme = currentTheme,
                    isCensored = isCensored,
                    michDevVinylStyle = selectedMichDevVinyl,
                    krisDevVinylStyle = selectedKrisDevVinyl,
                    titoDevVinylStyle = selectedTitoDevVinyl,
                    joelDevVinylStyle = selectedJoelDevVinyl,
                    useRewardCobaltVinyl = !isAdminAllVinylsUnlocked && hasUnlockedCobaltVinyl && isCobaltVinylEquipped,
                    isAdminVinylsUnlocked = isAdminAllVinylsUnlocked,
                    syncedPositionSeconds = 0f,
                    isScrubbing = false,
                    syncedPositionProvider = syncedPositionProvider,
                    isScrubbingProvider = isScrubbingProvider,
                    modifier = Modifier.widthIn(max = maxArtSize)
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 16.dp))

                // Track Title, Artist, & Secondary Controls Row
                TrackInfoRow(
                    song = currentSong,
                    isFavorite = isFavorite,
                    shuffleMode = shuffleMode,
                    repeatState = repeatState,
                    theme = currentTheme,
                    isCensored = isCensored,
                    useFullControlsLayout = useFullControlsLayout,
                    onFavoriteToggle = {
                        val newFav = !isFavorite
                        isFavorite = newFav
                        onFavoriteToggle(currentSong, newFav)
                    },
                    onShuffleToggle = {
                        val upcomingMode = shuffleMode.next(includeMystery = isMysteryModeUnlocked)
                        shuffleFeedbackBanner = when (upcomingMode) {
                            ShuffleMode.OFF -> "Orden normal activado"
                            ShuffleMode.SHUFFLE -> "🔀 Modo Aleatorio activado"
                            ShuffleMode.MYSTERY -> "❓ Modo Misterio activado"
                        }
                        onShuffleToggle()
                    },
                    onRepeatToggle = onRepeatToggle,
                    onAddToPlaylistClick = { onAddToPlaylistClick(currentSong) },
                    onOpenLyricsClick = { showLyricsSheet = true },
                    onOpenEqualizerClick = onOpenEqualizerClick,
                    showVinylButton = showVinylButton,
                    onOpenVinylSelectorClick = { showVinylSelectorSheet = true }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Progress Slider & Timestamps (1Hz in playback, live during finger scrub -> eliminates 30Hz Slider recompositions!)
                PlayerProgressSlider(
                    currentSeconds = 0,
                    displayPositionSeconds = 0f,
                    syncedPositionProvider = sliderPositionProvider,
                    totalSeconds = currentSong.durationSeconds,
                    song = currentSong,
                    theme = currentTheme,
                    repeatState = repeatState,
                    segmentStartSeconds = segmentStartSeconds,
                    segmentEndSeconds = segmentEndSeconds,
                    onScrubChange = { rawSec ->
                        scrubbingPositionState.value = rawSec
                    },
                    onScrubFinished = {
                        val finalSec = scrubbingPositionState.value ?: syncedPositionProvider()
                        smoothPlaybackSecState.floatValue = finalSec
                        scrubbingPositionState.value = null
                        onSeek(finalSec.roundToInt())
                    },
                    onSeek = { targetSec ->
                        smoothPlaybackSecState.floatValue = targetSec.toFloat()
                        onSeek(targetSec)
                    },
                    onOpenSegmentSheet = { showSegmentLoopSheet = true }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Main Playback Controls:
                // Full Mode: ⏮ ⏪ (▶) ⏩ ⏭ (symmetric 5-button transport)
                // Classic Mode: 🔀 ⏮ (▶) ⏭ 🔁 (with 🎛️ in TrackInfoRow)
                PlayerControlsRow(
                    isPlaying = isPlaying,
                    seekStepSeconds = seekStepSeconds,
                    useFullControlsLayout = useFullControlsLayout,
                    shuffleMode = shuffleMode,
                    repeatState = repeatState,
                    theme = currentTheme,
                    onPlayPauseToggle = onPlayPauseToggle,
                    onPreviousClick = onPreviousClick,
                    onNextClick = onNextClick,
                    onRewindClick = {
                        val target = (syncedPositionProvider().roundToInt() - seekStepSeconds).coerceAtLeast(0)
                        smoothPlaybackSecState.floatValue = target.toFloat()
                        onSeek(target)
                    },
                    onForwardClick = {
                        val target = (syncedPositionProvider().roundToInt() + seekStepSeconds).coerceAtMost(currentSong.durationSeconds)
                        smoothPlaybackSecState.floatValue = target.toFloat()
                        onSeek(target)
                    },
                    onHoldSeekStep = { step ->
                        val currentPos = syncedPositionProvider().roundToInt()
                        val target = (currentPos + step).coerceIn(0, currentSong.durationSeconds)
                        smoothPlaybackSecState.floatValue = target.toFloat()
                        onSeek(target)
                    },
                    onShuffleToggle = {
                        val upcomingMode = shuffleMode.next(includeMystery = isMysteryModeUnlocked)
                        shuffleFeedbackBanner = when (upcomingMode) {
                            ShuffleMode.OFF -> "Orden normal activado"
                            ShuffleMode.SHUFFLE -> "🔀 Modo Aleatorio activado"
                            ShuffleMode.MYSTERY -> "❓ Modo Misterio activado"
                        }
                        onShuffleToggle()
                    },
                    onRepeatToggle = onRepeatToggle
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Single Flagship Playlist Queue Opener Button (theme-adaptive across all themes)
                val isGameBoyPlayer = (currentTheme == PlayerThemeOption.GAME_BOY_8BIT)
                val isMonoPlayer = (currentTheme == PlayerThemeOption.MICHX_MONOCHROME)
                val isPixelPlayer = (isGameBoyPlayer || currentTheme == PlayerThemeOption.ANGX_DELTARUNE)
                val isRetroPlayer = (currentTheme == PlayerThemeOption.NINTENDO_64 || currentTheme == PlayerThemeOption.CASSETTE_VINTAGE)
                val queueButtonShape = remember(currentTheme) {
                    when {
                        isPixelPlayer -> RoundedCornerShape(8.dp)
                        isRetroPlayer -> RoundedCornerShape(14.dp)
                        else -> RoundedCornerShape(24.dp)
                    }
                }
                val queueIconBadgeShape = remember(isPixelPlayer) {
                    if (isPixelPlayer) RoundedCornerShape(5.dp) else CircleShape
                }
                val queueBorderBrush = remember(currentTheme) {
                    when {
                        isGameBoyPlayer -> Brush.horizontalGradient(listOf(Color(0xFF0F380F), Color(0xFF0F380F)))
                        isMonoPlayer -> Brush.horizontalGradient(
                            listOf(Color.White.copy(alpha = 0.72f), Color(0xFF707070), Color.White.copy(alpha = 0.72f))
                        )
                        currentTheme == PlayerThemeOption.ANGX_DELTARUNE -> Brush.horizontalGradient(
                            listOf(Color(0xFF29B6F6), Color(0xFFFFD600), Color(0xFFFF4DA6), Color(0xFF00E676))
                        )
                        currentTheme == PlayerThemeOption.NINTENDO_64 -> Brush.horizontalGradient(
                            listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF4CAF50), Color(0xFF1E88E5))
                        )
                        currentTheme == PlayerThemeOption.DEV_KRIS -> Brush.horizontalGradient(
                            listOf(Color(0xFF0040D8), Color(0xFF1A75FF), Color(0xFF00F0FF), Color(0xFF7CE8FF), Color(0xFF1A75FF))
                        )
                        currentTheme == PlayerThemeOption.DEV_MICH -> Brush.horizontalGradient(
                            listOf(Color(0xFF4A00E0), Color(0xFF7C4DFF), Color(0xFFFF5CFF), Color(0xFFE040FB), Color(0xFF7C4DFF))
                        )
                        currentTheme == PlayerThemeOption.DEV_TITO -> Brush.horizontalGradient(
                            listOf(Color(0xFFC25E8A), Color(0xFFF48FB1), Color(0xFFFFD6E8), Color(0xFFFFA6C9), Color(0xFFF48FB1))
                        )
                        currentTheme == PlayerThemeOption.DEV_JOEL -> Brush.horizontalGradient(
                            listOf(Color(0xFF7A0C26), Color(0xFFB8173D), Color(0xFFFF8FA3), Color(0xFFE5395B), Color(0xFFB8173D))
                        )
                        else -> Brush.horizontalGradient(
                            listOf(
                                currentTheme.primaryColor.copy(alpha = 0.68f),
                                currentTheme.secondaryColor.copy(alpha = 0.36f),
                                currentTheme.primaryColor.copy(alpha = 0.68f)
                            )
                        )
                    }
                }
                val queueBgBrush = remember(currentTheme) {
                    when {
                        isGameBoyPlayer -> Brush.verticalGradient(listOf(Color(0xFF9BBC0F), Color(0xFF8BAC0F)))
                        isMonoPlayer -> Brush.verticalGradient(listOf(Color(0xFF1E1E1E), Color(0xFF101010)))
                        else -> Brush.verticalGradient(
                            listOf(
                                currentTheme.cardContainerColor.copy(alpha = 0.94f),
                                currentTheme.surfaceColor.copy(alpha = 0.94f)
                            )
                        )
                    }
                }

                Surface(
                    shape = queueButtonShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (isPixelPlayer) 1.75.dp else 1.25.dp,
                        brush = queueBorderBrush
                    ),
                    modifier = Modifier
                        .shadow(
                            elevation = if (isPixelPlayer) 3.dp else 10.dp,
                            shape = queueButtonShape,
                            ambientColor = currentTheme.primaryColor.copy(alpha = 0.45f),
                            spotColor = currentTheme.primaryColor.copy(alpha = 0.5f)
                        )
                        .clip(queueButtonShape)
                        .clickable { showPlaylistSheet = true }
                ) {
                    Row(
                        modifier = Modifier
                            .background(queueBgBrush)
                            .padding(start = 8.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(queueIconBadgeShape)
                                .background(
                                    when {
                                        isGameBoyPlayer -> Color(0xFF0F380F)
                                        isMonoPlayer -> Color.White.copy(alpha = 0.16f)
                                        else -> currentTheme.primaryColor.copy(alpha = 0.22f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                contentDescription = "Ver lista de reproducción",
                                tint = if (isGameBoyPlayer) Color(0xFF9BBC0F) else currentTheme.primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = if (isChristmasActive) "Lista de reproducción 🎄" else "Lista de reproducción",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = currentTheme.getCustomization().fontFamily,
                                letterSpacing = 0.2.sp
                            ),
                            color = currentTheme.textColorPrimary
                        )

                        Surface(
                            shape = if (isPixelPlayer) RoundedCornerShape(4.dp) else RoundedCornerShape(50),
                            color = when {
                                isGameBoyPlayer -> Color(0xFF0F380F)
                                isMonoPlayer -> Color.White.copy(alpha = 0.14f)
                                else -> currentTheme.primaryColor.copy(alpha = 0.2f)
                            }
                        ) {
                            Text(
                                text = "${songs.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = currentTheme.getCustomization().fontFamily
                                ),
                                color = if (isGameBoyPlayer) Color(0xFF9BBC0F) else currentTheme.primaryColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = null,
                            tint = currentTheme.textColorSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Brief Mode Toggle Banner Overlay
            AnimatedVisibility(
                visible = shuffleFeedbackBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp, start = 20.dp, end = 20.dp)
            ) {
                Surface(
                    color = currentTheme.cardContainerColor.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.7f)),
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = shuffleFeedbackBanner ?: "",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = currentTheme.getCustomization().fontFamily
                        ),
                        color = currentTheme.textColorPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // Modal Bottom Sheet for Options Menu
            if (showOptionsMenu) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showOptionsMenu = false },
                    sheetState = sheetState,
                    containerColor = currentTheme.cardContainerColor
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = if (isCensored) {
                                if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) "Canción Sorpresa" else "🎵 Canción Sorpresa"
                            } else currentSong.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = currentTheme.getCustomization().fontFamily
                            ),
                            color = currentTheme.textColorPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isCensored) "??? • MISTERIO" else "${currentSong.artist} • ${currentSong.album}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                            color = currentTheme.textColorSecondary
                        )

                        HorizontalDivider(color = currentTheme.primaryColor.copy(alpha = 0.3f))

                        // Option 1: Add to Playlist
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showOptionsMenu = false
                                    onAddToPlaylistClick(currentSong)
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "Añadir a playlist",
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                color = currentTheme.textColorPrimary
                            )
                        }

                        // Option 2: Song Info
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showOptionsMenu = false
                                    showInfoDialog = true
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "Información del archivo",
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                color = currentTheme.textColorPrimary
                            )
                        }

                        // Option 3: Audio Quality & Equalizer
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showOptionsMenu = false
                                    onOpenEqualizerClick()
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = "Ajustar Ecualizador & Calidad",
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                color = currentTheme.textColorPrimary
                            )
                        }

                        // Option 4: Share exclusive .riosong package containing the real audio file
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isPackagingSong) {
                                    showOptionsMenu = false
                                    isPackagingSong = true
                                    shuffleFeedbackBanner = "Empaquetando canción (.riosong)..."
                                    val targetSong = currentSong
                                    playerScope.launch {
                                        val senderName = UserProfileManager(context).getUserName()
                                        val (pkgFile, errorMsg) = withContext(Dispatchers.IO) {
                                            SongPackageIO.createSongPackageFile(
                                                context = context,
                                                song = targetSong,
                                                sharedBy = senderName
                                            )
                                        }
                                        isPackagingSong = false
                                        if (pkgFile != null) {
                                            val shareResult = SongPackageIO.launchShareChooserForPackage(
                                                context = context,
                                                packageFile = pkgFile,
                                                songTitle = targetSong.title
                                            )
                                            if (!shareResult.success) {
                                                shuffleFeedbackBanner = shareResult.errorMessage ?: "No se pudo compartir"
                                            } else {
                                                shuffleFeedbackBanner = null
                                            }
                                        } else {
                                            shuffleFeedbackBanner = errorMsg ?: "No se pudo empaquetar esta canción"
                                        }
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "Compartir canción",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                    color = currentTheme.textColorPrimary
                                )
                            }
                        }

                        // Option 5: Segment Loop (A-B)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showOptionsMenu = false
                                    showSegmentLoopSheet = true
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.RepeatOn,
                                contentDescription = null,
                                tint = if (repeatState == RepeatState.SEGMENT) currentTheme.primaryColor else currentTheme.textColorSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bucle de Sección (A-B)",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                    color = currentTheme.textColorPrimary
                                )
                                Text(
                                    text = if (repeatState == RepeatState.SEGMENT)
                                        "Activo (${currentSong.formatTime(segmentStartSeconds)} - ${currentSong.formatTime(segmentEndSeconds)})"
                                    else
                                        "Repetir un fragmento en bucle",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                    color = if (repeatState == RepeatState.SEGMENT) currentTheme.primaryColor else currentTheme.textColorSecondary
                                )
                            }
                        }

                        // Option 6: Playback Speed (0.5x - 10x)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showOptionsMenu = false
                                    showSpeedSheet = true
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                tint = if (playbackSpeed != 1.0f) currentTheme.primaryColor else currentTheme.textColorSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Velocidad de Reproducción",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                    color = currentTheme.textColorPrimary
                                )
                                Text(
                                    text = if (playbackSpeed != 1.0f)
                                        "Activa (${formatPlaybackSpeed(playbackSpeed)}) • Guardada"
                                    else
                                        "Normal (1.0x) • Ajustar de 0.5x a 10x",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                    color = if (playbackSpeed != 1.0f) currentTheme.primaryColor else currentTheme.textColorSecondary
                                )
                            }
                        }

                        // Option 7: Real-Time Synchronized Lyrics & Custom LRC Creator
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showOptionsMenu = false
                                    showLyricsSheet = true
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lyrics,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Letra Sincronizada / Crear LRC",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                    color = currentTheme.textColorPrimary
                                )
                                Text(
                                    text = "Karaoke en tiempo real o crea tu propia letra",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                    color = currentTheme.textColorSecondary
                                )
                            }
                        }

                        // Option 8: Car / Driving Mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showOptionsMenu = false
                                    onOpenCarModeClick()
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Modo Auto / Conducción",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                    color = currentTheme.textColorPrimary
                                )
                                Text(
                                    text = "Controles gigantes y gestos para el coche",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                    color = currentTheme.textColorSecondary
                                )
                            }
                        }

                        // Option 9: Edit Metadata & Custom Cover
                        if (!currentSong.isOnline) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showOptionsMenu = false
                                        onEditSongMetadataClick(currentSong)
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = currentTheme.primaryColor,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Editar Metadatos y Portada",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                        color = currentTheme.textColorPrimary
                                    )
                                    Text(
                                        text = "Cambiar título, artista, álbum o carátula",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                        color = currentTheme.textColorSecondary
                                    )
                                }
                            }

                            // Option 10: Ringtone Cutter
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showOptionsMenu = false
                                        onCutRingtoneClick(currentSong)
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCut,
                                    contentDescription = null,
                                    tint = currentTheme.primaryColor,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Cortador de Tonos",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                        color = currentTheme.textColorPrimary
                                    )
                                    Text(
                                        text = "Recorta un fragmento y guárdalo como tono",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = currentTheme.getCustomization().fontFamily),
                                        color = currentTheme.textColorSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Real-Time Synchronized Lyrics & Custom LRC Creator Sheet
            if (showLyricsSheet) {
                SynchronizedLyricsSheet(
                    song = currentSong,
                    isPlaying = isPlaying,
                    theme = currentTheme,
                    positionMsProvider = {
                        positionMsProvider?.invoke() ?: (syncedPositionProvider() * 1000f).toLong()
                    },
                    onSeekMillis = { targetMs ->
                        smoothPlaybackSecState.floatValue = targetMs / 1000f
                        if (onSeekMillis != null) {
                            onSeekMillis(targetMs)
                        } else {
                            onSeek((targetMs / 1000L).toInt())
                        }
                    },
                    onPlayPauseToggle = onPlayPauseToggle,
                    onDismiss = { showLyricsSheet = false }
                )
            }

            // Playback Speed Bottom Sheet (0.5x to 10x)
            if (showSpeedSheet) {
                PlaybackSpeedBottomSheet(
                    currentSpeed = playbackSpeed,
                    theme = currentTheme,
                    onSpeedChange = onPlaybackSpeedChange,
                    onDismiss = { showSpeedSheet = false }
                )
            }

            // Segment Loop Config Bottom Sheet (isolated host so 1Hz position updates NEVER recompose MusicPlayerScreen!)
            if (showSegmentLoopSheet) {
                SegmentLoopSheetHost(
                    song = currentSong,
                    positionSecondsFlow = positionSecondsFlow,
                    fallbackPositionSeconds = currentPositionSeconds,
                    isSegmentActive = (repeatState == RepeatState.SEGMENT),
                    initialStartSeconds = segmentStartSeconds,
                    initialEndSeconds = segmentEndSeconds,
                    theme = currentTheme,
                    onDismiss = { showSegmentLoopSheet = false },
                    onSeek = onSeek,
                    onApplySegmentLoop = { enabled, start, end ->
                        onSegmentLoopChange(enabled, start, end)
                    }
                )
            }

            // Song Info Dialog
            if (showInfoDialog) {
                SongInfoDialog(
                    song = currentSong,
                    theme = currentTheme,
                    isCensored = isCensored,
                    onDismiss = { showInfoDialog = false }
                )
            }

            // Modal Bottom Sheet for Playlist
            if (showPlaylistSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showPlaylistSheet = false },
                    sheetState = sheetState,
                    containerColor = currentTheme.cardContainerColor
                ) {
                    PlaylistSheetContent(
                        songs = songs,
                        currentSongIndex = currentSongIndex,
                        isPlaying = isPlaying,
                        shuffleMode = shuffleMode,
                        isCensored = isCensored,
                        theme = currentTheme,
                        queueSourceLabel = queueSourceLabel,
                        onResetQueueToLibrary = onResetQueueToLibrary?.let { reset ->
                            {
                                reset()
                                showPlaylistSheet = false
                            }
                        },
                        onSongSelect = { index ->
                            onSongSelect(index)
                            showPlaylistSheet = false
                        }
                    )
                }
            }

            if (showVinylSelectorSheet) {
                if (isAdminAllVinylsUnlocked) {
                    CollectorVinylCrateSelectorSheet(
                        selectedMichStyle = selectedMichDevVinyl,
                        selectedKrisStyle = selectedKrisDevVinyl,
                        selectedTitoStyle = selectedTitoDevVinyl,
                        selectedJoelStyle = selectedJoelDevVinyl,
                        theme = currentTheme,
                        isAdminAllUnlocked = true,
                        onDismiss = { showVinylSelectorSheet = false },
                        onSelectMichStyle = { style ->
                            selectedMichDevVinyl = style
                            stateStore.saveMichDevVinylStyle(style.name)
                            onMichDevVinylChanged()
                            shuffleFeedbackBanner = "💿 Vinilo: ${style.displayName}"
                            showVinylSelectorSheet = false
                        },
                        onSelectKrisStyle = { style ->
                            selectedKrisDevVinyl = style
                            stateStore.saveKrisDevVinylStyle(style.name)
                            onMichDevVinylChanged()
                            shuffleFeedbackBanner = "💿 Vinilo Kris: ${style.displayName}"
                            showVinylSelectorSheet = false
                        },
                        onSelectTitoStyle = { style ->
                            selectedTitoDevVinyl = style
                            stateStore.saveTitoDevVinylStyle(style.name)
                            onMichDevVinylChanged()
                            shuffleFeedbackBanner = "🌸 Vinilo Tito: ${style.displayName}"
                            showVinylSelectorSheet = false
                        },
                        onSelectJoelStyle = { style ->
                            selectedJoelDevVinyl = style
                            stateStore.saveJoelDevVinylStyle(style.name)
                            onMichDevVinylChanged()
                            shuffleFeedbackBanner = "🐮 Vinilo Joel: ${style.displayName}"
                            showVinylSelectorSheet = false
                        },
                        onOpenRioShop = {
                            showVinylSelectorSheet = false
                            onOpenRioShop()
                        }
                    )
                } else if (hasUnlockedCobaltVinyl) {
                    SingleUnlockedCobaltVinylSheet(
                        isEquipped = isCobaltVinylEquipped,
                        theme = currentTheme,
                        onDismiss = { showVinylSelectorSheet = false },
                        onToggleEquip = { nextEquipped ->
                            stateStore.setCobaltVinylEquipped(nextEquipped)
                            shuffleFeedbackBanner = if (nextEquipped) {
                                "💿 Vinilo equipado: Cobalto Neón"
                            } else {
                                "🔄 Portada del tema restaurada"
                            }
                            showVinylSelectorSheet = false
                        }
                    )
                } else {
                    showVinylSelectorSheet = false
                }
            }
        }
    }
}

@Composable
private fun ThemeAdaptiveCobaltVinylEmblem(
    theme: PlayerThemeOption,
    discSize: androidx.compose.ui.unit.Dp = 176.dp,
    isPlaying: Boolean = false,
    drumBeatProvider: (() -> Float)? = null,
    rotationProvider: (() -> Float)? = null,
    modifier: Modifier = Modifier
) {
    val pinnedIcon = rememberActivePinnedIcon()
    val themeDefaultLogoRes: Int? = remember(theme) {
        when {
            theme == PlayerThemeOption.KRIX_OTTER_BLUE || theme == PlayerThemeOption.DEV_KRIS -> R.drawable.logo_nut_player_blue
            theme == PlayerThemeOption.KRIX_RIOLU -> R.drawable.logo_rio_player
            theme == PlayerThemeOption.KRIX_OTTER -> R.drawable.logo_nut_player
            theme == PlayerThemeOption.KRIX_FOX -> R.drawable.logo_fox_player
            theme == PlayerThemeOption.MICHX_NEON_PURPLE || theme == PlayerThemeOption.DEV_MICH -> R.drawable.logo_mich_player_purple
            theme == PlayerThemeOption.MICHX_MONOCHROME -> R.drawable.logo_mich_player_bw
            theme.themeCategory == "MICHX" -> R.drawable.logo_mich_player
            theme == PlayerThemeOption.TITOX_RED_PANDA -> R.drawable.logo_tito_player
            theme == PlayerThemeOption.DEV_TITO -> R.drawable.logo_tito_player_pink
            theme == PlayerThemeOption.DEV_JOEL -> R.drawable.logo_joel_player
            theme == PlayerThemeOption.ANGX_DELTARUNE || theme.themeCategory == "ANGX" -> R.drawable.logo_angx_deltarune
            else -> null
        }
    }
    val centerDrawableRes: Int? = pinnedIcon?.iconDrawableRes ?: themeDefaultLogoRes

    val haloSize = discSize + 14.dp
    val labelSize = discSize * 0.432f
    val primary = theme.primaryColor
    val secondary = theme.secondaryColor
    val rimColors = remember(theme) {
        val g = theme.gradientColors
        if (g.size >= 2) listOf(primary, secondary, g.first(), primary)
        else listOf(primary, secondary, primary)
    }

    Box(
        modifier = modifier.size(haloSize),
        contentAlignment = Alignment.Center
    ) {
        // Beat-reactive neon halo matching active theme
        Canvas(
            modifier = Modifier
                .size(haloSize)
                .graphicsLayer {
                    val beat = if (isPlaying) (drumBeatProvider?.invoke() ?: 0f).coerceIn(0f, 1f) else 0f
                    val s = 0.96f + beat * 0.18f
                    scaleX = s
                    scaleY = s
                }
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.50f),
                        secondary.copy(alpha = 0.28f),
                        Color.Transparent
                    )
                )
            )
        }

        // Spinning obsidian vinyl disc with themed neon rim & grooves
        Box(
            modifier = Modifier
                .size(discSize)
                .graphicsLayer {
                    rotationZ = rotationProvider?.invoke() ?: 0f
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Deep obsidian base
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF1A1E28), Color(0xFF0A0C12), Color(0xFF040508)),
                        center = center,
                        radius = r
                    ),
                    radius = r,
                    center = center
                )

                // Subtle specular sheen tinted with theme primary
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            primary.copy(alpha = 0.20f),
                            Color.Transparent,
                            secondary.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    radius = r * 0.96f,
                    center = center
                )

                // Fine vinyl micro-grooves
                val grooveCount = 7
                for (i in 1..grooveCount) {
                    val frac = 0.48f + (i.toFloat() / (grooveCount + 1)) * 0.46f
                    drawCircle(
                        color = if (i % 2 == 0) primary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                        radius = r * frac,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Glowing neon outer rim adapted to active theme
                drawCircle(
                    brush = Brush.sweepGradient(colors = rimColors, center = center),
                    radius = r - 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = 3.2.dp.toPx())
                )
            }

            // Center label with theme/pinned logo or themed music icon
            Box(
                modifier = Modifier
                    .size(labelSize)
                    .clip(CircleShape)
                    .background(theme.cardContainerColor)
                    .border(2.dp, primary.copy(alpha = 0.9f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (centerDrawableRes != null) {
                    Image(
                        painter = painterResource(id = centerDrawableRes),
                        contentDescription = theme.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Album,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(labelSize * 0.55f)
                    )
                }
                // Center spindle hole
                Box(
                    modifier = Modifier
                        .size((discSize * 0.06f).coerceAtLeast(4.dp))
                        .clip(CircleShape)
                        .background(Color(0xFF07090E))
                        .border(1.dp, primary.copy(alpha = 0.85f), CircleShape)
                )
            }
        }
    }
}

@Composable
private fun ThemeAdaptiveCobaltVinylCard(
    theme: PlayerThemeOption,
    isPlaying: Boolean,
    animatedScale: Float,
    visualizerSnapshotProvider: () -> AudioVisualizerSnapshot,
    emblemRotationProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    val borderColors = remember(theme) {
        val g = theme.gradientColors
        if (g.size >= 2) g + g.first()
        else listOf(theme.primaryColor, theme.secondaryColor, theme.primaryColor)
    }
    val cardBorderBrush = remember(theme) { Brush.sweepGradient(colors = borderColors) }
    val topStripeBrush = remember(theme) {
        Brush.horizontalGradient(
            if (theme.gradientColors.size >= 2) theme.gradientColors
            else listOf(theme.primaryColor, theme.secondaryColor)
        )
    }
    val backdropBrush = remember(theme) {
        Brush.radialGradient(
            colors = listOf(
                theme.primaryColor.copy(alpha = 0.24f),
                theme.cardContainerColor.copy(alpha = 0.94f),
                theme.surfaceColor
            )
        )
    }
    val beatProvider: () -> Float = { visualizerSnapshotProvider().drumBeat }

    Card(
        modifier = modifier
            .fillMaxWidth(0.85f)
            .aspectRatio(1f)
            .scale(animatedScale)
            .shadow(
                elevation = 16.dp,
                shape = customization.cardShape,
                ambientColor = theme.primaryColor.copy(alpha = 0.45f),
                spotColor = theme.secondaryColor.copy(alpha = 0.50f)
            ),
        shape = customization.cardShape,
        colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
        border = BorderStroke(2.2.dp, cardBorderBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropBrush)
        ) {
            BottomCardLedEqualizer(
                isPlaying = isPlaying,
                theme = theme,
                visualizerSnapshotProvider = visualizerSnapshotProvider,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .align(Alignment.BottomCenter)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(topStripeBrush)
                )

                Surface(
                    color = theme.primaryColor.copy(alpha = 0.20f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "COBALTO NEÓN • ${theme.badgeText ?: theme.title.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }

                ThemeAdaptiveCobaltVinylEmblem(
                    theme = theme,
                    discSize = 182.dp,
                    isPlaying = isPlaying,
                    drumBeatProvider = beatProvider,
                    rotationProvider = emblemRotationProvider
                )

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SingleUnlockedCobaltVinylSheet(
    isEquipped: Boolean,
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onToggleEquip: (Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customization = theme.getCustomization()
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canSpin = perfState.canAnimateVinyl && isScreenActive

    val previewSpinState: State<Float> = if (canSpin) {
        val infiniteSpin = rememberInfiniteTransition(label = "SingleCobaltSpin")
        infiniteSpin.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "SingleCobaltSpinDeg"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val previewSpinProvider: () -> Float = { previewSpinState.value }
    val cobaltStyle = KrisDevVinylStyle.CYBER_COBALT

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.cardContainerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.22f))
                        .border(1.dp, theme.primaryColor.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Album,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tu Vinilo 💿",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Se adapta a los colores de tu tema actual",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }

            Surface(
                onClick = { onToggleEquip(!isEquipped) },
                shape = RoundedCornerShape(16.dp),
                color = if (isEquipped) theme.primaryColor.copy(alpha = 0.22f) else theme.surfaceColor.copy(alpha = 0.7f),
                border = BorderStroke(
                    width = if (isEquipped) 1.6.dp else 1.dp,
                    color = if (isEquipped) theme.primaryColor else theme.primaryColor.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(58.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ThemeAdaptiveCobaltVinylEmblem(
                            theme = theme,
                            discSize = 54.dp,
                            rotationProvider = previewSpinProvider
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = theme.primaryColor.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = cobaltStyle.badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = cobaltStyle.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                        Text(
                            text = "Vinilo obsidiana • Aro neón adaptable al tema",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isEquipped) Color(0xFF2E7D32) else theme.primaryColor
                    ) {
                        Text(
                            text = if (isEquipped) "Activo ✅" else "Equipar",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectorVinylCrateSelectorSheet(
    selectedMichStyle: MichDevVinylStyle,
    selectedKrisStyle: KrisDevVinylStyle,
    selectedTitoStyle: TitoDevVinylStyle,
    selectedJoelStyle: JoelDevVinylStyle,
    theme: PlayerThemeOption,
    isAdminAllUnlocked: Boolean = false,
    onDismiss: () -> Unit,
    onSelectMichStyle: (MichDevVinylStyle) -> Unit,
    onSelectKrisStyle: (KrisDevVinylStyle) -> Unit,
    onSelectTitoStyle: (TitoDevVinylStyle) -> Unit,
    onSelectJoelStyle: (JoelDevVinylStyle) -> Unit,
    onOpenRioShop: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customization = theme.getCustomization()
    var selectedCollection by remember {
        mutableIntStateOf(
            when (theme) {
                PlayerThemeOption.DEV_KRIS -> 1
                PlayerThemeOption.DEV_TITO -> 2
                PlayerThemeOption.DEV_JOEL -> 3
                else -> 0
            }
        )
    }
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canSpin = perfState.canAnimateVinyl && isScreenActive

    val previewSpinState: State<Float> = if (canSpin) {
        val infiniteSpin = rememberInfiniteTransition(label = "VinylCrateSpin")
        infiniteSpin.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "VinylCrateSpinDeg"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val previewSpinProvider: () -> Float = { previewSpinState.value }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.cardContainerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.22f))
                        .border(1.dp, theme.primaryColor.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Album,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Colección de Vinilos 💿",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Selecciona un estilo o desbloquéalo en Rio Shop 🛒",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }

            // Collection Filter Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { selectedCollection = 0 },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedCollection == 0) theme.primaryColor else theme.cardContainerColor,
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "MichX 💜",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (selectedCollection == 0) {
                                if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                            } else theme.textColorPrimary,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = { selectedCollection = 1 },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedCollection == 1) theme.primaryColor else theme.cardContainerColor,
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "KriX 🦦",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (selectedCollection == 1) {
                                if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                            } else theme.textColorPrimary,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = { selectedCollection = 2 },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedCollection == 2) theme.primaryColor else theme.cardContainerColor,
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Tito 🌸",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (selectedCollection == 2) {
                                if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                            } else theme.textColorPrimary,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = { selectedCollection = 3 },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedCollection == 3) theme.primaryColor else theme.cardContainerColor,
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Joel 🐮",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (selectedCollection == 3) {
                                if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                            } else theme.textColorPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(color = theme.primaryColor.copy(alpha = 0.22f))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedCollection == 0) {
                    items(MichDevVinylStyle.entries, key = { it.name }) { style ->
                        val isUnlocked = isAdminAllUnlocked || (theme == PlayerThemeOption.DEV_MICH)
                        val isSelected = isUnlocked && (style == selectedMichStyle)

                        Surface(
                            onClick = { onSelectMichStyle(style) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) theme.primaryColor.copy(alpha = 0.18f) else theme.surfaceColor.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (isSelected) theme.primaryColor else theme.primaryColor.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(52.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MichDevVinylEmblem(
                                        rotationDegrees = 0f,
                                        vinylStyle = style,
                                        discSize = 50.dp,
                                        rotationProvider = previewSpinProvider
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = theme.primaryColor.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = style.badgeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorPrimary
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                        color = theme.textColorSecondary,
                                        maxLines = 1
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Surface(
                                        color = Color.Black.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    isSelected -> Icons.Default.Check
                                                    isUnlocked -> Icons.Default.Album
                                                    else -> Icons.Default.Lock
                                                },
                                                contentDescription = null,
                                                tint = theme.primaryColor,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = when {
                                                    isSelected -> "Activo"
                                                    isUnlocked -> "Disponible"
                                                    else -> "Próximamente"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = theme.textColorPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedCollection == 1) {
                    items(KrisDevVinylStyle.entries, key = { it.name }) { style ->
                        val isUnlocked = isAdminAllUnlocked || (theme == PlayerThemeOption.DEV_KRIS)
                        val isSelected = isUnlocked && (style == selectedKrisStyle)

                        Surface(
                            onClick = { onSelectKrisStyle(style) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) theme.primaryColor.copy(alpha = 0.18f) else theme.surfaceColor.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (isSelected) theme.primaryColor else theme.primaryColor.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(52.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    KrisDevVinylEmblem(
                                        rotationDegrees = 0f,
                                        vinylStyle = style,
                                        discSize = 48.dp,
                                        rotationProvider = previewSpinProvider
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = theme.primaryColor.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = style.badgeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorPrimary
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                        color = theme.textColorSecondary,
                                        maxLines = 1
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Surface(
                                        color = Color.Black.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    isSelected -> Icons.Default.Check
                                                    isUnlocked -> Icons.Default.Album
                                                    else -> Icons.Default.Lock
                                                },
                                                contentDescription = null,
                                                tint = theme.primaryColor,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = when {
                                                    isSelected -> "Activo"
                                                    isUnlocked -> "Disponible"
                                                    else -> "Próximamente"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = theme.textColorPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedCollection == 2) {
                    items(TitoDevVinylStyle.entries, key = { it.name }) { style ->
                        val isUnlocked = isAdminAllUnlocked || (theme == PlayerThemeOption.DEV_TITO)
                        val isSelected = isUnlocked && (style == selectedTitoStyle)

                        Surface(
                            onClick = { onSelectTitoStyle(style) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) theme.primaryColor.copy(alpha = 0.18f) else theme.surfaceColor.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (isSelected) theme.primaryColor else theme.primaryColor.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(52.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    TitoDevVinylEmblem(
                                        vinylStyle = style,
                                        rotationDegrees = 0f,
                                        isPlaying = false,
                                        size = 48.dp,
                                        rotationDegreesProvider = previewSpinProvider
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = theme.primaryColor.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = style.badgeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorPrimary
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                        color = theme.textColorSecondary,
                                        maxLines = 1
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Surface(
                                        color = Color.Black.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    isSelected -> Icons.Default.Check
                                                    isUnlocked -> Icons.Default.Album
                                                    else -> Icons.Default.Lock
                                                },
                                                contentDescription = null,
                                                tint = theme.primaryColor,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = when {
                                                    isSelected -> "Activo"
                                                    isUnlocked -> "Disponible"
                                                    else -> "Próximamente"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = theme.textColorPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(JoelDevVinylStyle.entries, key = { it.name }) { style ->
                        val isUnlocked = isAdminAllUnlocked || (theme == PlayerThemeOption.DEV_JOEL)
                        val isSelected = isUnlocked && (style == selectedJoelStyle)

                        Surface(
                            onClick = { onSelectJoelStyle(style) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) theme.primaryColor.copy(alpha = 0.18f) else theme.surfaceColor.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (isSelected) theme.primaryColor else theme.primaryColor.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(52.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    JoelDevVinylEmblem(
                                        vinylStyle = style,
                                        rotationDegrees = 0f,
                                        isPlaying = false,
                                        size = 48.dp,
                                        rotationDegreesProvider = previewSpinProvider
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        color = theme.primaryColor.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = style.badgeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorPrimary
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                        color = theme.textColorSecondary,
                                        maxLines = 1
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Surface(
                                        color = Color.Black.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    isSelected -> Icons.Default.Check
                                                    isUnlocked -> Icons.Default.Album
                                                    else -> Icons.Default.Lock
                                                },
                                                contentDescription = null,
                                                tint = theme.primaryColor,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = when {
                                                    isSelected -> "Activo"
                                                    isUnlocked -> "Disponible"
                                                    else -> "Próximamente"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = theme.textColorPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Banner button at bottom to go directly to Rio Shop 🛒
            Button(
                onClick = onOpenRioShop,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.primaryColor,
                    contentColor = if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ShoppingCart,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ver Catálogo Completo en Rio Shop 🛒",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MichDevVinylSelectorSheet(
    selectedStyle: MichDevVinylStyle,
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onSelectStyle: (MichDevVinylStyle) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customization = theme.getCustomization()
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canSpin = perfState.canAnimateVinyl && isScreenActive

    val previewSpinState: State<Float> = if (canSpin) {
        val infiniteSpin = rememberInfiniteTransition(label = "VinylPickerSpin")
        infiniteSpin.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "VinylPickerSpinDeg"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val previewSpinProvider: () -> Float = { previewSpinState.value }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.cardContainerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.22f))
                        .border(1.dp, theme.primaryColor.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Album,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Colección de Vinilos • Mich",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Exclusivo del tema de desarrollador • Elige tu prensado",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }

            HorizontalDivider(color = theme.primaryColor.copy(alpha = 0.22f))

            // 2-column collector crate grid
            val rows = MichDevVinylStyle.entries.chunked(2)
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { style ->
                        val isSelected = style == selectedStyle
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectStyle(style) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                theme.primaryColor.copy(alpha = 0.18f)
                            } else {
                                theme.surfaceColor.copy(alpha = 0.72f)
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 1.8.dp else 1.dp,
                                color = if (isSelected) theme.primaryColor else theme.primaryColor.copy(alpha = 0.22f)
                            )
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MichDevVinylEmblem(
                                        rotationDegrees = 0f,
                                        vinylStyle = style,
                                        discSize = 76.dp,
                                        rotationProvider = if (isSelected) previewSpinProvider else null
                                    )
                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = if (isSelected) theme.primaryColor else theme.textColorPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(theme.primaryColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Activo",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun SongInfoDialog(
    song: Song,
    theme: PlayerThemeOption,
    isCensored: Boolean = false,
    onDismiss: () -> Unit
) {
    val customization = theme.getCustomization()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = theme.primaryColor)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Información del Archivo", color = theme.textColorPrimary, fontFamily = customization.fontFamily)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HorizontalDivider(color = theme.primaryColor.copy(alpha = 0.3f))

                InfoRow(label = "Título", value = if (isCensored) "🎵 Canción Sorpresa" else song.title, theme = theme)
                InfoRow(label = "Artista", value = if (isCensored) "??? • MISTERIO" else song.artist, theme = theme)
                InfoRow(label = "Álbum", value = if (isCensored) "??? • MISTERIO" else song.album, theme = theme)
                InfoRow(label = "Duración", value = if (isCensored) "??:??" else song.formatTime(song.durationSeconds), theme = theme)
                InfoRow(label = "Calidad de Audio", value = "320 kbps (Alta Fidelidad)", theme = theme)
                InfoRow(label = "Formato", value = "MPEG Audio Layer 3 (MP3)", theme = theme)
                InfoRow(label = "Ubicación / ID", value = if (isCensored) "Oculto en Modo Misterio" else song.id, theme = theme)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Cerrar", fontFamily = customization.fontFamily)
            }
        },
        containerColor = theme.cardContainerColor
    )
}

@Composable
fun InfoRow(label: String, value: String, theme: PlayerThemeOption) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontFamily = theme.getCustomization().fontFamily),
            color = theme.textColorSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = theme.getCustomization().fontFamily),
            color = theme.textColorPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PlayerTopBar(
    albumName: String,
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    onCollapseClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()
    val isChristmasActive = remember(context) {
        val store = PlaybackStateStore(context)
        store.isChristmasMasterEnabled() &&
            (SeasonalEventsManager.isChristmasSeasonActiveByCalendar() || store.isTempAdminThemesUnlocked())
    }

    val isKrisDev = (theme == PlayerThemeOption.DEV_KRIS)
    val isMichDev = (theme == PlayerThemeOption.DEV_MICH)
    val isTitoDev = (theme == PlayerThemeOption.DEV_TITO)
    val isJoelDev = (theme == PlayerThemeOption.DEV_JOEL)
    val isDevHud = isKrisDev || isMichDev || isTitoDev || isJoelDev
    val devBtnBg = when {
        isKrisDev -> Color(0xFF07152B).copy(alpha = 0.85f)
        isTitoDev -> Color(0xFF230E1C).copy(alpha = 0.88f)
        isJoelDev -> Color(0xFF240A10).copy(alpha = 0.88f)
        else -> Color(0xFF17072E).copy(alpha = 0.88f)
    }
    val devAccent = when {
        isKrisDev -> Color(0xFF00D4FF)
        isTitoDev -> Color(0xFFFFA6C9)
        isJoelDev -> Color(0xFFE5395B)
        else -> Color(0xFFE040FB)
    }
    val devIconTint = when {
        isKrisDev -> Color(0xFF00E5FF)
        isTitoDev -> Color(0xFFFFD6E8)
        isJoelDev -> Color(0xFFFF8FA3)
        else -> Color(0xFFFF80FF)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onCollapseClick,
            modifier = if (isDevHud) {
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(devBtnBg)
                    .border(1.dp, devAccent.copy(alpha = 0.58f), CircleShape)
            } else {
                Modifier
            }
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Minimizar",
                tint = if (isDevHud) devIconTint else theme.textColorPrimary,
                modifier = Modifier.size(if (isDevHud) 28.dp else 32.dp)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (isDevHud) {
                val pillLabel = when {
                    isKrisDev -> if (isChristmasActive) "⚡ KRIS • 🎄" else "⚡ KRIS • REPRODUCIENDO"
                    isTitoDev -> if (isChristmasActive) "★ TITO • 🎄" else "★ TITO • STAR LP"
                    isJoelDev -> if (isChristmasActive) "🐮 JOEL • 🎄" else "🐮 JOEL • GARNET LP"
                    else -> if (isChristmasActive) "★ MICH • 🎄" else "★ MICH • PARTY LP"
                }
                Surface(
                    color = devAccent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isMichDev -> Brush.horizontalGradient(listOf(Color(0xFF7C4DFF), Color(0xFFE040FB), Color(0xFFFFD54F)))
                            isTitoDev -> Brush.horizontalGradient(listOf(Color(0xFFF48FB1), Color(0xFFFFA6C9), Color(0xFFFFE5B4)))
                            isJoelDev -> Brush.horizontalGradient(listOf(Color(0xFFB8173D), Color(0xFFE5395B), Color(0xFFFFB3C1)))
                            else -> Brush.horizontalGradient(listOf(devAccent.copy(alpha = 0.58f), devAccent.copy(alpha = 0.58f)))
                        }
                    )
                ) {
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = when {
                            isKrisDev -> Color(0xFF80F0FF)
                            isTitoDev -> Color(0xFFFFE4F0)
                            isJoelDev -> Color(0xFFFFD6DE)
                            else -> Color(0xFFFFE082)
                        },
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            } else {
                Text(
                    text = if (isChristmasActive) "REPRODUCIENDO DE 🎄" else "REPRODUCIENDO DE",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary,
                    letterSpacing = 1.5.sp
                )
            }
            Text(
                text = albumName,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onMoreClick,
            modifier = if (isDevHud) {
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(devBtnBg)
                    .border(1.dp, devAccent.copy(alpha = 0.58f), CircleShape)
            } else {
                Modifier
            }
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Más opciones",
                tint = if (isDevHud) devIconTint else theme.textColorPrimary
            )
        }
    }
}

private val MICH_DEV_BOARD_DOTS = arrayOf(
    Color(0xFF29B6F6),
    Color(0xFFE040FB),
    Color(0xFFFFD54F),
    Color(0xFFFF4081),
    Color(0xFF7C4DFF)
)

@Composable
private fun MichDevCardTopShimmer(
    topStripeBrush: Brush,
    canAnimate: Boolean
) {
    val shimmerState: State<Float> = if (canAnimate) {
        val anim = rememberInfiniteTransition(label = "MichDevTopShimmer")
        anim.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "MichDevTopBarShimmer"
        )
    } else {
        remember { mutableFloatStateOf(-0.35f) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(topStripeBrush)
    ) {
        if (canAnimate) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val shimmerW = (size.width * 0.36f).coerceAtLeast(1f)
                        val cachedShimmer = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFFFF8E1).copy(alpha = 0.90f),
                                Color.Transparent
                            ),
                            startX = 0f,
                            endX = shimmerW
                        )
                        onDrawBehind {
                            val left = size.width * shimmerState.value - shimmerW * 0.5f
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
    }
}

@Composable
private fun SegmentLoopSheetHost(
    song: Song,
    positionSecondsFlow: StateFlow<Int>?,
    fallbackPositionSeconds: Int,
    isSegmentActive: Boolean,
    initialStartSeconds: Int,
    initialEndSeconds: Int,
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onSeek: (Int) -> Unit,
    onApplySegmentLoop: (Boolean, Int, Int) -> Unit
) {
    val liveSegmentPosition = if (positionSecondsFlow != null) {
        positionSecondsFlow.collectAsState().value
    } else {
        fallbackPositionSeconds
    }
    SegmentLoopBottomSheet(
        song = song,
        currentPositionSeconds = liveSegmentPosition,
        isSegmentActive = isSegmentActive,
        initialStartSeconds = initialStartSeconds,
        initialEndSeconds = initialEndSeconds,
        theme = theme,
        onDismiss = onDismiss,
        onSeek = onSeek,
        onApplySegmentLoop = onApplySegmentLoop
    )
}

@Composable
private fun MichDevCardLiveDot(
    isPlaying: Boolean,
    canAnimate: Boolean
) {
    val pulseState: State<Float> = if (canAnimate && isPlaying) {
        val anim = rememberInfiniteTransition(label = "MichDevLivePulse")
        anim.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "MichDevHudPulse"
        )
    } else {
        remember { mutableFloatStateOf(1.0f) }
    }

    Box(
        modifier = Modifier
            .size(6.dp)
            .graphicsLayer {
                alpha = if (isPlaying) pulseState.value else 1f
            }
            .clip(CircleShape)
            .background(if (isPlaying) Color(0xFFFFD54F) else Color(0xFF8C5AA8))
    )
}

@Composable
fun AlbumArtCard(
    song: Song,
    isPlaying: Boolean,
    visualizerEngine: AudioVisualizerEngine? = null,
    playbackSpeed: Float = 1.0f,
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    isCensored: Boolean = false,
    michDevVinylStyle: MichDevVinylStyle = MichDevVinylStyle.OBSIDIAN_NEON,
    krisDevVinylStyle: KrisDevVinylStyle = KrisDevVinylStyle.CYBER_COBALT,
    titoDevVinylStyle: TitoDevVinylStyle = TitoDevVinylStyle.SAKURA_STARLIGHT,
    joelDevVinylStyle: JoelDevVinylStyle = JoelDevVinylStyle.GARNET_PASTURE,
    useRewardCobaltVinyl: Boolean = false,
    isAdminVinylsUnlocked: Boolean = false,
    syncedPositionSeconds: Float = 0f,
    isScrubbing: Boolean = false,
    modifier: Modifier = Modifier,
    syncedPositionProvider: (() -> Float)? = null,
    isScrubbingProvider: (() -> Boolean)? = null
) {
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canAnimateVinyl = perfState.canAnimateVinyl && isScreenActive
    val canAnimateVisualizer = perfState.canAnimateVisualizer && isScreenActive

    val isScrubbingActive by remember(isScrubbingProvider, isScrubbing) {
        androidx.compose.runtime.derivedStateOf {
            isScrubbingProvider?.invoke() ?: isScrubbing
        }
    }

    val animatedScale by animateFloatAsState(
        targetValue = if (perfState.canAnimateGeneral && (isPlaying || isScrubbingActive)) 1.02f else 0.98f,
        animationSpec = tween(durationMillis = if (perfState.canAnimateGeneral) 320 else 0, easing = FastOutSlowInEasing),
        label = "AlbumArtScale"
    )

    // Bind rotation directly to song progress + live slider scrubbing via draw/layer provider (0 recompositions!)
    val degreesPerSecond = remember(song.durationSeconds) {
        maxOf(24f, 720f / song.durationSeconds.coerceAtLeast(1).toFloat())
    }
    val emblemRotationProvider: () -> Float = {
        if (canAnimateVinyl) (syncedPositionProvider?.invoke() ?: syncedPositionSeconds) * degreesPerSecond else 0f
    }
    val cassetteRotationProvider: () -> Float = {
        if (canAnimateVinyl) (syncedPositionProvider?.invoke() ?: syncedPositionSeconds) * (degreesPerSecond * 2.5f) else 0f
    }

    // Real-time zero-allocation audio spectrum & drum-beat sampler (sleeps between frames, read ONLY in Canvas/graphicsLayer)
    val visualizerSmoother = remember { AudioVisualizerEngine.DisplaySmoother() }
    val latestSnapRef = remember { arrayOf(AudioVisualizerSnapshot.SILENT) }
    val visualizerTickState = remember { mutableIntStateOf(0) }
    val latestPlaybackSpeed by rememberUpdatedState(playbackSpeed)

    LaunchedEffect(isPlaying, visualizerEngine, canAnimateVisualizer, perfState.preferredAnimationStepMs) {
        if (visualizerEngine == null || !canAnimateVisualizer) {
            visualizerSmoother.resetToSilent()
            latestSnapRef[0] = AudioVisualizerSnapshot.SILENT
            visualizerTickState.intValue++
            return@LaunchedEffect
        }
        val stepMs = perfState.preferredAnimationStepMs
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            delay(stepMs)
            val nowNanos = withFrameNanos { it }
            val dtSec = ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.08f)
            lastFrameNanos = nowNanos
            val next = visualizerSmoother.stepZeroAlloc(
                engine = visualizerEngine,
                isPlaying = isPlaying,
                playbackSpeed = latestPlaybackSpeed,
                dtSec = dtSec
            )
            latestSnapRef[0] = next
            visualizerTickState.intValue++
            if (!isPlaying && visualizerSmoother.isIdle()) {
                visualizerSmoother.resetToSilent()
                latestSnapRef[0] = AudioVisualizerSnapshot.SILENT
                visualizerTickState.intValue++
                break
            }
        }
    }

    val snapshotProvider: () -> AudioVisualizerSnapshot = {
        @Suppress("UNUSED_VARIABLE")
        val tick = visualizerTickState.intValue
        latestSnapRef[0]
    }
    val beatProvider: () -> Float = { snapshotProvider().drumBeat }

    // If the user explicitly assigned a custom cover image to this song, showcase it cleanly!
    if (!isCensored && !song.customCoverPath.isNullOrBlank()) {
        Card(
            modifier = modifier
                .fillMaxWidth(0.85f)
                .aspectRatio(1f)
                .scale(animatedScale)
                .shadow(elevation = 20.dp, shape = RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
            border = BorderStroke(2.dp, theme.primaryColor.copy(alpha = 0.78f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                CustomSongCoverImage(
                    coverPath = song.customCoverPath,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(76.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                            )
                        )
                )
                BottomCardLedEqualizer(
                    isPlaying = isPlaying,
                    theme = theme,
                    visualizerSnapshotProvider = snapshotProvider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .align(Alignment.BottomCenter)
                )
            }
        }
        return
    }

    if (useRewardCobaltVinyl) {
        ThemeAdaptiveCobaltVinylCard(
            theme = theme,
            isPlaying = isPlaying,
            animatedScale = animatedScale,
            visualizerSnapshotProvider = snapshotProvider,
            emblemRotationProvider = emblemRotationProvider,
            modifier = modifier
        )
        return
    }

    // Non-admin users on Dev themes do NOT get free collector vinyls; render clean themed cover card instead
    val isDevThemeBlockedVinyl = !isAdminVinylsUnlocked && (
        theme == PlayerThemeOption.DEV_KRIS ||
            theme == PlayerThemeOption.DEV_MICH ||
            theme == PlayerThemeOption.DEV_TITO ||
            theme == PlayerThemeOption.DEV_JOEL
        )
    if (isDevThemeBlockedVinyl) {
        val customization = theme.getCustomization()
        val pinnedIcon = rememberActivePinnedIcon()
        val devLogoRes = pinnedIcon?.iconDrawableRes ?: when (theme) {
            PlayerThemeOption.DEV_KRIS -> R.drawable.logo_nut_player_blue
            PlayerThemeOption.DEV_MICH -> R.drawable.logo_mich_player_purple
            PlayerThemeOption.DEV_TITO -> R.drawable.logo_tito_player_pink
            PlayerThemeOption.DEV_JOEL -> R.drawable.logo_joel_player
            else -> R.drawable.logo_nut_player_blue
        }
        Card(
            modifier = modifier
                .fillMaxWidth(0.85f)
                .aspectRatio(1f)
                .scale(animatedScale)
                .shadow(elevation = 16.dp, shape = customization.cardShape),
            shape = customization.cardShape,
            colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
            border = BorderStroke(
                width = 2.dp,
                brush = Brush.linearGradient(
                    if (theme.gradientColors.size >= 2) theme.gradientColors
                    else listOf(theme.primaryColor, theme.secondaryColor)
                )
            )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                BottomCardLedEqualizer(
                    isPlaying = isPlaying,
                    theme = theme,
                    visualizerSnapshotProvider = snapshotProvider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .align(Alignment.BottomCenter)
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = devLogoRes),
                        contentDescription = theme.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(148.dp)
                            .graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.10f
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .border(2.5.dp, theme.primaryColor, CircleShape)
                    )
                }
            }
        }
        return
    }

    when (theme) {
        PlayerThemeOption.CHRISTMAS_NOEL -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 20.dp, shape = RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0D211D)),
                border = BorderStroke(
                    width = 2.dp,
                    brush = remember {
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFC62828), Color(0xFFFFD54F), Color(0xFF2E7D32), Color(0xFFFFD54F))
                        )
                    }
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF1A3A32),
                                    Color(0xFF0D211D),
                                    Color(0xFF180A0D)
                                )
                            )
                        )
                ) {
                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = theme,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .align(Alignment.BottomCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(134.dp)
                                .graphicsLayer { rotationZ = emblemRotationProvider() },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val outerR = size.minDimension * 0.48f
                                // Festive golden & crimson double wreath ring
                                drawCircle(
                                    brush = Brush.sweepGradient(
                                        listOf(
                                            Color(0xFFFFD54F),
                                            Color(0xFFE53935),
                                            Color(0xFF4CAF50),
                                            Color(0xFFFFD54F)
                                        )
                                    ),
                                    radius = outerR,
                                    style = Stroke(width = 4.dp.toPx())
                                )
                                drawCircle(
                                    color = Color(0xFFFFD54F).copy(alpha = 0.25f),
                                    radius = outerR * 0.84f,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                                // 8 ornament dots around wreath
                                for (i in 0 until 8) {
                                    val angle = (i * 45.0) * Math.PI / 180.0
                                    val ox = cx + (outerR * kotlin.math.cos(angle)).toFloat()
                                    val oy = cy + (outerR * kotlin.math.sin(angle)).toFloat()
                                    drawCircle(
                                        color = if (i % 2 == 0) Color(0xFFFFD54F) else Color(0xFFFF5252),
                                        radius = 4.5.dp.toPx(),
                                        center = Offset(ox, oy)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0A1A17).copy(alpha = 0.92f))
                                    .border(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "🎄", fontSize = 44.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFC62828).copy(alpha = 0.3f),
                            border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "NOCHE NAVIDEÑA 2026 ✨",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp
                                ),
                                color = Color(0xFFFFD54F),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
        PlayerThemeOption.KRIX_FOX -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 20.dp, shape = RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF241206)),
                border = BorderStroke(
                    width = 2.dp,
                    brush = remember {
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFFF6F00), Color(0xFFFF3D00), Color(0xFFFFAB00))
                        )
                    }
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = theme,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .align(Alignment.BottomCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    remember {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFFF6F00), Color(0xFFFF3D00), Color(0xFFFFAB00), Color(0xFFFF6F00))
                                        )
                                    }
                                )
                        )

                        Text(
                            text = "KRIX FOX • 🦊 FOX SOUND SYSTEM",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFF6F00),
                            letterSpacing = 1.2.sp
                        )

                        FoxEmblem(
                            isPlaying = isPlaying,
                            drumBeatProvider = beatProvider,
                            modifier = Modifier.graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                                rotationZ = emblemRotationProvider()
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        PlayerThemeOption.ANGX_DELTARUNE -> {
            // AngX Deltarune RPG Battle-Box Album Card (draw-phase color cycling + static scanline cache = 0 recomps!)
            val canAnimateAngX = perfState.canAnimateGeneral && isScreenActive
            val cardPhaseState: State<Float> = if (canAnimateAngX) {
                val cardTransition = rememberInfiniteTransition(label = "AngXCardColors")
                cardTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 4f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(9000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "AngXCardPhase"
                )
            } else {
                remember { mutableFloatStateOf(0f) }
            }

            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 20.dp, shape = RoundedCornerShape(6.dp)),
                shape = RoundedCornerShape(6.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF07050F)),
                border = BorderStroke(width = 3.dp, color = Color.White)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                        .background(Color(0xFF120B24))
                        .retroScanlines(enabled = true, lineColor = Color(0xFF29B6F6).copy(alpha = 0.08f), lineSpacingPx = 10f)
                        .drawBehind {
                            val phase = cardPhaseState.value
                            val cBlue = sampleAngXDeltaruneColor(phase)
                            val cYellow = sampleAngXDeltaruneColor(phase + 1f)
                            val cPink = sampleAngXDeltaruneColor(phase + 2f)
                            val cGreen = sampleAngXDeltaruneColor(phase + 3f)
                            val strokePx = 2.dp.toPx()
                            val half = strokePx / 2f
                            drawRoundRect(
                                brush = Brush.linearGradient(colors = listOf(cBlue, cYellow, cPink, cGreen)),
                                topLeft = androidx.compose.ui.geometry.Offset(half, half),
                                size = androidx.compose.ui.geometry.Size(size.width - strokePx, size.height - strokePx),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                style = Stroke(width = strokePx)
                            )
                        }
                ) {
                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = theme,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .align(Alignment.BottomCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top 4-Color Bar cycling Blue -> Yellow -> Pink -> Green in draw-phase
                        androidx.compose.foundation.Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                        ) {
                            val phase = cardPhaseState.value
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        sampleAngXDeltaruneColor(phase),
                                        sampleAngXDeltaruneColor(phase + 1f),
                                        sampleAngXDeltaruneColor(phase + 2f),
                                        sampleAngXDeltaruneColor(phase + 3f)
                                    )
                                )
                            )
                        }

                        Text(
                            text = "* ANGX • DELTARUNE DARK WORLD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = Color(0xFF29B6F6),
                            letterSpacing = 1.sp
                        )

                        AngXEmblem(
                            isPlaying = isPlaying,
                            drumBeatProvider = beatProvider,
                            modifier = Modifier.graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        PlayerThemeOption.TITOX_RED_PANDA -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 20.dp, shape = RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2D180F)),
                border = BorderStroke(
                    width = 2.dp,
                    brush = remember {
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFFF6D00), Color(0xFF7CB342), Color(0xFFFF9100))
                        )
                    }
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = theme,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .align(Alignment.BottomCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    remember {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFFF3D00), Color(0xFFFF9100), Color(0xFF7CB342), Color(0xFF2E7D32))
                                        )
                                    }
                                )
                        )

                        Text(
                            text = "TITOX PANDA • 🐼 RED PANDA AUDIO",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFF6D00),
                            letterSpacing = 1.2.sp
                        )

                        TitoXEmblem(
                            isPlaying = isPlaying,
                            drumBeatProvider = beatProvider,
                            modifier = Modifier.graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                                rotationZ = emblemRotationProvider()
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        PlayerThemeOption.KRIX_OTTER_BLUE -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 22.dp, shape = RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF071226)),
                border = BorderStroke(
                    width = 2.dp,
                    brush = remember {
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF00C2FF), Color(0xFF1468FE), Color(0xFF0040D8))
                        )
                    }
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = theme,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .align(Alignment.BottomCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    remember {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF00C2FF), Color(0xFF1468FE), Color(0xFF0040D8), Color(0xFF00C2FF))
                                        )
                                    }
                                )
                        )

                        Text(
                            text = "KRIX OTTER • 💙 NEON BLUE SOUND",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF00C2FF),
                            letterSpacing = 1.4.sp
                        )

                        OtterBlueNeonEmblem(
                            isPlaying = isPlaying,
                            drumBeatProvider = beatProvider,
                            modifier = Modifier.graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                                rotationZ = emblemRotationProvider()
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        PlayerThemeOption.KRIX_RIOLU -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 20.dp, shape = RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1A27)),
                border = BorderStroke(
                    width = 2.dp,
                    brush = remember {
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF00E5FF), Color(0xFFFFC107), Color(0xFF0077C6))
                        )
                    }
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = theme,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .align(Alignment.BottomCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    remember {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF00E5FF), Color(0xFFFFC107), Color(0xFF0077C6), Color(0xFF00E5FF))
                                        )
                                    }
                                )
                        )

                        Text(
                            text = "KRIX RIOLU • 💙 RIO PLAYER",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF00E5FF),
                            letterSpacing = 1.4.sp
                        )

                        RioluAuraEmblem(
                            isPlaying = isPlaying,
                            drumBeatProvider = beatProvider,
                            modifier = Modifier.graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                                rotationZ = emblemRotationProvider()
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        PlayerThemeOption.KRIX_OTTER -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 20.dp, shape = RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2C1C12)),
                border = BorderStroke(
                    width = 2.dp,
                    brush = remember {
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFFFB300), Color(0xFF00ACC1), Color(0xFF8D6E63))
                        )
                    }
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = theme,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .align(Alignment.BottomCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    remember {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF8D6E63), Color(0xFFFFB300), Color(0xFF00ACC1), Color(0xFF5D4037))
                                        )
                                    }
                                )
                        )

                        Text(
                            text = "KRIX OTTER • 🦦 RIVER SOUND SYSTEM",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFB300),
                            letterSpacing = 1.2.sp
                        )

                        OtterEmblem(
                            isPlaying = isPlaying,
                            drumBeatProvider = beatProvider,
                            modifier = Modifier.graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                                rotationZ = emblemRotationProvider()
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        PlayerThemeOption.NINTENDO_64 -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 16.dp, shape = RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2A1045))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = theme,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .align(Alignment.BottomCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    remember {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF4CAF50), Color(0xFF1E88E5))
                                        )
                                    }
                                )
                        )

                        Text(
                            text = "MICHX RETRO 64-BIT • 🎮 64-BIT RETRO SOUND",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFC107),
                            letterSpacing = 1.2.sp
                        )

                        MichXEmblem(
                            isPlaying = isPlaying,
                            drumBeatProvider = beatProvider,
                            modifier = Modifier.graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                                rotationZ = emblemRotationProvider()
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        PlayerThemeOption.MICHX_MONOCHROME -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 16.dp, shape = RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141414)),
                border = BorderStroke(width = 2.dp, color = Color.White)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = theme,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .align(Alignment.BottomCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White)
                        )

                        Text(
                            text = "MICHX CLÁSICO B&W • 🏁 MONOCHROME",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = Color.White,
                            letterSpacing = 1.2.sp
                        )

                        MichXMonochromeEmblem(
                            isPlaying = isPlaying,
                            drumBeatProvider = beatProvider,
                            modifier = Modifier.graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                                rotationZ = emblemRotationProvider()
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        PlayerThemeOption.DEV_KRIS -> {
            KrisDevAlbumArtCard(
                vinylStyle = krisDevVinylStyle,
                isPlaying = isPlaying,
                visualizerSnapshot = AudioVisualizerSnapshot.SILENT,
                emblemRotationDegrees = 0f,
                animatedScale = animatedScale,
                modifier = modifier,
                visualizerSnapshotProvider = snapshotProvider,
                emblemRotationProvider = emblemRotationProvider
            )
        }

        PlayerThemeOption.DEV_TITO -> {
            TitoDevAlbumArtCard(
                vinylStyle = titoDevVinylStyle,
                isPlaying = isPlaying,
                visualizerSnapshot = AudioVisualizerSnapshot.SILENT,
                emblemRotationDegrees = 0f,
                animatedScale = animatedScale,
                modifier = modifier,
                visualizerSnapshotProvider = snapshotProvider,
                emblemRotationProvider = emblemRotationProvider
            )
        }

        PlayerThemeOption.DEV_JOEL -> {
            JoelDevAlbumArtCard(
                vinylStyle = joelDevVinylStyle,
                isPlaying = isPlaying,
                visualizerSnapshot = AudioVisualizerSnapshot.SILENT,
                emblemRotationDegrees = 0f,
                animatedScale = animatedScale,
                modifier = modifier,
                visualizerSnapshotProvider = snapshotProvider,
                emblemRotationProvider = emblemRotationProvider
            )
        }

        PlayerThemeOption.DEV_MICH -> {
            val canAnimateMichHud = perfState.canAnimateGeneral && isScreenActive && isPlaying
            val tonearmAngleState = animateFloatAsState(
                targetValue = if (isPlaying) 24f else 4f,
                animationSpec = tween(durationMillis = if (perfState.canAnimateGeneral) 520 else 0, easing = FastOutSlowInEasing),
                label = "MichDevTonearmAngle"
            )
            val cornerStarPath = remember { Path() }

            val cardBorderBrush = remember(michDevVinylStyle) {
                val cardBorderColors = when (michDevVinylStyle) {
                    MichDevVinylStyle.PARTY_STAR_BOARD -> listOf(Color(0xFFFFD54F), Color(0xFFE040FB), Color(0xFF7C4DFF), Color(0xFF29B6F6), Color(0xFFFF4081), Color(0xFFFFD54F))
                    MichDevVinylStyle.GOLD_PLATINUM -> listOf(Color(0xFFFFE082), Color(0xFFFFB300), Color(0xFFE040FB), Color(0xFFFFE082))
                    MichDevVinylStyle.HOLOGRAPHIC_PRISM -> listOf(Color(0xFF00E5FF), Color(0xFFE040FB), Color(0xFFFF4081), Color(0xFF7C4DFF), Color(0xFF00E5FF))
                    MichDevVinylStyle.GALAXY_SPLATTER -> listOf(Color(0xFFFF2E97), Color(0xFFB388FF), Color(0xFF00E5FF), Color(0xFFFF2E97))
                    MichDevVinylStyle.FROSTED_WHITE -> listOf(Color(0xFFF3E5F5), Color(0xFFE040FB), Color(0xFFCE93D8), Color(0xFFF3E5F5))
                    MichDevVinylStyle.PIXEL_8BIT -> listOf(Color(0xFF00E5FF), Color(0xFFD500F9), Color(0xFFFF2E97), Color(0xFF00E5FF))
                    else -> listOf(Color(0xFFFF5CFF), Color(0xFFE040FB), Color(0xFF7C4DFF), Color(0xFFFFD54F), Color(0xFFFF5CFF))
                }
                Brush.sweepGradient(colors = cardBorderColors)
            }
            val topStripeBrush = remember(michDevVinylStyle) {
                val topStripeColors = when (michDevVinylStyle) {
                    MichDevVinylStyle.PARTY_STAR_BOARD -> listOf(Color(0xFF7C4DFF), Color(0xFFE040FB), Color(0xFFFFD54F), Color(0xFF29B6F6), Color(0xFFFF4081))
                    MichDevVinylStyle.GOLD_PLATINUM -> listOf(Color(0xFFFFE082), Color(0xFFFFB300), Color(0xFFE040FB))
                    MichDevVinylStyle.HOLOGRAPHIC_PRISM -> listOf(Color(0xFF00E5FF), Color(0xFFE040FB), Color(0xFFFF4081))
                    MichDevVinylStyle.GALAXY_SPLATTER -> listOf(Color(0xFFFF2E97), Color(0xFFB388FF), Color(0xFF00E5FF))
                    MichDevVinylStyle.FROSTED_WHITE -> listOf(Color(0xFFF3E5F5), Color(0xFFEA80FC), Color(0xFFB388FF))
                    MichDevVinylStyle.PIXEL_8BIT -> listOf(Color(0xFF00E5FF), Color(0xFFD500F9), Color(0xFFFF2E97))
                    else -> listOf(Color(0xFF4A00E0), Color(0xFF7C4DFF), Color(0xFFE040FB), Color(0xFFFFD54F), Color(0xFF7C4DFF))
                }
                Brush.horizontalGradient(topStripeColors)
            }
            val backdropBrush = remember {
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF330F5E).copy(alpha = 0.72f),
                        Color(0xFF17072E).copy(alpha = 0.90f),
                        Color(0xFF0A0216)
                    )
                )
            }
            val michPillBorderBrush = remember {
                Brush.horizontalGradient(listOf(Color(0xFF7C4DFF), Color(0xFFE040FB), Color(0xFFFFD54F)))
            }

            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = Color(0xFFE040FB).copy(alpha = 0.50f),
                        spotColor = Color(0xFF7C4DFF).copy(alpha = 0.62f)
                    ),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF140529)),
                border = BorderStroke(width = 2.2.dp, brush = cardBorderBrush)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(backdropBrush)
                    )

                    MichDevVinylStageAnimation(
                        vinylStyle = michDevVinylStyle,
                        isPlaying = isPlaying,
                        visualizerSnapshot = AudioVisualizerSnapshot.SILENT,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Corner Brackets, Stars, Board-Space Side Dots & Tonearm (pure draw-phase, zero recompositions!)
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val inset = 9.dp.toPx()
                        val arm = 14.dp.toPx()
                        val strokeW = 1.7.dp.toPx()
                        val liveBeat = beatProvider()
                        val tonearmAngle = tonearmAngleState.value
                        val hudAlpha = (0.56f + 0.34f * liveBeat).coerceAtMost(0.95f)
                        val hudColor = Color(0xFFE040FB).copy(alpha = hudAlpha)

                        drawLine(hudColor, androidx.compose.ui.geometry.Offset(inset, inset), androidx.compose.ui.geometry.Offset(inset + arm, inset), strokeW, StrokeCap.Round)
                        drawLine(hudColor, androidx.compose.ui.geometry.Offset(inset, inset), androidx.compose.ui.geometry.Offset(inset, inset + arm), strokeW, StrokeCap.Round)
                        drawLine(hudColor, androidx.compose.ui.geometry.Offset(w - inset - arm, inset), androidx.compose.ui.geometry.Offset(w - inset, inset), strokeW, StrokeCap.Round)
                        drawLine(hudColor, androidx.compose.ui.geometry.Offset(w - inset, inset), androidx.compose.ui.geometry.Offset(w - inset, inset + arm), strokeW, StrokeCap.Round)
                        drawLine(hudColor, androidx.compose.ui.geometry.Offset(inset, h - inset), androidx.compose.ui.geometry.Offset(inset + arm, h - inset), strokeW, StrokeCap.Round)
                        drawLine(hudColor, androidx.compose.ui.geometry.Offset(inset, h - inset - arm), androidx.compose.ui.geometry.Offset(inset, h - inset), strokeW, StrokeCap.Round)
                        drawLine(hudColor, androidx.compose.ui.geometry.Offset(w - inset - arm, h - inset), androidx.compose.ui.geometry.Offset(w - inset, h - inset), strokeW, StrokeCap.Round)
                        drawLine(hudColor, androidx.compose.ui.geometry.Offset(w - inset, h - inset - arm), androidx.compose.ui.geometry.Offset(w - inset, h - inset), strokeW, StrokeCap.Round)

                        val starColor = Color(0xFFFFD54F).copy(alpha = (0.58f + 0.36f * liveBeat).coerceAtMost(0.96f))
                        fun drawCornerStar(cx: Float, cy: Float, outerR: Float) {
                            cornerStarPath.rewind()
                            for (i in 0 until 10) {
                                val a = (-90.0 + i * 36.0) * PI / 180.0
                                val r = if (i % 2 == 0) outerR else outerR * 0.45f
                                val px = cx + (cos(a) * r).toFloat()
                                val py = cy + (sin(a) * r).toFloat()
                                if (i == 0) cornerStarPath.moveTo(px, py) else cornerStarPath.lineTo(px, py)
                            }
                            cornerStarPath.close()
                            drawPath(cornerStarPath, starColor)
                        }
                        val starOff = inset + 4.5.dp.toPx()
                        val starR = 3.2.dp.toPx()
                        drawCornerStar(starOff, starOff, starR)
                        drawCornerStar(w - starOff, starOff, starR)
                        drawCornerStar(starOff, h - starOff, starR)
                        drawCornerStar(w - starOff, h - starOff, starR)

                        val startY = h * 0.34f
                        val endY = h * 0.66f
                        val stepY = (endY - startY) / (MICH_DEV_BOARD_DOTS.size - 1)
                        val dotXLeft = inset + 2.dp.toPx()
                        val dotXRight = w - inset - 2.dp.toPx()
                        val dotLargeR = 3.0.dp.toPx()
                        val dotSmallR = 2.2.dp.toPx()
                        for (idx in MICH_DEV_BOARD_DOTS.indices) {
                            val ty = startY + idx * stepY
                            val dotR = if (idx == 2) dotLargeR else dotSmallR
                            val col = MICH_DEV_BOARD_DOTS[idx].copy(alpha = 0.65f)
                            drawCircle(col, dotR, androidx.compose.ui.geometry.Offset(dotXLeft, ty))
                            drawCircle(col, dotR, androidx.compose.ui.geometry.Offset(dotXRight, ty))
                        }

                        // Pivoting Vinyl Turntable Tonearm
                        val pivot = androidx.compose.ui.geometry.Offset(w * 0.875f, h * 0.255f)
                        val baseOuterR = 8.5.dp.toPx()
                        drawCircle(Color(0xFF280C4A), baseOuterR, pivot)
                        drawCircle(Color(0xFFE040FB).copy(alpha = 0.80f), baseOuterR, pivot, style = Stroke(width = 1.6.dp.toPx()))
                        drawCircle(Color(0xFFFFD54F).copy(alpha = 0.85f), 3.0.dp.toPx(), pivot)

                        val armRad = Math.toRadians(90.0 + tonearmAngle.toDouble())
                        val armLen = h * 0.23f
                        val elbow = androidx.compose.ui.geometry.Offset(
                            pivot.x + (cos(armRad) * armLen).toFloat(),
                            pivot.y + (sin(armRad) * armLen).toFloat()
                        )
                        val headRad = Math.toRadians(112.0 + tonearmAngle.toDouble())
                        val headLen = h * 0.065f
                        val stylusTip = androidx.compose.ui.geometry.Offset(
                            elbow.x + (cos(headRad) * headLen).toFloat(),
                            elbow.y + (sin(headRad) * headLen).toFloat()
                        )
                        drawLine(
                            color = Color(0xFFE6CCFF).copy(alpha = 0.86f),
                            start = pivot,
                            end = elbow,
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFFE040FB),
                            start = elbow,
                            end = stylusTip,
                            strokeWidth = 4.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = if (isPlaying) Color(0xFFFFD54F) else Color(0xFF9D72BD),
                            radius = 2.4.dp.toPx(),
                            center = stylusTip
                        )
                    }

                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = PlayerThemeOption.DEV_MICH,
                        visualizerSnapshotProvider = snapshotProvider,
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
                        MichDevCardTopShimmer(
                            topStripeBrush = topStripeBrush,
                            canAnimate = canAnimateMichHud
                        )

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
                                MichDevCardLiveDot(
                                    isPlaying = isPlaying,
                                    canAnimate = canAnimateMichHud
                                )
                                Text(
                                    text = if (isPlaying) "LIVE" else "IDLE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = if (isPlaying) Color(0xFFFFE082) else Color(0xFFA074BD),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Surface(
                                color = Color(0xFFE040FB).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(width = 1.dp, brush = michPillBorderBrush)
                            ) {
                                Text(
                                    text = "★ MICH",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = Color(0xFFFFE082),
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
                                    text = michDevVinylStyle.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = Color(0xFFE699FF),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        MichDevVinylEmblem(
                            rotationDegrees = 0f,
                            vinylStyle = michDevVinylStyle,
                            isPlaying = isPlaying,
                            rotationProvider = emblemRotationProvider,
                            drumBeatProvider = beatProvider,
                            modifier = Modifier.graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                            }
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }

        PlayerThemeOption.MICHX_NEON_PURPLE -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 16.dp, shape = RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E0A38)),
                border = BorderStroke(
                    width = 2.dp,
                    brush = remember {
                        Brush.sweepGradient(
                            colors = listOf(Color(0xFFE040FB), Color(0xFFD500F9), Color(0xFF7C4DFF), Color(0xFFE040FB))
                        )
                    }
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = theme,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .align(Alignment.BottomCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    remember {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFE040FB), Color(0xFFD500F9), Color(0xFF7C4DFF))
                                        )
                                    }
                                )
                        )

                        Text(
                            text = "MICHX DEV",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = Color(0xFFEA80FC),
                            letterSpacing = 1.2.sp
                        )

                        MichXPurpleEmblem(
                            isPlaying = isPlaying,
                            drumBeatProvider = beatProvider,
                            modifier = Modifier.graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                                rotationZ = emblemRotationProvider()
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        PlayerThemeOption.GAME_BOY_8BIT -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 12.dp, shape = RoundedCornerShape(8.dp)),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF306230))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "DOT MATRIX WITH STEREO SOUND",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = Color(0xFF8BAC0F),
                        letterSpacing = 1.sp
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF8BAC0F))
                            .retroScanlines(enabled = true, lineColor = Color(0xFF0F380F).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = Color(0xFF0F380F),
                                modifier = Modifier
                                    .size(72.dp)
                                    .graphicsLayer {
                                        val s = 1.0f + beatProvider() * 0.135f
                                        scaleX = s
                                        scaleY = s
                                    }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isCensored) "Canción Sorpresa" else song.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = Color(0xFF0F380F),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        PlayerThemeOption.CASSETTE_VINTAGE -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(elevation = 16.dp, shape = RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF3E2723))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color(0xFFFFF8E1),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "SIDE A • STEREO 90M",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFD84315)
                            )
                            Text(
                                text = if (isCensored) "Canción Sorpresa" else song.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Serif
                                ),
                                color = Color(0xFF212121),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1B0E07)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(0.8f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .graphicsLayer { rotationZ = cassetteRotationProvider() }
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFB300)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1B0E07))
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .height(12.dp)
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                                    .background(Color(0xFF5D4037))
                            )

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .graphicsLayer { rotationZ = cassetteRotationProvider() }
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFB300)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1B0E07))
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        else -> {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(animatedScale)
                    .shadow(
                        elevation = if (isPlaying) 24.dp else 12.dp,
                        shape = RoundedCornerShape(26.dp),
                        spotColor = theme.primaryColor
                    ),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
                border = BorderStroke(
                    width = 2.dp,
                    brush = remember(theme) {
                        Brush.linearGradient(colors = listOf(theme.primaryColor, theme.secondaryColor))
                    }
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BottomCardLedEqualizer(
                        isPlaying = isPlaying,
                        theme = theme,
                        visualizerSnapshotProvider = snapshotProvider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .align(Alignment.BottomCenter)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(remember(theme) { Brush.horizontalGradient(theme.gradientColors) })
                        )

                        Text(
                            text = "${theme.title.uppercase()} • RIO PLAYER",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = theme.primaryColor,
                            letterSpacing = 1.2.sp
                        )

                        StandardThemeEmblem(
                            theme = theme,
                            isPlaying = isPlaying,
                            drumBeatProvider = beatProvider,
                            modifier = Modifier.graphicsLayer {
                                val s = 1.0f + beatProvider() * 0.135f
                                scaleX = s
                                scaleY = s
                                rotationZ = emblemRotationProvider()
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun TrackInfoRow(
    song: Song,
    isFavorite: Boolean,
    shuffleMode: ShuffleMode,
    repeatState: RepeatState,
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    isCensored: Boolean = false,
    useFullControlsLayout: Boolean = true,
    onFavoriteToggle: () -> Unit,
    onShuffleToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onOpenLyricsClick: () -> Unit = {},
    onOpenEqualizerClick: () -> Unit = {},
    showVinylButton: Boolean = false,
    onOpenVinylSelectorClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()
    val isChristmasActive = remember(context) {
        val store = PlaybackStateStore(context)
        store.isChristmasMasterEnabled() &&
            (SeasonalEventsManager.isChristmasSeasonActiveByCalendar() || store.isTempAdminThemesUnlocked())
    }
    val rawTitle = if (isCensored) {
        if (theme == PlayerThemeOption.MICHX_MONOCHROME) "Canción Sorpresa" else "🎵 Canción Sorpresa"
    } else {
        if (theme == PlayerThemeOption.MICHX_MONOCHROME) song.title.replace("🎵", "").trim() else song.title
    }
    val displayTitle = if (isChristmasActive && !rawTitle.contains("🎄")) "$rawTitle 🎄" else rawTitle
    val displayArtist = if (isCensored) "??? • MISTERIO" else song.artist
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canAnimateMarquee = perfState.canAnimateGeneral && isScreenActive

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = displayTitle,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = customization.fontFamily
            ),
            color = if (theme.isSpecialTheme) theme.primaryColor else theme.textColorPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (canAnimateMarquee) {
                Modifier.basicMarquee(
                    iterations = Int.MAX_VALUE,
                    repeatDelayMillis = 1200,
                    initialDelayMillis = 800,
                    velocity = 36.dp
                )
            } else {
                Modifier
            }
        )
        Text(
            text = displayArtist,
            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = customization.fontFamily),
            color = theme.textColorSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (canAnimateMarquee) {
                Modifier.basicMarquee(
                    iterations = Int.MAX_VALUE,
                    repeatDelayMillis = 1500,
                    initialDelayMillis = 1000,
                    velocity = 32.dp
                )
            } else {
                Modifier
            }
        )

        // Clean, evenly distributed quick actions row (Info stays in ⋮ menu; Volume removed)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onFavoriteToggle) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorite) "Quitar de favoritos" else "Agregar a favoritos",
                    tint = if (isFavorite) Color(0xFFFF4081) else theme.textColorSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(onClick = onAddToPlaylistClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = "Agregar a playlist",
                    tint = theme.textColorSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(onClick = onOpenLyricsClick) {
                Icon(
                    imageVector = Icons.Default.Lyrics,
                    contentDescription = "Letra sincronizada",
                    tint = theme.primaryColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Collector vinyl button (hidden for non-dev users until unlocking Cobalto Neón via ITS_A_ME_USERNAME)
            if (showVinylButton) {
                IconButton(onClick = onOpenVinylSelectorClick) {
                    Icon(
                        imageVector = Icons.Default.Album,
                        contentDescription = "Colección de vinilos",
                        tint = if (theme == PlayerThemeOption.DEV_MICH || theme == PlayerThemeOption.DEV_KRIS || theme == PlayerThemeOption.DEV_TITO || theme == PlayerThemeOption.DEV_JOEL) theme.primaryColor else theme.primaryColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (useFullControlsLayout) {
                // Repeat Button with A-B Badge
                IconButton(onClick = onRepeatToggle) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (repeatState) {
                                RepeatState.ONE -> Icons.Default.RepeatOne
                                RepeatState.SEGMENT -> Icons.Default.RepeatOn
                                else -> Icons.Default.Repeat
                            },
                            contentDescription = "Repetir",
                            tint = if (repeatState != RepeatState.OFF) theme.primaryColor else theme.textColorSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                        if (repeatState == RepeatState.SEGMENT) {
                            Surface(
                                color = theme.primaryColor,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 6.dp, y = (-4).dp)
                            ) {
                                Text(
                                    text = "A-B",
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                // Shuffle Button
                IconButton(onClick = onShuffleToggle) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = shuffleMode.label,
                            tint = if (shuffleMode != ShuffleMode.OFF) theme.primaryColor else theme.textColorSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                        if (shuffleMode == ShuffleMode.MYSTERY) {
                            Surface(
                                color = theme.primaryColor,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 6.dp, y = (-4).dp)
                            ) {
                                Text(
                                    text = "?",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (theme == PlayerThemeOption.GAME_BOY_8BIT) Color(0xFF8BAC0F) else Color.Black,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Classic layout: Equalizer 1-tap while Shuffle & Repeat sit in main transport row
                IconButton(onClick = onOpenEqualizerClick) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Ecualizador",
                        tint = theme.primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerProgressSlider(
    currentSeconds: Int,
    totalSeconds: Int,
    song: Song,
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    repeatState: RepeatState = RepeatState.OFF,
    segmentStartSeconds: Int = 0,
    segmentEndSeconds: Int = 30,
    displayPositionSeconds: Float = currentSeconds.toFloat(),
    syncedPositionProvider: (() -> Float)? = null,
    onScrubChange: ((Float) -> Unit)? = null,
    onScrubFinished: (() -> Unit)? = null,
    onSeek: (Int) -> Unit,
    onOpenSegmentSheet: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    val maxRange = totalSeconds.toFloat().coerceAtLeast(1f)
    val isKrisDev = (theme == PlayerThemeOption.DEV_KRIS)
    val isMichDev = (theme == PlayerThemeOption.DEV_MICH)
    val isTitoDev = (theme == PlayerThemeOption.DEV_TITO)
    val isJoelDev = (theme == PlayerThemeOption.DEV_JOEL)
    val isDevHud = isKrisDev || isMichDev || isTitoDev || isJoelDev
    val livePosition = (syncedPositionProvider?.invoke() ?: displayPositionSeconds).coerceIn(0f, maxRange)
    val liveSeconds = if (syncedPositionProvider != null) livePosition.roundToInt() else currentSeconds

    Column(modifier = modifier.fillMaxWidth()) {
        Slider(
            value = livePosition,
            onValueChange = { rawValue ->
                if (onScrubChange != null) {
                    onScrubChange(rawValue)
                } else {
                    onSeek(rawValue.toInt())
                }
            },
            onValueChangeFinished = {
                onScrubFinished?.invoke()
            },
            valueRange = 0f..maxRange,
            colors = SliderDefaults.colors(
                thumbColor = when {
                    isKrisDev -> Color(0xFF00F0FF)
                    isMichDev -> Color(0xFFFF5CFF)
                    isTitoDev -> Color(0xFFFFD6E8)
                    isJoelDev -> Color(0xFFFFB3C1)
                    else -> theme.primaryColor
                },
                activeTrackColor = when {
                    isKrisDev -> Color(0xFF00C8FF)
                    isMichDev -> Color(0xFFE040FB)
                    isTitoDev -> Color(0xFFFFA6C9)
                    isJoelDev -> Color(0xFFE5395B)
                    else -> theme.primaryColor
                },
                inactiveTrackColor = when {
                    isKrisDev -> Color(0xFF1A75FF).copy(alpha = 0.28f)
                    isMichDev -> Color(0xFF7C4DFF).copy(alpha = 0.30f)
                    isTitoDev -> Color(0xFFF48FB1).copy(alpha = 0.28f)
                    isJoelDev -> Color(0xFFB8173D).copy(alpha = 0.30f)
                    else -> theme.textColorSecondary.copy(alpha = 0.3f)
                }
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (isDevHud) {
                val pillBg = when {
                    isKrisDev -> Color(0xFF07152B).copy(alpha = 0.85f)
                    isTitoDev -> Color(0xFF230E1C).copy(alpha = 0.88f)
                    isJoelDev -> Color(0xFF240A10).copy(alpha = 0.88f)
                    else -> Color(0xFF17072E).copy(alpha = 0.88f)
                }
                val leftBorder = when {
                    isKrisDev -> Color(0xFF00D4FF).copy(alpha = 0.45f)
                    isTitoDev -> Color(0xFFFFA6C9).copy(alpha = 0.52f)
                    isJoelDev -> Color(0xFFE5395B).copy(alpha = 0.56f)
                    else -> Color(0xFFE040FB).copy(alpha = 0.50f)
                }
                val rightBorder = when {
                    isKrisDev -> Color(0xFF1A75FF).copy(alpha = 0.45f)
                    isTitoDev -> Color(0xFFF48FB1).copy(alpha = 0.50f)
                    isJoelDev -> Color(0xFFB8173D).copy(alpha = 0.54f)
                    else -> Color(0xFF7C4DFF).copy(alpha = 0.50f)
                }
                val leftText = when {
                    isKrisDev -> Color(0xFF80F0FF)
                    isTitoDev -> Color(0xFFFFE4F0)
                    isJoelDev -> Color(0xFFFFD6DE)
                    else -> Color(0xFFFFB3FF)
                }
                val rightText = when {
                    isKrisDev -> Color(0xFF7CC4FF)
                    isTitoDev -> Color(0xFFFFC1DC)
                    isJoelDev -> Color(0xFFFF9EB0)
                    else -> Color(0xFFE699FF)
                }

                Surface(
                    color = pillBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, leftBorder)
                ) {
                    Text(
                        text = song.formatTime(liveSeconds),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = leftText,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    color = pillBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, rightBorder)
                ) {
                    Text(
                        text = song.formatTime(totalSeconds),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = rightText,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            } else {
                Text(
                    text = song.formatTime(liveSeconds),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )
                Text(
                    text = song.formatTime(totalSeconds),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )
            }
        }

        if (repeatState == RepeatState.SEGMENT) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = theme.primaryColor.copy(alpha = 0.15f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSegmentSheet() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Bucle A-B: ${song.formatTime(segmentStartSeconds)} ➔ ${song.formatTime(segmentEndSeconds)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = theme.primaryColor
                        )
                    }
                    Text(
                        text = "Ajustar ⚙️",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textColorSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun DevPlayOrbButton(
    theme: PlayerThemeOption,
    isPlaying: Boolean,
    haloSize: androidx.compose.ui.unit.Dp,
    orbSize: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onPlayPauseToggle: () -> Unit
) {
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canPulse = perfState.canAnimateGeneral && isScreenActive && isPlaying

    val haloScaleState: State<Float> = if (canPulse) {
        val playHaloAnim = rememberInfiniteTransition(label = "DevPlayHalo")
        playHaloAnim.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.16f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "DevHaloScale"
        )
    } else {
        remember { mutableFloatStateOf(1.0f) }
    }

    val haloCore = when (theme) {
        PlayerThemeOption.DEV_KRIS -> Color(0xFF00F0FF)
        PlayerThemeOption.DEV_TITO -> Color(0xFFFFD6E8)
        PlayerThemeOption.DEV_JOEL -> Color(0xFFFF8FA3)
        else -> Color(0xFFFF5CFF)
    }
    val haloMid = when (theme) {
        PlayerThemeOption.DEV_KRIS -> Color(0xFF1A75FF)
        PlayerThemeOption.DEV_TITO -> Color(0xFFF48FB1)
        PlayerThemeOption.DEV_JOEL -> Color(0xFFB8173D)
        else -> Color(0xFF7C4DFF)
    }
    val haloBrush = remember(theme, isPlaying) {
        Brush.radialGradient(
            listOf(
                haloCore.copy(alpha = if (isPlaying) 0.45f else 0.24f),
                haloMid.copy(alpha = if (isPlaying) 0.22f else 0.10f),
                Color.Transparent
            )
        )
    }
    val orbBrush = remember(theme) {
        Brush.radialGradient(
            when (theme) {
                PlayerThemeOption.DEV_KRIS -> listOf(Color(0xFFB8F6FF), Color(0xFF00D4FF), Color(0xFF1A75FF))
                PlayerThemeOption.DEV_TITO -> listOf(Color(0xFFFFF5FA), Color(0xFFFFA6C9), Color(0xFFEC7FA9))
                PlayerThemeOption.DEV_JOEL -> listOf(Color(0xFFFFD6DE), Color(0xFFE5395B), Color(0xFFB8173D))
                else -> listOf(Color(0xFFFFD6FF), Color(0xFFE040FB), Color(0xFF7C4DFF))
            }
        )
    }
    val rimBrush = remember(theme) {
        Brush.sweepGradient(
            when (theme) {
                PlayerThemeOption.DEV_KRIS -> listOf(Color(0xFFFFFFFF), Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFFFFFFFF))
                PlayerThemeOption.DEV_TITO -> listOf(Color(0xFFFFFFFF), Color(0xFFFFD6E8), Color(0xFFF48FB1), Color(0xFFFFE5B4), Color(0xFFFFFFFF))
                PlayerThemeOption.DEV_JOEL -> listOf(Color(0xFFFFFFFF), Color(0xFFFFB3C1), Color(0xFFE5395B), Color(0xFFFFD180), Color(0xFFFFFFFF))
                else -> listOf(Color(0xFFFFFFFF), Color(0xFFFF5CFF), Color(0xFF7C4DFF), Color(0xFFFFFFFF))
            }
        )
    }
    val iconTint = when (theme) {
        PlayerThemeOption.DEV_KRIS -> Color(0xFF020714)
        PlayerThemeOption.DEV_TITO -> Color(0xFF2B0B1E)
        PlayerThemeOption.DEV_JOEL -> Color(0xFF1F060C)
        else -> Color(0xFF0A0216)
    }

    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(haloSize)
                .graphicsLayer {
                    val s = haloScaleState.value
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(haloBrush)
        )
        Box(
            modifier = Modifier
                .size(orbSize)
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    ambientColor = haloCore,
                    spotColor = haloMid
                )
                .clip(CircleShape)
                .background(orbBrush)
                .border(width = 2.dp, brush = rimBrush, shape = CircleShape)
                .clickable { onPlayPauseToggle() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun PlayerControlsRow(
    isPlaying: Boolean,
    seekStepSeconds: Int = 10,
    useFullControlsLayout: Boolean = true,
    shuffleMode: ShuffleMode = ShuffleMode.OFF,
    repeatState: RepeatState = RepeatState.OFF,
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    onPlayPauseToggle: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onRewindClick: () -> Unit,
    onForwardClick: () -> Unit,
    onHoldSeekStep: ((Int) -> Unit)? = null,
    onShuffleToggle: () -> Unit = {},
    onRepeatToggle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!useFullControlsLayout) {
        // Classic spacious 5-button layout: 🔀  ⏮  (▶)  ⏭  🔁
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onShuffleToggle) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = shuffleMode.label,
                        tint = if (shuffleMode != ShuffleMode.OFF) theme.primaryColor else theme.textColorSecondary,
                        modifier = Modifier.size(26.dp)
                    )
                    if (shuffleMode == ShuffleMode.MYSTERY) {
                        Surface(
                            color = theme.primaryColor,
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 6.dp, y = (-4).dp)
                        ) {
                            Text(
                                text = "?",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (theme == PlayerThemeOption.GAME_BOY_8BIT) Color(0xFF8BAC0F) else Color.Black,
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            HoldToSeekIconButton(
                onClick = onPreviousClick,
                onHoldSeekStep = onHoldSeekStep,
                isPlaying = isPlaying,
                onPlayPauseToggle = onPlayPauseToggle,
                isForward = false,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Anterior",
                    tint = theme.textColorPrimary,
                    modifier = Modifier.size(36.dp)
                )
            }

            if (theme == PlayerThemeOption.DEV_KRIS || theme == PlayerThemeOption.DEV_MICH || theme == PlayerThemeOption.DEV_TITO || theme == PlayerThemeOption.DEV_JOEL) {
                DevPlayOrbButton(
                    theme = theme,
                    isPlaying = isPlaying,
                    haloSize = 82.dp,
                    orbSize = 72.dp,
                    iconSize = 40.dp,
                    onPlayPauseToggle = onPlayPauseToggle
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor)
                        .clickable { onPlayPauseToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            HoldToSeekIconButton(
                onClick = onNextClick,
                onHoldSeekStep = onHoldSeekStep,
                isPlaying = isPlaying,
                onPlayPauseToggle = onPlayPauseToggle,
                isForward = true,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Siguiente",
                    tint = theme.textColorPrimary,
                    modifier = Modifier.size(36.dp)
                )
            }

            IconButton(onClick = onRepeatToggle) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (repeatState) {
                            RepeatState.ONE -> Icons.Default.RepeatOne
                            RepeatState.SEGMENT -> Icons.Default.RepeatOn
                            else -> Icons.Default.Repeat
                        },
                        contentDescription = "Repetir",
                        tint = if (repeatState != RepeatState.OFF) theme.primaryColor else theme.textColorSecondary,
                        modifier = Modifier.size(26.dp)
                    )
                    if (repeatState == RepeatState.SEGMENT) {
                        Surface(
                            color = theme.primaryColor,
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 6.dp, y = (-4).dp)
                        ) {
                            Text(
                                text = "A-B",
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
        return
    }

    // Full layout: clean, centered 5-button transport row (⏮  ⏪  (▶)  ⏩  ⏭)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Previous Song Button (⏮)
        HoldToSeekIconButton(
            onClick = onPreviousClick,
            onHoldSeekStep = onHoldSeekStep,
            isPlaying = isPlaying,
            onPlayPauseToggle = onPlayPauseToggle,
            isForward = false,
            modifier = Modifier.size(42.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = "Anterior",
                tint = theme.textColorPrimary,
                modifier = Modifier.size(30.dp)
            )
        }

        // 3. Fast Rewind Button (⏪ - Seek step seconds or continuous hold-to-seek)
        HoldToSeekIconButton(
            onClick = onRewindClick,
            onHoldSeekStep = onHoldSeekStep,
            isPlaying = isPlaying,
            onPlayPauseToggle = onPlayPauseToggle,
            isForward = false,
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FastRewind,
                contentDescription = "Retroceder $seekStepSeconds segundos",
                tint = theme.textColorPrimary,
                modifier = Modifier.size(32.dp)
            )
        }

        // 4. Play / Pause Large Primary FAB Button (▶/⏸ - Center)
        if (theme == PlayerThemeOption.DEV_KRIS || theme == PlayerThemeOption.DEV_MICH || theme == PlayerThemeOption.DEV_TITO || theme == PlayerThemeOption.DEV_JOEL) {
            DevPlayOrbButton(
                theme = theme,
                isPlaying = isPlaying,
                haloSize = 78.dp,
                orbSize = 68.dp,
                iconSize = 38.dp,
                onPlayPauseToggle = onPlayPauseToggle
            )
        } else {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(theme.primaryColor)
                    .clickable { onPlayPauseToggle() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        // 5. Fast Forward Button (⏩ - Seek step seconds or continuous hold-to-seek)
        HoldToSeekIconButton(
            onClick = onForwardClick,
            onHoldSeekStep = onHoldSeekStep,
            isPlaying = isPlaying,
            onPlayPauseToggle = onPlayPauseToggle,
            isForward = true,
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FastForward,
                contentDescription = "Adelantar $seekStepSeconds segundos",
                tint = theme.textColorPrimary,
                modifier = Modifier.size(32.dp)
            )
        }

        // 5. Next Song Button (⏭)
        HoldToSeekIconButton(
            onClick = onNextClick,
            onHoldSeekStep = onHoldSeekStep,
            isPlaying = isPlaying,
            onPlayPauseToggle = onPlayPauseToggle,
            isForward = true,
            modifier = Modifier.size(42.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = "Siguiente",
                tint = theme.textColorPrimary,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
fun PlaylistSheetContent(
    songs: List<Song>,
    currentSongIndex: Int,
    isPlaying: Boolean,
    shuffleMode: ShuffleMode = ShuffleMode.OFF,
    isCensored: Boolean = (shuffleMode == ShuffleMode.MYSTERY),
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    queueSourceLabel: String? = null,
    onResetQueueToLibrary: (() -> Unit)? = null,
    onSongSelect: (Int) -> Unit
) {
    val customization = theme.getCustomization()
    val safeCurrent = currentSongIndex.coerceIn(0, (songs.size - 1).coerceAtLeast(0))
    val currentSong = songs.getOrNull(safeCurrent)
    val upcomingIndices = remember(songs, safeCurrent) {
        if (songs.size <= 1) emptyList() else ((safeCurrent + 1) until songs.size).toList()
    }
    val previousCycleIndices = remember(songs, safeCurrent) {
        if (songs.size <= 1 || safeCurrent == 0) emptyList() else (0 until safeCurrent).toList()
    }
    val nextUpIndices = if (upcomingIndices.isNotEmpty()) upcomingIndices else previousCycleIndices
    val trailingCycleIndices = if (upcomingIndices.isNotEmpty()) previousCycleIndices else emptyList()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Cola de Reproducción (${songs.size})",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary
                )
                if (!queueSourceLabel.isNullOrBlank()) {
                    Text(
                        text = queueSourceLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = when (shuffleMode) {
                        ShuffleMode.MYSTERY -> if (theme == PlayerThemeOption.MICHX_MONOCHROME) "Modo Misterio" else "Modo Misterio"
                        ShuffleMode.SHUFFLE -> if (theme == PlayerThemeOption.MICHX_MONOCHROME) "Modo Aleatorio" else "Modo Aleatorio"
                        ShuffleMode.OFF -> "Orden de reproducción"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = if (shuffleMode != ShuffleMode.OFF) theme.primaryColor else theme.textColorSecondary
                )
            }

            if (!queueSourceLabel.isNullOrBlank() && onResetQueueToLibrary != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = theme.primaryColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clickable { onResetQueueToLibrary() }
                ) {
                    Text(
                        text = "Ver toda",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        LazyColumn {
            if (currentSong != null) {
                item(key = "header_now_playing") {
                    Text(
                        text = "REPRODUCIENDO AHORA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor,
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                item(key = "current_${currentSong.id}_$safeCurrent") {
                    SongListItem(
                        song = currentSong,
                        isSelected = true,
                        isPlaying = isPlaying,
                        theme = theme,
                        isCensored = isCensored,
                        onClick = { onSongSelect(safeCurrent) }
                    )
                }
            }

            if (nextUpIndices.isNotEmpty()) {
                item(key = "header_next_up") {
                    HorizontalDivider(
                        color = theme.primaryColor.copy(alpha = 0.2f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Text(
                        text = "A CONTINUACIÓN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorSecondary,
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                itemsIndexed(
                    items = nextUpIndices,
                    key = { _, queueIdx -> "next_${songs[queueIdx].id}_$queueIdx" }
                ) { _, queueIdx ->
                    val song = songs[queueIdx]
                    SongListItem(
                        song = song,
                        isSelected = false,
                        isPlaying = false,
                        theme = theme,
                        isCensored = isCensored,
                        onClick = { onSongSelect(queueIdx) }
                    )
                }
            }

            if (trailingCycleIndices.isNotEmpty()) {
                item(key = "header_previous_cycle") {
                    HorizontalDivider(
                        color = theme.primaryColor.copy(alpha = 0.15f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Text(
                        text = "ANTERIORES EN LA COLA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorSecondary.copy(alpha = 0.75f),
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                itemsIndexed(
                    items = trailingCycleIndices,
                    key = { _, queueIdx -> "prev_${songs[queueIdx].id}_$queueIdx" }
                ) { _, queueIdx ->
                    val song = songs[queueIdx]
                    SongListItem(
                        song = song,
                        isSelected = false,
                        isPlaying = false,
                        theme = theme,
                        isCensored = isCensored,
                        onClick = { onSongSelect(queueIdx) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SegmentLoopBottomSheet(
    song: Song,
    currentPositionSeconds: Int,
    isSegmentActive: Boolean,
    initialStartSeconds: Int,
    initialEndSeconds: Int,
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onSeek: (Int) -> Unit = {},
    onApplySegmentLoop: (Boolean, Int, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customization = theme.getCustomization()

    var isEnabled by remember { mutableStateOf(isSegmentActive) }
    var startSec by remember {
        mutableIntStateOf(initialStartSeconds.coerceIn(0, (song.durationSeconds - 2).coerceAtLeast(0)))
    }
    var endSec by remember {
        mutableIntStateOf(
            if (initialEndSeconds > startSec) initialEndSeconds.coerceIn(startSec + 1, song.durationSeconds)
            else (song.durationSeconds / 2).coerceAtLeast((startSec + 10).coerceAtMost(song.durationSeconds))
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.cardContainerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🔂 Loop de Sección (A-B)",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "La canción inicia normal; al llegar al Punto B salta al Punto A y se repite en bucle.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }

                Switch(
                    checked = isEnabled,
                    onCheckedChange = { checked ->
                        isEnabled = checked
                        onApplySegmentLoop(checked, startSec, endSec)
                    },
                    colors = theme.getSwitchColors()
                )
            }

            HorizontalDivider(color = theme.primaryColor.copy(alpha = 0.3f))

            // Display Active Range Summary
            Surface(
                color = theme.surfaceColor,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "PUNTO A (INICIO)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = theme.textColorSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = song.formatTime(startSec),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(28.dp)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "PUNTO B (FIN)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = theme.textColorSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = song.formatTime(endSec),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "🎧 Se escucha en tiempo real al mover cualquier slider",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textColorSecondary
                    )
                }
            }

            // Slider Point A Controls with Real-time Seek & Live Update
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Inicio (Punto A): ${song.formatTime(startSec)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textColorPrimary
                    )
                    TextButton(
                        onClick = {
                            val cur = currentPositionSeconds.coerceIn(0, (endSec - 1).coerceAtLeast(0))
                            startSec = cur
                            isEnabled = true
                            onSeek(cur)
                            onApplySegmentLoop(true, cur, endSec)
                        }
                    ) {
                        Text(
                            text = "📍 Fijar tiempo actual (${song.formatTime(currentPositionSeconds)})",
                            fontSize = 12.sp,
                            color = theme.primaryColor
                        )
                    }
                }
                Slider(
                    value = startSec.toFloat(),
                    onValueChange = {
                        val newStart = it.toInt()
                        startSec = newStart
                        if (endSec <= newStart) {
                            endSec = (newStart + 1).coerceAtMost(song.durationSeconds)
                        }
                        isEnabled = true
                        onSeek(newStart) // Escuchar punto A en tiempo real
                        onApplySegmentLoop(true, newStart, endSec)
                    },
                    valueRange = 0f..(song.durationSeconds.toFloat() - 1f).coerceAtLeast(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = theme.primaryColor,
                        activeTrackColor = theme.primaryColor,
                        inactiveTrackColor = theme.textColorSecondary.copy(alpha = 0.3f)
                    )
                )
            }

            // Slider Point B Controls with Real-time Seek & Live Update
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Fin (Punto B): ${song.formatTime(endSec)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.textColorPrimary
                    )
                    TextButton(
                        onClick = {
                            val cur = currentPositionSeconds.coerceIn(startSec + 1, song.durationSeconds)
                            endSec = cur
                            isEnabled = true
                            onSeek(cur)
                            onApplySegmentLoop(true, startSec, cur)
                        }
                    ) {
                        Text(
                            text = "📍 Fijar tiempo actual (${song.formatTime(currentPositionSeconds)})",
                            fontSize = 12.sp,
                            color = theme.primaryColor
                        )
                    }
                }
                Slider(
                    value = endSec.toFloat(),
                    onValueChange = {
                        val newEnd = it.toInt()
                        endSec = newEnd
                        if (startSec >= newEnd) {
                            startSec = (newEnd - 1).coerceAtLeast(0)
                        }
                        isEnabled = true
                        onSeek(newEnd) // Escuchar punto B en tiempo real
                        onApplySegmentLoop(true, startSec, newEnd)
                    },
                    valueRange = 1f..song.durationSeconds.toFloat().coerceAtLeast(2f),
                    colors = SliderDefaults.colors(
                        thumbColor = theme.primaryColor,
                        activeTrackColor = theme.primaryColor,
                        inactiveTrackColor = theme.textColorSecondary.copy(alpha = 0.3f)
                    )
                )
            }

            // Quick Presets
            Text(
                text = "Accesos Rápidos:",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = theme.textColorSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        startSec = 0
                        endSec = 15.coerceAtMost(song.durationSeconds)
                        isEnabled = true
                        onSeek(0)
                        onApplySegmentLoop(true, startSec, endSec)
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.5f))
                ) {
                    Text("0:00-0:15", fontSize = 11.sp, color = theme.textColorPrimary)
                }
                OutlinedButton(
                    onClick = {
                        startSec = 0
                        endSec = 30.coerceAtMost(song.durationSeconds)
                        isEnabled = true
                        onSeek(0)
                        onApplySegmentLoop(true, startSec, endSec)
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.5f))
                ) {
                    Text("0:00-0:30", fontSize = 11.sp, color = theme.textColorPrimary)
                }
                OutlinedButton(
                    onClick = {
                        val mid = song.durationSeconds / 2
                        startSec = (mid - 15).coerceAtLeast(0)
                        endSec = (mid + 15).coerceAtMost(song.durationSeconds)
                        isEnabled = true
                        onSeek(startSec)
                        onApplySegmentLoop(true, startSec, endSec)
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.5f))
                ) {
                    Text("Centro 30s", fontSize = 11.sp, color = theme.textColorPrimary)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onApplySegmentLoop(false, 0, 0)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, Color(0xFFFF5252))
                ) {
                    Text("Soltar Bucle 🔓", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onApplySegmentLoop(isEnabled, startSec, endSec)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor)
                ) {
                    Text(if (isEnabled) "Activar Bucle 🔂" else "Guardar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun formatPlaybackSpeed(speed: Float): String {
    val rounded = (speed * 10f).roundToInt() / 10f
    return if (rounded % 1f == 0f && rounded >= 10f) {
        "${rounded.toInt()}x"
    } else {
        "${"%.1f".format(rounded)}x"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackSpeedBottomSheet(
    currentSpeed: Float,
    theme: PlayerThemeOption,
    onSpeedChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customization = theme.getCustomization()
    var sliderSpeed by remember(currentSpeed) { mutableFloatStateOf(currentSpeed.coerceIn(0.5f, 10.0f)) }

    val applySpeed: (Float) -> Unit = { raw ->
        val snapped = ((raw * 10f).roundToInt() / 10f).coerceIn(0.5f, 10.0f)
        sliderSpeed = snapped
        onSpeedChange(snapped)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.cardContainerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = null,
                    tint = theme.primaryColor,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Velocidad de Reproducción",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Se aplica en tiempo real y se guarda automáticamente",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }

            HorizontalDivider(color = theme.primaryColor.copy(alpha = 0.3f))

            // Current Speed Summary Card
            Surface(
                color = theme.surfaceColor,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "VELOCIDAD ACTUAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorSecondary,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatPlaybackSpeed(sliderSpeed),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor
                    )
                }
            }

            // Smooth Speed Slider (0.5x to 10.0x)
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = sliderSpeed,
                    onValueChange = { newVal -> applySpeed(newVal) },
                    valueRange = 0.5f..10.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = theme.primaryColor,
                        activeTrackColor = theme.primaryColor,
                        inactiveTrackColor = theme.textColorSecondary.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "0.5x",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                    Text(
                        text = "1.0x",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                    Text(
                        text = "5.0x",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                    Text(
                        text = "10x",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }

            // Quick Presets
            Text(
                text = "Accesos Rápidos:",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorSecondary
            )
            val quickSpeedsRow1 = listOf(0.5f, 1.0f, 1.5f)
            val quickSpeedsRow2 = listOf(2.0f, 5.0f, 10.0f)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(quickSpeedsRow1, quickSpeedsRow2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { preset ->
                            val isSelected = kotlin.math.abs(sliderSpeed - preset) < 0.05f
                            OutlinedButton(
                                onClick = { applySpeed(preset) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isSelected) theme.primaryColor.copy(alpha = 0.25f) else Color.Transparent
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) theme.primaryColor else theme.primaryColor.copy(alpha = 0.4f)
                                )
                            ) {
                                Text(
                                    text = formatPlaybackSpeed(preset),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) theme.primaryColor else theme.textColorPrimary,
                                    fontFamily = customization.fontFamily
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { applySpeed(1.0f) },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "Restablecer 1.0x",
                        color = theme.textColorPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    )
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primaryColor)
                ) {
                    Text(
                        text = "Listo",
                        color = if (theme == PlayerThemeOption.GAME_BOY_8BIT) Color(0xFF8BAC0F) else Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MusicPlayerScreenPreview() {
    Rio_PlayerTheme(darkTheme = true) {
        MusicPlayerScreen()
    }
}
