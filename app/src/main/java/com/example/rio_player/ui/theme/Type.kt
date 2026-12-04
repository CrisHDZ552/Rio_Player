package com.example.rio_player.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

fun responsiveTypography(
    screenWidthDp: Int,
    isMonospace: Boolean = false
): Typography {
    val widthScale = when {
        screenWidthDp <= 340 -> 0.82f
        screenWidthDp <= 380 -> 0.88f
        screenWidthDp <= 420 -> 0.94f
        screenWidthDp < 600 -> 1.00f
        else -> 1.08f
    }
    // Monospace glyphs are wider per character, so slightly tighten scale to prevent clipping
    val scale = if (isMonospace) widthScale * 0.88f else widthScale

    fun scaled(baseSp: Float) = (baseSp * scale).sp

    return Typography(
        displaySmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(30f),
            lineHeight = scaled(36f)
        ),
        headlineLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(26f),
            lineHeight = scaled(32f)
        ),
        headlineMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(22f),
            lineHeight = scaled(28f)
        ),
        headlineSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = scaled(19f),
            lineHeight = scaled(25f)
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.SemiBold,
            fontSize = scaled(18f),
            lineHeight = scaled(24f)
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = scaled(15f),
            lineHeight = scaled(21f),
            letterSpacing = 0.1.sp
        ),
        titleSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = scaled(13.5f),
            lineHeight = scaled(19f),
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(14.5f),
            lineHeight = scaled(21f),
            letterSpacing = 0.25.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(13f),
            lineHeight = scaled(19f),
            letterSpacing = 0.2.sp
        ),
        bodySmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = scaled(11.5f),
            lineHeight = scaled(16f),
            letterSpacing = 0.2.sp
        ),
        labelLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = scaled(13f),
            lineHeight = scaled(18f),
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = scaled(11.5f),
            lineHeight = scaled(15f),
            letterSpacing = 0.3.sp
        ),
        labelSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Medium,
            fontSize = scaled(10.5f),
            lineHeight = scaled(14f),
            letterSpacing = 0.3.sp
        )
    )
}

val Typography = responsiveTypography(screenWidthDp = 400, isMonospace = false)
