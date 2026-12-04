package com.example.rio_player.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.ShuffleMode
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.model.SongSortMode
import com.example.rio_player.ui.theme.getCustomization
import java.text.Normalizer
import java.util.Locale

enum class SearchScope(
    val label: String,
    val labelEn: String,
    val placeholder: String,
    val placeholderEn: String,
    val icon: ImageVector
) {
    ALL("Todo", "All", "Buscar canción, artista, álbum o carpeta...", "Search song, artist, album or folder...", Icons.Default.Tune),
    ARTIST("Artistas", "Artists", "Buscar por artista...", "Search by artist...", Icons.Default.Person),
    SONG("Canciones", "Songs", "Buscar por nombre de canción...", "Search by song title...", Icons.Default.MusicNote),
    ALBUM("Álbumes", "Albums", "Buscar por álbum...", "Search by album...", Icons.Default.Album),
    FOLDER("Carpetas", "Folders", "Buscar por carpeta...", "Search by folder...", Icons.Default.Folder);

    @Composable
    fun localizedLabel(): String = tr(label, labelEn)

    @Composable
    fun localizedPlaceholder(): String = tr(placeholder, placeholderEn)
}

data class SearchArtistGroup(
    val displayName: String,
    val normalizedName: String,
    val songs: List<Song>,
    val totalDurationSeconds: Int,
    val gradientColors: List<Color>
)

private data class SearchFolderGroup(
    val folderName: String,
    val songCount: Int
)

private data class SearchIndexBundle(
    val normalizedSongIndex: List<NormalizedSongIndex>,
    val songIndexById: Map<String, NormalizedSongIndex>,
    val songEffectiveArtists: Map<String, String>,
    val allArtistGroups: List<SearchArtistGroup>,
    val discoverableArtists: List<SearchArtistGroup>,
    val folderGroups: List<SearchFolderGroup>
) {
    companion object {
        val EMPTY = SearchIndexBundle(
            normalizedSongIndex = emptyList(),
            songIndexById = emptyMap(),
            songEffectiveArtists = emptyMap(),
            allArtistGroups = emptyList(),
            discoverableArtists = emptyList(),
            folderGroups = emptyList()
        )
    }
}

private data class NormalizedSongIndex(
    val song: Song,
    val titleLower: String,
    val titleNorm: String,
    val artistNorm: String,
    val effArtist: String,
    val effArtistNorm: String,
    val albumNorm: String,
    val folderNorm: String
)

private val COMBINING_DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
private val WHITESPACE_SPLIT_REGEX = Regex("\\s+")

internal fun normalizeSearchText(raw: String): String {
    if (raw.isBlank()) return ""
    val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
    return COMBINING_DIACRITICS_REGEX.replace(decomposed, "")
        .lowercase(Locale.getDefault())
        .trim()
}

/**
 * Extracts a usable artist name from a Song.
 * Uses the ID3/MediaStore artist when available, and gracefully infers the artist
 * from common filename patterns like "Elvis Presley - Always On My Mind" when untagged.
 */
internal fun resolveEffectiveArtist(song: Song): String {
    val rawArtist = song.artist.trim()
    val rawLower = rawArtist.lowercase(Locale.getDefault())
    val isUnknown = rawArtist.isBlank() ||
        rawLower == "artista desconocido" ||
        rawLower == "<unknown>" ||
        rawLower == "unknown" ||
        rawLower == "unknown artist" ||
        rawLower == "desconocido"

    if (!isUnknown) return rawArtist

    val separators = listOf(" - ", " — ", " – ")
    for (sep in separators) {
        val idx = song.title.indexOf(sep)
        if (idx in 2..48) {
            val candidate = song.title.substring(0, idx).trim()
            if (candidate.length >= 2 && !candidate.all { it.isDigit() }) {
                return candidate
            }
        }
    }
    return "Artista desconocido"
}

private fun formatDurationCompact(totalSeconds: Int): String {
    if (totalSeconds <= 0) return "0 min"
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        minutes > 0 -> "$minutes min"
        else -> "${totalSeconds}s"
    }
}

private fun artistMonogram(name: String): String {
    val parts = name.trim().split(WHITESPACE_SPLIT_REGEX).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "♪"
        parts.size == 1 -> parts[0].take(2).uppercase(Locale.getDefault())
        else -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
    }
}

private fun buildHighlightedAnnotatedString(
    text: String,
    rawQuery: String,
    highlightColor: Color
): AnnotatedString {
    if (rawQuery.isBlank() || text.isBlank()) return AnnotatedString(text)
    val tokens = rawQuery.trim()
        .split(WHITESPACE_SPLIT_REGEX)
        .filter { it.length >= 2 }
        .distinctBy { it.lowercase(Locale.getDefault()) }

    if (tokens.isEmpty()) return AnnotatedString(text)

    val textLower = text.lowercase(Locale.getDefault())
    return buildAnnotatedString {
        append(text)
        tokens.forEach { token ->
            val tokenLower = token.lowercase(Locale.getDefault())
            var startIndex = textLower.indexOf(tokenLower)
            while (startIndex >= 0) {
                val endIndex = (startIndex + tokenLower.length).coerceAtMost(text.length)
                addStyle(
                    style = SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    start = startIndex,
                    end = endIndex
                )
                startIndex = textLower.indexOf(tokenLower, startIndex = endIndex)
            }
        }
    }
}

private fun resolveSearchOnPrimaryColor(theme: PlayerThemeOption): Color {
    return when {
        theme == PlayerThemeOption.GAME_BOY_8BIT -> Color(0xFF9BBC0F)
        theme.primaryColor.luminance() > 0.45f -> Color.Black
        else -> Color.White
    }
}

@Composable
fun SearchContent(
    songs: List<Song>,
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    selectedScope: SearchScope,
    onScopeSelect: (SearchScope) -> Unit,
    activeCurrentSongId: String?,
    activeQueueLabel: String? = null,
    sortMode: SongSortMode = SongSortMode.ALPHABETICAL,
    shuffleMode: ShuffleMode = ShuffleMode.OFF,
    theme: PlayerThemeOption = PlayerThemeOption.KRIX_OTTER_BLUE,
    isPlaying: Boolean = false,
    onCycleSortMode: () -> Unit = {},
    onSelectSortMode: (SongSortMode) -> Unit = {},
    onPlaySearchResult: (song: Song, resultQueue: List<Song>, queueLabel: String?, forceShuffle: ShuffleMode?) -> Unit,
    onResetQueueToLibrary: () -> Unit = {},
    onAddToPlaylistClick: (Song) -> Unit = {},
    onSongLongClick: (Song) -> Unit = {}
) {
    val customization = theme.getCustomization()
    val focusManager = LocalFocusManager.current
    var isSearchFocused by remember { mutableStateOf(false) }

    val isMystery = (sortMode == SongSortMode.MYSTERY || shuffleMode == ShuffleMode.MYSTERY)
    val isMonochrome = (theme == PlayerThemeOption.MICHX_MONOCHROME)
    val isGameBoy = (theme == PlayerThemeOption.GAME_BOY_8BIT)
    val isPixelBox = (isGameBoy || theme == PlayerThemeOption.ANGX_DELTARUNE)
    val onPrimaryColor = remember(theme) { resolveSearchOnPrimaryColor(theme) }

    val searchBarShape = if (isPixelBox) customization.cardShape else RoundedCornerShape(22.dp)
    val pillShape = if (isPixelBox) RoundedCornerShape(4.dp) else RoundedCornerShape(50)
    val cardBorderBaseColor = customization.borderColor ?: theme.primaryColor

    // Pre-normalize & group every song OFF the Main Thread so opening Search causes ZERO frame drops!
    val indexBundle by produceState(initialValue = SearchIndexBundle.EMPTY, songs, theme) {
        value = withContext(Dispatchers.Default) {
            val locale = Locale.getDefault()
            val normalized = songs.map { song ->
                val effArtist = resolveEffectiveArtist(song)
                NormalizedSongIndex(
                    song = song,
                    titleLower = song.title.lowercase(locale),
                    titleNorm = normalizeSearchText(song.title),
                    artistNorm = normalizeSearchText(song.artist),
                    effArtist = effArtist,
                    effArtistNorm = normalizeSearchText(effArtist),
                    albumNorm = normalizeSearchText(song.album),
                    folderNorm = normalizeSearchText(song.folderName)
                )
            }
            val byId = normalized.associateBy { it.song.id }
            val effArtists = normalized.associate { it.song.id to it.effArtist }
            val artists = normalized
                .groupBy { it.effArtistNorm }
                .mapNotNull { (normKey, groupEntries) ->
                    if (normKey.isBlank()) return@mapNotNull null
                    val displayName = groupEntries
                        .groupingBy { it.effArtist }
                        .eachCount()
                        .maxByOrNull { it.value }
                        ?.key ?: "Artista desconocido"
                    val sortedGroupSongs = groupEntries.sortedBy { it.titleLower }.map { it.song }
                    SearchArtistGroup(
                        displayName = displayName,
                        normalizedName = normKey,
                        songs = sortedGroupSongs,
                        totalDurationSeconds = sortedGroupSongs.sumOf { it.durationSeconds.coerceAtLeast(0) },
                        gradientColors = sortedGroupSongs.firstOrNull()?.gradientColors
                            ?: listOf(theme.primaryColor, theme.secondaryColor)
                    )
                }
                .sortedWith(
                    compareBy<SearchArtistGroup> {
                        it.normalizedName == "artista desconocido"
                    }.thenByDescending { it.songs.size }
                        .thenBy { it.normalizedName }
                )
            val knownArtists = artists.filter { it.normalizedName != "artista desconocido" }
            val discoverable = knownArtists.ifEmpty { artists }
            val folders = songs
                .groupBy { it.folderName.ifBlank { "Música" } }
                .map { (name, list) -> SearchFolderGroup(name, list.size) }
                .sortedByDescending { it.songCount }

            SearchIndexBundle(
                normalizedSongIndex = normalized,
                songIndexById = byId,
                songEffectiveArtists = effArtists,
                allArtistGroups = artists,
                discoverableArtists = discoverable,
                folderGroups = folders
            )
        }
    }
    val normalizedSongIndex = indexBundle.normalizedSongIndex
    val songIndexById = indexBundle.songIndexById
    val songEffectiveArtists = indexBundle.songEffectiveArtists
    val allArtistGroups = indexBundle.allArtistGroups
    val discoverableArtists = indexBundle.discoverableArtists
    val folderGroups = indexBundle.folderGroups

    val normalizedQuery = remember(searchQuery) { normalizeSearchText(searchQuery) }
    val queryTokens = remember(normalizedQuery) {
        normalizedQuery.split(WHITESPACE_SPLIT_REGEX).filter { it.isNotBlank() }
    }

    val matchingArtists = remember(discoverableArtists, queryTokens, isMystery) {
        if (isMystery || queryTokens.isEmpty()) {
            emptyList()
        } else {
            discoverableArtists.filter { artist ->
                queryTokens.all { token -> artist.normalizedName.contains(token) }
            }
        }
    }

    // Check if the query focuses on a single clear artist (for the Artist Hero Spotlight Card)
    val spotlightArtist = remember(matchingArtists, normalizedQuery, selectedScope) {
        if (matchingArtists.isEmpty()) null
        else {
            val exact = matchingArtists.firstOrNull { it.normalizedName == normalizedQuery }
            when {
                exact != null -> exact
                selectedScope == SearchScope.ARTIST && matchingArtists.size == 1 -> matchingArtists.first()
                else -> null
            }
        }
    }

    // Filter songs accurately according to query + real SearchScope (O(N) plain substring scan, 0 NFD/Regex!)
    val filteredEntries = remember(normalizedSongIndex, queryTokens, selectedScope, isMystery) {
        if (isMystery || queryTokens.isEmpty()) {
            normalizedSongIndex
        } else {
            normalizedSongIndex.filter { entry ->
                queryTokens.all { token ->
                    when (selectedScope) {
                        SearchScope.ALL ->
                            entry.titleNorm.contains(token) ||
                                entry.artistNorm.contains(token) ||
                                entry.effArtistNorm.contains(token) ||
                                entry.albumNorm.contains(token) ||
                                entry.folderNorm.contains(token)
                        SearchScope.ARTIST ->
                            entry.artistNorm.contains(token) || entry.effArtistNorm.contains(token)
                        SearchScope.SONG ->
                            entry.titleNorm.contains(token)
                        SearchScope.ALBUM ->
                            entry.albumNorm.contains(token)
                        SearchScope.FOLDER ->
                            entry.folderNorm.contains(token)
                    }
                }
            }
        }
    }

    val filteredSongs = remember(filteredEntries) {
        filteredEntries.map { it.song }
    }

    // Stable display ordering (never jumps randomly while typing; honors A-Z / Z-A & relevance with 0 NFD/Regex!)
    val mysterySeed = remember(filteredSongs, isMystery) {
        if (isMystery) filteredSongs.shuffled() else null
    }

    val displaySongs = remember(filteredEntries, filteredSongs, sortMode, normalizedQuery, selectedScope, isMystery, mysterySeed) {
        if (isMystery) {
            mysterySeed ?: filteredSongs
        } else {
            when (sortMode) {
                SongSortMode.REVERSE_ALPHABETICAL ->
                    filteredEntries.sortedByDescending { it.titleLower }.map { it.song }
                else -> {
                    if (normalizedQuery.isBlank()) {
                        filteredEntries.sortedBy { it.titleLower }.map { it.song }
                    } else {
                        filteredEntries.sortedWith(
                            compareBy<NormalizedSongIndex> { entry ->
                                when {
                                    selectedScope == SearchScope.ARTIST && entry.effArtistNorm == normalizedQuery -> 0
                                    entry.effArtistNorm.startsWith(normalizedQuery) -> 1
                                    entry.titleNorm.startsWith(normalizedQuery) -> 2
                                    entry.effArtistNorm.contains(normalizedQuery) -> 3
                                    else -> 4
                                }
                            }.thenBy { it.titleLower }
                        ).map { it.song }
                    }
                }
            }
        }
    }

    val isFilteredQuery = !isMystery && queryTokens.isNotEmpty()
    val resolvedQueueLabel = remember(isFilteredQuery, spotlightArtist, selectedScope, searchQuery) {
        when {
            !isFilteredQuery -> null
            spotlightArtist != null -> "Artista: ${spotlightArtist.displayName}"
            selectedScope == SearchScope.ARTIST -> "Artista: ${searchQuery.trim()}"
            selectedScope == SearchScope.ALBUM -> "Álbum: ${searchQuery.trim()}"
            selectedScope == SearchScope.FOLDER -> "Carpeta: ${searchQuery.trim()}"
            else -> "Búsqueda: \"${searchQuery.trim()}\""
        }
    }

    val animatedBorderColor by animateColorAsState(
        targetValue = when {
            isMystery -> theme.textColorSecondary.copy(alpha = 0.25f)
            isSearchFocused -> theme.primaryColor
            searchQuery.isNotBlank() -> theme.primaryColor.copy(alpha = 0.72f)
            else -> cardBorderBaseColor.copy(alpha = if (isGameBoy) 0.72f else 0.32f)
        },
        animationSpec = tween(220),
        label = "SearchBarBorderColor"
    )
    val animatedBorderWidth by animateDpAsState(
        targetValue = if (isSearchFocused || isPixelBox) 2.dp else 1.25.dp,
        animationSpec = tween(220),
        label = "SearchBarBorderWidth"
    )

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // ═══════════════════════════════════════════════════════════════════
        // PINNED SEARCH CONSOLE HEADER (Always accessible while scrolling)
        // ═══════════════════════════════════════════════════════════════════
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 8.dp)
        ) {
            // Top Title + Stats + Active Queue / Sort Mode Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Buscador",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = if (theme.isSpecialTheme && !isGameBoy) theme.primaryColor else theme.textColorPrimary
                    )
                    Text(
                        text = if (isMystery) {
                            "Modo Misterio • Nombres ocultos"
                        } else {
                            "${songs.size} canciones • ${discoverableArtists.size} artistas"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Quick Sort / Shuffle Mode Pill (synced 100% with player engine!)
                Surface(
                    shape = pillShape,
                    color = if (shuffleMode != ShuffleMode.OFF) {
                        theme.primaryColor.copy(alpha = if (isGameBoy) 0.92f else 0.22f)
                    } else {
                        theme.cardContainerColor.copy(alpha = 0.85f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (shuffleMode != ShuffleMode.OFF) theme.primaryColor
                        else cardBorderBaseColor.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .clip(pillShape)
                        .clickable { onCycleSortMode() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val pillIcon = when (sortMode) {
                            SongSortMode.RANDOM_SHUFFLE -> Icons.Default.Shuffle
                            SongSortMode.MYSTERY -> Icons.AutoMirrored.Filled.HelpOutline
                            else -> Icons.Default.SortByAlpha
                        }
                        val pillTint = when {
                            isGameBoy && shuffleMode != ShuffleMode.OFF -> onPrimaryColor
                            shuffleMode != ShuffleMode.OFF -> theme.primaryColor
                            else -> theme.textColorSecondary
                        }
                        val pillLabel = when (sortMode) {
                            SongSortMode.ALPHABETICAL -> "A-Z"
                            SongSortMode.REVERSE_ALPHABETICAL -> "Z-A"
                            SongSortMode.RANDOM_SHUFFLE -> "Aleatorio"
                            SongSortMode.MYSTERY -> "Misterio"
                        }
                        Icon(
                            imageVector = pillIcon,
                            contentDescription = "Cambiar orden",
                            tint = pillTint,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = pillLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = pillTint
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Elevated Floating Search Studio Bar
            Surface(
                shape = searchBarShape,
                color = theme.cardContainerColor.copy(alpha = if (isGameBoy) 0.96f else 0.88f),
                border = BorderStroke(animatedBorderWidth, animatedBorderColor),
                shadowElevation = if (isSearchFocused && !isPixelBox) 8.dp else 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(if (isPixelBox) RoundedCornerShape(4.dp) else CircleShape)
                            .background(
                                if (isSearchFocused || searchQuery.isNotBlank()) {
                                    theme.primaryColor.copy(alpha = if (isGameBoy) 0.95f else 0.22f)
                                } else {
                                    theme.surfaceColor.copy(alpha = 0.55f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isMystery) Icons.AutoMirrored.Filled.HelpOutline else Icons.Default.Search,
                            contentDescription = null,
                            tint = when {
                                isGameBoy && (isSearchFocused || searchQuery.isNotBlank()) -> onPrimaryColor
                                isSearchFocused || searchQuery.isNotBlank() -> theme.primaryColor
                                else -> theme.textColorSecondary
                            },
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (isMystery || searchQuery.isEmpty()) {
                            Text(
                                text = if (isMystery) {
                                    "Desactiva Modo Misterio para buscar"
                                } else {
                                    selectedScope.localizedPlaceholder()
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorSecondary.copy(alpha = if (isMystery) 0.65f else 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        BasicTextField(
                            value = if (isMystery) "" else searchQuery,
                            onValueChange = { if (!isMystery) onQueryChange(it) },
                            enabled = !isMystery,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = theme.textColorPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = customization.fontFamily
                            ),
                            cursorBrush = SolidColor(theme.primaryColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { focusManager.clearFocus() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isSearchFocused = it.isFocused }
                        )
                    }

                    AnimatedVisibility(
                        visible = !isMystery && searchQuery.isNotEmpty(),
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150))
                    ) {
                        Surface(
                            shape = if (isPixelBox) RoundedCornerShape(4.dp) else CircleShape,
                            color = theme.surfaceColor.copy(alpha = 0.7f),
                            modifier = Modifier
                                .size(30.dp)
                                .clip(if (isPixelBox) RoundedCornerShape(4.dp) else CircleShape)
                                .clickable {
                                    onQueryChange("")
                                    focusManager.clearFocus()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Limpiar búsqueda",
                                    tint = theme.textColorSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Functional Search Scope Selector Pills (replaces broken hardcoded genres!)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SearchScope.entries, key = { it.name }, contentType = { "scope_chip" }) { scope ->
                    val isSelected = selectedScope == scope
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            theme.primaryColor
                        } else {
                            theme.cardContainerColor.copy(alpha = 0.82f)
                        },
                        animationSpec = tween(180),
                        label = "ScopeChipBg"
                    )
                    val contentColor = if (isSelected) onPrimaryColor else theme.textColorPrimary
                    val borderColor = if (isSelected) {
                        theme.primaryColor
                    } else {
                        cardBorderBaseColor.copy(alpha = if (isGameBoy) 0.55f else 0.25f)
                    }

                    Surface(
                        shape = pillShape,
                        color = bgColor,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .clip(pillShape)
                            .clickable(enabled = !isMystery) { onScopeSelect(scope) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = scope.icon,
                                contentDescription = null,
                                tint = if (isSelected) contentColor else theme.primaryColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = scope.localizedLabel(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = contentColor
                            )
                        }
                    }
                }
            }

            // Active Custom Queue Status Strip (shows when a Search/Artist/Playlist queue is active!)
            if (!activeQueueLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = customization.cardShape,
                    color = theme.primaryColor.copy(alpha = if (isGameBoy) 0.22f else 0.14f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cola activa: $activeQueueLabel",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Restaurar",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.primaryColor,
                            modifier = Modifier
                                .clip(pillShape)
                                .clickable { onResetQueueToLibrary() }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // ═══════════════════════════════════════════════════════════════════
        // SCROLLABLE DISCOVERY HUB & SEARCH RESULTS
        // ═══════════════════════════════════════════════════════════════════
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // 1. Mystery Mode Banner
            if (isMystery) {
                item(key = "mystery_banner") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clickable { onSelectSortMode(SongSortMode.ALPHABETICAL) },
                        shape = customization.cardShape,
                        colors = CardDefaults.cardColors(
                            containerColor = theme.primaryColor.copy(alpha = if (isGameBoy) 0.25f else 0.16f)
                        ),
                        border = BorderStroke(1.25.dp, theme.primaryColor.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(if (isPixelBox) RoundedCornerShape(4.dp) else CircleShape)
                                    .background(theme.primaryColor.copy(alpha = 0.24f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = null,
                                    tint = theme.primaryColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Modo Misterio Activo",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorPrimary
                                )
                                Text(
                                    text = "El buscador está oculto para mantener la sorpresa. Toca aquí para desactivarlo.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Artist Discovery Carousel when query is blank
            if (!isMystery && !isFilteredQuery && discoverableArtists.isNotEmpty()) {
                item(key = "discover_artists_section") {
                    Column(modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Explorar por artista",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary
                            )
                            Text(
                                text = "${discoverableArtists.size} disponibles",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(discoverableArtists.take(18), key = { it.normalizedName }) { artist ->
                                SearchArtistDiscoveryCard(
                                    artist = artist,
                                    theme = theme,
                                    onPrimaryColor = onPrimaryColor,
                                    isMonochrome = isMonochrome,
                                    isGameBoy = isGameBoy,
                                    isPixelBox = isPixelBox,
                                    onSelectArtist = {
                                        onScopeSelect(SearchScope.ARTIST)
                                        onQueryChange(artist.displayName)
                                        focusManager.clearFocus()
                                    },
                                    onQuickPlayArtist = {
                                        onScopeSelect(SearchScope.ARTIST)
                                        onQueryChange(artist.displayName)
                                        focusManager.clearFocus()
                                        if (artist.songs.isNotEmpty()) {
                                            onPlaySearchResult(
                                                artist.songs.first(),
                                                artist.songs,
                                                "Artista: ${artist.displayName}",
                                                null
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Quick Folder Strip when query is blank & multiple folders exist
            if (!isMystery && !isFilteredQuery && folderGroups.size > 1) {
                item(key = "discover_folders_section") {
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        Text(
                            text = "Carpetas rápidas",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(folderGroups, key = { it.folderName }) { folder ->
                                Surface(
                                    shape = customization.cardShape,
                                    color = theme.cardContainerColor.copy(alpha = 0.78f),
                                    border = BorderStroke(1.dp, cardBorderBaseColor.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .clip(customization.cardShape)
                                        .clickable {
                                            onScopeSelect(SearchScope.FOLDER)
                                            onQueryChange(folder.folderName)
                                            focusManager.clearFocus()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = theme.primaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = folder.folderName,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 120.dp)
                                        )
                                        Text(
                                            text = "(${folder.songCount})",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Spotlight Artist Hero Card OR Matching Artists Strip when searching
            if (isFilteredQuery && spotlightArtist != null) {
                item(key = "artist_spotlight_${spotlightArtist.normalizedName}") {
                    ArtistSpotlightBanner(
                        artist = spotlightArtist,
                        theme = theme,
                        onPrimaryColor = onPrimaryColor,
                        isMonochrome = isMonochrome,
                        isGameBoy = isGameBoy,
                        isPixelBox = isPixelBox,
                        onPlayAll = {
                            if (spotlightArtist.songs.isNotEmpty()) {
                                onPlaySearchResult(
                                    spotlightArtist.songs.first(),
                                    spotlightArtist.songs,
                                    "Artista: ${spotlightArtist.displayName}",
                                    ShuffleMode.OFF
                                )
                            }
                        },
                        onShuffleAll = {
                            if (spotlightArtist.songs.isNotEmpty()) {
                                onPlaySearchResult(
                                    spotlightArtist.songs.random(),
                                    spotlightArtist.songs,
                                    "Artista: ${spotlightArtist.displayName}",
                                    ShuffleMode.SHUFFLE
                                )
                            }
                        }
                    )
                }
            } else if (isFilteredQuery && matchingArtists.isNotEmpty()) {
                item(key = "matching_artists_strip") {
                    Column(modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)) {
                        Text(
                            text = "Artistas coincidentes (${matchingArtists.size})",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(matchingArtists.take(12), key = { it.normalizedName }) { artist ->
                                Surface(
                                    shape = customization.cardShape,
                                    color = theme.cardContainerColor.copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .clip(customization.cardShape)
                                        .clickable {
                                            onScopeSelect(SearchScope.ARTIST)
                                            onQueryChange(artist.displayName)
                                            focusManager.clearFocus()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(if (isPixelBox) RoundedCornerShape(4.dp) else CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        when {
                                                            isMonochrome -> listOf(Color(0xFF4A4A4A), Color(0xFF1F1F1F))
                                                            isGameBoy -> listOf(Color(0xFF0F380F), Color(0xFF306230))
                                                            else -> artist.gradientColors
                                                        }
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = artistMonogram(artist.displayName),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (isGameBoy) Color(0xFF9BBC0F) else Color.White
                                            )
                                        }

                                        Column(modifier = Modifier.widthIn(max = 135.dp)) {
                                            Text(
                                                text = artist.displayName,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = theme.textColorPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (artist.songs.size == 1) "1 canción" else "${artist.songs.size} canciones",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = theme.textColorSecondary
                                            )
                                        }

                                        Surface(
                                            shape = if (isPixelBox) RoundedCornerShape(4.dp) else CircleShape,
                                            color = theme.primaryColor,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(if (isPixelBox) RoundedCornerShape(4.dp) else CircleShape)
                                                .clickable {
                                                    onScopeSelect(SearchScope.ARTIST)
                                                    onQueryChange(artist.displayName)
                                                    focusManager.clearFocus()
                                                    if (artist.songs.isNotEmpty()) {
                                                        onPlaySearchResult(
                                                            artist.songs.first(),
                                                            artist.songs,
                                                            "Artista: ${artist.displayName}",
                                                            null
                                                        )
                                                    }
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = "Reproducir artista",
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
                }
            }

            // 5. Results Header + Instant Queue Actions (Play All / Shuffle All)
            item(key = "results_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFilteredQuery) {
                                "Resultados (${displaySongs.size})"
                            } else {
                                "Todas las canciones (${displaySongs.size})"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                        if (isFilteredQuery && displaySongs.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = null,
                                    tint = theme.primaryColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (displaySongs.size == 1) {
                                        "Cola automática de 1 canción"
                                    } else {
                                        "Al tocar, la cola serán estos ${displaySongs.size} temas"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.primaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (displaySongs.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Play All in Order
                            Surface(
                                shape = pillShape,
                                color = theme.primaryColor,
                                modifier = Modifier
                                    .clip(pillShape)
                                    .clickable {
                                        onPlaySearchResult(
                                            displaySongs.first(),
                                            displaySongs,
                                            resolvedQueueLabel,
                                            ShuffleMode.OFF
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Reproducir resultados",
                                        tint = onPrimaryColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Todo",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = onPrimaryColor
                                    )
                                }
                            }

                            // Shuffle All Results
                            Surface(
                                shape = pillShape,
                                color = theme.cardContainerColor.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clip(pillShape)
                                    .clickable {
                                        val picked = displaySongs.random()
                                        onPlaySearchResult(
                                            picked,
                                            displaySongs,
                                            resolvedQueueLabel,
                                            ShuffleMode.SHUFFLE
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shuffle,
                                        contentDescription = "Reproducir en aleatorio",
                                        tint = theme.primaryColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Azar",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.primaryColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Empty State when no matches found
            if (displaySongs.isEmpty()) {
                item(key = "empty_search_state") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        shape = customization.cardShape,
                        colors = CardDefaults.cardColors(
                            containerColor = theme.cardContainerColor.copy(alpha = 0.88f)
                        ),
                        border = BorderStroke(1.dp, cardBorderBaseColor.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(if (isPixelBox) RoundedCornerShape(6.dp) else CircleShape)
                                    .background(theme.primaryColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SearchOff,
                                    contentDescription = null,
                                    tint = theme.primaryColor,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    "Sin resultados para \"${searchQuery.trim()}\""
                                } else {
                                    "No hay canciones disponibles"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (selectedScope != SearchScope.ALL && searchQuery.isNotBlank()) {
                                    "Prueba buscar en \"Todo\" o revisa el filtro de ${selectedScope.label.lowercase(Locale.getDefault())}."
                                } else {
                                    "Intenta con otro título, artista, álbum o nombre de carpeta."
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorSecondary,
                                textAlign = TextAlign.Center
                            )
                            if (searchQuery.isNotBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (selectedScope != SearchScope.ALL) {
                                        Button(
                                            onClick = { onScopeSelect(SearchScope.ALL) },
                                            shape = pillShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = theme.primaryColor,
                                                contentColor = onPrimaryColor
                                            )
                                        ) {
                                            Text(
                                                text = "Buscar en Todo",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                )
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = pillShape,
                                        color = theme.surfaceColor.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .clip(pillShape)
                                            .clickable {
                                                onQueryChange("")
                                                onScopeSelect(SearchScope.ALL)
                                            }
                                    ) {
                                        Text(
                                            text = "Limpiar",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Redesigned Search Result Track Cards (tapping ANY song auto-queues ALL displaySongs!)
            itemsIndexed(displaySongs, key = { _, song -> song.id }) { _, song ->
                val isSelected = song.id == activeCurrentSongId
                val effectiveArtist = songEffectiveArtists[song.id] ?: song.artist
                SearchResultTrackCard(
                    song = song,
                    effectiveArtist = effectiveArtist,
                    rawQuery = if (isMystery) "" else searchQuery,
                    isSelected = isSelected,
                    isPlaying = isPlaying && isSelected,
                    isCensored = isMystery,
                    theme = theme,
                    isMonochrome = isMonochrome,
                    isGameBoy = isGameBoy,
                    isPixelBox = isPixelBox,
                    onClick = {
                        onPlaySearchResult(
                            song,
                            displaySongs,
                            resolvedQueueLabel,
                            null
                        )
                    },
                    onLongClick = { onSongLongClick(song) },
                    onAddToPlaylistClick = { onAddToPlaylistClick(song) }
                )
            }
        }
    }
}

@Composable
private fun SearchArtistDiscoveryCard(
    artist: SearchArtistGroup,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    isMonochrome: Boolean,
    isGameBoy: Boolean,
    isPixelBox: Boolean,
    onSelectArtist: () -> Unit,
    onQuickPlayArtist: () -> Unit
) {
    val customization = theme.getCustomization()
    val discGradient = when {
        isMonochrome -> listOf(Color(0xFF4E4E4E), Color(0xFF1A1A1A))
        isGameBoy -> listOf(Color(0xFF0F380F), Color(0xFF306230))
        else -> artist.gradientColors
    }
    val borderColor = (customization.borderColor ?: theme.primaryColor).copy(
        alpha = if (isGameBoy) 0.72f else 0.32f
    )

    Card(
        modifier = Modifier
            .width(146.dp)
            .clickable { onSelectArtist() },
        shape = customization.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = theme.cardContainerColor.copy(alpha = 0.88f)
        ),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Stylized Artist Vinyl / Monogram Avatar
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(if (isPixelBox) RoundedCornerShape(6.dp) else CircleShape)
                        .background(Brush.linearGradient(discGradient))
                        .border(
                            width = 1.5.dp,
                            color = theme.primaryColor.copy(alpha = 0.65f),
                            shape = if (isPixelBox) RoundedCornerShape(6.dp) else CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = artistMonogram(artist.displayName),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = if (isGameBoy) Color(0xFF9BBC0F) else Color.White
                    )
                }

                // 1-Tap Play All Artist Songs Button
                Surface(
                    shape = if (isPixelBox) RoundedCornerShape(4.dp) else CircleShape,
                    color = theme.primaryColor,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(if (isPixelBox) RoundedCornerShape(4.dp) else CircleShape)
                        .clickable { onQuickPlayArtist() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Reproducir ${artist.displayName}",
                            tint = onPrimaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = artist.displayName,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = buildString {
                    append(if (artist.songs.size == 1) "1 tema" else "${artist.songs.size} temas")
                    append(" • ")
                    append(formatDurationCompact(artist.totalDurationSeconds))
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ArtistSpotlightBanner(
    artist: SearchArtistGroup,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    isMonochrome: Boolean,
    isGameBoy: Boolean,
    isPixelBox: Boolean,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit
) {
    val customization = theme.getCustomization()
    val pillShape = if (isPixelBox) RoundedCornerShape(4.dp) else RoundedCornerShape(14.dp)
    val avatarGradient = when {
        isMonochrome -> listOf(Color(0xFF555555), Color(0xFF1A1A1A))
        isGameBoy -> listOf(Color(0xFF0F380F), Color(0xFF306230))
        else -> artist.gradientColors
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = customization.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = theme.cardContainerColor.copy(alpha = 0.92f)
        ),
        border = BorderStroke(1.5.dp, theme.primaryColor.copy(alpha = 0.58f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            theme.primaryColor.copy(alpha = if (isGameBoy) 0.14f else 0.18f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(if (isPixelBox) RoundedCornerShape(6.dp) else CircleShape)
                            .background(Brush.linearGradient(avatarGradient))
                            .border(
                                width = 2.dp,
                                color = theme.primaryColor,
                                shape = if (isPixelBox) RoundedCornerShape(6.dp) else CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = artistMonogram(artist.displayName),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (isGameBoy) Color(0xFF9BBC0F) else Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ARTISTA • COLA COMPLETA",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.primaryColor
                        )
                        Text(
                            text = artist.displayName,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(if (artist.songs.size == 1) "1 canción" else "${artist.songs.size} canciones")
                                append(" • ")
                                append(formatDurationCompact(artist.totalDurationSeconds))
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPlayAll,
                        shape = pillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.primaryColor,
                            contentColor = onPrimaryColor
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reproducir todo",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            )
                        )
                    }

                    Surface(
                        shape = pillShape,
                        color = theme.surfaceColor.copy(alpha = 0.65f),
                        border = BorderStroke(1.25.dp, theme.primaryColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(pillShape)
                            .clickable { onShuffleAll() }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = null,
                                tint = theme.primaryColor,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Aleatorio",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchResultTrackCard(
    song: Song,
    effectiveArtist: String,
    rawQuery: String,
    isSelected: Boolean,
    isPlaying: Boolean,
    isCensored: Boolean,
    theme: PlayerThemeOption,
    isMonochrome: Boolean,
    isGameBoy: Boolean,
    isPixelBox: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onAddToPlaylistClick: () -> Unit
) {
    val customization = theme.getCustomization()
    val haptic = LocalHapticFeedback.current
    val rawTitle = if (isCensored) {
        if (isMonochrome) "Canción Sorpresa" else "🎵 Canción Sorpresa"
    } else {
        if (isMonochrome) song.title.replace("🎵", "").trim() else song.title
    }

    val subtitleText = if (isCensored) {
        "??? • MISTERIO"
    } else {
        val secondaryDetail = song.album
            .takeIf { it.isNotBlank() && !it.equals("Álbum desconocido", ignoreCase = true) && !it.equals(song.folderName, ignoreCase = true) }
            ?: song.folderName
        "$effectiveArtist • $secondaryDetail"
    }
    val displayTime = if (isCensored) "??:??" else song.formatTime(song.durationSeconds)

    val tileGradient = when {
        isMonochrome -> listOf(Color(0xFF454545), Color(0xFF1C1C1C))
        isGameBoy -> listOf(Color(0xFF0F380F), Color(0xFF306230))
        else -> song.gradientColors
    }

    val cardBg = when {
        isSelected && isMonochrome -> Color.White.copy(alpha = 0.2f)
        isSelected && isGameBoy -> Color(0xFF0F380F).copy(alpha = 0.22f)
        isSelected -> theme.primaryColor.copy(alpha = 0.2f)
        else -> theme.cardContainerColor.copy(alpha = if (isGameBoy) 0.72f else 0.56f)
    }

    val cardBorder = when {
        isSelected -> BorderStroke(1.5.dp, theme.primaryColor)
        else -> BorderStroke(
            width = if (isPixelBox) 1.dp else 0.75.dp,
            color = (customization.borderColor ?: theme.textColorSecondary).copy(
                alpha = if (isGameBoy) 0.45f else 0.14f
            )
        )
    }

    val highlightedTitle = remember(rawTitle, rawQuery, theme, isCensored) {
        if (isCensored) AnnotatedString(rawTitle)
        else buildHighlightedAnnotatedString(rawTitle, rawQuery, theme.primaryColor)
    }
    val highlightedSubtitle = remember(subtitleText, rawQuery, theme, isCensored) {
        if (isCensored) AnnotatedString(subtitleText)
        else buildHighlightedAnnotatedString(subtitleText, rawQuery, theme.primaryColor)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(customization.cardShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            ),
        shape = customization.cardShape,
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = cardBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Artwork Tile
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(if (isPixelBox) RoundedCornerShape(4.dp) else RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(tileGradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSelected && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                    contentDescription = if (isSelected && isPlaying) "Reproduciendo" else "Reproducir",
                    tint = if (isGameBoy) Color(0xFF9BBC0F) else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Track Title & Metadata
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = highlightedTitle,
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
                    text = highlightedSubtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Duration Badge
            Text(
                text = displayTime,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = customization.fontFamily
                ),
                color = if (isSelected) theme.primaryColor else theme.textColorSecondary
            )

            IconButton(
                onClick = onAddToPlaylistClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = "Agregar a playlist",
                    tint = theme.textColorSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
