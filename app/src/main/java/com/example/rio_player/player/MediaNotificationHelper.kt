package com.example.rio_player.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaStyleNotificationHelper
import com.example.rio_player.MainActivity
import com.example.rio_player.R
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song

class MediaNotificationHelper(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private val pendingFlags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    // Cached static PendingIntents (avoids 9 Binder IPC round-trips on every notification rebuild)
    private val contentPendingIntent: PendingIntent by lazy {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        PendingIntent.getActivity(context, 0, intent, pendingFlags)
    }

    private fun buildServicePendingIntent(requestCode: Int, action: String, foreground: Boolean = true): PendingIntent {
        val intent = Intent(context, MusicPlaybackService::class.java).apply {
            this.action = action
        }
        return if (foreground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(context, requestCode, intent, pendingFlags)
        } else {
            PendingIntent.getService(context, requestCode, intent, pendingFlags)
        }
    }

    private val prevIntent by lazy { buildServicePendingIntent(1, MusicPlaybackService.ACTION_PREV) }
    private val playIntent by lazy { buildServicePendingIntent(2, MusicPlaybackService.ACTION_PLAY_PAUSE) }
    private val nextIntent by lazy { buildServicePendingIntent(3, MusicPlaybackService.ACTION_NEXT) }
    private val dismissIntent by lazy { buildServicePendingIntent(4, MusicPlaybackService.ACTION_DISMISS, foreground = false) }
    private val shuffleIntent by lazy { buildServicePendingIntent(5, MusicPlaybackService.ACTION_TOGGLE_SHUFFLE) }
    private val repeatIntent by lazy { buildServicePendingIntent(6, MusicPlaybackService.ACTION_TOGGLE_REPEAT) }
    private val seekBackIntent by lazy { buildServicePendingIntent(7, MusicPlaybackService.ACTION_SEEK_BACK) }
    private val seekForwardIntent by lazy { buildServicePendingIntent(8, MusicPlaybackService.ACTION_SEEK_FORWARD) }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Reproductor Rio Player",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra la tarjeta de reproducción multimedia del sistema con controles e íconos interactivos"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    @OptIn(UnstableApi::class)
    fun buildNotification(
        song: Song,
        isPlaying: Boolean,
        theme: PlayerThemeOption,
        isCensored: Boolean = false,
        mediaSession: MediaSession? = null,
        isShuffle: Boolean = false,
        repeatMode: String = "OFF",
        seekStepSeconds: Int = 10,
        notificationControlMode: String = PlaybackStateStore.NOTIFICATION_MODE_SEEK
    ): Notification {
        // Use compact 72×72 IconCompat for raster icons (avoids shipping 432×432 nodpi PNGs into SystemUI)
        val smallIconCompat = ThemeArtworkGenerator.resolveSmallNotificationIconCompat(context, theme)
        val smallIcon = ThemeArtworkGenerator.resolveSmallNotificationIcon(context, theme)

        val displayTitle = if (isCensored) "🎵 Canción Sorpresa" else song.title
        val displayText = if (isCensored) "??? • MISTERIO" else "${song.artist} • ${song.album}"

        val playPauseIcon = if (isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
        val playPauseTitle = if (isPlaying) "Pausar" else "Reproducir"
        val shuffleIcon = if (isShuffle) R.drawable.ic_media_shuffle_on else R.drawable.ic_media_shuffle_off
        val repeatIcon = when (repeatMode) {
            "ONE" -> R.drawable.ic_media_repeat_one
            "ALL", "SEGMENT" -> R.drawable.ic_media_repeat_all
            else -> R.drawable.ic_media_repeat_off
        }

        val useSeekButtons = notificationControlMode != PlaybackStateStore.NOTIFICATION_MODE_MODES

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .apply {
                if (smallIconCompat != null) {
                    setSmallIcon(smallIconCompat)
                } else {
                    setSmallIcon(smallIcon)
                }
            }
            .setContentTitle(displayTitle)
            .setContentText(displayText)
            .setSubText("Rio Player • ${theme.title}")
            .setColor(theme.primaryColor.toArgb())
            .setColorized(true)
            .setOngoing(isPlaying)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(dismissIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (useSeekButtons) {
            builder
                .addAction(R.drawable.ic_media_prev, "Anterior", prevIntent)
                .addAction(R.drawable.ic_media_rewind, "Retroceder ${seekStepSeconds}s", seekBackIntent)
                .addAction(playPauseIcon, playPauseTitle, playIntent)
                .addAction(R.drawable.ic_media_forward, "Adelantar ${seekStepSeconds}s", seekForwardIntent)
                .addAction(R.drawable.ic_media_next, "Siguiente", nextIntent)
        } else {
            builder
                .addAction(R.drawable.ic_media_prev, "Anterior", prevIntent)
                .addAction(playPauseIcon, playPauseTitle, playIntent)
                .addAction(R.drawable.ic_media_next, "Siguiente", nextIntent)
                .addAction(shuffleIcon, "Aleatorio", shuffleIntent)
                .addAction(repeatIcon, "Repetir", repeatIntent)
        }

        val artworkBitmap = ThemeArtworkGenerator.generateThemedArtworkBitmap(context, song, theme)
        if (artworkBitmap != null) {
            builder.setLargeIcon(artworkBitmap)
        }

        if (mediaSession != null) {
            val mediaStyle = MediaStyleNotificationHelper.MediaStyle(mediaSession)
            if (useSeekButtons) {
                mediaStyle.setShowActionsInCompactView(0, 2, 4)
            } else {
                mediaStyle.setShowActionsInCompactView(0, 1, 2)
            }
            builder.setStyle(mediaStyle)
        }

        return builder.build()
    }

    fun notifyNotification(notification: Notification) {
        try {
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
            // Safe fallback if permission is pending
        }
    }

    fun showNotification(
        song: Song,
        isPlaying: Boolean,
        theme: PlayerThemeOption,
        isCensored: Boolean = false,
        mediaSession: MediaSession? = null
    ) {
        val notification = buildNotification(song, isPlaying, theme, isCensored, mediaSession)
        notifyNotification(notification)
    }

    fun dismissNotification() {
        try {
            notificationManager.cancel(NOTIFICATION_ID)
        } catch (_: Exception) {}
    }

    companion object {
        const val CHANNEL_ID = "rio_player_media_channel"
        const val NOTIFICATION_ID = 1001
    }
}
