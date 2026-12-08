package com.example.rio_player.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.DetectedProblem
import com.example.rio_player.data.DownloadQueueItem
import com.example.rio_player.data.DownloadTaskStatus
import com.example.rio_player.data.DownloadableCollection
import com.example.rio_player.data.DownloadableTrack
import com.example.rio_player.data.DownloaderArtworkCache
import com.example.rio_player.data.DownloaderTasteProfileStore
import com.example.rio_player.data.MusicCatalogDownloaderEngine
import com.example.rio_player.data.MusicCatalogSource
import com.example.rio_player.data.NetworkAccessDecision
import com.example.rio_player.data.NetworkUsageManager
import com.example.rio_player.data.OnlinePlaylistStore
import com.example.rio_player.data.OnlineSavedTrack
import com.example.rio_player.data.ProblemCategory
import com.example.rio_player.data.ProblemSeverity
import com.example.rio_player.data.RecommendationPlan
import com.example.rio_player.player.AudioPlayerManager
import com.example.rio_player.player.DownloaderPreviewPlayer
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Playlist
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

private enum class DownloaderTab(val label: String) {
    EXPLORE("Explorar"),
    QUEUE("Descargas"),
    DIRECT_URL("Enlace")
}

private data class GenreFeedOption(
    val key: String,
    val label: String,
    val audiusGenre: String? = null,
    val underground: Boolean = false,
    val isPersonalized: Boolean = false,
    val fallbackSearchQuery: String? = null,
    val openverseQuery: String = "music",
    val openverseFallbackQuery: String = "music",
    val archiveQuery: String = "popular music"
)

private val GENRE_FEED_OPTIONS = listOf(
    GenreFeedOption(
        key = "for_you",
        label = "✨ Para Ti",
        isPersonalized = true,
        fallbackSearchQuery = "top hits",
        openverseQuery = "pop",
        archiveQuery = "popular music"
    ),
    GenreFeedOption(
        key = "trending",
        label = "🔥 Tendencias",
        fallbackSearchQuery = "top hits",
        openverseQuery = "pop",
        openverseFallbackQuery = "electronic",
        archiveQuery = "popular music"
    ),
    GenreFeedOption(
        key = "underground",
        label = "🌌 Underground",
        underground = true,
        fallbackSearchQuery = "indie underground",
        openverseQuery = "indie",
        openverseFallbackQuery = "electronic",
        archiveQuery = "underground indie music"
    ),
    GenreFeedOption(
        key = "electronic",
        label = "🎛️ Electrónica",
        audiusGenre = "Electronic",
        fallbackSearchQuery = "electronic",
        openverseQuery = "electronic",
        openverseFallbackQuery = "synth",
        archiveQuery = "electronic music"
    ),
    GenreFeedOption(
        key = "hiphop",
        label = "🎤 Hip-Hop",
        audiusGenre = "Hip-Hop/Rap",
        fallbackSearchQuery = "hip hop",
        openverseQuery = "hip hop",
        openverseFallbackQuery = "beats",
        archiveQuery = "hip hop rap"
    ),
    GenreFeedOption(
        key = "pop",
        label = "🎵 Pop",
        audiusGenre = "Pop",
        fallbackSearchQuery = "pop",
        openverseQuery = "pop",
        openverseFallbackQuery = "indie",
        archiveQuery = "pop music"
    ),
    GenreFeedOption(
        key = "latin",
        label = "💃 Latin",
        audiusGenre = "Latin",
        fallbackSearchQuery = "latin",
        openverseQuery = "latin",
        openverseFallbackQuery = "guitar",
        archiveQuery = "latin music"
    ),
    GenreFeedOption(
        key = "lofi",
        label = "☕ Lo-Fi",
        audiusGenre = "Lo-Fi",
        fallbackSearchQuery = "lofi chill beats",
        openverseQuery = "lofi",
        openverseFallbackQuery = "chill",
        archiveQuery = "lofi chill beats"
    ),
    GenreFeedOption(
        key = "rock",
        label = "🎸 Rock",
        audiusGenre = "Rock",
        fallbackSearchQuery = "rock",
        openverseQuery = "rock",
        openverseFallbackQuery = "guitar",
        archiveQuery = "rock music"
    ),
    GenreFeedOption(
        key = "rnb",
        label = "🎹 R&B",
        audiusGenre = "R&B/Soul",
        fallbackSearchQuery = "rnb soul",
        openverseQuery = "soul",
        openverseFallbackQuery = "funk",
        archiveQuery = "soul rnb music"
    ),
    GenreFeedOption(
        key = "house",
        label = "🏠 House",
        audiusGenre = "House",
        fallbackSearchQuery = "house music",
        openverseQuery = "house",
        openverseFallbackQuery = "electronic",
        archiveQuery = "house electronic music"
    ),
    GenreFeedOption(
        key = "edm",
        label = "⚡ EDM",
        audiusGenre = "Dance & EDM",
        fallbackSearchQuery = "dance edm",
        openverseQuery = "dance",
        openverseFallbackQuery = "electronic",
        archiveQuery = "edm dance music"
    ),
    GenreFeedOption(
        key = "soundtrack",
        label = "🎮 OST / Cine",
        audiusGenre = "Soundtrack",
        fallbackSearchQuery = "soundtrack instrumental",
        openverseQuery = "soundtrack",
        openverseFallbackQuery = "ambient",
        archiveQuery = "soundtrack instrumental"
    ),
    GenreFeedOption(
        key = "classical",
        label = "🎻 Clásica",
        audiusGenre = "Classical",
        fallbackSearchQuery = "classical piano orchestra",
        openverseQuery = "classical",
        openverseFallbackQuery = "piano",
        archiveQuery = "classical piano orchestra"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioDownloaderScreen(
    currentTheme: PlayerThemeOption,
    onBackClick: () -> Unit,
    onDownloadCompleted: () -> Unit,
    onReportBugClick: (DetectedProblem) -> Unit = {},
    playlists: List<Playlist> = emptyList(),
    onSaveOnlineTrackToPlaylist: (DownloadableTrack, Playlist) -> Unit = { _, _ -> },
    onRemoveOnlineTrackFromPlaylist: (String, Playlist) -> Unit = { _, _ -> },
    onCreatePlaylistAndAddOnlineTrack: (
        id: String,
        name: String,
        description: String,
        gradient: List<Color>,
        coverImagePath: String?,
        track: DownloadableTrack
    ) -> Unit = { _, _, _, _, _, _ -> },
    onOpenPlaylistsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    playerManager: AudioPlayerManager? = null
) {
    val context = LocalContext.current
    val customization = currentTheme.getCustomization()
    val scope = rememberCoroutineScope()
    val toastState = rememberRioToastState()
    val onPrimaryColor = remember(currentTheme) {
        if (currentTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    var activeTab by remember { mutableStateOf(DownloaderTab.EXPLORE) }
    var searchQuery by remember { mutableStateOf("") }
    var activeQuery by remember { mutableStateOf("") }
    var selectedSource by remember { mutableStateOf(MusicCatalogSource.ALL) }
    var selectedGenre by remember { mutableStateOf(GENRE_FEED_OPTIONS.first()) }

    val tasteStore = remember(context) { DownloaderTasteProfileStore.getInstance(context) }
    val onlinePlaylistStore = remember(context) { OnlinePlaylistStore.getInstance(context) }
    val onlineSavedTracks by onlinePlaylistStore.tracks.collectAsState()
    val savedPlaylistsCountByTrackId = remember(playlists) {
        val counts = HashMap<String, Int>()
        for (p in playlists) {
            for (songId in p.songIds) {
                counts[songId] = (counts[songId] ?: 0) + 1
            }
        }
        counts
    }
    var trackPendingPlaylistSave by remember { mutableStateOf<DownloadableTrack?>(null) }
    var trackPendingNewPlaylist by remember { mutableStateOf<DownloadableTrack?>(null) }
    var currentRecommendationPlan by remember { mutableStateOf(RecommendationPlan()) }
    var showClearTasteDialog by remember { mutableStateOf(false) }
    var isResolvingDirectLink by remember { mutableStateOf(false) }

    var tracks by remember { mutableStateOf<List<DownloadableTrack>>(emptyList()) }
    var collections by remember { mutableStateOf<List<DownloadableCollection>>(emptyList()) }
    var isLoadingFeed by remember { mutableStateOf(false) }
    var feedErrorMessage by remember { mutableStateOf<String?>(null) }
    var activeFeedJob by remember { mutableStateOf<Job?>(null) }
    var recentSearches by remember { mutableStateOf(getRecentDownloaderSearches(context)) }

    // Destination folder state (with custom subfolder support)
    var selectedTargetFolder by remember { mutableStateOf(getSavedDownloadFolder(context)) }
    var isFolderDropdownExpanded by remember { mutableStateOf(false) }
    var showCustomFolderDialog by remember { mutableStateOf(false) }

    // Dedicated external preview player (completely isolated from the main AudioPlayerManager)
    val previewPlayer = remember(context) { DownloaderPreviewPlayer(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var activePreviewTrack by remember { mutableStateOf<DownloadableTrack?>(null) }
    var isResolvingPreview by remember { mutableStateOf(false) }
    val previewIsPlaying by previewPlayer.isPlaying.collectAsState()
    val previewIsBuffering by previewPlayer.isBuffering.collectAsState()
    val previewPlaybackError by previewPlayer.playbackError.collectAsState()
    val isPreviewLoading = isResolvingPreview || previewIsBuffering
    val isPlaying = previewIsPlaying

    val stopPreviewAndExit: () -> Unit = {
        previewPlayer.stop()
        activePreviewTrack = null
        onBackClick()
    }

    // Intercept system back so the external preview player stops instantly before exit animation
    BackHandler(enabled = true) {
        stopPreviewAndExit()
    }

    // Automatically stop when leaving the app and release ExoPlayer when leaving this screen
    DisposableEffect(previewPlayer, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                previewPlayer.stop()
                activePreviewTrack = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            previewPlayer.release()
        }
    }

    LaunchedEffect(previewPlaybackError) {
        val err = previewPlaybackError
        if (!err.isNullOrBlank()) {
            toastState.show("Error en vista previa: $err")
        }
    }

    // Collection / Album / Playlist explorer bottom sheet
    var openedCollection by remember { mutableStateOf<DownloadableCollection?>(null) }
    var collectionTracks by remember { mutableStateOf<List<DownloadableTrack>>(emptyList()) }
    var isCollectionLoading by remember { mutableStateOf(false) }

    // Edit metadata before download dialog
    var trackPendingEdit by remember { mutableStateOf<DownloadableTrack?>(null) }

    // Direct URL tab state
    var directUrlInput by remember { mutableStateOf("") }
    var directTitleInput by remember { mutableStateOf("") }
    var directArtistInput by remember { mutableStateOf("") }

    // Download Queue Manager state
    val downloadQueue = remember { mutableStateListOf<DownloadQueueItem>() }
    var activeDownloadJob by remember { mutableStateOf<Job?>(null) }
    var activeDownloadQueueId by remember { mutableStateOf<String?>(null) }
    val recordedErrorProblems = remember { mutableMapOf<String, DetectedProblem>() }

    val networkUsageSettings by NetworkUsageManager.settings.collectAsState()
    val currentNetworkDecision = remember(networkUsageSettings) {
        NetworkUsageManager.checkNetworkAllowed(context)
    }

    val activeDownloadCount = downloadQueue.count {
        it.status == DownloadTaskStatus.QUEUED ||
            it.status == DownloadTaskStatus.DOWNLOADING ||
            it.status == DownloadTaskStatus.VERIFYING
    }

    val availableFolderOptions = remember(selectedTargetFolder) {
        val defaults = listOf(
            "Music" to "/Música (Predeterminada)",
            "Download" to "/Downloads (Descargas)",
            "Music/RioPlayer" to "/Música/RioPlayer",
            "Podcasts" to "/Podcasts"
        )
        if (defaults.none { it.first == selectedTargetFolder }) {
            defaults + (selectedTargetFolder to "/$selectedTargetFolder (Personalizada)")
        } else {
            defaults
        }
    }

    fun openExternalMusicLink(url: String?) {
        val clean = url?.trim() ?: return
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            toastState.show("No se pudo abrir el enlace externo")
        }
    }

    fun openSaveOnlineToPlaylist(track: DownloadableTrack) {
        trackPendingPlaylistSave = track
    }

    // Load Personalized "Para Ti", Trending Feed, or Genre Discovery (100% off main thread)
    fun loadDiscoveryFeed(genre: GenreFeedOption, source: MusicCatalogSource, forceRefresh: Boolean = false) {
        val netCheck = NetworkUsageManager.checkNetworkAllowed(context)
        if (netCheck is NetworkAccessDecision.Blocked) {
            feedErrorMessage = NetworkUsageManager.getBlockedMessage(context, netCheck.reason)
            return
        }
        activeFeedJob?.cancel()
        isLoadingFeed = true
        feedErrorMessage = null
        lateinit var launchedJob: Job
        launchedJob = scope.launch {
            try {
                if (genre.isPersonalized) {
                    val localStatsSnapshot = playerManager?.listeningStatsStore?.snapshot?.value
                    val savedOnlineSnapshot = onlinePlaylistStore.tracks.value
                    val plan = withContext(Dispatchers.Default) {
                        tasteStore.buildRecommendationPlan(
                            localStats = localStatsSnapshot,
                            onlineSavedTracks = savedOnlineSnapshot
                        )
                    }
                    currentRecommendationPlan = plan
                    val (recommendedTracks, recommendedPlaylists) = MusicCatalogDownloaderEngine.fetchPersonalizedRecommendations(
                        plan = plan,
                        tasteStore = tasteStore,
                        sourceFilter = source,
                        forceRefresh = forceRefresh
                    )
                    tracks = recommendedTracks
                    collections = recommendedPlaylists
                    if (tracks.isEmpty()) {
                        feedErrorMessage = "No se pudieron cargar recomendaciones ahora. Intenta actualizar o cambiar de fuente."
                    }
                    return@launch
                }

                val tracksDef = async {
                    when (source) {
                        MusicCatalogSource.DOWNLOADABLE -> {
                            MusicCatalogDownloaderEngine.fetchDownloadableCategoryFeed(
                                audiusGenre = genre.audiusGenre,
                                underground = genre.underground,
                                openverseQuery = genre.openverseQuery,
                                openverseFallbackQuery = genre.openverseFallbackQuery,
                                archiveQuery = genre.archiveQuery,
                                audiusFallbackQuery = genre.fallbackSearchQuery,
                                limit = 28
                            )
                        }
                        MusicCatalogSource.AUDIUS -> {
                            val list = MusicCatalogDownloaderEngine.fetchAudiusTrending(
                                genre = genre.audiusGenre,
                                underground = genre.underground,
                                limit = 25
                            )
                            if (list.isNotEmpty()) {
                                list
                            } else {
                                val allTime = MusicCatalogDownloaderEngine.fetchAudiusTrending(
                                    genre = genre.audiusGenre,
                                    underground = false,
                                    time = "allTime",
                                    limit = 25
                                )
                                if (allTime.isNotEmpty()) {
                                    allTime
                                } else {
                                    val fbQuery = genre.fallbackSearchQuery ?: genre.audiusGenre
                                    if (!fbQuery.isNullOrBlank()) {
                                        MusicCatalogDownloaderEngine.searchAudiusTracks(fbQuery, limit = 25)
                                    } else emptyList()
                                }
                            }
                        }
                        MusicCatalogSource.DEEZER -> {
                            val q = genre.fallbackSearchQuery ?: genre.audiusGenre
                            if (genre.key == "trending" || q.isNullOrBlank()) MusicCatalogDownloaderEngine.fetchDeezerChartTracks(limit = 22)
                            else MusicCatalogDownloaderEngine.searchDeezerTracks(q, limit = 22)
                        }
                        MusicCatalogSource.ITUNES -> {
                            val q = genre.fallbackSearchQuery ?: genre.audiusGenre ?: "top hits"
                            MusicCatalogDownloaderEngine.searchItunesTracks(q, limit = 22)
                        }
                        MusicCatalogSource.OPENVERSE -> {
                            MusicCatalogDownloaderEngine.searchOpenverseMusic(
                                query = genre.openverseQuery,
                                pageSize = 22,
                                fallbackQuery = genre.openverseFallbackQuery
                            )
                        }
                        MusicCatalogSource.ARCHIVE -> {
                            MusicCatalogDownloaderEngine.searchArchiveAudio(
                                query = genre.archiveQuery,
                                limit = 18,
                                fallbackQuery = "music"
                            )
                        }
                        MusicCatalogSource.YOUTUBE -> emptyList()
                        MusicCatalogSource.ALL -> {
                            val downloadableDef = async {
                                MusicCatalogDownloaderEngine.fetchDownloadableCategoryFeed(
                                    audiusGenre = genre.audiusGenre,
                                    underground = genre.underground,
                                    openverseQuery = genre.openverseQuery,
                                    openverseFallbackQuery = genre.openverseFallbackQuery,
                                    archiveQuery = genre.archiveQuery,
                                    audiusFallbackQuery = genre.fallbackSearchQuery,
                                    limit = 16
                                )
                            }
                            val deezerDef = async {
                                val q = genre.fallbackSearchQuery ?: genre.audiusGenre
                                if (genre.key == "trending" || q.isNullOrBlank()) MusicCatalogDownloaderEngine.fetchDeezerChartTracks(limit = 14)
                                else MusicCatalogDownloaderEngine.searchDeezerTracks(q, limit = 14)
                            }
                            val dl = downloadableDef.await()
                            val d = deezerDef.await()
                            buildList {
                                var idl = 0; var id = 0
                                while (idl < dl.size || id < d.size) {
                                    if (idl < dl.size) add(dl[idl++])
                                    if (id < d.size) add(d[id++])
                                }
                            }
                        }
                    }
                }
                val playlistsDef = async {
                    if (source == MusicCatalogSource.ALL || source == MusicCatalogSource.DOWNLOADABLE || source == MusicCatalogSource.AUDIUS) {
                        withTimeoutOrNull(4500L) {
                            MusicCatalogDownloaderEngine.fetchAudiusTrendingPlaylists(limit = 10)
                        }.orEmpty()
                    } else emptyList()
                }
                tracks = tracksDef.await()
                collections = playlistsDef.await()
                if (tracks.isEmpty()) {
                    feedErrorMessage = "No se pudieron cargar pistas en esta categoría. Intenta buscar o cambiar de fuente."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                feedErrorMessage = "Error cargando catálogo: ${e.message ?: "Sin conexión"}"
            } finally {
                if (activeFeedJob === launchedJob) {
                    isLoadingFeed = false
                }
            }
        }
        activeFeedJob = launchedJob
    }

    // Execute Multi-Source Search
    fun executeSearch(queryToRun: String, source: MusicCatalogSource = selectedSource) {
        val clean = queryToRun.trim()
        if (clean.isBlank()) {
            activeQuery = ""
            loadDiscoveryFeed(selectedGenre, source)
            return
        }
        val netCheck = NetworkUsageManager.checkNetworkAllowed(context)
        if (netCheck is NetworkAccessDecision.Blocked) {
            toastState.show(NetworkUsageManager.getBlockedMessage(context, netCheck.reason), durationMs = 3600L)
            return
        }
        activeFeedJob?.cancel()
        activeQuery = clean
        searchQuery = clean
        saveRecentDownloaderSearch(context, clean)
        recentSearches = getRecentDownloaderSearches(context)
        // Fire-and-forget on background daemon thread (0 ms on UI thread!)
        tasteStore.recordSearch(clean)
        MusicCatalogDownloaderEngine.invalidatePersonalizedCache()

        isLoadingFeed = true
        feedErrorMessage = null
        lateinit var launchedJob: Job
        launchedJob = scope.launch {
            try {
                val genreParam = selectedGenre.audiusGenre?.takeIf { selectedGenre.key != "trending" && selectedGenre.key != "underground" }
                val tracksDef = async {
                    MusicCatalogDownloaderEngine.searchAcrossCatalogs(
                        query = clean,
                        sourceFilter = source,
                        genreFilter = null
                    )
                }
                val playlistsDef = async {
                    if (source == MusicCatalogSource.ALL || source == MusicCatalogSource.AUDIUS) {
                        withTimeoutOrNull(4500L) {
                            MusicCatalogDownloaderEngine.searchAudiusPlaylists(clean, limit = 8)
                        }.orEmpty()
                    } else emptyList()
                }
                val foundTracks = tracksDef.await()
                val foundPlaylists = playlistsDef.await()
                tracks = if (genreParam != null && foundTracks.size > 15) {
                    val matchingGenre = foundTracks.filter {
                        it.genre?.contains(genreParam.substringBefore("/"), ignoreCase = true) == true
                    }
                    if (matchingGenre.size >= 4) matchingGenre + (foundTracks - matchingGenre.toSet()) else foundTracks
                } else {
                    foundTracks
                }
                collections = foundPlaylists
                if (tracks.isEmpty() && collections.isEmpty()) {
                    feedErrorMessage = "No encontramos resultados para \"$clean\". Prueba otro artista, título o fuente."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                feedErrorMessage = "Error en la búsqueda: ${e.message ?: "Revisa tu conexión"}"
            } finally {
                if (activeFeedJob === launchedJob) {
                    isLoadingFeed = false
                }
            }
        }
        activeFeedJob = launchedJob
    }

    // Queue a track for download (non-blocking — user can queue multiple songs!)
    fun enqueueDownload(
        track: DownloadableTrack,
        customTitle: String = track.title,
        customArtist: String = track.artist,
        folder: String = selectedTargetFolder
    ) {
        val netCheck = NetworkUsageManager.checkNetworkAllowed(context)
        if (netCheck is NetworkAccessDecision.Blocked) {
            toastState.show(NetworkUsageManager.getBlockedMessage(context, netCheck.reason), durationMs = 3600L)
            return
        }
        val alreadyActive = downloadQueue.any {
            it.track.id == track.id &&
                (it.status == DownloadTaskStatus.QUEUED || it.status == DownloadTaskStatus.DOWNLOADING || it.status == DownloadTaskStatus.VERIFYING)
        }
        if (alreadyActive) {
            toastState.show("Esta pista ya está en la cola de descargas")
            return
        }
        val item = DownloadQueueItem(
            queueId = "${track.id}_${System.currentTimeMillis()}",
            track = track,
            targetFolder = folder,
            customTitle = customTitle.trim().ifBlank { track.title },
            customArtist = customArtist.trim().ifBlank { track.artist },
            status = DownloadTaskStatus.QUEUED,
            progress = -1f,
            statusMessage = "En cola..."
        )
        downloadQueue.add(0, item)
        // Record taste signal in background (0 ms on main thread)
        tasteStore.recordTrackDownload(track.copy(title = item.customTitle, artist = item.customArtist))
        MusicCatalogDownloaderEngine.invalidatePersonalizedCache()
        toastState.show("Añadida a descargas: ${item.customTitle} ⬇️")
    }

    // Open Audius Playlist or Archive.org Album tracks bottom sheet
    fun openCollectionSheet(collection: DownloadableCollection) {
        val netCheck = NetworkUsageManager.checkNetworkAllowed(context)
        if (netCheck is NetworkAccessDecision.Blocked) {
            toastState.show(NetworkUsageManager.getBlockedMessage(context, netCheck.reason), durationMs = 3600L)
            return
        }
        openedCollection = collection
        collectionTracks = emptyList()
        isCollectionLoading = true
        scope.launch {
            collectionTracks = when (collection.source) {
                MusicCatalogSource.AUDIUS -> MusicCatalogDownloaderEngine.fetchAudiusPlaylistTracks(collection.id)
                MusicCatalogSource.ARCHIVE -> MusicCatalogDownloaderEngine.fetchArchiveItemTracks(
                    identifier = collection.id,
                    fallbackAlbum = collection.title,
                    fallbackArtist = collection.creator
                )
                else -> emptyList()
            }
            isCollectionLoading = false
        }
    }

    // Play live preview in the isolated external preview player (never overwrites main player queue)
    fun startPreview(track: DownloadableTrack) {
        val netCheck = NetworkUsageManager.checkNetworkAllowed(context)
        if (netCheck is NetworkAccessDecision.Blocked) {
            toastState.show(NetworkUsageManager.getBlockedMessage(context, netCheck.reason), durationMs = 3600L)
            return
        }
        if (track.source == MusicCatalogSource.YOUTUBE) {
            openExternalMusicLink(track.externalWebUrl ?: track.streamOrPageUrl)
            tasteStore.recordTrackPreview(track)
            return
        }
        if (activePreviewTrack?.id == track.id && !isResolvingPreview) {
            if (!previewIsPlaying && playerManager?.isPlaying?.value == true) {
                playerManager.pauseImmediately()
            }
            previewPlayer.togglePlayPause()
            return
        }
        // Gently pause main player if active so audio doesn't overlap, without altering its song/queue
        if (playerManager?.isPlaying?.value == true) {
            playerManager.pauseImmediately()
        }
        previewPlayer.stop()
        activePreviewTrack = track
        isResolvingPreview = true
        scope.launch {
            val resolved = MusicCatalogDownloaderEngine.fetchDirectAudioStream(track.streamOrPageUrl)
            if (resolved != null && (resolved.url.startsWith("http://") || resolved.url.startsWith("https://"))) {
                val durSec = resolved.durationSeconds
                    ?: track.durationSeconds.takeIf { it > 0 }
                    ?: MusicCatalogDownloaderEngine.parseDurationToSeconds(track.durationText)
                val updatedTrack = track.copy(
                    durationSeconds = durSec,
                    durationText = MusicCatalogDownloaderEngine.formatDuration(durSec)
                )
                activePreviewTrack = updatedTrack
                previewPlayer.playUrl(resolved.url, fallbackDurationSeconds = durSec)
                tasteStore.recordTrackPreview(updatedTrack)
                toastState.show("Reproduciendo vista previa (${resolved.extension.uppercase()}) 🎵")
            } else {
                activePreviewTrack = null
                toastState.show("No se pudo reproducir la vista previa de esta pista")
            }
            isResolvingPreview = false
        }
    }

    // Initial load of personalized "Para Ti" feed when screen opens
    LaunchedEffect(Unit) {
        playerManager?.listeningStatsStore?.ensureSnapshotFresh()
        if (tracks.isEmpty() && currentNetworkDecision !is NetworkAccessDecision.Blocked) {
            loadDiscoveryFeed(selectedGenre, selectedSource)
        }
    }

    // Background sequential download queue processor
    val nextQueuedId = downloadQueue.lastOrNull { it.status == DownloadTaskStatus.QUEUED }?.queueId
    LaunchedEffect(nextQueuedId, activeDownloadQueueId) {
        if (activeDownloadQueueId != null || nextQueuedId == null) return@LaunchedEffect
        val idx = downloadQueue.indexOfFirst { it.queueId == nextQueuedId }
        if (idx < 0) return@LaunchedEffect
        val item = downloadQueue[idx]
        activeDownloadQueueId = item.queueId

        fun updateItem(transform: (DownloadQueueItem) -> DownloadQueueItem) {
            val currentIdx = downloadQueue.indexOfFirst { it.queueId == item.queueId }
            if (currentIdx >= 0) {
                downloadQueue[currentIdx] = transform(downloadQueue[currentIdx])
            }
        }

        activeDownloadJob = scope.launch {
            updateItem {
                it.copy(
                    status = DownloadTaskStatus.DOWNLOADING,
                    progress = -1f,
                    statusMessage = "Conectando con ${it.track.source.displayName}..."
                )
            }
            try {
                MusicCatalogDownloaderEngine.downloadTrackToMediaStore(
                    context = context,
                    targetFolder = item.targetFolder,
                    url = item.track.streamOrPageUrl,
                    title = item.customTitle,
                    artist = item.customArtist,
                    album = item.track.album,
                    onProgress = { progress, msg ->
                        updateItem {
                            it.copy(
                                status = if (progress >= 0.97f) DownloadTaskStatus.VERIFYING else DownloadTaskStatus.DOWNLOADING,
                                progress = progress,
                                statusMessage = msg
                            )
                        }
                    },
                    onSuccess = { savedName ->
                        updateItem {
                            it.copy(
                                status = DownloadTaskStatus.COMPLETED,
                                progress = 1f,
                                statusMessage = "Guardado: $savedName",
                                savedFileName = savedName,
                                errorMessage = null,
                                completedAtMs = System.currentTimeMillis()
                            )
                        }
                        toastState.show("Descarga completa: ${item.customTitle} ✅")
                        scope.launch {
                            delay(500)
                            onDownloadCompleted()
                        }
                    },
                    onError = { errMsg ->
                        updateItem {
                            it.copy(
                                status = DownloadTaskStatus.FAILED,
                                progress = 0f,
                                statusMessage = errMsg,
                                errorMessage = errMsg
                            )
                        }
                        if (NetworkUsageManager.checkNetworkAllowed(context) !is NetworkAccessDecision.Blocked) {
                            recordedErrorProblems[item.queueId] = BugReportManager.recordProblem(
                                context = context,
                                category = ProblemCategory.DOWNLOAD_ERROR,
                                severity = ProblemSeverity.INFO_WARNING,
                                titleEs = "Fallo al descargar pista",
                                titleEn = "Track download failed",
                                summaryEs = errMsg,
                                summaryEn = errMsg,
                                technicalDetails = "Source: ${item.track.source}\nTrack: ${item.customTitle}\nFolder: ${item.targetFolder}\nError: $errMsg"
                            )
                        }
                    }
                )
            } catch (_: CancellationException) {
                updateItem {
                    it.copy(
                        status = DownloadTaskStatus.CANCELLED,
                        progress = 0f,
                        statusMessage = "Descarga cancelada"
                    )
                }
            } finally {
                if (activeDownloadQueueId == item.queueId) {
                    activeDownloadQueueId = null
                    activeDownloadJob = null
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        SpecialThemeBackgroundOverlay(theme = currentTheme)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { RioToastHost(toastState = toastState, theme = currentTheme) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = currentTheme.primaryColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = "Explorar y Descargar",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Audius • Deezer • iTunes • Openverse • Archive • YouTube",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = customization.fontFamily,
                                        fontSize = 10.sp
                                    ),
                                    color = currentTheme.textColorSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = stopPreviewAndExit) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = currentTheme.textColorPrimary
                            )
                        }
                    },
                    actions = {
                        // Queue counter pill button
                        Surface(
                            onClick = { activeTab = DownloaderTab.QUEUE },
                            shape = RoundedCornerShape(50),
                            color = if (activeDownloadCount > 0) currentTheme.primaryColor else currentTheme.cardContainerColor.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.55f)),
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Cola de descargas",
                                    tint = if (activeDownloadCount > 0) onPrimaryColor else currentTheme.primaryColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (activeDownloadCount > 0) "$activeDownloadCount" else "${downloadQueue.size}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = if (activeDownloadCount > 0) onPrimaryColor else currentTheme.textColorPrimary
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            bottomBar = {
                AnimatedVisibility(
                    visible = activePreviewTrack != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    activePreviewTrack?.let { previewTrack ->
                        SoundCloudDockedPreviewPlayer(
                            track = previewTrack,
                            isLoading = isPreviewLoading,
                            isPlaying = isPlaying,
                            previewPlayer = previewPlayer,
                            theme = currentTheme,
                            onPrimaryColor = onPrimaryColor,
                            onTogglePlayPause = {
                                if (!isPlaying && playerManager?.isPlaying?.value == true) {
                                    playerManager.pauseImmediately()
                                }
                                previewPlayer.togglePlayPause()
                            },
                            onDownloadClick = {
                                if (previewTrack.canDownload) {
                                    enqueueDownload(previewTrack)
                                } else {
                                    openSaveOnlineToPlaylist(previewTrack)
                                }
                            },
                            isSavedOnline = (savedPlaylistsCountByTrackId[previewTrack.id] ?: 0) > 0,
                            onClose = {
                                previewPlayer.stop()
                                activePreviewTrack = null
                            }
                        )
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // SoundCloud-style Mode Switcher Tabs (Explorar | Descargas | Enlace)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DownloaderTab.entries.forEach { tab ->
                        val isSelected = (activeTab == tab)
                        val icon = when (tab) {
                            DownloaderTab.EXPLORE -> Icons.Default.Explore
                            DownloaderTab.QUEUE -> Icons.Default.Download
                            DownloaderTab.DIRECT_URL -> Icons.Default.Link
                        }
                        val labelText = if (tab == DownloaderTab.QUEUE && activeDownloadCount > 0) {
                            "${tab.label} ($activeDownloadCount)"
                        } else {
                            tab.label
                        }
                        Surface(
                            onClick = { activeTab = tab },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) currentTheme.primaryColor else currentTheme.cardContainerColor.copy(alpha = 0.85f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) currentTheme.primaryColor else currentTheme.primaryColor.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) onPrimaryColor else currentTheme.primaryColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = labelText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = if (isSelected) onPrimaryColor else currentTheme.textColorPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Offline / Network policy warning banner
                if (currentNetworkDecision is NetworkAccessDecision.Blocked) {
                    val blockedMsg = NetworkUsageManager.getBlockedMessage(context, currentNetworkDecision.reason)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = customization.cardShape,
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFB74D).copy(alpha = 0.16f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = Color(0xFFFFB74D),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = blockedMsg,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                        }
                    }
                }

                when (activeTab) {
                    DownloaderTab.EXPLORE -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = if (activePreviewTrack != null) 16.dp else 28.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 1. Search Bar Card
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = {
                                            Text(
                                                text = "Buscar canción, artista, remix o álbum...",
                                                color = currentTheme.textColorSecondary,
                                                fontFamily = customization.fontFamily,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { executeSearch(searchQuery) }),
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor
                                            )
                                        },
                                        trailingIcon = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (searchQuery.isNotEmpty()) {
                                                    IconButton(
                                                        onClick = {
                                                            searchQuery = ""
                                                            if (activeQuery.isNotEmpty()) {
                                                                activeQuery = ""
                                                                loadDiscoveryFeed(selectedGenre, selectedSource)
                                                            }
                                                        }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Clear,
                                                            contentDescription = "Limpiar",
                                                            tint = currentTheme.textColorSecondary
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    onClick = { executeSearch(searchQuery) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = currentTheme.primaryColor,
                                                    modifier = Modifier.padding(end = 6.dp)
                                                ) {
                                                    Text(
                                                        text = "Buscar",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = customization.fontFamily
                                                        ),
                                                        color = onPrimaryColor,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                                    )
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = currentTheme.primaryColor,
                                            unfocusedBorderColor = currentTheme.primaryColor.copy(alpha = 0.35f),
                                            focusedContainerColor = currentTheme.cardContainerColor.copy(alpha = 0.88f),
                                            unfocusedContainerColor = currentTheme.cardContainerColor.copy(alpha = 0.72f)
                                        )
                                    )

                                    // Recent searches quick chips
                                    if (recentSearches.isNotEmpty() && activeQuery.isBlank()) {
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            items(recentSearches, key = { it }) { recent ->
                                                Surface(
                                                    onClick = { executeSearch(recent) },
                                                    shape = RoundedCornerShape(50),
                                                    color = currentTheme.cardContainerColor.copy(alpha = 0.78f),
                                                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.25f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Schedule,
                                                            contentDescription = null,
                                                            tint = currentTheme.textColorSecondary,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = recent,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                            color = currentTheme.textColorPrimary,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Multi-Source Filter Pills (Todos / Solo Descargables / Audius / Deezer / iTunes / Openverse / Archive)
                            item {
                                val visibleSources = remember {
                                    listOf(
                                        MusicCatalogSource.ALL,
                                        MusicCatalogSource.DOWNLOADABLE,
                                        MusicCatalogSource.AUDIUS,
                                        MusicCatalogSource.DEEZER,
                                        MusicCatalogSource.ITUNES,
                                        MusicCatalogSource.OPENVERSE,
                                        MusicCatalogSource.ARCHIVE
                                    )
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(visibleSources, key = { it.name }) { source ->
                                        val selected = (selectedSource == source)
                                        Surface(
                                            onClick = {
                                                if (selectedSource != source) {
                                                    selectedSource = source
                                                    if (activeQuery.isNotBlank()) {
                                                        executeSearch(activeQuery, source)
                                                    } else {
                                                        loadDiscoveryFeed(selectedGenre, source)
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) currentTheme.primaryColor.copy(alpha = 0.24f) else currentTheme.cardContainerColor.copy(alpha = 0.75f),
                                            border = BorderStroke(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) currentTheme.primaryColor else currentTheme.textColorSecondary.copy(alpha = 0.22f)
                                            )
                                        ) {
                                            Text(
                                                text = when (source) {
                                                    MusicCatalogSource.ALL -> "🌐 Todos"
                                                    MusicCatalogSource.DOWNLOADABLE -> "⬇️ Solo Descargables"
                                                    MusicCatalogSource.AUDIUS -> "⚡ Audius"
                                                    MusicCatalogSource.DEEZER -> "🎵 Deezer (Online)"
                                                    MusicCatalogSource.ITUNES -> "🍎 iTunes (Online)"
                                                    MusicCatalogSource.OPENVERSE -> "🎧 Openverse CC"
                                                    MusicCatalogSource.ARCHIVE -> "🏛️ Archive.org"
                                                    MusicCatalogSource.YOUTUBE -> "▶️ YouTube"
                                                },
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (selected) currentTheme.primaryColor else currentTheme.textColorPrimary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 3. SoundCloud-style Genre & Discovery Strip
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(GENRE_FEED_OPTIONS, key = { it.key }) { genre ->
                                        val isChosen = (selectedGenre.key == genre.key && activeQuery.isBlank())
                                        Surface(
                                            onClick = {
                                                selectedGenre = genre
                                                activeQuery = ""
                                                searchQuery = ""
                                                loadDiscoveryFeed(genre, selectedSource)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isChosen) currentTheme.primaryColor else currentTheme.cardContainerColor.copy(alpha = 0.65f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isChosen) currentTheme.primaryColor else currentTheme.primaryColor.copy(alpha = 0.20f)
                                            )
                                        ) {
                                            Text(
                                                text = genre.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (isChosen) onPrimaryColor else currentTheme.textColorPrimary,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Compact Destination Folder Strip
                            item {
                                Surface(
                                    onClick = { activeTab = DownloaderTab.QUEUE },
                                    shape = RoundedCornerShape(12.dp),
                                    color = currentTheme.cardContainerColor.copy(alpha = 0.68f),
                                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.22f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Folder,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Guardar en: /$selectedTargetFolder",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorPrimary
                                            )
                                        }
                                        Text(
                                            text = "Cambiar ›",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.primaryColor
                                        )
                                    }
                                }
                            }

                            if (isLoadingFeed) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                            color = currentTheme.primaryColor,
                                            trackColor = currentTheme.primaryColor.copy(alpha = 0.2f)
                                        )
                                        Text(
                                            text = if (activeQuery.isNotBlank()) {
                                                "Buscando \"$activeQuery\" en catálogos abiertos..."
                                            } else {
                                                "Cargando ${selectedGenre.label}..."
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                            color = currentTheme.textColorSecondary
                                        )
                                    }
                                }
                            }

                            // Personalized "Para Ti" Taste Context Banner
                            if (selectedGenre.isPersonalized && activeQuery.isBlank() && !isLoadingFeed) {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = customization.cardShape,
                                        colors = CardDefaults.cardColors(
                                            containerColor = currentTheme.primaryColor.copy(alpha = 0.13f)
                                        ),
                                        border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.35f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.AutoAwesome,
                                                        contentDescription = null,
                                                        tint = currentTheme.primaryColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = if (currentRecommendationPlan.hasPersonalSignals) {
                                                            "Recomendado según tus gustos"
                                                        } else {
                                                            "Recomendado para ti"
                                                        },
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontFamily = customization.fontFamily
                                                        ),
                                                        color = currentTheme.textColorPrimary
                                                    )
                                                }
                                                if (currentRecommendationPlan.hasPersonalSignals) {
                                                    IconButton(
                                                        onClick = { showClearTasteDialog = true },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.DeleteSweep,
                                                            contentDescription = "Limpiar historial de gustos",
                                                            tint = currentTheme.textColorSecondary,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            if (currentRecommendationPlan.hasPersonalSignals && currentRecommendationPlan.reasonBadges.isNotEmpty()) {
                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    items(currentRecommendationPlan.reasonBadges, key = { it }) { badge ->
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = currentTheme.cardContainerColor.copy(alpha = 0.85f),
                                                            border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.35f))
                                                        ) {
                                                            Text(
                                                                text = "♪ $badge",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontFamily = customization.fontFamily
                                                                ),
                                                                color = currentTheme.primaryColor,
                                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Text(
                                                    text = "Escucha tu música en Rio Player o busca y prueba pistas aquí para afinar tus recomendaciones automáticamente.",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                    color = currentTheme.textColorSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 4. SoundCloud-style Playlists / Sets Carousel
                            if (collections.isNotEmpty() && !isLoadingFeed) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = if (activeQuery.isNotBlank()) "Playlists encontradas" else "Playlists destacadas",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorPrimary
                                            )
                                        }
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            items(collections, key = { it.id }) { collection ->
                                                SoundCloudPlaylistCard(
                                                    collection = collection,
                                                    theme = currentTheme,
                                                    onClick = { openCollectionSheet(collection) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Error / Empty message
                            if (!isLoadingFeed && feedErrorMessage != null && tracks.isEmpty()) {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = customization.cardShape,
                                        colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = feedErrorMessage ?: "",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    if (activeQuery.isNotBlank()) executeSearch(activeQuery)
                                                    else loadDiscoveryFeed(selectedGenre, selectedSource)
                                                }
                                            ) {
                                                Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Reintentar", fontFamily = customization.fontFamily)
                                            }
                                        }
                                    }
                                }
                            }

                            // 5. Track Feed Header
                            if (tracks.isNotEmpty() && !isLoadingFeed) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (activeQuery.isNotBlank()) {
                                                "Resultados (${tracks.size})"
                                            } else {
                                                "${selectedGenre.label} (${tracks.size})"
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.primaryColor
                                        )
                                        TextButton(
                                            onClick = {
                                                if (activeQuery.isNotBlank()) executeSearch(activeQuery)
                                                else loadDiscoveryFeed(selectedGenre, selectedSource, forceRefresh = true)
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Actualizar",
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Actualizar",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.primaryColor
                                            )
                                        }
                                    }
                                }

                                // 6. SoundCloud-style Track Cards
                                items(tracks, key = { it.id }) { track ->
                                    val queueEntry = downloadQueue.firstOrNull { it.track.id == track.id }
                                    val isThisPreviewing = activePreviewTrack?.id == track.id
                                    val savedPlaylistCount = savedPlaylistsCountByTrackId[track.id] ?: 0

                                    SoundCloudTrackCard(
                                        track = track,
                                        theme = currentTheme,
                                        onPrimaryColor = onPrimaryColor,
                                        isPreviewActive = isThisPreviewing,
                                        isPlaying = isPlaying && isThisPreviewing,
                                        isPreviewLoading = isPreviewLoading && isThisPreviewing,
                                        savedPlaylistCount = savedPlaylistCount,
                                        queueStatus = queueEntry?.status,
                                        queueProgress = queueEntry?.progress ?: -1f,
                                        onPlayClick = { startPreview(track) },
                                        onDownloadClick = { enqueueDownload(track) },
                                        onToggleOnlineSave = { openSaveOnlineToPlaylist(track) },
                                        onOpenExternalClick = track.externalWebUrl?.let { webUrl -> { openExternalMusicLink(webUrl) } },
                                        onEditDownloadClick = { trackPendingEdit = track },
                                        onOpenCollectionClick = if (track.isCollection && !track.collectionId.isNullOrBlank()) {
                                            {
                                                openCollectionSheet(
                                                    DownloadableCollection(
                                                        id = track.collectionId,
                                                        title = track.title,
                                                        creator = track.artist,
                                                        source = track.source,
                                                        artworkUrl = track.artworkUrl
                                                    )
                                                )
                                            }
                                        } else null
                                    )
                                }
                            }
                        }
                    }

                    DownloaderTab.QUEUE -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Destination folder picker card
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = customization.cardShape,
                                    colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(imageVector = Icons.Default.Folder, contentDescription = null, tint = currentTheme.primaryColor)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Carpeta de Descargas",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorPrimary
                                            )
                                        }

                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = { isFolderDropdownExpanded = true },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                val label = availableFolderOptions.find { it.first == selectedTargetFolder }?.second
                                                    ?: "/$selectedTargetFolder"
                                                Text(
                                                    text = "📁 $label",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.primaryColor
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = isFolderDropdownExpanded,
                                                onDismissRequest = { isFolderDropdownExpanded = false }
                                            ) {
                                                availableFolderOptions.forEach { (folderKey, folderLabel) ->
                                                    DropdownMenuItem(
                                                        text = { Text(folderLabel, fontFamily = customization.fontFamily) },
                                                        onClick = {
                                                            selectedTargetFolder = folderKey
                                                            saveDownloadFolder(context, folderKey)
                                                            isFolderDropdownExpanded = false
                                                        }
                                                    )
                                                }
                                                HorizontalDivider()
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = "+ Subcarpeta personalizada en /Música...",
                                                            fontWeight = FontWeight.Bold,
                                                            color = currentTheme.primaryColor,
                                                            fontFamily = customization.fontFamily
                                                        )
                                                    },
                                                    onClick = {
                                                        isFolderDropdownExpanded = false
                                                        showCustomFolderDialog = true
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Queue header & clear completed action
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Gestor de Descargas (${downloadQueue.size})",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.primaryColor
                                    )
                                    val hasFinished = downloadQueue.any {
                                        it.status == DownloadTaskStatus.COMPLETED ||
                                            it.status == DownloadTaskStatus.FAILED ||
                                            it.status == DownloadTaskStatus.CANCELLED
                                    }
                                    if (hasFinished) {
                                        TextButton(
                                            onClick = {
                                                downloadQueue.removeAll {
                                                    it.status == DownloadTaskStatus.COMPLETED ||
                                                        it.status == DownloadTaskStatus.FAILED ||
                                                        it.status == DownloadTaskStatus.CANCELLED
                                                }
                                            }
                                        ) {
                                            Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Limpiar", fontFamily = customization.fontFamily)
                                        }
                                    }
                                }
                            }

                            if (downloadQueue.isEmpty()) {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = customization.cardShape,
                                        colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LibraryMusic,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor.copy(alpha = 0.7f),
                                                modifier = Modifier.size(40.dp)
                                            )
                                            Text(
                                                text = "Tu cola de descargas está vacía",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorPrimary
                                            )
                                            Text(
                                                text = "Explora tendencias, playlists o busca en Audius, Openverse CC y Archive.org para descargar varias canciones a la vez.",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary
                                            )
                                            Button(
                                                onClick = { activeTab = DownloaderTab.EXPLORE },
                                                colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primaryColor)
                                            ) {
                                                Text(
                                                    text = "Ir a Explorar",
                                                    color = onPrimaryColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(downloadQueue, key = { it.queueId }) { qItem ->
                                    DownloadQueueItemCard(
                                        item = qItem,
                                        theme = currentTheme,
                                        onCancel = {
                                            if (activeDownloadQueueId == qItem.queueId) {
                                                activeDownloadJob?.cancel()
                                            } else {
                                                val idx = downloadQueue.indexOfFirst { it.queueId == qItem.queueId }
                                                if (idx >= 0) {
                                                    downloadQueue[idx] = downloadQueue[idx].copy(
                                                        status = DownloadTaskStatus.CANCELLED,
                                                        statusMessage = "Cancelada"
                                                    )
                                                }
                                            }
                                        },
                                        onRetry = {
                                            val idx = downloadQueue.indexOfFirst { it.queueId == qItem.queueId }
                                            if (idx >= 0) {
                                                downloadQueue[idx] = downloadQueue[idx].copy(
                                                    status = DownloadTaskStatus.QUEUED,
                                                    progress = -1f,
                                                    statusMessage = "Reintentando en cola...",
                                                    errorMessage = null
                                                )
                                            }
                                        },
                                        onReportBug = recordedErrorProblems[qItem.queueId]?.let { problem ->
                                            { onReportBugClick(problem) }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    DownloaderTab.DIRECT_URL -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = customization.cardShape,
                                    colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Enlaces Directos y YouTube 🔗",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.textColorPrimary
                                        )
                                        Text(
                                            text = "• Descarga local: enlaces de Audius (audius.co/...), Internet Archive (archive.org/details/...) o audio directo (.mp3, .m4a, .ogg, .flac, .wav).\n• Guardar en tus Playlists: si pegas un enlace de YouTube o YouTube Music, podrás elegir en qué lista de reproducción guardarlo y esa lista mostrará el indicador Online.",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                            color = currentTheme.textColorSecondary
                                        )

                                        OutlinedTextField(
                                            value = directUrlInput,
                                            onValueChange = { directUrlInput = it },
                                            label = { Text("Enlace de YouTube, Audius, Archive o MP3", color = currentTheme.textColorSecondary) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = currentTheme.primaryColor,
                                                unfocusedBorderColor = currentTheme.textColorSecondary.copy(alpha = 0.4f)
                                            )
                                        )

                                        OutlinedTextField(
                                            value = directTitleInput,
                                            onValueChange = { directTitleInput = it },
                                            label = { Text("Título personalizado (opcional)", color = currentTheme.textColorSecondary) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = currentTheme.primaryColor,
                                                unfocusedBorderColor = currentTheme.textColorSecondary.copy(alpha = 0.4f)
                                            )
                                        )

                                        OutlinedTextField(
                                            value = directArtistInput,
                                            onValueChange = { directArtistInput = it },
                                            label = { Text("Artista (opcional)", color = currentTheme.textColorSecondary) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = currentTheme.primaryColor,
                                                unfocusedBorderColor = currentTheme.textColorSecondary.copy(alpha = 0.4f)
                                            )
                                        )

                                        val isYouTubeLink = MusicCatalogDownloaderEngine.isYouTubeUrl(directUrlInput)

                                        Button(
                                            enabled = !isResolvingDirectLink,
                                            onClick = {
                                                val cleanUrl = directUrlInput.trim()
                                                if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                                                    toastState.show("Introduce un enlace válido que empiece por http:// o https://")
                                                    return@Button
                                                }
                                                if (MusicCatalogDownloaderEngine.isYouTubeUrl(cleanUrl)) {
                                                    isResolvingDirectLink = true
                                                    scope.launch {
                                                        val resolvedYt = MusicCatalogDownloaderEngine.resolveYouTubeOEmbed(cleanUrl)
                                                        val finalTrack = (resolvedYt ?: DownloadableTrack(
                                                            id = "yt_${cleanUrl.hashCode()}",
                                                            title = "Video de YouTube",
                                                            artist = "YouTube",
                                                            album = "YouTube",
                                                            source = MusicCatalogSource.YOUTUBE,
                                                            streamOrPageUrl = cleanUrl,
                                                            externalWebUrl = cleanUrl,
                                                            formatLabel = "YOUTUBE ONLINE",
                                                            canDownload = false
                                                        )).let { base ->
                                                            base.copy(
                                                                title = directTitleInput.trim().ifBlank { base.title },
                                                                artist = directArtistInput.trim().ifBlank { base.artist }
                                                            )
                                                        }
                                                        isResolvingDirectLink = false
                                                        directUrlInput = ""
                                                        directTitleInput = ""
                                                        directArtistInput = ""
                                                        trackPendingPlaylistSave = finalTrack
                                                    }
                                                    return@Button
                                                }

                                                val inferredTitle = directTitleInput.trim().ifBlank {
                                                    cleanUrl.substringAfterLast("/")
                                                        .substringBefore("?")
                                                        .substringBeforeLast(".")
                                                        .replace("_", " ")
                                                        .replace("-", " ")
                                                        .trim()
                                                        .ifBlank { "Audio_${System.currentTimeMillis() / 1000}" }
                                                }
                                                val manualTrack = DownloadableTrack(
                                                    id = "direct_${cleanUrl.hashCode()}",
                                                    title = inferredTitle,
                                                    artist = directArtistInput.trim().ifBlank { "Enlace Directo" },
                                                    source = when {
                                                        cleanUrl.contains("audius.co", ignoreCase = true) -> MusicCatalogSource.AUDIUS
                                                        cleanUrl.contains("archive.org", ignoreCase = true) -> MusicCatalogSource.ARCHIVE
                                                        else -> MusicCatalogSource.OPENVERSE
                                                    },
                                                    streamOrPageUrl = cleanUrl,
                                                    formatLabel = MusicCatalogDownloaderEngine.mimeToExtension(cleanUrl).uppercase()
                                                )
                                                enqueueDownload(
                                                    track = manualTrack,
                                                    customTitle = inferredTitle,
                                                    customArtist = directArtistInput.trim().ifBlank { "Artista desconocido" }
                                                )
                                                directUrlInput = ""
                                                directTitleInput = ""
                                                directArtistInput = ""
                                                activeTab = DownloaderTab.QUEUE
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primaryColor)
                                        ) {
                                            if (isResolvingDirectLink) {
                                                CircularProgressIndicator(
                                                    color = onPrimaryColor,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Obteniendo datos de YouTube...",
                                                    fontWeight = FontWeight.Bold,
                                                    color = onPrimaryColor,
                                                    fontFamily = customization.fontFamily
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = if (isYouTubeLink) Icons.AutoMirrored.Filled.PlaylistAdd else Icons.Default.Download,
                                                    contentDescription = null,
                                                    tint = onPrimaryColor
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = if (isYouTubeLink) "Guardar en una Playlist ☁️" else "Añadir a la Cola de Descargas",
                                                    fontWeight = FontWeight.Bold,
                                                    color = onPrimaryColor,
                                                    fontFamily = customization.fontFamily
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
        }

        // Collection / Playlist / Archive Album Bottom Sheet
        openedCollection?.let { collection ->
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { openedCollection = null },
                sheetState = sheetState,
                containerColor = currentTheme.cardContainerColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RemoteTrackArtwork(
                            artworkUrl = collection.artworkUrl,
                            theme = currentTheme,
                            size = 64.dp,
                            cornerRadius = 12.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = collection.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${collection.creator} • ${collection.source.displayName}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (collectionTracks.isNotEmpty()) {
                        Button(
                            onClick = {
                                collectionTracks.forEach { t -> enqueueDownload(t) }
                                toastState.show("Se añadieron ${collectionTracks.size} pistas a la cola ⬇️")
                                openedCollection = null
                                activeTab = DownloaderTab.QUEUE
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primaryColor)
                        ) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = onPrimaryColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Descargar todas las pistas (${collectionTracks.size})",
                                fontWeight = FontWeight.Bold,
                                color = onPrimaryColor,
                                fontFamily = customization.fontFamily
                            )
                        }
                    }

                    HorizontalDivider(color = currentTheme.primaryColor.copy(alpha = 0.2f))

                    if (isCollectionLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = currentTheme.primaryColor)
                        }
                    } else if (collectionTracks.isEmpty()) {
                        Text(
                            text = "No se encontraron archivos de audio reproducibles en esta colección.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(collectionTracks, key = { it.id }) { cTrack ->
                                val qEntry = downloadQueue.firstOrNull { it.track.id == cTrack.id }
                                val isThisPreviewing = activePreviewTrack?.id == cTrack.id
                                SoundCloudTrackCard(
                                    track = cTrack,
                                    theme = currentTheme,
                                    onPrimaryColor = onPrimaryColor,
                                    isPreviewActive = isThisPreviewing,
                                    isPlaying = isPlaying && isThisPreviewing,
                                    isPreviewLoading = isPreviewLoading && isThisPreviewing,
                                    queueStatus = qEntry?.status,
                                    queueProgress = qEntry?.progress ?: -1f,
                                    onPlayClick = { startPreview(cTrack) },
                                    onDownloadClick = { enqueueDownload(cTrack) },
                                    onEditDownloadClick = { trackPendingEdit = cTrack }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Optional Edit Metadata Before Queuing Download Dialog
        trackPendingEdit?.let { editTrack ->
            var titleDraft by remember(editTrack.id) { mutableStateOf(editTrack.title) }
            var artistDraft by remember(editTrack.id) { mutableStateOf(editTrack.artist) }
            AlertDialog(
                onDismissRequest = { trackPendingEdit = null },
                containerColor = currentTheme.cardContainerColor,
                shape = customization.cardShape,
                title = {
                    Text(
                        text = "Personalizar antes de descargar",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = titleDraft,
                            onValueChange = { titleDraft = it },
                            label = { Text("Título de la canción") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = artistDraft,
                            onValueChange = { artistDraft = it },
                            label = { Text("Artista") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Se guardará en /$selectedTargetFolder",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { trackPendingEdit = null }) {
                        Text("Cancelar", color = currentTheme.textColorSecondary)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            enqueueDownload(editTrack, customTitle = titleDraft, customArtist = artistDraft)
                            trackPendingEdit = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primaryColor)
                    ) {
                        Text("Descargar", color = onPrimaryColor, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // Custom Subfolder Dialog
        if (showCustomFolderDialog) {
            var folderDraft by remember { mutableStateOf("RioPlayer") }
            AlertDialog(
                onDismissRequest = { showCustomFolderDialog = false },
                containerColor = currentTheme.cardContainerColor,
                shape = customization.cardShape,
                title = {
                    Text(
                        text = "Carpeta personalizada",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Escribe el nombre de una subcarpeta dentro de /Music:",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )
                        OutlinedTextField(
                            value = folderDraft,
                            onValueChange = { folderDraft = it },
                            singleLine = true,
                            label = { Text("Ej. MisDescargas") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCustomFolderDialog = false }) {
                        Text("Cancelar", color = currentTheme.textColorSecondary)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val sanitized = folderDraft.replace(Regex("[^a-zA-Z0-9._\\- ]"), "").trim()
                            if (sanitized.isNotBlank()) {
                                val target = "Music/$sanitized"
                                selectedTargetFolder = target
                                saveDownloadFolder(context, target)
                            }
                            showCustomFolderDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primaryColor)
                    ) {
                        Text("Guardar", color = onPrimaryColor, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // Save Online Track to any User Playlist Bottom Sheet
        trackPendingPlaylistSave?.let { pendingTrack ->
            SaveOnlineTrackToPlaylistSheet(
                track = pendingTrack,
                playlists = playlists,
                theme = currentTheme,
                onPrimaryColor = onPrimaryColor,
                onDismiss = { trackPendingPlaylistSave = null },
                onTogglePlaylist = { targetPlaylist ->
                    val alreadyIn = targetPlaylist.songIds.contains(pendingTrack.id)
                    val displayName = cleanPlaylistDisplayName(targetPlaylist.name, currentTheme)
                    if (alreadyIn) {
                        onRemoveOnlineTrackFromPlaylist(pendingTrack.id, targetPlaylist)
                        toastState.show("Quitada de \"$displayName\"")
                    } else {
                        onSaveOnlineTrackToPlaylist(pendingTrack, targetPlaylist)
                        tasteStore.recordTrackPreview(pendingTrack)
                        MusicCatalogDownloaderEngine.invalidatePersonalizedCache()
                        toastState.show("Guardada en \"$displayName\" ☁️")
                    }
                },
                onCreateNewPlaylistClick = {
                    trackPendingNewPlaylist = pendingTrack
                    trackPendingPlaylistSave = null
                },
                onOpenPlaylistsClick = onOpenPlaylistsClick?.let { openPlaylists ->
                    {
                        trackPendingPlaylistSave = null
                        previewPlayer.stop()
                        activePreviewTrack = null
                        openPlaylists()
                    }
                }
            )
        }

        // Create New Playlist directly from Downloader & immediately save the online track inside
        trackPendingNewPlaylist?.let { pendingTrack ->
            PlaylistEditorDialog(
                existingPlaylist = null,
                theme = currentTheme,
                onDismiss = { trackPendingNewPlaylist = null },
                onSave = { id, name, description, gradient, coverImagePath ->
                    onCreatePlaylistAndAddOnlineTrack(id, name, description, gradient, coverImagePath, pendingTrack)
                    tasteStore.recordTrackPreview(pendingTrack)
                    MusicCatalogDownloaderEngine.invalidatePersonalizedCache()
                    trackPendingNewPlaylist = null
                    toastState.show("Playlist \"$name\" creada con canción online ☁️")
                }
            )
        }

        // Clear Personalized Taste Profile Confirmation Dialog
        if (showClearTasteDialog) {
            AlertDialog(
                onDismissRequest = { showClearTasteDialog = false },
                containerColor = currentTheme.cardContainerColor,
                shape = customization.cardShape,
                title = {
                    Text(
                        text = "Limpiar historial de gustos",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary
                    )
                },
                text = {
                    Text(
                        text = "Se borrarán tus búsquedas recientes y el perfil de gustos del descargador (tus estadísticas de Top Canciones no se eliminarán).",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = currentTheme.textColorSecondary
                    )
                },
                dismissButton = {
                    TextButton(onClick = { showClearTasteDialog = false }) {
                        Text("Cancelar", color = currentTheme.textColorSecondary)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            tasteStore.clearAll()
                            clearRecentDownloaderSearches(context)
                            recentSearches = emptyList()
                            MusicCatalogDownloaderEngine.invalidatePersonalizedCache()
                            showClearTasteDialog = false
                            toastState.show("Historial de recomendaciones reiniciado")
                            loadDiscoveryFeed(selectedGenre, selectedSource, forceRefresh = true)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primaryColor)
                    ) {
                        Text("Limpiar", color = onPrimaryColor, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}

@Composable
internal fun RemoteTrackArtwork(
    artworkUrl: String?,
    theme: PlayerThemeOption,
    size: Dp,
    cornerRadius: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cached = DownloaderArtworkCache.get(artworkUrl)
    val bitmapState by produceState<ImageBitmap?>(initialValue = cached, artworkUrl) {
        if (value == null && !artworkUrl.isNullOrBlank()) {
            value = DownloaderArtworkCache.load(context, artworkUrl)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    listOf(
                        theme.primaryColor.copy(alpha = 0.35f),
                        theme.secondaryColor.copy(alpha = 0.25f)
                    )
                )
            )
            .border(1.dp, theme.primaryColor.copy(alpha = 0.28f), RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmapState
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = theme.primaryColor,
                modifier = Modifier.size(size * 0.45f)
            )
        }
    }
}

@Composable
private fun SoundCloudPlaylistCard(
    collection: DownloadableCollection,
    theme: PlayerThemeOption,
    onClick: () -> Unit
) {
    val customization = theme.getCustomization()
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.25f)),
        modifier = Modifier.width(142.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box {
                RemoteTrackArtwork(
                    artworkUrl = collection.artworkUrl,
                    theme = theme,
                    size = 122.dp,
                    cornerRadius = 10.dp
                )
                if (collection.trackCount > 0) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "${collection.trackCount} pistas",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = collection.title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = collection.creator,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                color = theme.textColorSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SoundCloudTrackCard(
    track: DownloadableTrack,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    isPreviewActive: Boolean,
    isPlaying: Boolean,
    isPreviewLoading: Boolean,
    savedPlaylistCount: Int = 0,
    queueStatus: DownloadTaskStatus?,
    queueProgress: Float,
    onPlayClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onToggleOnlineSave: (() -> Unit)? = null,
    onOpenExternalClick: (() -> Unit)? = null,
    onEditDownloadClick: () -> Unit,
    onOpenCollectionClick: (() -> Unit)? = null
) {
    val isSavedOnline = savedPlaylistCount > 0
    val customization = theme.getCustomization()
    val sourceAccent = when (track.source) {
        MusicCatalogSource.AUDIUS -> Color(0xFFCC0FE0)
        MusicCatalogSource.DEEZER -> Color(0xFFA238FF)
        MusicCatalogSource.ITUNES -> Color(0xFFFA2D55)
        MusicCatalogSource.OPENVERSE -> Color(0xFF00C853)
        MusicCatalogSource.ARCHIVE -> Color(0xFF29B6F6)
        MusicCatalogSource.YOUTUBE -> Color(0xFFFF0033)
        MusicCatalogSource.ALL, MusicCatalogSource.DOWNLOADABLE -> theme.primaryColor
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = customization.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPreviewActive) {
                theme.cardContainerColor.copy(alpha = 0.96f)
            } else {
                theme.cardContainerColor.copy(alpha = 0.86f)
            }
        ),
        border = BorderStroke(
            width = if (isPreviewActive) 1.5.dp else 1.dp,
            color = if (isPreviewActive) theme.primaryColor else theme.primaryColor.copy(alpha = 0.18f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cover art with Play/Pause tap overlay (SoundCloud style!)
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPlayClick() },
                    contentAlignment = Alignment.Center
                ) {
                    RemoteTrackArtwork(
                        artworkUrl = track.artworkUrl,
                        theme = theme,
                        size = 62.dp,
                        cornerRadius = 10.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPreviewActive) theme.primaryColor else Color.Black.copy(alpha = 0.58f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPreviewLoading) {
                            CircularProgressIndicator(
                                color = if (isPreviewActive) onPrimaryColor else Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Vista previa",
                                tint = if (isPreviewActive) onPrimaryColor else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (!track.recommendationReason.isNullOrBlank()) {
                        Text(
                            text = "✨ ${track.recommendationReason}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = if (isPreviewActive) theme.primaryColor else theme.textColorPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Source + Format + Plays + Duration strip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = sourceAccent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = track.source.badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = sourceAccent,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        Surface(
                            color = theme.primaryColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = track.formatLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        val plays = MusicCatalogDownloaderEngine.formatPlayCount(track.playCount)
                        if (plays.isNotBlank()) {
                            Text(
                                text = "▶ $plays",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorSecondary
                            )
                        }
                        if (track.durationText.isNotBlank()) {
                            Text(
                                text = "• ${track.durationText}",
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

            // Mini SoundCloud-style decorative waveform bar
            SoundCloudWaveformBar(
                seedKey = track.id,
                progressFraction = if (isPreviewActive) 0.45f else 0f,
                activeColor = theme.primaryColor,
                inactiveColor = theme.textColorSecondary.copy(alpha = 0.28f),
                barCount = 38,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clickable { onPlayClick() }
            )

            // Action row: Downloadable vs Online-Only (Guardar en Playlist Online)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (track.canDownload) {
                    IconButton(
                        onClick = onEditDownloadClick,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.surfaceColor.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar nombre antes de descargar",
                            tint = theme.textColorSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    if (onToggleOnlineSave != null) {
                        IconButton(
                            onClick = onToggleOnlineSave,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.surfaceColor.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = if (isSavedOnline) Icons.Default.Bookmark else Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = "Guardar online en una playlist",
                                tint = if (isSavedOnline) theme.primaryColor else theme.textColorSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    if (onOpenCollectionClick != null) {
                        OutlinedButton(
                            onClick = onOpenCollectionClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Ver pistas",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = onDownloadClick,
                        enabled = queueStatus != DownloadTaskStatus.QUEUED &&
                            queueStatus != DownloadTaskStatus.DOWNLOADING &&
                            queueStatus != DownloadTaskStatus.VERIFYING,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when (queueStatus) {
                                DownloadTaskStatus.COMPLETED -> Color(0xFF2E7D32)
                                else -> theme.primaryColor
                            }
                        ),
                        modifier = Modifier.weight(1.25f)
                    ) {
                        when (queueStatus) {
                            DownloadTaskStatus.QUEUED -> {
                                Icon(imageVector = Icons.Default.Schedule, contentDescription = null, tint = onPrimaryColor, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("En cola", color = onPrimaryColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                            DownloadTaskStatus.DOWNLOADING, DownloadTaskStatus.VERIFYING -> {
                                CircularProgressIndicator(color = onPrimaryColor, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                val pct = if (queueProgress >= 0f) " ${(queueProgress * 100).toInt()}%" else "..."
                                Text("Bajando$pct", color = onPrimaryColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                            DownloadTaskStatus.COMPLETED -> {
                                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Descargada", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                            else -> {
                                Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = onPrimaryColor, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Descargar", color = onPrimaryColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                } else {
                    // Non-downloadable catalog track -> Save to special Online Playlist + Open externally
                    if (onOpenExternalClick != null) {
                        OutlinedButton(
                            onClick = onOpenExternalClick,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Abrir",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = { onToggleOnlineSave?.invoke() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSavedOnline) Color(0xFF2E7D32) else theme.primaryColor
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isSavedOnline) Icons.Default.Bookmark else Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = null,
                            tint = if (isSavedOnline) Color.White else onPrimaryColor,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                savedPlaylistCount == 1 -> "En 1 playlist"
                                savedPlaylistCount > 1 -> "En $savedPlaylistCount playlists"
                                else -> "Guardar en playlist"
                            },
                            color = if (isSavedOnline) Color.White else onPrimaryColor,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaveOnlineTrackToPlaylistSheet(
    track: DownloadableTrack,
    playlists: List<Playlist>,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    onDismiss: () -> Unit,
    onTogglePlaylist: (Playlist) -> Unit,
    onCreateNewPlaylistClick: () -> Unit,
    onOpenPlaylistsClick: (() -> Unit)? = null
) {
    val customization = theme.getCustomization()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sourceAccent = when (track.source) {
        MusicCatalogSource.YOUTUBE -> Color(0xFFFF0033)
        MusicCatalogSource.DEEZER -> Color(0xFFA238FF)
        MusicCatalogSource.ITUNES -> Color(0xFFFA2D55)
        MusicCatalogSource.AUDIUS -> Color(0xFFCC0FE0)
        MusicCatalogSource.OPENVERSE -> Color(0xFF00C853)
        MusicCatalogSource.ARCHIVE -> Color(0xFF29B6F6)
        else -> theme.primaryColor
    }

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
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RemoteTrackArtwork(
                    artworkUrl = track.artworkUrl,
                    theme = theme,
                    size = 52.dp,
                    cornerRadius = 12.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Guardar canción online",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "${track.title} • ${track.artist}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = sourceAccent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudQueue,
                                contentDescription = null,
                                tint = sourceAccent,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "ONLINE • ${track.source.badgeLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = sourceAccent
                            )
                        }
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = theme.textColorSecondary
                    )
                }
            }

            Text(
                text = "Elige en qué lista de reproducción guardarla. Las listas con al menos una canción online mostrarán la insignia Online.",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                color = theme.textColorSecondary
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onCreateNewPlaylistClick() },
                shape = RoundedCornerShape(14.dp),
                color = theme.primaryColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(theme.primaryColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = onPrimaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Crear nueva playlist",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.primaryColor
                        )
                        Text(
                            text = "Crea una lista nueva y guarda esta canción ahí",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary
                        )
                    }
                }
            }

            if (playlists.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aún no tienes listas creadas. Pulsa arriba para crear la primera.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        val isInPlaylist = playlist.songIds.contains(track.id)
                        val countLabel = buildString {
                            append(if (playlist.songCount == 1) "1 canción" else "${playlist.songCount} canciones")
                            if (playlist.hasOnlineSongs) {
                                append(" • ${playlist.onlineSongCount} online")
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onTogglePlaylist(playlist) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isInPlaylist) {
                                theme.primaryColor.copy(alpha = 0.16f)
                            } else {
                                theme.surfaceColor.copy(alpha = 0.58f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isInPlaylist) theme.primaryColor.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.08f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlaylistCoverArtwork(
                                    playlist = playlist,
                                    theme = theme,
                                    cornerRadius = 10.dp,
                                    iconSize = 20.dp,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = cleanPlaylistDisplayName(playlist.name, theme),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (playlist.hasOnlineSongs) {
                                            OnlinePlaylistBadgePill(theme = theme, compact = true)
                                        }
                                    }
                                    Text(
                                        text = countLabel,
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
                                        .background(if (isInPlaylist) theme.primaryColor else Color.Transparent)
                                        .border(
                                            width = 1.6.dp,
                                            color = if (isInPlaylist) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isInPlaylist) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Guardada",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onOpenPlaylistsClick != null) {
                    OutlinedButton(
                        onClick = onOpenPlaylistsClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LibraryMusic,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ver Playlists",
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        )
                    }
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.primaryColor,
                        contentColor = onPrimaryColor
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Listo",
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundCloudDockedPreviewPlayer(
    track: DownloadableTrack,
    isLoading: Boolean,
    isPlaying: Boolean,
    isSavedOnline: Boolean = false,
    previewPlayer: DownloaderPreviewPlayer,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    onTogglePlayPause: () -> Unit,
    onDownloadClick: () -> Unit,
    onClose: () -> Unit
) {
    val customization = theme.getCustomization()
    val currentSec by previewPlayer.positionSeconds.collectAsState()
    val liveDurationSec by previewPlayer.durationSeconds.collectAsState()
    val totalSec = remember(liveDurationSec, track.durationSeconds, track.durationText) {
        liveDurationSec.takeIf { it > 0 }
            ?: track.durationSeconds.takeIf { it > 0 }
            ?: MusicCatalogDownloaderEngine.parseDurationToSeconds(track.durationText)
    }.coerceAtLeast(1)
    val progressFraction = (currentSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)

    Surface(
        color = theme.cardContainerColor.copy(alpha = 0.98f),
        border = BorderStroke(1.2.dp, theme.primaryColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RemoteTrackArtwork(
                    artworkUrl = track.artworkUrl,
                    theme = theme,
                    size = 44.dp,
                    cornerRadius = 8.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isLoading) "Cargando audio de ${track.source.displayName}..." else "${track.artist} • ${track.source.displayName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = if (isLoading) theme.primaryColor else theme.textColorSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onDownloadClick) {
                    Icon(
                        imageVector = when {
                            track.canDownload -> Icons.Default.Download
                            isSavedOnline -> Icons.Default.Bookmark
                            else -> Icons.AutoMirrored.Filled.PlaylistAdd
                        },
                        contentDescription = if (track.canDownload) "Descargar esta pista" else "Guardar en una playlist",
                        tint = theme.primaryColor
                    )
                }

                Surface(
                    onClick = { if (!isLoading) onTogglePlayPause() },
                    shape = CircleShape,
                    color = theme.primaryColor,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = onPrimaryColor,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Reproducir / Pausar",
                                tint = onPrimaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar vista previa",
                        tint = theme.textColorSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (!isLoading) {
                // Interactive SoundCloud-style scrubbable waveform!
                SoundCloudWaveformBar(
                    seedKey = track.id,
                    progressFraction = progressFraction,
                    activeColor = theme.primaryColor,
                    inactiveColor = theme.textColorSecondary.copy(alpha = 0.30f),
                    barCount = 46,
                    onSeekFraction = { frac ->
                        previewPlayer.seekToSeconds((frac * totalSec).toInt().coerceIn(0, totalSec))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = MusicCatalogDownloaderEngine.formatDuration(currentSec).ifBlank { "0:00" },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor
                    )
                    Text(
                        text = MusicCatalogDownloaderEngine.formatDuration(totalSec).ifBlank { "3:00" },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundCloudWaveformBar(
    seedKey: String,
    progressFraction: Float,
    activeColor: Color,
    inactiveColor: Color,
    barCount: Int = 40,
    onSeekFraction: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val heights = remember(seedKey, barCount) {
        val seed = seedKey.hashCode()
        FloatArray(barCount) { idx ->
            val h = abs(((seed * 31 + idx * 17) xor (idx * 97 + seed ushr 3)) % 100)
            0.22f + (h / 100f) * 0.78f
        }
    }

    val seekModifier = if (onSeekFraction != null) {
        Modifier
            .pointerInput(onSeekFraction) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
            .pointerInput(onSeekFraction) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
    } else Modifier

    Canvas(modifier = modifier.then(seekModifier)) {
        val totalW = size.width
        val totalH = size.height
        if (totalW <= 0f || totalH <= 0f) return@Canvas

        val slotW = totalW / barCount.toFloat()
        val barW = (slotW * 0.62f).coerceAtLeast(2f)
        val radius = CornerRadius(barW / 2f, barW / 2f)

        for (i in 0 until barCount) {
            val frac = (i + 0.5f) / barCount.toFloat()
            val barH = totalH * heights[i]
            val topY = (totalH - barH) * 0.65f
            val x = i * slotW + (slotW - barW) / 2f
            drawRoundRect(
                color = if (frac <= progressFraction) activeColor else inactiveColor,
                topLeft = Offset(x, topY),
                size = Size(barW, barH),
                cornerRadius = radius
            )
        }
    }
}

@Composable
private fun DownloadQueueItemCard(
    item: DownloadQueueItem,
    theme: PlayerThemeOption,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onReportBug: (() -> Unit)? = null
) {
    val customization = theme.getCustomization()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = customization.cardShape,
        colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor),
        border = BorderStroke(
            1.dp,
            when (item.status) {
                DownloadTaskStatus.COMPLETED -> Color(0xFF4CAF50).copy(alpha = 0.5f)
                DownloadTaskStatus.FAILED -> Color(0xFFE53935).copy(alpha = 0.5f)
                else -> theme.primaryColor.copy(alpha = 0.28f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RemoteTrackArtwork(
                    artworkUrl = item.track.artworkUrl,
                    theme = theme,
                    size = 44.dp,
                    cornerRadius = 8.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.customTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.customArtist} • /${item.targetFolder}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when (item.status) {
                    DownloadTaskStatus.QUEUED,
                    DownloadTaskStatus.DOWNLOADING,
                    DownloadTaskStatus.VERIFYING -> {
                        IconButton(onClick = onCancel) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancelar",
                                tint = theme.textColorSecondary
                            )
                        }
                    }
                    DownloadTaskStatus.COMPLETED -> {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Completada",
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    DownloadTaskStatus.FAILED, DownloadTaskStatus.CANCELLED -> {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = "Error",
                            tint = Color(0xFFE53935),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (item.status == DownloadTaskStatus.DOWNLOADING || item.status == DownloadTaskStatus.VERIFYING) {
                if (item.progress >= 0f) {
                    LinearProgressIndicator(
                        progress = { item.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = theme.primaryColor,
                        trackColor = theme.primaryColor.copy(alpha = 0.2f)
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = theme.primaryColor,
                        trackColor = theme.primaryColor.copy(alpha = 0.2f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.statusMessage,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = if (item.status == DownloadTaskStatus.FAILED) Color(0xFFFF8A80) else theme.textColorSecondary,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if ((item.status == DownloadTaskStatus.DOWNLOADING || item.status == DownloadTaskStatus.VERIFYING) && item.progress >= 0f) {
                    Text(
                        text = "${(item.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor
                    )
                }

                if (item.status == DownloadTaskStatus.FAILED || item.status == DownloadTaskStatus.CANCELLED) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (onReportBug != null && item.status == DownloadTaskStatus.FAILED) {
                            TextButton(onClick = onReportBug) {
                                Icon(imageVector = Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Reportar", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        TextButton(onClick = onRetry) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Reintentar", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun getSavedDownloadFolder(context: Context): String {
    val prefs = context.getSharedPreferences("rio_player_playback_state", Context.MODE_PRIVATE)
    return prefs.getString("download_folder", "Music") ?: "Music"
}

private fun saveDownloadFolder(context: Context, folder: String) {
    val prefs = context.getSharedPreferences("rio_player_playback_state", Context.MODE_PRIVATE)
    prefs.edit().putString("download_folder", folder).apply()
}

private fun getRecentDownloaderSearches(context: Context): List<String> {
    val prefs = context.getSharedPreferences("rio_player_downloader_prefs", Context.MODE_PRIVATE)
    val raw = prefs.getString("recent_searches_csv", "") ?: ""
    return raw.split("||").map { it.trim() }.filter { it.isNotBlank() }.take(8)
}

private fun saveRecentDownloaderSearch(context: Context, query: String) {
    val clean = query.trim().replace("||", " ")
    if (clean.isBlank()) return
    val current = getRecentDownloaderSearches(context).toMutableList()
    current.removeAll { it.equals(clean, ignoreCase = true) }
    current.add(0, clean)
    val prefs = context.getSharedPreferences("rio_player_downloader_prefs", Context.MODE_PRIVATE)
    prefs.edit().putString("recent_searches_csv", current.take(8).joinToString("||")).apply()
}

private fun clearRecentDownloaderSearches(context: Context) {
    val prefs = context.getSharedPreferences("rio_player_downloader_prefs", Context.MODE_PRIVATE)
    prefs.edit().remove("recent_searches_csv").apply()
}
