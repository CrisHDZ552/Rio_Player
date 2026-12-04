package com.example.rio_player.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.rio_player.player.AudioVisualizerSnapshot
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val MICH_STAGE_STAR5_COS = FloatArray(10) { i -> cos((-90.0 + i * 36.0) * PI / 180.0).toFloat() }
private val MICH_STAGE_STAR5_SIN = FloatArray(10) { i -> sin((-90.0 + i * 36.0) * PI / 180.0).toFloat() }
private val MICH_GOLD_SPARKLE_X = floatArrayOf(0.14f, 0.86f, 0.11f, 0.89f, 0.17f, 0.84f, 0.32f, 0.70f, 0.28f, 0.72f)
private val MICH_GOLD_SPARKLE_Y = floatArrayOf(0.22f, 0.20f, 0.54f, 0.50f, 0.80f, 0.82f, 0.14f, 0.15f, 0.88f, 0.88f)
private val MICH_GOLD_SPARKLE_OFF = floatArrayOf(0.00f, 0.17f, 0.34f, 0.51f, 0.68f, 0.85f, 0.25f, 0.60f, 0.42f, 0.77f)
private val MICH_ORB_BASE_X = floatArrayOf(0.10f, 0.20f, 0.82f, 0.90f, 0.14f, 0.86f, 0.28f, 0.72f, 0.08f, 0.92f, 0.36f, 0.64f, 0.18f, 0.78f)
private val MICH_ORB_PHASE = floatArrayOf(0.00f, 0.22f, 0.12f, 0.45f, 0.56f, 0.78f, 0.72f, 0.34f, 0.84f, 0.66f, 0.18f, 0.88f, 0.40f, 0.58f)
private val MICH_ORB_SCALE = floatArrayOf(1.0f, 0.7f, 1.1f, 0.8f, 0.9f, 0.65f, 0.75f, 0.95f, 0.6f, 0.85f, 0.65f, 0.8f, 0.7f, 0.75f)
private val MICH_PARTY_SPACE_COLORS = arrayOf(
    Color(0xFF29B6F6),
    Color(0xFFE040FB),
    Color(0xFFFF4081),
    Color(0xFFFFD54F)
)
private val MICH_STAR_TRACK_X = floatArrayOf(0.11f, 0.22f, 0.78f, 0.89f, 0.16f, 0.84f)
private val MICH_STAR_TRACK_OFF = floatArrayOf(0.05f, 0.45f, 0.22f, 0.62f, 0.78f, 0.88f)

/**
 * Bespoke per-vinyl stage animation rendered behind the spinning vinyl inside the exclusive Mich Dev player card.
 * - Zero Compose recompositions per frame (all infiniteTransition values read ONLY inside Canvas draw lambda)
 * - Stops completely when paused, backgrounded, occluded, or when animations are disabled
 * - Zero per-frame Path or loop-Shader allocations
 */
@Composable
fun MichDevVinylStageAnimation(
    vinylStyle: MichDevVinylStyle,
    isPlaying: Boolean,
    visualizerSnapshot: AudioVisualizerSnapshot = AudioVisualizerSnapshot.SILENT,
    visualizerSnapshotProvider: (() -> AudioVisualizerSnapshot)? = null,
    modifier: Modifier = Modifier
) {
    val canAnimate = LocalPerformanceOptimization.current.canAnimateVinyl &&
        LocalScreenAnimationsActive.current &&
        isPlaying
    if (!canAnimate) return

    val intensityState = animateFloatAsState(
        targetValue = 1.0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "MichDevStageIntensity"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "MichDevStageAnim")
    val phaseFastState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "StagePhaseFast"
    )
    val phaseMediumState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "StagePhaseMedium"
    )
    val slowAngleState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "StageSlowAngle"
    )
    val reusablePath = remember { Path() }

    Canvas(modifier = modifier) {
        val snap = visualizerSnapshotProvider?.invoke() ?: visualizerSnapshot
        val drumBeat = snap.drumBeat.coerceIn(0f, 1f)
        val bands = snap.bands
        val phaseFast = phaseFastState.value
        val phaseMedium = phaseMediumState.value
        val slowAngle = slowAngleState.value
        val intensity = intensityState.value

        when (vinylStyle) {
            MichDevVinylStyle.PARTY_STAR_BOARD -> drawPartyStarBoardStage(reusablePath, slowAngle, phaseFast, phaseMedium, drumBeat, bands, intensity)
            MichDevVinylStyle.OBSIDIAN_NEON -> drawObsidianNeonStage(phaseFast, drumBeat, bands, intensity)
            MichDevVinylStyle.SYNTHWAVE_PURPLE -> drawSynthwavePurpleStage(phaseFast, drumBeat, intensity)
            MichDevVinylStyle.GOLD_PLATINUM -> drawGoldPlatinumStage(reusablePath, slowAngle, phaseMedium, drumBeat, intensity)
            MichDevVinylStyle.HOLOGRAPHIC_PRISM -> drawHolographicPrismStage(reusablePath, slowAngle, phaseMedium, drumBeat, intensity)
            MichDevVinylStyle.GALAXY_SPLATTER -> drawGalaxySplatterStage(phaseFast, phaseMedium, drumBeat, intensity)
            MichDevVinylStyle.FROSTED_WHITE -> drawFrostedWhiteStage(phaseMedium, drumBeat, intensity)
            MichDevVinylStyle.PIXEL_8BIT -> drawPixel8BitStage(phaseMedium, drumBeat, bands, intensity)
        }
    }
}

/**
 * 1. Clásico Obsidiana: Expanding neon-purple sonar ripples + radial real-FFT audio bars around the disc.
 */
private fun DrawScope.drawObsidianNeonStage(
    phaseFast: Float,
    drumBeat: Float,
    bands: FloatArray,
    intensity: Float
) {
    val c = center
    val minDim = size.minDimension
    val baseRadius = minDim * 0.30f
    val maxRadius = minDim * 0.56f

    // 3 staggered neon sonar shockwave rings (brighten on drum beats)
    for (i in 0 until 3) {
        val p = (phaseFast + i / 3f) % 1f
        val r = baseRadius + (maxRadius - baseRadius) * p
        val alpha = (1f - p) * (1f - p) * (0.26f + 0.34f * drumBeat) * intensity
        val col = if (i % 2 == 0) Color(0xFFE040FB) else Color(0xFF7C4DFF)
        drawCircle(
            color = col.copy(alpha = alpha),
            radius = r,
            center = c,
            style = Stroke(width = ((1.8f + 1.4f * drumBeat) * (1f - p * 0.5f)).coerceAtLeast(0.8f) * density)
        )
    }

    // 36 radial neon equalizer bars driven strictly by real FFT spectrum bands (quiet in silence)
    val barCount = 36
    val innerBarR = minDim * 0.335f
    val maxBarLen = minDim * 0.080f
    val bandCount = bands.size.coerceAtLeast(1)
    for (i in 0 until barCount) {
        val theta = (i.toDouble() / barCount) * 2.0 * PI
        val mirroredHalf = if (i < barCount / 2) i else (barCount - 1 - i)
        val bandIdx = ((mirroredHalf * bandCount) / (barCount / 2)).coerceIn(0, bandCount - 1)
        val amp = bands.getOrElse(bandIdx) { 0f }.coerceIn(0f, 1f)
        val len = if (amp > 0.015f) maxBarLen * (0.12f + 0.88f * amp) else 2.0f * density
        val cosT = cos(theta).toFloat()
        val sinT = sin(theta).toFloat()
        val start = Offset(c.x + cosT * innerBarR, c.y + sinT * innerBarR)
        val end = Offset(c.x + cosT * (innerBarR + len), c.y + sinT * (innerBarR + len))
        val col = if (i % 2 == 0) Color(0xFFD500F9) else Color(0xFF7C4DFF)
        val alpha = if (amp > 0.015f) (0.32f + 0.56f * amp) else 0.14f * intensity
        drawLine(
            color = col.copy(alpha = alpha),
            start = start,
            end = end,
            strokeWidth = 2.1f * density,
            cap = StrokeCap.Round
        )
    }

    // Deep violet core glow pulsing with real drum beat
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFD500F9).copy(alpha = (0.07f + 0.18f * drumBeat) * intensity),
                Color.Transparent
            ),
            center = c,
            radius = minDim * (0.46f + 0.06f * drumBeat)
        ),
        radius = minDim * (0.46f + 0.06f * drumBeat),
        center = c
    )
}

/**
 * 2. Púrpura Translúcido: 80s Outrun scrolling perspective synthwave laser grid + glowing horizon.
 */
private fun DrawScope.drawSynthwavePurpleStage(
    phaseFast: Float,
    pulse: Float,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.56f

    // Upper ultraviolet synthwave horizon aura
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF310062).copy(alpha = 0.25f * intensity),
                Color(0xFFE040FB).copy(alpha = (0.18f + 0.10f * pulse) * intensity),
                Color(0xFF14002B).copy(alpha = 0.35f)
            )
        )
    )

    // Glowing laser horizon line
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFFE040FB).copy(alpha = (0.55f + 0.25f * pulse) * intensity),
                Color(0xFFEA80FC).copy(alpha = (0.70f + 0.20f * pulse) * intensity),
                Color(0xFFE040FB).copy(alpha = (0.55f + 0.25f * pulse) * intensity),
                Color.Transparent
            )
        ),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = 1.8f * density
    )

    // Converging perspective rays from vanishing point
    val vanishX = w * 0.5f
    val rayCount = 10
    for (i in -rayCount / 2..rayCount / 2) {
        val norm = i.toFloat() / (rayCount / 2f)
        val bottomX = vanishX + norm * w * 1.18f
        val topX = vanishX + norm * w * 0.18f
        drawLine(
            color = Color(0xFFD500F9).copy(alpha = 0.26f * intensity),
            start = Offset(topX, horizonY),
            end = Offset(bottomX, h),
            strokeWidth = 1.1f * density
        )
    }

    // Scrolling horizontal depth lines (exponential perspective spacing)
    val rowCount = 7
    for (i in 0 until rowCount) {
        val linear = (i.toFloat() + phaseFast) / rowCount.toFloat()
        val depth = linear * linear // accelerates towards viewer
        val y = horizonY + (h - horizonY) * depth
        val alpha = (0.14f + 0.42f * depth) * intensity
        drawLine(
            color = Color(0xFFEA80FC).copy(alpha = alpha),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = (0.9f + 1.1f * depth) * density
        )
    }

    // Floating laser scan pulse sweeping subtly in upper half
    val scanY = horizonY * (1f - ((phaseFast * 0.75f + 0.15f) % 1f))
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF7C4DFF).copy(alpha = 0.24f * intensity),
                Color.Transparent
            )
        ),
        start = Offset(0f, scanY),
        end = Offset(w, scanY),
        strokeWidth = 3f * density
    )
}

/**
 * 3. Disco de Oro: Slowly rotating 24K golden sunburst rays + twinkling 4-point gold diamond sparkles.
 */
private fun DrawScope.drawGoldPlatinumStage(
    reusablePath: Path,
    slowAngle: Float,
    phaseMedium: Float,
    pulse: Float,
    intensity: Float
) {
    val c = center
    val minDim = size.minDimension

    // Soft warm champagne backdrop glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFD54F).copy(alpha = (0.20f + 0.08f * pulse) * intensity),
                Color(0xFFFFAB00).copy(alpha = 0.08f * intensity),
                Color.Transparent
            ),
            center = c,
            radius = minDim * 0.56f
        ),
        radius = minDim * 0.56f,
        center = c
    )

    // 12 rotating luxury golden light beams (solid translucent beams — eliminates 12 Shader allocations/frame!)
    rotate(degrees = slowAngle, pivot = c) {
        val beamCount = 12
        val beamLen = minDim * 0.54f
        val beamAlpha = (0.14f + 0.06f * pulse) * intensity
        for (i in 0 until beamCount) {
            val angleDeg = i * (360f / beamCount)
            val rad = Math.toRadians(angleDeg.toDouble())
            val end = Offset(
                c.x + (cos(rad) * beamLen).toFloat(),
                c.y + (sin(rad) * beamLen).toFloat()
            )
            val col = if (i % 2 == 0) Color(0xFFFFE082) else Color(0xFFFFB300)
            drawLine(
                color = col.copy(alpha = beamAlpha),
                start = c,
                end = end,
                strokeWidth = (if (i % 2 == 0) 5.5f else 3.0f) * density,
                cap = StrokeCap.Round
            )
        }
    }

    // 10 twinkling 4-point 24K gold diamond sparkles around the record (reusing single Path)
    for (idx in MICH_GOLD_SPARKLE_X.indices) {
        val wave = sin(((phaseMedium + MICH_GOLD_SPARKLE_OFF[idx]) % 1f) * 2.0 * PI).toFloat()
        val twinkle = (wave + 1f) * 0.5f
        val alpha = (0.15f + 0.85f * twinkle * twinkle) * intensity
        val r = (if (idx % 2 == 0) 6.5f else 4.5f) * density * (0.65f + 0.55f * twinkle)
        val pos = Offset(size.width * MICH_GOLD_SPARKLE_X[idx], size.height * MICH_GOLD_SPARKLE_Y[idx])
        val col = if (idx % 3 == 0) Color(0xFFFFF8E1) else Color(0xFFFFD54F)
        drawDiamondSparkle(reusablePath, pos, r, col.copy(alpha = alpha))
    }
}

/**
 * 4. Holográfico Prisma: Rotating iridescent spectrum aura + counter-rotating prism rings + floating shards.
 */
private fun DrawScope.drawHolographicPrismStage(
    reusablePath: Path,
    slowAngle: Float,
    phaseMedium: Float,
    pulse: Float,
    intensity: Float
) {
    val c = center
    val minDim = size.minDimension

    // Rotating full-spectrum holographic backdrop
    rotate(degrees = slowAngle, pivot = c) {
        drawCircle(
            brush = Brush.sweepGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFF00E5FF).copy(alpha = 0.16f * intensity),
                    0.22f to Color(0xFFE040FB).copy(alpha = 0.18f * intensity),
                    0.46f to Color(0xFFFF4081).copy(alpha = 0.15f * intensity),
                    0.70f to Color(0xFF7C4DFF).copy(alpha = 0.18f * intensity),
                    0.88f to Color(0xFF18FFFF).copy(alpha = 0.16f * intensity),
                    1.00f to Color(0xFF00E5FF).copy(alpha = 0.16f * intensity)
                ),
                center = c
            ),
            radius = minDim * 0.54f,
            center = c
        )
    }

    // Outer counter-rotating holographic refraction ring
    val outerR = minDim * (0.415f + 0.015f * pulse)
    rotate(degrees = -slowAngle * 1.5f, pivot = c) {
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFF00E5FF).copy(alpha = 0.55f * intensity),
                    Color.Transparent,
                    Color(0xFFE040FB).copy(alpha = 0.55f * intensity),
                    Color.Transparent,
                    Color(0xFFFF4081).copy(alpha = 0.50f * intensity),
                    Color.Transparent
                ),
                center = c
            ),
            radius = outerR,
            center = c,
            style = Stroke(width = 2.0f * density)
        )
    }

    // 6 orbiting iridescent diamond prism shards
    val shardColors = listOf(
        Color(0xFF00E5FF),
        Color(0xFFE040FB),
        Color(0xFFFF4081),
        Color(0xFF7C4DFF),
        Color(0xFF18FFFF),
        Color(0xFFEA80FC)
    )
    val baseOrbitR = minDim * 0.44f
    for (i in 0 until 6) {
        val angle = (phaseMedium * 2.0 * PI) + (i * PI / 3.0)
        val wobble = sin(angle * 2.0).toFloat() * (minDim * 0.025f)
        val r = baseOrbitR + wobble
        val pos = Offset(
            c.x + (cos(angle) * r).toFloat(),
            c.y + (sin(angle) * r).toFloat()
        )
        drawDiamondSparkle(
            reusablePath = reusablePath,
            center = pos,
            radius = (4.8f + (i % 2) * 1.8f) * density,
            color = shardColors[i].copy(alpha = (0.55f + 0.35f * pulse) * intensity)
        )
    }
}

/**
 * 5. Galaxia Splatter: Deep-space twinkling starfield, twin glowing orbital comets & diagonal shooting stars.
 */
private fun DrawScope.drawGalaxySplatterStage(
    phaseFast: Float,
    phaseMedium: Float,
    pulse: Float,
    intensity: Float
) {
    val c = center
    val w = size.width
    val h = size.height
    val minDim = size.minDimension

    // Subtle cosmic nebula clouds
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFF2E97).copy(alpha = 0.14f * intensity), Color.Transparent),
            center = Offset(w * 0.22f, h * 0.24f),
            radius = minDim * 0.42f
        ),
        radius = minDim * 0.42f,
        center = Offset(w * 0.22f, h * 0.24f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF00D4FF).copy(alpha = 0.14f * intensity), Color.Transparent),
            center = Offset(w * 0.80f, h * 0.76f),
            radius = minDim * 0.42f
        ),
        radius = minDim * 0.42f,
        center = Offset(w * 0.80f, h * 0.76f)
    )

    // 18 twinkling deep-space stars
    val stars = listOf(
        Triple(0.08f, 0.16f, 0.05f), Triple(0.22f, 0.11f, 0.30f), Triple(0.76f, 0.13f, 0.55f),
        Triple(0.92f, 0.19f, 0.80f), Triple(0.09f, 0.38f, 0.20f), Triple(0.91f, 0.36f, 0.45f),
        Triple(0.07f, 0.64f, 0.70f), Triple(0.93f, 0.62f, 0.12f), Triple(0.14f, 0.84f, 0.38f),
        Triple(0.28f, 0.90f, 0.64f), Triple(0.72f, 0.89f, 0.88f), Triple(0.88f, 0.84f, 0.25f),
        Triple(0.18f, 0.28f, 0.50f), Triple(0.83f, 0.26f, 0.74f), Triple(0.16f, 0.72f, 0.92f),
        Triple(0.84f, 0.74f, 0.18f), Triple(0.46f, 0.10f, 0.62f), Triple(0.56f, 0.92f, 0.40f)
    )
    val starPalette = listOf(Color.White, Color(0xFF00E5FF), Color(0xFFFF4081), Color(0xFFB388FF))
    stars.forEachIndexed { idx, (fx, fy, offset) ->
        val tw = ((sin(((phaseMedium + offset) % 1f) * 2.0 * PI).toFloat() + 1f) * 0.5f)
        val col = starPalette[idx % starPalette.size]
        drawCircle(
            color = col.copy(alpha = (0.20f + 0.75f * tw) * intensity),
            radius = (1.3f + (idx % 3) * 0.65f) * density,
            center = Offset(w * fx, h * fy)
        )
    }

    // Twin tilted orbital comet trails circling the vinyl
    val rx = minDim * 0.46f
    val ry = minDim * 0.22f
    drawOrbitComet(
        center = c,
        rx = rx,
        ry = ry,
        tiltDeg = -28f,
        phase = phaseMedium,
        cometColor = Color(0xFFFF2E97),
        intensity = intensity
    )
    drawOrbitComet(
        center = c,
        rx = rx * 0.96f,
        ry = ry * 1.05f,
        tiltDeg = 32f,
        phase = (phaseMedium + 0.5f) % 1f,
        cometColor = Color(0xFF00E5FF),
        intensity = intensity
    )

    // Periodic diagonal shooting star streaking cleanly across the upper sky
    if (phaseFast < 0.42f) {
        val t = phaseFast / 0.42f
        val startX = w * (0.10f + 0.72f * t)
        val startY = h * (0.12f + 0.24f * t)
        val tailLen = minDim * 0.16f
        val tailX = startX - tailLen * 0.92f
        val tailY = startY - tailLen * 0.34f
        val fade = sin(t * PI).toFloat() * intensity
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.9f * fade), Color(0xFF00E5FF).copy(alpha = 0.45f * fade), Color.Transparent),
                start = Offset(startX, startY),
                end = Offset(tailX, tailY)
            ),
            start = Offset(startX, startY),
            end = Offset(tailX, tailY),
            strokeWidth = 2.0f * density,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.95f * fade),
            radius = 2.3f * density,
            center = Offset(startX, startY)
        )
    }
}

private fun DrawScope.drawOrbitComet(
    center: Offset,
    rx: Float,
    ry: Float,
    tiltDeg: Float,
    phase: Float,
    cometColor: Color,
    intensity: Float
) {
    rotate(degrees = tiltDeg, pivot = center) {
        // Subtle dotted orbital path ring
        drawOval(
            color = cometColor.copy(alpha = 0.14f * intensity),
            topLeft = Offset(center.x - rx, center.y - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 1.0f * density)
        )
        // Fading glowing tail made of 10 smooth stepping dots
        val headAngle = phase * 2.0 * PI
        for (step in 9 downTo 0) {
            val frac = 1f - (step / 10f)
            val ang = headAngle - step * 0.085
            val px = center.x + (cos(ang) * rx).toFloat()
            val py = center.y + (sin(ang) * ry).toFloat()
            drawCircle(
                color = cometColor.copy(alpha = frac * frac * 0.85f * intensity),
                radius = (1.2f + 2.4f * frac) * density,
                center = Offset(px, py)
            )
        }
        // Bright white comet head
        val hx = center.x + (cos(headAngle) * rx).toFloat()
        val hy = center.y + (sin(headAngle) * ry).toFloat()
        drawCircle(
            color = Color.White.copy(alpha = 0.92f * intensity),
            radius = 2.0f * density,
            center = Offset(hx, hy)
        )
    }
}

/**
 * 6. Blanco Perla: Dreamy rising pearl & lilac bokeh orbs + gentle moonlight halo rings.
 */
private fun DrawScope.drawFrostedWhiteStage(
    phaseMedium: Float,
    pulse: Float,
    intensity: Float
) {
    val c = center
    val w = size.width
    val h = size.height
    val minDim = size.minDimension

    // Soft breathing crystalline moonlight aura rings
    drawCircle(
        color = Color(0xFFF3E5F5).copy(alpha = (0.14f + 0.14f * pulse) * intensity),
        radius = minDim * (0.37f + 0.025f * pulse),
        center = c,
        style = Stroke(width = 1.6f * density)
    )
    drawCircle(
        color = Color(0xFFE1BEE7).copy(alpha = (0.10f + 0.10f * (1f - pulse)) * intensity),
        radius = minDim * (0.43f + 0.02f * (1f - pulse)),
        center = c,
        style = Stroke(width = 1.2f * density)
    )

    // 14 floating luminous pearl bokeh orbs drifting gracefully upward (concentric soft circles — zero loop Shaders!)
    for (idx in MICH_ORB_BASE_X.indices) {
        val progress = (phaseMedium + MICH_ORB_PHASE[idx]) % 1f
        val y = h * (1.06f - progress * 1.12f)
        val sway = sin((progress * 2.0 * PI) + idx).toFloat() * (w * 0.03f)
        val x = w * MICH_ORB_BASE_X[idx] + sway
        val edgeFade = sin(progress * PI).toFloat().coerceIn(0f, 1f)
        val orbRadius = (5.5f * MICH_ORB_SCALE[idx]) * density
        val tint = if (idx % 2 == 0) Color(0xFFF6F2FC) else Color(0xFFE1BEE7)
        val pos = Offset(x, y)
        drawCircle(
            color = Color(0xFFD500F9).copy(alpha = 0.14f * edgeFade * intensity),
            radius = orbRadius * 1.65f,
            center = pos
        )
        drawCircle(
            color = tint.copy(alpha = 0.50f * edgeFade * intensity),
            radius = orbRadius * 0.85f,
            center = pos
        )
    }
}

private fun DrawScope.drawDiamondSparkle(
    reusablePath: Path,
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.24f
    reusablePath.rewind()
    reusablePath.moveTo(center.x, center.y - radius)
    reusablePath.lineTo(center.x + inner, center.y - inner)
    reusablePath.lineTo(center.x + radius, center.y)
    reusablePath.lineTo(center.x + inner, center.y + inner)
    reusablePath.lineTo(center.x, center.y + radius)
    reusablePath.lineTo(center.x - inner, center.y + inner)
    reusablePath.lineTo(center.x - radius, center.y)
    reusablePath.lineTo(center.x - inner, center.y - inner)
    reusablePath.close()
    drawPath(path = reusablePath, color = color)
}

/**
 * 7. Vinilo 8-Bit Pixel: Retro arcade chiptune pixel equalizer blocks (real FFT), rising 8-bit pixel stars/notes,
 *    CRT scanlines, and drum-beat-reactive pixel corner brackets.
 */
private fun DrawScope.drawPixel8BitStage(
    phaseMedium: Float,
    drumBeat: Float,
    bands: FloatArray,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val px = (size.minDimension / 42f).coerceAtLeast(3f)

    // Subtle 8-bit CRT horizontal scanlines
    var scanY = 0f
    while (scanY < h) {
        drawRect(
            color = Color.Black.copy(alpha = 0.16f),
            topLeft = Offset(0f, scanY),
            size = Size(w, px * 0.42f)
        )
        scanY += px * 1.4f
    }

    // Bottom retro chiptune stacked pixel equalizer columns driven strictly by real FFT bands (0 in silence)
    val cols = 12
    val colPitch = w / cols
    val blockW = colPitch * 0.68f
    val blockH = px * 0.95f
    val blockGap = px * 0.35f
    val maxBlocks = 7
    val bandCount = bands.size.coerceAtLeast(1)

    for (col in 0 until cols) {
        val startBand = (col * bandCount) / cols
        val endBand = (((col + 1) * bandCount) / cols).coerceAtLeast(startBand + 1).coerceAtMost(bandCount)
        var rawLevel = 0f
        for (k in startBand until endBand) {
            if (bands[k] > rawLevel) rawLevel = bands[k]
        }
        val litBlocks = if (rawLevel > 0.02f) {
            (rawLevel * maxBlocks).roundToInt().coerceIn(1, maxBlocks)
        } else {
            0
        }
        val x = col * colPitch + (colPitch - blockW) * 0.5f

        for (b in 0 until litBlocks) {
            val y = h - (b + 1) * (blockH + blockGap) - px * 0.6f
            val blockColor = when {
                b >= 5 -> Color(0xFF00E5FF)
                b >= 3 -> Color(0xFFFF2E97)
                else -> Color(0xFFD500F9)
            }
            drawRect(
                color = blockColor.copy(alpha = (0.28f + 0.12f * (b.toFloat() / maxBlocks)) * intensity),
                topLeft = Offset(x, y),
                size = Size(blockW, blockH)
            )
        }
    }

    // Rising 8-bit pixel plus-stars & tiny pixel music notes snapped to chunky pixel grid
    val sprites = listOf(
        Triple(0.10f, 0.00f, true),
        Triple(0.88f, 0.18f, false),
        Triple(0.16f, 0.42f, false),
        Triple(0.84f, 0.56f, true),
        Triple(0.08f, 0.74f, true),
        Triple(0.92f, 0.86f, false),
        Triple(0.24f, 0.25f, true),
        Triple(0.76f, 0.36f, false)
    )
    val palette = listOf(Color(0xFF00E5FF), Color(0xFFE040FB), Color(0xFFFF2E97), Color(0xFFFFEA00))
    sprites.forEachIndexed { idx, (fx, off, isNote) ->
        val rawProg = (phaseMedium + off) % 1f
        // Quantize vertical travel into crisp retro 8-bit steps
        val steppedProg = (rawProg * 26f).toInt() / 26f
        val gx = ((w * fx) / px).toInt() * px
        val gy = ((h * (0.94f - steppedProg * 0.86f)) / px).toInt() * px
        val edgeAlpha = sin(rawProg * PI).toFloat().coerceIn(0f, 1f) * intensity
        val col = palette[idx % palette.size].copy(alpha = 0.78f * edgeAlpha)

        if (isNote) {
            // Chunky 8-bit eighth-note sprite (4x5 pixels)
            drawRect(col, Offset(gx, gy + px * 2f), Size(px * 2f, px * 2f))
            drawRect(col, Offset(gx + px, gy - px), Size(px, px * 3f))
            drawRect(col, Offset(gx + px * 2f, gy - px), Size(px, px))
        } else {
            // Chunky 8-bit pixel "+" star (3x3 pixels)
            drawRect(col, Offset(gx, gy - px), Size(px, px * 3f))
            drawRect(col, Offset(gx - px, gy), Size(px * 3f, px))
        }
    }

    // Crisp 8-bit neon corner brackets pulsing with real drum beats
    val bracketCol = Color(0xFF00E5FF).copy(alpha = (0.30f + 0.48f * drumBeat) * intensity)
    val m = px * 1.4f
    val arm = px * 2.8f
    // Top-left
    drawRect(bracketCol, Offset(m, m), Size(arm, px * 0.7f))
    drawRect(bracketCol, Offset(m, m), Size(px * 0.7f, arm))
    // Top-right
    drawRect(bracketCol, Offset(w - m - arm, m), Size(arm, px * 0.7f))
    drawRect(bracketCol, Offset(w - m - px * 0.7f, m), Size(px * 0.7f, arm))
    // Bottom-left
    drawRect(bracketCol, Offset(m, h - m - px * 0.7f), Size(arm, px * 0.7f))
    drawRect(bracketCol, Offset(m, h - m - arm), Size(px * 0.7f, arm))
    // Bottom-right
    drawRect(bracketCol, Offset(w - m - arm, h - m - px * 0.7f), Size(arm, px * 0.7f))
    drawRect(bracketCol, Offset(w - m - px * 0.7f, h - m - arm), Size(px * 0.7f, arm))
}

/**
 * 8. Fiesta Estelar (Party Star Board): Rotating ring of glowing board-game party spaces
 * (Blue, Purple, Pink, Gold), orbiting dice blocks with pips, radial FFT purple-gold bars,
 * and rising 5-point golden victory stars pulsing with real drum beats.
 */
private fun DrawScope.drawPartyStarBoardStage(
    reusablePath: Path,
    slowAngle: Float,
    phaseFast: Float,
    phaseMedium: Float,
    drumBeat: Float,
    bands: FloatArray,
    intensity: Float
) {
    val c = center
    val w = size.width
    val h = size.height
    val minDim = size.minDimension

    fun drawStar(pos: Offset, outerR: Float, innerR: Float, col: Color) {
        reusablePath.rewind()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val px = pos.x + MICH_STAGE_STAR5_COS[i] * r
            val py = pos.y + MICH_STAGE_STAR5_SIN[i] * r
            if (i == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
        }
        reusablePath.close()
        drawPath(path = reusablePath, color = col)
    }

    // 1. Rotating Outer Party Board Ring with 16 Glowing Color-Coded Board Spaces
    val ringR = minDim * 0.435f
    drawCircle(
        color = Color(0xFFE040FB).copy(alpha = (0.18f + 0.14f * drumBeat) * intensity),
        radius = ringR,
        center = c,
        style = Stroke(width = 1.6f * density)
    )
    rotate(degrees = slowAngle * 0.75f, pivot = c) {
        for (i in 0 until 16) {
            val rad = (i * 22.5) * PI / 180.0
            val sx = c.x + (cos(rad) * ringR).toFloat()
            val sy = c.y + (sin(rad) * ringR).toFloat()
            val col = MICH_PARTY_SPACE_COLORS[i % MICH_PARTY_SPACE_COLORS.size]
            val isStarTile = (i % 4 == 3)
            val tileR = (if (isStarTile) 6.0f else 4.2f) * density * (1f + drumBeat * 0.18f)
            val tilePos = Offset(sx, sy)
            drawCircle(
                color = col.copy(alpha = (0.28f + 0.34f * drumBeat) * intensity),
                radius = tileR * 1.45f,
                center = tilePos
            )
            drawCircle(
                color = col.copy(alpha = (0.72f + 0.24f * drumBeat) * intensity),
                radius = tileR,
                center = tilePos
            )
            if (isStarTile) {
                drawStar(tilePos, tileR * 0.78f, tileR * 0.36f, Color(0xFFFFF8E1).copy(alpha = 0.92f * intensity))
            }
        }
    }

    // 2. Radial Real-FFT Party Equalizer Bars around the Spinning Vinyl (Purple -> Magenta -> Gold)
    val barCount = 36
    val innerBarR = minDim * 0.335f
    val maxBarLen = minDim * 0.085f
    for (i in 0 until barCount) {
        val theta = (i.toDouble() / barCount) * 2.0 * PI
        val mirroredIdx = if (i < 18) i else (barCount - 1 - i)
        val amp = bands.getOrElse(mirroredIdx) { 0f }.coerceIn(0f, 1f)
        val len = if (amp > 0.015f) maxBarLen * (0.14f + 0.86f * amp) else 2.2f * density
        val cosT = cos(theta).toFloat()
        val sinT = sin(theta).toFloat()
        val col = when {
            amp > 0.68f -> Color(0xFFFFD54F)
            i % 2 == 0 -> Color(0xFFE040FB)
            else -> Color(0xFF7C4DFF)
        }
        val alpha = if (amp > 0.015f) (0.38f + 0.56f * amp) else 0.14f * intensity
        drawLine(
            color = col.copy(alpha = alpha),
            start = Offset(c.x + cosT * innerBarR, c.y + sinT * innerBarR),
            end = Offset(c.x + cosT * (innerBarR + len), c.y + sinT * (innerBarR + len)),
            strokeWidth = 2.0f * density,
            cap = StrokeCap.Round
        )
    }

    // 3. Two Bobbing Neon-Purple & Golden Dice Blocks (zero List/Triple allocations!)
    val sinBob = sin(phaseFast * 2.0 * PI).toFloat()
    val boxSz = 18f * density * (1f + drumBeat * 0.12f)
    val half = boxSz / 2f
    val cr = CornerRadius(boxSz * 0.24f, boxSz * 0.24f)
    val diceStroke = Stroke(width = 1.6f * density)
    val off = boxSz * 0.24f
    val pipR = (boxSz * 0.095f).coerceAtLeast(1.4f)
    for (idx in 0..1) {
        val pos = if (idx == 0) Offset(w * 0.14f, h * (0.27f + 0.025f * sinBob)) else Offset(w * 0.86f, h * (0.71f - 0.025f * sinBob))
        val baseRot = if (idx == 0) -14f else 16f
        val rot = baseRot + sin(phaseFast * 2.0 * PI + idx).toFloat() * 8f
        rotate(degrees = rot, pivot = pos) {
            drawRoundRect(
                color = Color(0xFF280B4D).copy(alpha = 0.72f * intensity),
                topLeft = Offset(pos.x - half, pos.y - half),
                size = Size(boxSz, boxSz),
                cornerRadius = cr
            )
            drawRoundRect(
                color = (if (idx == 0) Color(0xFFFFD54F) else Color(0xFFE040FB)).copy(alpha = (0.58f + 0.35f * drumBeat) * intensity),
                topLeft = Offset(pos.x - half, pos.y - half),
                size = Size(boxSz, boxSz),
                cornerRadius = cr,
                style = diceStroke
            )
            val pipCol = (if (idx == 0) Color(0xFFFFE082) else Color(0xFFFFB3FF)).copy(alpha = 0.88f * intensity)
            drawCircle(pipCol, pipR, Offset(pos.x - off, pos.y - off))
            drawCircle(pipCol, pipR, Offset(pos.x + off, pos.y - off))
            drawCircle(pipCol, pipR, Offset(pos.x - off, pos.y + off))
            drawCircle(pipCol, pipR, Offset(pos.x + off, pos.y + off))
            if (idx == 0) {
                drawCircle(pipCol, pipR, pos)
            } else {
                drawCircle(pipCol, pipR, Offset(pos.x - off, pos.y))
                drawCircle(pipCol, pipR, Offset(pos.x + off, pos.y))
            }
        }
    }

    // 4. Rising Golden 5-Point Victory Stars & Festive Purple-Gold Confetti
    for (idx in MICH_STAR_TRACK_X.indices) {
        val prog = (phaseMedium + MICH_STAR_TRACK_OFF[idx]) % 1f
        val sx = w * MICH_STAR_TRACK_X[idx] + sin(prog * 3.0 * PI + idx).toFloat() * 5f * density
        val sy = h * (0.90f - prog * 0.76f)
        val fade = sin(prog * PI).toFloat().coerceIn(0f, 1f) * intensity
        val starCol = if (idx % 2 == 0) Color(0xFFFFD54F) else Color(0xFFFF80FF)
        val rOuter = (4.8f + 2.2f * drumBeat) * density
        drawStar(Offset(sx, sy), rOuter, rOuter * 0.46f, starCol.copy(alpha = 0.76f * fade))
    }

    // Drum-reactive warm golden-purple party burst glow behind the disc
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFD54F).copy(alpha = (0.06f + 0.18f * drumBeat) * intensity),
                Color(0xFFE040FB).copy(alpha = (0.08f + 0.14f * drumBeat) * intensity),
                Color.Transparent
            ),
            center = c,
            radius = minDim * (0.48f + 0.06f * drumBeat)
        ),
        radius = minDim * (0.48f + 0.06f * drumBeat),
        center = c
    )
}


