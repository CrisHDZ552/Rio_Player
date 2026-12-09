package com.example.rio_player.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.rio_player.data.MusicCatalogDownloaderEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Isolated external preview player dedicated exclusively to [com.example.rio_player.ui.components.AudioDownloaderScreen].
 *
 * - Runs on its own lightweight [ExoPlayer] instance so it NEVER overwrites the main player's
 *   active song, playlist queue, notification, or listening statistics.
 * - Automatically stops and releases all resources when the downloader screen is closed.
 * - Only polls playback position (at 2 Hz) while actively playing to maintain zero FPS impact.
 */
class DownloaderPreviewPlayer(appContext: Context) {

    private val context: Context = appContext.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var exoPlayer: ExoPlayer? = null
    private var tickerJob: Job? = null
    private var isReleased = false

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _positionSeconds = MutableStateFlow(0)
    val positionSeconds: StateFlow<Int> = _positionSeconds.asStateFlow()

    private val _durationSeconds = MutableStateFlow(0)
    val durationSeconds: StateFlow<Int> = _durationSeconds.asStateFlow()

    private val _playbackError = MutableStateFlow<String?>(null)
    val playbackError: StateFlow<String?> = _playbackError.asStateFlow()

    @OptIn(UnstableApi::class)
    private fun getOrCreatePlayer(): ExoPlayer? {
        if (isReleased) return null
        exoPlayer?.let { return it }

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(MusicCatalogDownloaderEngine.USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
                if (isPlaying) {
                    startPositionTicker()
                } else {
                    stopPositionTicker()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _isBuffering.value = (playbackState == Player.STATE_BUFFERING)
                if (playbackState == Player.STATE_READY) {
                    val durMs = player.duration
                    if (durMs > 0L && durMs != C.TIME_UNSET) {
                        _durationSeconds.value = (durMs / 1000L).toInt()
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    _isPlaying.value = false
                    _positionSeconds.value = _durationSeconds.value
                    stopPositionTicker()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _isPlaying.value = false
                _isBuffering.value = false
                stopPositionTicker()
                _playbackError.value = error.localizedMessage ?: "No se pudo reproducir la vista previa"
            }
        })

        exoPlayer = player
        return player
    }

    fun playUrl(streamUrl: String, fallbackDurationSeconds: Int = 0) {
        if (isReleased || streamUrl.isBlank()) return
        val player = getOrCreatePlayer() ?: return
        _playbackError.value = null
        _positionSeconds.value = 0
        _durationSeconds.value = fallbackDurationSeconds.coerceAtLeast(0)
        _isBuffering.value = true

        player.stop()
        player.clearMediaItems()
        player.setMediaItem(MediaItem.fromUri(streamUrl))
        player.prepare()
        player.playWhenReady = true
    }

    fun togglePlayPause() {
        val player = exoPlayer ?: return
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0L)
            player.playWhenReady = true
            return
        }
        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun seekToSeconds(seconds: Int) {
        val player = exoPlayer ?: return
        val clampedSec = seconds.coerceAtLeast(0)
        player.seekTo(clampedSec * 1000L)
        _positionSeconds.value = clampedSec
    }

    fun stop() {
        stopPositionTicker()
        exoPlayer?.let { player ->
            runCatching {
                player.playWhenReady = false
                player.stop()
                player.clearMediaItems()
            }
        }
        _isPlaying.value = false
        _isBuffering.value = false
        _positionSeconds.value = 0
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        stopPositionTicker()
        exoPlayer?.let { player ->
            runCatching {
                player.playWhenReady = false
                player.stop()
                player.release()
            }
        }
        exoPlayer = null
        _isPlaying.value = false
        _isBuffering.value = false
        _positionSeconds.value = 0
        _durationSeconds.value = 0
        scope.cancel()
    }

    private fun startPositionTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                val player = exoPlayer ?: break
                val posMs = player.currentPosition.coerceAtLeast(0L)
                _positionSeconds.value = (posMs / 1000L).toInt()
                val durMs = player.duration
                if (durMs > 0L && durMs != C.TIME_UNSET) {
                    _durationSeconds.value = (durMs / 1000L).toInt()
                }
                delay(500L)
            }
        }
    }

    private fun stopPositionTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }
}
