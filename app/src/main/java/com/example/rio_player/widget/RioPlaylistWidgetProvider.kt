package com.example.rio_player.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.RemoteViews
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.rio_player.MainActivity
import com.example.rio_player.R
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.ResolvedLanguage
import com.example.rio_player.player.AudioPlayerManager
import com.example.rio_player.ui.model.Song

/**
 * Scrollable Home-Screen Widget showing the active playback queue / current playlist.
 *
 * Uses Android 12+ [RemoteViews.RemoteCollectionItems] directly (minSdk = 31) so updates are
 * instantaneous, theme-adaptive, and immune to RemoteViewsService binder disconnect issues.
 * Tapping any track in the queue immediately starts playing that track!
 */
class RioPlaylistWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_PLAYLIST_PLAY_TRACK = "com.example.rio_player.widget.ACTION_PLAYLIST_PLAY_TRACK"
        const val ACTION_PLAYLIST_PLAY_PAUSE = "com.example.rio_player.widget.ACTION_PLAYLIST_PLAY_PAUSE"
        const val ACTION_PLAYLIST_NEXT = "com.example.rio_player.widget.ACTION_PLAYLIST_NEXT"
        const val EXTRA_SONG_ID = "extra_widget_song_id"

        private const val MAX_WIDGET_QUEUE_ITEMS = 30

        fun requestPinWidget(context: Context): Boolean {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            if (!manager.isRequestPinAppWidgetSupported) return false

            val provider = ComponentName(appContext, RioPlaylistWidgetProvider::class.java)
            return manager.requestPinAppWidget(provider, null, null)
        }

        internal fun updateWidgetsOnWorker(appContext: Context, manager: AppWidgetManager) {
            val component = ComponentName(appContext, RioPlaylistWidgetProvider::class.java)
            val appWidgetIds = manager.getAppWidgetIds(component)
            if (appWidgetIds.isEmpty()) return

            for (appWidgetId in appWidgetIds) {
                val options = manager.getAppWidgetOptions(appWidgetId)
                val views = buildRemoteViews(appContext, options)
                manager.updateAppWidget(appWidgetId, views)
            }
        }

        internal fun buildRemoteViews(context: Context, options: Bundle?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_rio_playlist)
            val theme = RioPlayerWidgetProvider.resolveActiveTheme(context)
            val lang = RioPlayerWidgetProvider.resolveUiLanguage(context)
            val isEnglish = (lang == ResolvedLanguage.ENGLISH)

            val widthDp = (options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300) ?: 300)
                .coerceIn(200, 520)
            val heightDp = (options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 240) ?: 240)
                .coerceIn(140, 520)

            val playerManager = AudioPlayerManager.instance
            val currentSong = playerManager?.currentSong?.value
            val isPlaying = playerManager?.isPlaying?.value == true
            val isCensored = PlaybackStateStore(context).getIsCensoredShuffle()
            val (fullQueue, rawActiveIdx) = playerManager?.getActiveQueueSnapshot()
                ?: (emptyList<Song>() to 0)

            val activeSongId = currentSong?.id
            val resolvedActiveIdx = if (!activeSongId.isNullOrBlank()) {
                fullQueue.indexOfFirst { it.id == activeSongId }.takeIf { it >= 0 } ?: rawActiveIdx
            } else {
                rawActiveIdx
            }

            val primaryArgb = theme.primaryColor.toArgb()
            val textPrimaryArgb = theme.textColorPrimary.toArgb()
            val textSecondaryArgb = theme.textColorSecondary.toArgb()
            val onPrimaryArgb = if (theme.primaryColor.luminance() > 0.45f) Color.BLACK else Color.WHITE

            // 1. Background, play pill & artwork (shared cached bitmaps with main widget)
            views.setImageViewBitmap(
                R.id.widget_playlist_bg_image,
                RioPlayerWidgetProvider.getOrRenderBackground(theme, widthDp, heightDp)
            )
            views.setImageViewBitmap(
                R.id.widget_playlist_btn_play_bg,
                RioPlayerWidgetProvider.getOrRenderPlayPill(theme)
            )
            val artworkBitmap = RioPlayerWidgetProvider.renderRoundedArtwork(context, currentSong, theme)
            if (artworkBitmap != null) {
                views.setImageViewBitmap(R.id.widget_playlist_artwork, artworkBitmap)
            } else {
                views.setImageViewResource(
                    R.id.widget_playlist_artwork,
                    RioPlayerWidgetProvider.resolveThemeLogoRes(theme)
                )
            }

            // 2. Header texts & quick controls
            val hasActiveSong = currentSong != null && currentSong.id != "default"
            val queueLabel = if (isEnglish) "CURRENT QUEUE" else "COLA ACTUAL"
            val badgeText = if (fullQueue.isNotEmpty()) {
                "$queueLabel • ${(resolvedActiveIdx + 1).coerceIn(1, fullQueue.size)}/${fullQueue.size}"
            } else {
                "$queueLabel • ${RioPlayerWidgetProvider.cleanThemeTitle(theme)}"
            }
            views.setTextViewText(R.id.widget_playlist_badge, badgeText)
            views.setTextColor(R.id.widget_playlist_badge, primaryArgb)

            val headerTitle = when {
                !hasActiveSong -> "Rio Player"
                isCensored -> if (isEnglish) "Surprise Song" else "Canción Sorpresa"
                else -> currentSong!!.title
            }
            val headerSub = when {
                !hasActiveSong -> if (isEnglish) "Tap to open your library" else "Toca para abrir tu biblioteca"
                isCensored -> if (isPlaying) {
                    if (isEnglish) "● Playing • Mystery" else "● Sonando • Misterio"
                } else {
                    if (isEnglish) "● Paused • Mystery" else "● Pausa • Misterio"
                }
                else -> {
                    val status = if (isPlaying) {
                        if (isEnglish) "● Playing" else "● Sonando"
                    } else {
                        if (isEnglish) "● Paused" else "● Pausa"
                    }
                    "$status • ${currentSong!!.artist}"
                }
            }
            views.setTextViewText(R.id.widget_playlist_current_title, headerTitle)
            views.setTextColor(R.id.widget_playlist_current_title, textPrimaryArgb)
            views.setTextViewText(R.id.widget_playlist_current_sub, headerSub)
            views.setTextColor(R.id.widget_playlist_current_sub, textSecondaryArgb)

            views.setInt(
                R.id.widget_playlist_divider,
                "setBackgroundColor",
                ColorUtils.setAlphaComponent(primaryArgb, 68)
            )

            views.setImageViewResource(
                R.id.widget_playlist_btn_play,
                if (isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
            )
            views.setInt(R.id.widget_playlist_btn_play, "setColorFilter", onPrimaryArgb)
            views.setInt(R.id.widget_playlist_btn_next, "setColorFilter", textPrimaryArgb)

            // 3. Empty state texts
            views.setTextViewText(
                R.id.widget_playlist_empty_title,
                if (isEnglish) "No active queue" else "Sin canciones en cola"
            )
            views.setTextColor(R.id.widget_playlist_empty_title, textPrimaryArgb)
            views.setTextViewText(
                R.id.widget_playlist_empty_sub,
                if (isEnglish) "Tap to open Rio Player and play a list" else "Toca para abrir Rio Player y reproducir tu lista"
            )
            views.setTextColor(R.id.widget_playlist_empty_sub, textSecondaryArgb)

            // 4. Build native scrollable RemoteCollectionItems (window of up to 30 tracks around current song)
            val collectionBuilder = RemoteViews.RemoteCollectionItems.Builder()
                .setHasStableIds(true)
                .setViewTypeCount(1)

            if (fullQueue.isNotEmpty()) {
                val windowStart = if (fullQueue.size <= MAX_WIDGET_QUEUE_ITEMS) {
                    0
                } else {
                    (resolvedActiveIdx - 2).coerceIn(0, (fullQueue.size - MAX_WIDGET_QUEUE_ITEMS).coerceAtLeast(0))
                }
                val windowEnd = (windowStart + MAX_WIDGET_QUEUE_ITEMS).coerceAtMost(fullQueue.size)

                for (idx in windowStart until windowEnd) {
                    val song = fullQueue[idx]
                    val isCurrentRow = (song.id == activeSongId) || (activeSongId == null && idx == resolvedActiveIdx)
                    val rowViews = RemoteViews(context.packageName, R.layout.widget_rio_playlist_item)

                    if (isCurrentRow) {
                        rowViews.setInt(
                            R.id.widget_queue_row_root,
                            "setBackgroundResource",
                            R.drawable.widget_queue_active_row_bg
                        )
                    } else {
                        rowViews.setInt(
                            R.id.widget_queue_row_root,
                            "setBackgroundColor",
                            Color.TRANSPARENT
                        )
                    }

                    val indexLabel = when {
                        isCurrentRow && isPlaying -> "▶"
                        isCurrentRow -> "❚❚"
                        else -> (idx + 1).toString().padStart(2, '0')
                    }
                    rowViews.setTextViewText(R.id.widget_queue_item_index, indexLabel)
                    rowViews.setTextColor(
                        R.id.widget_queue_item_index,
                        if (isCurrentRow) primaryArgb else ColorUtils.setAlphaComponent(textSecondaryArgb, 185)
                    )

                    val rowTitle = if (isCensored) {
                        if (isEnglish) "Surprise Song #${idx + 1}" else "Canción Sorpresa #${idx + 1}"
                    } else {
                        song.title
                    }
                    val rowArtist = if (isCensored) {
                        if (isEnglish) "??? • Mystery" else "??? • Misterio"
                    } else {
                        song.artist
                    }
                    val rowDuration = if (isCensored) {
                        "??:??"
                    } else {
                        RioPlayerWidgetProvider.formatWidgetDuration(song.durationSeconds)
                    }

                    rowViews.setTextViewText(R.id.widget_queue_item_title, rowTitle)
                    rowViews.setTextColor(
                        R.id.widget_queue_item_title,
                        if (isCurrentRow) primaryArgb else textPrimaryArgb
                    )

                    rowViews.setTextViewText(R.id.widget_queue_item_artist, rowArtist)
                    rowViews.setTextColor(
                        R.id.widget_queue_item_artist,
                        if (isCurrentRow) textPrimaryArgb else ColorUtils.setAlphaComponent(textSecondaryArgb, 200)
                    )

                    rowViews.setTextViewText(R.id.widget_queue_item_duration, rowDuration)
                    rowViews.setTextColor(
                        R.id.widget_queue_item_duration,
                        if (isCurrentRow) primaryArgb else ColorUtils.setAlphaComponent(textSecondaryArgb, 185)
                    )

                    val fillInIntent = Intent().apply {
                        putExtra(EXTRA_SONG_ID, song.id)
                    }
                    rowViews.setOnClickFillInIntent(R.id.widget_queue_row_root, fillInIntent)

                    val stableId = (song.id.hashCode().toLong() shl 16) xor idx.toLong()
                    collectionBuilder.addItem(stableId, rowViews)
                }
            }

            views.setRemoteAdapter(R.id.widget_playlist_list, collectionBuilder.build())
            views.setEmptyView(R.id.widget_playlist_list, R.id.widget_playlist_empty)

            // 5. PendingIntents (Header open app + quick Play/Next + ListView item tap template)
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val launchPendingIntent = PendingIntent.getActivity(
                context,
                2001,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_playlist_header, launchPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_playlist_empty, launchPendingIntent)

            views.setOnClickPendingIntent(
                R.id.widget_playlist_btn_play,
                buildBroadcastIntent(context, ACTION_PLAYLIST_PLAY_PAUSE, 2002)
            )
            views.setOnClickPendingIntent(
                R.id.widget_playlist_btn_next,
                buildBroadcastIntent(context, ACTION_PLAYLIST_NEXT, 2003)
            )

            // Explicit broadcast template with FLAG_MUTABLE so Android merges EXTRA_SONG_ID safely (API 34+ compliant)
            val trackTemplateIntent = Intent(context, RioPlaylistWidgetProvider::class.java).apply {
                action = ACTION_PLAYLIST_PLAY_TRACK
            }
            val trackTemplatePendingIntent = PendingIntent.getBroadcast(
                context,
                2004,
                trackTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_playlist_list, trackTemplatePendingIntent)

            return views
        }

        private fun buildBroadcastIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, RioPlaylistWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        RioPlayerWidgetProvider.updateAllWidgets(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        RioPlayerWidgetProvider.widgetExecutor.execute {
            runCatching {
                val views = buildRemoteViews(context.applicationContext, newOptions)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PLAYLIST_PLAY_TRACK -> {
                val songId = intent.getStringExtra(EXTRA_SONG_ID)
                val manager = AudioPlayerManager.instance
                if (manager != null && !songId.isNullOrBlank()) {
                    if (!manager.playSongFromQueueById(songId)) {
                        RioPlayerWidgetProvider.openApp(context)
                    }
                } else {
                    RioPlayerWidgetProvider.openApp(context)
                }
            }
            ACTION_PLAYLIST_PLAY_PAUSE -> {
                val manager = AudioPlayerManager.instance
                if (manager != null && manager.currentSong.value != null && manager.currentSong.value?.id != "default") {
                    manager.togglePlayPause()
                } else {
                    RioPlayerWidgetProvider.openApp(context)
                }
            }
            ACTION_PLAYLIST_NEXT -> {
                val manager = AudioPlayerManager.instance
                if (manager != null && manager.currentSong.value != null && manager.currentSong.value?.id != "default") {
                    manager.playNextSong()
                } else {
                    RioPlayerWidgetProvider.openApp(context)
                }
            }
        }
    }
}
