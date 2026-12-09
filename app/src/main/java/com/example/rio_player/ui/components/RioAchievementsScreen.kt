package com.example.rio_player.ui.components

import androidx.activity.compose.BackHandler
import com.example.rio_player.data.PlaybackStateStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.R
import com.example.rio_player.data.ListeningStatsSnapshot
import com.example.rio_player.data.LyricsStore
import com.example.rio_player.data.RIO_RPG_LEVEL_TIERS
import com.example.rio_player.data.RioAchievementId
import com.example.rio_player.data.RioAchievementProgress
import com.example.rio_player.data.RioAchievementsManager
import com.example.rio_player.data.RioRpgProgress
import com.example.rio_player.player.AppThemeIconManager
import com.example.rio_player.player.PinnedAppIconOption
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.launch

const val ACHIEVEMENTS_TAB_LEVELS = 0
const val ACHIEVEMENTS_TAB_QUESTS = 1
const val ACHIEVEMENTS_TAB_UNIQUE = 2

enum class AchievementSortOption(val displayName: String, val iconEmoji: String) {
    PROGRESS("Progreso", "📊"),
    NAME_ASC("Nombre (A-Z)", "🔤"),
    NAME_DESC("Nombre (Z-A)", "🔠"),
    RARITY_XP("Rareza (XP)", "💎"),
    REQUIRED_LEVEL("Nivel Requerido", "🎖️"),
    CATEGORY("Categoría", "🏷️")
}

enum class AchievementStatusFilter(val displayName: String, val emoji: String) {
    ALL("Todos", "🌐"),
    CLAIMABLE("Reclamables", "🎁"),
    IN_PROGRESS("En Progreso", "⚡"),
    CLAIMED("Completados", "✅"),
    LOCKED("Bloqueados", "🔒")
}

/**
 * Dedicated standalone window for RPG Levels (Nv.1–Nv.10) & Leveled Achievements,
 * completely separated from Rio Shop and accessible from Sidebar, Home Header, and popups.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RioAchievementsScreen(
    currentTheme: PlayerThemeOption,
    statsSnapshot: ListeningStatsSnapshot,
    playlistsCount: Int,
    favoritesCount: Int,
    initialTab: Int = ACHIEVEMENTS_TAB_QUESTS,
    onApplyTheme: (PlayerThemeOption) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    val customization = currentTheme.getCustomization()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    remember(context) {
        RioAchievementsManager.ensureLoaded(context)
        AppThemeIconManager.ensurePinnedIconLoaded(context)
        true
    }
    val achievementsState by RioAchievementsManager.state.collectAsState()
    val isAdminModeActive by com.example.rio_player.admin.AdminSessionState.isUnlocked.collectAsState()
    val pinnedIcon by AppThemeIconManager.pinnedIconState.collectAsState()
    val liveLyricsCount by LyricsStore.customLyricsCount.collectAsState()
    var showPirateTokenOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        RioAchievementsManager.ensureLoaded(context)
        AppThemeIconManager.ensurePinnedIconLoaded(context)
        LyricsStore.getCustomLyricsSavedCount(context)
    }

    val customLyricsCount = maxOf(
        liveLyricsCount,
        remember(context, achievementsState) { LyricsStore.getCustomLyricsSavedCount(context) }
    )
    val downloadedSongsCount = remember(context, achievementsState) {
        com.example.rio_player.data.DownloaderTasteProfileStore.getInstance(context).getDownloadedTrackCount()
    }
    val stateStore = remember(context) { PlaybackStateStore(context) }
    val hasIncreasedSpeed = remember(context, achievementsState) { stateStore.hasIncreasedPlaybackSpeed() }
    val hasDecreasedSpeed = remember(context, achievementsState) { stateStore.hasDecreasedPlaybackSpeed() }
    val liveSharedSong by PlaybackStateStore.sharedSongFlow.collectAsState()
    val hasSharedSong = liveSharedSong || remember(context, achievementsState) { stateStore.hasSharedSong() }
    val livePlayedTopSongOnDec31 by PlaybackStateStore.playedTopSongOnDec31Flow.collectAsState()
    val hasPlayedTopSongOnDec31 = livePlayedTopSongOnDec31 || remember(context, achievementsState) { stateStore.hasPlayedTopSongOnDec31() }
    val liveReportedBug by PlaybackStateStore.reportedBugFlow.collectAsState()
    val hasReportedBug = liveReportedBug || remember(context, achievementsState) { stateStore.hasReportedBug() }
    val liveFoundPirateToken by PlaybackStateStore.pirateTokenFoundFlow.collectAsState()
    val hasFoundPirateToken = liveFoundPirateToken || remember(context, achievementsState) { stateStore.hasFoundPirateToken() }
    val liveOpenedWrapped by PlaybackStateStore.wrappedOpenedFlow.collectAsState()
    val hasOpenedWrapped = liveOpenedWrapped || remember(context, achievementsState) { stateStore.hasOpenedWrapped() }
    val livePausedAtTwelve by PlaybackStateStore.pausedAtTwelveFlow.collectAsState()
    val hasPausedAtTwelve = livePausedAtTwelve || remember(context, achievementsState) { stateStore.hasPausedAtTwelve() }
    val liveListenedFinalHours by PlaybackStateStore.finalHoursListenedFlow.collectAsState()
    val hasListenedFinalHours = liveListenedFinalHours || remember(context, achievementsState) { stateStore.hasListenedFinalHours() }
    val liveWatchedAd by PlaybackStateStore.adWatchedFlow.collectAsState()
    val hasWatchedAd = liveWatchedAd || remember(context, achievementsState) { stateStore.hasWatchedAd() }
    val liveUnlockedMysteryMode by PlaybackStateStore.mysteryModeUnlockedFlow.collectAsState()
    val hasUnlockedMysteryMode = liveUnlockedMysteryMode || remember(context, achievementsState) { stateStore.hasUnlockedMysteryMode() }
    val liveUsedMysteryInPlaylistOrFolder by PlaybackStateStore.usedMysteryInPlaylistOrFolderFlow.collectAsState()
    val hasUsedMysteryInPlaylistOrFolder = liveUsedMysteryInPlaylistOrFolder || remember(context, achievementsState) { stateStore.hasUsedMysteryInPlaylistOrFolder() }
    val liveChangedUsername by PlaybackStateStore.usernameChangedFlow.collectAsState()
    val hasChangedUsername = liveChangedUsername || remember(context, achievementsState) { stateStore.hasChangedUsername() }
    val liveListenedMexicoIndependence by PlaybackStateStore.mexicoIndependenceListenedFlow.collectAsState()
    val hasListenedMexicoIndependence = liveListenedMexicoIndependence || remember(context, achievementsState) { stateStore.hasListenedMexicoIndependence() }
    val liveShakenToChangeSong by PlaybackStateStore.shakenToChangeSongFlow.collectAsState()
    val hasShakenToChangeSong = liveShakenToChangeSong || remember(context, achievementsState) { stateStore.hasShakenToChangeSong() }
    val liveSearchedOnlyF by PlaybackStateStore.searchedOnlyFFlow.collectAsState()
    val hasSearchedOnlyF = liveSearchedOnlyF || remember(context, achievementsState) { stateStore.hasSearchedOnlyF() }
    val liveCheckedUpdateUpToDate by PlaybackStateStore.checkedUpdateUpToDateFlow.collectAsState()
    val hasCheckedUpdateUpToDate = liveCheckedUpdateUpToDate || remember(context, achievementsState) { stateStore.hasCheckedUpdateUpToDate() }

    val achievementProgressList = remember(statsSnapshot, playlistsCount, favoritesCount, customLyricsCount, downloadedSongsCount, hasIncreasedSpeed, hasDecreasedSpeed, hasSharedSong, hasPlayedTopSongOnDec31, hasReportedBug, hasFoundPirateToken, hasOpenedWrapped, hasPausedAtTwelve, hasListenedFinalHours, hasWatchedAd, hasUnlockedMysteryMode, hasUsedMysteryInPlaylistOrFolder, hasChangedUsername, hasListenedMexicoIndependence, hasShakenToChangeSong, hasSearchedOnlyF, hasCheckedUpdateUpToDate, achievementsState) {
        RioAchievementsManager.evaluateAll(
            snapshot = statsSnapshot,
            playlistsCount = playlistsCount,
            customLyricsCount = customLyricsCount,
            state = achievementsState,
            favoritesCount = favoritesCount,
            downloadedSongsCount = downloadedSongsCount,
            hasIncreasedSpeed = hasIncreasedSpeed,
            hasDecreasedSpeed = hasDecreasedSpeed,
            hasSharedSong = hasSharedSong,
            hasPlayedTopSongOnDec31 = hasPlayedTopSongOnDec31,
            hasReportedBug = hasReportedBug,
            hasFoundPirateToken = hasFoundPirateToken,
            hasOpenedWrapped = hasOpenedWrapped,
            hasPausedAtTwelve = hasPausedAtTwelve,
            hasListenedFinalHours = hasListenedFinalHours,
            hasWatchedAd = hasWatchedAd,
            hasUnlockedMysteryMode = hasUnlockedMysteryMode,
            hasUsedMysteryInPlaylistOrFolder = hasUsedMysteryInPlaylistOrFolder,
            hasChangedUsername = hasChangedUsername,
            hasListenedMexicoIndependence = hasListenedMexicoIndependence,
            hasShakenToChangeSong = hasShakenToChangeSong,
            hasSearchedOnlyF = hasSearchedOnlyF,
            hasCheckedUpdateUpToDate = hasCheckedUpdateUpToDate
        )
    }
    val rpgProgress = remember(achievementsState.claimedBonusXp) {
        RioAchievementsManager.computeRpgProgress(claimedBonusXp = achievementsState.claimedBonusXp)
    }
    val claimableCount = remember(achievementProgressList) {
        achievementProgressList.count { it.isClaimableNow }
    }
    val claimedCount = remember(achievementProgressList) {
        achievementProgressList.count { it.isClaimed }
    }

    var selectedTab by remember { mutableIntStateOf(initialTab) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }

    // Search, Filter and Sort states
    var searchQuery by remember { mutableStateOf("") }
    var selectedSortOption by remember { mutableStateOf(AchievementSortOption.PROGRESS) }
    var selectedStatusFilter by remember { mutableStateOf(AchievementStatusFilter.ALL) }
    var selectedCategoryTag by remember { mutableStateOf("Todas") }

    val inProgressCount = remember(achievementProgressList) {
        achievementProgressList.count { !it.isClaimed && it.isLevelRequirementMet && it.progressFraction < 1f }
    }
    val lockedCount = remember(achievementProgressList) {
        achievementProgressList.count { !it.isLevelRequirementMet }
    }
    val totalAvailableXp = remember(achievementProgressList) {
        achievementProgressList.sumOf { it.achievement.rewardXp.toLong() }
    }
    val earnedXpFromClaimed = remember(achievementProgressList) {
        achievementProgressList.filter { it.isClaimed }.sumOf { it.achievement.rewardXp.toLong() }
    }

    val regularAchievements = remember(achievementProgressList) {
        achievementProgressList.filter { !it.achievement.isUniqueLimited }
    }
    val uniqueAchievements = remember(achievementProgressList) {
        achievementProgressList.filter { it.achievement.isUniqueLimited }
    }
    val regularClaimableCount = remember(regularAchievements) {
        regularAchievements.count { it.isClaimableNow }
    }
    val uniqueClaimableCount = remember(uniqueAchievements) {
        uniqueAchievements.count { it.isClaimableNow }
    }
    val regularClaimedCount = remember(regularAchievements) {
        regularAchievements.count { it.isClaimed }
    }
    val uniqueClaimedCount = remember(uniqueAchievements) {
        uniqueAchievements.count { it.isClaimed }
    }
    val categoriesList = remember(regularAchievements) {
        listOf("Todas") + regularAchievements.map { it.achievement.categoryTag }.distinct().sorted()
    }

    val filteredAndSortedAchievements = remember(
        regularAchievements,
        uniqueAchievements,
        selectedTab,
        searchQuery,
        selectedSortOption,
        selectedStatusFilter,
        selectedCategoryTag
    ) {
        val sourceList = if (selectedTab == ACHIEVEMENTS_TAB_UNIQUE) uniqueAchievements else regularAchievements
        sourceList.filter { item ->
            val matchesSearch = searchQuery.isBlank() ||
                item.achievement.displayTitle(context).contains(searchQuery, ignoreCase = true) ||
                item.achievement.description.contains(searchQuery, ignoreCase = true) ||
                item.achievement.badgeName.contains(searchQuery, ignoreCase = true) ||
                item.achievement.categoryTag.contains(searchQuery, ignoreCase = true)

            val matchesStatus = when (selectedStatusFilter) {
                AchievementStatusFilter.ALL -> true
                AchievementStatusFilter.CLAIMABLE -> item.isClaimableNow
                AchievementStatusFilter.IN_PROGRESS -> !item.isClaimed && item.isLevelRequirementMet && item.progressFraction < 1f
                AchievementStatusFilter.CLAIMED -> item.isClaimed
                AchievementStatusFilter.LOCKED -> !item.isLevelRequirementMet
            }

            val matchesCategory = selectedTab == ACHIEVEMENTS_TAB_UNIQUE ||
                selectedCategoryTag == "Todas" ||
                item.achievement.categoryTag == selectedCategoryTag

            matchesSearch && matchesStatus && matchesCategory
        }.sortedWith { a, b ->
            when (selectedSortOption) {
                AchievementSortOption.PROGRESS -> {
                    val rankA = when {
                        a.isClaimableNow -> 0
                        !a.isClaimed && a.isLevelRequirementMet -> 1
                        a.isClaimed -> 2
                        else -> 3
                    }
                    val rankB = when {
                        b.isClaimableNow -> 0
                        !b.isClaimed && b.isLevelRequirementMet -> 1
                        b.isClaimed -> 2
                        else -> 3
                    }
                    if (rankA != rankB) {
                        rankA.compareTo(rankB)
                    } else if (rankA == 1) {
                        b.progressFraction.compareTo(a.progressFraction)
                    } else {
                        b.achievement.rewardXp.compareTo(a.achievement.rewardXp)
                    }
                }
                AchievementSortOption.NAME_ASC -> a.achievement.displayTitle(context).compareTo(b.achievement.displayTitle(context), ignoreCase = true)
                AchievementSortOption.NAME_DESC -> b.achievement.displayTitle(context).compareTo(a.achievement.displayTitle(context), ignoreCase = true)
                AchievementSortOption.RARITY_XP -> b.achievement.rewardXp.compareTo(a.achievement.rewardXp)
                AchievementSortOption.REQUIRED_LEVEL -> a.achievement.requiredLevel.compareTo(b.achievement.requiredLevel)
                AchievementSortOption.CATEGORY -> a.achievement.categoryTag.compareTo(b.achievement.categoryTag, ignoreCase = true)
            }
        }
    }

    val celebrationQueue = remember { androidx.compose.runtime.mutableStateListOf<RewardCelebrationEvent>() }
    val activeCelebration = celebrationQueue.firstOrNull()
    BackHandler(enabled = activeCelebration != null) {
        if (celebrationQueue.isNotEmpty()) celebrationQueue.removeAt(0)
    }

    val togglePinnedIcon: (PinnedAppIconOption) -> Unit = { option ->
        if (rpgProgress.level < option.requiredLevel) {
            val targetXp = RIO_RPG_LEVEL_TIERS.firstOrNull { it.level == option.requiredLevel }?.requiredTotalXp ?: 700L
            val missing = (targetXp - rpgProgress.totalXp).coerceAtLeast(0L)
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = "🔒 Alcanza el Nivel ${option.requiredLevel} (te faltan $missing XP) para usar ${option.displayName}",
                    duration = SnackbarDuration.Short
                )
            }
        } else if (pinnedIcon == option) {
            AppThemeIconManager.applyCustomPinnedIcon(context, null, currentTheme)
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = "🔄 Ícono y vinilos devueltos a modo automático por tema",
                    duration = SnackbarDuration.Short
                )
            }
        } else {
            AppThemeIconManager.applyCustomPinnedIcon(context, option, currentTheme)
            celebrationQueue.add(RewardCelebrationFactory.forPinnedIconEquipped(option))
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = currentTheme.surfaceColor.copy(alpha = 1f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SpecialThemeBackgroundOverlay(theme = currentTheme)

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = currentTheme.surfaceColor.copy(alpha = 0.92f),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = currentTheme.primaryColor,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Niveles y Logros",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Black,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Volver",
                                    tint = currentTheme.textColorPrimary
                                )
                            }
                        },
                        actions = {
                            Surface(
                                onClick = { selectedTab = ACHIEVEMENTS_TAB_LEVELS },
                                shape = RoundedCornerShape(50),
                                color = currentTheme.primaryColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.65f)),
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = currentTheme.primaryColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Rio Nv.${rpgProgress.level} • ${rpgProgress.totalPoints} RP",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.primaryColor
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = currentTheme.cardContainerColor.copy(alpha = 0.96f)
                        )
                    )
                }
            ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Clean 3-Tab Switcher (Niveles | Logros | Únicos) tinted with active theme
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AchievementsSectionTabButton(
                        icon = Icons.Default.Star,
                        label = "Nv.${rpgProgress.level}",
                        isSelected = selectedTab == ACHIEVEMENTS_TAB_LEVELS,
                        badgeCount = 0,
                        theme = currentTheme,
                        onClick = { selectedTab = ACHIEVEMENTS_TAB_LEVELS },
                        modifier = Modifier.weight(0.75f)
                    )
                    AchievementsSectionTabButton(
                        icon = Icons.Default.EmojiEvents,
                        label = "Logros ($regularClaimedCount/${regularAchievements.size})",
                        isSelected = selectedTab == ACHIEVEMENTS_TAB_QUESTS,
                        badgeCount = regularClaimableCount,
                        theme = currentTheme,
                        onClick = { selectedTab = ACHIEVEMENTS_TAB_QUESTS },
                        modifier = Modifier.weight(1.25f)
                    )
                    AchievementsSectionTabButton(
                        icon = Icons.Default.AutoAwesome,
                        label = "Únicos ($uniqueClaimedCount/${uniqueAchievements.size})",
                        isSelected = selectedTab == ACHIEVEMENTS_TAB_UNIQUE,
                        badgeCount = uniqueClaimableCount,
                        theme = currentTheme,
                        onClick = { selectedTab = ACHIEVEMENTS_TAB_UNIQUE },
                        modifier = Modifier.weight(1.15f)
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (selectedTab == ACHIEVEMENTS_TAB_LEVELS) {
                        item(key = "rpg_hero_card") {
                            StandaloneRpgHeroCard(
                                rpg = rpgProgress,
                                pinnedIcon = pinnedIcon,
                                currentTheme = currentTheme,
                                onToggleNutriaIcon = { togglePinnedIcon(PinnedAppIconOption.NUTRIA_RIVER) },
                                onToggleMichGreenIcon = { togglePinnedIcon(PinnedAppIconOption.MICHX_GREEN) },
                                onClearPinnedIcon = {
                                    AppThemeIconManager.applyCustomPinnedIcon(context, null, currentTheme)
                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(
                                            message = "🔄 Ícono y vinilos devueltos a modo automático",
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                },
                                onApplyRetro64Theme = { onApplyTheme(PlayerThemeOption.NINTENDO_64) },
                                onGoToQuestsClick = { selectedTab = ACHIEVEMENTS_TAB_QUESTS }
                            )
                        }

                        item(key = "rpg_scale_card") {
                            val stateStore = remember(context) { PlaybackStateStore(context) }
                            val isTempAdminUnlocked = remember { stateStore.isTempAdminThemesUnlocked() }
                            val isTempAdminIconsUnlocked = remember { stateStore.isTempAdminIconsUnlocked() }

                            LaunchedEffect(context) {
                                com.example.rio_player.data.HeaderWeatherManager.init(context)
                            }
                            val headerWeatherSettings by com.example.rio_player.data.HeaderWeatherManager.settings.collectAsState()
                            val isHeaderWeatherActive = headerWeatherSettings.displayMode == com.example.rio_player.data.HeaderDisplayMode.WEATHER
                            val isHeaderNetworkStatusActive = headerWeatherSettings.leftDisplayMode == com.example.rio_player.data.HeaderLeftDisplayMode.NETWORK_STATUS

                            val isNutriaUnlocked = rpgProgress.isNutriaIconUnlocked || isTempAdminUnlocked || isTempAdminIconsUnlocked
                            val isHeaderWeatherUnlocked = rpgProgress.isHeaderWeatherUnlocked || isTempAdminUnlocked
                            val isMichGreenUnlocked = rpgProgress.isMichGreenIconUnlocked || isTempAdminUnlocked || isTempAdminIconsUnlocked
                            val isRetro64Unlocked = rpgProgress.isRetro64ThemeUnlocked || isTempAdminUnlocked
                            val isHeaderNetworkStatusUnlocked = rpgProgress.isHeaderNetworkStatusUnlocked || isTempAdminUnlocked
                            val isKrixFoxUnlocked = rpgProgress.isKrixFoxThemeUnlocked || isTempAdminUnlocked
                            val liveLevel3FpsClaimed by PlaybackStateStore.level3FpsRewardClaimedFlow.collectAsState()
                            val isLevel3FpsClaimed = liveLevel3FpsClaimed || remember(context, achievementsState) { stateStore.hasClaimedLevel3FpsReward() }

                            StandaloneRpgLevelScaleCard(
                                rpg = rpgProgress,
                                pinnedIcon = pinnedIcon,
                                isLevel3FpsClaimed = isLevel3FpsClaimed,
                                isHeaderWeatherActive = isHeaderWeatherActive,
                                isHeaderNetworkStatusActive = isHeaderNetworkStatusActive,
                                currentTheme = currentTheme,
                                onLevel3FpsTap = {
                                    if (isLevel3FpsClaimed) {
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = "✅ Contador de FPS ya desbloqueado • Actívalo en Ajustes > Rendimiento y Fluidez",
                                                duration = SnackbarDuration.Short
                                            )
                                        }
                                    } else if (rpgProgress.level >= RioAchievementsManager.SPECIAL_LEVEL_3_MILESTONE || isTempAdminUnlocked) {
                                        stateStore.markLevel3FpsRewardClaimed()
                                        celebrationQueue.add(
                                            RewardCelebrationFactory.forLevel3FpsRewardClaimed()
                                        )
                                    } else {
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = "🔒 Alcanza Rio Nivel 3 para reclamar el Contador de FPS en vivo",
                                                duration = SnackbarDuration.Short
                                            )
                                        }
                                        selectedTab = ACHIEVEMENTS_TAB_QUESTS
                                    }
                                },
                                onLevel5Tap = {
                                    if (isNutriaUnlocked) {
                                        togglePinnedIcon(PinnedAppIconOption.NUTRIA_RIVER)
                                    } else {
                                        selectedTab = ACHIEVEMENTS_TAB_QUESTS
                                    }
                                },
                                onLevel13WeatherTap = {
                                    if (isHeaderWeatherUnlocked) {
                                        val nextMode = if (isHeaderWeatherActive) {
                                            com.example.rio_player.data.HeaderDisplayMode.CLOCK
                                        } else {
                                            com.example.rio_player.data.HeaderDisplayMode.WEATHER
                                        }
                                        com.example.rio_player.data.HeaderWeatherManager.setDisplayMode(context, nextMode)
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = if (nextMode == com.example.rio_player.data.HeaderDisplayMode.WEATHER) {
                                                    "🌤️ ¡Clima equipado en la barra superior! Puedes configurar tu región o cambiar entre Hora y Clima en Ajustes > Personalización > Barra superior y clima"
                                                } else {
                                                    "🕒 Hora restaurada en la barra superior (puedes cambiarlo en Ajustes > Personalización > Barra superior y clima)"
                                                },
                                                duration = SnackbarDuration.Long
                                            )
                                        }
                                    } else {
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = "🔒 Alcanza Rio Nivel 13 para desbloquear el Clima en la barra superior (se cambia en Ajustes > Personalización > Barra superior y clima)",
                                                duration = SnackbarDuration.Long
                                            )
                                        }
                                        selectedTab = ACHIEVEMENTS_TAB_QUESTS
                                    }
                                },
                                onLevel15ThemeTap = {
                                    if (isRetro64Unlocked) {
                                        onApplyTheme(PlayerThemeOption.NINTENDO_64)
                                    } else {
                                        selectedTab = ACHIEVEMENTS_TAB_QUESTS
                                    }
                                },
                                onLevel15IconTap = {
                                    if (isMichGreenUnlocked) {
                                        togglePinnedIcon(PinnedAppIconOption.MICHX_GREEN)
                                    } else {
                                        selectedTab = ACHIEVEMENTS_TAB_QUESTS
                                    }
                                },
                                onLevel18NetworkTap = {
                                    if (isHeaderNetworkStatusUnlocked) {
                                        val nextLeft = if (isHeaderNetworkStatusActive) {
                                            com.example.rio_player.data.HeaderLeftDisplayMode.AUDIO_OUTPUT
                                        } else {
                                            com.example.rio_player.data.HeaderLeftDisplayMode.NETWORK_STATUS
                                        }
                                        com.example.rio_player.data.HeaderWeatherManager.setLeftDisplayMode(context, nextLeft)
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = if (nextLeft == com.example.rio_player.data.HeaderLeftDisplayMode.NETWORK_STATUS) {
                                                    "📡 ¡Estado de red equipado en la barra superior! Puedes cambiar entre Audio y Estado de red en Ajustes > Personalización > Barra superior y clima"
                                                } else {
                                                    "🎧 Salida de audio restaurada en la barra superior (puedes cambiarlo en Ajustes > Personalización > Barra superior y clima)"
                                                },
                                                duration = SnackbarDuration.Long
                                            )
                                        }
                                    } else {
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = "🔒 Alcanza Rio Nivel 18 para desbloquear el Estado de red en la barra superior (se cambia en Ajustes > Personalización > Barra superior y clima)",
                                                duration = SnackbarDuration.Long
                                            )
                                        }
                                        selectedTab = ACHIEVEMENTS_TAB_QUESTS
                                    }
                                },
                                onLevel20ThemeTap = {
                                    if (isKrixFoxUnlocked) {
                                        onApplyTheme(PlayerThemeOption.KRIX_FOX)
                                    } else {
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = "🔒 Alcanza Rio Nivel 20 para desbloquear el tema KriX Zorro Flame 🦊 (sin anuncios)",
                                                duration = SnackbarDuration.Long
                                            )
                                        }
                                        selectedTab = ACHIEVEMENTS_TAB_QUESTS
                                    }
                                }
                            )
                        }
                    } else {
                        if (selectedTab == ACHIEVEMENTS_TAB_UNIQUE) {
                            item(key = "unique_achievements_banner") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = currentTheme.cardContainerColor.copy(alpha = 0.94f),
                                    border = BorderStroke(
                                        1.5.dp,
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFFFFD54F), currentTheme.primaryColor, Color(0xFFE040FB))
                                        )
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "✨ Logros Únicos y Perdibles",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = Color(0xFFFFD54F)
                                        )
                                        Text(
                                            text = "Solo se pueden conseguir una vez durante su evento especial. ¡Reclámalos mientras estén activos!",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                            color = currentTheme.textColorSecondary
                                        )
                                    }
                                }
                            }
                        }
                        // Remodeled Quests Tab Header Banner with Progress Bar & Stats
                        if (selectedTab == ACHIEVEMENTS_TAB_QUESTS) item(key = "quests_header_banner") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = currentTheme.cardContainerColor.copy(alpha = 0.94f),
                                border = BorderStroke(
                                    width = 1.5.dp,
                                    brush = Brush.horizontalGradient(
                                        listOf(Color(0xFFFFD54F), currentTheme.primaryColor, Color(0xFFFF8A3D))
                                    )
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFFFFD54F).copy(alpha = 0.14f), currentTheme.cardContainerColor)
                                            )
                                        )
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Misiones y Logros Nivelados 🏆",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Black,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = Color(0xFFFFD54F)
                                            )
                                            Text(
                                                text = "Nivel actual: Nv.${rpgProgress.level} (${rpgProgress.totalXp} XP) • $earnedXpFromClaimed / $totalAvailableXp XP Reclamados",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary
                                            )
                                        }
                                    }

                                    // Completion Progress Bar
                                    val overallPercent = if (achievementProgressList.isNotEmpty()) {
                                        (claimedCount * 100f / achievementProgressList.size).toInt()
                                    } else 0
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "$claimedCount de ${achievementProgressList.size} Logros Completados",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorPrimary
                                            )
                                            Text(
                                                text = "$overallPercent%",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Black,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = Color(0xFFFFD54F)
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { if (achievementProgressList.isNotEmpty()) claimedCount.toFloat() / achievementProgressList.size else 0f },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(9.dp)
                                                .clip(RoundedCornerShape(6.dp)),
                                            color = Color(0xFFFFD54F),
                                            trackColor = currentTheme.surfaceColor.copy(alpha = 0.75f)
                                        )
                                    }

                                    // Quick Status Counters Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AchievementStatusCounterChip(
                                            emoji = "🎁",
                                            label = "Listos",
                                            count = claimableCount,
                                            isSelected = selectedStatusFilter == AchievementStatusFilter.CLAIMABLE,
                                            theme = currentTheme,
                                            onClick = {
                                                selectedStatusFilter = if (selectedStatusFilter == AchievementStatusFilter.CLAIMABLE) {
                                                    AchievementStatusFilter.ALL
                                                } else {
                                                    AchievementStatusFilter.CLAIMABLE
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            accentColor = Color(0xFFFFD54F)
                                        )
                                        AchievementStatusCounterChip(
                                            emoji = "⚡",
                                            label = "Progreso",
                                            count = inProgressCount,
                                            isSelected = selectedStatusFilter == AchievementStatusFilter.IN_PROGRESS,
                                            theme = currentTheme,
                                            onClick = {
                                                selectedStatusFilter = if (selectedStatusFilter == AchievementStatusFilter.IN_PROGRESS) {
                                                    AchievementStatusFilter.ALL
                                                } else {
                                                    AchievementStatusFilter.IN_PROGRESS
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            accentColor = currentTheme.primaryColor
                                        )
                                        AchievementStatusCounterChip(
                                            emoji = "✅",
                                            label = "Hechos",
                                            count = claimedCount,
                                            isSelected = selectedStatusFilter == AchievementStatusFilter.CLAIMED,
                                            theme = currentTheme,
                                            onClick = {
                                                selectedStatusFilter = if (selectedStatusFilter == AchievementStatusFilter.CLAIMED) {
                                                    AchievementStatusFilter.ALL
                                                } else {
                                                    AchievementStatusFilter.CLAIMED
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            accentColor = Color(0xFF4CAF50)
                                        )
                                        AchievementStatusCounterChip(
                                            emoji = "🔒",
                                            label = "Nivel",
                                            count = lockedCount,
                                            isSelected = selectedStatusFilter == AchievementStatusFilter.LOCKED,
                                            theme = currentTheme,
                                            onClick = {
                                                selectedStatusFilter = if (selectedStatusFilter == AchievementStatusFilter.LOCKED) {
                                                    AchievementStatusFilter.ALL
                                                } else {
                                                    AchievementStatusFilter.LOCKED
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            accentColor = currentTheme.textColorSecondary
                                        )
                                    }

                                    // Claim All Button if ready
                                    if (claimableCount > 0) {
                                        Button(
                                            onClick = {
                                                val eligibleList = achievementProgressList.filter { it.isClaimableNow }
                                                if (eligibleList.isNotEmpty()) {
                                                    val previousLevel = rpgProgress.level
                                                    var claimedTotalXp = 0L
                                                    var countBatch = 0
                                                    eligibleList.forEach { p ->
                                                        if (RioAchievementsManager.claimAchievement(context, p.achievement, p.isUnlocked)) {
                                                            claimedTotalXp += p.achievement.rewardXp
                                                            countBatch++
                                                            p.achievement.unlockSoundResName?.let { soundName ->
                                                                com.example.rio_player.player.AchievementSoundPlayer.playRawSound(context, soundName)
                                                            }
                                                        }
                                                    }
                                                    val updatedRpg = RioAchievementsManager.computeRpgProgress(
                                                        RioAchievementsManager.state.value.claimedBonusXp
                                                    )
                                                    val claimedCobaltVinyl = eligibleList.any { it.achievement == RioAchievementId.ITS_A_ME_USERNAME }
                                                    val leveledUp = updatedRpg.level > previousLevel
                                                    if (claimedCobaltVinyl) {
                                                        celebrationQueue.add(
                                                            RewardCelebrationFactory.forCobaltVinylUnlocked(
                                                                currentTheme = currentTheme,
                                                                leveledUpTo = null
                                                            )
                                                        )
                                                    }
                                                    if (leveledUp) {
                                                        if (previousLevel < 3 && updatedRpg.level > 3) {
                                                            celebrationQueue.add(
                                                                RewardCelebrationFactory.forLevelMilestone(
                                                                    newRpg = updatedRpg.copy(level = 3, rankTitle = "Explorador Sonoro", badgeEmoji = "⚡"),
                                                                    currentTheme = currentTheme,
                                                                    pinnedIcon = pinnedIcon
                                                                )
                                                            )
                                                        }
                                                        celebrationQueue.add(
                                                            RewardCelebrationFactory.forLevelMilestone(
                                                                newRpg = updatedRpg,
                                                                currentTheme = currentTheme,
                                                                pinnedIcon = pinnedIcon
                                                            )
                                                        )
                                                    }
                                                    coroutineScope.launch {
                                                        snackbarHostState.currentSnackbarData?.dismiss()
                                                        snackbarHostState.showSnackbar(
                                                            message = "🎉 ¡Reclamaste $countBatch logros listos! +$claimedTotalXp XP ⭐",
                                                            duration = SnackbarDuration.Short
                                                        )
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFFFD54F),
                                                contentColor = Color.Black
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = Color.Black,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "¡Reclamar Todos los Logros Listos ($claimableCount)! 🎁",
                                                fontWeight = FontWeight.Black,
                                                fontFamily = customization.fontFamily
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Search box
                        item(key = "quests_search_box") {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        text = "Buscar logro por nombre, descripción o tag...",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                                        color = currentTheme.textColorSecondary.copy(alpha = 0.6f)
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = currentTheme.primaryColor
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Limpiar búsqueda",
                                                tint = currentTheme.textColorSecondary
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = currentTheme.cardContainerColor.copy(alpha = 0.95f),
                                    unfocusedContainerColor = currentTheme.cardContainerColor.copy(alpha = 0.85f),
                                    focusedBorderColor = currentTheme.primaryColor,
                                    unfocusedBorderColor = currentTheme.primaryColor.copy(alpha = 0.35f),
                                    focusedTextColor = currentTheme.textColorPrimary,
                                    unfocusedTextColor = currentTheme.textColorPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Sort Chips Row
                        item(key = "quests_sort_selector") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Sort,
                                        contentDescription = null,
                                        tint = currentTheme.primaryColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Ordenar por:",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )
                                }

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) {
                                    items(AchievementSortOption.entries.toTypedArray(), key = { it.name }) { option ->
                                        AchievementFilterChip(
                                            label = "${option.iconEmoji} ${option.displayName}",
                                            isSelected = selectedSortOption == option,
                                            theme = currentTheme,
                                            onClick = { selectedSortOption = option }
                                        )
                                    }
                                }
                            }
                        }

                        // Status Filter Chips Row
                        item(key = "quests_status_selector") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FilterList,
                                        contentDescription = null,
                                        tint = currentTheme.primaryColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Filtrar por Estado:",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )
                                }

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(horizontal = 2.dp)
                                ) {
                                    items(AchievementStatusFilter.entries.toTypedArray(), key = { it.name }) { filter ->
                                        val count = when (filter) {
                                            AchievementStatusFilter.ALL -> achievementProgressList.size
                                            AchievementStatusFilter.CLAIMABLE -> claimableCount
                                            AchievementStatusFilter.IN_PROGRESS -> inProgressCount
                                            AchievementStatusFilter.CLAIMED -> claimedCount
                                            AchievementStatusFilter.LOCKED -> lockedCount
                                        }
                                        AchievementFilterChip(
                                            label = "${filter.emoji} ${filter.displayName}",
                                            isSelected = selectedStatusFilter == filter,
                                            theme = currentTheme,
                                            badgeCount = count,
                                            onClick = { selectedStatusFilter = filter }
                                        )
                                    }
                                }
                            }
                        }

                        // Category Chips Row (if categories exist)
                        if (categoriesList.size > 2) {
                            item(key = "quests_category_selector") {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Categoría:",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(horizontal = 2.dp)
                                    ) {
                                        items(categoriesList, key = { it }) { cat ->
                                            AchievementFilterChip(
                                                label = cat,
                                                isSelected = selectedCategoryTag == cat,
                                                theme = currentTheme,
                                                onClick = { selectedCategoryTag = cat }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Active Filter status bar & Reset button
                        item(key = "quests_results_status_bar") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Mostrando ${filteredAndSortedAchievements.size} de ${achievementProgressList.size} logros",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorSecondary
                                )

                                if (searchQuery.isNotBlank() || selectedStatusFilter != AchievementStatusFilter.ALL || selectedCategoryTag != "Todas") {
                                    Surface(
                                        onClick = {
                                            searchQuery = ""
                                            selectedStatusFilter = AchievementStatusFilter.ALL
                                            selectedCategoryTag = "Todas"
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = currentTheme.primaryColor.copy(alpha = 0.15f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "Limpiar filtros",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily,
                                                    fontSize = 10.sp
                                                ),
                                                color = currentTheme.primaryColor
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Empty State if no results match
                        if (filteredAndSortedAchievements.isEmpty()) {
                            item(key = "quests_empty_state") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = currentTheme.cardContainerColor.copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(text = "🔍", fontSize = 36.sp)
                                        Text(
                                            text = "No se encontraron logros",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.textColorPrimary
                                        )
                                        Text(
                                            text = "Prueba cambiando la búsqueda o seleccionando otro filtro de estado.",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = customization.fontFamily,
                                                textAlign = TextAlign.Center
                                            ),
                                            color = currentTheme.textColorSecondary
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                searchQuery = ""
                                                selectedStatusFilter = AchievementStatusFilter.ALL
                                                selectedCategoryTag = "Todas"
                                            },
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Restablecer Filtros", fontFamily = customization.fontFamily)
                                        }
                                    }
                                }
                            }
                        } else {
                            items(filteredAndSortedAchievements, key = { "quest_${it.achievement.name}" }) { progress ->
                                StandaloneAchievementCard(
                                    progress = progress,
                                    currentRpgLevel = rpgProgress.level,
                                    currentTheme = currentTheme,
                                    isAdminModeActive = isAdminModeActive,
                                    onClaimClick = {
                                        val previousLevel = rpgProgress.level
                                        if (RioAchievementsManager.claimAchievement(context, progress.achievement, progress.isUnlocked)) {
                                            if (progress.achievement == RioAchievementId.FORTNITE_PIRATE_TOKEN) {
                                                showPirateTokenOverlay = true
                                            } else {
                                                progress.achievement.unlockSoundResName?.let { soundName ->
                                                    com.example.rio_player.player.AchievementSoundPlayer.playRawSound(context, soundName)
                                                }
                                            }
                                            val updatedRpg = RioAchievementsManager.computeRpgProgress(
                                                RioAchievementsManager.state.value.claimedBonusXp
                                            )
                                            val leveledUp = updatedRpg.level > previousLevel
                                            val crossedSpecialMilestone =
                                                (previousLevel < 3 && updatedRpg.level >= 3) ||
                                                    (previousLevel < 5 && updatedRpg.level >= 5) ||
                                                    (previousLevel < 10 && updatedRpg.level >= 10) ||
                                                    (previousLevel < 15 && updatedRpg.level >= 15)
                                            val themeReward = progress.achievement.rewardTheme

                                            if (progress.achievement == RioAchievementId.FORTNITE_PIRATE_TOKEN) {
                                                // Full-screen Fortnite overlay handles celebration & audio
                                            } else if (progress.achievement == RioAchievementId.ITS_A_ME_USERNAME) {
                                                celebrationQueue.add(
                                                    RewardCelebrationFactory.forCobaltVinylUnlocked(
                                                        currentTheme = currentTheme,
                                                        leveledUpTo = null
                                                    )
                                                )
                                                if (leveledUp) {
                                                    celebrationQueue.add(
                                                        RewardCelebrationFactory.forLevelMilestone(
                                                            newRpg = updatedRpg,
                                                            currentTheme = currentTheme,
                                                            pinnedIcon = pinnedIcon
                                                        )
                                                    )
                                                }
                                            } else if (themeReward != null) {
                                                celebrationQueue.add(
                                                    RewardCelebrationFactory.forSpecialThemeAchievement(
                                                        achievement = progress.achievement,
                                                        theme = themeReward,
                                                        leveledUpTo = if (leveledUp && !crossedSpecialMilestone) updatedRpg else null
                                                    )
                                                )
                                                if (crossedSpecialMilestone) {
                                                    celebrationQueue.add(
                                                        RewardCelebrationFactory.forLevelMilestone(
                                                            newRpg = updatedRpg,
                                                            currentTheme = currentTheme,
                                                            pinnedIcon = pinnedIcon
                                                        )
                                                    )
                                                }
                                            } else if (leveledUp) {
                                                if (previousLevel < 3 && updatedRpg.level > 3) {
                                                    celebrationQueue.add(
                                                        RewardCelebrationFactory.forLevelMilestone(
                                                            newRpg = updatedRpg.copy(level = 3, rankTitle = "Explorador Sonoro", badgeEmoji = "⚡"),
                                                            currentTheme = currentTheme,
                                                            pinnedIcon = pinnedIcon
                                                        )
                                                    )
                                                }
                                                celebrationQueue.add(
                                                    RewardCelebrationFactory.forLevelMilestone(
                                                        newRpg = updatedRpg,
                                                        currentTheme = currentTheme,
                                                        pinnedIcon = pinnedIcon
                                                    )
                                                )
                                            } else {
                                                coroutineScope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar(
                                                        message = "🎉 ¡Reclamaste ${progress.achievement.displayTitle(context)}! +${progress.achievement.rewardXp} XP ⭐",
                                                        duration = SnackbarDuration.Short
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onToggleEquipClick = {
                                        RioAchievementsManager.toggleEquipBadge(context, progress.achievement)
                                    },
                                    onApplyRewardThemeClick = onApplyTheme,
                                    onAdminClaimClick = {
                                        val previousLevel = rpgProgress.level
                                        RioAchievementsManager.adminForceClaimAchievement(context, progress.achievement)
                                        val updatedRpg = RioAchievementsManager.computeRpgProgress(
                                            RioAchievementsManager.state.value.claimedBonusXp
                                        )
                                        val leveledUp = updatedRpg.level > previousLevel
                                        if (progress.achievement == RioAchievementId.FORTNITE_PIRATE_TOKEN) {
                                            showPirateTokenOverlay = true
                                        } else if (progress.achievement == RioAchievementId.ITS_A_ME_USERNAME) {
                                            celebrationQueue.add(
                                                RewardCelebrationFactory.forCobaltVinylUnlocked(
                                                    currentTheme = currentTheme,
                                                    leveledUpTo = null
                                                )
                                            )
                                            if (leveledUp) {
                                                celebrationQueue.add(
                                                    RewardCelebrationFactory.forLevelMilestone(
                                                        newRpg = updatedRpg,
                                                        currentTheme = currentTheme,
                                                        pinnedIcon = pinnedIcon
                                                    )
                                                )
                                            }
                                        } else if (leveledUp) {
                                            celebrationQueue.add(
                                                RewardCelebrationFactory.forLevelMilestone(
                                                    newRpg = updatedRpg,
                                                    currentTheme = currentTheme,
                                                    pinnedIcon = pinnedIcon
                                                )
                                            )
                                        } else {
                                            coroutineScope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(
                                                    message = "⚡ [Admin] Reclamado: ${progress.achievement.displayTitle(context)} (+${progress.achievement.rewardXp} XP)",
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
                                        }
                                    },
                                    onAdminUnclaimClick = {
                                        RioAchievementsManager.adminUnclaimAchievement(context, progress.achievement)
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = "🗑️ [Admin] Logro quitado: ${progress.achievement.displayTitle(context)}",
                                                duration = SnackbarDuration.Short
                                            )
                                        }
                                    },
                                    onPreviewPirateTokenClick = {
                                        showPirateTokenOverlay = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Special Unlock Celebration Overlay (Special Themes + Level Milestones!)
        RewardUnlockCelebrationOverlay(
            event = activeCelebration,
            currentTheme = currentTheme,
            onApplyTheme = onApplyTheme,
            onEquipPinnedIcon = { iconOpt ->
                AppThemeIconManager.applyCustomPinnedIcon(context, iconOpt, currentTheme)
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = "✅ ¡${iconOpt.displayName} equipado en la app y en los vinilos!",
                        duration = SnackbarDuration.Short
                    )
                }
            },
            onEquipCobaltVinyl = {
                stateStore.setCobaltVinylEquipped(true)
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = "💿 ¡Vinilo Cobalto Neón equipado! Puedes activarlo o quitarlo con el botón 💿 en el reproductor",
                        duration = SnackbarDuration.Long
                    )
                }
            },
            onDismiss = {
                if (celebrationQueue.isNotEmpty()) celebrationQueue.removeAt(0)
            }
        )

        // Special Fortnite-style Mythic Overlay for Token Pirata
        val isPirateTokenClaimed = achievementsState.claimedIds.contains(RioAchievementId.FORTNITE_PIRATE_TOKEN.name)
        PirateTokenUnlockOverlay(
            visible = showPirateTokenOverlay,
            isAlreadyClaimed = isPirateTokenClaimed,
            theme = currentTheme,
            onClaimNowClick = {
                val previousLevel = rpgProgress.level
                RioAchievementsManager.claimAchievement(
                    context = context,
                    achievement = RioAchievementId.FORTNITE_PIRATE_TOKEN,
                    isCurrentlyUnlocked = true
                )
                showPirateTokenOverlay = false
                val updatedRpg = RioAchievementsManager.computeRpgProgress(
                    RioAchievementsManager.state.value.claimedBonusXp
                )
                if (updatedRpg.level > previousLevel) {
                    celebrationQueue.add(
                        RewardCelebrationFactory.forLevelMilestone(
                            newRpg = updatedRpg,
                            currentTheme = currentTheme,
                            pinnedIcon = pinnedIcon
                        )
                    )
                }
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = "🪙 ¡Token Pirata reclamado! +${RioAchievementId.FORTNITE_PIRATE_TOKEN.rewardXp} XP ⭐",
                        duration = SnackbarDuration.Short
                    )
                }
            },
            onDismiss = { showPirateTokenOverlay = false }
        )
    }
}
}

@Composable
private fun AchievementsSectionTabButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    badgeCount: Int,
    theme: PlayerThemeOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) theme.primaryColor.copy(alpha = 0.22f) else theme.cardContainerColor.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) theme.primaryColor else theme.primaryColor.copy(alpha = 0.3f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) theme.primaryColor else theme.textColorSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontFamily = customization.fontFamily
                ),
                color = if (isSelected) theme.primaryColor else theme.textColorPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (badgeCount > 0) {
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = CircleShape,
                    color = theme.primaryColor
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = onPrimaryColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StandaloneRpgHeroCard(
    rpg: RioRpgProgress,
    pinnedIcon: PinnedAppIconOption?,
    currentTheme: PlayerThemeOption,
    onToggleNutriaIcon: () -> Unit,
    onToggleMichGreenIcon: () -> Unit,
    onClearPinnedIcon: () -> Unit,
    onApplyRetro64Theme: () -> Unit,
    onGoToQuestsClick: () -> Unit
) {
    val customization = currentTheme.getCustomization()
    val gold = Color(0xFFFFD54F)
    val nutriaOrange = Color(0xFFFF8A3D)
    val michGreen = Color(0xFF76FF03)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = currentTheme.cardContainerColor.copy(alpha = 0.94f),
        border = BorderStroke(
            1.5.dp,
            Brush.horizontalGradient(listOf(gold, currentTheme.primaryColor, nutriaOrange))
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(gold.copy(alpha = 0.16f), currentTheme.cardContainerColor)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.radialGradient(listOf(gold.copy(alpha = 0.35f), Color(0xFF101522)))
                        )
                        .border(1.5.dp, gold, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = rpg.badgeEmoji, fontSize = 22.sp)
                        Text(
                            text = "NV.${rpg.level}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = customization.fontFamily
                            ),
                            color = gold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RIO NIVEL Y PUNTOS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            fontFamily = customization.fontFamily
                        ),
                        color = gold
                    )
                    Text(
                        text = "Rio Nivel ${rpg.level} • ${rpg.rankTitle}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Total: ${rpg.totalPoints} RP • Gana Rio Points reclamando logros 🏆",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = currentTheme.textColorSecondary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${rpg.pointsIntoCurrentLevel} / ${rpg.pointsNeededForNextLevel} RP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = gold
                    )
                    Text(
                        text = "Faltan ${rpg.pointsRemainingForNextLevel} RP para Rio Nv.${rpg.level + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = currentTheme.textColorSecondary
                    )
                }
                LinearProgressIndicator(
                    progress = { rpg.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = gold,
                    trackColor = currentTheme.surfaceColor.copy(alpha = 0.72f)
                )
            }

            if (pinnedIcon != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF2E7D32).copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, Color(0xFF66BB6A).copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = pinnedIcon.iconDrawableRes),
                                contentDescription = pinnedIcon.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color(0xFF66BB6A), CircleShape)
                            )
                            Column {
                                Text(
                                    text = "Predefinido activo: ${pinnedIcon.displayName}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Fijo en tu app (al cambiar tema) y en los vinilos",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorSecondary
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onClearPinnedIcon,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Auto", fontSize = 11.sp, fontFamily = customization.fontFamily)
                        }
                    }
                }
            }

            // Unlocked milestone quick actions
            if (rpg.isNutriaIconUnlocked) {
                val isNutriaActive = pinnedIcon == PinnedAppIconOption.NUTRIA_RIVER
                Button(
                    onClick = onToggleNutriaIcon,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isNutriaActive) Color(0xFF2E7D32) else nutriaOrange,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isNutriaActive) {
                            "🦦 Nutria River activo (App y Vinilos) • Toca para quitar"
                        } else {
                            "🦦 Nv.5 desbloqueado — Usar Nutria River (App y Vinilos)"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    )
                }
            }

            if (rpg.isCustomAvatarPhotoUnlocked) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF00E5FF).copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "🖼️", fontSize = 20.sp)
                        Text(
                            text = "Nv. 10 Desbloqueado: Foto o GIF de Perfil personalizado habilitado en Configuración ✨",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                    }
                }
            }

            if (rpg.isHeaderWeatherUnlocked) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF38BDF8).copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "🌤️", fontSize = 20.sp)
                        Text(
                            text = "Nv. 13 Desbloqueado: Clima en lugar de la hora habilitado — cámbialo en Ajustes > Personalización > Barra superior y clima",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                    }
                }
            }

            if (rpg.isMichGreenIconUnlocked) {
                val isRetro64Active = currentTheme == PlayerThemeOption.NINTENDO_64
                val isMichActive = pinnedIcon == PinnedAppIconOption.MICHX_GREEN
                Button(
                    onClick = { if (!isRetro64Active) onApplyRetro64Theme() },
                    enabled = !isRetro64Active,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF673AB7),
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFF2E7D32).copy(alpha = 0.42f),
                        disabledContentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isRetro64Active) {
                            "🎮 Tema Especial Retro 64-Bit activo ✅"
                        } else {
                            "🎮 Nv.15 Especial — Aplicar tema Retro 64-Bit"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    )
                }
                Button(
                    onClick = onToggleMichGreenIcon,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMichActive) Color(0xFF2E7D32) else michGreen,
                        contentColor = if (isMichActive) Color.White else Color.Black
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isMichActive) {
                            "🦝 MichX Verde activo (App y Vinilos) • Toca para quitar"
                        } else {
                            "🦝 Nv.10 Especial — Usar ícono MichX Verde (App y Vinilos)"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    )
                }
            } else {
                Surface(
                    onClick = onGoToQuestsClick,
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF2A1045).copy(alpha = 0.55f),
                    border = BorderStroke(
                        1.1.dp,
                        Brush.horizontalGradient(listOf(gold, nutriaOrange, michGreen))
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (!rpg.isNutriaIconUnlocked) {
                            "🦦 Nv.5 (700 XP): Ícono Nutria River fijo • 👑 Nv.10 (3,200 XP): Tema Retro 64-Bit 🎮 + Ícono MichX Verde 🦝 • Ver Logros 🏆"
                        } else {
                            "👑 ESPECIAL NIVEL 10 (3,200 XP): Tema Retro 64-Bit 🎮 (sin anuncios) + Ícono MichX Verde 🦝 (App y Vinilos) • Ver Logros 🏆"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = Color(0xFFFFF8E1),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StandaloneRpgLevelScaleCard(
    rpg: RioRpgProgress,
    pinnedIcon: PinnedAppIconOption?,
    isLevel3FpsClaimed: Boolean,
    isHeaderWeatherActive: Boolean,
    isHeaderNetworkStatusActive: Boolean,
    currentTheme: PlayerThemeOption,
    onLevel3FpsTap: () -> Unit,
    onLevel5Tap: () -> Unit,
    onLevel13WeatherTap: () -> Unit,
    onLevel15ThemeTap: () -> Unit,
    onLevel15IconTap: () -> Unit,
    onLevel18NetworkTap: () -> Unit,
    onLevel20ThemeTap: () -> Unit
) {
    val customization = currentTheme.getCustomization()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = currentTheme.cardContainerColor.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Escala de Rio Niveles (Rio Nv. 1 – Rio Nv. 20)",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorPrimary
            )

            RIO_RPG_LEVEL_TIERS.forEach { tier ->
                val isReached = rpg.level >= tier.level
                val isCurrent = rpg.level == tier.level
                val isLevel3 = tier.level == RioAchievementsManager.SPECIAL_LEVEL_3_MILESTONE
                val isLevel5 = tier.level == RioAchievementsManager.SPECIAL_LEVEL_5_MILESTONE
                val isLevel10 = tier.level == RioAchievementsManager.SPECIAL_LEVEL_10_MILESTONE
                val isLevel13 = tier.level == RioAchievementsManager.SPECIAL_LEVEL_13_MILESTONE
                val isLevel15 = tier.level == RioAchievementsManager.SPECIAL_LEVEL_15_MILESTONE
                val isLevel18 = tier.level == RioAchievementsManager.SPECIAL_LEVEL_18_MILESTONE
                val isLevel20 = tier.level == RioAchievementsManager.SPECIAL_LEVEL_20_MILESTONE
                val isSpecial = isLevel3 || isLevel5 || isLevel10 || isLevel13 || isLevel15 || isLevel18 || isLevel20

                val rowAccent = when {
                    isLevel20 -> Color(0xFFFF6F00)
                    isLevel18 -> Color(0xFF00E5FF)
                    isLevel15 -> Color(0xFF76FF03)
                    isLevel13 -> Color(0xFF38BDF8)
                    isLevel10 -> Color(0xFF00E5FF)
                    isLevel5 -> Color(0xFFFF8A3D)
                    isLevel3 -> Color(0xFF00E5FF)
                    isCurrent -> Color(0xFFFFD54F)
                    isReached -> Color(0xFF4CAF50)
                    else -> currentTheme.textColorSecondary
                }
                val level3Brush = Brush.horizontalGradient(
                    listOf(Color(0xFF00E5FF), Color(0xFFFFD54F), Color(0xFF00B8D4))
                )
                val level5Brush = Brush.horizontalGradient(
                    listOf(Color(0xFFFF8A3D), Color(0xFFFFD54F), Color(0xFF00ACC1))
                )
                val level10Brush = Brush.horizontalGradient(
                    listOf(Color(0xFF00E5FF), Color(0xFFFFD54F), Color(0xFF448AFF))
                )
                val level13Brush = Brush.horizontalGradient(
                    listOf(Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFFFD54F))
                )
                val level15Brush = Brush.horizontalGradient(
                    listOf(Color(0xFFFFD54F), Color(0xFFE040FB), Color(0xFF76FF03), Color(0xFF00E5FF))
                )
                val level18Brush = Brush.horizontalGradient(
                    listOf(Color(0xFF00E5FF), Color(0xFF26C6DA), Color(0xFF7C4DFF))
                )
                val level20Brush = Brush.horizontalGradient(
                    listOf(Color(0xFFFF3D00), Color(0xFFFF6F00), Color(0xFFFFAB00), Color(0xFFFFD54F))
                )

                Surface(
                    onClick = {
                        when {
                            isLevel3 -> onLevel3FpsTap()
                            isLevel5 -> onLevel5Tap()
                            isLevel13 -> onLevel13WeatherTap()
                            isLevel15 -> onLevel15IconTap()
                            isLevel18 -> onLevel18NetworkTap()
                            isLevel20 -> onLevel20ThemeTap()
                        }
                    },
                    enabled = isLevel3 || isLevel5 || isLevel13 || isLevel15 || isLevel18 || isLevel20,
                    shape = RoundedCornerShape(if (isSpecial) 15.dp else 12.dp),
                    color = when {
                        isLevel20 -> Color(0xFF291204).copy(alpha = 0.9f)
                        isLevel18 -> Color(0xFF07222E).copy(alpha = 0.88f)
                        isLevel15 -> Color(0xFF220E38).copy(alpha = 0.85f)
                        isLevel13 -> Color(0xFF0B1F36).copy(alpha = 0.88f)
                        isLevel10 -> Color(0xFF0A2230).copy(alpha = 0.85f)
                        isLevel5 -> Color(0xFF2A1910).copy(alpha = 0.82f)
                        isLevel3 -> Color(0xFF06202C).copy(alpha = 0.88f)
                        isCurrent -> Color(0xFFFFD54F).copy(alpha = 0.15f)
                        isReached -> Color(0xFF4CAF50).copy(alpha = 0.08f)
                        else -> currentTheme.surfaceColor.copy(alpha = 0.45f)
                    },
                    border = when {
                        isLevel20 -> BorderStroke(1.8.dp, level20Brush)
                        isLevel18 -> BorderStroke(1.8.dp, level18Brush)
                        isLevel15 -> BorderStroke(1.8.dp, level15Brush)
                        isLevel13 -> BorderStroke(1.8.dp, level13Brush)
                        isLevel10 -> BorderStroke(1.8.dp, level10Brush)
                        isLevel5 -> BorderStroke(1.6.dp, level5Brush)
                        isLevel3 -> BorderStroke(1.6.dp, level3Brush)
                        else -> BorderStroke(
                            width = if (isCurrent) 1.25.dp else 0.75.dp,
                            color = rowAccent.copy(alpha = if (isCurrent) 0.75f else 0.22f)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = if (isSpecial) 10.dp else 8.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (isSpecial) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = when {
                                        isLevel20 -> Color(0xFFFF6F00)
                                        isLevel18 -> Color(0xFF00E5FF)
                                        isLevel15 -> Color(0xFFFFD54F)
                                        isLevel13 -> Color(0xFF38BDF8)
                                        isLevel10 -> Color(0xFF00E5FF)
                                        isLevel5 -> Color(0xFFFF8A3D)
                                        else -> Color(0xFF00E5FF)
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isLevel20 -> "🦊 ESPECIAL NV. 20"
                                            isLevel18 -> "📡 ESPECIAL NV. 18"
                                            isLevel15 -> "👑 ESPECIAL NV. 15"
                                            isLevel13 -> "🌤️ ESPECIAL NV. 13"
                                            isLevel10 -> "🖼️ ESPECIAL NV. 10"
                                            isLevel5 -> "🦦 RECOMPENSA NV. 5"
                                            else -> "⚡ RECOMPENSA NV. 3"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = if (isLevel3 || isLevel10 || isLevel13 || isLevel18) Color.Black else Color(0xFF1A0E2A),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = when {
                                        isLevel20 && isReached -> "¡Desbloqueado! Tema KriX Zorro Flame 🦊"
                                        isLevel20 -> "Tema KriX Zorro Flame (sin anuncios)"
                                        isLevel18 && isReached -> "¡Desbloqueado! Toca para equipar Estado de red 📡"
                                        isLevel18 -> "Muestra el Estado de red en la barra superior"
                                        isLevel15 && isReached -> "¡Desbloqueado! Tema Retro 64-Bit + Ícono App/Vinilos 👑"
                                        isLevel15 -> "Tema 64-Bit (sin anuncios) + Ícono App/Vinilos"
                                        isLevel13 && isReached -> "¡Desbloqueado! Toca para equipar Clima 🌤️"
                                        isLevel13 -> "Cambia la hora por el clima en la barra superior"
                                        isLevel10 && isReached -> "¡Desbloqueado! Sube tu Foto o GIF de Perfil 🖼️"
                                        isLevel10 -> "Habilita la opción de Foto/GIF de perfil"
                                        isLevel5 && isReached -> "¡Desbloqueado! Toca para equipar 🦦"
                                        isLevel5 -> "Ícono fijo para App y Vinilos"
                                        isLevel3 && isLevel3FpsClaimed -> "¡Reclamado! Contador de FPS desbloqueado ⚡"
                                        isLevel3 && isReached -> "¡Listo! Toca para reclamar el Contador de FPS 🎁"
                                        else -> "Desbloquea el Contador de FPS en vivo"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = Color(0xFFFFE082),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isLevel5) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_nut_player),
                                    contentDescription = "Nutria River",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.2.dp, Color(0xFFFF8A3D), RoundedCornerShape(10.dp))
                                )
                            } else if (isLevel15) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_mich_player),
                                    contentDescription = "MichX Verde",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.2.dp, Color(0xFF76FF03), RoundedCornerShape(10.dp))
                                )
                            } else if (isLevel20) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_fox_player),
                                    contentDescription = "KriX Zorro Flame",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.2.dp, Color(0xFFFF6F00), RoundedCornerShape(10.dp))
                                )
                            } else {
                                Text(text = tier.badgeEmoji, fontSize = 18.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Nv.${tier.level} • ${tier.rankTitle}${if (isCurrent) " (TÚ)" else ""}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isCurrent || isSpecial) FontWeight.ExtraBold else FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = if (isReached || isSpecial) Color.White else currentTheme.textColorSecondary
                                )
                                Text(
                                    text = tier.unlockNote,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = if (isSpecial) Color(0xFFFFE082) else currentTheme.textColorSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${tier.requiredTotalXp} XP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = rowAccent
                                )
                                Text(
                                    text = if (isReached) "✅" else "🔒",
                                    fontSize = 11.sp
                                )
                            }
                        }

                        if (isLevel3) {
                            Surface(
                                onClick = onLevel3FpsTap,
                                color = when {
                                    isLevel3FpsClaimed -> Color(0xFF2E7D32).copy(alpha = 0.55f)
                                    isReached -> Color(0xFFFFD54F).copy(alpha = 0.92f)
                                    else -> Color(0xFF00B8D4).copy(alpha = 0.25f)
                                },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isLevel3FpsClaimed -> Color(0xFF66BB6A)
                                        isReached -> Color(0xFFFFEA85)
                                        else -> Color(0xFF00E5FF)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isLevel3FpsClaimed -> "✅ Contador de FPS reclamado y desbloqueado"
                                            isReached -> "🎁 Reclamar recompensa: Contador de FPS ⚡"
                                            else -> "🔒 Contador de FPS en vivo (se desbloquea en Nv. 3)"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = if (isReached && !isLevel3FpsClaimed) Color(0xFF141006) else Color(0xFFE0F7FA),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Dónde activarlo: Ajustes > Rendimiento y Fluidez > Mostrar contador de FPS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = if (isReached && !isLevel3FpsClaimed) Color(0xFF261E0A) else Color(0xFFB2EBF2).copy(alpha = 0.9f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else if (isLevel5) {
                            val isNutriaPinned = pinnedIcon == PinnedAppIconOption.NUTRIA_RIVER
                            Surface(
                                onClick = onLevel5Tap,
                                color = if (isNutriaPinned) Color(0xFF2E7D32).copy(alpha = 0.5f) else Color(0xFFFF8A3D).copy(alpha = 0.3f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isNutriaPinned) Color(0xFF66BB6A) else Color(0xFFFFB74D)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isNutriaPinned) {
                                        "✅ Ícono Nutria River activo (App y Vinilos)"
                                    } else {
                                        "🦦 Ícono Nutria River (Predefinido App + Vinilos)"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = Color(0xFFFFF8E1),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        } else if (isLevel13) {
                            Surface(
                                onClick = onLevel13WeatherTap,
                                color = if (isHeaderWeatherActive && isReached) Color(0xFF2E7D32).copy(alpha = 0.55f) else Color(0xFF0284C7).copy(alpha = 0.35f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isHeaderWeatherActive && isReached) Color(0xFF66BB6A) else Color(0xFF38BDF8)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = when {
                                            !isReached -> "🔒 Clima en la barra superior (se desbloquea en Nv. 13)"
                                            isHeaderWeatherActive -> "✅ Clima equipado en barra superior (toca para volver a Hora)"
                                            else -> "🌤️ Equipar Clima en lugar de la Hora"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = Color(0xFFE0F2FE),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Dónde cambiarlo: Ajustes > Personalización > Barra superior y clima",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = Color(0xFFBAE6FD).copy(alpha = 0.9f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else if (isLevel15) {
                            val isMichPinned = pinnedIcon == PinnedAppIconOption.MICHX_GREEN
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = onLevel15ThemeTap,
                                    color = Color(0xFF673AB7).copy(alpha = 0.52f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Color(0xFFFFC107).copy(alpha = 0.75f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "🎮 Tema Retro 64-Bit",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = Color(0xFFFFE082),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                    )
                                }
                                Surface(
                                    onClick = onLevel15IconTap,
                                    color = if (isMichPinned) Color(0xFF2E7D32).copy(alpha = 0.55f) else Color(0xFF33691E).copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Color(0xFF76FF03).copy(alpha = 0.8f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (isMichPinned) "✅ MichX Verde activo" else "🦝 Ícono MichX Verde",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = Color(0xFFCCFF90),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        } else if (isLevel18) {
                            Surface(
                                onClick = onLevel18NetworkTap,
                                color = if (isHeaderNetworkStatusActive && isReached) Color(0xFF2E7D32).copy(alpha = 0.55f) else Color(0xFF00838F).copy(alpha = 0.4f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isHeaderNetworkStatusActive && isReached) Color(0xFF66BB6A) else Color(0xFF00E5FF)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = when {
                                            !isReached -> "🔒 Estado de red en la barra superior (se desbloquea en Nv. 18)"
                                            isHeaderNetworkStatusActive -> "✅ Estado de red equipado (toca para volver a Audio)"
                                            else -> "📡 Equipar Estado de red en la barra superior"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = Color(0xFFE0F7FA),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Dónde cambiarlo: Ajustes > Personalización > Barra superior y clima",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = Color(0xFFB2EBF2).copy(alpha = 0.9f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else if (isLevel20) {
                            val isFoxActive = currentTheme == PlayerThemeOption.KRIX_FOX
                            Surface(
                                onClick = onLevel20ThemeTap,
                                color = if (isFoxActive && isReached) Color(0xFF2E7D32).copy(alpha = 0.55f) else Color(0xFFE65100).copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isFoxActive && isReached) Color(0xFF66BB6A) else Color(0xFFFFAB00)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = when {
                                        !isReached -> "🔒 Tema KriX Zorro Flame 🦊 (se desbloquea en Nv. 20)"
                                        isFoxActive -> "✅ Tema KriX Zorro Flame activo 🦊"
                                        else -> "🦊 Equipar tema KriX Zorro Flame"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = Color(0xFFFFF8E1),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StandaloneAchievementCard(
    progress: RioAchievementProgress,
    currentRpgLevel: Int,
    currentTheme: PlayerThemeOption,
    isAdminModeActive: Boolean = false,
    onClaimClick: () -> Unit,
    onToggleEquipClick: () -> Unit,
    onApplyRewardThemeClick: (PlayerThemeOption) -> Unit,
    onAdminClaimClick: () -> Unit = {},
    onAdminUnclaimClick: () -> Unit = {},
    onPreviewPirateTokenClick: () -> Unit = {}
) {
    val customization = currentTheme.getCustomization()
    val ach = progress.achievement
    val rewardTheme = ach.rewardTheme
    val rarityColor = Color(ach.rarity.colorHex)
    val accentColor = when {
        progress.isClaimed -> Color(0xFF4CAF50)
        progress.isClaimableNow -> Color(0xFFFFD54F)
        !progress.isLevelRequirementMet -> currentTheme.textColorSecondary
        else -> rarityColor
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = currentTheme.cardContainerColor.copy(alpha = if (progress.isLevelRequirementMet) 0.92f else 0.72f),
        border = BorderStroke(
            width = if (progress.isClaimableNow) 1.8.dp else 1.dp,
            color = accentColor.copy(alpha = if (progress.isClaimableNow || progress.isClaimed) 0.85f else 0.32f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.18f))
                        .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = ach.badgeEmoji, fontSize = 24.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (progress.isLevelRequirementMet) {
                                Color(0xFFFFD54F).copy(alpha = 0.22f)
                            } else {
                                currentTheme.surfaceColor.copy(alpha = 0.85f)
                            },
                            border = BorderStroke(
                                0.8.dp,
                                if (progress.isLevelRequirementMet) Color(0xFFFFD54F).copy(alpha = 0.65f) else currentTheme.textColorSecondary.copy(alpha = 0.4f)
                            )
                        ) {
                            Text(
                                text = "NV.${ach.requiredLevel}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontFamily = customization.fontFamily,
                                    fontSize = 9.sp
                                ),
                                color = if (progress.isLevelRequirementMet) Color(0xFFFFD54F) else currentTheme.textColorSecondary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = rarityColor.copy(alpha = 0.2f),
                            border = BorderStroke(0.75.dp, rarityColor.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = ach.rarityBadgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily,
                                    fontSize = 9.sp
                                ),
                                color = rarityColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "+${ach.rewardXp} XP ⭐",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = Color(0xFFFFD54F)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    val cardContext = LocalContext.current
                    Text(
                        text = ach.displayTitle(cardContext),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val displayDescription = if (ach.isHiddenSecret && !progress.isUnlocked && !progress.isClaimed) {
                        "??? (Logro Secreto • Explora la música en Rio Player)"
                    } else {
                        ach.description
                    }
                    Text(
                        text = displayDescription,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = currentTheme.textColorSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = progress.progressLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorSecondary
                    )
                    Text(
                        text = "${(progress.progressFraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = accentColor
                    )
                }
                LinearProgressIndicator(
                    progress = { progress.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = accentColor,
                    trackColor = currentTheme.surfaceColor.copy(alpha = 0.7f)
                )
            }

            if (rewardTheme != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = rewardTheme.cardContainerColor.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(listOf(Color(0xFFC62828), Color(0xFFFFD54F), Color(0xFF2E7D32)))
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = rewardTheme.primaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (progress.isClaimed) {
                                "Tema Especial desbloqueado: ${rewardTheme.title}"
                            } else {
                                "Recompensa: Tema Especial ${rewardTheme.title}"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = rewardTheme.textColorPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            when {
                progress.isClaimed -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (rewardTheme != null) {
                            val isAlreadyActive = currentTheme == rewardTheme
                            Button(
                                onClick = { if (!isAlreadyActive) onApplyRewardThemeClick(rewardTheme) },
                                enabled = !isAlreadyActive,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFFD54F),
                                    contentColor = Color.Black,
                                    disabledContainerColor = Color(0xFF2E7D32).copy(alpha = 0.35f),
                                    disabledContentColor = Color(0xFFFFFBF0)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isAlreadyActive) "Tema ${rewardTheme.title} activo ✅" else "Aplicar tema ${rewardTheme.title}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (progress.isEquipped) "Insignia equipada" else "Reclamado",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = Color(0xFF4CAF50)
                                )
                            }
                            OutlinedButton(
                                onClick = onToggleEquipClick,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (progress.isEquipped) Color(0xFF4CAF50) else currentTheme.primaryColor)
                            ) {
                                Text(
                                    text = if (progress.isEquipped) "Quitar" else "Equipar ${ach.badgeEmoji}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = if (progress.isEquipped) Color(0xFF4CAF50) else currentTheme.primaryColor
                                )
                            }
                        }
                    }
                }
                progress.isClaimableNow -> {
                    Button(
                        onClick = onClaimClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFD54F),
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (rewardTheme != null) {
                                "Reclamar +${ach.rewardXp} XP y desbloquear ${rewardTheme.title}"
                            } else {
                                "Reclamar recompensa (+${ach.rewardXp} XP ⭐ e insignia ${ach.badgeEmoji})"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        )
                    }
                }
                !progress.isLevelRequirementMet -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFB74D).copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color(0xFFFFB74D).copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (progress.isUnlocked) {
                                "🔒 Objetivo completado • Se habilita al llegar a Nivel ${ach.requiredLevel} (actual: Nv.$currentRpgLevel)"
                            } else {
                                "🔒 Logro de Nivel ${ach.requiredLevel} • Reclama logros de Nv.$currentRpgLevel para subir"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = Color(0xFFFFCC80),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 10.dp)
                        )
                    }
                }
                else -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = currentTheme.surfaceColor.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Completa este objetivo de Nivel ${ach.requiredLevel} para reclamar +${ach.rewardXp} XP ⭐",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 10.dp)
                        )
                    }
                }
            }

            // Admin Mode quick testing controls: claim/remove any achievement individually & test animations
            if (isAdminModeActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (progress.isClaimed) {
                        OutlinedButton(
                            onClick = onAdminUnclaimClick,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.72f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "🗑️ Quitar logro (Admin)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = Color(0xFFFF5252)
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onAdminClaimClick,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.8f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "⚡ Reclamar (Admin)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = Color(0xFF00E5FF)
                            )
                        }
                    }
                    if (ach == RioAchievementId.FORTNITE_PIRATE_TOKEN) {
                        OutlinedButton(
                            onClick = onPreviewPirateTokenClick,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.8f))
                        ) {
                            Text(
                                text = "🪙 Animación",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = Color(0xFFFFD54F)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementFilterChip(
    label: String,
    isSelected: Boolean,
    theme: PlayerThemeOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int? = null,
    badgeColor: Color = theme.primaryColor
) {
    val customization = theme.getCustomization()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (isSelected) theme.primaryColor.copy(alpha = 0.25f) else theme.cardContainerColor.copy(alpha = 0.75f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) theme.primaryColor else theme.primaryColor.copy(alpha = 0.3f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontFamily = customization.fontFamily
                ),
                color = if (isSelected) theme.primaryColor else theme.textColorPrimary
            )
            if (badgeCount != null && badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = badgeColor
                ) {
                    Text(
                        text = "$badgeCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementStatusCounterChip(
    emoji: String,
    label: String,
    count: Int,
    isSelected: Boolean,
    theme: PlayerThemeOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = theme.primaryColor
) {
    val customization = theme.getCustomization()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) accentColor.copy(alpha = 0.22f) else theme.cardContainerColor.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accentColor else accentColor.copy(alpha = 0.35f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(text = emoji, fontSize = 12.sp)
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontFamily = customization.fontFamily
                    ),
                    color = if (isSelected) accentColor else theme.textColorPrimary
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 9.5.sp,
                    fontFamily = customization.fontFamily
                ),
                color = if (isSelected) accentColor else theme.textColorSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
