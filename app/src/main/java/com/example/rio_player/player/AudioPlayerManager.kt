package com.example.rio_player.player

import android.app.PendingIntent
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.PlayerMessage
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.rio_player.MainActivity
import com.example.rio_player.R
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.ListeningStatsStore
import com.example.rio_player.data.NetworkAccessDecision
import com.example.rio_player.data.NetworkPolicyBlockedException
import com.example.rio_player.data.NetworkUsageManager
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.ProblemCategory
import com.example.rio_player.data.ProblemSeverity
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AudioPlayerManager(appContext: Context) {

    private val context: Context = appContext.applicationContext

    val equalizerManager = EqualizerManager(context)
    val visualizerEngine = AudioVisualizerEngine()
    val listeningStatsStore = ListeningStatsStore(context)
    private val visualizerProcessor = AudioVisualizerProcessor(visualizerEngine)

    private var exoPlayer: ExoPlayer? = null
    private var fallbackMediaPlayer: android.media.MediaPlayer? = null
    private var isUsingFallbackPlayer: Boolean = false
    private var isTransitioningTrack: Boolean = false
    private var currentUri: Uri? = null
    private var mediaSession: MediaSession? = null
    private val notificationHelper = MediaNotificationHelper(context)
    private var headsetReceiver: HeadsetControlReceiver? = null
    private var notificationReceiver: BroadcastReceiver? = null

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _liveAudioAmplitude = MutableStateFlow(0f)
    val liveAudioAmplitude: StateFlow<Float> = _liveAudioAmplitude.asStateFlow()

    private val _currentPositionSeconds = MutableStateFlow(0)
    val currentPositionSeconds: StateFlow<Int> = _currentPositionSeconds.asStateFlow()

    private val _segmentLoopEnabled = MutableStateFlow(false)
    val segmentLoopEnabled: StateFlow<Boolean> = _segmentLoopEnabled.asStateFlow()

    private val _segmentStartSeconds = MutableStateFlow(0)
    val segmentStartSeconds: StateFlow<Int> = _segmentStartSeconds.asStateFlow()

    private val _segmentEndSeconds = MutableStateFlow(0)
    val segmentEndSeconds: StateFlow<Int> = _segmentEndSeconds.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _preferredAudioDeviceId = MutableStateFlow<Int?>(null)
    val preferredAudioDeviceId: StateFlow<Int?> = _preferredAudioDeviceId.asStateFlow()

    private var preferredAudioDevice: AudioDeviceInfo? = null

    var onSongEndedListener: (() -> Unit)? = null
    var onNextListener: (() -> Unit)? = null
    var onPreviousListener: (() -> Unit)? = null
    var onPlaybackErrorListener: ((String) -> Unit)? = null
    var onNetworkBlockedListener: ((String) -> Unit)? = null
    var onShuffleToggledListener: ((Boolean) -> Unit)? = null
    var onRepeatToggledListener: ((String) -> Unit)? = null
    var onQueueReshuffledListener: ((List<Song>, Int) -> Unit)? = null

    private val stateStore = PlaybackStateStore(context)
    private var activePlaylist: List<Song> = emptyList()
    private var unshuffledPlaylist: List<Song> = emptyList()
    private var exoTimelineSongIds: List<String> = emptyList()
    private var exoTimelineArtworkTheme: PlayerThemeOption? = null
    private var isMutatingTimeline: Boolean = false
    @OptIn(UnstableApi::class)
    private var segmentEndMessage: PlayerMessage? = null
    private var activeSongIndex: Int = 0
    private var activeTheme: PlayerThemeOption = PlayerThemeOption.KRIX_OTTER_BLUE
    private var isCensoredMode: Boolean = false
    private var repeatModeName: String = "OFF"
    private var isShuffleEnabled: Boolean = false
    private var seekStepSeconds: Int = stateStore.getSeekStepSeconds()
    private var notificationControlMode: String = stateStore.getNotificationControlMode()

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null
    private var fadeJob: Job? = null
    private var artworkRefreshJob: Job? = null

    /** Set by foreground Activity lifecycle so progress polling slows to 1 Hz in background. */
    @Volatile
    var isUiForegroundActive: Boolean = false

    // Dedupes redundant back-to-back notification rebuilds / Binder IPCs
    private var lastNotificationSignature: String? = null

    // Real-time listening stats session tracker (works in foreground & background)
    private var statsTrackedSong: Song? = null
    private var statsLastTickElapsedMs: Long = 0L
    private var statsPendingBufferMs: Long = 0L
    private var statsSessionAccumulatedMs: Long = 0L
    private var statsSessionCountedPlay: Boolean = false

    init {
        // Keep 2048-pt FFT disabled until full-screen visualizer UI explicitly activates it
        visualizerEngine.isAnalysisActive = false
        initPlayer()
        registerNotificationReceiver()
        registerHeadsetReceiver(
            onPlayPause = { togglePlayPause() },
            onNext = { playNextSong() },
            onPrevious = { playPreviousSong() }
        )
    }

    @OptIn(UnstableApi::class)
    private fun initPlayer() {
        val player = try {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()

            val baseHttpDataSourceFactory = DefaultHttpDataSource.Factory()
                .setUserAgent("Mozilla/5.0 (Linux; Android 13; Pixel 7 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
                .setAllowCrossProtocolRedirects(true)

            val policyHttpDataSourceFactory = DataSource.Factory {
                NetworkPolicyEnforcingDataSource(context, baseHttpDataSourceFactory.createDataSource())
            }

            // Wrap HttpDataSource inside DefaultDataSource so local content:// and file:// URIs work alongside HTTP(S) streams
            val dataSourceFactory = DefaultDataSource.Factory(context, policyHttpDataSourceFactory)

            val mediaSourceFactory = DefaultMediaSourceFactory(context)
                .setDataSourceFactory(dataSourceFactory)

            val renderersFactory = object : DefaultRenderersFactory(context) {
                override fun buildAudioSink(
                    context: Context,
                    enableFloatOutput: Boolean,
                    enableAudioTrackPlaybackParams: Boolean
                ): AudioSink {
                    val defaultSink = DefaultAudioSink.Builder(context)
                        .setEnableFloatOutput(enableFloatOutput)
                        .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                        .setAudioProcessors(
                            arrayOf(
                                equalizerManager.stereoChannelProcessor,
                                visualizerProcessor
                            )
                        )
                        .build()
                    return VisualizerSyncAudioSink(defaultSink, visualizerEngine)
                }
            }

            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 12_000,
                    /* maxBufferMs = */ 45_000,
                    /* bufferForPlaybackMs = */ 120,
                    /* bufferForPlaybackAfterRebufferMs = */ 250
                )
                .setBackBuffer(
                    /* backBufferDurationMs = */ 30_000,
                    /* retainBackBufferFromKeyframe = */ true
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            ExoPlayer.Builder(context, renderersFactory)
                .setLoadControl(loadControl)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_LOCAL)
                .setMediaSourceFactory(mediaSourceFactory)
                .build().apply {
                    setSeekParameters(SeekParameters.EXACT)
                    addListener(object : Player.Listener {
                        override fun onAudioSessionIdChanged(audioSessionId: Int) {
                            if (audioSessionId > 0) {
                                equalizerManager.initAudioEffects(audioSessionId)
                            }
                        }

                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            if (isMutatingTimeline || isUsingFallbackPlayer) return
                            val p = exoPlayer ?: return
                            val newIdx = p.currentMediaItemIndex
                            val newSong = activePlaylist.getOrNull(newIdx) ?: return

                            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                                // Native 0ms gapless loop (Repeat ONE or end-of-track SEGMENT safety net)
                                flushListeningStats(forcePersist = true)
                                statsSessionAccumulatedMs = 0L
                                statsSessionCountedPlay = false
                                if (_segmentLoopEnabled.value && _segmentStartSeconds.value > 0) {
                                    val startSec = _segmentStartSeconds.value.coerceAtLeast(0)
                                    p.seekTo(newIdx, startSec * 1000L)
                                    _currentPositionSeconds.value = startSec
                                } else {
                                    _currentPositionSeconds.value = 0
                                }
                                scheduleSegmentLoopGuard()
                                return
                            }

                            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                                // Native 0ms gapless track-to-track transition!
                                flushListeningStats(forcePersist = true)
                                val prevIdx = activeSongIndex
                                activeSongIndex = newIdx
                                _currentSong.value = newSong
                                _currentPositionSeconds.value = 0
                                currentUri = resolveSongUri(newSong)

                                // If Repeat ALL + Shuffle wrapped gaplessly back to index 0,
                                // surgically reshuffle indices 1..lastIndex in-place without cutting track 0!
                                if (isShuffleEnabled &&
                                    repeatModeName == "ALL" &&
                                    activePlaylist.size > 2 &&
                                    prevIdx == activePlaylist.lastIndex &&
                                    newIdx == 0
                                ) {
                                    val restShuffled = activePlaylist.drop(1).shuffled()
                                    val updatedList = listOf(newSong) + restShuffled
                                    activePlaylist = updatedList
                                    syncExoPlayerTimelinePreservingPlayback(updatedList, 0)
                                    onQueueReshuffledListener?.invoke(updatedList, 0)
                                }

                                val missingArtwork = p.currentMediaItem?.mediaMetadata?.artworkData == null
                                if (exoTimelineArtworkTheme != activeTheme || missingArtwork) {
                                    refreshNotificationArtwork()
                                } else {
                                    refreshNotification()
                                }
                                scheduleSegmentLoopGuard()
                            }
                        }

                        override fun onIsPlayingChanged(playing: Boolean) {
                            if (playing) {
                                isTransitioningTrack = false
                                _isPlaying.value = true
                                startProgressTracker()
                                val missingArtwork = exoPlayer?.currentMediaItem?.mediaMetadata?.artworkData == null
                                if (exoTimelineArtworkTheme != activeTheme || missingArtwork) {
                                    refreshNotificationArtwork()
                                } else {
                                    refreshNotification()
                                }
                                scheduleSegmentLoopGuard()
                            } else if (!isUsingFallbackPlayer) {
                                _isPlaying.value = false
                                stopProgressTracker()
                                if (!isTransitioningTrack) {
                                    refreshNotification()
                                }
                            }
                        }

                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_READY) {
                                val sessionId = exoPlayer?.audioSessionId ?: 0
                                if (sessionId > 0) {
                                    equalizerManager.initAudioEffects(sessionId)
                                }
                                scheduleSegmentLoopGuard()
                            } else if (playbackState == Player.STATE_ENDED) {
                                _isPlaying.value = false
                                _currentPositionSeconds.value = 0
                                handleSongEnded()
                            }
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            val blockedCause = findNetworkPolicyBlockedCause(error)
                            if (blockedCause != null) {
                                isTransitioningTrack = false
                                _isPlaying.value = false
                                refreshNotification()
                                val msg = blockedCause.message
                                    ?: NetworkUsageManager.getBlockedMessage(context, blockedCause.reason)
                                onNetworkBlockedListener?.invoke(msg) ?: onPlaybackErrorListener?.invoke(msg)
                                return
                            }
                            Log.e(TAG, "Playback error (${error.errorCodeName}) for ${_currentSong.value?.id}", error)
                            val uri = currentUri
                            val failedSong = _currentSong.value
                            val failedSongId = failedSong?.id
                            val failedSongTitle = failedSong?.title ?: "Desconocida"
                            if (uri != null &&
                                (error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED)
                            ) {
                                scope.launch {
                                    val looksLikeHtml = withContext(Dispatchers.IO) {
                                        isLikelyHtmlOrTextFile(uri)
                                    }
                                    if (_currentSong.value?.id != failedSongId) return@launch
                                    if (looksLikeHtml) {
                                        isTransitioningTrack = false
                                        _isPlaying.value = false
                                        refreshNotification()
                                        BugReportManager.recordProblem(
                                            context = context,
                                            category = ProblemCategory.PLAYBACK_ERROR,
                                            severity = ProblemSeverity.INFO_WARNING,
                                            titleEs = "Archivo de audio inválido",
                                            titleEn = "Invalid audio file",
                                            summaryEs = "No se pudo reproducir \"$failedSongTitle\" porque parece HTML o descarga incompleta (${error.errorCodeName}).",
                                            summaryEn = "Could not play \"$failedSongTitle\" because it looks like HTML or an incomplete download (${error.errorCodeName}).",
                                            technicalDetails = "ErrorCode: ${error.errorCodeName} (${error.errorCode})\nSong: $failedSongTitle",
                                            throwable = error
                                        )
                                        onPlaybackErrorListener?.invoke("Este archivo está dañado o no es audio válido (parece HTML o descarga incompleta)")
                                        return@launch
                                    }
                                    if (tryPlayWithFallbackMediaPlayer(uri)) {
                                        return@launch
                                    }
                                    isTransitioningTrack = false
                                    _isPlaying.value = false
                                    refreshNotification()
                                    BugReportManager.recordProblem(
                                        context = context,
                                        category = ProblemCategory.PLAYBACK_ERROR,
                                        severity = ProblemSeverity.INFO_WARNING,
                                        titleEs = "Error de reproducción",
                                        titleEn = "Playback error",
                                        summaryEs = "No se pudo abrir \"$failedSongTitle\" (${error.errorCodeName}).",
                                        summaryEn = "Could not open \"$failedSongTitle\" (${error.errorCodeName}).",
                                        technicalDetails = "ErrorCode: ${error.errorCodeName} (${error.errorCode})\nSong: $failedSongTitle\nFallbackMediaPlayer: failed",
                                        throwable = error
                                    )
                                    onPlaybackErrorListener?.invoke("Error de reproducción: no se pudo abrir el archivo (${error.errorCodeName})")
                                }
                                return
                            }
                            isTransitioningTrack = false
                            _isPlaying.value = false
                            refreshNotification()
                            BugReportManager.recordProblem(
                                context = context,
                                category = ProblemCategory.PLAYBACK_ERROR,
                                severity = ProblemSeverity.INFO_WARNING,
                                titleEs = "Error de reproducción",
                                titleEn = "Playback error",
                                summaryEs = "No se pudo reproducir \"$failedSongTitle\" (${error.errorCodeName}).",
                                summaryEn = "Could not play \"$failedSongTitle\" (${error.errorCodeName}).",
                                technicalDetails = "ErrorCode: ${error.errorCodeName} (${error.errorCode})\nSong: $failedSongTitle",
                                throwable = error
                            )
                            onPlaybackErrorListener?.invoke("Error de reproducción: no se pudo abrir el archivo (${error.errorCodeName})")
                        }
                    })
                }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize ExoPlayer", e)
            BugReportManager.recordProblem(
                context = context,
                category = ProblemCategory.AUDIO_ENGINE,
                severity = ProblemSeverity.CRITICAL,
                titleEs = "Error al iniciar motor de audio",
                titleEn = "Audio engine initialization error",
                summaryEs = "No se pudo iniciar ExoPlayer en este dispositivo (${e.javaClass.simpleName}).",
                summaryEn = "Failed to initialize ExoPlayer on this device (${e.javaClass.simpleName}).",
                technicalDetails = "Stage: ExoPlayer.Builder.build()",
                throwable = e
            )
            return
        }
        exoPlayer = player
        applyNativeRepeatMode()
        if (player.audioSessionId > 0) {
            equalizerManager.initAudioEffects(player.audioSessionId)
        }
        applyPlaybackSpeedToActivePlayer(_playbackSpeed.value)
        preferredAudioDevice?.let { device ->
            try {
                player.setPreferredAudioDevice(device)
            } catch (e: Exception) {
                Log.w(TAG, "Failed restoring preferred audio device", e)
            }
        }

        try {
            // Release any stale session before creating a new one (e.g., after Activity recreation)
            activeMediaSession?.let { oldSession ->
                try {
                    oldSession.release()
                } catch (_: Exception) {}
                activeMediaSession = null
            }

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val sessionPlayer = object : ForwardingPlayer(player) {
                override fun getAvailableCommands(): Player.Commands {
                    return super.getAvailableCommands().buildUpon()
                        .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                        .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                        .add(Player.COMMAND_SEEK_TO_NEXT)
                        .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                        .add(Player.COMMAND_SEEK_BACK)
                        .add(Player.COMMAND_SEEK_FORWARD)
                        .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                        .add(Player.COMMAND_PLAY_PAUSE)
                        .build()
                }

                override fun isCommandAvailable(command: Int): Boolean {
                    return when (command) {
                        Player.COMMAND_SEEK_TO_PREVIOUS,
                        Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                        Player.COMMAND_SEEK_TO_NEXT,
                        Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                        Player.COMMAND_SEEK_BACK,
                        Player.COMMAND_SEEK_FORWARD,
                        Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                        Player.COMMAND_PLAY_PAUSE -> true
                        else -> super.isCommandAvailable(command)
                    }
                }

                override fun hasNextMediaItem(): Boolean = activePlaylist.isNotEmpty() || super.hasNextMediaItem()

                override fun hasPreviousMediaItem(): Boolean = activePlaylist.isNotEmpty() || super.hasPreviousMediaItem()

                override fun getSeekBackIncrement(): Long = seekStepSeconds * 1000L

                override fun getSeekForwardIncrement(): Long = seekStepSeconds * 1000L

                override fun seekBack() {
                    scope.launch(Dispatchers.Main) { seekBackByConfiguredStep() }
                }

                override fun seekForward() {
                    scope.launch(Dispatchers.Main) { seekForwardByConfiguredStep() }
                }

                override fun seekToNext() {
                    scope.launch(Dispatchers.Main) { playNextSong() }
                }

                override fun seekToNextMediaItem() {
                    scope.launch(Dispatchers.Main) { playNextSong() }
                }

                override fun seekToPrevious() {
                    scope.launch(Dispatchers.Main) { playPreviousSong() }
                }

                override fun seekToPreviousMediaItem() {
                    scope.launch(Dispatchers.Main) { playPreviousSong() }
                }
            }

            val seekBackCommand = SessionCommand(CMD_SEEK_BACK, Bundle.EMPTY)
            val seekForwardCommand = SessionCommand(CMD_SEEK_FORWARD, Bundle.EMPTY)
            val shuffleCommand = SessionCommand(CMD_TOGGLE_SHUFFLE, Bundle.EMPTY)
            val repeatCommand = SessionCommand(CMD_TOGGLE_REPEAT, Bundle.EMPTY)

            val session = MediaSession.Builder(context, sessionPlayer)
                .setSessionActivity(pendingIntent)
                .setCustomLayout(buildCustomMediaButtons())
                .setCallback(object : MediaSession.Callback {
                    override fun onConnect(
                        session: MediaSession,
                        controller: MediaSession.ControllerInfo
                    ): MediaSession.ConnectionResult {
                        val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                            .add(seekBackCommand)
                            .add(seekForwardCommand)
                            .add(shuffleCommand)
                            .add(repeatCommand)
                            .build()
                        val playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                            .add(Player.COMMAND_SEEK_TO_NEXT)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                            .add(Player.COMMAND_SEEK_BACK)
                            .add(Player.COMMAND_SEEK_FORWARD)
                            .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                            .add(Player.COMMAND_PLAY_PAUSE)
                            .build()
                        return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                            .setAvailableSessionCommands(sessionCommands)
                            .setAvailablePlayerCommands(playerCommands)
                            .setCustomLayout(buildCustomMediaButtons())
                            .build()
                    }

                    override fun onCustomCommand(
                        session: MediaSession,
                        controller: MediaSession.ControllerInfo,
                        customCommand: SessionCommand,
                        args: Bundle
                    ): ListenableFuture<SessionResult> {
                        when (customCommand.customAction) {
                            CMD_SEEK_BACK -> scope.launch(Dispatchers.Main) {
                                seekBackByConfiguredStep()
                            }
                            CMD_SEEK_FORWARD -> scope.launch(Dispatchers.Main) {
                                seekForwardByConfiguredStep()
                            }
                            CMD_TOGGLE_SHUFFLE -> scope.launch(Dispatchers.Main) {
                                toggleShuffleFromNotification()
                            }
                            CMD_TOGGLE_REPEAT -> scope.launch(Dispatchers.Main) {
                                toggleRepeatFromNotification()
                            }
                        }
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                })
                .build()
            mediaSession = session
            activeMediaSession = session
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize MediaSession", e)
            BugReportManager.recordProblem(
                context = context,
                category = ProblemCategory.AUDIO_ENGINE,
                severity = ProblemSeverity.INFO_WARNING,
                titleEs = "Error en controles de notificación",
                titleEn = "MediaSession error",
                summaryEs = "No se pudo inicializar MediaSession para los controles del sistema.",
                summaryEn = "Could not initialize MediaSession for system playback controls.",
                technicalDetails = "Stage: MediaSession.Builder.build()",
                throwable = e
            )
        }
    }

    @OptIn(UnstableApi::class)
    private fun buildCustomMediaButtons(): List<CommandButton> {
        if (notificationControlMode != PlaybackStateStore.NOTIFICATION_MODE_MODES) {
            val rewindBtn = CommandButton.Builder()
                .setDisplayName("Retroceder ${seekStepSeconds}s")
                .setIconResId(R.drawable.ic_media_rewind)
                .setSessionCommand(SessionCommand(CMD_SEEK_BACK, Bundle.EMPTY))
                .build()

            val forwardBtn = CommandButton.Builder()
                .setDisplayName("Adelantar ${seekStepSeconds}s")
                .setIconResId(R.drawable.ic_media_forward)
                .setSessionCommand(SessionCommand(CMD_SEEK_FORWARD, Bundle.EMPTY))
                .build()

            return listOf(rewindBtn, forwardBtn)
        }

        val shuffleIcon = if (isShuffleEnabled) R.drawable.ic_media_shuffle_on else R.drawable.ic_media_shuffle_off
        val shuffleLabel = if (isShuffleEnabled) "Aleatorio: Activo" else "Aleatorio: Desactivado"
        val repeatIcon = when (repeatModeName) {
            "ONE" -> R.drawable.ic_media_repeat_one
            "ALL", "SEGMENT" -> R.drawable.ic_media_repeat_all
            else -> R.drawable.ic_media_repeat_off
        }
        val repeatLabel = when (repeatModeName) {
            "ONE" -> "Repetir: Una canción"
            "ALL" -> "Repetir: Todo"
            "SEGMENT" -> "Repetir: Segmento"
            else -> "Repetir: Desactivado"
        }

        val shuffleBtn = CommandButton.Builder()
            .setDisplayName(shuffleLabel)
            .setIconResId(shuffleIcon)
            .setSessionCommand(SessionCommand(CMD_TOGGLE_SHUFFLE, Bundle.EMPTY))
            .build()

        val repeatBtn = CommandButton.Builder()
            .setDisplayName(repeatLabel)
            .setIconResId(repeatIcon)
            .setSessionCommand(SessionCommand(CMD_TOGGLE_REPEAT, Bundle.EMPTY))
            .build()

        return listOf(shuffleBtn, repeatBtn)
    }

    @OptIn(UnstableApi::class)
    private fun updateSessionCustomLayout() {
        try {
            mediaSession?.setCustomLayout(buildCustomMediaButtons())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update MediaSession custom layout", e)
        }
    }

    private fun reshuffleAvoidingFirst(songs: List<Song>, avoidSongId: String?): List<Song> {
        val unique = songs.distinctBy { it.id }
        if (unique.size <= 1) return unique
        val shuffled = unique.shuffled().toMutableList()
        if (avoidSongId != null && shuffled.first().id == avoidSongId) {
            val swapIndex = (1 until shuffled.size).random()
            val first = shuffled[0]
            shuffled[0] = shuffled[swapIndex]
            shuffled[swapIndex] = first
        }
        return shuffled
    }

    fun toggleShuffleFromNotification() {
        val newShuffle = !isShuffleEnabled
        isShuffleEnabled = newShuffle
        if (!newShuffle) {
            isCensoredMode = false
        }
        if (onShuffleToggledListener == null) {
            val current = activePlaylist.getOrNull(activeSongIndex) ?: _currentSong.value
            if (activePlaylist.size > 1) {
                if (newShuffle) {
                    if (unshuffledPlaylist.map { it.id }.toSet() != activePlaylist.map { it.id }.toSet()) {
                        unshuffledPlaylist = activePlaylist
                    }
                    activePlaylist = if (current != null) {
                        listOf(current) + activePlaylist.filter { it.id != current.id }.shuffled()
                    } else {
                        activePlaylist.shuffled()
                    }
                    activeSongIndex = 0
                } else {
                    val restored = if (unshuffledPlaylist.isNotEmpty() &&
                        unshuffledPlaylist.map { it.id }.toSet() == activePlaylist.map { it.id }.toSet()
                    ) {
                        unshuffledPlaylist
                    } else {
                        activePlaylist.sortedBy { it.title.lowercase() }
                    }
                    activePlaylist = restored
                    activeSongIndex = if (current != null) {
                        restored.indexOfFirst { it.id == current.id }.coerceAtLeast(0)
                    } else 0
                }
            }
            stateStore.saveIsShuffle(newShuffle)
            stateStore.saveIsCensoredShuffle(false)
            stateStore.saveSortMode(if (newShuffle) "RANDOM_SHUFFLE" else "ALPHABETICAL")
            syncExoPlayerTimelinePreservingPlayback(activePlaylist, activeSongIndex)
        }
        updateSessionCustomLayout()
        refreshNotification()
        onShuffleToggledListener?.invoke(newShuffle)
    }

    fun toggleRepeatFromNotification() {
        repeatModeName = when (repeatModeName) {
            "OFF" -> "ALL"
            "ALL" -> "ONE"
            else -> "OFF"
        }
        applyNativeRepeatMode()
        updateSessionCustomLayout()
        refreshNotification()
        onRepeatToggledListener?.invoke(repeatModeName)
    }

    private fun registerNotificationReceiver() {
        unregisterNotificationReceiver()
        notificationReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    "com.example.rio_player.ACTION_PREV" -> playPreviousSong()
                    "com.example.rio_player.ACTION_PLAY_PAUSE" -> togglePlayPause()
                    "com.example.rio_player.ACTION_NEXT" -> playNextSong()
                    MusicPlaybackService.ACTION_SEEK_BACK -> seekBackByConfiguredStep()
                    MusicPlaybackService.ACTION_SEEK_FORWARD -> seekForwardByConfiguredStep()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction("com.example.rio_player.ACTION_PREV")
            addAction("com.example.rio_player.ACTION_PLAY_PAUSE")
            addAction("com.example.rio_player.ACTION_NEXT")
            addAction(MusicPlaybackService.ACTION_SEEK_BACK)
            addAction(MusicPlaybackService.ACTION_SEEK_FORWARD)
        }
        ContextCompat.registerReceiver(
            context,
            notificationReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    private fun unregisterNotificationReceiver() {
        notificationReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (_: Exception) {}
            notificationReceiver = null
        }
    }

    private fun resolveSongUri(song: Song): Uri? {
        return try {
            when {
                song.id.startsWith("content://") || song.id.startsWith("http://") || song.id.startsWith("https://") -> Uri.parse(song.id)
                song.id.startsWith("file://") -> Uri.parse(song.id)
                song.id.startsWith("/") -> Uri.fromFile(java.io.File(song.id))
                song.filePath.isNotBlank() && song.filePath.startsWith("content://") -> Uri.parse(song.filePath)
                song.filePath.isNotBlank() && java.io.File(song.filePath).exists() -> Uri.fromFile(java.io.File(song.filePath))
                else -> Uri.parse(song.id)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildMediaItem(song: Song, sharedArtworkBytes: ByteArray?): MediaItem {
        val uri = resolveSongUri(song)
        val metaTitle = if (isCensoredMode) "🎵 Canción Sorpresa" else song.title
        val metaArtist = if (isCensoredMode) "??? • MISTERIO" else song.artist
        val metaAlbum = if (isCensoredMode) "??? • MISTERIO" else song.album

        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(metaTitle)
            .setArtist(metaArtist)
            .setAlbumTitle(metaAlbum)

        if (sharedArtworkBytes != null) {
            metadataBuilder.setArtworkData(sharedArtworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        }

        val builder = MediaItem.Builder()
            .setMediaId(song.id)
            .setMediaMetadata(metadataBuilder.build())

        if (uri != null) {
            builder.setUri(uri)
        } else {
            builder.setUri(song.id)
        }
        return builder.build()
    }

    private fun applyNativeRepeatMode() {
        exoPlayer?.let { player ->
            val targetMode = when (repeatModeName) {
                "ONE" -> Player.REPEAT_MODE_ONE
                "ALL" -> Player.REPEAT_MODE_ALL
                "SEGMENT" -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            if (player.repeatMode != targetMode) {
                player.repeatMode = targetMode
            }
        }
        if (isUsingFallbackPlayer) {
            try {
                fallbackMediaPlayer?.isLooping = (repeatModeName == "ONE")
            } catch (_: Exception) {}
        }
    }

    /**
     * Synchronizes ExoPlayer's native multi-item playlist for 0ms gapless transitions
     * WITHOUT interrupting or cutting the currently playing track!
     */
    private fun syncExoPlayerTimelinePreservingPlayback(newSongs: List<Song>, targetIndex: Int) {
        val player = exoPlayer ?: return
        if (isUsingFallbackPlayer || newSongs.isEmpty()) return

        val safeTarget = targetIndex.coerceIn(0, newSongs.lastIndex)
        val desiredIds = newSongs.map { it.id }

        if (exoTimelineSongIds == desiredIds && player.mediaItemCount == desiredIds.size) {
            return
        }

        val currentPlayingId = player.currentMediaItem?.mediaId
        val currentPlayerIndex = player.currentMediaItemIndex
        val targetSong = newSongs[safeTarget]

        // Case 1: The currently loaded/playing song in ExoPlayer matches targetSong ->
        // Surgically swap ONLY surrounding items so audio continues 100% uninterrupted!
        if (player.mediaItemCount > 0 &&
            currentPlayerIndex in 0 until player.mediaItemCount &&
            currentPlayingId == targetSong.id
        ) {
            isMutatingTimeline = true
            try {
                if (currentPlayerIndex + 1 < player.mediaItemCount) {
                    player.removeMediaItems(currentPlayerIndex + 1, player.mediaItemCount)
                }
                if (currentPlayerIndex > 0) {
                    player.removeMediaItems(0, currentPlayerIndex)
                }
                val sharedArtwork = ThemeArtworkGenerator.getCachedThemedArtworkBytes(context, activeTheme)
                if (safeTarget > 0) {
                    val beforeItems = newSongs.subList(0, safeTarget).mapIndexed { idx, s ->
                        val attachArt = (idx == safeTarget - 1)
                        buildMediaItem(s, if (attachArt) sharedArtwork else null)
                    }
                    player.addMediaItems(0, beforeItems)
                }
                if (safeTarget + 1 < newSongs.size) {
                    val afterItems = newSongs.subList(safeTarget + 1, newSongs.size).mapIndexed { offset, s ->
                        val attachArt = (offset == 0)
                        buildMediaItem(s, if (attachArt) sharedArtwork else null)
                    }
                    player.addMediaItems(safeTarget + 1, afterItems)
                }
                exoTimelineSongIds = desiredIds
                exoTimelineArtworkTheme = if (sharedArtwork != null) activeTheme else null
                applyNativeRepeatMode()
            } catch (e: Exception) {
                Log.w(TAG, "Surgical timeline sync fallback", e)
            } finally {
                isMutatingTimeline = false
            }
            if (exoTimelineArtworkTheme != activeTheme) {
                refreshNotificationArtwork()
            }
            return
        }

        // Case 2: Player is idle/empty (e.g. cold launch) -> preload timeline cleanly without auto-playing
        if (player.mediaItemCount == 0 || player.playbackState == Player.STATE_IDLE) {
            isMutatingTimeline = true
            try {
                val sharedArtwork = ThemeArtworkGenerator.getCachedThemedArtworkBytes(context, activeTheme)
                val allItems = newSongs.mapIndexed { idx, s ->
                    val attachArt = kotlin.math.abs(idx - safeTarget) <= 1
                    buildMediaItem(s, if (attachArt) sharedArtwork else null)
                }
                val startPosMs = (_currentPositionSeconds.value.coerceAtLeast(0) * 1000L)
                player.setMediaItems(allItems, safeTarget, startPosMs)
                exoTimelineSongIds = desiredIds
                exoTimelineArtworkTheme = if (sharedArtwork != null) activeTheme else null
                applyNativeRepeatMode()
            } catch (e: Exception) {
                Log.w(TAG, "Idle timeline preload failed", e)
            } finally {
                isMutatingTimeline = false
            }
            if (exoTimelineArtworkTheme != activeTheme) {
                refreshNotificationArtwork()
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun cancelSegmentLoopGuard() {
        segmentEndMessage?.let { msg ->
            try {
                msg.cancel()
            } catch (_: Exception) {}
        }
        segmentEndMessage = null
    }

    @OptIn(UnstableApi::class)
    private fun scheduleSegmentLoopGuard() {
        cancelSegmentLoopGuard()
        if (!_segmentLoopEnabled.value || isUsingFallbackPlayer) return
        val player = exoPlayer ?: return
        if (player.mediaItemCount == 0) return

        val startSec = _segmentStartSeconds.value.coerceAtLeast(0)
        val endSec = _segmentEndSeconds.value
        if (endSec <= startSec) return

        val mediaIndex = player.currentMediaItemIndex.coerceIn(0, player.mediaItemCount - 1)
        val endMs = endSec * 1000L
        try {
            segmentEndMessage = player.createMessage { _, _ ->
                if (_segmentLoopEnabled.value && !isUsingFallbackPlayer) {
                    val targetStartSec = _segmentStartSeconds.value.coerceAtLeast(0)
                    val curIdx = player.currentMediaItemIndex.coerceIn(0, (player.mediaItemCount - 1).coerceAtLeast(0))
                    player.seekTo(curIdx, targetStartSec * 1000L)
                    _currentPositionSeconds.value = targetStartSec
                    // Re-arm immediately for the next instant A-B loop cycle
                    scheduleSegmentLoopGuard()
                }
            }
                .setLooper(Looper.getMainLooper())
                .setPosition(mediaIndex, endMs)
                .setDeleteAfterDelivery(true)
                .send()
        } catch (e: Exception) {
            Log.w(TAG, "Failed scheduling exact segment loop message", e)
        }
    }

    fun getActiveQueueSnapshot(): Pair<List<Song>, Int> {
        val snapshot = activePlaylist.toList()
        val idx = activeSongIndex.coerceIn(0, (snapshot.size - 1).coerceAtLeast(0))
        return snapshot to idx
    }

    fun isShuffleActive(): Boolean = isShuffleEnabled

    fun getRepeatModeName(): String = repeatModeName

    fun playSongFromQueueById(songId: String): Boolean {
        val target = activePlaylist.firstOrNull { it.id == songId } ?: return false
        playSong(target, activeTheme)
        return true
    }

    fun updatePlaylist(songs: List<Song>, currentIndex: Int, theme: PlayerThemeOption = activeTheme) {
        val uniqueSongs = songs.distinctBy { it.id }
        val newIds = uniqueSongs.map { it.id }.toSet()
        val oldUnshuffledIds = unshuffledPlaylist.map { it.id }.toSet()
        if (!isShuffleEnabled || newIds != oldUnshuffledIds) {
            unshuffledPlaylist = if (!isShuffleEnabled) {
                uniqueSongs
            } else {
                uniqueSongs.sortedBy { it.title.lowercase() }
            }
        }
        activePlaylist = uniqueSongs
        activeSongIndex = currentIndex.coerceIn(0, (uniqueSongs.size - 1).coerceAtLeast(0))
        activeTheme = theme
        syncExoPlayerTimelinePreservingPlayback(uniqueSongs, activeSongIndex)
        runCatching { com.example.rio_player.widget.RioPlayerWidgetProvider.updateAllWidgets(context) }
    }

    fun updatePlaybackModes(repeatMode: String, isShuffle: Boolean, isCensored: Boolean) {
        val changed = repeatModeName != repeatMode || isShuffleEnabled != isShuffle || isCensoredMode != isCensored
        repeatModeName = repeatMode
        isShuffleEnabled = isShuffle
        isCensoredMode = isCensored
        applyNativeRepeatMode()
        if (changed) {
            updateSessionCustomLayout()
            if (MusicPlaybackService.isInForeground) {
                refreshNotification()
            } else {
                runCatching { com.example.rio_player.widget.RioPlayerWidgetProvider.updateAllWidgets(context) }
            }
        }
    }

    fun updateSeekStepSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(3, 60)
        if (seekStepSeconds != clamped) {
            seekStepSeconds = clamped
            updateSessionCustomLayout()
            if (MusicPlaybackService.isInForeground) {
                refreshNotification()
            }
        }
    }

    fun updateNotificationControlMode(mode: String) {
        val valid = if (mode == PlaybackStateStore.NOTIFICATION_MODE_MODES) {
            PlaybackStateStore.NOTIFICATION_MODE_MODES
        } else {
            PlaybackStateStore.NOTIFICATION_MODE_SEEK
        }
        if (notificationControlMode != valid) {
            notificationControlMode = valid
            updateSessionCustomLayout()
            if (MusicPlaybackService.isInForeground) {
                refreshNotification()
            }
        }
    }

    fun isActivelyPlayingOrBuffering(): Boolean {
        if (isTransitioningTrack || _isPlaying.value) return true
        if (isUsingFallbackPlayer) {
            return try { fallbackMediaPlayer?.isPlaying == true } catch (_: Exception) { false }
        }
        val player = exoPlayer ?: return false
        return player.isPlaying || (player.playWhenReady && player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED)
    }

    fun pauseImmediately() {
        fadeJob?.cancel()
        isTransitioningTrack = false
        if (isUsingFallbackPlayer) {
            try {
                fallbackMediaPlayer?.let { mp ->
                    if (mp.isPlaying) mp.pause()
                }
            } catch (_: Exception) {}
        } else {
            try {
                exoPlayer?.pause()
            } catch (_: Exception) {}
        }
        _isPlaying.value = false
        stopProgressTracker()
    }

    private fun handleSongEnded() {
        if (onSongEndedListener != null) {
            onSongEndedListener?.invoke()
            return
        }
        if (activePlaylist.isEmpty()) {
            refreshNotification()
            return
        }
        val safeIdx = activeSongIndex.coerceIn(0, activePlaylist.lastIndex)
        when (repeatModeName) {
            "ONE" -> {
                val song = activePlaylist.getOrNull(safeIdx) ?: return
                playSong(song, activeTheme)
            }
            "SEGMENT" -> {
                val startSec = _segmentStartSeconds.value.coerceAtLeast(0)
                val song = activePlaylist.getOrNull(safeIdx) ?: _currentSong.value
                if (song != null) {
                    playSong(song, activeTheme)
                    if (startSec > 0) {
                        seekToSeconds(startSec)
                    }
                }
            }
            "OFF" -> {
                if (safeIdx < activePlaylist.lastIndex) {
                    activeSongIndex = safeIdx + 1
                    playSong(activePlaylist[activeSongIndex], activeTheme)
                } else {
                    refreshNotification()
                }
            }
            else -> { // "ALL"
                if (safeIdx < activePlaylist.lastIndex) {
                    activeSongIndex = safeIdx + 1
                    playSong(activePlaylist[activeSongIndex], activeTheme)
                } else if (isShuffleEnabled && activePlaylist.size > 1) {
                    val lastPlayedId = activePlaylist[safeIdx].id
                    activePlaylist = reshuffleAvoidingFirst(activePlaylist, lastPlayedId)
                    activeSongIndex = 0
                    playSong(activePlaylist[0], activeTheme)
                } else {
                    activeSongIndex = 0
                    playSong(activePlaylist[0], activeTheme)
                }
            }
        }
    }

    fun playNextSong() {
        if (onNextListener != null) {
            onNextListener?.invoke()
            return
        }
        if (activePlaylist.isNotEmpty()) {
            val safeIdx = activeSongIndex.coerceIn(0, activePlaylist.lastIndex)
            if (safeIdx < activePlaylist.lastIndex) {
                activeSongIndex = safeIdx + 1
                playSong(activePlaylist[activeSongIndex], activeTheme)
            } else if (isShuffleEnabled && activePlaylist.size > 1) {
                val lastPlayedId = activePlaylist[safeIdx].id
                activePlaylist = reshuffleAvoidingFirst(activePlaylist, lastPlayedId)
                activeSongIndex = 0
                playSong(activePlaylist[0], activeTheme)
            } else {
                activeSongIndex = 0
                playSong(activePlaylist[0], activeTheme)
            }
        }
    }

    fun playPreviousSong() {
        if (_currentPositionSeconds.value > 3) {
            seekToSeconds(0)
            return
        }
        if (onPreviousListener != null) {
            onPreviousListener?.invoke()
            return
        }
        if (activePlaylist.isNotEmpty()) {
            activeSongIndex = if (activeSongIndex > 0) activeSongIndex - 1 else activePlaylist.size - 1
            val prevSong = activePlaylist[activeSongIndex]
            playSong(prevSong, activeTheme)
        }
    }

    fun fadeInVolume(targetVolume: Float = 1.0f, durationMs: Long = 300L) {
        fadeJob?.cancel()
        if (isUsingFallbackPlayer) {
            val mp = fallbackMediaPlayer ?: return
            fadeJob = scope.launch {
                try {
                    mp.setVolume(0f, 0f)
                    val steps = 15
                    val stepDelay = durationMs / steps
                    for (i in 1..steps) {
                        if (!isActive || fallbackMediaPlayer !== mp) break
                        val currentVol = (targetVolume * (i.toFloat() / steps)).coerceIn(0f, 1f)
                        mp.setVolume(currentVol, currentVol)
                        delay(stepDelay)
                    }
                    if (fallbackMediaPlayer === mp) {
                        mp.setVolume(targetVolume, targetVolume)
                    }
                } catch (_: Exception) {}
            }
            return
        }
        val player = exoPlayer ?: return
        fadeJob = scope.launch {
            player.volume = 0f
            val steps = 15
            val stepDelay = durationMs / steps
            for (i in 1..steps) {
                if (!isActive) break
                val currentVol = targetVolume * (i.toFloat() / steps)
                player.volume = currentVol.coerceIn(0f, 1f)
                delay(stepDelay)
            }
            player.volume = targetVolume
        }
    }

    fun fadeOutAndPause(durationMs: Long = 300L, onPaused: (() -> Unit)? = null) {
        fadeJob?.cancel()
        if (isUsingFallbackPlayer) {
            val mp = fallbackMediaPlayer
            if (mp == null || !try { mp.isPlaying } catch (_: Exception) { false }) {
                onPaused?.invoke()
                return
            }
            fadeJob = scope.launch {
                try {
                    val steps = 15
                    val stepDelay = durationMs / steps
                    for (i in 1..steps) {
                        if (!isActive || fallbackMediaPlayer !== mp) break
                        val currentVol = (1f - (i.toFloat() / steps)).coerceIn(0f, 1f)
                        mp.setVolume(currentVol, currentVol)
                        delay(stepDelay)
                    }
                    if (fallbackMediaPlayer === mp) {
                        mp.setVolume(0f, 0f)
                        mp.pause()
                        mp.setVolume(1f, 1f)
                        _isPlaying.value = false
                        stopProgressTracker()
                        refreshNotification()
                    }
                } catch (_: Exception) {
                    _isPlaying.value = false
                    stopProgressTracker()
                }
                onPaused?.invoke()
            }
            return
        }
        val player = exoPlayer ?: return
        if (!player.isPlaying) {
            onPaused?.invoke()
            return
        }
        fadeJob = scope.launch {
            val steps = 15
            val stepDelay = durationMs / steps
            val initialVol = player.volume
            for (i in 1..steps) {
                if (!isActive) break
                val currentVol = initialVol * (1f - (i.toFloat() / steps))
                player.volume = currentVol.coerceIn(0f, 1f)
                delay(stepDelay)
            }
            player.volume = 0f
            player.pause()
            player.volume = 1f
            onPaused?.invoke()
        }
    }

    fun registerHeadsetReceiver(
        onPlayPause: () -> Unit,
        onNext: () -> Unit,
        onPrevious: () -> Unit
    ) {
        unregisterHeadsetReceiver()
        headsetReceiver = HeadsetControlReceiver(
            onPlayPause = onPlayPause,
            onNext = onNext,
            onPrevious = onPrevious,
            onHeadphonesDisconnected = {
                fadeOutAndPause(durationMs = 250L)
            }
        )
        val filter = IntentFilter().apply {
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction(Intent.ACTION_MEDIA_BUTTON)
        }
        ContextCompat.registerReceiver(
            context,
            headsetReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    fun unregisterHeadsetReceiver() {
        headsetReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (_: Exception) {}
            headsetReceiver = null
        }
    }

    fun buildCurrentNotification(): android.app.Notification? {
        val song = _currentSong.value ?: return null
        return notificationHelper.buildNotification(
            song = song,
            isPlaying = _isPlaying.value || isTransitioningTrack,
            theme = activeTheme,
            isCensored = isCensoredMode,
            mediaSession = mediaSession,
            isShuffle = isShuffleEnabled,
            repeatMode = repeatModeName,
            seekStepSeconds = seekStepSeconds,
            notificationControlMode = notificationControlMode
        )
    }

    private fun refreshNotification() {
        val song = _currentSong.value ?: return
        if (song.id.isBlank() || song.id == "default") return
        updateNotification(
            song = song,
            isPlaying = _isPlaying.value || isTransitioningTrack,
            theme = activeTheme,
            isCensored = isCensoredMode
        )
        runCatching { com.example.rio_player.widget.RioPlayerWidgetProvider.updateAllWidgets(context) }
    }

    /**
     * Seamlessly refreshes the active MediaSession + System Media Notification artwork in-place
     * (e.g. when Mich Dev changes vinyl pressing) without blocking the Main Thread or interrupting playback.
     */
    @OptIn(UnstableApi::class)
    fun refreshNotificationArtwork() {
        val song = _currentSong.value ?: return
        if (song.id.isBlank() || song.id == "default") return
        val requestedTheme = activeTheme
        val requestedSongId = song.id
        artworkRefreshJob?.cancel()
        artworkRefreshJob = scope.launch {
            val artworkBytes = ThemeArtworkGenerator.getCachedThemedArtworkBytes(context, requestedTheme)
                ?: withContext(Dispatchers.Default) {
                    ThemeArtworkGenerator.generateThemedArtworkBytes(context, song, requestedTheme)
                }
            if (_currentSong.value?.id != requestedSongId || activeTheme != requestedTheme) return@launch
            lastNotificationSignature = null
            exoPlayer?.let { player ->
                val currentIndex = player.currentMediaItemIndex
                val currentItem = player.currentMediaItem
                if (currentIndex >= 0 && currentItem != null && currentItem.mediaId == requestedSongId) {
                    val updatedMeta = currentItem.mediaMetadata.buildUpon().apply {
                        if (artworkBytes != null) {
                            setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                        }
                    }.build()
                    val updatedItem = currentItem.buildUpon()
                        .setMediaMetadata(updatedMeta)
                        .build()
                    isMutatingTimeline = true
                    try {
                        player.replaceMediaItem(currentIndex, updatedItem)
                        exoTimelineArtworkTheme = requestedTheme
                    } finally {
                        isMutatingTimeline = false
                    }
                }
            }
            refreshNotification()
        }
    }

    fun updateNotification(
        song: Song?,
        isPlaying: Boolean,
        theme: PlayerThemeOption,
        isCensored: Boolean = false
    ) {
        activeTheme = theme
        isCensoredMode = isCensored
        val effectivePlaying = isPlaying || isTransitioningTrack

        if (song != null && song.id.isNotBlank() && song.id != "default") {
            val notifSignature = "${song.id}|${song.title}|${song.artist}|$effectivePlaying|${theme.name}|$isCensored|$isShuffleEnabled|$repeatModeName|$seekStepSeconds|$notificationControlMode|${MusicPlaybackService.isInForeground}"
            if (notifSignature == lastNotificationSignature && MusicPlaybackService.lastNotification != null) {
                return
            }
            lastNotificationSignature = notifSignature

            val notification = notificationHelper.buildNotification(
                song = song,
                isPlaying = effectivePlaying,
                theme = theme,
                isCensored = isCensored,
                mediaSession = mediaSession,
                isShuffle = isShuffleEnabled,
                repeatMode = repeatModeName,
                seekStepSeconds = seekStepSeconds,
                notificationControlMode = notificationControlMode
            )
            MusicPlaybackService.lastNotification = notification

            val runningService = MusicPlaybackService.activeInstance
            if (runningService != null && MusicPlaybackService.isInForeground) {
                // Keep foreground alive and update notification in-place (never drop FGS between tracks or brief pauses)
                runningService.updateForegroundNotification(notification)
            } else if (effectivePlaying) {
                try {
                    val serviceIntent = Intent(context, MusicPlaybackService::class.java).apply {
                        action = MusicPlaybackService.ACTION_START_FOREGROUND
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        ContextCompat.startForegroundService(context, serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                    notificationHelper.notifyNotification(notification)
                } catch (e: Exception) {
                    Log.e(TAG, "Unable to start foreground service", e)
                    notificationHelper.notifyNotification(notification)
                }
            }
        } else {
            lastNotificationSignature = null
            notificationHelper.dismissNotification()
            if (MusicPlaybackService.activeInstance != null) {
                try {
                    val serviceIntent = Intent(context, MusicPlaybackService::class.java).apply {
                        action = MusicPlaybackService.ACTION_STOP_FOREGROUND
                    }
                    context.startService(serviceIntent)
                } catch (_: Exception) {}
            }
        }
    }

    @OptIn(UnstableApi::class)
    fun playSong(song: Song, theme: PlayerThemeOption = activeTheme, startPositionMs: Long = 0L) {
        val candidateUri = resolveSongUri(song)
        val isRemoteStream = candidateUri?.scheme.equals("http", ignoreCase = true) ||
            candidateUri?.scheme.equals("https", ignoreCase = true)
        if (isRemoteStream) {
            val netDecision = NetworkUsageManager.checkNetworkAllowed(context)
            if (netDecision is NetworkAccessDecision.Blocked) {
                isTransitioningTrack = false
                val msg = NetworkUsageManager.getBlockedMessage(context, netDecision.reason)
                onNetworkBlockedListener?.invoke(msg) ?: onPlaybackErrorListener?.invoke(msg)
                return
            }
        }
        flushListeningStats(forcePersist = true)
        statsTrackedSong = song
        statsPendingBufferMs = 0L
        statsSessionAccumulatedMs = 0L
        statsSessionCountedPlay = false
        _currentSong.value = song
        _currentPositionSeconds.value = (startPositionMs / 1000L).toInt().coerceAtLeast(0)
        activeTheme = theme
        isTransitioningTrack = true
        currentUri = resolveSongUri(song)

        val effectiveList = if (activePlaylist.any { it.id == song.id }) {
            activePlaylist
        } else {
            val single = listOf(song)
            activePlaylist = single
            single
        }
        val targetIdx = effectiveList.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        activeSongIndex = targetIdx

        exoPlayer?.let { player ->
            fadeJob?.cancel()
            releaseFallbackPlayer()
            player.volume = 1.0f

            val desiredIds = effectiveList.map { it.id }
            val hasSyncedTimeline = (exoTimelineSongIds == desiredIds && player.mediaItemCount == desiredIds.size)

            if (hasSyncedTimeline) {
                // INSTANT FAST PATH: Song is already indexed/pre-buffered in ExoPlayer's native timeline!
                // Zero stop(), zero clearMediaItems(), zero fade-in dip!
                isMutatingTimeline = true
                try {
                    player.seekTo(targetIdx, startPositionMs.coerceAtLeast(0L))
                    applyNativeRepeatMode()
                    if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                        player.prepare()
                    }
                    applyPlaybackSpeedToActivePlayer(_playbackSpeed.value)
                    player.playWhenReady = true
                    if (player.isPlaying) {
                        isTransitioningTrack = false
                        _isPlaying.value = true
                        startProgressTracker()
                    }
                } finally {
                    isMutatingTimeline = false
                }
            } else {
                // NEW QUEUE PATH: Load full queue natively for gapless playback across all upcoming tracks
                // Use 0ms cached artwork immediately on Main Thread; if cache miss, compute off-main-thread asynchronously!
                val sharedArtwork = ThemeArtworkGenerator.getCachedThemedArtworkBytes(context, theme)
                val mediaItems = effectiveList.mapIndexed { idx, itemSong ->
                    val attachArt = kotlin.math.abs(idx - targetIdx) <= 1
                    buildMediaItem(itemSong, if (attachArt) sharedArtwork else null)
                }

                isMutatingTimeline = true
                try {
                    player.setMediaItems(mediaItems, targetIdx, startPositionMs.coerceAtLeast(0L))
                    exoTimelineSongIds = desiredIds
                    exoTimelineArtworkTheme = if (sharedArtwork != null) theme else null
                    applyNativeRepeatMode()
                    player.prepare()
                    applyPlaybackSpeedToActivePlayer(_playbackSpeed.value)
                    player.playWhenReady = true
                } finally {
                    isMutatingTimeline = false
                }
            }

            if (player.audioSessionId > 0) {
                equalizerManager.initAudioEffects(player.audioSessionId)
            }
            scheduleSegmentLoopGuard()
        }

        // Update notification AFTER starting audio immediately; if artwork wasn't cached yet, generate off-main-thread
        if (exoTimelineArtworkTheme != theme) {
            refreshNotificationArtwork()
        } else {
            refreshNotification()
        }
    }

    fun setInitialSong(song: Song, positionSeconds: Int = 0) {
        _currentSong.value = song
        _currentPositionSeconds.value = positionSeconds
    }

    fun togglePlayPause(fallbackSong: Song? = null, theme: PlayerThemeOption = activeTheme) {
        activeTheme = theme
        if (isUsingFallbackPlayer) {
            val mp = fallbackMediaPlayer
            if (mp != null) {
                val playing = try { mp.isPlaying } catch (_: Exception) { false }
                if (playing) {
                    fadeOutAndPause(durationMs = 300L)
                } else {
                    try {
                        mp.start()
                        _isPlaying.value = true
                        startProgressTracker()
                        refreshNotification()
                        fadeInVolume(targetVolume = 1.0f, durationMs = 300L)
                    } catch (e: Exception) {
                        Log.e(TAG, "Fallback MediaPlayer resume failed", e)
                        releaseFallbackPlayer()
                        _isPlaying.value = false
                    }
                }
                return
            } else {
                isUsingFallbackPlayer = false
            }
        }
        exoPlayer?.let { player ->
            if (player.isPlaying) {
                fadeOutAndPause(durationMs = 110L)
            } else {
                fadeJob?.cancel()
                player.volume = 1.0f
                if (player.mediaItemCount > 0 && player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED) {
                    player.play()
                    scheduleSegmentLoopGuard()
                } else if (player.mediaItemCount > 0 && player.playbackState == Player.STATE_ENDED) {
                    val curIdx = player.currentMediaItemIndex.coerceIn(0, player.mediaItemCount - 1)
                    player.seekTo(curIdx, 0L)
                    player.prepare()
                    player.play()
                    scheduleSegmentLoopGuard()
                } else {
                    val songToPlay = fallbackSong ?: _currentSong.value
                    if (songToPlay != null && songToPlay.id.isNotBlank() && songToPlay.id != "default") {
                        val startPosMs = _currentPositionSeconds.value.coerceAtLeast(0) * 1000L
                        playSong(songToPlay, theme, startPositionMs = startPosMs)
                    }
                }
            }
        }
    }

    fun seekToSeconds(seconds: Int) {
        _currentPositionSeconds.value = seconds
        if (isUsingFallbackPlayer) {
            try {
                fallbackMediaPlayer?.seekTo(seconds * 1000)
            } catch (_: Exception) {}
        } else {
            exoPlayer?.seekTo((seconds * 1000).toLong())
            scheduleSegmentLoopGuard()
        }
    }

    fun seekBackByConfiguredStep() {
        val step = stateStore.getSeekStepSeconds()
        if (step != seekStepSeconds) {
            seekStepSeconds = step
            updateSessionCustomLayout()
        }
        seekByMillis(-step * 1000L)
    }

    fun seekForwardByConfiguredStep() {
        val step = stateStore.getSeekStepSeconds()
        if (step != seekStepSeconds) {
            seekStepSeconds = step
            updateSessionCustomLayout()
        }
        seekByMillis(step * 1000L)
    }

    private fun seekByMillis(deltaMs: Long) {
        val currentMs = when {
            isUsingFallbackPlayer -> try {
                fallbackMediaPlayer?.currentPosition?.toLong()?.coerceAtLeast(0L)
            } catch (_: Exception) {
                null
            } ?: (_currentPositionSeconds.value * 1000L)
            exoPlayer != null && exoPlayer!!.mediaItemCount > 0 -> exoPlayer!!.currentPosition.coerceAtLeast(0L)
            else -> _currentPositionSeconds.value * 1000L
        }

        val durationMs = when {
            isUsingFallbackPlayer -> try {
                fallbackMediaPlayer?.duration?.toLong()?.takeIf { it > 0L }
            } catch (_: Exception) {
                null
            }
            else -> exoPlayer?.duration?.takeIf { it != C.TIME_UNSET && it > 0L }
        } ?: ((_currentSong.value?.durationSeconds?.toLong() ?: 0L) * 1000L)

        val targetMs = if (durationMs > 0L) {
            (currentMs + deltaMs).coerceIn(0L, durationMs)
        } else {
            (currentMs + deltaMs).coerceAtLeast(0L)
        }

        _currentPositionSeconds.value = (targetMs / 1000L).toInt()
        if (isUsingFallbackPlayer) {
            try {
                fallbackMediaPlayer?.seekTo(targetMs.toInt())
            } catch (_: Exception) {}
        } else {
            exoPlayer?.let { player ->
                if (player.mediaItemCount > 0) {
                    player.seekTo(targetMs)
                    scheduleSegmentLoopGuard()
                }
            }
        }
    }

    fun setSegmentLoop(enabled: Boolean, startSec: Int, endSec: Int) {
        _segmentLoopEnabled.value = enabled
        _segmentStartSeconds.value = startSec.coerceAtLeast(0)
        _segmentEndSeconds.value = endSec.coerceAtLeast(startSec + 1)
        if (enabled) {
            scheduleSegmentLoopGuard()
        } else {
            cancelSegmentLoopGuard()
        }
    }

    fun disableSegmentLoop() {
        _segmentLoopEnabled.value = false
        cancelSegmentLoopGuard()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 10.0f)
        _playbackSpeed.value = clamped
        applyPlaybackSpeedToActivePlayer(clamped)
    }

    @OptIn(UnstableApi::class)
    fun setPreferredAudioOutputDevice(deviceInfo: AudioDeviceInfo?): Boolean {
        preferredAudioDevice = deviceInfo
        _preferredAudioDeviceId.value = deviceInfo?.id
        var applied = false
        try {
            exoPlayer?.setPreferredAudioDevice(deviceInfo)
            applied = true
        } catch (e: Exception) {
            Log.w(TAG, "Failed routing ExoPlayer to device ${deviceInfo?.productName}", e)
        }
        try {
            fallbackMediaPlayer?.setPreferredDevice(deviceInfo)
            applied = true
        } catch (e: Exception) {
            Log.w(TAG, "Failed routing fallback MediaPlayer to device ${deviceInfo?.productName}", e)
        }
        return applied
    }

    fun clearPreferredAudioOutputIfDisconnected(removedDeviceIds: Set<Int>) {
        val currentId = preferredAudioDevice?.id ?: return
        if (currentId in removedDeviceIds) {
            setPreferredAudioOutputDevice(null)
        }
    }

    private fun applyPlaybackSpeedToActivePlayer(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 10.0f)
        if (isUsingFallbackPlayer) {
            fallbackMediaPlayer?.let { mp ->
                try {
                    val params = mp.playbackParams
                    params.speed = clamped
                    mp.playbackParams = params
                } catch (e: Exception) {
                    Log.w(TAG, "Fallback MediaPlayer speed $clamped failed", e)
                }
            }
        } else {
            try {
                exoPlayer?.setPlaybackParameters(PlaybackParameters(clamped))
            } catch (e: Exception) {
                Log.w(TAG, "ExoPlayer speed $clamped failed", e)
            }
        }
    }

    private fun isLikelyHtmlOrTextFile(uri: Uri): Boolean {
        return try {
            val scheme = uri.scheme?.lowercase()
            if (scheme != "content" && scheme != "file") return false
            context.contentResolver.openInputStream(uri)?.use { input ->
                val buf = ByteArray(128)
                val read = input.read(buf)
                if (read <= 0) return true
                val header = String(buf, 0, read, Charsets.UTF_8).trimStart().lowercase()
                header.startsWith("<!doctype") ||
                    header.startsWith("<html") ||
                    header.startsWith("<head") ||
                    header.startsWith("<?xml") ||
                    header.startsWith("<body") ||
                    header.startsWith("{\"error")
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun tryPlayWithFallbackMediaPlayer(uri: Uri): Boolean {
        releaseFallbackPlayer()
        return try {
            val mp = android.media.MediaPlayer()
            mp.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            preferredAudioDevice?.let { device ->
                try {
                    mp.setPreferredDevice(device)
                } catch (_: Exception) {}
            }
            mp.setDataSource(context, uri)
            mp.setOnPreparedListener { prepared ->
                if (fallbackMediaPlayer !== prepared) return@setOnPreparedListener
                isUsingFallbackPlayer = true
                isTransitioningTrack = false
                if (prepared.audioSessionId > 0) {
                    equalizerManager.initAudioEffects(prepared.audioSessionId)
                }
                if (_playbackSpeed.value != 1.0f) {
                    try {
                        val params = prepared.playbackParams
                        params.speed = _playbackSpeed.value
                        prepared.playbackParams = params
                    } catch (e: Exception) {
                        Log.w(TAG, "Fallback MediaPlayer initial speed failed", e)
                    }
                }
                prepared.isLooping = (repeatModeName == "ONE")
                prepared.setVolume(1.0f, 1.0f)
                prepared.start()
                _isPlaying.value = true
                startProgressTracker()
                refreshNotification()
            }
            mp.setOnCompletionListener { completed ->
                if (fallbackMediaPlayer !== completed) return@setOnCompletionListener
                _isPlaying.value = false
                _currentPositionSeconds.value = 0
                stopProgressTracker()
                handleSongEnded()
            }
            mp.setOnErrorListener { failed, what, extra ->
                if (fallbackMediaPlayer !== failed) return@setOnErrorListener true
                Log.e(TAG, "Fallback MediaPlayer error what=$what extra=$extra for $uri")
                val failedSongTitle = _currentSong.value?.title ?: "Desconocida"
                releaseFallbackPlayer()
                isTransitioningTrack = false
                _isPlaying.value = false
                stopProgressTracker()
                refreshNotification()
                BugReportManager.recordProblem(
                    context = context,
                    category = ProblemCategory.PLAYBACK_ERROR,
                    severity = ProblemSeverity.INFO_WARNING,
                    titleEs = "Error en reproductor alternativo",
                    titleEn = "Fallback playback error",
                    summaryEs = "No se pudo reproducir \"$failedSongTitle\" (MediaPlayer what=$what, extra=$extra).",
                    summaryEn = "Could not play \"$failedSongTitle\" (MediaPlayer what=$what, extra=$extra).",
                    technicalDetails = "FallbackMediaPlayer: what=$what, extra=$extra\nSong: $failedSongTitle"
                )
                onPlaybackErrorListener?.invoke("El archivo de audio está dañado o su formato no es compatible")
                true
            }
            fallbackMediaPlayer = mp
            mp.prepareAsync()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Fallback MediaPlayer setup failed for $uri", e)
            releaseFallbackPlayer()
            false
        }
    }

    private fun findNetworkPolicyBlockedCause(throwable: Throwable?): NetworkPolicyBlockedException? {
        var current: Throwable? = throwable
        var depth = 0
        while (current != null && depth < 12) {
            if (current is NetworkPolicyBlockedException) return current
            current = current.cause
            depth++
        }
        return null
    }

    private fun releaseFallbackPlayer() {
        fallbackMediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            } catch (_: Exception) {}
        }
        fallbackMediaPlayer = null
        isUsingFallbackPlayer = false
    }

    private fun isAudioActivelyPlayingNow(): Boolean {
        if (!_isPlaying.value) return false
        return if (isUsingFallbackPlayer) {
            try { fallbackMediaPlayer?.isPlaying == true } catch (_: Exception) { false }
        } else {
            exoPlayer?.isPlaying == true
        }
    }

    private fun tickListeningStats(forceFlush: Boolean = false) {
        val activeSong = _currentSong.value
        val reallyPlaying = isAudioActivelyPlayingNow()
        val nowElapsed = SystemClock.elapsedRealtime()

        // If track switched, flush remaining time of the previous track first
        if (statsTrackedSong?.id != activeSong?.id) {
            val prevSong = statsTrackedSong
            if (prevSong != null && statsPendingBufferMs > 0L) {
                listeningStatsStore.recordListeningDelta(
                    song = prevSong,
                    deltaMs = statsPendingBufferMs,
                    incrementPlayCount = false,
                    forcePersist = true
                )
            }
            statsTrackedSong = activeSong
            statsPendingBufferMs = 0L
            statsSessionAccumulatedMs = 0L
            statsSessionCountedPlay = false
            statsLastTickElapsedMs = if (reallyPlaying) nowElapsed else 0L
            return
        }

        if (reallyPlaying && activeSong != null && activeSong.id.isNotBlank() && activeSong.id != "default") {
            if (statsLastTickElapsedMs > 0L) {
                val delta = (nowElapsed - statsLastTickElapsedMs).coerceIn(0L, 2_500L)
                statsPendingBufferMs += delta
                statsSessionAccumulatedMs += delta
            }
            statsLastTickElapsedMs = nowElapsed

            val shouldCountPlay = !statsSessionCountedPlay && statsSessionAccumulatedMs >= PLAY_COUNT_THRESHOLD_MS
            if (shouldCountPlay) {
                statsSessionCountedPlay = true
            }

            if (statsPendingBufferMs >= 5_000L || shouldCountPlay || forceFlush) {
                val toRecord = statsPendingBufferMs
                statsPendingBufferMs = 0L
                listeningStatsStore.recordListeningDelta(
                    song = activeSong,
                    deltaMs = toRecord,
                    incrementPlayCount = shouldCountPlay,
                    forcePersist = forceFlush
                )
            }
        } else {
            val prevSong = statsTrackedSong
            if (prevSong != null && statsPendingBufferMs > 0L) {
                val toRecord = statsPendingBufferMs
                statsPendingBufferMs = 0L
                listeningStatsStore.recordListeningDelta(
                    song = prevSong,
                    deltaMs = toRecord,
                    incrementPlayCount = false,
                    forcePersist = true
                )
            } else if (forceFlush) {
                listeningStatsStore.flushToDisk()
            }
            statsLastTickElapsedMs = 0L
        }
    }

    private fun flushListeningStats(forcePersist: Boolean = true) {
        val tracked = statsTrackedSong ?: _currentSong.value
        val nowElapsed = SystemClock.elapsedRealtime()
        if (tracked != null && isAudioActivelyPlayingNow() && statsLastTickElapsedMs > 0L) {
            val delta = (nowElapsed - statsLastTickElapsedMs).coerceIn(0L, 2_500L)
            statsPendingBufferMs += delta
            statsSessionAccumulatedMs += delta
        }
        statsLastTickElapsedMs = 0L
        if (tracked != null && tracked.id.isNotBlank() && tracked.id != "default" && statsPendingBufferMs > 0L) {
            val shouldCountPlay = !statsSessionCountedPlay && statsSessionAccumulatedMs >= PLAY_COUNT_THRESHOLD_MS
            if (shouldCountPlay) statsSessionCountedPlay = true
            val toRecord = statsPendingBufferMs
            statsPendingBufferMs = 0L
            listeningStatsStore.recordListeningDelta(
                song = tracked,
                deltaMs = toRecord,
                incrementPlayCount = shouldCountPlay,
                forcePersist = forcePersist
            )
        } else if (forcePersist) {
            listeningStatsStore.flushToDisk()
        }
    }

    private fun startProgressTracker() {
        stopProgressTracker()
        statsLastTickElapsedMs = SystemClock.elapsedRealtime()
        progressJob = scope.launch {
            while (isActive) {
                // Accumulate real listening time for Top Songs & Year-in-Review
                tickListeningStats(forceFlush = false)

                if (isUsingFallbackPlayer) {
                    fallbackMediaPlayer?.let { mp ->
                        try {
                            val posMs = mp.currentPosition.toLong()
                            val posSec = (posMs / 1000).toInt()
                            _currentPositionSeconds.value = posSec

                            if (_segmentLoopEnabled.value) {
                                val startMs = _segmentStartSeconds.value * 1000L
                                val endMs = _segmentEndSeconds.value * 1000L
                                if (endMs > startMs && posMs >= endMs) {
                                    mp.seekTo(startMs.toInt())
                                }
                            }
                        } catch (_: Exception) {}
                    }
                } else {
                    exoPlayer?.let { player ->
                        val posMs = player.currentPosition
                        val posSec = (posMs / 1000).toInt()
                        _currentPositionSeconds.value = posSec

                        if (_segmentLoopEnabled.value) {
                            val startMs = _segmentStartSeconds.value * 1000L
                            val endMs = _segmentEndSeconds.value * 1000L
                            if (endMs > startMs && posMs >= endMs) {
                                player.seekTo(startMs)
                                _currentPositionSeconds.value = _segmentStartSeconds.value.coerceAtLeast(0)
                                scheduleSegmentLoopGuard()
                            }
                        }
                    }
                }
                // Adaptive cadence: 250ms only when fallback A-B loop needs tight polling,
                // 500ms while UI is visible in foreground, 1000ms when backgrounded / screen off!
                val pollDelayMs = when {
                    isUsingFallbackPlayer && _segmentLoopEnabled.value -> 250L
                    isUiForegroundActive -> 500L
                    else -> 1_000L
                }
                delay(pollDelayMs)
            }
        }
    }

    private fun stopProgressTracker() {
        flushListeningStats(forcePersist = true)
        progressJob?.cancel()
        progressJob = null
        _liveAudioAmplitude.value = 0f
    }

    fun release() {
        fadeJob?.cancel()
        cancelSegmentLoopGuard()
        stopProgressTracker()
        listeningStatsStore.flushToDisk()
        visualizerEngine.reset()
        releaseFallbackPlayer()
        unregisterHeadsetReceiver()
        unregisterNotificationReceiver()
        notificationHelper.dismissNotification()
        equalizerManager.release()
        mediaSession?.release()
        mediaSession = null
        activeMediaSession = null
        exoPlayer?.release()
        exoPlayer = null
    }

    companion object {
        private const val TAG = "AudioPlayerManager"
        private const val PLAY_COUNT_THRESHOLD_MS = 5_000L
        private const val CMD_SEEK_BACK = "com.example.rio_player.CMD_SEEK_BACK"
        private const val CMD_SEEK_FORWARD = "com.example.rio_player.CMD_SEEK_FORWARD"
        private const val CMD_TOGGLE_SHUFFLE = "com.example.rio_player.CMD_TOGGLE_SHUFFLE"
        private const val CMD_TOGGLE_REPEAT = "com.example.rio_player.CMD_TOGGLE_REPEAT"
        @Volatile
        var instance: AudioPlayerManager? = null
            private set
        var activeMediaSession: MediaSession? = null

        fun getInstance(context: Context): AudioPlayerManager {
            return instance ?: synchronized(this) {
                instance ?: AudioPlayerManager(context.applicationContext).also { instance = it }
            }
        }
    }
}

@OptIn(UnstableApi::class)
private class NetworkPolicyEnforcingDataSource(
    private val appContext: Context,
    private val delegate: DataSource
) : DataSource {

    override fun addTransferListener(transferListener: TransferListener) {
        delegate.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        NetworkUsageManager.requireNetworkAllowed(appContext)
        return delegate.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        return delegate.read(buffer, offset, length)
    }

    override fun getUri(): Uri? = delegate.uri

    override fun getResponseHeaders(): MutableMap<String, MutableList<String>> = delegate.responseHeaders

    override fun close() {
        delegate.close()
    }
}
