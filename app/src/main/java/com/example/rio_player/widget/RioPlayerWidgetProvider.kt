package com.example.rio_player.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import android.util.LruCache
import android.widget.RemoteViews
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.rio_player.MainActivity
import com.example.rio_player.R
import com.example.rio_player.data.AppLanguageManager
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.ResolvedLanguage
import com.example.rio_player.player.AudioPlayerManager
import com.example.rio_player.player.ThemeArtworkGenerator
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class RioPlayerWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.example.rio_player.widget.ACTION_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.example.rio_player.widget.ACTION_NEXT"
        const val ACTION_WIDGET_PREV = "com.example.rio_player.widget.ACTION_PREV"
        const val ACTION_WIDGET_SHUFFLE = "com.example.rio_player.widget.ACTION_SHUFFLE"
        const val ACTION_WIDGET_REPEAT = "com.example.rio_player.widget.ACTION_REPEAT"
        const val ACTION_WIDGET_REFRESH = "com.example.rio_player.widget.ACTION_REFRESH"

        private val EMOJI_STRIP_REGEX = Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+")

        // Bounded caches for static themed widget chrome (eliminates Bitmap allocation storm per update)
        private val bgBitmapCache = LruCache<String, Bitmap>(6)
        private val dockBitmapCache = LruCache<String, Bitmap>(4)
        private val playPillBitmapCache = LruCache<String, Bitmap>(4)
        private val statusPillBitmapCache = LruCache<String, Bitmap>(6)
        private val artworkBitmapCache = LruCache<String, Bitmap>(4)

        // Single-thread background worker + coalescing flag so widget Binder IPC & Bitmap generation NEVER block Main Thread
        internal val widgetExecutor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "RioWidgetWorker").apply { isDaemon = true }
        }
        private val widgetUpdatePending = AtomicBoolean(false)

        fun clearMemoryCaches() {
            bgBitmapCache.evictAll()
            dockBitmapCache.evictAll()
            playPillBitmapCache.evictAll()
            statusPillBitmapCache.evictAll()
            artworkBitmapCache.evictAll()
        }

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            if (!widgetUpdatePending.compareAndSet(false, true)) return
            widgetExecutor.execute {
                // Coalesce bursts of track skips so MIUI/HyperOS Launcher receives 1 clean update instead of N
                try {
                    Thread.sleep(220L)
                } catch (_: InterruptedException) {}
                widgetUpdatePending.set(false)
                runCatching {
                    val manager = AppWidgetManager.getInstance(appContext)

                    // 1. Update Main Player Widgets (fast-exit if user has no widgets pinned)
                    val playerComponent = ComponentName(appContext, RioPlayerWidgetProvider::class.java)
                    val playerIds = manager.getAppWidgetIds(playerComponent)
                    for (appWidgetId in playerIds) {
                        val options = manager.getAppWidgetOptions(appWidgetId)
                        val views = buildRemoteViews(appContext, options)
                        manager.updateAppWidget(appWidgetId, views)
                    }

                    // 2. Update Current Playlist / Queue Widgets in sync
                    RioPlaylistWidgetProvider.updateWidgetsOnWorker(appContext, manager)
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            if (!manager.isRequestPinAppWidgetSupported) return false

            val provider = ComponentName(appContext, RioPlayerWidgetProvider::class.java)
            return manager.requestPinAppWidget(provider, null, null)
        }

        internal fun resolveActiveTheme(context: Context): PlayerThemeOption {
            val savedName = PlaybackStateStore(context).getLastTheme()
            return PlayerThemeOption.entries.find { it.name == savedName }
                ?: PlayerThemeOption.KRIX_OTTER_BLUE
        }

        internal fun resolveUiLanguage(context: Context): ResolvedLanguage {
            val option = AppLanguageManager.getSavedLanguage(context)
            return AppLanguageManager.resolveLanguage(option, context.resources.configuration)
        }

        internal fun cleanThemeTitle(theme: PlayerThemeOption): String {
            return theme.title
                .replace(EMOJI_STRIP_REGEX, "")
                .replace("❤", "")
                .replace("✨", "")
                .trim()
        }

        internal fun formatWidgetDuration(totalSeconds: Int): String {
            val safe = totalSeconds.coerceAtLeast(0)
            val mins = safe / 60
            val secs = safe % 60
            return "$mins:${secs.toString().padStart(2, '0')}"
        }

        internal fun getOrRenderBackground(theme: PlayerThemeOption, widthDp: Int, heightDp: Int): Bitmap {
            val bgKey = "${theme.name}_${widthDp}_${heightDp}"
            return bgBitmapCache.get(bgKey)?.takeUnless { it.isRecycled }
                ?: renderThemedBackground(theme, widthDp, heightDp).also { bgBitmapCache.put(bgKey, it) }
        }

        internal fun getOrRenderPlayPill(theme: PlayerThemeOption): Bitmap {
            return playPillBitmapCache.get(theme.name)?.takeUnless { it.isRecycled }
                ?: renderPlayPillBackground(theme).also { playPillBitmapCache.put(theme.name, it) }
        }

        internal fun getOrRenderStatusPill(theme: PlayerThemeOption, isPlaying: Boolean): Bitmap {
            val key = "${theme.name}_$isPlaying"
            return statusPillBitmapCache.get(key)?.takeUnless { it.isRecycled }
                ?: renderStatusPillBackground(theme, isPlaying).also { statusPillBitmapCache.put(key, it) }
        }

        private fun buildRemoteViews(context: Context, options: Bundle?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_rio_player)
            val theme = resolveActiveTheme(context)
            val lang = resolveUiLanguage(context)
            val isEnglish = (lang == ResolvedLanguage.ENGLISH)

            val widthDp = (options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300) ?: 300)
                .coerceIn(180, 520)
            val heightDp = (options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 160) ?: 160)
                .coerceIn(110, 340)

            val playerManager = AudioPlayerManager.instance
            val currentSong = playerManager?.currentSong?.value
            val isPlaying = playerManager?.isPlaying?.value == true
            val currentPosSec = playerManager?.currentPositionSeconds?.value ?: 0
            val durationSec = currentSong?.durationSeconds ?: 0
            val progressFraction = if (durationSec > 0) {
                (currentPosSec.toFloat() / durationSec.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val stateStore = PlaybackStateStore(context)
            val isCensored = stateStore.getIsCensoredShuffle()
            val isShuffle = playerManager?.isShuffleActive() ?: stateStore.getIsShuffle()
            val repeatMode = playerManager?.getRepeatModeName() ?: stateStore.getRepeatMode()
            val (queueList, queueIndex) = playerManager?.getActiveQueueSnapshot() ?: (emptyList<Song>() to 0)

            val primaryArgb = theme.primaryColor.toArgb()
            val textPrimaryArgb = theme.textColorPrimary.toArgb()
            val textSecondaryArgb = theme.textColorSecondary.toArgb()
            val inactiveIconArgb = ColorUtils.setAlphaComponent(textSecondaryArgb, 175)
            val onPrimaryArgb = if (theme.primaryColor.luminance() > 0.45f) Color.BLACK else Color.WHITE

            // 1. Aspect-ratio-aware themed card background, glass controls dock, status pill, play pill & progress bar
            views.setImageViewBitmap(R.id.widget_bg_image, getOrRenderBackground(theme, widthDp, heightDp))

            val dockKey = "${theme.name}_$widthDp"
            val dockBmp = dockBitmapCache.get(dockKey)?.takeUnless { it.isRecycled }
                ?: renderControlsDock(theme, widthDp).also { dockBitmapCache.put(dockKey, it) }
            views.setImageViewBitmap(R.id.widget_controls_dock_bg, dockBmp)

            views.setImageViewBitmap(R.id.widget_btn_play_pause_bg, getOrRenderPlayPill(theme))
            views.setImageViewBitmap(R.id.widget_status_pill_bg, getOrRenderStatusPill(theme, isPlaying))

            views.setImageViewBitmap(
                R.id.widget_progress_bar,
                renderProgressBar(theme, progressFraction)
            )

            // 2. Crisp rounded artwork (cached per theme + vinyl pressing)
            val artworkBitmap = renderRoundedArtwork(context, currentSong, theme)
            if (artworkBitmap != null) {
                views.setImageViewBitmap(R.id.widget_artwork, artworkBitmap)
            } else {
                views.setImageViewResource(R.id.widget_artwork, resolveThemeLogoRes(theme))
            }

            // 3. Texts, status pill, queue counter & timestamps
            views.setTextViewText(R.id.widget_app_badge, "RIO PLAYER • ${cleanThemeTitle(theme)}")
            views.setTextColor(R.id.widget_app_badge, primaryArgb)

            val hasActiveSong = currentSong != null && currentSong.id != "default"
            val statusText = when {
                !hasActiveSong -> if (isEnglish) "● READY" else "● LISTO"
                isPlaying -> if (isEnglish) "● PLAYING" else "● SONANDO"
                else -> if (isEnglish) "● PAUSED" else "● PAUSA"
            }
            views.setTextViewText(R.id.widget_status_pill, statusText)
            views.setTextColor(
                R.id.widget_status_pill,
                if (isPlaying) primaryArgb else ColorUtils.setAlphaComponent(textPrimaryArgb, 210)
            )

            val displayTitle = when {
                !hasActiveSong -> "Rio Player"
                isCensored -> if (isEnglish) "Surprise Song" else "Canción Sorpresa"
                else -> currentSong!!.title
            }
            val displayArtist = when {
                !hasActiveSong -> if (isEnglish) "Tap to open Rio Player" else "Toca para abrir Rio Player"
                isCensored -> if (isEnglish) "??? • MYSTERY" else "??? • MISTERIO"
                else -> currentSong!!.artist
            }

            views.setTextViewText(R.id.widget_song_title, displayTitle)
            views.setTextColor(R.id.widget_song_title, textPrimaryArgb)

            views.setTextViewText(R.id.widget_song_artist, displayArtist)
            views.setTextColor(R.id.widget_song_artist, textSecondaryArgb)

            val counterText = if (hasActiveSong && queueList.isNotEmpty()) {
                "${(queueIndex + 1).coerceIn(1, queueList.size)}/${queueList.size}"
            } else {
                ""
            }
            views.setTextViewText(R.id.widget_queue_counter, counterText)
            views.setTextColor(R.id.widget_queue_counter, ColorUtils.setAlphaComponent(primaryArgb, 220))

            val elapsedText = when {
                !hasActiveSong -> "0:00"
                isCensored -> "??:??"
                else -> formatWidgetDuration(currentPosSec)
            }
            val totalText = when {
                !hasActiveSong -> "0:00"
                isCensored -> "??:??"
                else -> formatWidgetDuration(durationSec)
            }
            views.setTextViewText(R.id.widget_time_elapsed, elapsedText)
            views.setTextColor(R.id.widget_time_elapsed, ColorUtils.setAlphaComponent(textSecondaryArgb, 220))
            views.setTextViewText(R.id.widget_time_total, totalText)
            views.setTextColor(R.id.widget_time_total, ColorUtils.setAlphaComponent(textSecondaryArgb, 220))

            // 4. Playback controls icons & tints (5-button dock: Shuffle, Prev, Play/Pause, Next, Repeat)
            views.setImageViewResource(
                R.id.widget_btn_shuffle,
                if (isShuffle) R.drawable.ic_media_shuffle_on else R.drawable.ic_media_shuffle_off
            )
            views.setInt(
                R.id.widget_btn_shuffle,
                "setColorFilter",
                if (isShuffle) primaryArgb else inactiveIconArgb
            )

            views.setImageViewResource(
                R.id.widget_btn_play_pause,
                if (isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
            )
            views.setInt(R.id.widget_btn_play_pause, "setColorFilter", onPrimaryArgb)
            views.setInt(R.id.widget_btn_prev, "setColorFilter", textPrimaryArgb)
            views.setInt(R.id.widget_btn_next, "setColorFilter", textPrimaryArgb)

            val repeatIconRes = when (repeatMode) {
                "ONE" -> R.drawable.ic_media_repeat_one
                "ALL" -> R.drawable.ic_media_repeat_all
                else -> R.drawable.ic_media_repeat_off
            }
            val repeatActive = repeatMode == "ONE" || repeatMode == "ALL"
            views.setImageViewResource(R.id.widget_btn_repeat, repeatIconRes)
            views.setInt(
                R.id.widget_btn_repeat,
                "setColorFilter",
                if (repeatActive) primaryArgb else inactiveIconArgb
            )

            // 5. Click handlers
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val launchPendingIntent = PendingIntent.getActivity(
                context,
                1001,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_artwork, launchPendingIntent)

            views.setOnClickPendingIntent(
                R.id.widget_btn_prev,
                buildActionPendingIntent(context, ACTION_WIDGET_PREV, 1002)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                buildActionPendingIntent(context, ACTION_WIDGET_PLAY_PAUSE, 1003)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                buildActionPendingIntent(context, ACTION_WIDGET_NEXT, 1004)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_shuffle,
                buildActionPendingIntent(context, ACTION_WIDGET_SHUFFLE, 1005)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_repeat,
                buildActionPendingIntent(context, ACTION_WIDGET_REPEAT, 1006)
            )

            return views
        }

        private fun buildActionPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, RioPlayerWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        internal fun resolveThemeLogoRes(theme: PlayerThemeOption): Int = when {
            theme == PlayerThemeOption.KRIX_OTTER_BLUE || theme == PlayerThemeOption.DEV_KRIS -> R.drawable.logo_nut_player_blue
            theme == PlayerThemeOption.KRIX_RIOLU -> R.drawable.logo_rio_player
            theme == PlayerThemeOption.KRIX_OTTER -> R.drawable.logo_nut_player
            theme == PlayerThemeOption.KRIX_FOX -> R.drawable.logo_fox_player
            theme == PlayerThemeOption.TITOX_RED_PANDA -> R.drawable.logo_tito_player
            theme == PlayerThemeOption.DEV_TITO -> R.drawable.logo_tito_player_pink
            theme == PlayerThemeOption.DEV_JOEL -> R.drawable.logo_joel_player
            theme == PlayerThemeOption.ANGX_DELTARUNE || theme.themeCategory == "ANGX" -> R.drawable.logo_angx_deltarune
            theme == PlayerThemeOption.MICHX_NEON_PURPLE || theme == PlayerThemeOption.DEV_MICH -> R.drawable.logo_mich_player_purple
            theme == PlayerThemeOption.MICHX_MONOCHROME -> R.drawable.logo_mich_player_bw
            theme.themeCategory == "MICHX" -> R.drawable.logo_mich_player
            else -> R.drawable.logo_nut_player_blue
        }

        private fun renderThemedBackground(
            theme: PlayerThemeOption,
            widthDp: Int,
            heightDp: Int
        ): Bitmap {
            val scale = 2.2f
            val width = (widthDp * scale).toInt().coerceIn(400, 1020)
            val height = (heightDp * scale).toInt().coerceIn(240, 860)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val isPixelTheme = theme == PlayerThemeOption.GAME_BOY_8BIT || theme == PlayerThemeOption.ANGX_DELTARUNE
            val isRetroTheme = theme == PlayerThemeOption.NINTENDO_64 || theme == PlayerThemeOption.CASSETTE_VINTAGE
            val cornerRadius = when {
                isPixelTheme -> 12f * scale
                isRetroTheme -> 18f * scale
                else -> 24f * scale
            }

            val inset = 2f * scale
            val rect = RectF(inset, inset, width - inset, height - inset)
            val clipPath = Path().apply {
                addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
            }

            canvas.save()
            canvas.clipPath(clipPath)

            // 1. Deep rich base gradient
            val cardColor = theme.cardContainerColor.toArgb()
            val surfaceColor = theme.surfaceColor.toArgb()
            val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    cardColor,
                    surfaceColor,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, basePaint)

            // 2. Soft ambient radial spotlights
            val primaryArgb = theme.primaryColor.toArgb()
            val secondaryArgb = theme.secondaryColor.toArgb()
            if (theme != PlayerThemeOption.GAME_BOY_8BIT) {
                val leftGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        width * 0.16f,
                        height * 0.22f,
                        width * 0.62f,
                        intArrayOf(
                            ColorUtils.setAlphaComponent(primaryArgb, 88),
                            ColorUtils.setAlphaComponent(secondaryArgb, 36),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.50f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(rect, leftGlowPaint)

                val rightGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        width * 0.92f,
                        height * 0.86f,
                        width * 0.50f,
                        intArrayOf(
                            ColorUtils.setAlphaComponent(secondaryArgb, 56),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(rect, rightGlowPaint)

                // Subtle cyber diagonal micro-beams for extra surface craft
                val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ColorUtils.setAlphaComponent(primaryArgb, 14)
                    strokeWidth = 1.6f * scale
                }
                val step = 36f * scale
                var bx = -height.toFloat()
                while (bx < width + height) {
                    canvas.drawLine(bx, 0f, bx + height.toFloat(), height.toFloat(), beamPaint)
                    bx += step
                }
            }

            // 3. Delicate top glass sheen
            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, inset, 0f, height * 0.24f,
                    ColorUtils.setAlphaComponent(Color.WHITE, if (theme == PlayerThemeOption.GAME_BOY_8BIT) 12 else 26),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, sheenPaint)

            // Special retro micro-accent for N64 / Deltarune only
            if (theme == PlayerThemeOption.NINTENDO_64 || theme == PlayerThemeOption.ANGX_DELTARUNE) {
                val retroColors = if (theme == PlayerThemeOption.NINTENDO_64) {
                    intArrayOf(Color.parseColor("#E53935"), Color.parseColor("#FFB300"), Color.parseColor("#4CAF50"), Color.parseColor("#1E88E5"))
                } else {
                    intArrayOf(Color.parseColor("#29B6F6"), Color.parseColor("#FFD600"), Color.parseColor("#FF4DA6"), Color.parseColor("#00E676"))
                }
                val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, width.toFloat(), 0f, retroColors, null, Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, inset, width.toFloat(), inset + (2.5f * scale), accentPaint)
            }

            canvas.restore()

            // 4. Crisp gradient hairline border + soft top inner highlight
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * scale
                shader = when (theme) {
                    PlayerThemeOption.GAME_BOY_8BIT -> null
                    PlayerThemeOption.MICHX_MONOCHROME -> LinearGradient(
                        0f, 0f, width.toFloat(), height.toFloat(),
                        ColorUtils.setAlphaComponent(Color.WHITE, 195),
                        ColorUtils.setAlphaComponent(Color.WHITE, 70),
                        Shader.TileMode.CLAMP
                    )
                    else -> LinearGradient(
                        0f, 0f, width.toFloat(), height.toFloat(),
                        ColorUtils.setAlphaComponent(primaryArgb, 215),
                        ColorUtils.setAlphaComponent(secondaryArgb, 110),
                        Shader.TileMode.CLAMP
                    )
                }
                if (theme == PlayerThemeOption.GAME_BOY_8BIT) {
                    color = Color.parseColor("#0F380F")
                }
            }
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)

            return bitmap
        }

        private fun renderStatusPillBackground(theme: PlayerThemeOption, isPlaying: Boolean): Bitmap {
            val width = 160
            val height = 44
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val radius = height / 2f
            val rect = RectF(2f, 2f, width - 2f, height - 2f)

            val primaryArgb = theme.primaryColor.toArgb()
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isPlaying) {
                    ColorUtils.setAlphaComponent(primaryArgb, 52)
                } else {
                    ColorUtils.setAlphaComponent(Color.BLACK, 85)
                }
            }
            canvas.drawRoundRect(rect, radius, radius, fillPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.4f
                color = if (isPlaying) {
                    ColorUtils.setAlphaComponent(primaryArgb, 165)
                } else {
                    ColorUtils.setAlphaComponent(theme.textColorSecondary.toArgb(), 85)
                }
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)

            return bitmap
        }

        private fun renderControlsDock(theme: PlayerThemeOption, widthDp: Int): Bitmap {
            val scale = 2.2f
            val width = ((widthDp - 30).coerceAtLeast(150) * scale).toInt()
            val height = (46 * scale).toInt()
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val isPixelTheme = theme == PlayerThemeOption.GAME_BOY_8BIT || theme == PlayerThemeOption.ANGX_DELTARUNE
            val radius = if (isPixelTheme) 8f * scale else height / 2f
            val rect = RectF(1.5f, 1.5f, width - 1.5f, height - 1.5f)

            val fillColor = when (theme) {
                PlayerThemeOption.GAME_BOY_8BIT -> ColorUtils.setAlphaComponent(Color.parseColor("#0F380F"), 45)
                else -> ColorUtils.setAlphaComponent(Color.BLACK, 108)
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fillColor
            }
            canvas.drawRoundRect(rect, radius, radius, fillPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.15f * scale
                color = ColorUtils.setAlphaComponent(theme.primaryColor.toArgb(), 88)
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)

            return bitmap
        }

        private fun renderPlayPillBackground(theme: PlayerThemeOption): Bitmap {
            val width = 192
            val height = 108
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val isPixelTheme = theme == PlayerThemeOption.GAME_BOY_8BIT || theme == PlayerThemeOption.ANGX_DELTARUNE
            val radius = if (isPixelTheme) 22f else height / 2f
            val rect = RectF(3f, 3f, width - 3f, height - 3f)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    theme.primaryColor.toArgb(),
                    theme.secondaryColor.toArgb(),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, radius, radius, paint)

            // Subtle specular highlight along top edge of pill
            val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                shader = LinearGradient(
                    0f, 3f, 0f, height * 0.55f,
                    ColorUtils.setAlphaComponent(Color.WHITE, 110),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, radius, radius, highlightPaint)

            return bitmap
        }

        private fun renderProgressBar(theme: PlayerThemeOption, fraction: Float): Bitmap {
            val width = 560
            val height = 22
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val trackTop = 7f
            val trackBottom = 15f
            val trackRadius = (trackBottom - trackTop) / 2f

            // Track background
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(theme.textColorSecondary.toArgb(), 60)
            }
            canvas.drawRoundRect(RectF(6f, trackTop, width - 6f, trackBottom), trackRadius, trackRadius, trackPaint)

            // Active progress fill + luminous playhead knob
            val clamped = fraction.coerceIn(0f, 1f)
            if (clamped > 0.005f) {
                val trackUsable = (width - 12f)
                val tipX = (6f + trackUsable * clamped).coerceIn(12f, width - 6f)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        6f, 0f, tipX, 0f,
                        theme.primaryColor.toArgb(),
                        theme.secondaryColor.toArgb(),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(RectF(6f, trackTop, tipX, trackBottom), trackRadius, trackRadius, fillPaint)

                // Soft glow halo around playhead tip
                val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ColorUtils.setAlphaComponent(theme.primaryColor.toArgb(), 110)
                }
                canvas.drawCircle(tipX, height / 2f, 9f, glowPaint)

                // Crisp bright playhead dot
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (theme == PlayerThemeOption.GAME_BOY_8BIT) Color.parseColor("#0F380F") else Color.WHITE
                }
                canvas.drawCircle(tipX, height / 2f, 5.2f, dotPaint)
            }

            return bitmap
        }

        internal fun renderRoundedArtwork(
            context: Context,
            song: Song?,
            theme: PlayerThemeOption
        ): Bitmap? {
            val hasSong = song != null && song.id.isNotBlank() && song.id != "default"
            val vinylKey = when (theme) {
                PlayerThemeOption.DEV_MICH -> PlaybackStateStore(context).getMichDevVinylStyle()
                PlayerThemeOption.DEV_KRIS -> PlaybackStateStore(context).getKrisDevVinylStyle()
                PlayerThemeOption.DEV_TITO -> PlaybackStateStore(context).getTitoDevVinylStyle()
                PlayerThemeOption.DEV_JOEL -> PlaybackStateStore(context).getJoelDevVinylStyle()
                else -> ""
            }
            val cacheKey = "${theme.name}_${vinylKey}_$hasSong"
            artworkBitmapCache.get(cacheKey)?.takeUnless { it.isRecycled }?.let { return it }

            var ownsRaw = false
            val rawBitmap = try {
                if (hasSong) {
                    ThemeArtworkGenerator.generateThemedArtworkBitmap(context, song, theme)
                } else null
            } catch (_: Exception) {
                null
            } ?: try {
                ownsRaw = true
                val opts = BitmapFactory.Options().apply { inScaled = false }
                BitmapFactory.decodeResource(context.resources, resolveThemeLogoRes(theme), opts)
            } catch (_: Exception) {
                null
            } ?: return null

            val targetSize = 240
            val scaled = Bitmap.createScaledBitmap(rawBitmap, targetSize, targetSize, true)
            if (ownsRaw && scaled !== rawBitmap) {
                rawBitmap.recycle()
            }

            val output = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val radius = if (theme == PlayerThemeOption.GAME_BOY_8BIT || theme == PlayerThemeOption.ANGX_DELTARUNE) {
                20f
            } else {
                44f
            }
            val rect = RectF(3f, 3f, targetSize - 3f, targetSize - 3f)
            val clipPath = Path().apply {
                addRoundRect(rect, radius, radius, Path.Direction.CW)
            }

            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(scaled, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            if (scaled !== rawBitmap) {
                scaled.recycle()
            }

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4.5f
                color = ColorUtils.setAlphaComponent(theme.primaryColor.toArgb(), 190)
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)

            artworkBitmapCache.put(cacheKey, output)
            return output
        }

        internal fun openApp(context: Context) {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            context.startActivity(intent)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        widgetExecutor.execute {
            runCatching {
                val views = buildRemoteViews(context.applicationContext, newOptions)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_PLAY_PAUSE -> {
                val manager = AudioPlayerManager.instance
                if (manager != null && manager.currentSong.value != null && manager.currentSong.value?.id != "default") {
                    manager.togglePlayPause()
                } else {
                    openApp(context)
                }
            }
            ACTION_WIDGET_NEXT -> {
                val manager = AudioPlayerManager.instance
                if (manager != null && manager.currentSong.value != null && manager.currentSong.value?.id != "default") {
                    manager.playNextSong()
                } else {
                    openApp(context)
                }
            }
            ACTION_WIDGET_PREV -> {
                val manager = AudioPlayerManager.instance
                if (manager != null && manager.currentSong.value != null && manager.currentSong.value?.id != "default") {
                    manager.playPreviousSong()
                } else {
                    openApp(context)
                }
            }
            ACTION_WIDGET_SHUFFLE -> {
                val manager = AudioPlayerManager.instance
                if (manager != null) {
                    manager.toggleShuffleFromNotification()
                } else {
                    openApp(context)
                }
            }
            ACTION_WIDGET_REPEAT -> {
                val manager = AudioPlayerManager.instance
                if (manager != null) {
                    manager.toggleRepeatFromNotification()
                } else {
                    openApp(context)
                }
            }
            ACTION_WIDGET_REFRESH -> {
                updateAllWidgets(context)
            }
        }
    }
}
