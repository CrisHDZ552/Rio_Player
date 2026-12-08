package com.example.rio_player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.rio_player.data.WeatherCondition
import com.example.rio_player.ui.model.PlayerThemeOption
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class WeatherIconPalette(
    val sunColor: Color,
    val moonColor: Color,
    val cloudColor: Color,
    val cloudBackColor: Color,
    val rainColor: Color,
    val snowColor: Color,
    val lightningColor: Color,
    val fogColor: Color
)

private fun weatherPaletteForTheme(theme: PlayerThemeOption): WeatherIconPalette {
    return when (theme) {
        PlayerThemeOption.MICHX_MONOCHROME -> WeatherIconPalette(
            sunColor = Color.White,
            moonColor = Color.White,
            cloudColor = Color.White,
            cloudBackColor = Color.White.copy(alpha = 0.65f),
            rainColor = Color.White,
            snowColor = Color.White,
            lightningColor = Color.White,
            fogColor = Color.White.copy(alpha = 0.85f)
        )
        PlayerThemeOption.GAME_BOY_8BIT -> WeatherIconPalette(
            sunColor = Color(0xFF0F380F),
            moonColor = Color(0xFF0F380F),
            cloudColor = Color(0xFF0F380F),
            cloudBackColor = Color(0xFF306230),
            rainColor = Color(0xFF0F380F),
            snowColor = Color(0xFF0F380F),
            lightningColor = Color(0xFF0F380F),
            fogColor = Color(0xFF306230)
        )
        PlayerThemeOption.DEV_KRIS -> WeatherIconPalette(
            sunColor = Color(0xFF00F0FF),
            moonColor = Color(0xFF7CE8FF),
            cloudColor = Color(0xFFB8F6FF),
            cloudBackColor = Color(0xFF00D4FF).copy(alpha = 0.65f),
            rainColor = Color(0xFF00D4FF),
            snowColor = Color(0xFFEAF7FF),
            lightningColor = Color(0xFF00F0FF),
            fogColor = Color(0xFF7CE8FF)
        )
        PlayerThemeOption.DEV_MICH -> WeatherIconPalette(
            sunColor = Color(0xFFFF80FF),
            moonColor = Color(0xFFE699FF),
            cloudColor = Color(0xFFFFD6FF),
            cloudBackColor = Color(0xFFE040FB).copy(alpha = 0.65f),
            rainColor = Color(0xFFE040FB),
            snowColor = Color(0xFFF9ECFF),
            lightningColor = Color(0xFFFF5CFF),
            fogColor = Color(0xFFE699FF)
        )
        PlayerThemeOption.DEV_TITO -> WeatherIconPalette(
            sunColor = Color(0xFFFFE5B4),
            moonColor = Color(0xFFFFD6E8),
            cloudColor = Color(0xFFFFE4F0),
            cloudBackColor = Color(0xFFFFA6C9).copy(alpha = 0.7f),
            rainColor = Color(0xFFFFA6C9),
            snowColor = Color(0xFFFFF4F8),
            lightningColor = Color(0xFFFFE5B4),
            fogColor = Color(0xFFFFB8D2)
        )
        PlayerThemeOption.DEV_JOEL -> WeatherIconPalette(
            sunColor = Color(0xFFFFD180),
            moonColor = Color(0xFFFFD6DE),
            cloudColor = Color(0xFFFFE8EC),
            cloudBackColor = Color(0xFFE5395B).copy(alpha = 0.72f),
            rainColor = Color(0xFFE5395B),
            snowColor = Color(0xFFFFF4F6),
            lightningColor = Color(0xFFFFD180),
            fogColor = Color(0xFFFF9EB0)
        )
        else -> WeatherIconPalette(
            sunColor = Color(0xFFFFC107),
            moonColor = Color(0xFF90CAF9),
            cloudColor = Color(0xFFE3F2FD),
            cloudBackColor = Color(0xFF90A4AE),
            rainColor = Color(0xFF4FC3F7),
            snowColor = Color(0xFFE1F5FE),
            lightningColor = Color(0xFFFFD54F),
            fogColor = Color(0xFFB0BEC5)
        )
    }
}

/**
 * Crisp scalable vector weather icon covering sun, moon, clouds, fog, drizzle, rain, snow,
 * freezing rain, and thunderstorms — harmonized with the active Rio Player theme.
 */
@Composable
fun WeatherConditionIcon(
    condition: WeatherCondition,
    theme: PlayerThemeOption,
    modifier: Modifier = Modifier.size(16.dp),
    contentDescriptionText: String? = null
) {
    val palette = weatherPaletteForTheme(theme)
    Canvas(
        modifier = modifier.then(
            if (contentDescriptionText != null) {
                Modifier.semantics { contentDescription = contentDescriptionText }
            } else {
                Modifier
            }
        )
    ) {
        when (condition) {
            WeatherCondition.CLEAR_DAY -> {
                drawSun(
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.minDimension * 0.24f,
                    rayInner = size.minDimension * 0.34f,
                    rayOuter = size.minDimension * 0.45f,
                    color = palette.sunColor
                )
            }
            WeatherCondition.CLEAR_NIGHT -> {
                drawCrescentMoon(
                    center = Offset(size.width * 0.48f, size.height * 0.52f),
                    radius = size.minDimension * 0.34f,
                    color = palette.moonColor
                )
                // Tiny star sparkle
                drawStarDot(
                    center = Offset(size.width * 0.76f, size.height * 0.26f),
                    radius = size.minDimension * 0.08f,
                    color = palette.moonColor
                )
            }
            WeatherCondition.PARTLY_CLOUDY_DAY -> {
                drawSun(
                    center = Offset(size.width * 0.66f, size.height * 0.33f),
                    radius = size.minDimension * 0.17f,
                    rayInner = size.minDimension * 0.23f,
                    rayOuter = size.minDimension * 0.30f,
                    color = palette.sunColor
                )
                drawCloudShape(
                    left = size.width * 0.10f,
                    top = size.height * 0.36f,
                    width = size.width * 0.74f,
                    height = size.height * 0.44f,
                    color = palette.cloudColor
                )
            }
            WeatherCondition.PARTLY_CLOUDY_NIGHT -> {
                drawCrescentMoon(
                    center = Offset(size.width * 0.68f, size.height * 0.31f),
                    radius = size.minDimension * 0.20f,
                    color = palette.moonColor
                )
                drawCloudShape(
                    left = size.width * 0.10f,
                    top = size.height * 0.38f,
                    width = size.width * 0.74f,
                    height = size.height * 0.44f,
                    color = palette.cloudColor
                )
            }
            WeatherCondition.OVERCAST -> {
                drawCloudShape(
                    left = size.width * 0.24f,
                    top = size.height * 0.20f,
                    width = size.width * 0.66f,
                    height = size.height * 0.40f,
                    color = palette.cloudBackColor
                )
                drawCloudShape(
                    left = size.width * 0.08f,
                    top = size.height * 0.34f,
                    width = size.width * 0.78f,
                    height = size.height * 0.46f,
                    color = palette.cloudColor
                )
            }
            WeatherCondition.FOG -> {
                drawCloudShape(
                    left = size.width * 0.12f,
                    top = size.height * 0.14f,
                    width = size.width * 0.76f,
                    height = size.height * 0.42f,
                    color = palette.cloudColor
                )
                val strokeW = (size.minDimension * 0.085f).coerceAtLeast(1.4f)
                drawLine(
                    color = palette.fogColor,
                    start = Offset(size.width * 0.16f, size.height * 0.68f),
                    end = Offset(size.width * 0.84f, size.height * 0.68f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = palette.fogColor.copy(alpha = 0.8f),
                    start = Offset(size.width * 0.24f, size.height * 0.83f),
                    end = Offset(size.width * 0.76f, size.height * 0.83f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
            WeatherCondition.DRIZZLE -> {
                drawCloudShape(
                    left = size.width * 0.12f,
                    top = size.height * 0.12f,
                    width = size.width * 0.76f,
                    height = size.height * 0.44f,
                    color = palette.cloudColor
                )
                val dotR = (size.minDimension * 0.055f).coerceAtLeast(1.2f)
                drawCircle(palette.rainColor, dotR, Offset(size.width * 0.30f, size.height * 0.70f))
                drawCircle(palette.rainColor, dotR, Offset(size.width * 0.52f, size.height * 0.76f))
                drawCircle(palette.rainColor, dotR, Offset(size.width * 0.72f, size.height * 0.70f))
            }
            WeatherCondition.RAIN -> {
                drawCloudShape(
                    left = size.width * 0.12f,
                    top = size.height * 0.10f,
                    width = size.width * 0.76f,
                    height = size.height * 0.44f,
                    color = palette.cloudColor
                )
                drawRainStreaks(
                    xs = floatArrayOf(0.30f, 0.51f, 0.72f),
                    topY = 0.64f,
                    bottomY = 0.86f,
                    slant = -0.07f,
                    color = palette.rainColor
                )
            }
            WeatherCondition.HEAVY_RAIN -> {
                drawCloudShape(
                    left = size.width * 0.10f,
                    top = size.height * 0.08f,
                    width = size.width * 0.80f,
                    height = size.height * 0.44f,
                    color = palette.cloudColor
                )
                drawRainStreaks(
                    xs = floatArrayOf(0.24f, 0.42f, 0.60f, 0.78f),
                    topY = 0.61f,
                    bottomY = 0.89f,
                    slant = -0.09f,
                    color = palette.rainColor
                )
            }
            WeatherCondition.FREEZING_RAIN -> {
                drawCloudShape(
                    left = size.width * 0.12f,
                    top = size.height * 0.10f,
                    width = size.width * 0.76f,
                    height = size.height * 0.44f,
                    color = palette.cloudColor
                )
                drawRainStreaks(
                    xs = floatArrayOf(0.32f, 0.70f),
                    topY = 0.64f,
                    bottomY = 0.85f,
                    slant = -0.07f,
                    color = palette.rainColor
                )
                drawSnowFlake(
                    center = Offset(size.width * 0.51f, size.height * 0.76f),
                    radius = size.minDimension * 0.10f,
                    color = palette.snowColor
                )
            }
            WeatherCondition.SNOW -> {
                drawCloudShape(
                    left = size.width * 0.12f,
                    top = size.height * 0.10f,
                    width = size.width * 0.76f,
                    height = size.height * 0.44f,
                    color = palette.cloudColor
                )
                drawSnowFlake(
                    center = Offset(size.width * 0.30f, size.height * 0.73f),
                    radius = size.minDimension * 0.085f,
                    color = palette.snowColor
                )
                drawSnowFlake(
                    center = Offset(size.width * 0.52f, size.height * 0.82f),
                    radius = size.minDimension * 0.085f,
                    color = palette.snowColor
                )
                drawSnowFlake(
                    center = Offset(size.width * 0.72f, size.height * 0.73f),
                    radius = size.minDimension * 0.085f,
                    color = palette.snowColor
                )
            }
            WeatherCondition.THUNDERSTORM -> {
                drawCloudShape(
                    left = size.width * 0.10f,
                    top = size.height * 0.08f,
                    width = size.width * 0.80f,
                    height = size.height * 0.44f,
                    color = palette.cloudColor
                )
                drawLightningBolt(
                    centerX = size.width * 0.50f,
                    topY = size.height * 0.52f,
                    bottomY = size.height * 0.92f,
                    width = size.width * 0.24f,
                    color = palette.lightningColor
                )
                drawRainStreaks(
                    xs = floatArrayOf(0.25f, 0.76f),
                    topY = 0.62f,
                    bottomY = 0.82f,
                    slant = -0.06f,
                    color = palette.rainColor
                )
            }
            WeatherCondition.THUNDERSTORM_HAIL -> {
                drawCloudShape(
                    left = size.width * 0.10f,
                    top = size.height * 0.08f,
                    width = size.width * 0.80f,
                    height = size.height * 0.44f,
                    color = palette.cloudColor
                )
                drawLightningBolt(
                    centerX = size.width * 0.48f,
                    topY = size.height * 0.52f,
                    bottomY = size.height * 0.92f,
                    width = size.width * 0.22f,
                    color = palette.lightningColor
                )
                val hailR = (size.minDimension * 0.06f).coerceAtLeast(1.3f)
                drawCircle(palette.snowColor, hailR, Offset(size.width * 0.26f, size.height * 0.74f))
                drawCircle(palette.snowColor, hailR, Offset(size.width * 0.75f, size.height * 0.72f))
                drawCircle(palette.snowColor, hailR * 0.85f, Offset(size.width * 0.70f, size.height * 0.86f))
            }
        }
    }
}

private fun DrawScope.drawSun(
    center: Offset,
    radius: Float,
    rayInner: Float,
    rayOuter: Float,
    color: Color
) {
    drawCircle(color = color, radius = radius, center = center)
    val rayStroke = (size.minDimension * 0.085f).coerceAtLeast(1.3f)
    for (i in 0 until 8) {
        val angleRad = i * (PI / 4.0)
        val dx = cos(angleRad).toFloat()
        val dy = sin(angleRad).toFloat()
        drawLine(
            color = color,
            start = Offset(center.x + dx * rayInner, center.y + dy * rayInner),
            end = Offset(center.x + dx * rayOuter, center.y + dy * rayOuter),
            strokeWidth = rayStroke,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCrescentMoon(
    center: Offset,
    radius: Float,
    color: Color
) {
    val outer = Path().apply {
        addOval(
            Rect(
                left = center.x - radius,
                top = center.y - radius,
                right = center.x + radius,
                bottom = center.y + radius
            )
        )
    }
    val cutR = radius * 0.84f
    val cutCenter = Offset(center.x + radius * 0.42f, center.y - radius * 0.22f)
    val inner = Path().apply {
        addOval(
            Rect(
                left = cutCenter.x - cutR,
                top = cutCenter.y - cutR,
                right = cutCenter.x + cutR,
                bottom = cutCenter.y + cutR
            )
        )
    }
    val crescent = Path.combine(PathOperation.Difference, outer, inner)
    drawPath(path = crescent, color = color)
}

private fun DrawScope.drawStarDot(
    center: Offset,
    radius: Float,
    color: Color
) {
    val strokeW = (radius * 0.7f).coerceAtLeast(1f)
    drawLine(
        color = color,
        start = Offset(center.x - radius, center.y),
        end = Offset(center.x + radius, center.y),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(center.x, center.y - radius),
        end = Offset(center.x, center.y + radius),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawCloudShape(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    color: Color
) {
    val baseHeight = height * 0.56f
    val baseTop = top + height - baseHeight
    drawRoundRect(
        color = color,
        topLeft = Offset(left, baseTop),
        size = Size(width, baseHeight),
        cornerRadius = CornerRadius(baseHeight * 0.5f, baseHeight * 0.5f)
    )
    // Left medium puff
    drawCircle(
        color = color,
        radius = height * 0.36f,
        center = Offset(left + width * 0.31f, top + height * 0.50f)
    )
    // Top center main puff
    drawCircle(
        color = color,
        radius = height * 0.46f,
        center = Offset(left + width * 0.54f, top + height * 0.42f)
    )
    // Right smaller puff
    drawCircle(
        color = color,
        radius = height * 0.30f,
        center = Offset(left + width * 0.76f, top + height * 0.56f)
    )
}

private fun DrawScope.drawRainStreaks(
    xs: FloatArray,
    topY: Float,
    bottomY: Float,
    slant: Float,
    color: Color
) {
    val strokeW = (size.minDimension * 0.085f).coerceAtLeast(1.4f)
    for (xFrac in xs) {
        drawLine(
            color = color,
            start = Offset(size.width * xFrac, size.height * topY),
            end = Offset(size.width * (xFrac + slant), size.height * bottomY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSnowFlake(
    center: Offset,
    radius: Float,
    color: Color
) {
    val strokeW = (size.minDimension * 0.065f).coerceAtLeast(1.1f)
    for (i in 0 until 3) {
        val angle = i * (PI / 3.0)
        val dx = (cos(angle) * radius).toFloat()
        val dy = (sin(angle) * radius).toFloat()
        drawLine(
            color = color,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawLightningBolt(
    centerX: Float,
    topY: Float,
    bottomY: Float,
    width: Float,
    color: Color
) {
    val midY = (topY + bottomY) * 0.5f
    val path = Path().apply {
        moveTo(centerX + width * 0.22f, topY)
        lineTo(centerX - width * 0.42f, midY + (bottomY - topY) * 0.06f)
        lineTo(centerX + width * 0.04f, midY + (bottomY - topY) * 0.06f)
        lineTo(centerX - width * 0.22f, bottomY)
        lineTo(centerX + width * 0.44f, midY - (bottomY - topY) * 0.06f)
        lineTo(centerX - width * 0.02f, midY - (bottomY - topY) * 0.06f)
        close()
    }
    drawPath(path = path, color = color)
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = (size.minDimension * 0.03f).coerceAtLeast(0.6f), join = StrokeJoin.Round)
    )
}
