package com.example.rio_player.ui.model

import com.example.rio_player.BuildConfig

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
enum class PlayerThemeOption(
    val title: String,
    val description: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val gradientColors: List<Color>,
    val textColorPrimary: Color,
    val textColorSecondary: Color,
    val surfaceColor: Color,
    val cardContainerColor: Color,
    val isSpecialTheme: Boolean = false,
    val badgeText: String? = null,
    val themeCategory: String = "STANDARD", // "SEASONAL", "KRIX", "MICHX", "TITOX", "ANGX", "STANDARD", "DEVELOPER"
    val requiredPassword: String? = null,
    val requiresAds: Boolean = false,
    val requiredAchievementId: String? = null,
    val requiredRpgLevel: Int? = null
) {
    NEON_PURPLE(
        title = "Púrpura Neón",
        description = "Estilo oscuro clásico con neón púrpura e índigo",
        primaryColor = Color(0xFFB388FF),
        secondaryColor = Color(0xFF7C4DFF),
        gradientColors = listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFFB0BEC5),
        surfaceColor = Color(0xFF121212),
        cardContainerColor = Color(0xFF1E1E2E)
    ),
    CYBER_GREEN(
        title = "Verde Cyberpunk",
        description = "Efecto esmeralda neón de alta energía",
        primaryColor = Color(0xFF00E676),
        secondaryColor = Color(0xFF00B0FF),
        gradientColors = listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFF80CBC4),
        surfaceColor = Color(0xFF0A1913),
        cardContainerColor = Color(0xFF122C22)
    ),
    CRIMSON_RED(
        title = "Rojo Fuego",
        description = "Acentos carmesí y fuego intenso",
        primaryColor = Color(0xFFFF5252),
        secondaryColor = Color(0xFFFF9100),
        gradientColors = listOf(Color(0xFFFF416C), Color(0xFFFF4B2B)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFFFFAB91),
        surfaceColor = Color(0xFF1A0A0A),
        cardContainerColor = Color(0xFF2C1212)
    ),
    OCEAN_CYAN(
        title = "Azul Océano",
        description = "Tonalidades cian y azul ártico",
        primaryColor = Color(0xFF18FFFF),
        secondaryColor = Color(0xFF40C4FF),
        gradientColors = listOf(Color(0xFF00B4DB), Color(0xFF0083B0)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFF80DEEA),
        surfaceColor = Color(0xFF0A1926),
        cardContainerColor = Color(0xFF122A3F)
    ),
    SUNSET_GOLD(
        title = "Dorado Sunset",
        description = "Tonalidades atardecer y oro cálido",
        primaryColor = Color(0xFFFFD700),
        secondaryColor = Color(0xFFFFAB00),
        gradientColors = listOf(Color(0xFFF7971E), Color(0xFFFFD200)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFFFFE082),
        surfaceColor = Color(0xFF1F170A),
        cardContainerColor = Color(0xFF332712)
    ),
    AMOLED_MINIMAL(
        title = "Gris AMOLED",
        description = "Negro puro AMOLED con acentos plata",
        primaryColor = Color(0xFFE0E0E0),
        secondaryColor = Color(0xFF9E9E9E),
        gradientColors = listOf(Color(0xFF424242), Color(0xFF212121)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFF9E9E9E),
        surfaceColor = Color(0xFF000000),
        cardContainerColor = Color(0xFF181818)
    ),
    KRIX_OTTER_BLUE(
        title = "KriX Nutria Azul Neón 🦦",
        description = "Tema insignia KriX completamente en azul neón eléctrico, brillo cobalto y noche profunda",
        primaryColor = Color(0xFF1E84FF),
        secondaryColor = Color(0xFF00C2FF),
        gradientColors = listOf(Color(0xFF00B8FF), Color(0xFF1468FE), Color(0xFF0040D8), Color(0xFF06163A)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFF7EB8FF),
        surfaceColor = Color(0xFF040916),
        cardContainerColor = Color(0xFF0A152B),
        isSpecialTheme = true,
        badgeText = "KRIX OTTER BLUE 💙",
        themeCategory = "KRIX"
    ),
    KRIX_OTTER(
        title = "KriX Nutria River 🦦",
        description = "Estilo natural KriX inspirado en la nutria marina: pelaje marrón, agua de río turquesa y crema cálido",
        primaryColor = Color(0xFFFFB300),
        secondaryColor = Color(0xFF8D6E63),
        gradientColors = listOf(Color(0xFF5D4037), Color(0xFF0083B0), Color(0xFF00ACC1), Color(0xFF3E2723)),
        textColorPrimary = Color(0xFFFFF8E1),
        textColorSecondary = Color(0xFFFFE082),
        surfaceColor = Color(0xFF1A1009),
        cardContainerColor = Color(0xFF2C1C12),
        isSpecialTheme = true,
        badgeText = "KRIX OTTER 🦦",
        themeCategory = "KRIX",
        requiresAds = true
    ),
    KRIX_RIOLU(
        title = "KriX Riolu Aura 💙",
        description = "Estilo aura de combate inspirado en Riolu: azul eléctrico, negro noche y destellos de energía aura",
        primaryColor = Color(0xFF00E5FF),
        secondaryColor = Color(0xFFFFC107),
        gradientColors = listOf(Color(0xFF00B0FF), Color(0xFF0077C6), Color(0xFF1E293B), Color(0xFF0F172A)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFF80D8FF),
        surfaceColor = Color(0xFF0A1118),
        cardContainerColor = Color(0xFF111C26),
        isSpecialTheme = true,
        badgeText = "KRIX RIOLU 💙",
        themeCategory = "KRIX",
        requiresAds = true
    ),
    KRIX_FOX(
        title = "KriX Zorro Flame 🦊",
        description = "Estilo astuto y ardiente inspirado en el Zorro: naranja neón, fuego escarlata y ámbar dorado (Recompensa Especial de Nivel 20 RPG ⭐)",
        primaryColor = Color(0xFFFF6F00),
        secondaryColor = Color(0xFFFF3D00),
        gradientColors = listOf(Color(0xFFFF6F00), Color(0xFFFF3D00), Color(0xFFFFAB00), Color(0xFF3E1F00)),
        textColorPrimary = Color(0xFFFFF8E1),
        textColorSecondary = Color(0xFFFFD180),
        surfaceColor = Color(0xFF140A03),
        cardContainerColor = Color(0xFF241206),
        isSpecialTheme = true,
        badgeText = "KRIX FOX 🦊",
        themeCategory = "KRIX",
        requiredRpgLevel = 20
    ),
    NINTENDO_64(
        title = "Retro 64-Bit 🎮",
        description = "Estilo consola retro 64-bit de los 90s con morado atómico y 4 colores clásicos (Recompensa Especial de Nivel 15 RPG ⭐)",
        primaryColor = Color(0xFFFFC107),
        secondaryColor = Color(0xFFE040FB),
        gradientColors = listOf(Color(0xFF673AB7), Color(0xFFE91E63), Color(0xFFFF9800), Color(0xFF009688)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFFFFE082),
        surfaceColor = Color(0xFF160826),
        cardContainerColor = Color(0xFF2A1045),
        isSpecialTheme = true,
        badgeText = "RETRO 64-BIT 🎮",
        themeCategory = "MICHX",
        requiredRpgLevel = 15
    ),
    GAME_BOY_8BIT(
        title = "Game Boy Classic 👾",
        description = "Pantalla matriz verde de 8-bits de la mítica consola portátil",
        primaryColor = Color(0xFF0F380F),
        secondaryColor = Color(0xFF306230),
        gradientColors = listOf(Color(0xFF9BBC0F), Color(0xFF0F380F)),
        textColorPrimary = Color(0xFF0F380F),
        textColorSecondary = Color(0xFF306230),
        surfaceColor = Color(0xFF8BAC0F),
        cardContainerColor = Color(0xFF9BBC0F),
        isSpecialTheme = true,
        badgeText = "CLASSIC 8-BIT 👾",
        themeCategory = "MICHX",
        requiresAds = true
    ),
    CASSETTE_VINTAGE(
        title = "Cinta Cassette 90s 📼",
        description = "Estilo analógico retro con textura de cinta magnética y tonos ámbar",
        primaryColor = Color(0xFFFFB300),
        secondaryColor = Color(0xFFD7CCC8),
        gradientColors = listOf(Color(0xFF8D6E63), Color(0xFF3E2723)),
        textColorPrimary = Color(0xFFFFF8E1),
        textColorSecondary = Color(0xFFFFE082),
        surfaceColor = Color(0xFF1E120B),
        cardContainerColor = Color(0xFF332014),
        isSpecialTheme = true,
        badgeText = "VINTAGE 📼",
        themeCategory = "MICHX",
        requiresAds = true
    ),
    MICHX_MONOCHROME(
        title = "MichX Clásico B&W 🎮",
        description = "Estilo monocromático retro clásico en blanco y negro absoluto con el icono del mapache en blanco y negro (Recompensa del logro único Bienvenidos a Rio App 🎉)",
        primaryColor = Color(0xFFFFFFFF),
        secondaryColor = Color(0xFFCCCCCC),
        gradientColors = listOf(Color(0xFF000000), Color(0xFF1A1A1A), Color(0xFF080808)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFFA0A0A0),
        surfaceColor = Color(0xFF000000),
        cardContainerColor = Color(0xFF141414),
        isSpecialTheme = true,
        badgeText = "MICHX B&W 🏁",
        themeCategory = "MICHX",
        requiredAchievementId = "WELCOME_TO_RIO_APP"
    ),
    MICHX_NEON_PURPLE(
        title = "MichX Púrpura Neón 💜",
        description = "Estilo retro neón púrpura e violeta místico con el icono del mapache MichX en púrpura brillante",
        primaryColor = Color(0xFFD500F9),
        secondaryColor = Color(0xFFAA00FF),
        gradientColors = listOf(Color(0xFFE040FB), Color(0xFF7C4DFF), Color(0xFF311B92), Color(0xFF1A0033)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFFEA80FC),
        surfaceColor = Color(0xFF0F051D),
        cardContainerColor = Color(0xFF1E0A38),
        isSpecialTheme = true,
        badgeText = "MICHX PURPLE 💜",
        themeCategory = "MICHX",
        requiresAds = true
    ),
    TITOX_RED_PANDA(
        title = "TitoX Panda Rojo 🐼",
        description = "Estilo cálido y aventurero inspirado en el Panda Rojo: tonos terracota, naranja fuego, bambú verde y crema",
        primaryColor = Color(0xFFFF6D00),
        secondaryColor = Color(0xFF7CB342),
        gradientColors = listOf(Color(0xFFFF3D00), Color(0xFFFF9100), Color(0xFF558B2F), Color(0xFF2E7D32)),
        textColorPrimary = Color(0xFFFFF8E1),
        textColorSecondary = Color(0xFFFFCC80),
        surfaceColor = Color(0xFF1B0E09),
        cardContainerColor = Color(0xFF2D180F),
        isSpecialTheme = true,
        badgeText = "TITOX PANDA 🐼",
        themeCategory = "TITOX",
        requiresAds = true
    ),
    ANGX_DELTARUNE(
        title = "AngX Deltarune ♥",
        description = "Estilo Dark World inspirado en Deltarune con colores dinámicos entre azul, amarillo, rosa y verde, cajas RPG y Fuente Oscura",
        primaryColor = Color(0xFF29B6F6),
        secondaryColor = Color(0xFFFF4DA6),
        gradientColors = listOf(Color(0xFF29B6F6), Color(0xFFFFD600), Color(0xFFFF4DA6), Color(0xFF00E676)),
        textColorPrimary = Color(0xFFFFFFFF),
        textColorSecondary = Color(0xFFFFE57F),
        surfaceColor = Color(0xFF07050F),
        cardContainerColor = Color(0xFF120B24),
        isSpecialTheme = true,
        badgeText = "ANGX • DELTARUNE ♥",
        themeCategory = "ANGX",
        requiresAds = true
    ),
    CHRISTMAS_NOEL(
        title = "Noche Navideña 2026 🎄",
        description = "Tema especial de Diciembre 2026: noche invernal esmeralda, luces doradas cálidas, carmesí festivo y destellos de nieve (se desbloquea escuchando música en Diciembre 2026)",
        primaryColor = Color(0xFFFFD54F),
        secondaryColor = Color(0xFFE53935),
        gradientColors = listOf(Color(0xFFC62828), Color(0xFFFFB300), Color(0xFF2E7D32), Color(0xFF071412)),
        textColorPrimary = Color(0xFFFFFBF0),
        textColorSecondary = Color(0xFFFFE0A3),
        surfaceColor = Color(0xFF071412),
        cardContainerColor = Color(0xFF102420),
        isSpecialTheme = true,
        badgeText = "NAVIDAD 2026 🎄",
        themeCategory = "SEASONAL",
        requiredAchievementId = "DECEMBER_LISTENER_1H"
    ),
    DEV_MICH(
        title = "Mich 💜",
        description = "Tema exclusivo de Mich: universo púrpura neón con vinilos coleccionables, tablero festivo de dados y estrellas doradas, mapache púrpura y animaciones en vivo (requiere contraseña)",
        primaryColor = Color(0xFFE040FB),
        secondaryColor = Color(0xFF7C4DFF),
        gradientColors = listOf(Color(0xFFFF5CFF), Color(0xFFE040FB), Color(0xFF9D00FF), Color(0xFF6200EA), Color(0xFF0B0318)),
        textColorPrimary = Color(0xFFF9ECFF),
        textColorSecondary = Color(0xFFE699FF),
        surfaceColor = Color(0xFF0A0216),
        cardContainerColor = Color(0xFF17072E),
        isSpecialTheme = true,
        badgeText = "MICH 💜",
        themeCategory = "DEVELOPER",
        requiredPassword = BuildConfig.MICH_THEME_PASSWORD
    ),
    DEV_KRIS(
        title = "Kris 🦦",
        description = "Tema exclusivo de Kris: estética pura en azul neón eléctrico, HUD cibernético animado, nutria azul, vinilos de colección y efectos en vivo (requiere contraseña)",
        primaryColor = Color(0xFF00D4FF),
        secondaryColor = Color(0xFF1A75FF),
        gradientColors = listOf(Color(0xFF00F0FF), Color(0xFF00B8FF), Color(0xFF1A75FF), Color(0xFF0040D8), Color(0xFF030B1F)),
        textColorPrimary = Color(0xFFEAF7FF),
        textColorSecondary = Color(0xFF7CC4FF),
        surfaceColor = Color(0xFF020714),
        cardContainerColor = Color(0xFF07152B),
        isSpecialTheme = true,
        badgeText = "KRIS 🦦",
        themeCategory = "DEVELOPER",
        requiredPassword = BuildConfig.ADMIN_ACCESS_PASSWORD
    ),
    DEV_TITO(
        title = "Tito 🌸",
        description = "Tema exclusivo de Tito: estética rosa pastel del Panda Rojo con fondo de estrellas luminosas, vinilos pastel coleccionables, icono rosa pastel y animaciones en vivo (requiere contraseña)",
        primaryColor = Color(0xFFFFA6C9),
        secondaryColor = Color(0xFFF48FB1),
        gradientColors = listOf(Color(0xFFFFD6E8), Color(0xFFFFA6C9), Color(0xFFF48FB1), Color(0xFFC25E8A), Color(0xFF140710)),
        textColorPrimary = Color(0xFFFFF4F8),
        textColorSecondary = Color(0xFFFFB8D2),
        surfaceColor = Color(0xFF140710),
        cardContainerColor = Color(0xFF230E1C),
        isSpecialTheme = true,
        badgeText = "TITO 🌸",
        themeCategory = "DEVELOPER",
        requiredPassword = BuildConfig.TITO_THEME_PASSWORD
    ),
    DEV_JOEL(
        title = "Joel Dev 🐮",
        description = "Tema exclusivo de Joel: estética granada vibrante con fondo de vaquitas animadas, vinilos granate coleccionables, icono de vaquita granada y animaciones en vivo (requiere contraseña)",
        primaryColor = Color(0xFFE5395B),
        secondaryColor = Color(0xFFB8173D),
        gradientColors = listOf(Color(0xFFFF8FA3), Color(0xFFE5395B), Color(0xFFB8173D), Color(0xFF7A0C26), Color(0xFF140508)),
        textColorPrimary = Color(0xFFFFF4F6),
        textColorSecondary = Color(0xFFFF9EB0),
        surfaceColor = Color(0xFF140508),
        cardContainerColor = Color(0xFF240A10),
        isSpecialTheme = true,
        badgeText = "JOEL DEV 🐮",
        themeCategory = "DEVELOPER",
        requiredPassword = BuildConfig.JOEL_THEME_PASSWORD
    );

    fun isUnlocked(
        unlockedDevThemes: Set<String> = emptySet(),
        isTempAdminUnlocked: Boolean = false,
        claimedAchievementIds: Set<String> = emptySet(),
        currentRpgLevel: Int = 1,
        unlockedAdThemes: Set<String> = emptySet()
    ): Boolean {
        if (isTempAdminUnlocked) return true
        return when {
            requiredRpgLevel != null -> currentRpgLevel >= requiredRpgLevel
            requiredAchievementId != null -> claimedAchievementIds.contains(requiredAchievementId)
            requiredPassword != null -> unlockedDevThemes.contains(name)
            requiresAds -> unlockedAdThemes.contains(name)
            else -> true
        }
    }
}
