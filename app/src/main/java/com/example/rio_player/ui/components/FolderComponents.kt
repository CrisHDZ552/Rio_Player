package com.example.rio_player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.rio_player.ui.model.MusicFolder
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Playlist
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.model.SongSortMode
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

fun christmasFolderIconFor(folderId: String): ImageVector {
    return when (abs(folderId.hashCode()) % 4) {
        0 -> Icons.Default.Park
        1 -> Icons.Default.CardGiftcard
        2 -> Icons.Default.AcUnit
        else -> Icons.Default.AutoAwesome
    }
}

/**
 * Reusable Folder Cover Artwork (matches PlaylistCoverArtwork style for Grid & Detail views)
 * with automatic Christmas seasonal icons, snow dots, and festive medallion glow when enabled.
 */
@Composable
fun FolderCoverArtwork(
    folder: MusicFolder,
    theme: PlayerThemeOption,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    iconSize: Dp = 42.dp
) {
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val isGameBoy = theme == PlayerThemeOption.GAME_BOY_8BIT
    val isChristmasFolderActive = LocalChristmasFolderIconsActive.current

    val effectiveGradient = remember(folder.iconColor, isMonochrome, isGameBoy) {
        when {
            isGameBoy -> listOf(Color(0xFF306230), Color(0xFF0F380F))
            isMonochrome -> listOf(Color(0xFF424242), Color(0xFF141414))
            else -> listOf(
                folder.iconColor.copy(alpha = 0.92f),
                Color(
                    red = (folder.iconColor.red * 0.45f).coerceIn(0f, 1f),
                    green = (folder.iconColor.green * 0.45f).coerceIn(0f, 1f),
                    blue = (folder.iconColor.blue * 0.55f).coerceIn(0f, 1f),
                    alpha = 1f
                )
            )
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(effectiveGradient)),
        contentAlignment = Alignment.Center
    ) {
        // Layered studio glow matching PlaylistCoverArtwork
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
                            Color.Black.copy(alpha = 0.30f)
                        )
                    )
                )
        )

        if (isChristmasFolderActive) {
            // Subtle frosted snowfall micro-dots across folder card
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
                    imageVector = christmasFolderIconFor(folder.id),
                    contentDescription = folder.name,
                    tint = when {
                        isGameBoy -> Color(0xFF9BBC0F)
                        isMonochrome -> Color.White.copy(alpha = 0.95f)
                        else -> Color(0xFFFFF8E1)
                    },
                    modifier = Modifier.size(iconSize)
                )
            }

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
                    imageVector = Icons.Default.Folder,
                    contentDescription = folder.name,
                    tint = if (isGameBoy) Color(0xFF9BBC0F) else Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

private fun formatFolderTotalDuration(songs: List<Song>): String {
    val totalSec = songs.sumOf { it.durationSeconds.coerceAtLeast(0) }
    if (totalSec <= 0) return "0 min"
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        minutes > 0 -> "$minutes min"
        else -> "${totalSec}s"
    }
}

private fun folderSortShortLabel(sortMode: SongSortMode): String {
    return when (sortMode) {
        SongSortMode.ALPHABETICAL -> "A-Z"
        SongSortMode.REVERSE_ALPHABETICAL -> "Z-A"
        SongSortMode.RANDOM_SHUFFLE -> "Azar"
        SongSortMode.MYSTERY -> "Misterio"
    }
}

@Composable
fun FolderDetailScreen(
    folder: MusicFolder,
    songs: List<Song>,
    isPlaying: Boolean,
    currentPositionSeconds: Int,
    positionSecondsFlow: StateFlow<Int>? = null,
    theme: PlayerThemeOption,
    sortMode: SongSortMode = SongSortMode.ALPHABETICAL,
    activeCurrentSong: Song? = null,
    onBackClick: () -> Unit,
    onSongSelect: (Song) -> Unit,
    onPlayAllSequentialClick: (List<Song>) -> Unit,
    onShufflePlayClick: (List<Song>) -> Unit,
    onSearchInFolderClick: () -> Unit = {},
    onPlayPauseToggle: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onMiniPlayerClick: () -> Unit = {},
    onAddToPlaylistClick: (Song) -> Unit = {},
    onCopyFolderToPlaylistClick: (List<Song>) -> Unit = {},
    onSongLongClick: (Song) -> Unit = {},
    onCycleSortMode: () -> Unit = {}
) {
    val customization = theme.getCustomization()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val isGameBoy = theme == PlayerThemeOption.GAME_BOY_8BIT
    val isCensored = (sortMode == SongSortMode.MYSTERY)
    val onPrimaryColor = remember(theme) {
        when {
            theme == PlayerThemeOption.GAME_BOY_8BIT -> Color(0xFF9BBC0F)
            theme.primaryColor.luminance() > 0.45f -> Color.Black
            else -> Color.White
        }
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

    val totalDurationLabel = remember(songs) { formatFolderTotalDuration(songs) }
    val sizeLabel = remember(folder.sizeMb) {
        if (folder.sizeMb >= 10.0) "${folder.sizeMb.roundToInt()} MB"
        else "${(folder.sizeMb * 10.0).roundToInt() / 10.0} MB"
    }
    val hasActiveSong = activeCurrentSong != null && activeCurrentSong.id.isNotBlank() && activeCurrentSong.id != "default"
    val isPlayingFromThisFolder = isPlaying && activeCurrentSong != null && songs.any { it.id == activeCurrentSong.id }

    val listState = rememberLazyListState()
    val showCollapsedTitle by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 340
        }
    }
    val topBarBg by animateColorAsState(
        targetValue = if (showCollapsedTitle) theme.surfaceColor.copy(alpha = 0.92f) else Color.Transparent,
        animationSpec = tween(220),
        label = "folderTopBarBg"
    )

    val heroGradient = remember(folder.iconColor, isMonochrome, isGameBoy, theme) {
        when {
            isMonochrome -> listOf(Color(0xFF4C4C4C), Color(0xFF1D1D1D))
            isGameBoy -> listOf(Color(0xFF306230), Color(0xFF0F380F))
            else -> listOf(theme.primaryColor, folder.iconColor)
        }
    }

    val ambientColors = remember(heroGradient, isMonochrome, isGameBoy) {
        when {
            isMonochrome -> listOf(
                Color(0xFF4C4C4C).copy(alpha = 0.5f),
                Color(0xFF1A1A1A).copy(alpha = 0.22f),
                Color.Transparent
            )
            isGameBoy -> listOf(
                Color(0xFF306230).copy(alpha = 0.32f),
                Color(0xFF0F380F).copy(alpha = 0.14f),
                Color.Transparent
            )
            else -> listOf(
                heroGradient.first().copy(alpha = 0.56f),
                heroGradient.last().copy(alpha = 0.24f),
                Color.Transparent
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = theme.surfaceColor.copy(alpha = 1f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SpecialThemeBackgroundOverlay(theme = theme)

            // Ambient Top Gradient Aura matching PlaylistDetailScreen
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
                    // ── Hero Folder Cover + Metadata + Primary Controls ────────────────
                    item(key = "folder_hero") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.height(6.dp))

                            // Large Elevated Rounded Folder Artwork (matches PlaylistDetailScreen 204.dp hero)
                            val isChristmasFolderActive = LocalChristmasFolderIconsActive.current
                            Box(
                                modifier = Modifier
                                    .size(204.dp)
                                    .shadow(
                                        elevation = 20.dp,
                                        shape = RoundedCornerShape(26.dp),
                                        ambientColor = heroGradient.first(),
                                        spotColor = heroGradient.first()
                                    )
                                    .clip(RoundedCornerShape(26.dp))
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isGameBoy) Color(0xFF0F380F) else Color.White.copy(alpha = 0.24f),
                                        shape = RoundedCornerShape(26.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                FolderCoverArtwork(
                                    folder = folder,
                                    theme = theme,
                                    cornerRadius = 26.dp,
                                    iconSize = 54.dp,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Subtle size badge in bottom-right corner
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp),
                                    shape = RoundedCornerShape(50),
                                    color = Color.Black.copy(alpha = 0.56f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                                ) {
                                    Text(
                                        text = sizeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Category micro-badge
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = theme.primaryColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.34f))
                            ) {
                                Text(
                                    text = if (isChristmasFolderActive) "CARPETA LOCAL 🎄" else "CARPETA LOCAL",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.1.sp,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.primaryColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Folder Title
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (folder.path.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = folder.path,
                                    style = MaterialTheme.typography.bodySmall.copy(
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
                                    Text("•", color = theme.textColorSecondary)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Storage,
                                            contentDescription = null,
                                            tint = theme.textColorSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = sizeLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorSecondary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Primary Playback Row: Play + Shuffle (matches PlaylistDetailScreen 1:1)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (isPlayingFromThisFolder) {
                                            onPlayPauseToggle()
                                        } else if (displaySongs.isNotEmpty()) {
                                            onPlayAllSequentialClick(displaySongs)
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
                                        imageVector = if (isPlayingFromThisFolder) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isPlayingFromThisFolder) "Pausar" else "Reproducir",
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

                            // Secondary Quick Utility Pills: Sort Mode • Search in Folder
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FolderActionChip(
                                    label = "Orden: ${folderSortShortLabel(sortMode)}",
                                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                                    accent = if (sortMode != SongSortMode.ALPHABETICAL) theme.primaryColor else theme.textColorPrimary,
                                    theme = theme,
                                    onClick = onCycleSortMode,
                                    modifier = Modifier.weight(1f)
                                )
                                FolderActionChip(
                                    label = "Buscar aquí",
                                    icon = Icons.Default.Search,
                                    accent = theme.primaryColor,
                                    theme = theme,
                                    onClick = onSearchInFolderClick,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (displaySongs.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                FolderActionChip(
                                    label = "Copiar carpeta a playlist",
                                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                                    accent = theme.primaryColor,
                                    theme = theme,
                                    onClick = { onCopyFolderToPlaylistClick(displaySongs) },
                                    modifier = Modifier.fillMaxWidth()
                                )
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
                        item(key = "folder_empty_state") {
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
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = theme.primaryColor,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                    Text(
                                        text = "Carpeta vacía",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorPrimary
                                    )
                                    Text(
                                        text = "No se encontraron archivos de audio en esta carpeta.",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = displaySongs,
                            key = { _, song -> song.id },
                            contentType = { _, _ -> "folder_track" }
                        ) { index, song ->
                            val isSelected = song.id == activeCurrentSong?.id
                            FolderTrackCard(
                                index = index + 1,
                                song = song,
                                isSelected = isSelected,
                                isPlaying = isPlaying && isSelected,
                                isCensored = isCensored,
                                theme = theme,
                                onClick = { onSongSelect(song) },
                                onLongClick = { onSongLongClick(song) },
                                onAddToPlaylistClick = { onAddToPlaylistClick(song) }
                            )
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
                                    text = folder.name,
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

                    Spacer(modifier = Modifier.width(8.dp))

                    // Direct Search-in-Folder Glass Button
                    IconButton(
                        onClick = onSearchInFolderClick,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.36f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar en carpeta",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Direct Cycle Sort Glass Button
                    IconButton(
                        onClick = onCycleSortMode,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (sortMode != SongSortMode.ALPHABETICAL) {
                                    theme.primaryColor.copy(alpha = 0.35f)
                                } else {
                                    Color.Black.copy(alpha = 0.36f)
                                }
                            )
                            .border(
                                1.dp,
                                if (sortMode != SongSortMode.ALPHABETICAL) theme.primaryColor.copy(alpha = 0.65f)
                                else Color.White.copy(alpha = 0.16f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = if (sortMode == SongSortMode.RANDOM_SHUFFLE) Icons.Default.Shuffle else Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = "Cambiar orden",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
private fun FolderActionChip(
    label: String,
    icon: ImageVector,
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
private fun FolderTrackCard(
    index: Int,
    song: Song,
    isSelected: Boolean,
    isPlaying: Boolean,
    isCensored: Boolean,
    theme: PlayerThemeOption,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onAddToPlaylistClick: () -> Unit
) {
    val customization = theme.getCustomization()
    val haptic = LocalHapticFeedback.current
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val isGameBoy = theme == PlayerThemeOption.GAME_BOY_8BIT

    val displayTitle = if (isCensored) {
        if (isMonochrome) "Canción Sorpresa" else "🎵 Canción Sorpresa"
    } else {
        if (isMonochrome) song.title.replace("🎵", "").trim() else song.title
    }
    val displayArtist = if (isCensored) "??? • MISTERIO" else "${song.artist} • ${song.album}"
    val displayTime = if (isCensored) "??:??" else song.formatTime(song.durationSeconds)
    val songGradient = when {
        isMonochrome -> listOf(Color(0xFF454545), Color(0xFF1C1C1C))
        isGameBoy -> listOf(Color(0xFF0F380F), Color(0xFF306230))
        else -> song.gradientColors
    }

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
            // Track index or active GraphicEq indicator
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

            // Track square badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(songGradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSelected && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = if (isGameBoy) Color(0xFF9BBC0F) else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Title & artist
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
                Text(
                    text = displayArtist,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = displayTime,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                color = theme.textColorSecondary
            )

            IconButton(
                onClick = onAddToPlaylistClick,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = "Agregar a playlist",
                    tint = theme.textColorSecondary.copy(alpha = 0.78f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

/**
 * Dialog allowing the user to copy all songs from a local [MusicFolder] into either
 * a brand-new customizable playlist (pre-filled with the folder's name & songs)
 * or an existing playlist (skipping duplicates automatically).
 */
@Composable
fun CopyFolderToPlaylistDialog(
    folder: MusicFolder,
    folderSongs: List<Song>,
    existingPlaylists: List<Playlist>,
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onCreateNewPlaylistFromFolder: () -> Unit,
    onCopyIntoExistingPlaylist: (Playlist) -> Unit
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    val tracksLabel = if (folderSongs.size == 1) "1 canción" else "${folderSongs.size} canciones"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = theme.cardContainerColor,
            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.32f)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FolderCoverArtwork(
                        folder = folder,
                        theme = theme,
                        cornerRadius = 12.dp,
                        iconSize = 24.dp,
                        modifier = Modifier.size(48.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Copiar carpeta a playlist",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${folder.name} • $tracksLabel",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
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

                // Primary CTA: Create a new playlist pre-populated from this folder
                Button(
                    onClick = onCreateNewPlaylistFromFolder,
                    enabled = folderSongs.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.primaryColor,
                        contentColor = onPrimaryColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Crear nueva playlist desde esta carpeta",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (existingPlaylists.isNotEmpty() && folderSongs.isNotEmpty()) {
                    HorizontalDivider(color = theme.textColorSecondary.copy(alpha = 0.16f))
                    Text(
                        text = "O AGREGAR A UNA PLAYLIST EXISTENTE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorSecondary
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(minOf(240, existingPlaylists.size * 66).dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(existingPlaylists, key = { it.id }) { playlist ->
                            val alreadyInCount = folderSongs.count { playlist.songIds.contains(it.id) }
                            val toAddCount = (folderSongs.size - alreadyInCount).coerceAtLeast(0)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = theme.surfaceColor.copy(alpha = 0.75f),
                                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.18f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onCopyIntoExistingPlaylist(playlist) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PlaylistCoverArtwork(
                                        playlist = playlist,
                                        theme = theme,
                                        cornerRadius = 10.dp,
                                        iconSize = 20.dp,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (toAddCount == 0) {
                                                "${playlist.songIds.size} temas • Ya tiene todas"
                                            } else {
                                                "${playlist.songIds.size} temas • +$toAddCount nuevas"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                            color = if (toAddCount > 0) theme.primaryColor else theme.textColorSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                        contentDescription = "Copiar aquí",
                                        tint = if (toAddCount > 0) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.45f),
                                        modifier = Modifier.size(20.dp)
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
