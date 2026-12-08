package com.example.rio_player.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.rio_player.R
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object ThemeArtworkGenerator {

    internal const val NOTIFICATION_ARTWORK_SIZE_PX = 256
    private const val VIRTUAL_CANVAS_SIZE = 512
    private const val SMALL_ICON_SIZE_PX = 72

    private val artworkBytesCache = LruCache<String, ByteArray>(6)
    private val artworkBitmapCache = LruCache<String, Bitmap>(6)
    private val smallIconCompatCache = LruCache<String, IconCompat>(6)

    fun clearMemoryCaches() {
        artworkBytesCache.evictAll()
        artworkBitmapCache.evictAll()
        smallIconCompatCache.evictAll()
    }

    /**
     * Returns a compact 72×72 IconCompat for raster nodpi small notification icons (~20 KB instead of
     * ~746 KB for raw 432×432 PNGs) so Xiaomi HyperOS / Android SystemUI status-bar icon uploads stay featherweight.
     */
    fun resolveSmallNotificationIconCompat(context: Context, theme: PlayerThemeOption): IconCompat? {
        val pinned = AppThemeIconManager.ensurePinnedIconLoaded(context)
        val cacheKey = "${theme.name}_${pinned?.name ?: "auto"}"
        smallIconCompatCache.get(cacheKey)?.let { return it }
        return try {
            val resId = resolveSmallNotificationIcon(context, theme)
            val drawable = ContextCompat.getDrawable(context, resId) ?: return null
            // Keep crisp vector drawables as native resource icons; only downsample oversized raster PNGs
            if (drawable !is BitmapDrawable) return null
            val bmp = Bitmap.createBitmap(SMALL_ICON_SIZE_PX, SMALL_ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, SMALL_ICON_SIZE_PX, SMALL_ICON_SIZE_PX)
            drawable.draw(canvas)
            IconCompat.createWithBitmap(bmp).also { smallIconCompatCache.put(cacheKey, it) }
        } catch (_: Exception) {
            null
        }
    }

    fun resolveSmallNotificationIcon(context: Context, theme: PlayerThemeOption): Int {
        val pinned = AppThemeIconManager.ensurePinnedIconLoaded(context)
        if (pinned != null) {
            return pinned.iconDrawableRes
        }
        return when {
            theme == PlayerThemeOption.KRIX_OTTER_BLUE || theme == PlayerThemeOption.DEV_KRIS -> R.drawable.ic_launcher_otter_blue_art
            theme == PlayerThemeOption.KRIX_RIOLU -> R.drawable.ic_launcher_riolu_art
            theme == PlayerThemeOption.KRIX_OTTER -> R.drawable.ic_launcher_otter_art
            theme == PlayerThemeOption.KRIX_FOX -> R.drawable.ic_launcher_fox_art
            theme == PlayerThemeOption.DEV_TITO -> R.drawable.ic_launcher_titox_pink_art
            theme == PlayerThemeOption.DEV_JOEL -> R.drawable.ic_launcher_joel_art
            theme == PlayerThemeOption.TITOX_RED_PANDA || theme.themeCategory == "TITOX" -> R.drawable.ic_launcher_titox_art
            theme == PlayerThemeOption.ANGX_DELTARUNE || theme.themeCategory == "ANGX" -> R.drawable.ic_launcher_angx_fg
            theme == PlayerThemeOption.MICHX_NEON_PURPLE || theme == PlayerThemeOption.DEV_MICH -> R.drawable.ic_launcher_michx_purple_art
            theme == PlayerThemeOption.MICHX_MONOCHROME -> R.drawable.ic_launcher_michx_bw_art
            theme.themeCategory == "MICHX" -> R.drawable.ic_launcher_michx_art
            else -> R.drawable.ic_launcher_otter_blue_art
        }
    }

    private fun resolveArtworkForegroundRes(context: Context, theme: PlayerThemeOption): Int {
        val pinned = AppThemeIconManager.ensurePinnedIconLoaded(context)
        if (pinned != null) {
            return pinned.iconDrawableRes
        }
        return when {
            theme == PlayerThemeOption.KRIX_OTTER_BLUE || theme == PlayerThemeOption.DEV_KRIS -> R.drawable.ic_launcher_otter_blue_art
            theme == PlayerThemeOption.KRIX_RIOLU -> R.drawable.ic_launcher_riolu_art
            theme == PlayerThemeOption.KRIX_OTTER -> R.drawable.ic_launcher_otter_art
            theme == PlayerThemeOption.KRIX_FOX -> R.drawable.ic_launcher_fox_art
            theme == PlayerThemeOption.DEV_TITO -> R.drawable.ic_launcher_titox_pink_art
            theme == PlayerThemeOption.DEV_JOEL -> R.drawable.ic_launcher_joel_art
            theme == PlayerThemeOption.TITOX_RED_PANDA || theme.themeCategory == "TITOX" -> R.drawable.ic_launcher_titox_art
            theme == PlayerThemeOption.ANGX_DELTARUNE || theme.themeCategory == "ANGX" -> R.drawable.logo_angx_deltarune
            theme == PlayerThemeOption.MICHX_NEON_PURPLE || theme == PlayerThemeOption.DEV_MICH -> R.drawable.ic_launcher_michx_purple_art
            theme == PlayerThemeOption.MICHX_MONOCHROME -> R.drawable.ic_launcher_michx_bw_art
            theme.themeCategory == "MICHX" -> R.drawable.ic_launcher_michx_art
            else -> R.drawable.ic_launcher_otter_blue_art
        }
    }

    fun getCachedThemedArtworkBytes(context: Context, theme: PlayerThemeOption): ByteArray? {
        val vinylStyleName = when (theme) {
            PlayerThemeOption.DEV_MICH -> PlaybackStateStore(context).getMichDevVinylStyle()
            PlayerThemeOption.DEV_KRIS -> PlaybackStateStore(context).getKrisDevVinylStyle()
            PlayerThemeOption.DEV_TITO -> PlaybackStateStore(context).getTitoDevVinylStyle()
            PlayerThemeOption.DEV_JOEL -> PlaybackStateStore(context).getJoelDevVinylStyle()
            else -> ""
        }
        return artworkBytesCache.get("${theme.name}_$vinylStyleName")
    }

    fun getCachedThemedArtworkBitmap(context: Context, theme: PlayerThemeOption): Bitmap? {
        val vinylStyleName = when (theme) {
            PlayerThemeOption.DEV_MICH -> PlaybackStateStore(context).getMichDevVinylStyle()
            PlayerThemeOption.DEV_KRIS -> PlaybackStateStore(context).getKrisDevVinylStyle()
            PlayerThemeOption.DEV_TITO -> PlaybackStateStore(context).getTitoDevVinylStyle()
            PlayerThemeOption.DEV_JOEL -> PlaybackStateStore(context).getJoelDevVinylStyle()
            else -> ""
        }
        return artworkBitmapCache.get("${theme.name}_$vinylStyleName")?.takeUnless { it.isRecycled }
    }

    fun generateThemedArtworkBytes(context: Context, song: Song, theme: PlayerThemeOption): ByteArray? {
        val vinylStyleName = when (theme) {
            PlayerThemeOption.DEV_MICH -> PlaybackStateStore(context).getMichDevVinylStyle()
            PlayerThemeOption.DEV_KRIS -> PlaybackStateStore(context).getKrisDevVinylStyle()
            PlayerThemeOption.DEV_TITO -> PlaybackStateStore(context).getTitoDevVinylStyle()
            PlayerThemeOption.DEV_JOEL -> PlaybackStateStore(context).getJoelDevVinylStyle()
            else -> ""
        }
        // Artwork depends solely on active theme & vinyl style — cache per (theme, vinyl) for 0ms instant hits across all tracks!
        val cacheKey = "${theme.name}_$vinylStyleName"
        artworkBytesCache.get(cacheKey)?.let { return it }

        try {
            // Render at 256×256 RGB_565 (128 KB raw vs 1,048 KB for 512×512 ARGB_8888 — 8x lighter across Binder IPC!)
            val outSize = NOTIFICATION_ARTWORK_SIZE_PX
            val bitmap = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.RGB_565)
            val canvas = Canvas(bitmap)
            val scaleFactor = outSize.toFloat() / VIRTUAL_CANVAS_SIZE.toFloat()
            canvas.scale(scaleFactor, scaleFactor)

            when (theme) {
                PlayerThemeOption.DEV_MICH -> drawMichDevVinylNotificationArtwork(context, canvas, VIRTUAL_CANVAS_SIZE, vinylStyleName)
                PlayerThemeOption.DEV_KRIS -> drawKrisDevVinylNotificationArtwork(context, canvas, VIRTUAL_CANVAS_SIZE, vinylStyleName)
                PlayerThemeOption.DEV_TITO -> drawTitoDevVinylNotificationArtwork(context, canvas, VIRTUAL_CANVAS_SIZE, vinylStyleName)
                PlayerThemeOption.DEV_JOEL -> drawJoelDevVinylNotificationArtwork(context, canvas, VIRTUAL_CANVAS_SIZE, vinylStyleName)
                else -> drawStandardThemeNotificationArtwork(context, canvas, VIRTUAL_CANVAS_SIZE, theme)
            }

            val baos = ByteArrayOutputStream(16 * 1024)
            // Compact 256×256 JPEG 82 (~10–18 KB) prevents MediaSession / HyperOS SystemUI Binder congestion
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            val result = baos.toByteArray()

            artworkBytesCache.put(cacheKey, result)
            artworkBitmapCache.put(cacheKey, bitmap)
            return result
        } catch (_: Exception) {
            return null
        }
    }

    fun generateThemedArtworkBitmap(context: Context, song: Song, theme: PlayerThemeOption): Bitmap? {
        val vinylStyleName = when (theme) {
            PlayerThemeOption.DEV_MICH -> PlaybackStateStore(context).getMichDevVinylStyle()
            PlayerThemeOption.DEV_KRIS -> PlaybackStateStore(context).getKrisDevVinylStyle()
            PlayerThemeOption.DEV_TITO -> PlaybackStateStore(context).getTitoDevVinylStyle()
            PlayerThemeOption.DEV_JOEL -> PlaybackStateStore(context).getJoelDevVinylStyle()
            else -> ""
        }
        val cacheKey = "${theme.name}_$vinylStyleName"
        artworkBitmapCache.get(cacheKey)?.takeUnless { it.isRecycled }?.let { return it }

        try {
            val bytes = generateThemedArtworkBytes(context, song, theme) ?: return null
            artworkBitmapCache.get(cacheKey)?.takeUnless { it.isRecycled }?.let { return it }
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            if (bitmap != null) {
                artworkBitmapCache.put(cacheKey, bitmap)
            }
            return bitmap
        } catch (_: Exception) {
            return null
        }
    }

    private fun drawStandardThemeNotificationArtwork(
        context: Context,
        canvas: Canvas,
        size: Int,
        theme: PlayerThemeOption
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val bgColors = when (theme) {
            PlayerThemeOption.KRIX_OTTER_BLUE -> intArrayOf(
                Color.parseColor("#040916"),
                Color.parseColor("#0B1C3D"),
                Color.parseColor("#071229")
            )
            PlayerThemeOption.ANGX_DELTARUNE -> intArrayOf(
                Color.parseColor("#07050F"),
                Color.parseColor("#1A0E33"),
                Color.parseColor("#0B1626")
            )
            PlayerThemeOption.MICHX_MONOCHROME -> intArrayOf(
                Color.parseColor("#080808"),
                Color.parseColor("#1A1A1A"),
                Color.parseColor("#000000")
            )
            PlayerThemeOption.GAME_BOY_8BIT -> intArrayOf(
                Color.parseColor("#8BAC0F"),
                Color.parseColor("#306230"),
                Color.parseColor("#0F380F")
            )
            else -> intArrayOf(
                theme.surfaceColor.toArgb(),
                theme.cardContainerColor.toArgb(),
                theme.primaryColor.copy(alpha = 0.35f).toArgb()
            )
        }

        paint.shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), bgColors, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null

        val accentColors = theme.gradientColors.map { it.toArgb() }.toIntArray()
        if (accentColors.size >= 2) {
            paint.shader = LinearGradient(0f, 0f, size.toFloat(), 0f, accentColors, null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, size.toFloat(), 14f, paint)
            paint.shader = null
        }

        val iconRes = resolveArtworkForegroundRes(context, theme)
        val drawable = ContextCompat.getDrawable(context, iconRes)
        if (drawable != null) {
            val inset = if (theme == PlayerThemeOption.ANGX_DELTARUNE) 40 else 16
            drawable.setBounds(inset, inset, size - inset, size - inset)
            drawable.draw(canvas)
        }
    }

    /**
     * Renders the active Mich Dev collector vinyl pressing framed specifically so the full circular
     * vinyl record & purple raccoon center fit cleanly inside Android's landscape system media player
     * notification (as well as square lockscreen / car artwork displays).
     */
    private fun drawMichDevVinylNotificationArtwork(
        context: Context,
        canvas: Canvas,
        size: Int,
        vinylStyleName: String
    ) {
        val sz = size.toFloat()
        val cx = sz / 2f
        val cy = sz / 2f
        // Radius sized so the full 360° disc sits cleanly inside Android's ~2.1:1 media notification band (y ~135..377)
        val discRadius = sz * 0.228f // ~117px radius -> 234px diameter

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Rich deep themed backdrop + ambient stage accents per vinyl style
        val bgColors = when (vinylStyleName) {
            "PARTY_STAR_BOARD" -> intArrayOf(Color.parseColor("#130329"), Color.parseColor("#2E0859"), Color.parseColor("#120324"))
            "SYNTHWAVE_PURPLE" -> intArrayOf(Color.parseColor("#130226"), Color.parseColor("#2A064D"), Color.parseColor("#110122"))
            "GOLD_PLATINUM" -> intArrayOf(Color.parseColor("#160A1E"), Color.parseColor("#2A1624"), Color.parseColor("#0F0618"))
            "HOLOGRAPHIC_PRISM" -> intArrayOf(Color.parseColor("#0B0A1F"), Color.parseColor("#1B1038"), Color.parseColor("#0A1A2B"))
            "GALAXY_SPLATTER" -> intArrayOf(Color.parseColor("#08031A"), Color.parseColor("#180736"), Color.parseColor("#09041D"))
            "FROSTED_WHITE" -> intArrayOf(Color.parseColor("#1A0D2E"), Color.parseColor("#2B1648"), Color.parseColor("#120822"))
            "PIXEL_8BIT" -> intArrayOf(Color.parseColor("#0B0418"), Color.parseColor("#1C0933"), Color.parseColor("#090314"))
            else -> intArrayOf(Color.parseColor("#0E041C"), Color.parseColor("#20093B"), Color.parseColor("#0A0314"))
        }
        paint.shader = LinearGradient(0f, 0f, sz, sz, bgColors, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, sz, sz, paint)
        paint.shader = null

        drawMichDevBackdropDetails(canvas, sz, cx, cy, discRadius, vinylStyleName)

        // Subtle ultraviolet cyber-arcade corner HUD reticles
        val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 224, 64, 251)
            strokeWidth = 3.0f
            strokeCap = Paint.Cap.ROUND
        }
        val inset = sz * 0.06f
        val arm = sz * 0.08f
        canvas.drawLine(inset, inset, inset + arm, inset, hudPaint)
        canvas.drawLine(inset, inset, inset, inset + arm, hudPaint)
        canvas.drawLine(sz - inset - arm, inset, sz - inset, inset, hudPaint)
        canvas.drawLine(sz - inset, inset, sz - inset, inset + arm, hudPaint)
        canvas.drawLine(inset, sz - inset, inset + arm, sz - inset, hudPaint)
        canvas.drawLine(inset, sz - inset - arm, inset, sz - inset, hudPaint)
        canvas.drawLine(sz - inset - arm, sz - inset, sz - inset, sz - inset, hudPaint)
        canvas.drawLine(sz - inset, sz - inset - arm, sz - inset, sz - inset, hudPaint)

        // 2. Ambient radial halo behind the vinyl
        val haloColor = when (vinylStyleName) {
            "PARTY_STAR_BOARD" -> Color.argb(135, 255, 213, 79)
            "GOLD_PLATINUM" -> Color.argb(120, 255, 213, 79)
            "HOLOGRAPHIC_PRISM" -> Color.argb(115, 0, 229, 255)
            "GALAXY_SPLATTER" -> Color.argb(115, 255, 46, 151)
            "FROSTED_WHITE" -> Color.argb(115, 225, 190, 231)
            "PIXEL_8BIT" -> Color.argb(115, 0, 229, 255)
            else -> Color.argb(125, 213, 0, 249)
        }
        paint.shader = RadialGradient(
            cx, cy, discRadius * 1.48f,
            intArrayOf(haloColor, Color.TRANSPARENT),
            floatArrayOf(0.42f, 1.0f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, discRadius * 1.48f, paint)
        paint.shader = null

        // 3. Draw the exact chosen vinyl disc (either true 8-bit pixel vinyl or smooth collector vinyl)
        if (vinylStyleName == "PIXEL_8BIT") {
            drawPixel8BitVinylForNotification(context, canvas, cx, cy, discRadius)
        } else {
            drawCollectorVinylForNotification(context, canvas, cx, cy, discRadius, vinylStyleName)
        }
    }

    private fun drawMichDevBackdropDetails(
        canvas: Canvas,
        sz: Float,
        cx: Float,
        cy: Float,
        discRadius: Float,
        style: String
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (style) {
            "PARTY_STAR_BOARD" -> {
                val ringR = discRadius * 1.32f
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.4f
                p.color = Color.argb(95, 224, 64, 251)
                canvas.drawCircle(cx, cy, ringR, p)
                p.style = Paint.Style.FILL
                val spacePalette = intArrayOf(
                    Color.parseColor("#29B6F6"),
                    Color.parseColor("#E040FB"),
                    Color.parseColor("#FF4081"),
                    Color.parseColor("#FFD54F")
                )
                for (i in 0 until 12) {
                    val rad = Math.toRadians(i * 30.0)
                    val sx = cx + (cos(rad) * ringR).toFloat()
                    val sy = cy + (sin(rad) * ringR).toFloat()
                    p.color = spacePalette[i % spacePalette.size]
                    canvas.drawCircle(sx, sy, if (i % 4 == 3) 9f else 6.5f, p)
                }
            }
            "SYNTHWAVE_PURPLE" -> {
                val horizonY = cy + 8f
                p.color = Color.argb(125, 224, 64, 251)
                p.strokeWidth = 2.5f
                canvas.drawLine(0f, horizonY, sz, horizonY, p)
                p.color = Color.argb(72, 213, 0, 249)
                p.strokeWidth = 1.6f
                for (i in -5..5) {
                    val norm = i / 5f
                    canvas.drawLine(cx + norm * sz * 0.16f, horizonY, cx + norm * sz * 0.95f, sz, p)
                }
                for (row in 1..6) {
                    val t = (row / 6f).let { it * it }
                    val y = horizonY + (sz - horizonY) * t
                    canvas.drawLine(0f, y, sz, y, p)
                }
            }
            "GOLD_PLATINUM" -> {
                p.strokeWidth = 7f
                p.strokeCap = Paint.Cap.ROUND
                for (i in 0 until 12) {
                    val ang = Math.toRadians(i * 30.0)
                    val endX = cx + (cos(ang) * sz * 0.55f).toFloat()
                    val endY = cy + (sin(ang) * sz * 0.55f).toFloat()
                    p.shader = LinearGradient(
                        cx, cy, endX, endY,
                        Color.argb(65, 255, 224, 130), Color.TRANSPARENT, Shader.TileMode.CLAMP
                    )
                    canvas.drawLine(cx, cy, endX, endY, p)
                }
                p.shader = null
            }
            "HOLOGRAPHIC_PRISM" -> {
                p.shader = SweepGradient(
                    cx, cy,
                    intArrayOf(
                        Color.argb(55, 0, 229, 255),
                        Color.argb(65, 224, 64, 251),
                        Color.argb(55, 255, 64, 129),
                        Color.argb(65, 124, 77, 255),
                        Color.argb(55, 0, 229, 255)
                    ),
                    null
                )
                canvas.drawCircle(cx, cy, sz * 0.52f, p)
                p.shader = null
            }
            "GALAXY_SPLATTER" -> {
                val starCoords = listOf(
                    0.10f to 0.34f, 0.18f to 0.44f, 0.12f to 0.62f, 0.24f to 0.56f,
                    0.88f to 0.36f, 0.80f to 0.46f, 0.90f to 0.60f, 0.76f to 0.64f,
                    0.30f to 0.32f, 0.70f to 0.33f, 0.32f to 0.68f, 0.68f to 0.67f
                )
                val colors = intArrayOf(Color.WHITE, Color.parseColor("#00E5FF"), Color.parseColor("#FF4081"), Color.parseColor("#B388FF"))
                starCoords.forEachIndexed { idx, (fx, fy) ->
                    p.color = colors[idx % colors.size]
                    canvas.drawCircle(sz * fx, sz * fy, if (idx % 2 == 0) 3.2f else 2.2f, p)
                }
            }
            "FROSTED_WHITE" -> {
                val orbs = listOf(0.14f to 0.40f, 0.22f to 0.60f, 0.84f to 0.42f, 0.78f to 0.62f, 0.10f to 0.54f, 0.90f to 0.52f)
                orbs.forEach { (fx, fy) ->
                    val ox = sz * fx
                    val oy = sz * fy
                    p.shader = RadialGradient(
                        ox, oy, 22f,
                        intArrayOf(Color.argb(115, 246, 242, 252), Color.TRANSPARENT),
                        null, Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(ox, oy, 22f, p)
                }
                p.shader = null
            }
            "PIXEL_8BIT" -> {
                val px = 10f
                p.color = Color.argb(55, 0, 0, 0)
                var y = 0f
                while (y < sz) {
                    canvas.drawRect(0f, y, sz, y + 4f, p)
                    y += 14f
                }
                // Retro pixel blocks along left & right sides inside the visible media card band
                val blockCols = intArrayOf(Color.parseColor("#00E5FF"), Color.parseColor("#FF2E97"), Color.parseColor("#D500F9"))
                for (i in 0 until 6) {
                    val col = blockCols[i % blockCols.size]
                    p.color = Color.argb(120, Color.red(col), Color.green(col), Color.blue(col))
                    val bx = 28f + i * 16f
                    val bh = (2 + (i % 3)) * px
                    canvas.drawRect(bx, cy + discRadius - bh, bx + px, cy + discRadius, p)
                    val rx = sz - 38f - i * 16f
                    canvas.drawRect(rx, cy + discRadius - bh, rx + px, cy + discRadius, p)
                }
            }
            else -> {
                // OBSIDIAN_NEON: sonar rings behind disc
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.5f
                p.color = Color.argb(85, 224, 64, 251)
                canvas.drawCircle(cx, cy, discRadius * 1.22f, p)
                p.color = Color.argb(50, 124, 77, 255)
                canvas.drawCircle(cx, cy, discRadius * 1.44f, p)
            }
        }
    }

    private fun drawCollectorVinylForNotification(
        context: Context,
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        style: String
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Base Vinyl Pressing Gradient
        val (bodyColors, bodyStops) = when (style) {
            "PARTY_STAR_BOARD" -> intArrayOf(
                Color.parseColor("#2B0059"), Color.parseColor("#42067D"), Color.parseColor("#240347"),
                Color.parseColor("#53099E"), Color.parseColor("#28044D"), Color.parseColor("#15022B")
            ) to floatArrayOf(0f, 0.45f, 0.60f, 0.76f, 0.90f, 1f)
            "SYNTHWAVE_PURPLE" -> intArrayOf(
                Color.parseColor("#29004D"), Color.parseColor("#3E0078"), Color.parseColor("#5A00A8"),
                Color.parseColor("#350068"), Color.parseColor("#6A00C9"), Color.parseColor("#230042")
            ) to floatArrayOf(0f, 0.46f, 0.58f, 0.72f, 0.86f, 1f)
            "GOLD_PLATINUM" -> intArrayOf(
                Color.parseColor("#6B4700"), Color.parseColor("#B87F0A"), Color.parseColor("#FFD54F"),
                Color.parseColor("#C48B0E"), Color.parseColor("#FFE082"), Color.parseColor("#8C5B00")
            ) to floatArrayOf(0f, 0.46f, 0.58f, 0.72f, 0.86f, 1f)
            "HOLOGRAPHIC_PRISM" -> intArrayOf(
                Color.parseColor("#121024"), Color.parseColor("#1A1633"), Color.parseColor("#1E2B42"),
                Color.parseColor("#2D1742"), Color.parseColor("#15273B"), Color.parseColor("#0B0A18")
            ) to floatArrayOf(0f, 0.46f, 0.62f, 0.76f, 0.90f, 1f)
            "GALAXY_SPLATTER" -> intArrayOf(
                Color.parseColor("#0C0524"), Color.parseColor("#130836"), Color.parseColor("#0A041E"),
                Color.parseColor("#1B0A47"), Color.parseColor("#060214")
            ) to floatArrayOf(0f, 0.48f, 0.68f, 0.85f, 1f)
            "FROSTED_WHITE" -> intArrayOf(
                Color.parseColor("#D5CBE6"), Color.parseColor("#EBE5F5"), Color.parseColor("#F6F2FC"),
                Color.parseColor("#D8CEE8"), Color.parseColor("#F1ECF9"), Color.parseColor("#C7BADB")
            ) to floatArrayOf(0f, 0.46f, 0.62f, 0.78f, 0.92f, 1f)
            else -> intArrayOf(
                Color.parseColor("#150924"), Color.parseColor("#101016"), Color.parseColor("#0A0A0E"),
                Color.parseColor("#16131E"), Color.parseColor("#09090D"), Color.parseColor("#15121D"), Color.parseColor("#060609")
            ) to floatArrayOf(0f, 0.44f, 0.50f, 0.66f, 0.78f, 0.92f, 1f)
        }
        paint.shader = RadialGradient(cx, cy, radius, bodyColors, bodyStops, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, paint)
        paint.shader = null

        // 2. Special Pressing Patterns (Party Board Ring / Galaxy Splatter / Holographic Prism)
        if (style == "PARTY_STAR_BOARD") {
            val boardR = radius * 0.74f
            val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val spaceColors = intArrayOf(
                Color.parseColor("#29B6F6"),
                Color.parseColor("#E040FB"),
                Color.parseColor("#FF4081"),
                Color.parseColor("#FFD54F")
            )
            for (i in 0 until 12) {
                val rad = Math.toRadians(i * 30.0)
                val sx = cx + (cos(rad) * boardR).toFloat()
                val sy = cy + (sin(rad) * boardR).toFloat()
                tilePaint.color = spaceColors[i % spaceColors.size]
                canvas.drawCircle(sx, sy, if (i % 4 == 3) 6.5f else 5.0f, tilePaint)
                tilePaint.color = Color.argb(165, 255, 255, 255)
                canvas.drawCircle(sx, sy, 2.2f, tilePaint)
            }
        } else if (style == "GALAXY_SPLATTER") {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = radius * 0.095f
            }
            val specs = listOf(
                Triple(-15f, 24f, Color.argb(150, 255, 46, 151)),
                Triple(38f, 18f, Color.argb(145, 0, 212, 255)),
                Triple(88f, 28f, Color.argb(140, 179, 136, 255)),
                Triple(142f, 22f, Color.argb(135, 255, 64, 129)),
                Triple(205f, 30f, Color.argb(130, 0, 229, 255)),
                Triple(264f, 20f, Color.argb(155, 224, 64, 251))
            )
            specs.forEachIndexed { idx, (startDeg, sweepDeg, col) ->
                val rBand = radius * (0.58f + (idx % 3) * 0.13f)
                arcPaint.color = col
                canvas.drawArc(
                    RectF(cx - rBand, cy - rBand, cx + rBand, cy + rBand),
                    startDeg, sweepDeg, false, arcPaint
                )
            }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val starAngles = doubleArrayOf(18.0, 62.0, 115.0, 174.0, 228.0, 286.0, 336.0)
            starAngles.forEachIndexed { idx, deg ->
                val rad = Math.toRadians(deg)
                val dist = radius * (0.58f + (idx % 3) * 0.12f)
                dotPaint.color = when (idx % 3) {
                    0 -> Color.WHITE
                    1 -> Color.parseColor("#00E5FF")
                    else -> Color.parseColor("#FF4081")
                }
                canvas.drawCircle(cx + (cos(rad) * dist).toFloat(), cy + (sin(rad) * dist).toFloat(), 2.6f, dotPaint)
            }
        } else if (style == "HOLOGRAPHIC_PRISM") {
            paint.shader = SweepGradient(
                cx, cy,
                intArrayOf(
                    Color.argb(75, 224, 64, 251),
                    Color.argb(85, 0, 229, 255),
                    Color.argb(75, 124, 77, 255),
                    Color.argb(80, 255, 64, 129),
                    Color.argb(85, 24, 255, 255),
                    Color.argb(75, 224, 64, 251)
                ),
                null
            )
            canvas.drawCircle(cx, cy, radius * 0.96f, paint)
            paint.shader = null
        }

        // 3. Concentric Vinyl Micro-Grooves
        val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE }
        val grooveStart = radius * 0.49f
        val grooveEnd = radius * 0.95f
        val grooveCount = 20
        val dividerColor = when (style) {
            "FROSTED_WHITE" -> Color.argb(95, 142, 123, 168)
            "GOLD_PLATINUM" -> Color.argb(120, 90, 59, 0)
            else -> Color.parseColor("#040407")
        }
        for (i in 0 until grooveCount) {
            val r = grooveStart + (grooveEnd - grooveStart) * (i.toFloat() / (grooveCount - 1))
            if (i == 7 || i == 14) {
                groovePaint.strokeWidth = 2.6f
                groovePaint.color = dividerColor
            } else {
                groovePaint.strokeWidth = 1.15f
                groovePaint.color = when (style) {
                    "SYNTHWAVE_PURPLE" -> if (i % 2 == 0) Color.argb(75, 234, 128, 252) else Color.argb(115, 26, 0, 51)
                    "GOLD_PLATINUM" -> if (i % 2 == 0) Color.argb(95, 255, 248, 225) else Color.argb(95, 112, 72, 0)
                    "HOLOGRAPHIC_PRISM" -> if (i % 2 == 0) Color.argb(75, 0, 229, 255) else Color.argb(70, 224, 64, 251)
                    "FROSTED_WHITE" -> if (i % 2 == 0) Color.argb(65, 106, 88, 133) else Color.argb(140, 255, 255, 255)
                    else -> if (i % 3 == 0) Color.argb(48, 224, 64, 251) else Color.argb(30, 255, 255, 255)
                }
            }
            canvas.drawCircle(cx, cy, r, groovePaint)
        }

        // 4. Anisotropic Turntable Sheen over grooves
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = radius * 0.48f
            shader = SweepGradient(
                cx, cy,
                intArrayOf(
                    Color.TRANSPARENT, Color.argb(55, 255, 255, 255), Color.argb(60, 224, 64, 251), Color.TRANSPARENT,
                    Color.TRANSPARENT, Color.argb(45, 255, 255, 255), Color.argb(50, 124, 77, 255), Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.09f, 0.16f, 0.24f, 0.50f, 0.59f, 0.66f, 0.74f)
            )
        }
        canvas.drawCircle(cx, cy, radius * 0.72f, sheenPaint)

        // 5. Outer Beveled Rim
        val rimColor = when (style) {
            "PARTY_STAR_BOARD",
            "GOLD_PLATINUM" -> Color.parseColor("#FFD54F")
            "HOLOGRAPHIC_PRISM" -> Color.parseColor("#00E5FF")
            "GALAXY_SPLATTER" -> Color.parseColor("#FF2E97")
            else -> Color.parseColor("#D500F9")
        }
        groovePaint.strokeWidth = 2.6f
        groovePaint.color = Color.argb(190, Color.red(rimColor), Color.green(rimColor), Color.blue(rimColor))
        canvas.drawCircle(cx, cy, radius - 1.3f, groovePaint)

        // 6. Center Record Label + Purple Raccoon Artwork
        val labelRadius = radius * 0.435f
        paint.shader = RadialGradient(
            cx, cy, labelRadius,
            intArrayOf(Color.parseColor("#280D47"), Color.parseColor("#140624"), Color.parseColor("#0A0314")),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, labelRadius, paint)
        paint.shader = null

        groovePaint.strokeWidth = 3.0f
        groovePaint.color = rimColor
        canvas.drawCircle(cx, cy, labelRadius, groovePaint)

        val raccoonDrawable = ContextCompat.getDrawable(context, R.drawable.ic_launcher_michx_purple_art)
        if (raccoonDrawable != null) {
            val drawHalf = (labelRadius * 1.24f).toInt()
            raccoonDrawable.setBounds(
                (cx - drawHalf).toInt(),
                (cy - drawHalf).toInt(),
                (cx + drawHalf).toInt(),
                (cy + drawHalf).toInt()
            )
            raccoonDrawable.draw(canvas)
        }
    }

    private fun drawPixel8BitVinylForNotification(
        context: Context,
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float
    ) {
        val grid = 32
        val discSize = radius * 2f
        val cell = discSize / grid.toFloat()
        val originX = cx - radius
        val originY = cy - radius
        val mid = (grid - 1) / 2f
        val rectPaint = Paint().apply { isAntiAlias = false }

        for (gy in 0 until grid) {
            for (gx in 0 until grid) {
                val dx = gx - mid
                val dy = gy - mid
                val dist = sqrt(dx * dx + dy * dy)
                if (dist > 15.6f) continue

                rectPaint.color = when {
                    dist > 14.35f -> if ((gx + gy) % 4 == 0) Color.parseColor("#00E5FF") else Color.parseColor("#D500F9")
                    dist in 6.75f..7.85f -> if ((gx + gy) % 3 == 0) Color.parseColor("#00E5FF") else Color.parseColor("#E040FB")
                    dist < 6.75f -> if ((gx + gy) % 2 == 0) Color.parseColor("#150626") else Color.parseColor("#110520")
                    else -> {
                        val isTopLeftSheen = (dx < -2f && dy < -2f && abs(dx - dy) < 2.2f && dist in 9.0f..13.5f)
                        val isBottomRightSheen = (dx > 2f && dy > 2f && abs(dx - dy) < 2.2f && dist in 9.0f..13.5f)
                        val ringBand = dist.toInt()
                        when {
                            isTopLeftSheen -> if (ringBand % 2 == 0) Color.argb(185, 255, 255, 255) else Color.argb(190, 0, 229, 255)
                            isBottomRightSheen -> Color.argb(165, 224, 64, 251)
                            ringBand == 11 -> Color.parseColor("#05030A")
                            ringBand % 2 == 0 -> Color.parseColor("#281745")
                            else -> Color.parseColor("#0D0818")
                        }
                    }
                }
                val x = originX + gx * cell
                val y = originY + gy * cell
                canvas.drawRect(x, y, x + cell + 0.5f, y + cell + 0.5f, rectPaint)
            }
        }

        // Quantized 22x22 nearest-neighbor 8-bit Raccoon sprite right in the center
        val sprite = createPixelatedRaccoonBitmap(context, gridSize = 22)
        if (sprite != null) {
            val spriteSide = (discSize * 0.34f).toInt().coerceAtLeast(1)
            val left = (cx - spriteSide / 2f).toInt()
            val top = (cy - spriteSide / 2f).toInt()
            val pixelPaint = Paint().apply {
                isAntiAlias = false
                isFilterBitmap = false
            }
            canvas.drawBitmap(
                sprite,
                Rect(0, 0, sprite.width, sprite.height),
                Rect(left, top, left + spriteSide, top + spriteSide),
                pixelPaint
            )
            sprite.recycle()
        }
    }

    private fun createPixelatedRaccoonBitmap(context: Context, gridSize: Int = 22): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            val raw = BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_michx_purple_art, opts) ?: return null
            val w = raw.width
            val h = raw.height
            val rawPixels = IntArray(w * h)
            raw.getPixels(rawPixels, 0, w, 0, 0, w, h)
            raw.recycle()

            var minX = w; var minY = h; var maxX = 0; var maxY = 0
            for (y in 0 until h) {
                val rowOff = y * w
                for (x in 0 until w) {
                    if (((rawPixels[rowOff + x] ushr 24) and 0xFF) > 40) {
                        if (x < minX) minX = x; if (x > maxX) maxX = x
                        if (y < minY) minY = y; if (y > maxY) maxY = y
                    }
                }
            }
            if (maxX <= minX || maxY <= minY) {
                minX = 0; minY = 0; maxX = w - 1; maxY = h - 1
            }
            val cropW = (maxX - minX + 1).coerceAtLeast(1)
            val cropH = (maxY - minY + 1).coerceAtLeast(1)
            val side = maxOf(cropW, cropH)
            val offX = minX - (side - cropW) / 2
            val offY = minY - (side - cropH) / 2

            val outPixels = IntArray(gridSize * gridSize)
            for (py in 0 until gridSize) {
                val srcY = (offY + ((py + 0.5f) / gridSize) * side).toInt().coerceIn(0, h - 1)
                val srcRow = srcY * w
                val outRow = py * gridSize
                for (px in 0 until gridSize) {
                    val srcX = (offX + ((px + 0.5f) / gridSize) * side).toInt().coerceIn(0, w - 1)
                    val pixel = rawPixels[srcRow + srcX]
                    val alpha = (pixel ushr 24) and 0xFF
                    outPixels[outRow + px] = if (alpha > 95) {
                        val r = (pixel ushr 16) and 0xFF
                        val b = pixel and 0xFF
                        val lum = (r + b) / 2
                        when {
                            py < gridSize / 3 && lum > 175 -> 0xFFE040FB.toInt()
                            lum > 140 -> 0xFFB800FF.toInt()
                            else -> 0xFF7C00D8.toInt()
                        }
                    } else {
                        0x00000000
                    }
                }
            }
            Bitmap.createBitmap(outPixels, gridSize, gridSize, Bitmap.Config.ARGB_8888)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Renders the active Kris Dev collector Pure Electric Neon Blue vinyl pressing with the Blue Otter center,
     * framed cleanly for Android's landscape system media player notification & square lockscreen artwork.
     */
    private fun drawKrisDevVinylNotificationArtwork(
        context: Context,
        canvas: Canvas,
        size: Int,
        vinylStyleName: String
    ) {
        val sz = size.toFloat()
        val cx = sz / 2f
        val cy = sz / 2f
        val discRadius = sz * 0.228f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Deep midnight-sapphire & electric cyber-blue backdrop
        val bgColors = when (vinylStyleName) {
            "MATRIX_EMERALD" -> intArrayOf(Color.parseColor("#020817"), Color.parseColor("#05234D"), Color.parseColor("#031229"))
            "AURORA_BOREALIS" -> intArrayOf(Color.parseColor("#030D24"), Color.parseColor("#072D5C"), Color.parseColor("#041938"))
            "REACTOR_PLASMA" -> intArrayOf(Color.parseColor("#02091E"), Color.parseColor("#072C63"), Color.parseColor("#031533"))
            "TITANIUM_CIRCUIT" -> intArrayOf(Color.parseColor("#060F1E"), Color.parseColor("#112845"), Color.parseColor("#071529"))
            "OCEAN_NEBULA" -> intArrayOf(Color.parseColor("#020819"), Color.parseColor("#06234A"), Color.parseColor("#03122B"))
            "PIXEL_8BIT_OTTER" -> intArrayOf(Color.parseColor("#02091A"), Color.parseColor("#072045"), Color.parseColor("#031229"))
            else -> intArrayOf(Color.parseColor("#020714"), Color.parseColor("#071E42"), Color.parseColor("#031129"))
        }
        paint.shader = LinearGradient(0f, 0f, sz, sz, bgColors, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, sz, sz, paint)
        paint.shader = null

        // Subtle electric cyan & cobalt cyber beams
        val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2.4f }
        for (i in 0..8) {
            val offset = i * (sz / 6f) - sz * 0.25f
            beamPaint.color = if (i % 2 == 0) Color.argb(44, 0, 229, 255) else Color.argb(46, 26, 117, 255)
            canvas.drawLine(offset, 0f, offset + sz * 0.45f, sz, beamPaint)
        }

        // Subtle cyber-HUD corner framing reticles
        val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(115, 0, 212, 255)
            strokeWidth = 3.0f
            strokeCap = Paint.Cap.ROUND
        }
        val inset = sz * 0.06f
        val arm = sz * 0.08f
        canvas.drawLine(inset, inset, inset + arm, inset, hudPaint)
        canvas.drawLine(inset, inset, inset, inset + arm, hudPaint)
        canvas.drawLine(sz - inset - arm, inset, sz - inset, inset, hudPaint)
        canvas.drawLine(sz - inset, inset, sz - inset, inset + arm, hudPaint)
        canvas.drawLine(inset, sz - inset, inset + arm, sz - inset, hudPaint)
        canvas.drawLine(inset, sz - inset - arm, inset, sz - inset, hudPaint)
        canvas.drawLine(sz - inset - arm, sz - inset, sz - inset, sz - inset, hudPaint)
        canvas.drawLine(sz - inset, sz - inset - arm, sz - inset, sz - inset, hudPaint)

        // 2. Ambient Electric Neon Blue radial halo
        val haloColor = when (vinylStyleName) {
            "MATRIX_EMERALD" -> Color.argb(145, 0, 240, 255)
            "REACTOR_PLASMA" -> Color.argb(145, 184, 246, 255)
            else -> Color.argb(145, 0, 212, 255)
        }
        paint.shader = RadialGradient(
            cx, cy, discRadius * 1.56f,
            intArrayOf(haloColor, Color.argb(82, 26, 117, 255), Color.TRANSPARENT),
            floatArrayOf(0.38f, 0.72f, 1.0f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, discRadius * 1.56f, paint)
        paint.shader = null

        // 3. Draw either 8-bit pixel otter vinyl or smooth collector vinyl
        if (vinylStyleName == "PIXEL_8BIT_OTTER") {
            drawKrisPixel8BitVinylForNotification(context, canvas, cx, cy, discRadius)
        } else {
            drawKrisCollectorVinylForNotification(context, canvas, cx, cy, discRadius, vinylStyleName)
        }
    }

    private fun drawKrisCollectorVinylForNotification(
        context: Context,
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        vinylStyle: String
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Disc body
        when (vinylStyle) {
            "MATRIX_EMERALD" -> {
                paint.shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(Color.parseColor("#00295E"), Color.parseColor("#0057B8"), Color.parseColor("#00387A"), Color.parseColor("#021636")),
                    null, Shader.TileMode.CLAMP
                )
            }
            "AURORA_BOREALIS" -> {
                paint.shader = SweepGradient(
                    cx, cy,
                    intArrayOf(
                        Color.parseColor("#062147"),
                        Color.parseColor("#005C99"),
                        Color.parseColor("#003DA6"),
                        Color.parseColor("#0077CC"),
                        Color.parseColor("#062147")
                    ),
                    null
                )
            }
            "REACTOR_PLASMA" -> {
                paint.shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(Color.parseColor("#004FB8"), Color.parseColor("#052254"), Color.parseColor("#003B8C")),
                    null, Shader.TileMode.CLAMP
                )
            }
            "TITANIUM_CIRCUIT" -> {
                paint.shader = SweepGradient(
                    cx, cy,
                    intArrayOf(
                        Color.parseColor("#102033"),
                        Color.parseColor("#28486E"),
                        Color.parseColor("#13263D"),
                        Color.parseColor("#1F3E63"),
                        Color.parseColor("#102033")
                    ),
                    null
                )
            }
            else -> {
                paint.shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(Color.parseColor("#0D2140"), Color.parseColor("#061329"), Color.parseColor("#020816"), Color.parseColor("#0A1D3D")),
                    null, Shader.TileMode.CLAMP
                )
            }
        }
        canvas.drawCircle(cx, cy, radius, paint)
        paint.shader = null

        // Grooves in pure electric neon blue
        val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val minG = radius * 0.48f
        val maxG = radius * 0.93f
        val step = (maxG - minG) / 13f
        for (i in 0..13) {
            val r = minG + i * step
            groovePaint.strokeWidth = if (i == 5 || i == 10) 1.8f else 0.9f
            groovePaint.color = when {
                i == 5 || i == 10 -> Color.argb(165, 0, 0, 0)
                i % 2 == 0 -> Color.argb(58, 0, 229, 255)
                else -> Color.argb(58, 26, 117, 255)
            }
            canvas.drawCircle(cx, cy, r, groovePaint)
        }

        // Outer luminous electric neon blue sweep rim
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.4f
            shader = SweepGradient(
                cx, cy,
                intArrayOf(
                    Color.parseColor("#00F0FF"),
                    Color.parseColor("#00B8FF"),
                    Color.parseColor("#1A75FF"),
                    Color.parseColor("#7CE8FF"),
                    Color.parseColor("#00F0FF")
                ),
                null
            )
        }
        canvas.drawCircle(cx, cy, radius - 2f, rimPaint)

        // Center label + Blue Otter emblem
        val labelRadius = radius * 0.44f
        paint.shader = RadialGradient(
            cx, cy, labelRadius,
            intArrayOf(Color.parseColor("#0A2B57"), Color.parseColor("#04142E"), Color.parseColor("#020816")),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, labelRadius, paint)
        paint.shader = null

        rimPaint.strokeWidth = 3.2f
        canvas.drawCircle(cx, cy, labelRadius, rimPaint)

        val otterDrawable = ContextCompat.getDrawable(context, R.drawable.ic_launcher_otter_blue_art)
        if (otterDrawable != null) {
            val artHalf = (labelRadius * 0.80f).toInt()
            otterDrawable.setBounds(
                (cx - artHalf).toInt(),
                (cy - artHalf).toInt(),
                (cx + artHalf).toInt(),
                (cy + artHalf).toInt()
            )
            otterDrawable.draw(canvas)
        }
    }

    private fun drawKrisPixel8BitVinylForNotification(
        context: Context,
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float
    ) {
        val discSize = radius * 2f
        val grid = 32
        val cell = discSize / grid.toFloat()
        val originX = cx - radius
        val originY = cy - radius
        val mid = (grid - 1) / 2f
        val rectPaint = Paint().apply { isAntiAlias = false }

        for (gy in 0 until grid) {
            for (gx in 0 until grid) {
                val dx = gx - mid
                val dy = gy - mid
                val dist = sqrt(dx * dx + dy * dy)
                if (dist > 15.6f) continue

                rectPaint.color = when {
                    dist > 14.35f -> when ((gx + gy) % 4) {
                        0 -> Color.parseColor("#B8F6FF")
                        1, 2 -> Color.parseColor("#00D4FF")
                        else -> Color.parseColor("#1A75FF")
                    }
                    dist in 6.75f..7.85f -> if ((gx + gy) % 3 == 0) Color.parseColor("#00F0FF") else Color.parseColor("#1A75FF")
                    dist < 6.75f -> if ((gx + gy) % 2 == 0) Color.parseColor("#041733") else Color.parseColor("#020D22")
                    else -> {
                        val isTopLeftSheen = (dx < -2f && dy < -2f && abs(dx - dy) < 2.2f && dist in 9.0f..13.5f)
                        val isBottomRightSheen = (dx > 2f && dy > 2f && abs(dx - dy) < 2.2f && dist in 9.0f..13.5f)
                        val ringBand = dist.toInt()
                        when {
                            isTopLeftSheen -> if (ringBand % 2 == 0) Color.argb(205, 184, 246, 255) else Color.argb(200, 0, 229, 255)
                            isBottomRightSheen -> Color.argb(180, 26, 117, 255)
                            ringBand == 11 -> Color.parseColor("#020816")
                            ringBand % 2 == 0 -> Color.parseColor("#0B244D")
                            else -> Color.parseColor("#041128")
                        }
                    }
                }
                val x = originX + gx * cell
                val y = originY + gy * cell
                canvas.drawRect(x, y, x + cell + 0.5f, y + cell + 0.5f, rectPaint)
            }
        }

        val sprite = createPixelatedBlueOtterBitmap(context, gridSize = 22)
        if (sprite != null) {
            val spriteSide = (discSize * 0.35f).toInt().coerceAtLeast(1)
            val left = (cx - spriteSide / 2f).toInt()
            val top = (cy - spriteSide / 2f).toInt()
            val pixelPaint = Paint().apply {
                isAntiAlias = false
                isFilterBitmap = false
            }
            canvas.drawBitmap(
                sprite,
                Rect(0, 0, sprite.width, sprite.height),
                Rect(left, top, left + spriteSide, top + spriteSide),
                pixelPaint
            )
            sprite.recycle()
        }
    }

    private fun createPixelatedBlueOtterBitmap(context: Context, gridSize: Int = 22): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
            val raw = BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_otter_blue_art, opts) ?: return null
            val w = raw.width
            val h = raw.height
            val rawPixels = IntArray(w * h)
            raw.getPixels(rawPixels, 0, w, 0, 0, w, h)
            raw.recycle()

            var minX = w; var minY = h; var maxX = 0; var maxY = 0
            for (y in 0 until h) {
                val rowOff = y * w
                for (x in 0 until w) {
                    if (((rawPixels[rowOff + x] ushr 24) and 0xFF) > 40) {
                        if (x < minX) minX = x; if (x > maxX) maxX = x
                        if (y < minY) minY = y; if (y > maxY) maxY = y
                    }
                }
            }
            if (maxX <= minX || maxY <= minY) {
                minX = 0; minY = 0; maxX = w - 1; maxY = h - 1
            }
            val cropW = (maxX - minX + 1).coerceAtLeast(1)
            val cropH = (maxY - minY + 1).coerceAtLeast(1)
            val side = maxOf(cropW, cropH)
            val offX = minX - (side - cropW) / 2
            val offY = minY - (side - cropH) / 2

            val outPixels = IntArray(gridSize * gridSize)
            for (py in 0 until gridSize) {
                val srcY = (offY + ((py + 0.5f) / gridSize) * side).toInt().coerceIn(0, h - 1)
                val srcRow = srcY * w
                val outRow = py * gridSize
                for (px in 0 until gridSize) {
                    val srcX = (offX + ((px + 0.5f) / gridSize) * side).toInt().coerceIn(0, w - 1)
                    val pixel = rawPixels[srcRow + srcX]
                    val alpha = (pixel ushr 24) and 0xFF
                    outPixels[outRow + px] = if (alpha > 95) {
                        val r = (pixel ushr 16) and 0xFF
                        val g = (pixel ushr 8) and 0xFF
                        val b = pixel and 0xFF
                        val lum = (r * 3 + g * 5 + b * 2) / 10
                        when {
                            lum > 195 -> 0xFFB8F6FF.toInt()
                            lum > 145 -> 0xFF00E5FF.toInt()
                            lum > 92 -> 0xFF1A75FF.toInt()
                            else -> 0xFF062366.toInt()
                        }
                    } else {
                        0x00000000
                    }
                }
            }
            Bitmap.createBitmap(outPixels, gridSize, gridSize, Bitmap.Config.ARGB_8888)
        } catch (_: Exception) {
            null
        }
    }

    private fun drawTitoDevVinylNotificationArtwork(
        context: Context,
        canvas: Canvas,
        size: Int,
        vinylStyleName: String
    ) {
        val cx = size / 2f
        val cy = size / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Deep pastel-plum starlight backdrop
        paint.shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            intArrayOf(
                Color.parseColor("#140710"),
                Color.parseColor("#2A0E22"),
                Color.parseColor("#180814")
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null

        val accentHex = when (vinylStyleName) {
            "COTTON_NEBULA" -> "#A8E6FF"
            "PEARL_ROSE_GOLD" -> "#FFD8C2"
            "PASTEL_AURORA" -> "#B2F2E8"
            else -> "#FFA6C9"
        }
        val accentColor = Color.parseColor(accentHex)

        // 2. Soft sakura halo behind disc
        paint.shader = RadialGradient(
            cx, cy, size * 0.48f,
            intArrayOf(
                (accentColor and 0x00FFFFFF) or 0x66000000,
                Color.parseColor("#28F48FB1"),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, size * 0.48f, paint)
        paint.shader = null

        // 3. Vinyl disc body
        val discR = size * 0.41f
        val discColors = when (vinylStyleName) {
            "ROSE_QUARTZ" -> intArrayOf(Color.parseColor("#FFD6E8"), Color.parseColor("#F48FB1"), Color.parseColor("#6E2448"))
            "COTTON_NEBULA" -> intArrayOf(Color.parseColor("#FFA6C9"), Color.parseColor("#A8E6FF"), Color.parseColor("#D1B3FF"), Color.parseColor("#FFA6C9"))
            "STRAWBERRY_CREAM" -> intArrayOf(Color.parseColor("#FFF3E6"), Color.parseColor("#FF9EBB"), Color.parseColor("#F06292"), Color.parseColor("#FFF3E6"))
            "PEARL_ROSE_GOLD" -> intArrayOf(Color.parseColor("#FFE4D6"), Color.parseColor("#E89EB8"), Color.parseColor("#FFF5EE"), Color.parseColor("#FFE4D6"))
            "PASTEL_AURORA" -> intArrayOf(Color.parseColor("#FFB6D9"), Color.parseColor("#FFE0B2"), Color.parseColor("#B2F2E8"), Color.parseColor("#FFB6D9"))
            else -> intArrayOf(Color.parseColor("#3E1530"), Color.parseColor("#220A1A"), Color.parseColor("#12050E"))
        }
        paint.shader = if (vinylStyleName == "SAKURA_STARLIGHT" || vinylStyleName == "PIXEL_8BIT_PANDA" || vinylStyleName == "ROSE_QUARTZ") {
            RadialGradient(cx, cy, discR, discColors, null, Shader.TileMode.CLAMP)
        } else {
            SweepGradient(cx, cy, discColors, null)
        }
        canvas.drawCircle(cx, cy, discR, paint)
        paint.shader = null

        // Concentric grooves
        val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = Color.parseColor("#36FFD6E8")
        }
        for (g in 1..9) {
            canvas.drawCircle(cx, cy, discR * (0.42f + g * 0.055f), groovePaint)
        }

        // Luminous pastel outer rim
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = accentColor
        }
        canvas.drawCircle(cx, cy, discR, rimPaint)

        // 4. Center circular pastel pink Red Panda artwork
        val labelR = discR * 0.48f
        val bgCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#140710") }
        canvas.drawCircle(cx, cy, labelR, bgCirclePaint)

        val fgDrawable = ContextCompat.getDrawable(context, R.drawable.ic_launcher_titox_pink_art)
        if (fgDrawable != null) {
            val pad = (labelR * 0.88f).toInt()
            fgDrawable.setBounds((cx - pad).toInt(), (cy - pad).toInt(), (cx + pad).toInt(), (cy + pad).toInt())
            fgDrawable.draw(canvas)
        }

        val labelRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = Color.parseColor("#FFD6E8")
        }
        canvas.drawCircle(cx, cy, labelR, labelRimPaint)

        // 4 sparkling stars in corners
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CCFFE5B4") }
        val corners = arrayOf(
            Pair(size * 0.13f, size * 0.14f),
            Pair(size * 0.87f, size * 0.14f),
            Pair(size * 0.13f, size * 0.86f),
            Pair(size * 0.87f, size * 0.86f)
        )
        for ((sx, sy) in corners) {
            canvas.drawCircle(sx, sy, 6f, starPaint)
            canvas.drawLine(sx - 13f, sy, sx + 13f, sy, starPaint.apply { strokeWidth = 2.6f })
            canvas.drawLine(sx, sy - 13f, sx, sy + 13f, starPaint)
        }
    }

    private fun drawJoelDevVinylNotificationArtwork(
        context: Context,
        canvas: Canvas,
        size: Int,
        vinylStyleName: String
    ) {
        val cx = size / 2f
        val cy = size / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Deep garnet / pomegranate backdrop
        paint.shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            intArrayOf(
                Color.parseColor("#140508"),
                Color.parseColor("#330A15"),
                Color.parseColor("#1A060B")
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null

        val accentHex = when (vinylStyleName) {
            "POMEGRANATE_GOLD" -> "#FFD180"
            "MILK_AND_SPOTS" -> "#FFF3E8"
            "ROSE_GARNET_AURORA" -> "#FF8FA3"
            else -> "#E5395B"
        }
        val accentColor = Color.parseColor(accentHex)

        // 2. Luminous garnet halo behind disc
        paint.shader = RadialGradient(
            cx, cy, size * 0.48f,
            intArrayOf(
                (accentColor and 0x00FFFFFF) or 0x6E000000,
                Color.parseColor("#30B8173D"),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, size * 0.48f, paint)
        paint.shader = null

        // 3. Garnet vinyl disc body
        val discR = size * 0.41f
        val discColors = when (vinylStyleName) {
            "RUBY_CRYSTAL" -> intArrayOf(Color.parseColor("#FF8FA3"), Color.parseColor("#E5395B"), Color.parseColor("#5C0A1E"))
            "MILK_AND_SPOTS" -> intArrayOf(Color.parseColor("#FFF8F2"), Color.parseColor("#FF9EB0"), Color.parseColor("#5E0D22"), Color.parseColor("#FFF8F2"))
            "WINE_VELVET" -> intArrayOf(Color.parseColor("#6B0F28"), Color.parseColor("#3B0816"), Color.parseColor("#1A050A"))
            "POMEGRANATE_GOLD" -> intArrayOf(Color.parseColor("#FFE0B2"), Color.parseColor("#D81B48"), Color.parseColor("#FFD180"), Color.parseColor("#FFE0B2"))
            "ROSE_GARNET_AURORA" -> intArrayOf(Color.parseColor("#FF8FA3"), Color.parseColor("#E5395B"), Color.parseColor("#FFD180"), Color.parseColor("#FF8FA3"))
            else -> intArrayOf(Color.parseColor("#4D0C1E"), Color.parseColor("#280610"), Color.parseColor("#140508"))
        }
        paint.shader = if (vinylStyleName == "GARNET_PASTURE" || vinylStyleName == "PIXEL_8BIT_COW" || vinylStyleName == "RUBY_CRYSTAL" || vinylStyleName == "WINE_VELVET") {
            RadialGradient(cx, cy, discR, discColors, null, Shader.TileMode.CLAMP)
        } else {
            SweepGradient(cx, cy, discColors, null)
        }
        canvas.drawCircle(cx, cy, discR, paint)
        paint.shader = null

        // Concentric grooves
        val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = Color.parseColor("#38FF8FA3")
        }
        for (g in 1..9) {
            canvas.drawCircle(cx, cy, discR * (0.42f + g * 0.055f), groovePaint)
        }

        // Luminous garnet outer rim
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = accentColor
        }
        canvas.drawCircle(cx, cy, discR, rimPaint)

        // 4. Center circular Garnet Cow artwork
        val labelR = discR * 0.48f
        val bgCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#140508") }
        canvas.drawCircle(cx, cy, labelR, bgCirclePaint)

        val fgDrawable = ContextCompat.getDrawable(context, R.drawable.ic_launcher_joel_art)
        if (fgDrawable != null) {
            val pad = (labelR * 0.88f).toInt()
            fgDrawable.setBounds((cx - pad).toInt(), (cy - pad).toInt(), (cx + pad).toInt(), (cy + pad).toInt())
            fgDrawable.draw(canvas)
        }

        val labelRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = Color.parseColor("#FF8FA3")
        }
        canvas.drawCircle(cx, cy, labelR, labelRimPaint)

        // 4 subtle pomegranate corner pearls
        val pearlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CCFF8FA3") }
        val corners = arrayOf(
            Pair(size * 0.13f, size * 0.14f),
            Pair(size * 0.87f, size * 0.14f),
            Pair(size * 0.13f, size * 0.86f),
            Pair(size * 0.87f, size * 0.86f)
        )
        for ((sx, sy) in corners) {
            canvas.drawCircle(sx, sy, 7f, pearlPaint)
            canvas.drawCircle(sx, sy, 3.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF8F2") })
        }
    }
}
