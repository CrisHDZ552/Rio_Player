package com.example.rio_player.ui.components

import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.rio_player.data.AvatarStorageManager
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Playlist
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.model.SongSortMode
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

val PlaylistGradientPresets: List<List<Color>> = listOf(
    listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0)),
    listOf(Color(0xFFFF416C), Color(0xFFFF4B2B)),
    listOf(Color(0xFF00B4DB), Color(0xFF0083B0)),
    listOf(Color(0xFFF7971E), Color(0xFFFFD200)),
    listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
    listOf(Color(0xFF232526), Color(0xFF536976))
)

fun cleanPlaylistDisplayName(name: String, theme: PlayerThemeOption): String {
    if (theme != PlayerThemeOption.MICHX_MONOCHROME) return name
    return name
        .replace("💖", "")
        .replace("⚡", "")
        .replace("☕", "")
        .replace("🏋️‍♂️", "")
        .replace("🏋️", "")
        .replace("🌙", "")
        .replace("🎵", "")
        .trim()
        .ifEmpty { name }
}

private fun formatPlaylistTotalDuration(songs: List<Song>): String {
    val totalSec = songs.sumOf { it.durationSeconds.coerceAtLeast(0) }
    if (totalSec <= 0) return "0 min"
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return when {
        hours > 0 -> "${hours} h ${minutes} min"
        minutes > 0 -> "${minutes} min"
        else -> "${seconds} s"
    }
}

private fun playlistSortShortLabel(mode: SongSortMode): String = when (mode) {
    SongSortMode.ALPHABETICAL -> "A–Z"
    SongSortMode.REVERSE_ALPHABETICAL -> "Z–A"
    SongSortMode.RANDOM_SHUFFLE -> "Azar"
    SongSortMode.MYSTERY -> "Misterio"
}

/**
 * Reusable compact badge shown on any Playlist that contains at least 1 online track.
 */
@Composable
fun OnlinePlaylistBadgePill(
    theme: PlayerThemeOption,
    modifier: Modifier = Modifier,
    onlineCount: Int? = null,
    overImage: Boolean = false,
    compact: Boolean = false
) {
    val customization = theme.getCustomization()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val accentColor = if (isMonochrome) Color.White else Color(0xFF38E8FF)
    val bgColor = if (overImage) {
        Color.Black.copy(alpha = 0.68f)
    } else {
        accentColor.copy(alpha = 0.16f)
    }
    val borderColor = if (overImage) {
        accentColor.copy(alpha = 0.62f)
    } else {
        accentColor.copy(alpha = 0.44f)
    }
    val contentColor = if (overImage) {
        if (isMonochrome) Color.White else Color(0xFFA8F7FF)
    } else {
        if (isMonochrome) theme.textColorPrimary else Color(0xFF00D4FF)
    }
    val label = if (onlineCount != null && onlineCount > 0 && !compact) {
        "ONLINE • $onlineCount"
    } else {
        "Online"
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 9.dp,
                vertical = if (compact) 2.dp else 3.5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CloudQueue,
                contentDescription = "Playlist con canciones online",
                tint = contentColor,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = if (compact) 0.2.sp else 0.7.sp,
                    fontFamily = customization.fontFamily
                ),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

fun formatPlaylistSongCountSubtitle(playlist: Playlist): String {
    val base = if (playlist.songCount == 1) "1 canción" else "${playlist.songCount} canciones"
    return if (playlist.hasOnlineSongs) {
        "$base • ${playlist.onlineSongCount} online"
    } else {
        base
    }
}

/**
 * Reusable Playlist Cover Artwork supporting:
 * - Cropped static WebP/image covers stored privately in app filesDir/playlist_covers
 * - Live animated GIF covers via ImageDecoder + AnimatedImageDrawable
 * - Rich multi-layered fallback gradient artwork when no custom cover is set
 * - Automatic grayscale rendering under PlayerThemeOption.MICHX_MONOCHROME
 */
@Composable
fun PlaylistCoverArtwork(
    playlist: Playlist,
    theme: PlayerThemeOption,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    iconSize: Dp = 44.dp,
    showGifBadge: Boolean = false
) {
    PlaylistCoverArtwork(
        coverImagePath = playlist.coverImagePath,
        gradientColors = playlist.gradientColors,
        isFavorites = playlist.id == "favorites",
        theme = theme,
        modifier = modifier,
        cornerRadius = cornerRadius,
        iconSize = iconSize,
        showGifBadge = showGifBadge,
        playlistId = playlist.id
    )
}

@Composable
fun PlaylistCoverArtwork(
    coverImagePath: String?,
    gradientColors: List<Color>,
    isFavorites: Boolean,
    theme: PlayerThemeOption,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    iconSize: Dp = 44.dp,
    showGifBadge: Boolean = false,
    playlistId: String = ""
) {
    val context = LocalContext.current
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val isChristmasIconsActive = LocalChristmasPlaylistIconsActive.current
    val isGif = remember(coverImagePath) {
        !coverImagePath.isNullOrBlank() && coverImagePath.endsWith(".gif", ignoreCase = true)
    }

    val targetMaxDim = if (iconSize >= 50.dp) 512 else 256
    var loadedBitmap by remember(coverImagePath, targetMaxDim) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(coverImagePath, isGif, targetMaxDim) {
        loadedBitmap = null
        if (!coverImagePath.isNullOrBlank() && !isGif) {
            loadedBitmap = withContext(Dispatchers.IO) {
                AvatarStorageManager.decodePreviewBitmap(context, coverImagePath, maxDimension = targetMaxDim)
            }
        }
    }

    val loadedImageBitmap = remember(loadedBitmap) { loadedBitmap?.asImageBitmap() }
    val monochromeFilter = remember(isMonochrome) {
        if (isMonochrome) {
            ColorFilter.colorMatrix(
                androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }
            )
        } else null
    }

    val effectiveGradient = remember(gradientColors, isMonochrome) {
        if (isMonochrome) {
            listOf(Color(0xFF424242), Color(0xFF141414))
        } else if (gradientColors.size >= 2) {
            gradientColors
        } else {
            listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0))
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(effectiveGradient)),
        contentAlignment = Alignment.Center
    ) {
        when {
            isGif && !coverImagePath.isNullOrBlank() -> {
                LoopingGifView(
                    sourceUriOrPath = coverImagePath,
                    maxDimension = if (iconSize >= 50.dp) 360 else 220,
                    isMonochrome = isMonochrome,
                    contentDescription = "Portada GIF de playlist",
                    modifier = Modifier.fillMaxSize()
                )
            }
            !isGif && loadedImageBitmap != null -> {
                Image(
                    bitmap = loadedImageBitmap,
                    contentDescription = "Portada de playlist",
                    contentScale = ContentScale.Crop,
                    colorFilter = monochromeFilter,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                // Artistic layered glow overlay for default gradient covers
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.24f),
                                    Color.Transparent
                                ),
                                center = Offset(80f, 80f),
                                radius = 420f
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.28f)
                                )
                            )
                        )
                )
                if (isChristmasIconsActive) {
                    // Subtle frosted snowfall micro-dots across default covers without custom images
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val flakes = listOf(
                            Triple(0.16f, 0.18f, 2.2f),
                            Triple(0.82f, 0.22f, 1.8f),
                            Triple(0.24f, 0.78f, 2.0f),
                            Triple(0.76f, 0.74f, 2.4f),
                            Triple(0.88f, 0.48f, 1.6f),
                            Triple(0.12f, 0.52f, 1.7f)
                        )
                        flakes.forEach { (fx, fy, rDp) ->
                            drawCircle(
                                color = Color.White.copy(alpha = 0.34f),
                                radius = rDp * density,
                                center = Offset(w * fx, h * fy)
                            )
                        }
                    }

                    val christmasIcon = when {
                        isFavorites -> Icons.Default.CardGiftcard
                        else -> when (abs(playlistId.hashCode()) % 4) {
                            0 -> Icons.Default.Park
                            1 -> Icons.Default.AcUnit
                            2 -> Icons.Default.CardGiftcard
                            else -> Icons.Default.AutoAwesome
                        }
                    }
                    val medallionBorderBrush = if (isMonochrome) {
                        Brush.sweepGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.65f)))
                    } else {
                        Brush.sweepGradient(
                            listOf(
                                Color(0xFFFFE082),
                                Color.White.copy(alpha = 0.9f),
                                Color(0xFFFF8A80),
                                Color(0xFFA5D6A7),
                                Color(0xFFFFE082)
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(iconSize * 1.48f)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.4.dp, medallionBorderBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = christmasIcon,
                            contentDescription = null,
                            tint = if (isMonochrome) Color.White.copy(alpha = 0.95f) else Color(0xFFFFF8E1),
                            modifier = Modifier.size(iconSize)
                        )
                    }

                    // Delicate top-left festive snowflake sparkle accent (when cover is large enough)
                    if (iconSize >= 28.dp) {
                        Icon(
                            imageVector = Icons.Default.AcUnit,
                            contentDescription = null,
                            tint = if (isMonochrome) Color.White.copy(alpha = 0.55f) else Color(0xFFFFE082).copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .size((iconSize * 0.36f).coerceIn(12.dp, 18.dp))
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(iconSize * 1.48f)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFavorites) Icons.Default.Favorite else Icons.Default.LibraryMusic,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.94f),
                            modifier = Modifier.size(iconSize)
                        )
                    }
                }
            }
        }

        if (showGifBadge && isGif && !coverImagePath.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
            ) {
                Text(
                    text = "GIF",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Interactive square rounded cropper for playlist covers (supports static images + animated GIFs).
 */
@Composable
fun PlaylistCoverCropDialog(
    playlistId: String,
    sourceUriOrPath: String,
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onSaved: (storedPath: String, isGif: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customization = theme.getCustomization()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    var isLoading by remember(sourceUriOrPath) { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var isGif by remember(sourceUriOrPath) { mutableStateOf(false) }
    var previewBitmap by remember(sourceUriOrPath) { mutableStateOf<Bitmap?>(null) }
    var sourceWidth by remember(sourceUriOrPath) { mutableFloatStateOf(1f) }
    var sourceHeight by remember(sourceUriOrPath) { mutableFloatStateOf(1f) }
    var loadFailed by remember(sourceUriOrPath) { mutableStateOf(false) }

    var scale by remember(sourceUriOrPath) { mutableFloatStateOf(1f) }
    var normOffsetX by remember(sourceUriOrPath) { mutableFloatStateOf(0f) }
    var normOffsetY by remember(sourceUriOrPath) { mutableFloatStateOf(0f) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(sourceUriOrPath) {
        isLoading = true
        loadFailed = false
        val detectedGif = withContext(Dispatchers.IO) {
            AvatarStorageManager.isGifSource(context, sourceUriOrPath)
        }
        isGif = detectedGif
        if (!detectedGif) {
            val bmp = withContext(Dispatchers.IO) {
                AvatarStorageManager.decodePreviewBitmap(context, sourceUriOrPath, maxDimension = 1024)
            }
            if (bmp != null) {
                previewBitmap = bmp
                sourceWidth = bmp.width.toFloat().coerceAtLeast(1f)
                sourceHeight = bmp.height.toFloat().coerceAtLeast(1f)
            } else {
                loadFailed = true
            }
        }
        isLoading = false
    }

    val vpSide = viewportSize.width.toFloat().coerceAtLeast(1f)
    val baseScale = max(vpSide / sourceWidth, vpSide / sourceHeight)
    val dispW = sourceWidth * baseScale * scale
    val dispH = sourceHeight * baseScale * scale
    val maxPanX = ((dispW - vpSide) / 2f).coerceAtLeast(0f)
    val maxPanY = ((dispH - vpSide) / 2f).coerceAtLeast(0f)
    val translationXPx = normOffsetX * maxPanX
    val translationYPx = normOffsetY * maxPanY

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isGif) Icons.Default.Gif else Icons.Default.Crop,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGif) "Portada GIF animada" else "Recortar portada",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = if (isGif) "Se guardará optimizada dentro de la app" else "Arrastra o pellizca para ajustar el encuadre",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black)
                        .onSizeChanged { viewportSize = it }
                        .then(
                            if (!isGif) {
                                Modifier.pointerInput(sourceWidth, sourceHeight) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                                        val curSide = viewportSize.width.toFloat().coerceAtLeast(1f)
                                        val curBase = max(curSide / sourceWidth, curSide / sourceHeight)
                                        val curMaxX = ((sourceWidth * curBase * newScale - curSide) / 2f).coerceAtLeast(0f)
                                        val curMaxY = ((sourceHeight * curBase * newScale - curSide) / 2f).coerceAtLeast(0f)

                                        val oldMaxX = ((sourceWidth * curBase * scale - curSide) / 2f).coerceAtLeast(0f)
                                        val oldMaxY = ((sourceHeight * curBase * scale - curSide) / 2f).coerceAtLeast(0f)
                                        val nextPxX = (normOffsetX * oldMaxX + pan.x).coerceIn(-curMaxX, curMaxX)
                                        val nextPxY = (normOffsetY * oldMaxY + pan.y).coerceIn(-curMaxY, curMaxY)

                                        scale = newScale
                                        normOffsetX = if (curMaxX > 0.5f) (nextPxX / curMaxX).coerceIn(-1f, 1f) else 0f
                                        normOffsetY = if (curMaxY > 0.5f) (nextPxY / curMaxY).coerceIn(-1f, 1f) else 0f
                                    }
                                }
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(
                                color = theme.primaryColor,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        loadFailed -> {
                            Text(
                                text = "No se pudo cargar la imagen",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = theme.textColorSecondary
                            )
                        }
                        isGif -> {
                            LoopingGifView(
                                sourceUriOrPath = sourceUriOrPath,
                                maxDimension = 420,
                                isMonochrome = isMonochrome,
                                contentDescription = "Vista previa GIF de portada",
                                onIntrinsicSizeKnown = { w, h ->
                                    sourceWidth = w
                                    sourceHeight = h
                                },
                                onLoadFailed = { loadFailed = true },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        previewBitmap != null -> {
                            Image(
                                bitmap = previewBitmap!!.asImageBitmap(),
                                contentDescription = "Vista previa de portada",
                                contentScale = ContentScale.Crop,
                                colorFilter = if (isMonochrome) {
                                    ColorFilter.colorMatrix(
                                        androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }
                                    )
                                } else null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = translationXPx
                                        translationY = translationYPx
                                    }
                            )
                        }
                    }

                    // Rounded square crop frame & subtle rule-of-thirds guides
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val inset = 2.dp.toPx()
                        val cornerPx = 20.dp.toPx()
                        val rect = Rect(inset, inset, size.width - inset, size.height - inset)
                        val maskPath = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(Rect(0f, 0f, size.width, size.height))
                            addRoundRect(RoundRect(rect, CornerRadius(cornerPx, cornerPx)))
                        }
                        drawPath(maskPath, color = Color.Black.copy(alpha = 0.45f))

                        if (!isGif) {
                            val gridColor = Color.White.copy(alpha = 0.22f)
                            val thirdW = size.width / 3f
                            val thirdH = size.height / 3f
                            drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth = 1f)
                            drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokeWidth = 1f)
                            drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth = 1f)
                            drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokeWidth = 1f)
                        }

                        drawRoundRect(
                            color = theme.primaryColor,
                            topLeft = Offset(inset, inset),
                            size = androidx.compose.ui.geometry.Size(rect.width, rect.height),
                            cornerRadius = CornerRadius(cornerPx, cornerPx),
                            style = Stroke(width = 2.2.dp.toPx())
                        )
                    }
                }

                if (!isGif) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Zoom ${(scale * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary
                            )
                            TextButton(
                                onClick = {
                                    scale = 1f
                                    normOffsetX = 0f
                                    normOffsetY = 0f
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    tint = theme.primaryColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Centrar",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.primaryColor
                                )
                            }
                        }

                        Slider(
                            value = scale,
                            onValueChange = { nextScale ->
                                scale = nextScale
                                normOffsetX = normOffsetX.coerceIn(-1f, 1f)
                                normOffsetY = normOffsetY.coerceIn(-1f, 1f)
                            },
                            valueRange = 1f..3.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = theme.primaryColor,
                                activeTrackColor = theme.primaryColor,
                                inactiveTrackColor = theme.textColorSecondary.copy(alpha = 0.3f)
                            )
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = theme.surfaceColor.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = if (isGif) {
                            "El GIF se guardará dentro de la app con encuadre centrado y animación fluida."
                        } else {
                            "Se guardará recortada en 640×640 WebP dentro de la app para cargar al instante."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isLoading && !loadFailed && !isSaving,
                onClick = {
                    isSaving = true
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            AvatarStorageManager.savePlaylistCover(
                                context = context,
                                playlistId = playlistId,
                                sourceUriOrPath = sourceUriOrPath,
                                scale = scale,
                                normOffsetX = normOffsetX,
                                normOffsetY = normOffsetY
                            )
                        }
                        isSaving = false
                        if (saved != null) {
                            onSaved(saved.storedPath, saved.isGif)
                        } else {
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.primaryColor,
                    contentColor = onPrimaryColor
                )
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = onPrimaryColor
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardando...", fontFamily = customization.fontFamily, fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = if (isGif) "Usar GIF" else "Aplicar portada",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        )
                    )
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Cancelar", fontFamily = customization.fontFamily, color = theme.textColorSecondary)
            }
        }
    )
}

/**
 * Unified Create & Edit Playlist Studio Dialog:
 * Allows setting custom cover image/GIF (with cropper), title, description, and ambient color gradient.
 */
@Composable
fun PlaylistEditorDialog(
    existingPlaylist: Playlist?,
    theme: PlayerThemeOption,
    initialName: String = "",
    initialDescription: String = "",
    sourceBannerText: String? = null,
    onDismiss: () -> Unit,
    onSave: (id: String, name: String, description: String, gradient: List<Color>, coverImagePath: String?) -> Unit
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    val isEditing = existingPlaylist != null
    val workingId = remember(existingPlaylist?.id) {
        existingPlaylist?.id ?: UUID.randomUUID().toString()
    }
    val initialCoverPath = existingPlaylist?.coverImagePath

    var name by remember(existingPlaylist?.id, initialName) { mutableStateOf(existingPlaylist?.name ?: initialName) }
    var description by remember(existingPlaylist?.id, initialDescription) { mutableStateOf(existingPlaylist?.description ?: initialDescription) }
    var draftCoverPath by remember(existingPlaylist?.id) { mutableStateOf(existingPlaylist?.coverImagePath) }
    var pendingCropSource by remember { mutableStateOf<String?>(null) }

    val initialGradientIndex = remember(existingPlaylist?.id) {
        val existingFirst = existingPlaylist?.gradientColors?.firstOrNull()
        val match = if (existingFirst != null) {
            PlaylistGradientPresets.indexOfFirst { it.firstOrNull() == existingFirst }
        } else -1
        if (match >= 0) match else 0
    }
    var selectedGradientIndex by remember(existingPlaylist?.id) { mutableIntStateOf(initialGradientIndex) }

    val activeGradient = PlaylistGradientPresets.getOrElse(selectedGradientIndex) {
        existingPlaylist?.gradientColors ?: PlaylistGradientPresets[0]
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCropSource = uri.toString()
        }
    }

    val handleCancel = {
        if (draftCoverPath != null && draftCoverPath != initialCoverPath) {
            AvatarStorageManager.deletePlaylistCover(draftCoverPath)
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = handleCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            shape = RoundedCornerShape(26.dp),
            color = theme.cardContainerColor,
            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.28f)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEditing) "Editar Playlist" else "Nueva Playlist",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                        Text(
                            text = "Personaliza portada, nombre y estilo visual",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary
                        )
                    }
                    IconButton(
                        onClick = handleCancel,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(theme.surfaceColor.copy(alpha = 0.7f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = theme.textColorSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (!sourceBannerText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = theme.primaryColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.36f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = sourceBannerText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.primaryColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Cover Art Studio Box
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        PlaylistCoverArtwork(
                            coverImagePath = draftCoverPath,
                            gradientColors = activeGradient,
                            isFavorites = workingId == "favorites",
                            theme = theme,
                            cornerRadius = 22.dp,
                            iconSize = 44.dp,
                            showGifBadge = true,
                            playlistId = workingId,
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(12.dp, RoundedCornerShape(22.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(theme.primaryColor)
                                .border(2.dp, theme.cardContainerColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = "Cambiar imagen",
                                tint = onPrimaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = theme.primaryColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = theme.primaryColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (draftCoverPath == null) "Portada / GIF" else "Cambiar foto",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.primaryColor
                                )
                            }
                        }

                        if (!draftCoverPath.isNullOrBlank()) {
                            val isDraftGif = draftCoverPath!!.endsWith(".gif", ignoreCase = true)
                            if (!isDraftGif) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = theme.surfaceColor.copy(alpha = 0.8f),
                                    border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { pendingCropSource = draftCoverPath }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Crop,
                                            contentDescription = null,
                                            tint = theme.textColorPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Recortar",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFF4D67).copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color(0xFFFF4D67).copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        if (draftCoverPath != initialCoverPath) {
                                            AvatarStorageManager.deletePlaylistCover(draftCoverPath)
                                        }
                                        draftCoverPath = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = Color(0xFFFF6B81),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Quitar",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = Color(0xFFFF6B81)
                                    )
                                }
                            }
                        }
                    }
                }

                // Name & Description Inputs
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 48) name = it },
                    label = { Text("Nombre de la playlist", fontFamily = customization.fontFamily) },
                    placeholder = { Text("Ej. Noches de Estudio", fontFamily = customization.fontFamily) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = TextStyle(color = theme.textColorPrimary, fontFamily = customization.fontFamily),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.primaryColor,
                        unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.35f),
                        focusedLabelColor = theme.primaryColor,
                        unfocusedLabelColor = theme.textColorSecondary,
                        cursorColor = theme.primaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 110) description = it },
                    label = { Text("Descripción (opcional)", fontFamily = customization.fontFamily) },
                    placeholder = { Text("Escribe una vibra o nota...", fontFamily = customization.fontFamily) },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = TextStyle(color = theme.textColorPrimary, fontFamily = customization.fontFamily),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.primaryColor,
                        unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.35f),
                        focusedLabelColor = theme.primaryColor,
                        unfocusedLabelColor = theme.textColorSecondary,
                        cursorColor = theme.primaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Ambient Gradient Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Color de ambiente",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = if (draftCoverPath != null) {
                            "Ilumina el fondo dentro de tu playlist"
                        } else {
                            "Se usa en la portada y en el fondo ambiental"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PlaylistGradientPresets.forEachIndexed { index, gradient ->
                            val isSelected = index == selectedGradientIndex
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(gradient))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable { selectedGradientIndex = index },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = handleCancel,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Cancelar",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorSecondary
                        )
                    }

                    Button(
                        onClick = {
                            val trimmedName = name.trim()
                            if (trimmedName.isNotEmpty()) {
                                if (initialCoverPath != null && initialCoverPath != draftCoverPath) {
                                    AvatarStorageManager.deletePlaylistCover(initialCoverPath)
                                }
                                onSave(
                                    workingId,
                                    trimmedName,
                                    description.trim(),
                                    activeGradient,
                                    draftCoverPath
                                )
                            }
                        },
                        enabled = name.trim().isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.primaryColor,
                            contentColor = onPrimaryColor
                        ),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = if (isEditing) "Guardar cambios" else "Crear playlist",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            )
                        )
                    }
                }
            }
        }
    }

    pendingCropSource?.let { source ->
        PlaylistCoverCropDialog(
            playlistId = workingId,
            sourceUriOrPath = source,
            theme = theme,
            onDismiss = { pendingCropSource = null },
            onSaved = { storedPath, _ ->
                if (draftCoverPath != null && draftCoverPath != initialCoverPath && draftCoverPath != storedPath) {
                    AvatarStorageManager.deletePlaylistCover(draftCoverPath)
                }
                draftCoverPath = storedPath
                pendingCropSource = null
            }
        )
    }
}

/**
 * Confirmation dialog before deleting a playlist.
 */
@Composable
fun DeletePlaylistConfirmDialog(
    playlist: Playlist,
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val customization = theme.getCustomization()
    val displayName = cleanPlaylistDisplayName(playlist.name, theme)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.cardContainerColor,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF4D67).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = Color(0xFFFF5E78),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "Eliminar playlist",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = theme.surfaceColor.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.16f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlaylistCoverArtwork(
                            playlist = playlist,
                            theme = theme,
                            cornerRadius = 10.dp,
                            iconSize = 20.dp,
                            modifier = Modifier.size(46.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${playlist.songCount} canciones",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                color = theme.textColorSecondary
                            )
                        }
                    }
                }
                Text(
                    text = "¿Seguro que quieres eliminar \"$displayName\"? Tus archivos de música del dispositivo no se borrarán.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE53955),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Eliminar",
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancelar",
                    color = theme.textColorSecondary,
                    fontFamily = customization.fontFamily
                )
            }
        }
    )
}

/**
 * Multi-select modal sheet to quickly add or remove songs from a playlist.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistAddSongsSheet(
    playlist: Playlist,
    allSongs: List<Song>,
    currentSongIds: Set<String>,
    theme: PlayerThemeOption,
    isCensored: Boolean = false,
    onDismiss: () -> Unit,
    onSaveSelection: (Set<String>) -> Unit
) {
    val customization = theme.getCustomization()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    var searchQuery by remember { mutableStateOf("") }
    var showOnlySelected by remember { mutableStateOf(false) }
    var selectedIds by remember(playlist.id, currentSongIds) { mutableStateOf(currentSongIds) }

    val sortedAllSongs = remember(allSongs) {
        allSongs.sortedBy { it.title.lowercase() }
    }
    val queryMatchedSongs = remember(sortedAllSongs, searchQuery, isCensored) {
        if (searchQuery.isBlank() || isCensored) {
            sortedAllSongs
        } else {
            sortedAllSongs.filter { song ->
                song.title.contains(searchQuery, ignoreCase = true) ||
                    song.artist.contains(searchQuery, ignoreCase = true) ||
                    song.album.contains(searchQuery, ignoreCase = true)
            }
        }
    }
    val filteredSongs = if (showOnlySelected) {
        remember(queryMatchedSongs, selectedIds) {
            queryMatchedSongs.filter { selectedIds.contains(it.id) }
        }
    } else {
        queryMatchedSongs
    }

    val displayName = cleanPlaylistDisplayName(playlist.name, theme)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.cardContainerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gestionar canciones",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "$displayName • ${selectedIds.size} seleccionadas",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = theme.textColorSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = if (isCensored) "" else searchQuery,
                onValueChange = { searchQuery = it },
                enabled = !isCensored,
                placeholder = {
                    Text(
                        text = if (isCensored) "Búsqueda oculta en Modo Misterio" else "Buscar canción o artista...",
                        fontFamily = customization.fontFamily,
                        color = theme.textColorSecondary
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = theme.textColorSecondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty() && !isCensored) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar", tint = theme.textColorSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = TextStyle(color = theme.textColorPrimary, fontFamily = customization.fontFamily),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.primaryColor,
                    unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.3f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showOnlySelected,
                    onClick = { showOnlySelected = false },
                    label = { Text("Todas (${allSongs.size})", fontFamily = customization.fontFamily) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = theme.primaryColor.copy(alpha = 0.2f),
                        selectedLabelColor = theme.primaryColor
                    )
                )
                FilterChip(
                    selected = showOnlySelected,
                    onClick = { showOnlySelected = true },
                    label = { Text("En la lista (${selectedIds.size})", fontFamily = customization.fontFamily) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = theme.primaryColor.copy(alpha = 0.2f),
                        selectedLabelColor = theme.primaryColor
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredSongs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (allSongs.isEmpty()) "No se encontraron canciones en tu biblioteca" else "Sin resultados",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredSongs, key = { it.id }) { song ->
                        val isChecked = selectedIds.contains(song.id)
                        val rowGradient = if (theme == PlayerThemeOption.MICHX_MONOCHROME) {
                            listOf(Color(0xFF454545), Color(0xFF1C1C1C))
                        } else song.gradientColors

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedIds = if (isChecked) {
                                        selectedIds - song.id
                                    } else {
                                        selectedIds + song.id
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isChecked) theme.primaryColor.copy(alpha = 0.14f) else theme.surfaceColor.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (isChecked) theme.primaryColor.copy(alpha = 0.45f) else Color.Transparent
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(rowGradient)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (song.isOnline && !song.artworkUrl.isNullOrBlank() && !isCensored) {
                                        RemoteTrackArtwork(
                                            artworkUrl = song.artworkUrl,
                                            theme = theme,
                                            size = 40.dp,
                                            cornerRadius = 10.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (song.isOnline) Icons.Default.CloudQueue else Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (isCensored) "Canción Sorpresa" else song.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (song.isOnline && !isCensored) {
                                            OnlinePlaylistBadgePill(theme = theme, compact = true)
                                        }
                                    }
                                    Text(
                                        text = if (isCensored) {
                                            "??? • MISTERIO"
                                        } else if (song.isOnline) {
                                            val sourceTag = song.onlineSourceLabel?.takeIf { it.isNotBlank() } ?: "ONLINE"
                                            if (song.durationSeconds > 0) "${song.artist} • $sourceTag • ${song.formatTime(song.durationSeconds)}" else "${song.artist} • $sourceTag"
                                        } else {
                                            "${song.artist} • ${song.formatTime(song.durationSeconds)}"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                        color = theme.textColorSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (isChecked) theme.primaryColor else Color.Transparent)
                                        .border(
                                            width = 1.6.dp,
                                            color = if (isChecked) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChecked) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = onPrimaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { onSaveSelection(selectedIds) },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.primaryColor,
                    contentColor = onPrimaryColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "Guardar canciones (${selectedIds.size})",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    )
                )
            }
        }
    }
}

/**
 * Flagship Playlist Detail Screen:
 * Full-bleed dynamic ambient backdrop, large hero artwork, metadata pills, play/shuffle/add controls,
 * quick edit & delete actions, sleek glass track rows with remove action, and polished empty state.
 */
@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    songs: List<Song>,
    isPlaying: Boolean,
    currentPositionSeconds: Int,
    positionSecondsFlow: StateFlow<Int>? = null,
    theme: PlayerThemeOption,
    sortMode: SongSortMode = SongSortMode.ALPHABETICAL,
    activeCurrentSong: Song? = null,
    onBackClick: () -> Unit,
    onSongSelect: (Song) -> Unit,
    onShufflePlayClick: (List<Song>) -> Unit,
    onEditPlaylistClick: () -> Unit,
    onDeletePlaylistClick: () -> Unit,
    onAddSongsClick: () -> Unit,
    onRemoveSongClick: (Song) -> Unit,
    onPlayPauseToggle: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onMiniPlayerClick: () -> Unit = {},
    onSongLongClick: (Song) -> Unit = {},
    onCycleSortMode: () -> Unit = {}
) {
    val customization = theme.getCustomization()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val isCensored = (sortMode == SongSortMode.MYSTERY)
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    var shuffleSeed by remember(songs, sortMode) {
        mutableStateOf(
            if (sortMode == SongSortMode.RANDOM_SHUFFLE || sortMode == SongSortMode.MYSTERY) {
                songs.shuffled()
            } else null
        )
    }

    val displaySongs = remember(songs, sortMode, shuffleSeed) {
        when (sortMode) {
            SongSortMode.ALPHABETICAL -> songs.sortedBy { it.title.lowercase() }
            SongSortMode.REVERSE_ALPHABETICAL -> songs.sortedByDescending { it.title.lowercase() }
            SongSortMode.RANDOM_SHUFFLE,
            SongSortMode.MYSTERY -> shuffleSeed ?: songs.shuffled()
        }
    }

    val displayTitle = remember(playlist.name, theme) {
        cleanPlaylistDisplayName(playlist.name, theme)
    }
    val onlineSongsCount = remember(songs) { songs.count { it.isOnline } }
    val totalDurationLabel = remember(songs) { formatPlaylistTotalDuration(songs) }
    val hasActiveSong = activeCurrentSong != null && activeCurrentSong.id.isNotBlank() && activeCurrentSong.id != "default"
    val isPlayingFromThisPlaylist = isPlaying && activeCurrentSong != null && songs.any { it.id == activeCurrentSong.id }

    val listState = rememberLazyListState()
    val showCollapsedTitle by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 340
        }
    }
    val topBarBg by animateColorAsState(
        targetValue = if (showCollapsedTitle) theme.surfaceColor.copy(alpha = 0.92f) else Color.Transparent,
        animationSpec = tween(220),
        label = "playlistTopBarBg"
    )

    var showOverflowMenu by remember { mutableStateOf(false) }

    val ambientColors = remember(playlist.gradientColors, isMonochrome, theme) {
        if (isMonochrome) {
            listOf(Color(0xFF4C4C4C).copy(alpha = 0.5f), Color(0xFF1A1A1A).copy(alpha = 0.22f), Color.Transparent)
        } else {
            val c1 = playlist.gradientColors.firstOrNull() ?: theme.primaryColor
            val c2 = playlist.gradientColors.lastOrNull() ?: theme.primaryColor
            listOf(c1.copy(alpha = 0.56f), c2.copy(alpha = 0.24f), Color.Transparent)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = theme.surfaceColor.copy(alpha = 1f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SpecialThemeBackgroundOverlay(theme = theme)

            // Ambient Top Gradient Aura matching playlist color identity
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
                    .background(Brush.verticalGradient(ambientColors))
            )

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = theme.surfaceColor.copy(alpha = 0.92f),
            bottomBar = {
                if (hasActiveSong) {
                    MiniPlayer(
                        song = activeCurrentSong,
                        isPlaying = isPlaying,
                        currentSeconds = currentPositionSeconds,
                        positionSecondsFlow = positionSecondsFlow,
                        theme = theme,
                        isCensored = isCensored,
                        onPlayPauseClick = onPlayPauseToggle,
                        onNextClick = onNextClick,
                        onClick = onMiniPlayerClick
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 86.dp, bottom = 28.dp)
                ) {
                    // ── Hero Cover + Metadata + Primary Controls ─────────────────────
                    item(key = "playlist_hero") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.height(6.dp))

                            // Large Elevated Rounded Artwork
                            Box(
                                modifier = Modifier
                                    .size(204.dp)
                                    .clickable { onEditPlaylistClick() }
                            ) {
                                PlaylistCoverArtwork(
                                    playlist = playlist,
                                    theme = theme,
                                    cornerRadius = 26.dp,
                                    iconSize = 62.dp,
                                    showGifBadge = true,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .shadow(
                                            elevation = 20.dp,
                                            shape = RoundedCornerShape(26.dp),
                                            ambientColor = (playlist.gradientColors.firstOrNull() ?: theme.primaryColor),
                                            spotColor = (playlist.gradientColors.firstOrNull() ?: theme.primaryColor)
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = Color.White.copy(alpha = 0.24f),
                                            shape = RoundedCornerShape(26.dp)
                                        )
                                )

                                // Subtle quick-edit badge on artwork corner
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp),
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.62f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Editar portada",
                                        tint = Color.White,
                                        modifier = Modifier
                                            .padding(7.dp)
                                            .size(15.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Category micro-badge (+ Online indicator when at least 1 song is online)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = theme.primaryColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.34f))
                                ) {
                                    Text(
                                        text = if (playlist.id == "favorites") "FAVORITAS" else "PLAYLIST PERSONAL",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.1.sp,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.primaryColor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                                if (onlineSongsCount > 0) {
                                    OnlinePlaylistBadgePill(
                                        theme = theme,
                                        onlineCount = onlineSongsCount
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Playlist Title
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (playlist.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = playlist.description,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Metadata Stats Pill
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = theme.cardContainerColor.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = theme.primaryColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (songs.size == 1) "1 canción" else "${songs.size} canciones",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary
                                        )
                                    }
                                    if (onlineSongsCount > 0) {
                                        Text("•", color = theme.textColorSecondary)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CloudQueue,
                                                contentDescription = null,
                                                tint = if (isMonochrome) theme.textColorPrimary else Color(0xFF00D4FF),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "$onlineSongsCount online",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (isMonochrome) theme.textColorPrimary else Color(0xFF00D4FF)
                                            )
                                        }
                                    }
                                    Text("•", color = theme.textColorSecondary)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = theme.textColorSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = totalDurationLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorSecondary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Primary Playback Row: Play + Shuffle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (isPlayingFromThisPlaylist) {
                                            onPlayPauseToggle()
                                        } else if (displaySongs.isNotEmpty()) {
                                            onSongSelect(displaySongs.first())
                                        }
                                    },
                                    enabled = displaySongs.isNotEmpty(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = theme.primaryColor,
                                        contentColor = onPrimaryColor,
                                        disabledContainerColor = theme.primaryColor.copy(alpha = 0.25f),
                                        disabledContentColor = onPrimaryColor.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingFromThisPlaylist) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isPlayingFromThisPlaylist) "Pausar" else "Reproducir",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        )
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = theme.cardContainerColor.copy(alpha = 0.84f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (displaySongs.isNotEmpty()) theme.primaryColor.copy(alpha = 0.35f)
                                        else theme.textColorSecondary.copy(alpha = 0.16f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(enabled = displaySongs.isNotEmpty()) {
                                            onShufflePlayClick(displaySongs)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shuffle,
                                            contentDescription = null,
                                            tint = if (displaySongs.isNotEmpty()) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.45f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Aleatorio",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = if (displaySongs.isNotEmpty()) theme.textColorPrimary else theme.textColorSecondary.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Secondary Quick Utility Pills: Add Songs • Sort Mode • Edit (hidden for auto Smart Playlists)
                            if (playlist.isSmart) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = theme.primaryColor.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.45f)),
                                        modifier = Modifier.weight(1.4f)
                                    ) {
                                        Text(
                                            text = "✨ Lista Inteligente Automática",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.primaryColor,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                        )
                                    }
                                    PlaylistActionChip(
                                        label = playlistSortShortLabel(sortMode),
                                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                                        accent = if (sortMode != SongSortMode.ALPHABETICAL) theme.primaryColor else theme.textColorPrimary,
                                        theme = theme,
                                        onClick = onCycleSortMode,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PlaylistActionChip(
                                        label = "Añadir",
                                        icon = Icons.Default.Add,
                                        accent = theme.primaryColor,
                                        theme = theme,
                                        onClick = onAddSongsClick,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    PlaylistActionChip(
                                        label = playlistSortShortLabel(sortMode),
                                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                                        accent = if (sortMode != SongSortMode.ALPHABETICAL) theme.primaryColor else theme.textColorPrimary,
                                        theme = theme,
                                        onClick = onCycleSortMode,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PlaylistActionChip(
                                        label = "Editar",
                                        icon = Icons.Default.Edit,
                                        accent = theme.textColorPrimary,
                                        theme = theme,
                                        onClick = onEditPlaylistClick,
                                        modifier = Modifier.weight(0.95f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(22.dp))

                            HorizontalDivider(
                                color = theme.textColorSecondary.copy(alpha = 0.14f),
                                thickness = 1.dp
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Section Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "PISTAS",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.2.sp,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorSecondary
                                )
                                Text(
                                    text = if (songs.size == 1) "1 pista" else "${songs.size} pistas",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.primaryColor
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    // ── Track List or Polished Empty State ────────────────────────────
                    if (displaySongs.isEmpty()) {
                        item(key = "playlist_empty_state") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(22.dp),
                                color = theme.cardContainerColor.copy(alpha = 0.75f),
                                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.22f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 30.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(CircleShape)
                                            .background(theme.primaryColor.copy(alpha = 0.15f))
                                            .border(1.dp, theme.primaryColor.copy(alpha = 0.35f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LibraryMusic,
                                            contentDescription = null,
                                            tint = theme.primaryColor,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                    Text(
                                        text = "Tu playlist está lista",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorPrimary
                                    )
                                    Text(
                                        text = "Agrega canciones de tu biblioteca para empezar a escucharla aquí.",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Button(
                                        onClick = onAddSongsClick,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = theme.primaryColor,
                                            contentColor = onPrimaryColor
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Añadir canciones",
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = displaySongs,
                            key = { _, song -> song.id },
                            contentType = { _, _ -> "playlist_track" }
                        ) { index, song ->
                            val isSelected = song.id == activeCurrentSong?.id
                            PlaylistTrackCard(
                                index = index + 1,
                                song = song,
                                isSelected = isSelected,
                                isPlaying = isPlaying && isSelected,
                                isCensored = isCensored,
                                theme = theme,
                                onClick = { onSongSelect(song) },
                                onLongClick = { onSongLongClick(song) },
                                onRemoveClick = { onRemoveSongClick(song) }
                            )
                        }

                        // Subtle add-more CTA card at bottom so short playlists never feel barren
                        item(key = "playlist_add_more_footer") {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onAddSongsClick() },
                                shape = RoundedCornerShape(16.dp),
                                color = theme.cardContainerColor.copy(alpha = 0.52f),
                                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = theme.primaryColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Añadir más canciones a esta playlist",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.primaryColor
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Floating Glass Top Navigation Bar ─────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(topBarBg)
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.36f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(modifier = Modifier.weight(1f)) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showCollapsedTitle,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(150))
                        ) {
                            Column {
                                Text(
                                    text = displayTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${songs.size} canciones • $totalDurationLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (!playlist.isSmart) {
                    Spacer(modifier = Modifier.width(8.dp))

                    // Direct Edit Glass Button
                    IconButton(
                        onClick = onEditPlaylistClick,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.36f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar playlist",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Overflow Menu (Edit, Manage Songs, Delete)
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.36f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Más opciones",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            containerColor = theme.cardContainerColor
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Editar playlist y portada",
                                        fontFamily = customization.fontFamily,
                                        color = theme.textColorPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null, tint = theme.primaryColor)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onEditPlaylistClick()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Gestionar canciones",
                                        fontFamily = customization.fontFamily,
                                        color = theme.textColorPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = theme.primaryColor)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onAddSongsClick()
                                }
                            )
                            HorizontalDivider(color = theme.textColorSecondary.copy(alpha = 0.14f))
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Eliminar playlist",
                                        fontFamily = customization.fontFamily,
                                        color = Color(0xFFFF5E78),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = Color(0xFFFF5E78))
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onDeletePlaylistClick()
                                }
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun PlaylistActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    theme: PlayerThemeOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    Surface(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = theme.cardContainerColor.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistTrackCard(
    index: Int,
    song: Song,
    isSelected: Boolean,
    isPlaying: Boolean,
    isCensored: Boolean,
    theme: PlayerThemeOption,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onRemoveClick: () -> Unit
) {
    val customization = theme.getCustomization()
    val haptic = LocalHapticFeedback.current
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME

    val displayTitle = if (isCensored) {
        if (isMonochrome) "Canción Sorpresa" else "🎵 Canción Sorpresa"
    } else {
        if (isMonochrome) song.title.replace("🎵", "").trim() else song.title
    }
    val displayArtist = if (isCensored) "??? • MISTERIO" else "${song.artist} • ${song.album}"
    val displayTime = if (isCensored) "??:??" else song.formatTime(song.durationSeconds)
    val songGradient = if (isMonochrome) {
        listOf(Color(0xFF454545), Color(0xFF1C1C1C))
    } else song.gradientColors

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            ),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            if (isMonochrome) Color.White.copy(alpha = 0.16f) else theme.primaryColor.copy(alpha = 0.18f)
        } else {
            theme.cardContainerColor.copy(alpha = 0.62f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) {
                if (isMonochrome) Color.White.copy(alpha = 0.45f) else theme.primaryColor.copy(alpha = 0.45f)
            } else {
                Color.White.copy(alpha = 0.06f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Track index or animated/active playing emblem
            Box(
                modifier = Modifier.width(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected && isPlaying) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Reproduciendo",
                        tint = theme.primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = index.toString().padStart(2, '0'),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = if (isSelected) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Track square badge (supports remote artwork & external-only online icon)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(songGradient)),
                contentAlignment = Alignment.Center
            ) {
                if (song.isOnline && !song.artworkUrl.isNullOrBlank() && !isCensored) {
                    RemoteTrackArtwork(
                        artworkUrl = song.artworkUrl,
                        theme = theme,
                        size = 44.dp,
                        cornerRadius = 11.dp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.36f))
                    )
                }
                Icon(
                    imageVector = when {
                        song.isExternalOnlyOnline -> Icons.AutoMirrored.Filled.OpenInNew
                        isSelected && isPlaying -> Icons.Default.Pause
                        else -> Icons.Default.PlayArrow
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (song.isExternalOnlyOnline) 19.dp else 22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Title & artist (+ Online pill if track is online)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = if (isSelected) theme.primaryColor else theme.textColorPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (song.isOnline && !isCensored) {
                        val badgeAccent = if (isMonochrome) Color.White else Color(0xFF00D4FF)
                        val sourceLabel = song.onlineSourceLabel?.takeIf { it.isNotBlank() } ?: "ONLINE"
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = badgeAccent.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudQueue,
                                    contentDescription = null,
                                    tint = badgeAccent,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = sourceLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = badgeAccent
                                )
                            }
                        }
                    }
                    Text(
                        text = displayArtist,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = if (song.isExternalOnlyOnline && song.durationSeconds <= 0) "Online" else displayTime,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                color = theme.textColorSecondary
            )

            IconButton(
                onClick = onRemoveClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.RemoveCircleOutline,
                    contentDescription = "Quitar de la playlist",
                    tint = theme.textColorSecondary.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
