package com.example.rio_player.player

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log

class MusicPlaybackService : Service() {

    companion object {
        private const val TAG = "MusicPlaybackService"
        @Volatile
        var activeInstance: MusicPlaybackService? = null
        @Volatile
        var isInForeground: Boolean = false
        @Volatile
        var lastNotification: Notification? = null

        const val ACTION_START_FOREGROUND = "com.example.rio_player.ACTION_START_FOREGROUND"
        const val ACTION_STOP_FOREGROUND = "com.example.rio_player.ACTION_STOP_FOREGROUND"
        const val ACTION_DISMISS = "com.example.rio_player.ACTION_DISMISS"
        const val ACTION_PREV = "com.example.rio_player.ACTION_PREV"
        const val ACTION_PLAY_PAUSE = "com.example.rio_player.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.rio_player.ACTION_NEXT"
        const val ACTION_SEEK_BACK = "com.example.rio_player.ACTION_SEEK_BACK"
        const val ACTION_SEEK_FORWARD = "com.example.rio_player.ACTION_SEEK_FORWARD"
        const val ACTION_TOGGLE_SHUFFLE = "com.example.rio_player.ACTION_TOGGLE_SHUFFLE"
        const val ACTION_TOGGLE_REPEAT = "com.example.rio_player.ACTION_TOGGLE_REPEAT"
    }

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        activeInstance = this
        val action = intent?.action

        // Always satisfy Android's startForegroundService() contract immediately when started via FGS
        when (action) {
            ACTION_START_FOREGROUND -> {
                ensureForeground()
            }
            ACTION_PREV -> {
                ensureForeground()
                AudioPlayerManager.getInstance(applicationContext).playPreviousSong()
            }
            ACTION_PLAY_PAUSE -> {
                ensureForeground()
                AudioPlayerManager.getInstance(applicationContext).togglePlayPause()
            }
            ACTION_NEXT -> {
                ensureForeground()
                AudioPlayerManager.getInstance(applicationContext).playNextSong()
            }
            ACTION_SEEK_BACK -> {
                ensureForeground()
                AudioPlayerManager.getInstance(applicationContext).seekBackByConfiguredStep()
            }
            ACTION_SEEK_FORWARD -> {
                ensureForeground()
                AudioPlayerManager.getInstance(applicationContext).seekForwardByConfiguredStep()
            }
            ACTION_TOGGLE_SHUFFLE -> {
                ensureForeground()
                AudioPlayerManager.getInstance(applicationContext).toggleShuffleFromNotification()
            }
            ACTION_TOGGLE_REPEAT -> {
                ensureForeground()
                AudioPlayerManager.getInstance(applicationContext).toggleRepeatFromNotification()
            }
            ACTION_DISMISS -> {
                AudioPlayerManager.instance?.pauseImmediately()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
            ACTION_STOP_FOREGROUND -> {
                if (AudioPlayerManager.instance?.isActivelyPlayingOrBuffering() != true) {
                    stopForegroundAndSelf()
                    return START_NOT_STICKY
                }
            }
            else -> {
                if (lastNotification != null || AudioPlayerManager.instance?.isActivelyPlayingOrBuffering() == true) {
                    ensureForeground()
                } else {
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun ensureForeground() {
        val notification = lastNotification
            ?: AudioPlayerManager.instance?.buildCurrentNotification()
        if (notification != null) {
            startForegroundWithNotification(notification)
        }
    }

    fun startForegroundWithNotification(notification: Notification) {
        lastNotification = notification
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    MediaNotificationHelper.NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(MediaNotificationHelper.NOTIFICATION_ID, notification)
            }
            isInForeground = true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enter foreground", e)
        }
    }

    fun updateForegroundNotification(notification: Notification) {
        lastNotification = notification
        if (!isInForeground) {
            startForegroundWithNotification(notification)
            return
        }
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(MediaNotificationHelper.NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update foreground notification", e)
        }
    }

    private fun stopForegroundAndSelf() {
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {}
        isInForeground = false
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep playing in background if music is active even when user swipes the app from Recents
        val manager = AudioPlayerManager.instance
        if (manager == null || !manager.isActivelyPlayingOrBuffering()) {
            stopForegroundAndSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        activeInstance = null
        isInForeground = false
        lastNotification = null
        super.onDestroy()
    }
}
