package com.example.rio_player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.sin
import kotlin.random.Random

private class SnowflakeParticle(
    var xRatio: Float,
    var yRatio: Float,
    var radiusPx: Float,
    var speedY: Float,
    var alpha: Float,
    var swayAmplitude: Float,
    var swayFrequency: Float,
    var phase: Float,
    var isStarFlake: Boolean
)

// Precomputed unit vectors for 6-arm star snowflakes (0°, 60°, 120°) — zero trig calls per frame!
private val STAR_COS = floatArrayOf(1.0f, 0.5f, -0.5f)
private val STAR_SIN = floatArrayOf(0.0f, 0.8660254f, 0.8660254f)
private val STAR_GLOW_COLOR = Color(0xFFE0F7FA)
private val DOT_GLOW_COLOR = Color(0xFFB2EBF2)

/**
 * Ultra-lightweight falling snow overlay:
 * - Zero Compose recompositions per frame (draw-phase invalidation only via IntState read in Canvas)
 * - Uses adaptive ~30fps (or ~20fps under thermal pressure) sleep + VSYNC sync instead of 120Hz wakeups
 * - Automatically pauses when backgrounded, occluded by another screen, or optimization disables backgrounds
 */
@Composable
fun SnowfallOverlay(
    modifier: Modifier = Modifier,
    particleCount: Int = 34
) {
    val perfState = LocalPerformanceOptimization.current
    val isScreenActive = LocalScreenAnimationsActive.current
    val canAnimate = perfState.canAnimateBackgrounds && isScreenActive
    if (!canAnimate) return

    val density = LocalDensity.current
    val stepMs = perfState.preferredAnimationStepMs

    val particles = remember(particleCount, density) {
        with(density) {
            List(particleCount) {
                SnowflakeParticle(
                    xRatio = Random.nextFloat(),
                    yRatio = Random.nextFloat(),
                    radiusPx = (Random.nextFloat() * 2.4f + 1.6f).dp.toPx(),
                    speedY = Random.nextFloat() * 0.06f + 0.035f,
                    alpha = Random.nextFloat() * 0.45f + 0.35f,
                    swayAmplitude = Random.nextFloat() * 0.018f + 0.006f,
                    swayFrequency = Random.nextFloat() * 2.2f + 0.9f,
                    phase = Random.nextFloat() * 6.28318f,
                    isStarFlake = Random.nextFloat() > 0.60f
                )
            }
        }
    }

    val frameTickState = remember { mutableIntStateOf(0) }

    LaunchedEffect(canAnimate, stepMs, particles) {
        var lastNanos = withFrameNanos { it }
        while (isActive) {
            delay(stepMs)
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.06f)
            lastNanos = nowNanos

            for (i in particles.indices) {
                val p = particles[i]
                p.yRatio += p.speedY * dt
                p.xRatio += sin(p.yRatio * p.swayFrequency * 3.14159f + p.phase) * p.swayAmplitude * dt
                if (p.yRatio > 1.05f) {
                    p.yRatio = -0.05f
                    p.xRatio = Random.nextFloat()
                    p.speedY = Random.nextFloat() * 0.06f + 0.035f
                    p.alpha = Random.nextFloat() * 0.45f + 0.35f
                }
            }
            frameTickState.intValue++
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Read state ONLY inside draw phase -> zero Compose recompositions!
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTickState.intValue

        val width = size.width
        val height = size.height

        for (i in particles.indices) {
            val p = particles[i]
            val r = p.radiusPx
            val cx = (p.xRatio * width).coerceIn(-10f, width + 10f)
            val cy = p.yRatio * height
            val flakeColor = Color.White.copy(alpha = p.alpha)

            if (p.isStarFlake) {
                val armLength = r * 1.3f
                val center = Offset(cx, cy)

                drawCircle(
                    color = STAR_GLOW_COLOR.copy(alpha = p.alpha * 0.25f),
                    radius = armLength * 1.1f,
                    center = center
                )

                for (a in 0 until 3) {
                    val dx = armLength * STAR_COS[a]
                    val dy = armLength * STAR_SIN[a]
                    drawLine(
                        color = flakeColor,
                        start = Offset(cx - dx, cy - dy),
                        end = Offset(cx + dx, cy + dy),
                        strokeWidth = 1.2f
                    )
                }
            } else {
                val center = Offset(cx, cy)
                drawCircle(
                    color = DOT_GLOW_COLOR.copy(alpha = p.alpha * 0.25f),
                    radius = r * 1.3f,
                    center = center
                )
                drawCircle(
                    color = flakeColor,
                    radius = r,
                    center = center
                )
            }
        }
    }
}
