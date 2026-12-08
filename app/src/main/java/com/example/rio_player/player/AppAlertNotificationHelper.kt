package com.example.rio_player.player

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.rio_player.MainActivity
import com.example.rio_player.data.PerformanceAlertEvent
import com.example.rio_player.data.PerformanceAlertReason
import com.example.rio_player.ui.model.PlayerThemeOption

/**
 * Helper for posting heads-up system notifications (messages, announcements, and
 * performance/optimization alerts) in the Android notification bar.
 */
object AppAlertNotificationHelper {

    const val CHANNEL_ID = "rio_player_alerts_channel"
    private const val CHANNEL_NAME = "Avisos y mensajes de Rio Player"
    private const val CHANNEL_DESC = "Notificaciones de mensajes, avisos importantes y alertas de optimización"

    private const val NOTIFICATION_ID_MESSAGE_BASE = 2001
    private const val NOTIFICATION_ID_OPTIMIZATION = 2099

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun ensureChannel(context: Context): NotificationManager {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
                enableVibration(true)
                setShowBadge(true)
            }
            manager.createNotificationChannel(channel)
        }
        return manager
    }

    /**
     * Posts a heads-up message/notice notification in the Android notification bar.
     *
     * @return true if the notification was posted, false if POST_NOTIFICATIONS permission is missing.
     */
    fun showMessageNotification(
        context: Context,
        title: String,
        message: String,
        theme: PlayerThemeOption,
        subText: String = "Rio Player • Mensaje",
        notificationId: Int = NOTIFICATION_ID_MESSAGE_BASE
    ): Boolean {
        if (!hasNotificationPermission(context)) return false

        val manager = ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val smallIcon = ThemeArtworkGenerator.resolveSmallNotificationIcon(context, theme)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(smallIcon)
            .setContentTitle(title)
            .setContentText(message)
            .setSubText(subText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setColor(theme.primaryColor.toArgb())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            manager.notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Posts a heads-up notification for a detected performance / optimization alert.
     */
    fun showPerformanceAlertNotification(
        context: Context,
        alert: PerformanceAlertEvent,
        theme: PlayerThemeOption
    ): Boolean {
        val title = when (alert.reason) {
            PerformanceAlertReason.UI_STUTTER -> "Rio Player • Se ha detectado una amenaza"
            PerformanceAlertReason.LOW_FPS -> "Rio Player • Caída de FPS"
            PerformanceAlertReason.HIGH_MEMORY -> "Rio Player • Alto consumo de RAM"
            PerformanceAlertReason.HIGH_CPU -> "Rio Player • Alto consumo de CPU"
            PerformanceAlertReason.HIGH_THERMAL -> "Rio Player • Protección térmica activada"
        }
        val body = "Se pausaron las animaciones al instante. ${alert.metricDetailEs}."
        return showMessageNotification(
            context = context,
            title = title,
            message = body,
            theme = theme,
            subText = "Optimización",
            notificationId = NOTIFICATION_ID_OPTIMIZATION
        )
    }
}
