package com.example.rio_player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shuffle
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.data.ListeningStatsSnapshot
import com.example.rio_player.data.ListeningStatsStore
import com.example.rio_player.data.RioAchievementsManager
import com.example.rio_player.data.SongListeningEntry
import com.example.rio_player.data.YearListeningSummary
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.theme.getCustomization
import java.util.Calendar
import kotlin.math.roundToInt

private const val PERIOD_TODAY = -10
private const val PERIOD_THIS_WEEK = -11
private const val PERIOD_THIS_MONTH = -12
private const val PERIOD_ALL_TIME = -1

/**
 * Top Songs & Year-in-Review ("Resumen del Año") main tab screen.
 * Shows total accumulated music listening time right at the top, period selector (Hoy,
 * Esta Semana, Este Mes, Año, Histórico), interactive Year Recap, and ranked Top Songs.
 */
@Composable
fun TopSongsContent(
    statsSnapshot: ListeningStatsSnapshot,
    librarySongs: List<Song>,
    activeCurrentSongId: String?,
    isPlaying: Boolean,
    isCensored: Boolean = false,
    theme: PlayerThemeOption = PlayerThemeOption.KRIX_OTTER_BLUE,
    listeningStatsStore: ListeningStatsStore? = null,
    onOpenTopSong: (song: Song, rankedQueue: List<Song>) -> Unit,
    onShuffleTopSongs: (rankedQueue: List<Song>) -> Unit,
    onSongLongClick: (Song) -> Unit = {},
    onMissingSongTap: (SongListeningEntry) -> Unit = {},
    onClearStatsConfirm: () -> Unit = {}
) {
    LaunchedEffect(listeningStatsStore) {
        listeningStatsStore?.ensureSnapshotFresh()
    }
    val liveSnapshotState = listeningStatsStore?.snapshot?.collectAsState()
    val effectiveSnapshot = liveSnapshotState?.value ?: statsSnapshot

    val customization = theme.getCustomization()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val isGameBoy = theme == PlayerThemeOption.GAME_BOY_8BIT
    val isPixelBox = isGameBoy || theme == PlayerThemeOption.ANGX_DELTARUNE
    val onPrimaryColor = remember(theme) {
        when {
            isGameBoy -> Color(0xFF9BBC0F)
            theme.primaryColor.luminance() > 0.45f -> Color.Black
            else -> Color.White
        }
    }

    val currentCalendar = remember { Calendar.getInstance() }
    val currentYear = remember { currentCalendar.get(Calendar.YEAR) }
    val currentMonth = remember { currentCalendar.get(Calendar.MONTH) }
    val isEndOfYearSeason = remember { currentMonth >= Calendar.NOVEMBER }

    // Bucket time to 1-minute resolution so remember blocks aren't invalidated on every recomposition
    val nowMinuteBucket = remember(effectiveSnapshot) { System.currentTimeMillis() / 60_000L }
    val nowMs = nowMinuteBucket * 60_000L

    val startOfTodayMs = remember(nowMinuteBucket) {
        Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val startOfThisWeekMs = remember(nowMinuteBucket) {
        nowMs - (7L * 24L * 60L * 60L * 1000L)
    }

    val startOfThisMonthMs = remember(nowMinuteBucket) {
        Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val availableYears = remember(effectiveSnapshot.availableYears, currentYear) {
        (effectiveSnapshot.availableYears + currentYear).distinct().sortedDescending()
    }

    // Default to Today filter so daily stats are immediately active
    var selectedPeriod by remember { mutableIntStateOf(PERIOD_TODAY) }
    var showYearRecapSheet by remember { mutableStateOf(false) }

    val selectedYearForRecap = when (selectedPeriod) {
        PERIOD_ALL_TIME, PERIOD_TODAY, PERIOD_THIS_WEEK, PERIOD_THIS_MONTH -> currentYear
        else -> selectedPeriod
    }
    val activeYearSummary: YearListeningSummary? = effectiveSnapshot.yearSummaries[selectedYearForRecap]

    val rankedEntries = remember(effectiveSnapshot, selectedPeriod, startOfTodayMs, startOfThisWeekMs, startOfThisMonthMs) {
        when (selectedPeriod) {
            PERIOD_TODAY -> effectiveSnapshot.allTimeTopSongs.filter { it.lastPlayedAtMs >= startOfTodayMs }
            PERIOD_THIS_WEEK -> effectiveSnapshot.allTimeTopSongs.filter { it.lastPlayedAtMs >= startOfThisWeekMs }
            PERIOD_THIS_MONTH -> effectiveSnapshot.allTimeTopSongs.filter { it.lastPlayedAtMs >= startOfThisMonthMs }
            PERIOD_ALL_TIME -> effectiveSnapshot.allTimeTopSongs
            else -> effectiveSnapshot.yearSummaries[selectedPeriod]?.topSongs ?: emptyList()
        }
    }

    val totalListenMs = remember(rankedEntries, selectedPeriod, effectiveSnapshot, currentYear, currentMonth) {
        when (selectedPeriod) {
            PERIOD_ALL_TIME -> effectiveSnapshot.allTimeTotalListenMs
            PERIOD_THIS_MONTH -> {
                val hasMonthlyStoreData = effectiveSnapshot.yearSummaries.isNotEmpty() ||
                    effectiveSnapshot.calendarDecemberListenMs.isNotEmpty()
                if (hasMonthlyStoreData) {
                    if (currentMonth == Calendar.DECEMBER) {
                        RioAchievementsManager.getDecemberListenMs(effectiveSnapshot, currentYear)
                    } else {
                        effectiveSnapshot.yearSummaries[currentYear]
                            ?.monthlyListenMs
                            ?.getOrElse(currentMonth) { 0L }
                            ?.coerceAtLeast(0L)
                            ?: 0L
                    }
                } else {
                    rankedEntries.sumOf { it.totalListenMs }
                }
            }
            PERIOD_TODAY, PERIOD_THIS_WEEK -> rankedEntries.sumOf { it.totalListenMs }
            else -> effectiveSnapshot.yearSummaries[selectedPeriod]?.totalListenMs ?: 0L
        }
    }

    val totalPlays = remember(rankedEntries, selectedPeriod, effectiveSnapshot) {
        when (selectedPeriod) {
            PERIOD_ALL_TIME -> effectiveSnapshot.allTimeTotalPlays
            PERIOD_TODAY, PERIOD_THIS_WEEK, PERIOD_THIS_MONTH -> rankedEntries.sumOf { it.playCount }
            else -> effectiveSnapshot.yearSummaries[selectedPeriod]?.totalPlays ?: 0
        }
    }

    val cardSubtitleText = when (selectedPeriod) {
        PERIOD_TODAY -> "Registro diario • Hoy"
        PERIOD_THIS_WEEK -> "Registro semanal • Esta semana"
        PERIOD_THIS_MONTH -> "Registro mensual • ${ListeningStatsStore.MONTH_FULL_NAMES[currentCalendar.get(Calendar.MONTH)]}"
        PERIOD_ALL_TIME -> "Acumulado histórico en Rio Player"
        else -> "Registro anual • Año $selectedPeriod"
    }

    // Fast lookup to resolve any historical Top Song entry to its live playable Song in library
    val libraryById = remember(librarySongs) { librarySongs.associateBy { it.id } }
    val libraryByPath = remember(librarySongs) {
        librarySongs.filter { it.filePath.isNotBlank() }.associateBy { it.filePath }
    }
    val libraryByTitle = remember(librarySongs) {
        librarySongs.associateBy { it.title.trim().lowercase() }
    }

    fun resolvePlayableSong(entry: SongListeningEntry): Song? {
        libraryById[entry.songId]?.let { return it }
        if (entry.filePath.isNotBlank()) {
            libraryByPath[entry.filePath]?.let { return it }
        }
        return libraryByTitle[entry.title.trim().lowercase()]
    }

    val playableRankedQueue = remember(rankedEntries, libraryById, libraryByPath, libraryByTitle) {
        rankedEntries.mapNotNull { resolvePlayableSong(it) }.distinctBy { it.id }
    }

    val maxSongListenMs = rankedEntries.firstOrNull()?.totalListenMs?.coerceAtLeast(1L) ?: 1L
    val heroAccentBrush = remember(theme) {
        when (theme) {
            PlayerThemeOption.DEV_KRIS -> Brush.horizontalGradient(
                listOf(Color(0xFF0040D8), Color(0xFF1A75FF), Color(0xFF00E5FF), Color(0xFF7CE8FF))
            )
            PlayerThemeOption.DEV_MICH -> Brush.horizontalGradient(
                listOf(Color(0xFF4A00E0), Color(0xFF7C4DFF), Color(0xFFE040FB), Color(0xFFFF80FF))
            )
            PlayerThemeOption.DEV_TITO -> Brush.horizontalGradient(
                listOf(Color(0xFFC25E8A), Color(0xFFF48FB1), Color(0xFFFFA6C9), Color(0xFFFFD6E8))
            )
            PlayerThemeOption.DEV_JOEL -> Brush.horizontalGradient(
                listOf(Color(0xFF7A0C26), Color(0xFFB8173D), Color(0xFFE5395B), Color(0xFFFF8FA3))
            )
            PlayerThemeOption.MICHX_NEON_PURPLE -> Brush.horizontalGradient(
                listOf(Color(0xFF7C4DFF), Color(0xFFD500F9), Color(0xFF00E5FF))
            )
            PlayerThemeOption.MICHX_MONOCHROME -> Brush.horizontalGradient(
                listOf(Color.White, Color(0xFFBDBDBD), Color.White)
            )
            PlayerThemeOption.GAME_BOY_8BIT -> Brush.horizontalGradient(
                listOf(Color(0xFF0F380F), Color(0xFF306230), Color(0xFF0F380F))
            )
            else -> Brush.horizontalGradient(
                listOf(theme.primaryColor, theme.secondaryColor, theme.primaryColor)
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // 1. TOP HERO CARD: Total Accumulated Listening Time + Year Recap CTA
        item(key = "top_songs_hero") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = if (isPixelBox) customization.cardShape else RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = theme.cardContainerColor.copy(alpha = 0.94f)
                ),
                border = BorderStroke(
                    width = if (isPixelBox) 2.dp else 1.25.dp,
                    brush = heroAccentBrush
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Signature top gradient bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(heroAccentBrush)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(theme.primaryColor.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Headphones,
                                        contentDescription = null,
                                        tint = theme.primaryColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "TIEMPO DE MÚSICA ESCUCHADA",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.0.sp,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.primaryColor
                                    )
                                    Text(
                                        text = cardSubtitleText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Huge Prominent Accumulated Listening Time Counter
                        Text(
                            text = ListeningStatsStore.formatListenDuration(totalListenMs),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Mini KPI pills: Unique Songs • Plays • Top #1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatMiniPill(
                                icon = Icons.Default.MusicNote,
                                label = if (rankedEntries.size == 1) "1 tema" else "${rankedEntries.size} temas",
                                theme = theme,
                                modifier = Modifier.weight(1f)
                            )
                            StatMiniPill(
                                icon = Icons.Default.PlayArrow,
                                label = if (totalPlays == 1) "1 vez" else "$totalPlays veces",
                                theme = theme,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Year-in-Review ("Resumen del Año") CTA Button
                        val hasRecapData = (activeYearSummary?.totalListenMs ?: 0L) > 0L
                        Button(
                            onClick = { showYearRecapSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primaryColor,
                                contentColor = onPrimaryColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isEndOfYearSeason && hasRecapData -> "Ver Resumen del Año $selectedYearForRecap"
                                    hasRecapData -> "Ver Resumen del Año $selectedYearForRecap"
                                    else -> "Resumen del Año $selectedYearForRecap"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Period Selector Chips (Hoy, Esta Semana, Este Mes, Año, Histórico)
        item(key = "top_songs_period_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PeriodChip(
                    label = "Hoy",
                    icon = Icons.Default.Schedule,
                    isSelected = (selectedPeriod == PERIOD_TODAY),
                    theme = theme,
                    onPrimaryColor = onPrimaryColor,
                    onClick = { selectedPeriod = PERIOD_TODAY }
                )
                PeriodChip(
                    label = "Esta Semana",
                    icon = Icons.Default.DateRange,
                    isSelected = (selectedPeriod == PERIOD_THIS_WEEK),
                    theme = theme,
                    onPrimaryColor = onPrimaryColor,
                    onClick = { selectedPeriod = PERIOD_THIS_WEEK }
                )
                PeriodChip(
                    label = "Este Mes",
                    icon = Icons.Default.CalendarMonth,
                    isSelected = (selectedPeriod == PERIOD_THIS_MONTH),
                    theme = theme,
                    onPrimaryColor = onPrimaryColor,
                    onClick = { selectedPeriod = PERIOD_THIS_MONTH }
                )
                availableYears.forEach { year ->
                    PeriodChip(
                        label = "Año $year",
                        icon = Icons.Default.CalendarMonth,
                        isSelected = (selectedPeriod == year),
                        theme = theme,
                        onPrimaryColor = onPrimaryColor,
                        onClick = { selectedPeriod = year }
                    )
                }
                PeriodChip(
                    label = "Histórico",
                    icon = Icons.Default.History,
                    isSelected = (selectedPeriod == PERIOD_ALL_TIME),
                    theme = theme,
                    onPrimaryColor = onPrimaryColor,
                    onClick = { selectedPeriod = PERIOD_ALL_TIME }
                )
            }
        }

        // 3. Section Header + Play Top / Shuffle Top buttons
        item(key = "top_songs_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Top Canciones",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = if (rankedEntries.isEmpty()) {
                            when (selectedPeriod) {
                                PERIOD_TODAY -> "No has escuchado música hoy todavía"
                                PERIOD_THIS_WEEK -> "No has escuchado música esta semana todavía"
                                PERIOD_THIS_MONTH -> "No has escuchado música este mes todavía"
                                PERIOD_ALL_TIME -> "Aún no hay canciones en el historial"
                                else -> "No hay registro de reproducción en el año $selectedPeriod"
                            }
                        } else {
                            "Toca una canción para abrirla y escucharla"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorSecondary
                    )
                }

                if (playableRankedQueue.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = theme.primaryColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onOpenTopSong(playableRankedQueue.first(), playableRankedQueue)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Reproducir Top",
                                    tint = onPrimaryColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Top",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = onPrimaryColor
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = theme.cardContainerColor,
                            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onShuffleTopSongs(playableRankedQueue) }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shuffle,
                                    contentDescription = "Reproducir Top aleatorio",
                                    tint = theme.primaryColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Empty State OR Ranked Top Songs List
        if (rankedEntries.isEmpty()) {
            item(key = "top_songs_empty") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = theme.cardContainerColor.copy(alpha = 0.72f)
                    ),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(theme.primaryColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = theme.primaryColor,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Text(
                            text = "Aún no hay canciones registradas",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Empieza a escuchar tu música y aquí se irá acumulando automáticamente tu tiempo escuchado, tu Top de canciones y tu Resumen del Año.",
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
                items = rankedEntries,
                key = { _, entry -> "${selectedPeriod}_${entry.songId}" }
            ) { index, entry ->
                val resolvedSong = resolvePlayableSong(entry)
                val isSelected = resolvedSong != null && resolvedSong.id == activeCurrentSongId
                val ratio = (entry.totalListenMs.toFloat() / maxSongListenMs.toFloat()).coerceIn(0.04f, 1f)

                TopSongRankCard(
                    rank = index + 1,
                    entry = entry,
                    resolvedSong = resolvedSong,
                    proportionToTop = ratio,
                    isSelected = isSelected,
                    isPlaying = isPlaying && isSelected,
                    isCensored = isCensored,
                    isMonochrome = isMonochrome,
                    isGameBoy = isGameBoy,
                    theme = theme,
                    onClick = {
                        if (resolvedSong != null) {
                            onOpenTopSong(resolvedSong, playableRankedQueue)
                        } else {
                            onMissingSongTap(entry)
                        }
                    },
                    onLongClick = {
                        if (resolvedSong != null) {
                            onSongLongClick(resolvedSong)
                        }
                    }
                )
            }
        }
    }

    // Interactive "Resumen del Año" BottomSheet
    if (showYearRecapSheet) {
        val summary = activeYearSummary ?: YearListeningSummary(
            year = selectedYearForRecap,
            totalListenMs = 0L,
            totalPlays = 0,
            uniqueSongsCount = 0,
            topSongs = emptyList(),
            monthlyListenMs = LongArray(12),
            topArtistName = null,
            topArtistListenMs = 0L
        )
        YearRecapModalSheet(
            summary = summary,
            theme = theme,
            onPrimaryColor = onPrimaryColor,
            resolvePlayableSong = ::resolvePlayableSong,
            onDismiss = { showYearRecapSheet = false },
            onOpenSong = { song ->
                showYearRecapSheet = false
                val queue = summary.topSongs.mapNotNull { resolvePlayableSong(it) }.distinctBy { it.id }
                onOpenTopSong(song, queue.ifEmpty { listOf(song) })
            }
        )
    }
}

@Composable
private fun StatMiniPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    theme: PlayerThemeOption,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = theme.surfaceColor.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = theme.primaryColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PeriodChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    onClick: () -> Unit
) {
    val customization = theme.getCustomization()
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isSelected) theme.primaryColor else theme.cardContainerColor.copy(alpha = 0.72f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.22f)
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) onPrimaryColor else theme.primaryColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontFamily = customization.fontFamily
                ),
                color = if (isSelected) onPrimaryColor else theme.textColorPrimary
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopSongRankCard(
    rank: Int,
    entry: SongListeningEntry,
    resolvedSong: Song?,
    proportionToTop: Float,
    isSelected: Boolean,
    isPlaying: Boolean,
    isCensored: Boolean,
    isMonochrome: Boolean,
    isGameBoy: Boolean,
    theme: PlayerThemeOption,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val customization = theme.getCustomization()
    val haptic = LocalHapticFeedback.current
    val isAvailable = resolvedSong != null

    val medalColor = when (rank) {
        1 -> Color(0xFFFFD54F) // Gold
        2 -> Color(0xFFE0E0E0) // Silver
        3 -> Color(0xFFFFAB91) // Bronze
        else -> theme.textColorSecondary
    }
    val displayTitle = if (isCensored) {
        if (isMonochrome) "Canción Sorpresa" else "🎵 Canción Sorpresa"
    } else {
        val raw = resolvedSong?.title ?: entry.title
        if (isMonochrome) raw.replace("🎵", "").trim() else raw
    }
    val displaySubtitle = if (isCensored) {
        "??? • MISTERIO"
    } else {
        val artist = resolvedSong?.artist ?: entry.artist
        val folder = resolvedSong?.folderName ?: entry.folderName
        if (!isAvailable) "$artist • No disponible en dispositivo" else "$artist • $folder"
    }
    val gradient = when {
        isMonochrome -> listOf(Color(0xFF454545), Color(0xFF1C1C1C))
        isGameBoy -> listOf(Color(0xFF0F380F), Color(0xFF306230))
        resolvedSong != null -> resolvedSong.gradientColors
        else -> listOf(theme.primaryColor.copy(alpha = 0.7f), theme.secondaryColor.copy(alpha = 0.7f))
    }

    val barColor = when {
        rank == 1 && !isMonochrome && !isGameBoy -> Color(0xFFFFD54F)
        else -> theme.primaryColor
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (isAvailable) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                }
            ),
        shape = RoundedCornerShape(16.dp),
        color = when {
            isSelected -> if (isMonochrome) Color.White.copy(alpha = 0.18f) else theme.primaryColor.copy(alpha = 0.20f)
            rank == 1 -> theme.cardContainerColor.copy(alpha = 0.88f)
            else -> theme.cardContainerColor.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            width = if (isSelected || rank == 1) 1.25.dp else 0.8.dp,
            color = when {
                isSelected -> theme.primaryColor.copy(alpha = 0.65f)
                rank == 1 && !isMonochrome -> Color(0xFFFFD54F).copy(alpha = 0.45f)
                else -> Color.White.copy(alpha = 0.08f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank Badge (#1 Gold Trophy, #2 Silver, #3 Bronze, #4+)
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (rank <= 3) medalColor.copy(alpha = 0.18f) else Color.Transparent
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (rank == 1) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "#1",
                        tint = if (isMonochrome) Color.White else medalColor,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = if (rank <= 3 && !isMonochrome) medalColor else theme.textColorSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Artwork Tile
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(gradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSelected && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = if (isGameBoy) Color(0xFF9BBC0F) else Color.White.copy(alpha = if (isAvailable) 1f else 0.5f),
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Title, Subtitle, & Visual Listening Share Bar
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isSelected || rank == 1) FontWeight.ExtraBold else FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = when {
                        isSelected -> theme.primaryColor
                        !isAvailable -> theme.textColorSecondary.copy(alpha = 0.7f)
                        else -> theme.textColorPrimary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = displaySubtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(theme.textColorSecondary.copy(alpha = 0.16f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(proportionToTop)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(barColor.copy(alpha = if (isAvailable) 0.90f else 0.40f))
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Accumulated Listening Time + Play Count
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = theme.primaryColor.copy(alpha = 0.15f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = ListeningStatsStore.formatCompactDuration(entry.totalListenMs),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.primaryColor
                        )
                    }
                }
                if (entry.playCount > 0) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (entry.playCount == 1) "1 vez" else "${entry.playCount} veces",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorSecondary
                    )
                }
            }
        }
    }
}

/**
 * Interactive 3-page Year-in-Review ("Resumen del Año") modal sheet showing:
 * 1. Total year listening time + 12-month activity bar chart + peak month
 * 2. #1 Song of the Year spotlight with share of year & instant Play button
 * 3. Top 5 Podium + Favorite Artist of the Year
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YearRecapModalSheet(
    summary: YearListeningSummary,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    resolvePlayableSong: (SongListeningEntry) -> Song?,
    onDismiss: () -> Unit,
    onOpenSong: (Song) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customization = theme.getCustomization()
    var page by remember { mutableIntStateOf(0) }
    val totalPages = 3

    val topSongEntry = summary.topSongs.firstOrNull()
    val topSongPlayable = topSongEntry?.let { resolvePlayableSong(it) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.cardContainerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            // Story Step Progress Indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0 until totalPages) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (i <= page) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.22f)
                            )
                            .clickable { page = i }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Recap Header Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "RESUMEN DEL AÑO ${summary.year}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor
                    )
                }
                Text(
                    text = "${page + 1} / $totalPages",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (summary.totalListenMs <= 0L) {
                // Friendly empty state when no listening data yet for this year
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = theme.surfaceColor.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Headphones,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Tu Resumen ${summary.year} se está preparando",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Escucha tus canciones favoritas y Rio Player guardará automáticamente tu tiempo total, tu canción #1 y tu actividad mes a mes.",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                when (page) {
                    0 -> {
                        // SLIDE 1: Total Year Time + 12-Month Bar Chart
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = theme.surfaceColor.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.30f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "En ${summary.year} escuchaste",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = ListeningStatsStore.formatListenDuration(summary.totalListenMs),
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.primaryColor,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${summary.uniqueSongsCount} canciones distintas • ${summary.totalPlays} reproducciones",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = theme.textColorSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                // 12-Month Mini Activity Bar Chart
                                val maxMonthMs = summary.monthlyListenMs.maxOrNull()?.coerceAtLeast(1L) ?: 1L
                                val peakMonthIdx = summary.peakMonthIndex
                                Text(
                                    text = if (peakMonthIdx in 0..11) {
                                        "Tu mes más musical: ${ListeningStatsStore.MONTH_FULL_NAMES[peakMonthIdx]}"
                                    } else {
                                        "Actividad mensual"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    for (m in 0 until 12) {
                                        val mMs = summary.monthlyListenMs[m]
                                        val frac = if (mMs > 0L) {
                                            (mMs.toFloat() / maxMonthMs.toFloat()).coerceIn(0.10f, 1f)
                                        } else 0.04f
                                        val isPeak = (m == peakMonthIdx && mMs > 0L)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.75f)
                                                    .height((68f * frac).dp)
                                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                    .background(
                                                        when {
                                                            isPeak -> theme.primaryColor
                                                            mMs > 0L -> theme.secondaryColor.copy(alpha = 0.65f)
                                                            else -> theme.textColorSecondary.copy(alpha = 0.16f)
                                                        }
                                                    )
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = ListeningStatsStore.MONTH_SHORT_NAMES[m].take(1),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isPeak) FontWeight.ExtraBold else FontWeight.Normal,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (isPeak) theme.primaryColor else theme.textColorSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // SLIDE 2: #1 Song of the Year Spotlight
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = theme.surfaceColor.copy(alpha = 0.78f),
                            border = BorderStroke(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFD54F).copy(alpha = 0.18f))
                                        .border(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.6f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = Color(0xFFFFD54F),
                                        modifier = Modifier.size(34.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "TU CANCIÓN #1 DE ${summary.year}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.1.sp,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = Color(0xFFFFD54F)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = topSongPlayable?.title ?: topSongEntry?.title ?: "—",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = topSongPlayable?.artist ?: topSongEntry?.artist ?: "Artista desconocido",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                                    color = theme.textColorSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (topSongEntry != null) {
                                    val sharePct = ((topSongEntry.totalListenMs.toDouble() / summary.totalListenMs.coerceAtLeast(1L)) * 100.0)
                                        .roundToInt()
                                        .coerceIn(1, 100)

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = theme.primaryColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "${ListeningStatsStore.formatListenDuration(topSongEntry.totalListenMs)}  •  $sharePct% de tu año",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.primaryColor,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                if (topSongPlayable != null) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = { onOpenSong(topSongPlayable) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = theme.primaryColor,
                                            contentColor = onPrimaryColor
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Abrir y escuchar tu #1",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // SLIDE 3: Top 5 Podium + Top Artist
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = theme.surfaceColor.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.28f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "TU TOP 5 DE ${summary.year}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.0.sp,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.primaryColor
                                )

                                summary.topSongs.take(5).forEachIndexed { idx, entry ->
                                    val playable = resolvePlayableSong(entry)
                                    val rankTint = when (idx) {
                                        0 -> Color(0xFFFFD54F)
                                        1 -> Color(0xFFE0E0E0)
                                        2 -> Color(0xFFFFAB91)
                                        else -> theme.textColorSecondary
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = playable != null) {
                                                if (playable != null) onOpenSong(playable)
                                            }
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Black,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = rankTint,
                                            modifier = Modifier.width(30.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = playable?.title ?: entry.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = theme.textColorPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = playable?.artist ?: entry.artist,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = theme.textColorSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = ListeningStatsStore.formatCompactDuration(entry.totalListenMs),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.primaryColor
                                        )
                                    }
                                }

                                if (!summary.topArtistName.isNullOrBlank()) {
                                    HorizontalDivider(color = theme.textColorSecondary.copy(alpha = 0.16f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(theme.primaryColor.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                tint = theme.primaryColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "ARTISTA MÁS ESCUCHADO",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = theme.textColorSecondary
                                            )
                                            Text(
                                                text = summary.topArtistName,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = theme.textColorPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = ListeningStatsStore.formatCompactDuration(summary.topArtistListenMs),
                                            style = MaterialTheme.typography.labelMedium.copy(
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
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer Navigation Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (page > 0) {
                    TextButton(onClick = { page-- }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = theme.textColorSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Anterior",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary
                        )
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "Cerrar",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary
                        )
                    }
                }

                if (summary.totalListenMs > 0L && page < totalPages - 1) {
                    Button(
                        onClick = { page++ },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.primaryColor,
                            contentColor = onPrimaryColor
                        )
                    ) {
                        Text(
                            text = "Siguiente",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.primaryColor,
                            contentColor = onPrimaryColor
                        )
                    ) {
                        Text(
                            text = "Listo",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
