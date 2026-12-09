package com.example.rio_player.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.rio_player.player.PinnedAppIconOption
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

typealias RioRpgLevelTier = RioLevelTier
typealias RioRpgProgress = RioLevelProgress

@Immutable
data class RioLevelTier(
    val level: Int,
    val requiredTotalPoints: Long,
    val rankTitle: String,
    val badgeEmoji: String,
    val unlockNote: String,
    val unlocksIcon: PinnedAppIconOption? = null,
    val unlocksTheme: PlayerThemeOption? = null
) {
    val requiredTotalXp: Long get() = requiredTotalPoints
}

val RIO_LEVEL_TIERS = listOf(
    RioLevelTier(1, 0L, "Oyente Novato", "🎵", "Inicio de tu aventura Rio Nivel — reclama logros de Nv.1"),
    RioLevelTier(2, 100L, "Aprendiz del Ritmo", "🎧", "Habilita logros de Rio Nivel 2"),
    RioLevelTier(
        level = 3,
        requiredTotalPoints = 250L,
        rankTitle = "Explorador Sonoro",
        badgeEmoji = "⚡",
        unlockNote = "⭐ RECOMPENSA RIO NV. 3: Reclama aquí el Contador de FPS en vivo ⚡ (Ajustes > Rendimiento)"
    ),
    RioLevelTier(4, 450L, "Viajero Musical", "🚀", "Habilita logros de Rio Nivel 4 — a un paso del ícono Nutria River 🦦"),
    RioLevelTier(
        level = 5,
        requiredTotalPoints = 700L,
        rankTitle = "Guardián Nutria",
        badgeEmoji = "🦦",
        unlockNote = "⭐ RECOMPENSA RIO NV. 5: Desbloquea el ícono fijo Nutria River 🦦 (App y Vinilos)",
        unlocksIcon = PinnedAppIconOption.NUTRIA_RIVER
    ),
    RioLevelTier(6, 1_000L, "Maestro del Compás", "🎛️", "Habilita logros avanzados de Rio Nivel 6"),
    RioLevelTier(7, 1_400L, "Virtuoso Estelar", "✨", "Habilita logros expertos de Rio Nivel 7"),
    RioLevelTier(8, 1_900L, "Comandante Sonoro", "🔥", "Habilita logros élite de Rio Nivel 8"),
    RioLevelTier(9, 2_500L, "Arquitecto Acústico", "💎", "Habilita el camino hacia el Especial Rio Nivel 10"),
    RioLevelTier(
        level = 10,
        requiredTotalPoints = 3_200L,
        rankTitle = "Artista Personalizado",
        badgeEmoji = "🖼️",
        unlockNote = "⭐ ESPECIAL RIO NV. 10: Desbloquea la función para subir tu Foto o GIF de Perfil personalizado 🖼️"
    ),
    RioLevelTier(11, 4_000L, "Sinfónico Superior", "🎶", "Habilita logros de Rio Nivel 11"),
    RioLevelTier(12, 4_900L, "Productor Legendario", "🎚️", "Habilita logros de Rio Nivel 12"),
    RioLevelTier(
        level = 13,
        requiredTotalPoints = 5_900L,
        rankTitle = "Titán del Sonido",
        badgeEmoji = "🌤️",
        unlockNote = "⭐ ESPECIAL RIO NV. 13: Desbloquea el Clima en la barra superior (en lugar de la hora) 🌤️ — Cámbialo en Ajustes > Personalización > Barra superior y clima"
    ),
    RioLevelTier(14, 7_000L, "Soberano Acústico", "🌟", "Habilita el camino final hacia la Leyenda Rio Nivel 15"),
    RioLevelTier(
        level = 15,
        requiredTotalPoints = 8_200L,
        rankTitle = "Leyenda Rio Player",
        badgeEmoji = "👑",
        unlockNote = "⭐ ESPECIAL RIO NV. 15: Desbloquea tema Retro 64-Bit 🎮 (sin anuncios) + ícono fijo MichX Verde 🦝 (App y Vinilos)",
        unlocksIcon = PinnedAppIconOption.MICHX_GREEN,
        unlocksTheme = PlayerThemeOption.NINTENDO_64
    ),
    RioLevelTier(16, 9_500L, "Maestro Estelar", "🌌", "Nivel 16 — Próximamente nuevas recompensas"),
    RioLevelTier(17, 10_900L, "Guardián del Ritmo", "⚡", "Nivel 17 — Próximamente nuevas recompensas"),
    RioLevelTier(
        level = 18,
        requiredTotalPoints = 12_400L,
        rankTitle = "Señor de la Señal",
        badgeEmoji = "📡",
        unlockNote = "⭐ ESPECIAL RIO NV. 18: Desbloquea el Estado de red en la barra superior 📡 — Cámbialo en Ajustes > Personalización > Barra superior y clima"
    ),
    RioLevelTier(19, 14_000L, "Fénix Acústico", "🔥", "Nivel 19 — Próximamente nuevas recompensas"),
    RioLevelTier(
        level = 20,
        requiredTotalPoints = 15_800L,
        rankTitle = "Leyenda Zorro Flame",
        badgeEmoji = "🦊",
        unlockNote = "⭐ ESPECIAL RIO NV. 20: Desbloquea el tema KriX Zorro Flame 🦊 (sin anuncios)",
        unlocksTheme = PlayerThemeOption.KRIX_FOX
    )
)

val RIO_RPG_LEVEL_TIERS = RIO_LEVEL_TIERS

@Immutable
data class RioLevelProgress(
    val level: Int,
    val rankTitle: String,
    val badgeEmoji: String,
    val totalPoints: Long,
    val currentLevelFloorPoints: Long,
    val nextLevelTargetPoints: Long,
    val isNutriaIconUnlocked: Boolean
) {
    val totalXp: Long get() = totalPoints
    val currentLevelFloorXp: Long get() = currentLevelFloorPoints
    val nextLevelTargetXp: Long get() = nextLevelTargetPoints

    val isCustomAvatarPhotoUnlocked: Boolean
        get() = level >= RioAchievementsManager.SPECIAL_LEVEL_10_MILESTONE

    val isHeaderWeatherUnlocked: Boolean
        get() = level >= RioAchievementsManager.SPECIAL_LEVEL_13_MILESTONE

    val isMichGreenIconUnlocked: Boolean
        get() = level >= RioAchievementsManager.SPECIAL_LEVEL_15_MILESTONE

    val isRetro64ThemeUnlocked: Boolean
        get() = level >= RioAchievementsManager.SPECIAL_LEVEL_15_MILESTONE

    val isHeaderNetworkStatusUnlocked: Boolean
        get() = level >= RioAchievementsManager.SPECIAL_LEVEL_18_MILESTONE

    val isKrixFoxThemeUnlocked: Boolean
        get() = level >= RioAchievementsManager.SPECIAL_LEVEL_20_MILESTONE

    val pointsIntoCurrentLevel: Long
        get() = (totalPoints - currentLevelFloorPoints).coerceAtLeast(0L)

    val pointsNeededForNextLevel: Long
        get() = (nextLevelTargetPoints - currentLevelFloorPoints).coerceAtLeast(1L)

    val progressFraction: Float
        get() = (pointsIntoCurrentLevel.toFloat() / pointsNeededForNextLevel.toFloat()).coerceIn(0f, 1f)

    val pointsRemainingForNextLevel: Long
        get() = (nextLevelTargetPoints - totalPoints).coerceAtLeast(0L)

    val xpIntoCurrentLevel: Long get() = pointsIntoCurrentLevel
    val xpNeededForNextLevel: Long get() = pointsNeededForNextLevel
    val xpRemainingForNextLevel: Long get() = pointsRemainingForNextLevel
}

@Immutable
enum class AchievementRarity(
    val displayLabel: String,
    val secretDisplayLabel: String,
    val normalXp: Int,
    val secretXp: Int,
    val colorHex: Long
) {
    COMUN(
        displayLabel = "COMÚN",
        secretDisplayLabel = "COMÚN • SECRETO",
        normalXp = 50,
        secretXp = 75,
        colorHex = 0xFF90CAF9
    ),
    ESPECIAL(
        displayLabel = "ESPECIAL",
        secretDisplayLabel = "ESPECIAL • SECRETO",
        normalXp = 125,
        secretXp = 175,
        colorHex = 0xFF00E5FF
    ),
    EPICO(
        displayLabel = "ÉPICO",
        secretDisplayLabel = "ÉPICO • SECRETO",
        normalXp = 350,
        secretXp = 450,
        colorHex = 0xFFD500F9
    ),
    LEGENDARIO(
        displayLabel = "LEGENDARIO",
        secretDisplayLabel = "LEGENDARIO • SECRETO",
        normalXp = 800,
        secretXp = 1_000,
        colorHex = 0xFFFFD54F
    ),
    UNICO(
        displayLabel = "ÚNICO",
        secretDisplayLabel = "ÚNICO • SECRETO",
        normalXp = 2_000,
        secretXp = 2_500,
        colorHex = 0xFFFF4081
    )
}

enum class RioAchievementId(
    val title: String,
    val description: String,
    val badgeEmoji: String,
    val badgeName: String,
    val categoryTag: String,
    val rarity: AchievementRarity,
    val targetValue: Long,
    val requiredLevel: Int = 1,
    val rewardTheme: PlayerThemeOption? = null,
    val isHiddenSecret: Boolean = false,
    val unlockSoundResName: String? = null,
    val customRewardXp: Int? = null,
    val isUniqueLimited: Boolean = false
) {
    // ── COMÚN (50 XP • Secreto: 75 XP) ──
    FAVORITES_CURATOR(
        title = "Atrápalos a Todos! 🔴",
        description = "Marca al menos 5 canciones como favoritas en tu biblioteca",
        badgeEmoji = "🔴",
        badgeName = "Atrápalos a Todos",
        categoryTag = "BIBLIOTECA",
        rarity = AchievementRarity.COMUN,
        targetValue = 5L,
        requiredLevel = 1
    ),
    CUSTOM_LYRICS_CREATOR(
        title = "Say My Name 🎙️",
        description = "Crea o guarda tu primera letra personalizada en el reproductor",
        badgeEmoji = "🎙️",
        badgeName = "Say My Name",
        categoryTag = "CREACIÓN",
        rarity = AchievementRarity.COMUN,
        targetValue = 1L,
        requiredLevel = 1
    ),
    PLAYLIST_ARCHITECT(
        title = "Construyendo el Portal 🟩",
        description = "Crea al menos 3 playlists propias en tu biblioteca",
        badgeEmoji = "🟩",
        badgeName = "Construyendo el Portal",
        categoryTag = "BIBLIOTECA",
        rarity = AchievementRarity.COMUN,
        targetValue = 3L,
        requiredLevel = 1
    ),
    DOWNLOAD_FIRST_ONLINE_SONG(
        title = "Piratas del Caribe 🏴‍☠️",
        description = "Descarga tu primera canción desde la sección de música online",
        badgeEmoji = "🏴‍☠️",
        badgeName = "Piratas del Caribe",
        categoryTag = "DESCARGAS",
        rarity = AchievementRarity.COMUN,
        targetValue = 1L,
        requiredLevel = 1
    ),
    SPEED_FAST_SONIC(
        title = "You're Too Slow! 🦔",
        description = "Aumenta la velocidad de reproducción para acelerar tu música",
        badgeEmoji = "🦔",
        badgeName = "You're Too Slow!",
        categoryTag = "REPRODUCTOR",
        rarity = AchievementRarity.COMUN,
        targetValue = 1L,
        requiredLevel = 1
    ),
    SPEED_SLOW_MATRIX(
        title = "Matrix 🕶️",
        description = "Reduce la velocidad de reproducción para escuchar en cámara lenta",
        badgeEmoji = "🕶️",
        badgeName = "Matrix",
        categoryTag = "REPRODUCTOR",
        rarity = AchievementRarity.COMUN,
        targetValue = 1L,
        requiredLevel = 1
    ),
    SHARE_SONG_ZELDA(
        title = "Es Peligroso Ir Solo 🗡️",
        description = "Comparte una canción con un amigo",
        badgeEmoji = "🗡️",
        badgeName = "Es Peligroso Ir Solo",
        categoryTag = "SOCIAL",
        rarity = AchievementRarity.COMUN,
        targetValue = 1L,
        requiredLevel = 1
    ),
    BUG_REPORT_ACME(
        title = "Rio App marca ACME 🧨",
        description = "Reporta un error al desarrollador desde la opción Reportar fallo",
        badgeEmoji = "🧨",
        badgeName = "Rio App marca ACME",
        categoryTag = "SOPORTE",
        rarity = AchievementRarity.COMUN,
        targetValue = 1L,
        requiredLevel = 1
    ),
    WRAPPED_VIEWED_UNDERTALE(
        title = "Después de todo, sigues siendo tú 🪞",
        description = "Abre tu Rio Wrapped para revivir tu año musical",
        badgeEmoji = "🪞",
        badgeName = "Sigues siendo tú",
        categoryTag = "RIO WRAPPED",
        rarity = AchievementRarity.COMUN,
        targetValue = 1L,
        requiredLevel = 1
    ),
    ALREADY_HAVE_LATEST_UPDATE(
        title = "Yo no lo descargo porque ya lo tengo 😎",
        description = "Busca una actualización teniendo ya instalada la última versión",
        badgeEmoji = "😎",
        badgeName = "Ya lo tengo",
        categoryTag = "SISTEMA",
        rarity = AchievementRarity.COMUN,
        targetValue = 1L,
        requiredLevel = 1
    ),
    FAVORITES_COLLECTOR_15(
        title = "Mi Tesoro... 💍",
        description = "Marca al menos 15 canciones como favoritas en tu biblioteca",
        badgeEmoji = "💍",
        badgeName = "Mi Tesoro...",
        categoryTag = "BIBLIOTECA",
        rarity = AchievementRarity.COMUN,
        targetValue = 15L,
        requiredLevel = 2
    ),
    ALL_TIME_3H(
        title = "Press Start to Play 🎮",
        description = "Acumula 3 horas totales escuchando música en Rio Player",
        badgeEmoji = "🎮",
        badgeName = "Press Start to Play",
        categoryTag = "HISTÓRICO",
        rarity = AchievementRarity.COMUN,
        targetValue = 3L * 60L * 60L * 1000L,
        requiredLevel = 2
    ),
    SIX_SEVEN_REPEAT(
        title = "Six Seven 🔁",
        description = "Escucha la misma canción un total de 67 veces",
        badgeEmoji = "🔁",
        badgeName = "Six Seven",
        categoryTag = "REPETICIÓN",
        rarity = AchievementRarity.COMUN,
        targetValue = 67L,
        requiredLevel = 2,
        customRewardXp = 67
    ),
    SECRET_PRESS_F_RESPECTS(
        title = "Press F to Pay Respects 🫡",
        description = "Busca únicamente la letra 'F' en el buscador",
        badgeEmoji = "🫡",
        badgeName = "Press F to Pay Respects",
        categoryTag = "SECRETO",
        rarity = AchievementRarity.COMUN,
        targetValue = 1L,
        requiredLevel = 1,
        isHiddenSecret = true
    ),

    // ── ESPECIAL (125 XP • Secreto: 175 XP) ──
    ITS_A_ME_USERNAME(
        title = "It's a me! 🍄",
        description = "Cambia tu nombre de usuario por primera vez en tu perfil • Recompensa: Vinilo Cobalto Neón 💿",
        badgeEmoji = "🍄",
        badgeName = "It's a me!",
        categoryTag = "PERFIL",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 1L,
        requiredLevel = 1
    ),
    DECEMBER_LISTENER_1H(
        title = "Winter is Coming 🐺",
        description = "Escucha al menos 1 hora de música durante Diciembre 2026 para desbloquear el tema especial Noche Navideña 2026",
        badgeEmoji = "🐺",
        badgeName = "Winter is Coming",
        categoryTag = "RECOMPENSA DIC 2026",
        rarity = AchievementRarity.UNICO,
        targetValue = 60L * 60L * 1000L,
        requiredLevel = 1,
        rewardTheme = PlayerThemeOption.CHRISTMAS_NOEL,
        isUniqueLimited = true
    ),
    WELCOME_TO_RIO_APP(
        title = "Bienvenidos a Rio App 🎉",
        description = "Logro único perdible para los primeros usuarios de Rio App • Entra a la app mientras esté activo para reclamar gratis el tema MichX Clásico B&W 🎮",
        badgeEmoji = "🎉",
        badgeName = "Bienvenidos a Rio App",
        categoryTag = "ÚNICO • FUNDADOR",
        rarity = AchievementRarity.UNICO,
        targetValue = 1L,
        requiredLevel = 1,
        rewardTheme = PlayerThemeOption.MICHX_MONOCHROME,
        isUniqueLimited = true
    ),
    CINDERELLA_TWELVE_PAUSE(
        title = "Cuando den las 12 🕛",
        description = "Pausa una canción justo a las 12:00 – 12:01 (AM o PM), estilo Cenicienta",
        badgeEmoji = "🕛",
        badgeName = "Cuando den las 12",
        categoryTag = "REPRODUCTOR",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 1L,
        requiredLevel = 1
    ),
    PAY_TO_WIN_GHOST(
        title = "Pay to Win 💸",
        description = "Mira un anuncio cualquiera",
        badgeEmoji = "💸",
        badgeName = "Pay to Win",
        categoryTag = "TIENDA",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 1L,
        requiredLevel = 1
    ),
    MYSTERY_SIREN_SONGS(
        title = "Cantos misteriosos 🧜‍♀️",
        description = "Usa el Modo Misterio con una lista de reproducción o una carpeta — hermosos como cantos de sirenas, aunque nadie sepa qué significan",
        badgeEmoji = "🧜‍♀️",
        badgeName = "Cantos misteriosos",
        categoryTag = "MISTERIO",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 1L,
        requiredLevel = 1
    ),
    MEXICO_INDEPENDENCE_DAY(
        title = "Viva México 3 veces 🇲🇽",
        description = "Escucha una canción el Día de la Independencia de México (16 de septiembre)",
        badgeEmoji = "🇲🇽",
        badgeName = "Viva México 3 veces",
        categoryTag = "ESPECIAL 16 SEP",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 1L,
        requiredLevel = 1
    ),
    NEW_YEARS_EVE_TOP_SONG(
        title = "La última y nos vamos 🥂",
        description = "Escucha tu canción #1 más escuchada del año el día 31 de diciembre",
        badgeEmoji = "🥂",
        badgeName = "La última y nos vamos",
        categoryTag = "ESPECIAL 31 DIC",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 1L,
        requiredLevel = 1
    ),
    PLAYLIST_MASTER(
        title = "Radio Los Santos 📻",
        description = "Crea al menos 6 playlists personalizadas en Rio Player",
        badgeEmoji = "📻",
        badgeName = "Radio Los Santos",
        categoryTag = "BIBLIOTECA",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 6L,
        requiredLevel = 3
    ),
    LYRICS_MASTER(
        title = "La Canción del Tiempo ⏳",
        description = "Crea o guarda 5 letras sincronizadas personalizadas",
        badgeEmoji = "⏳",
        badgeName = "La Canción del Tiempo",
        categoryTag = "CREACIÓN",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 5L,
        requiredLevel = 3
    ),
    ALL_TIME_10H(
        title = "Del espacio le llego algo muy especial... 💥",
        description = "Acumula 10 horas totales escuchando música en Rio Player",
        badgeEmoji = "💥",
        badgeName = "Del espacio le llego algo muy especial...",
        categoryTag = "HISTÓRICO",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 10L * 60L * 60L * 1000L,
        requiredLevel = 4
    ),
    FAVORITES_LEGEND_30(
        title = "30 Niveles Rio ☣️",
        description = "Marca al menos 30 canciones como favoritas en tu colección",
        badgeEmoji = "☣️",
        badgeName = "30 Niveles Rio",
        categoryTag = "BIBLIOTECA",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 30L,
        requiredLevel = 4
    ),
    DECEMBER_MARATHON_5H(
        title = "Sube al Expreso Polar! 🚂",
        description = "Acumula 5 horas escuchando música en Diciembre",
        badgeEmoji = "🚂",
        badgeName = "Sube al Expreso Polar",
        categoryTag = "DICIEMBRE",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 5L * 60L * 60L * 1000L,
        requiredLevel = 4
    ),
    SECRET_DO_A_BARREL_ROLL(
        title = "Do a Barrel Roll! 🦊",
        description = "Cambia de canción sacudiendo el celular por primera vez (Star Fox 64)",
        badgeEmoji = "🦊",
        badgeName = "Do a Barrel Roll!",
        categoryTag = "SECRETO",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 1L,
        requiredLevel = 1,
        isHiddenSecret = true
    ),
    SECRET_FNF_FUNKIN(
        title = "Noche de Viernes Funkin' 🎤",
        description = "Escucha una canción que incluya 'FNF' en el título un día Viernes",
        badgeEmoji = "🎤",
        badgeName = "Noche de Viernes Funkin'",
        categoryTag = "SECRETO",
        rarity = AchievementRarity.ESPECIAL,
        targetValue = 1L,
        requiredLevel = 1,
        isHiddenSecret = true
    ),

    // ── ÉPICO (350 XP • Secreto: 450 XP) ──
    ALL_TIME_25H(
        title = "88 Millas por Hora 🏎️",
        description = "Acumula 25 horas totales escuchando música en Rio Player",
        badgeEmoji = "🏎️",
        badgeName = "88 Millas por Hora",
        categoryTag = "HISTÓRICO",
        rarity = AchievementRarity.EPICO,
        targetValue = 25L * 60L * 60L * 1000L,
        requiredLevel = 5
    ),
    PLAYLIST_ARCHITECT_10(
        title = "Walkman de los 80s 📼",
        description = "Crea al menos 10 playlists personalizadas en tu biblioteca",
        badgeEmoji = "📼",
        badgeName = "Walkman de los 80s",
        categoryTag = "BIBLIOTECA",
        rarity = AchievementRarity.EPICO,
        targetValue = 10L,
        requiredLevel = 6
    ),
    ALL_TIME_50H(
        title = "Gotta Go Fast! 🦔",
        description = "Acumula 50 horas totales escuchando música en Rio Player",
        badgeEmoji = "🦔",
        badgeName = "Gotta Go Fast!",
        categoryTag = "HISTÓRICO",
        rarity = AchievementRarity.EPICO,
        targetValue = 50L * 60L * 60L * 1000L,
        requiredLevel = 7
    ),
    SECRET_MYSTERY_TREE(
        title = "Has conseguido El Misterio 🌳",
        description = "Encuentra el árbol oculto entre las pestañas y abre su cofre para desbloquear el Modo Misterio",
        badgeEmoji = "🌳",
        badgeName = "El Misterio",
        categoryTag = "SECRETO",
        rarity = AchievementRarity.EPICO,
        targetValue = 1L,
        requiredLevel = 1,
        isHiddenSecret = true
    ),
    SECRET_ITS_SHOW_TIME(
        title = "It's Show Time! 🎭",
        description = "Escucha una canción que incluya 'In the Final' en el título (Mario & Luigi: Bowser's Inside Story)",
        badgeEmoji = "🎭",
        badgeName = "It's Show Time!",
        categoryTag = "SECRETO",
        rarity = AchievementRarity.EPICO,
        targetValue = 1L,
        requiredLevel = 1,
        isHiddenSecret = true
    ),
    SECRET_PIXAR_A113(
        title = "A113 🎬",
        description = "Escucha una canción con inicial 'A' por un total de 113 minutos",
        badgeEmoji = "🎬",
        badgeName = "A113",
        categoryTag = "SECRETO",
        rarity = AchievementRarity.EPICO,
        targetValue = 113L * 60_000L,
        requiredLevel = 1,
        isHiddenSecret = true
    ),

    // ── LEGENDARIO (800 XP • Secreto: 1,000 XP) ──
    ALL_TIME_100H(
        title = "Al Infinito y Más Allá! 🚀",
        description = "Acumula 100 horas totales escuchando música en Rio Player",
        badgeEmoji = "🚀",
        badgeName = "Al Infinito y Más Allá!",
        categoryTag = "HISTÓRICO",
        rarity = AchievementRarity.LEGENDARIO,
        targetValue = 100L * 60L * 60L * 1000L,
        requiredLevel = 8
    ),
    ALL_TIME_200H(
        title = "¿No tienes algo mejor que hacer? 🏴‍☠️",
        description = "Acumula 200 horas totales escuchando música en Rio Player",
        badgeEmoji = "🏴‍☠️",
        badgeName = "¿No tienes algo mejor que hacer?",
        categoryTag = "HISTÓRICO",
        rarity = AchievementRarity.LEGENDARIO,
        targetValue = 200L * 60L * 60L * 1000L,
        requiredLevel = 9
    ),
    FORTNITE_PIRATE_TOKEN(
        title = "¡Has conseguido el Token Pirata! 🪙",
        description = "Encuentra el legendario Token Pirata al cambiar de canción con la app abierta",
        badgeEmoji = "🪙",
        badgeName = "Token Pirata",
        categoryTag = "LEGENDARIO",
        rarity = AchievementRarity.LEGENDARIO,
        targetValue = 1L,
        requiredLevel = 1,
        unlockSoundResName = "has_conseguido_el_token_pirata",
        customRewardXp = 1_000
    ),
    LEGENDARY_REPEAT_1000(
        title = "Oh Shit, Here We Go Again 🚲",
        description = "Escucha la misma canción un total de 1,000 veces",
        badgeEmoji = "🚲",
        badgeName = "Here We Go Again",
        categoryTag = "LEGENDARIO",
        rarity = AchievementRarity.LEGENDARIO,
        targetValue = 1_000L,
        requiredLevel = 1,
        customRewardXp = 1_000
    ),
    SECRET_FINAL_HOURS_MAJORA(
        title = "Final Hours 🌑",
        description = "Escucha 'Final Hours' el 31 de diciembre entre las 6:00 PM y 11:59 PM (The Legend of Zelda: Majora's Mask)",
        badgeEmoji = "🌑",
        badgeName = "Final Hours",
        categoryTag = "LEGENDARIO • SECRETO",
        rarity = AchievementRarity.LEGENDARIO,
        targetValue = 1L,
        requiredLevel = 1,
        isHiddenSecret = true
    );

    val rewardXp: Int
        get() = customRewardXp ?: if (isHiddenSecret) rarity.secretXp else rarity.normalXp

    val rarityBadgeLabel: String
        get() = if (isHiddenSecret) rarity.secretDisplayLabel else rarity.displayLabel

    fun displayTitle(userName: String? = null): String {
        if (this == ITS_A_ME_USERNAME) {
            val safeName = userName?.trim().takeUnless { it.isNullOrBlank() } ?: UserProfileManager.DEFAULT_NAME
            return "It's a me, $safeName 🍄"
        }
        return title
    }

    fun displayTitle(context: Context): String = displayTitle(UserProfileManager(context).getUserName())
}

@Immutable
data class RioAchievementProgress(
    val achievement: RioAchievementId,
    val currentValue: Long,
    val targetValue: Long,
    val progressLabel: String,
    val isUnlocked: Boolean,
    val isLevelRequirementMet: Boolean,
    val isClaimed: Boolean,
    val isEquipped: Boolean
) {
    val isClaimableNow: Boolean
        get() = isUnlocked && isLevelRequirementMet && !isClaimed

    val progressFraction: Float
        get() = if (targetValue <= 0L) 1f else (currentValue.toFloat() / targetValue.toFloat()).coerceIn(0f, 1f)
}

@Immutable
data class RioAchievementsState(
    val claimedBonusXp: Long = 0L,
    val claimedIds: Set<String> = emptySet(),
    val equippedBadgeId: String? = null,
    val notifiedIds: Set<String> = emptySet()
) {
    val equippedAchievement: RioAchievementId?
        get() = equippedBadgeId?.let { id -> RioAchievementId.entries.firstOrNull { it.name == id } }
}

/**
 * Persistent RPG Experience (EXP), Level Scale, and Achievements engine for Rio Shop.
 * Everyone starts cleanly at Level 1 (0 XP) and gains EXP exclusively by claiming achievements,
 * unlocking rewards such as the pinned Fox app icon at Level 5.
 */
object RioAchievementsManager {

    /**
     * Master switch for the missable founder achievement "Bienvenidos a Rio App".
     * Keep true while open for early adopters; set to false in a future release to retire it.
     */
    const val IS_WELCOME_TO_RIO_APP_EVENT_ACTIVE = true

    const val SPECIAL_LEVEL_3_MILESTONE = 3
    const val SPECIAL_LEVEL_5_MILESTONE = 5
    const val SPECIAL_LEVEL_10_MILESTONE = 10
    const val SPECIAL_LEVEL_13_MILESTONE = 13
    const val SPECIAL_LEVEL_15_MILESTONE = 15
    const val SPECIAL_LEVEL_18_MILESTONE = 18
    const val SPECIAL_LEVEL_20_MILESTONE = 20
    const val FPS_COUNTER_UNLOCK_LEVEL = SPECIAL_LEVEL_3_MILESTONE
    const val NUTRIA_ICON_UNLOCK_LEVEL = SPECIAL_LEVEL_5_MILESTONE
    const val CUSTOM_AVATAR_UNLOCK_LEVEL = SPECIAL_LEVEL_10_MILESTONE
    const val HEADER_WEATHER_UNLOCK_LEVEL = SPECIAL_LEVEL_13_MILESTONE
    const val MICHX_GREEN_UNLOCK_LEVEL = SPECIAL_LEVEL_15_MILESTONE
    const val HEADER_NETWORK_STATUS_UNLOCK_LEVEL = SPECIAL_LEVEL_18_MILESTONE
    const val KRIX_FOX_THEME_UNLOCK_LEVEL = SPECIAL_LEVEL_20_MILESTONE
    const val PIRATE_TOKEN_DROP_CHANCE_DENOMINATOR = 10_000
    const val MYSTERY_TREE_DROP_CHANCE_DENOMINATOR = 50
    private const val EXTRA_LEVEL_STEP_XP = 800L

    fun rollForPirateToken(random: kotlin.random.Random = kotlin.random.Random.Default): Boolean {
        return random.nextInt(PIRATE_TOKEN_DROP_CHANCE_DENOMINATOR) == 0
    }

    fun rollForMysteryTree(random: kotlin.random.Random = kotlin.random.Random.Default): Boolean {
        return random.nextInt(MYSTERY_TREE_DROP_CHANCE_DENOMINATOR) == 0
    }

    private const val PREFS_NAME = "rio_achievements_prefs"
    private const val KEY_BONUS_XP = "rio_claimed_bonus_xp"
    private const val KEY_CLAIMED = "claimed_achievement_ids"
    private const val KEY_EQUIPPED_BADGE = "equipped_badge_id"
    private const val KEY_NOTIFIED = "notified_achievement_ids"

    private val _state = MutableStateFlow(RioAchievementsState())
    val state: StateFlow<RioAchievementsState> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    val isLoaded: Boolean
        get() = loaded

    private val ACHIEVEMENT_BY_NAME: Map<String, RioAchievementId> =
        RioAchievementId.entries.associateBy { it.name }

    fun computeTotalXpFromClaimed(claimedIds: Set<String>): Long {
        return claimedIds.sumOf { id ->
            ACHIEVEMENT_BY_NAME[id]?.rewardXp?.toLong() ?: 0L
        }
    }

    fun ensureLoaded(context: Context): RioAchievementsState {
        if (!loaded) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val claimed = prefs.getStringSet(KEY_CLAIMED, emptySet())?.toSet() ?: emptySet()
            val equipped = prefs.getString(KEY_EQUIPPED_BADGE, null)?.takeIf { it.isNotBlank() }
            val notified = prefs.getStringSet(KEY_NOTIFIED, emptySet())?.toSet() ?: emptySet()

            // Always derive XP strictly from the current XP values of all claimed achievements
            // so existing users automatically receive updated XP & levels after any rebalance.
            val xpFromClaimed = computeTotalXpFromClaimed(claimed)
            val savedXp = prefs.getLong(KEY_BONUS_XP, -1L)
            if (savedXp != xpFromClaimed) {
                prefs.edit().putLong(KEY_BONUS_XP, xpFromClaimed).apply()
            }

            _state.value = RioAchievementsState(
                claimedBonusXp = xpFromClaimed,
                claimedIds = claimed,
                equippedBadgeId = equipped,
                notifiedIds = notified
            )
            loaded = true
        }
        return _state.value
    }

    fun resetAllAchievementsToUnclaimed(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_CLAIMED)
            .remove(KEY_BONUS_XP)
            .remove(KEY_NOTIFIED)
            .remove(KEY_EQUIPPED_BADGE)
            .apply()
        PlaybackStateStore(context).clearAllAchievementActionFlags()
        _state.value = RioAchievementsState()
        loaded = true
    }

    fun claimAllAchievementsForTesting(context: Context) {
        val allIds = RioAchievementId.entries.map { it.name }.toSet()
        val totalXpSum = RioAchievementId.entries.sumOf { it.rewardXp.toLong() }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putStringSet(KEY_CLAIMED, allIds)
            .putLong(KEY_BONUS_XP, totalXpSum)
            .apply()
        _state.value = RioAchievementsState(
            claimedIds = allIds,
            claimedBonusXp = totalXpSum
        )
        loaded = true
    }

    /**
     * Admin testing helper: force-claims a single [achievement] regardless of current level or progress.
     */
    fun adminForceClaimAchievement(context: Context, achievement: RioAchievementId): Boolean {
        val cur = ensureLoaded(context)
        if (cur.claimedIds.contains(achievement.name)) return false
        val newClaimed = cur.claimedIds + achievement.name
        val newBonusXp = newClaimed.sumOf { id ->
            RioAchievementId.entries.firstOrNull { it.name == id }?.rewardXp?.toLong() ?: 0L
        }
        val newEquipped = cur.equippedBadgeId ?: achievement.name
        val updated = RioAchievementsState(
            claimedBonusXp = newBonusXp,
            claimedIds = newClaimed,
            equippedBadgeId = newEquipped,
            notifiedIds = cur.notifiedIds + achievement.name
        )
        _state.value = updated
        persist(context, updated)
        return true
    }

    /**
     * Admin testing helper: removes a single [achievement] from claimed/notified state and clears
     * any one-shot action trigger flag so it can be re-tested cleanly.
     */
    fun adminUnclaimAchievement(context: Context, achievement: RioAchievementId): Boolean {
        val cur = ensureLoaded(context)
        val wasPresent = cur.claimedIds.contains(achievement.name) || cur.notifiedIds.contains(achievement.name)
        val newClaimed = cur.claimedIds - achievement.name
        val newNotified = cur.notifiedIds - achievement.name
        val newBonusXp = newClaimed.sumOf { id ->
            RioAchievementId.entries.firstOrNull { it.name == id }?.rewardXp?.toLong() ?: 0L
        }
        val newEquipped = if (cur.equippedBadgeId == achievement.name) null else cur.equippedBadgeId
        val updated = RioAchievementsState(
            claimedBonusXp = newBonusXp,
            claimedIds = newClaimed,
            equippedBadgeId = newEquipped,
            notifiedIds = newNotified
        )
        val store = PlaybackStateStore(context)
        when (achievement) {
            RioAchievementId.CINDERELLA_TWELVE_PAUSE -> store.clearPausedAtTwelve()
            RioAchievementId.SHARE_SONG_ZELDA -> store.clearSongShared()
            RioAchievementId.BUG_REPORT_ACME -> store.clearBugReported()
            RioAchievementId.PAY_TO_WIN_GHOST -> store.clearAdWatched()
            RioAchievementId.WRAPPED_VIEWED_UNDERTALE -> store.clearWrappedOpened()
            RioAchievementId.NEW_YEARS_EVE_TOP_SONG -> store.clearPlayedTopSongOnDec31()
            RioAchievementId.FORTNITE_PIRATE_TOKEN -> store.clearPirateTokenFound()
            RioAchievementId.SECRET_FINAL_HOURS_MAJORA -> store.clearFinalHoursListened()
            RioAchievementId.SECRET_MYSTERY_TREE -> store.clearMysteryModeUnlocked()
            RioAchievementId.MYSTERY_SIREN_SONGS -> store.clearUsedMysteryInPlaylistOrFolder()
            RioAchievementId.ITS_A_ME_USERNAME -> store.clearUsernameChanged()
            RioAchievementId.MEXICO_INDEPENDENCE_DAY -> store.clearListenedMexicoIndependence()
            RioAchievementId.SECRET_DO_A_BARREL_ROLL -> store.clearShakenToChangeSong()
            RioAchievementId.SECRET_PRESS_F_RESPECTS -> store.clearSearchedOnlyF()
            RioAchievementId.ALREADY_HAVE_LATEST_UPDATE -> store.clearCheckedUpdateUpToDate()
            else -> {}
        }
        _state.value = updated
        persist(context, updated)
        return wasPresent
    }

    fun restoreFromBackup(
        context: Context,
        claimedIds: Set<String>,
        equippedBadgeId: String?,
        notifiedIds: Set<String>
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val xpFromClaimed = claimedIds.sumOf { id ->
            RioAchievementId.entries.firstOrNull { it.name == id }?.rewardXp?.toLong() ?: 0L
        }

        val editor = prefs.edit()
            .putStringSet(KEY_CLAIMED, claimedIds)
            .putStringSet(KEY_NOTIFIED, notifiedIds)
            .putLong(KEY_BONUS_XP, xpFromClaimed)

        if (equippedBadgeId.isNullOrBlank()) {
            editor.remove(KEY_EQUIPPED_BADGE)
        } else {
            editor.putString(KEY_EQUIPPED_BADGE, equippedBadgeId)
        }
        editor.commit()

        _state.value = RioAchievementsState(
            claimedBonusXp = xpFromClaimed,
            claimedIds = claimedIds,
            equippedBadgeId = equippedBadgeId?.takeIf { it.isNotBlank() },
            notifiedIds = notifiedIds
        )
        loaded = true
    }

    /**
     * Pure computation of RPG Level, Rank Title, XP bar bounds, and Level-5 Fox Icon unlock state.
     * EXP comes strictly from claimed achievements (everyone starts at Level 1 with 0 XP).
     */
    fun computeLevelProgress(
        claimedBonusPoints: Long
    ): RioLevelProgress {
        val totalPoints = claimedBonusPoints.coerceAtLeast(0L)

        val maxDefined = RIO_LEVEL_TIERS.last()
        return if (totalPoints >= maxDefined.requiredTotalPoints) {
            val extraPoints = totalPoints - maxDefined.requiredTotalPoints
            val extraLevels = (extraPoints / EXTRA_LEVEL_STEP_XP).toInt()
            val level = maxDefined.level + extraLevels
            val floorPoints = maxDefined.requiredTotalPoints + extraLevels * EXTRA_LEVEL_STEP_XP
            val nextPoints = floorPoints + EXTRA_LEVEL_STEP_XP
            RioLevelProgress(
                level = level,
                rankTitle = maxDefined.rankTitle,
                badgeEmoji = maxDefined.badgeEmoji,
                totalPoints = totalPoints,
                currentLevelFloorPoints = floorPoints,
                nextLevelTargetPoints = nextPoints,
                isNutriaIconUnlocked = true
            )
        } else {
            var currentTier = RIO_LEVEL_TIERS.first()
            var nextTier = RIO_LEVEL_TIERS[1]
            for (i in RIO_LEVEL_TIERS.indices) {
                val tier = RIO_LEVEL_TIERS[i]
                if (totalPoints >= tier.requiredTotalPoints) {
                    currentTier = tier
                    nextTier = RIO_LEVEL_TIERS.getOrElse(i + 1) { tier }
                } else {
                    break
                }
            }
            RioLevelProgress(
                level = currentTier.level,
                rankTitle = currentTier.rankTitle,
                badgeEmoji = currentTier.badgeEmoji,
                totalPoints = totalPoints,
                currentLevelFloorPoints = currentTier.requiredTotalPoints,
                nextLevelTargetPoints = nextTier.requiredTotalPoints.coerceAtLeast(currentTier.requiredTotalPoints + 1L),
                isNutriaIconUnlocked = currentTier.level >= NUTRIA_ICON_UNLOCK_LEVEL
            )
        }
    }

    fun computeRpgProgress(claimedBonusXp: Long): RioLevelProgress = computeLevelProgress(claimedBonusXp)

    /**
     * Pure computation of real calendar December listening milliseconds for [year]
     * (counts all Dec 1–31 listening for seasonal December achievements, independent of the Dec 7 Wrapped cutoff).
     */
    fun getDecemberListenMs(
        snapshot: ListeningStatsSnapshot,
        year: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): Long {
        if (snapshot.calendarDecemberListenMs.isNotEmpty()) {
            return (snapshot.calendarDecemberListenMs[year] ?: 0L).coerceAtLeast(0L)
        }
        val preCutoffMs = snapshot.yearSummaries[year]
            ?.monthlyListenMs
            ?.getOrElse(Calendar.DECEMBER) { 0L }
            ?.coerceAtLeast(0L)
            ?: 0L
        val nextYearSummary = snapshot.yearSummaries[year + 1]
        val postCutoffMs = if (nextYearSummary != null && isPostCutoffDecemberRollover(nextYearSummary, year)) {
            nextYearSummary.monthlyListenMs.getOrElse(Calendar.DECEMBER) { 0L }.coerceAtLeast(0L)
        } else {
            0L
        }
        return preCutoffMs + postCutoffMs
    }

    private fun isPostCutoffDecemberRollover(
        nextYearSummary: YearListeningSummary,
        calendarYear: Int
    ): Boolean {
        val decMs = nextYearSummary.monthlyListenMs.getOrElse(Calendar.DECEMBER) { 0L }
        if (decMs <= 0L) return false
        val helperCal = Calendar.getInstance()
        val hasSongInNextYearOrLater = nextYearSummary.topSongs.any { entry ->
            entry.lastPlayedAtMs > 0L &&
                helperCal.apply { timeInMillis = entry.lastPlayedAtMs }.get(Calendar.YEAR) >= nextYearSummary.year
        }
        val hasNoJanToNovListen = (0 until Calendar.DECEMBER).all {
            nextYearSummary.monthlyListenMs.getOrElse(it) { 0L } <= 0L
        }
        val allSongsFromPriorYear = hasNoJanToNovListen &&
            nextYearSummary.topSongs.isNotEmpty() &&
            nextYearSummary.topSongs.all { entry ->
                entry.lastPlayedAtMs > 0L &&
                    helperCal.apply { timeInMillis = entry.lastPlayedAtMs }.get(Calendar.YEAR) == calendarYear
            }
        if (allSongsFromPriorYear) return true
        val nowCal = Calendar.getInstance()
        val nowYear = nowCal.get(Calendar.YEAR)
        val nowMonth = nowCal.get(Calendar.MONTH)
        if (nextYearSummary.year == nowYear && nowMonth < Calendar.DECEMBER) return true
        if (nextYearSummary.year > nowYear && !hasSongInNextYearOrLater) return true
        return false
    }

    /**
     * Resolves the #1 most listened song of [calendarYear] (preferring the year's own top song,
     * falling back to rollover/all-time only if [calendarYear] has no pre-cutoff plays).
     */
    fun resolveTopSongOfYear(
        snapshot: ListeningStatsSnapshot,
        calendarYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): SongListeningEntry? {
        return snapshot.yearSummaries[calendarYear]?.topSongs?.firstOrNull()
            ?: snapshot.yearSummaries[calendarYear + 1]?.topSongs?.firstOrNull()
            ?: snapshot.allTimeTopSongs.firstOrNull()
    }

    fun isTimestampOnDecember31(wallMs: Long, expectedYear: Int? = null): Boolean {
        if (wallMs <= 0L) return false
        val cal = Calendar.getInstance().apply { timeInMillis = wallMs }
        val matchesDate = cal.get(Calendar.MONTH) == Calendar.DECEMBER &&
            cal.get(Calendar.DAY_OF_MONTH) == 31
        if (!matchesDate) return false
        return expectedYear == null || cal.get(Calendar.YEAR) == expectedYear
    }

    fun isSongMatchingTopEntry(song: Song, topEntry: SongListeningEntry): Boolean {
        if (song.id.isNotBlank() && song.id == topEntry.songId) return true
        if (song.filePath.isNotBlank() && topEntry.filePath.isNotBlank() &&
            song.filePath.equals(topEntry.filePath, ignoreCase = true)
        ) {
            return true
        }
        return song.title.isNotBlank() &&
            topEntry.title.isNotBlank() &&
            song.title.trim().equals(topEntry.title.trim(), ignoreCase = true)
    }

    /**
     * Returns true when [song] is the user's #1 most listened song of the year and [nowWallMs]
     * falls on December 31st.
     */
    private fun resolveVerifiedTimeOrRequestSync(explicitWallMs: Long?): Long? {
        if (explicitWallMs != null) return explicitWallMs
        val trusted = TrustedTimeManager.nowTrustedMillis()
        if (trusted == null) {
            TrustedTimeManager.syncAsync()
        }
        return trusted
    }

    fun shouldUnlockNewYearsEveTopSong(
        snapshot: ListeningStatsSnapshot,
        song: Song,
        nowWallMs: Long? = null
    ): Boolean {
        if (song.id.isBlank() || song.id == "default") return false
        val verifiedNow = resolveVerifiedTimeOrRequestSync(nowWallMs) ?: return false
        if (!isTimestampOnDecember31(verifiedNow)) return false
        val calYear = Calendar.getInstance().apply { timeInMillis = verifiedNow }.get(Calendar.YEAR)
        val topSong = resolveTopSongOfYear(snapshot, calYear) ?: return false
        return isSongMatchingTopEntry(song, topSong)
    }

    fun isCinderellaTwelveWindow(nowWallMs: Long? = null): Boolean {
        val verifiedNow = resolveVerifiedTimeOrRequestSync(nowWallMs) ?: return false
        if (verifiedNow <= 0L) return false
        val cal = Calendar.getInstance().apply { timeInMillis = verifiedNow }
        val hourOfDay = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        return (hourOfDay == 0 || hourOfDay == 12) && minute in 0..1
    }

    /**
     * Returns true when [nowWallMs] is on December 31 between 6:00 PM (18:00) and 11:59:59 PM (23:59),
     * matching Majora's Mask's iconic final 6 hours before midnight.
     */
    fun isFinalHoursWindow(nowWallMs: Long? = null): Boolean {
        val verifiedNow = resolveVerifiedTimeOrRequestSync(nowWallMs) ?: return false
        if (verifiedNow <= 0L) return false
        val cal = Calendar.getInstance().apply { timeInMillis = verifiedNow }
        return cal.get(Calendar.MONTH) == Calendar.DECEMBER &&
            cal.get(Calendar.DAY_OF_MONTH) == 31 &&
            cal.get(Calendar.HOUR_OF_DAY) in 18..23
    }

    fun isFriday(nowWallMs: Long? = null): Boolean {
        val verifiedNow = resolveVerifiedTimeOrRequestSync(nowWallMs) ?: return false
        if (verifiedNow <= 0L) return false
        val cal = Calendar.getInstance().apply { timeInMillis = verifiedNow }
        return cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
    }

    fun shouldUnlockFinalHoursAchievement(
        song: Song,
        nowWallMs: Long? = null
    ): Boolean {
        if (song.id.isBlank() || song.id == "default") return false
        if (!isFinalHoursWindow(nowWallMs)) return false
        return song.title.contains("final hours", ignoreCase = true)
    }

    /**
     * Returns true when [nowWallMs] falls on September 16 (Día de la Independencia de México).
     */
    fun isMexicoIndependenceDay(nowWallMs: Long? = null): Boolean {
        val verifiedNow = resolveVerifiedTimeOrRequestSync(nowWallMs) ?: return false
        if (verifiedNow <= 0L) return false
        val cal = Calendar.getInstance().apply { timeInMillis = verifiedNow }
        return cal.get(Calendar.MONTH) == Calendar.SEPTEMBER &&
            cal.get(Calendar.DAY_OF_MONTH) == 16
    }

    fun shouldUnlockMexicoIndependenceAchievement(
        song: Song,
        nowWallMs: Long? = null
    ): Boolean {
        if (song.id.isBlank() || song.id == "default") return false
        return isMexicoIndependenceDay(nowWallMs)
    }

    /**
     * Evaluates all Rio Shop achievements against real user listening stats and library signals,
     * applying RPG level gating so achievements unlock progressively without jumping multiple tiers at once.
     */
    fun evaluateAll(
        snapshot: ListeningStatsSnapshot,
        playlistsCount: Int,
        customLyricsCount: Int,
        state: RioAchievementsState,
        favoritesCount: Int = 0,
        downloadedSongsCount: Int = 0,
        hasIncreasedSpeed: Boolean = false,
        hasDecreasedSpeed: Boolean = false,
        hasSharedSong: Boolean = false,
        hasPlayedTopSongOnDec31: Boolean = false,
        hasReportedBug: Boolean = false,
        hasFoundPirateToken: Boolean = false,
        hasOpenedWrapped: Boolean = false,
        hasPausedAtTwelve: Boolean = false,
        hasListenedFinalHours: Boolean = false,
        hasWatchedAd: Boolean = false,
        hasUnlockedMysteryMode: Boolean = false,
        hasUsedMysteryInPlaylistOrFolder: Boolean = false,
        hasChangedUsername: Boolean = false,
        hasListenedMexicoIndependence: Boolean = false,
        hasShakenToChangeSong: Boolean = false,
        hasSearchedOnlyF: Boolean = false,
        hasCheckedUpdateUpToDate: Boolean = false,
        year: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): List<RioAchievementProgress> {
        val decemberMs = getDecemberListenMs(snapshot, year)
        val allTimeMs = snapshot.allTimeTotalListenMs.coerceAtLeast(0L)
        val topRepeatedSong = snapshot.allTimeTopSongs.maxByOrNull { it.playCount }
        val maxSingleSongPlays = (topRepeatedSong?.playCount ?: 0).toLong().coerceAtLeast(0L)
        val topSongOfYear = resolveTopSongOfYear(snapshot, year)
        val topSongPlayedOnDec31InStats = topSongOfYear != null && run {
            val allTimeMatch = snapshot.allTimeTopSongs.firstOrNull { it.songId == topSongOfYear.songId } ?: topSongOfYear
            val rolloverMatch = snapshot.yearSummaries[year + 1]?.topSongs?.firstOrNull { it.songId == topSongOfYear.songId }
            isTimestampOnDecember31(allTimeMatch.lastPlayedAtMs, year) ||
                (rolloverMatch != null && isTimestampOnDecember31(rolloverMatch.lastPlayedAtMs, year))
        }
        val achievedNewYearsEveTopSong = hasPlayedTopSongOnDec31 || topSongPlayedOnDec31InStats
        val currentLevel = computeRpgProgress(state.claimedBonusXp).level

        return RioAchievementId.entries.map { ach ->
            val currentVal: Long
            val label: String
            when (ach) {
                RioAchievementId.SPEED_FAST_SONIC -> {
                    currentVal = if (hasIncreasedSpeed) 1L else 0L
                    label = if (hasIncreasedSpeed) "1 / 1 Acelerado" else "0 / 1 Aumentar velocidad"
                }
                RioAchievementId.SPEED_SLOW_MATRIX -> {
                    currentVal = if (hasDecreasedSpeed) 1L else 0L
                    label = if (hasDecreasedSpeed) "1 / 1 Cámara lenta" else "0 / 1 Reducir velocidad"
                }
                RioAchievementId.CINDERELLA_TWELVE_PAUSE -> {
                    currentVal = if (hasPausedAtTwelve) 1L else 0L
                    label = if (hasPausedAtTwelve) "1 / 1 pausada a las 12" else "0 / 1 pausa a las 12:00 – 12:01"
                }
                RioAchievementId.SHARE_SONG_ZELDA -> {
                    currentVal = if (hasSharedSong) 1L else 0L
                    label = if (hasSharedSong) "1 / 1 canción compartida" else "0 / 1 canción compartida"
                }
                RioAchievementId.BUG_REPORT_ACME -> {
                    currentVal = if (hasReportedBug) 1L else 0L
                    label = if (hasReportedBug) "1 / 1 error reportado" else "0 / 1 error reportado"
                }
                RioAchievementId.PAY_TO_WIN_GHOST -> {
                    currentVal = if (hasWatchedAd) 1L else 0L
                    label = if (hasWatchedAd) "1 / 1 anuncio visto" else "0 / 1 anuncio visto (sin anuncios disponibles 👻)"
                }
                RioAchievementId.FORTNITE_PIRATE_TOKEN -> {
                    currentVal = if (hasFoundPirateToken) 1L else 0L
                    label = if (hasFoundPirateToken) "1 / 1 ¡Token Pirata obtenido!" else "0 / 1 Token Pirata (1 en 10,000)"
                }
                RioAchievementId.WRAPPED_VIEWED_UNDERTALE -> {
                    currentVal = if (hasOpenedWrapped) 1L else 0L
                    label = if (hasOpenedWrapped) "1 / 1 Rio Wrapped abierto" else "0 / 1 abre tu Rio Wrapped"
                }
                RioAchievementId.NEW_YEARS_EVE_TOP_SONG -> {
                    currentVal = if (achievedNewYearsEveTopSong) 1L else 0L
                    label = when {
                        achievedNewYearsEveTopSong && topSongOfYear != null ->
                            "1 / 1 • #1: ${topSongOfYear.title.take(22)}"
                        achievedNewYearsEveTopSong ->
                            "1 / 1 escuchada el 31 de Dic"
                        topSongOfYear != null ->
                            "0 / 1 el 31 de Dic • #1: ${topSongOfYear.title.take(20)}"
                        else ->
                            "0 / 1 escucha tu canción #1 el 31 de Dic"
                    }
                }
                RioAchievementId.SIX_SEVEN_REPEAT,
                RioAchievementId.LEGENDARY_REPEAT_1000 -> {
                    currentVal = maxSingleSongPlays
                    val capped = currentVal.coerceAtMost(ach.targetValue)
                    label = if (topRepeatedSong != null && maxSingleSongPlays > 0L) {
                        "$capped / ${ach.targetValue} veces (${topRepeatedSong.title.take(22)})"
                    } else {
                        "0 / ${ach.targetValue} veces (misma canción)"
                    }
                }
                RioAchievementId.SECRET_ITS_SHOW_TIME -> {
                    val foundInStats = snapshot.allTimeTopSongs.any { entry ->
                        entry.title.contains("in the final", ignoreCase = true) && entry.totalListenMs >= 3_000L
                    }
                    currentVal = if (foundInStats) 1L else 0L
                    label = if (foundInStats) "1 / 1 In the Final" else "??? (Logro Secreto)"
                }
                RioAchievementId.SECRET_FNF_FUNKIN -> {
                    val isTodayFriday = isFriday()
                    val foundInStats = snapshot.allTimeTopSongs.any { entry ->
                        entry.title.contains("fnf", ignoreCase = true) &&
                            entry.totalListenMs >= 3_000L &&
                            (isTodayFriday || entry.lastPlayedAtMs == 3_000L || isFriday(entry.lastPlayedAtMs))
                    }
                    currentVal = if (foundInStats) 1L else 0L
                    label = if (foundInStats) "1 / 1 Beep Boop Bap! 🎤" else "??? (Logro Secreto • Solo en Viernes)"
                }
                RioAchievementId.SECRET_FINAL_HOURS_MAJORA -> {
                    val foundInStats = snapshot.allTimeTopSongs.any { entry ->
                        entry.title.contains("final hours", ignoreCase = true) &&
                            entry.totalListenMs >= 3_000L &&
                            isFinalHoursWindow(entry.lastPlayedAtMs)
                    }
                    val unlockedFinalHours = hasListenedFinalHours || foundInStats
                    currentVal = if (unlockedFinalHours) 1L else 0L
                    label = if (unlockedFinalHours) "1 / 1 Final Hours (31 Dic • 6PM–11:59PM)" else "??? (Logro Legendario Secreto)"
                }
                RioAchievementId.SECRET_MYSTERY_TREE -> {
                    currentVal = if (hasUnlockedMysteryMode) 1L else 0L
                    label = if (hasUnlockedMysteryMode) "1 / 1 • Modo Misterio desbloqueado 🌳" else "??? (Logro Secreto)"
                }
                RioAchievementId.MYSTERY_SIREN_SONGS -> {
                    currentVal = if (hasUsedMysteryInPlaylistOrFolder) 1L else 0L
                    label = if (hasUsedMysteryInPlaylistOrFolder) "1 / 1 Cantos misteriosos escuchados 🧜‍♀️" else "0 / 1 usa Modo Misterio en playlist o carpeta"
                }
                RioAchievementId.ITS_A_ME_USERNAME -> {
                    currentVal = if (hasChangedUsername) 1L else 0L
                    label = if (hasChangedUsername) {
                        "1 / 1 • Vinilo Cobalto Neón (botón 💿 en el reproductor)"
                    } else {
                        "0 / 1 cambia tu nombre de usuario (desbloquea Vinilo 💿)"
                    }
                }
                RioAchievementId.MEXICO_INDEPENDENCE_DAY -> {
                    val foundInStats = snapshot.allTimeTopSongs.any { entry ->
                        isMexicoIndependenceDay(entry.lastPlayedAtMs)
                    }
                    val unlockedMexico = hasListenedMexicoIndependence || foundInStats
                    currentVal = if (unlockedMexico) 1L else 0L
                    label = if (unlockedMexico) {
                        "1 / 1 Viva México 3 veces (16 de Sep) 🇲🇽"
                    } else {
                        "0 / 1 escucha una canción el 16 de septiembre"
                    }
                }
                RioAchievementId.SECRET_PIXAR_A113 -> {
                    val bestSongStartingWithA = snapshot.allTimeTopSongs
                        .filter { entry ->
                            val trimmed = entry.title.trimStart()
                            trimmed.startsWith("A", ignoreCase = true) ||
                                trimmed.startsWith("Á", ignoreCase = true)
                        }
                        .maxByOrNull { it.totalListenMs }
                    currentVal = (bestSongStartingWithA?.totalListenMs ?: 0L).coerceAtLeast(0L)
                    label = if (currentVal >= ach.targetValue && bestSongStartingWithA != null) {
                        "113 / 113 min • ${bestSongStartingWithA.title.take(20)} 🎬"
                    } else {
                        "??? (Logro Secreto)"
                    }
                }
                RioAchievementId.SECRET_DO_A_BARREL_ROLL -> {
                    currentVal = if (hasShakenToChangeSong) 1L else 0L
                    label = if (hasShakenToChangeSong) {
                        "1 / 1 ¡Do a Barrel Roll! 🦊"
                    } else {
                        "??? (Logro Secreto)"
                    }
                }
                RioAchievementId.SECRET_PRESS_F_RESPECTS -> {
                    currentVal = if (hasSearchedOnlyF) 1L else 0L
                    label = if (hasSearchedOnlyF) {
                        "1 / 1 Respetos presentados 🫡"
                    } else {
                        "??? (Logro Secreto)"
                    }
                }
                RioAchievementId.ALREADY_HAVE_LATEST_UPDATE -> {
                    currentVal = if (hasCheckedUpdateUpToDate) 1L else 0L
                    label = if (hasCheckedUpdateUpToDate) {
                        "1 / 1 ¡Ya tienes la última versión! 😎"
                    } else {
                        "0 / 1 busca actualizaciones teniendo la última versión"
                    }
                }
                RioAchievementId.WELCOME_TO_RIO_APP -> {
                    val isClaimedAlready = state.claimedIds.contains(ach.name)
                    val isEligible = IS_WELCOME_TO_RIO_APP_EVENT_ACTIVE || isClaimedAlready
                    currentVal = if (isEligible) 1L else 0L
                    label = when {
                        isClaimedAlready -> "1 / 1 • ¡Fundador de Rio App! 🎉"
                        IS_WELCOME_TO_RIO_APP_EVENT_ACTIVE -> "1 / 1 • ¡Activo ahora! Reclama el tema MichX B&W 🎮"
                        else -> "Evento finalizado (Logro único perdible)"
                    }
                }
                RioAchievementId.DOWNLOAD_FIRST_ONLINE_SONG -> {
                    currentVal = downloadedSongsCount.toLong().coerceAtLeast(0L)
                    label = "${currentVal.coerceAtMost(ach.targetValue)} / ${ach.targetValue} descarga"
                }
                RioAchievementId.DECEMBER_LISTENER_1H,
                RioAchievementId.DECEMBER_MARATHON_5H -> {
                    currentVal = decemberMs
                    label = "${formatHoursMinutes(decemberMs)} / ${formatHoursMinutes(ach.targetValue)} en Diciembre"
                }
                RioAchievementId.CUSTOM_LYRICS_CREATOR,
                RioAchievementId.LYRICS_MASTER -> {
                    currentVal = customLyricsCount.toLong().coerceAtLeast(0L)
                    val unit = if (ach.targetValue == 1L) "letra" else "letras"
                    label = "${currentVal.coerceAtMost(ach.targetValue)} / ${ach.targetValue} $unit"
                }
                RioAchievementId.FAVORITES_CURATOR,
                RioAchievementId.FAVORITES_COLLECTOR_15,
                RioAchievementId.FAVORITES_LEGEND_30 -> {
                    currentVal = favoritesCount.toLong().coerceAtLeast(0L)
                    label = "${currentVal.coerceAtMost(ach.targetValue)} / ${ach.targetValue} favoritas"
                }
                RioAchievementId.PLAYLIST_ARCHITECT,
                RioAchievementId.PLAYLIST_MASTER,
                RioAchievementId.PLAYLIST_ARCHITECT_10 -> {
                    currentVal = playlistsCount.toLong().coerceAtLeast(0L)
                    label = "${currentVal.coerceAtMost(ach.targetValue)} / ${ach.targetValue} playlists"
                }
                RioAchievementId.ALL_TIME_3H,
                RioAchievementId.ALL_TIME_10H,
                RioAchievementId.ALL_TIME_25H,
                RioAchievementId.ALL_TIME_50H,
                RioAchievementId.ALL_TIME_100H,
                RioAchievementId.ALL_TIME_200H -> {
                    currentVal = allTimeMs
                    label = "${formatHoursMinutes(allTimeMs)} / ${formatHoursMinutes(ach.targetValue)} totales"
                }
            }
            val isClaimed = state.claimedIds.contains(ach.name)
            val isUnlocked = isClaimed || currentVal >= ach.targetValue
            val isLevelRequirementMet = isClaimed || currentLevel >= ach.requiredLevel
            val isEquipped = isClaimed && state.equippedBadgeId == ach.name

            RioAchievementProgress(
                achievement = ach,
                currentValue = currentVal.coerceAtMost(ach.targetValue),
                targetValue = ach.targetValue,
                progressLabel = label,
                isUnlocked = isUnlocked,
                isLevelRequirementMet = isLevelRequirementMet,
                isClaimed = isClaimed,
                isEquipped = isEquipped
            )
        }
    }

    /**
     * Claims an unlocked achievement whose RPG level tier has been reached, awarding its EXP
     * and auto-equipping its badge if none is equipped.
     */
    fun claimAchievement(
        context: Context,
        achievement: RioAchievementId,
        isCurrentlyUnlocked: Boolean
    ): Boolean {
        val cur = ensureLoaded(context)
        val currentLevel = computeRpgProgress(cur.claimedBonusXp).level
        if (!isCurrentlyUnlocked || currentLevel < achievement.requiredLevel || cur.claimedIds.contains(achievement.name)) {
            return false
        }
        val newClaimed = cur.claimedIds + achievement.name
        val newBonusXp = newClaimed.sumOf { id ->
            RioAchievementId.entries.firstOrNull { it.name == id }?.rewardXp?.toLong() ?: 0L
        }
        val newEquipped = cur.equippedBadgeId ?: achievement.name
        val updated = RioAchievementsState(
            claimedBonusXp = newBonusXp,
            claimedIds = newClaimed,
            equippedBadgeId = newEquipped,
            notifiedIds = cur.notifiedIds + achievement.name
        )
        _state.value = updated
        persist(context, updated)
        return true
    }

    /**
     * Returns newly unlocked, claimable-at-current-level achievements that haven't shown the Steam-style popup yet.
     */
    fun findNewlyUnlockedToNotify(
        progressList: List<RioAchievementProgress>,
        notifiedIds: Set<String>
    ): List<RioAchievementId> {
        return progressList
            .filter { it.isClaimableNow && !notifiedIds.contains(it.achievement.name) }
            .map { it.achievement }
    }

    fun markAchievementsNotified(context: Context, achievements: Collection<RioAchievementId>) {
        if (achievements.isEmpty()) return
        val cur = ensureLoaded(context)
        val addNames = achievements.map { it.name }
        if (cur.notifiedIds.containsAll(addNames)) return
        val updated = cur.copy(notifiedIds = cur.notifiedIds + addNames)
        _state.value = updated
        persist(context, updated)
    }

    fun toggleEquipBadge(context: Context, achievement: RioAchievementId) {
        val cur = ensureLoaded(context)
        if (!cur.claimedIds.contains(achievement.name)) return
        val newEquipped = if (cur.equippedBadgeId == achievement.name) null else achievement.name
        val updated = cur.copy(equippedBadgeId = newEquipped)
        _state.value = updated
        persist(context, updated)
    }

    private fun persist(context: Context, st: RioAchievementsState) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_BONUS_XP, st.claimedBonusXp)
            .putStringSet(KEY_CLAIMED, st.claimedIds)
            .putString(KEY_EQUIPPED_BADGE, st.equippedBadgeId ?: "")
            .putStringSet(KEY_NOTIFIED, st.notifiedIds)
            .apply()
    }

    fun formatHoursMinutes(ms: Long): String {
        val safeMs = ms.coerceAtLeast(0L)
        val totalMin = safeMs / 60_000L
        val hrs = totalMin / 60L
        val mins = totalMin % 60L
        return when {
            hrs > 0L && mins > 0L -> "${hrs}h ${mins}m"
            hrs > 0L -> "${hrs}h"
            else -> "${mins}m"
        }
    }
}
