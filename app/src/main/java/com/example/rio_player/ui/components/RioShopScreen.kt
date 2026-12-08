package com.example.rio_player.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import com.example.rio_player.data.UserProfileManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.R
import com.example.rio_player.data.ListeningStatsSnapshot
import com.example.rio_player.data.LyricsStore
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.RIO_RPG_LEVEL_TIERS
import com.example.rio_player.data.RewardedAdManager
import com.example.rio_player.data.RioAchievementProgress
import com.example.rio_player.data.RioAchievementsManager
import com.example.rio_player.data.RioRpgProgress
import com.example.rio_player.data.findActivity
import com.example.rio_player.player.AppThemeIconManager
import com.example.rio_player.player.PinnedAppIconOption
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.launch

data class ShopVinylEntry(
    val name: String,
    val subtitle: String,
    val badgeLabel: String,
    val category: String,
    val accentColor: Color
)

val SHOP_VINYL_ITEMS = listOf(
    // Colección Mich Dev 💜
    ShopVinylEntry("Fiesta Estelar", "Vinilo púrpura de tablero • Dados y estrellas", "PARTY STAR LP", "MICHX", Color(0xFFFFD54F)),
    ShopVinylEntry("Disco de Oro 24K", "Edición dorada 24K de colección", "GOLD 24K LP", "MICHX", Color(0xFFFFD54F)),
    ShopVinylEntry("Holográfico Prisma", "Brillo iridiscente multicolor", "PRISM HOLO LP", "MICHX", Color(0xFF00E5FF)),
    ShopVinylEntry("Galaxia Splatter", "Salpicado cósmico neón", "GALAXY SPLATTER", "MICHX", Color(0xFFFF2E97)),
    ShopVinylEntry("Púrpura Translúcido", "Prensado violeta cristalino", "ULTRAVIOLET LP", "MICHX", Color(0xFFE040FB)),
    ShopVinylEntry("Clásico Obsidiana", "Vinilo negro brillante • Aro neón", "OBSIDIAN LP", "MICHX", Color(0xFFD500F9)),
    ShopVinylEntry("Blanco Perla", "Vinilo marfil edición limitada", "PEARL WHITE LP", "MICHX", Color(0xFFE1BEE7)),
    ShopVinylEntry("Vinilo 8-Bit Pixel", "Disco y mapache pixel art retro", "8-BIT PIXEL LP", "MICHX", Color(0xFF00E5FF)),
    // Colección Kris Dev 🦦
    ShopVinylEntry("Código Ciberazul", "Lluvia de datos en azul neón cristalino", "CYBER CODE LP", "KRIX", Color(0xFF00F0FF)),
    ShopVinylEntry("Aurora Ártica", "Olas iridiscentes azul glaciar y zafiro", "ARCTIC AURORA", "KRIX", Color(0xFF80F0FF)),
    ShopVinylEntry("Reactor Arc Azul", "Núcleo eléctrico plasma azul sobrecargado", "ARC REACTOR LP", "KRIX", Color(0xFF00D4FF)),
    ShopVinylEntry("Circuito Ciber-PCB", "Edición titanio con pistas azul neón", "CYBER PCB LP", "KRIX", Color(0xFF7CE8FF)),
    ShopVinylEntry("Nebulosa Abisal", "Salpicado galáctico cian neón y zafiro", "ABYSS NEBULA", "KRIX", Color(0xFF00E5FF)),
    ShopVinylEntry("Cobalto Neón", "Vinilo obsidiana • Aro azul neón eléctrico", "CYBER BLUE LP", "KRIX", Color(0xFF1A75FF)),
    ShopVinylEntry("Nutria 8-Bit Azul", "Disco y nutria azul neón en pixel art retro", "8-BIT BLUE LP", "KRIX", Color(0xFF00D4FF)),
    // Colección Tito Dev 🌸
    ShopVinylEntry("Sakura Estelar", "Vinilo rosa sakura con constelaciones y brillo perlado", "SAKURA STAR LP", "TITOX", Color(0xFFFFA6C9)),
    ShopVinylEntry("Cuarzo Rosa Cristal", "Prensado translúcido cuarzo rosa con destellos diamante", "ROSE QUARTZ LP", "TITOX", Color(0xFFFFC1DC)),
    ShopVinylEntry("Nebulosa Algodón", "Salpicado pastel algodón de azúcar, lavanda y cielo", "COTTON NEBULA", "TITOX", Color(0xFFD1B3FF)),
    ShopVinylEntry("Fresa y Crema", "Remolino vintage marmoleado crema vainilla y fresa", "BERRY CREAM LP", "TITOX", Color(0xFFFFB3C6)),
    ShopVinylEntry("Oro Rosa Perla", "Edición metalizada oro rosa satinado con halo champán", "ROSE GOLD LP", "TITOX", Color(0xFFFFD3B6)),
    ShopVinylEntry("Aurora Pastel", "Olas iridiscentes rosa bebé, durazno y menta suave", "PASTEL AURORA", "TITOX", Color(0xFFB2F2E8)),
    ShopVinylEntry("Panda 8-Bit Rosa", "Disco y panda rojo rosa pastel en pixel art retro", "8-BIT PINK LP", "TITOX", Color(0xFFFFA6C9))
)

data class ShopAppIconEntry(
    val name: String,
    val description: String,
    val badgeLabel: String,
    @param:DrawableRes val iconRes: Int,
    val accentColor: Color,
    val requiresAds: Boolean = true,
    val pinnedOption: PinnedAppIconOption? = null
)

val SHOP_APP_ICON_ITEMS = listOf(
    ShopAppIconEntry(
        name = "Nutria Azul Neón 🦦",
        description = "Ícono oficial KriX de nutria azul eléctrica",
        badgeLabel = "KRIX",
        iconRes = R.drawable.logo_nut_player_blue,
        accentColor = Color(0xFF00D4FF),
        requiresAds = true,
        pinnedOption = PinnedAppIconOption.NUTRIA_BLUE
    ),
    ShopAppIconEntry(
        name = "Nutria River 🦦",
        description = "Recompensa Nivel 5 RPG • Fijo al cambiar tema y en los vinilos",
        badgeLabel = "NIVEL 5",
        iconRes = R.drawable.logo_nut_player,
        accentColor = Color(0xFFFF8A3D),
        requiresAds = false,
        pinnedOption = PinnedAppIconOption.NUTRIA_RIVER
    ),
    ShopAppIconEntry(
        name = "Riolu Aura 💙",
        description = "Ícono de aura de combate azul eléctrico",
        badgeLabel = "KRIX",
        iconRes = R.drawable.logo_rio_player,
        accentColor = Color(0xFF29B6F6),
        requiresAds = true,
        pinnedOption = PinnedAppIconOption.RIOLU_AURA
    ),
    ShopAppIconEntry(
        name = "Zorro Flame 🦊",
        description = "Ícono ardiente KriX del zorro flameante",
        badgeLabel = "KRIX",
        iconRes = R.drawable.logo_fox_player,
        accentColor = Color(0xFFFF5722),
        requiresAds = true,
        pinnedOption = PinnedAppIconOption.FOX_FLAME
    ),
    ShopAppIconEntry(
        name = "Mapache Neón Verde 🦝",
        description = "Recompensa Especial Nivel 15 • Fijo al cambiar tema y en los vinilos",
        badgeLabel = "NIVEL 15",
        iconRes = R.drawable.logo_mich_player,
        accentColor = Color(0xFF76FF03),
        requiresAds = false,
        pinnedOption = PinnedAppIconOption.MICHX_GREEN
    ),
    ShopAppIconEntry(
        name = "Mapache Neón Púrpura 💜",
        description = "Ícono MichX edición violeta y neón ultravioleta",
        badgeLabel = "MICHX",
        iconRes = R.drawable.logo_mich_player_purple,
        accentColor = Color(0xFFD500F9),
        requiresAds = true,
        pinnedOption = PinnedAppIconOption.MICHX_PURPLE
    ),
    ShopAppIconEntry(
        name = "Mapache Monocromo B&W 🦝",
        description = "Ícono MichX minimalista en blanco y negro",
        badgeLabel = "MICHX",
        iconRes = R.drawable.logo_mich_player_bw,
        accentColor = Color(0xFFE0E0E0),
        requiresAds = true,
        pinnedOption = PinnedAppIconOption.MICHX_BW
    ),
    ShopAppIconEntry(
        name = "Panda Rojo TitoX 🐾",
        description = "Ícono exclusivo TitoX inspirado en el panda rojo",
        badgeLabel = "TITOX",
        iconRes = R.drawable.logo_tito_player,
        accentColor = Color(0xFFFF7043),
        requiresAds = true,
        pinnedOption = PinnedAppIconOption.TITOX_PANDA
    ),
    ShopAppIconEntry(
        name = "Panda Rojo Rosa 🌸",
        description = "Ícono pastel sakura del panda rojo Tito Edición Estelar",
        badgeLabel = "TITOX",
        iconRes = R.drawable.logo_tito_player_pink,
        accentColor = Color(0xFFFFA6C9),
        requiresAds = true,
        pinnedOption = PinnedAppIconOption.TITOX_PINK
    ),
    ShopAppIconEntry(
        name = "AngX Deltarune ♠️",
        description = "Ícono temático AngX de estética oscura retro",
        badgeLabel = "ANGX",
        iconRes = R.drawable.logo_angx_deltarune,
        accentColor = Color(0xFF7C4DFF),
        requiresAds = true,
        pinnedOption = PinnedAppIconOption.ANGX_DELTARUNE
    )
)

data class ShopAvatarEntry(
    val emoji: String,
    val name: String,
    val description: String,
    val badgeLabel: String,
    val accentColor: Color,
    val requiredLevel: Int = UserProfileManager.getRequiredLevelForAvatar(emoji)
)

val SHOP_AVATAR_ITEMS = listOf(
    ShopAvatarEntry("🎵", "Nota Maestra", "Emblema inicial (Rio Nv.1)", "AVATAR PERFIL", Color(0xFF7C4DFF)),
    ShopAvatarEntry("🎧", "Melómano Pro", "Audífonos de estudio (Rio Nv.2)", "AVATAR PERFIL", Color(0xFF00E5FF)),
    ShopAvatarEntry("⚡", "Alto Voltaje", "Energía eléctrica (Rio Nv.3)", "AVATAR PERFIL", Color(0xFFFFD600)),
    ShopAvatarEntry("🦊", "Zorro Nocturno", "Ágil e intenso (Rio Nv.4)", "AVATAR PERFIL", Color(0xFFFF6D00)),
    ShopAvatarEntry("🚀", "Viajero Espacial", "Ritmo cósmico (Rio Nv.5)", "AVATAR PERFIL", Color(0xFF448AFF)),
    ShopAvatarEntry("🦦", "Nutria River", "Emblema Guardián (Rio Nv.6)", "AVATAR PERFIL", Color(0xFF00B4DB)),
    ShopAvatarEntry("🐱", "Gato Chill", "Modo relajado (Rio Nv.7)", "AVATAR PERFIL", Color(0xFFFF80AB)),
    ShopAvatarEntry("🎛️", "Maestro Compás", "Consola de estudio (Rio Nv.8)", "AVATAR PERFIL", Color(0xFF00E676)),
    ShopAvatarEntry("👾", "Pixel Arcade", "Espíritu retro 8-bit (Rio Nv.9)", "AVATAR PERFIL", Color(0xFF1DE9B6)),
    ShopAvatarEntry("✨", "Virtuoso Estelar", "Destellos cósmicos (Rio Nv.10)", "AVATAR PERFIL", Color(0xFFFFD54F)),
    ShopAvatarEntry("🎮", "Jugador Retro", "Mando gamer clásico (Rio Nv.11)", "AVATAR PERFIL", Color(0xFFE040FB)),
    ShopAvatarEntry("🔥", "Fuego Total", "Playlists encendidas (Rio Nv.12)", "AVATAR PERFIL", Color(0xFFFF5252)),
    ShopAvatarEntry("👑", "Corona Real", "Realeza musical (Rio Nv.14)", "AVATAR PERFIL", Color(0xFFFFD54F)),
    ShopAvatarEntry("🦝", "MichX Verde", "Insignia Leyenda (Rio Nv.15)", "AVATAR PERFIL", Color(0xFF76FF03))
)

data class ShopRewardEntry(
    val title: String,
    val description: String,
    val badge: String,
    val icon: ImageVector,
    val accentColor: Color
)

val SHOP_REWARD_ITEMS = listOf(
    ShopRewardEntry(
        title = "Avatares Personalizados 🖼️",
        description = "Usa tus propias fotos y GIFs animados como foto de perfil con recorte personalizado",
        badge = "PERSONALIZACIÓN",
        icon = Icons.Default.AccountCircle,
        accentColor = Color(0xFFE040FB)
    ),
    ShopRewardEntry(
        title = "Clima en Barra Superior 🌤️",
        description = "Reemplaza la hora por el clima en vivo (Rio Nv. 13). Cámbialo en Ajustes > Personalización > Barra superior y clima",
        badge = "RIO NV. 13",
        icon = Icons.Default.AutoAwesome,
        accentColor = Color(0xFF38BDF8)
    ),
    ShopRewardEntry(
        title = "Estado de Red en Barra Superior 📡",
        description = "Muestra tu estado de red en la barra superior (Rio Nv. 18). Cámbialo en Ajustes > Personalización > Barra superior y clima",
        badge = "RIO NV. 18",
        icon = Icons.Default.AutoAwesome,
        accentColor = Color(0xFF00E5FF)
    ),
    ShopRewardEntry("Insignia Melómano Navideño 🎄", "Escucha más de 1 hora de música en Diciembre", "LOGRO ESPECIAL", Icons.Default.Park, Color(0xFFFF5252)),
    ShopRewardEntry("Coleccionista de Temas 🎨", "Desbloquea 3 temas en la tienda", "RECOMPENSA", Icons.Default.Palette, Color(0xFF00E5FF)),
    ShopRewardEntry("Perfiles de Ecualizador Pro 🎛️", "Perfiles exclusivos calibrados para audífonos", "EXCLUSIVO", Icons.Default.Album, Color(0xFFFFD54F))
)

const val RIO_SHOP_TAB_RECOMMENDED = 0
private const val TAB_RECOMMENDED = RIO_SHOP_TAB_RECOMMENDED
private const val TAB_THEMES = 1
private const val TAB_VINYLS = 2
private const val TAB_APP_ICONS = 3
private const val TAB_AVATARS = 4

@DrawableRes
private fun themeLogoRes(theme: PlayerThemeOption): Int? = when {
    theme == PlayerThemeOption.KRIX_OTTER_BLUE || theme == PlayerThemeOption.DEV_KRIS -> R.drawable.logo_nut_player_blue
    theme == PlayerThemeOption.KRIX_RIOLU -> R.drawable.logo_rio_player
    theme == PlayerThemeOption.KRIX_OTTER -> R.drawable.logo_nut_player
    theme == PlayerThemeOption.MICHX_NEON_PURPLE || theme == PlayerThemeOption.DEV_MICH -> R.drawable.logo_mich_player_purple
    theme == PlayerThemeOption.MICHX_MONOCHROME -> R.drawable.logo_mich_player_bw
    theme.themeCategory == "MICHX" -> R.drawable.logo_mich_player
    theme == PlayerThemeOption.KRIX_FOX -> R.drawable.logo_fox_player
    theme == PlayerThemeOption.TITOX_RED_PANDA -> R.drawable.logo_tito_player
    theme == PlayerThemeOption.DEV_TITO -> R.drawable.logo_tito_player_pink
    theme == PlayerThemeOption.DEV_JOEL -> R.drawable.logo_joel_player
    theme == PlayerThemeOption.ANGX_DELTARUNE || theme.themeCategory == "ANGX" -> R.drawable.logo_angx_deltarune
    else -> null
}

/**
 * Pantalla Dedicada Rio Shop 🛒💎
 * Pestaña inicial de Recomendados + catálogo completo de Temas, Vinilos, Íconos de App, Avatares de Perfil y Premios.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RioShopScreen(
    currentTheme: PlayerThemeOption,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    statsSnapshot: ListeningStatsSnapshot = ListeningStatsSnapshot(),
    playlistsCount: Int = 0,
    favoritesCount: Int = 0,
    initialTab: Int = RIO_SHOP_TAB_RECOMMENDED,
    onApplyTheme: (PlayerThemeOption) -> Unit = {},
    onOpenAchievementsScreen: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val customization = currentTheme.getCustomization()
    remember(context) {
        RioAchievementsManager.ensureLoaded(context)
        AppThemeIconManager.ensurePinnedIconLoaded(context)
        true
    }
    val achievementsState by RioAchievementsManager.state.collectAsState()
    val pinnedIcon by AppThemeIconManager.pinnedIconState.collectAsState()
    val liveLyricsCount by LyricsStore.customLyricsCount.collectAsState()
    LaunchedEffect(context) {
        RioAchievementsManager.ensureLoaded(context)
        AppThemeIconManager.ensurePinnedIconLoaded(context)
        LyricsStore.getCustomLyricsSavedCount(context)
    }
    val stateStore = remember(context) { com.example.rio_player.data.PlaybackStateStore(context) }
    val customLyricsCount = maxOf(liveLyricsCount, remember(context, achievementsState) {
        LyricsStore.getCustomLyricsSavedCount(context)
    })
    val downloadedSongsCount = remember(context, achievementsState) {
        com.example.rio_player.data.DownloaderTasteProfileStore.getInstance(context).getDownloadedTrackCount()
    }
    val hasIncreasedSpeed = remember(context, achievementsState) { stateStore.hasIncreasedPlaybackSpeed() }
    val hasDecreasedSpeed = remember(context, achievementsState) { stateStore.hasDecreasedPlaybackSpeed() }
    val liveSharedSong by com.example.rio_player.data.PlaybackStateStore.sharedSongFlow.collectAsState()
    val hasSharedSong = liveSharedSong || remember(context, achievementsState) { stateStore.hasSharedSong() }
    val livePlayedTopSongOnDec31 by com.example.rio_player.data.PlaybackStateStore.playedTopSongOnDec31Flow.collectAsState()
    val hasPlayedTopSongOnDec31 = livePlayedTopSongOnDec31 || remember(context, achievementsState) { stateStore.hasPlayedTopSongOnDec31() }
    val liveReportedBug by com.example.rio_player.data.PlaybackStateStore.reportedBugFlow.collectAsState()
    val hasReportedBug = liveReportedBug || remember(context, achievementsState) { stateStore.hasReportedBug() }
    val liveFoundPirateToken by com.example.rio_player.data.PlaybackStateStore.pirateTokenFoundFlow.collectAsState()
    val hasFoundPirateToken = liveFoundPirateToken || remember(context, achievementsState) { stateStore.hasFoundPirateToken() }
    val liveOpenedWrapped by com.example.rio_player.data.PlaybackStateStore.wrappedOpenedFlow.collectAsState()
    val hasOpenedWrapped = liveOpenedWrapped || remember(context, achievementsState) { stateStore.hasOpenedWrapped() }
    val livePausedAtTwelve by com.example.rio_player.data.PlaybackStateStore.pausedAtTwelveFlow.collectAsState()
    val hasPausedAtTwelve = livePausedAtTwelve || remember(context, achievementsState) { stateStore.hasPausedAtTwelve() }
    val liveListenedFinalHours by com.example.rio_player.data.PlaybackStateStore.finalHoursListenedFlow.collectAsState()
    val hasListenedFinalHours = liveListenedFinalHours || remember(context, achievementsState) { stateStore.hasListenedFinalHours() }
    val liveWatchedAd by com.example.rio_player.data.PlaybackStateStore.adWatchedFlow.collectAsState()
    val hasWatchedAd = liveWatchedAd || remember(context, achievementsState) { stateStore.hasWatchedAd() }
    val liveUnlockedMysteryMode by com.example.rio_player.data.PlaybackStateStore.mysteryModeUnlockedFlow.collectAsState()
    val hasUnlockedMysteryMode = liveUnlockedMysteryMode || remember(context, achievementsState) { stateStore.hasUnlockedMysteryMode() }
    val liveUsedMysteryInPlaylistOrFolder by com.example.rio_player.data.PlaybackStateStore.usedMysteryInPlaylistOrFolderFlow.collectAsState()
    val hasUsedMysteryInPlaylistOrFolder = liveUsedMysteryInPlaylistOrFolder || remember(context, achievementsState) { stateStore.hasUsedMysteryInPlaylistOrFolder() }
    val liveChangedUsername by com.example.rio_player.data.PlaybackStateStore.usernameChangedFlow.collectAsState()
    val hasChangedUsername = liveChangedUsername || remember(context, achievementsState) { stateStore.hasChangedUsername() }
    val liveListenedMexicoIndependence by com.example.rio_player.data.PlaybackStateStore.mexicoIndependenceListenedFlow.collectAsState()
    val hasListenedMexicoIndependence = liveListenedMexicoIndependence || remember(context, achievementsState) { stateStore.hasListenedMexicoIndependence() }
    val liveShakenToChangeSong by com.example.rio_player.data.PlaybackStateStore.shakenToChangeSongFlow.collectAsState()
    val hasShakenToChangeSong = liveShakenToChangeSong || remember(context, achievementsState) { stateStore.hasShakenToChangeSong() }
    val liveSearchedOnlyF by com.example.rio_player.data.PlaybackStateStore.searchedOnlyFFlow.collectAsState()
    val hasSearchedOnlyF = liveSearchedOnlyF || remember(context, achievementsState) { stateStore.hasSearchedOnlyF() }
    val liveCheckedUpdateUpToDate by com.example.rio_player.data.PlaybackStateStore.checkedUpdateUpToDateFlow.collectAsState()
    val hasCheckedUpdateUpToDate = liveCheckedUpdateUpToDate || remember(context, achievementsState) { stateStore.hasCheckedUpdateUpToDate() }
    val achievementProgressList = remember(statsSnapshot, playlistsCount, favoritesCount, customLyricsCount, downloadedSongsCount, hasIncreasedSpeed, hasDecreasedSpeed, hasSharedSong, hasPlayedTopSongOnDec31, hasReportedBug, hasFoundPirateToken, hasOpenedWrapped, hasPausedAtTwelve, hasListenedFinalHours, hasWatchedAd, hasUnlockedMysteryMode, hasUsedMysteryInPlaylistOrFolder, hasChangedUsername, hasListenedMexicoIndependence, hasShakenToChangeSong, hasSearchedOnlyF, hasCheckedUpdateUpToDate, achievementsState) {
        RioAchievementsManager.evaluateAll(
            snapshot = statsSnapshot,
            playlistsCount = playlistsCount,
            customLyricsCount = customLyricsCount,
            state = achievementsState,
            favoritesCount = favoritesCount,
            downloadedSongsCount = downloadedSongsCount,
            hasIncreasedSpeed = hasIncreasedSpeed,
            hasDecreasedSpeed = hasDecreasedSpeed,
            hasSharedSong = hasSharedSong,
            hasPlayedTopSongOnDec31 = hasPlayedTopSongOnDec31,
            hasReportedBug = hasReportedBug,
            hasFoundPirateToken = hasFoundPirateToken,
            hasOpenedWrapped = hasOpenedWrapped,
            hasPausedAtTwelve = hasPausedAtTwelve,
            hasListenedFinalHours = hasListenedFinalHours,
            hasWatchedAd = hasWatchedAd,
            hasUnlockedMysteryMode = hasUnlockedMysteryMode,
            hasUsedMysteryInPlaylistOrFolder = hasUsedMysteryInPlaylistOrFolder,
            hasChangedUsername = hasChangedUsername,
            hasListenedMexicoIndependence = hasListenedMexicoIndependence,
            hasShakenToChangeSong = hasShakenToChangeSong,
            hasSearchedOnlyF = hasSearchedOnlyF,
            hasCheckedUpdateUpToDate = hasCheckedUpdateUpToDate
        )
    }
    val claimableCount = remember(achievementProgressList) {
        achievementProgressList.count { it.isClaimableNow }
    }
    val rpgProgress = remember(achievementsState.claimedBonusXp) {
        RioAchievementsManager.computeRpgProgress(
            claimedBonusXp = achievementsState.claimedBonusXp
        )
    }
    val pinnedAppIconId = pinnedIcon?.name
    val adThemes = remember { PlayerThemeOption.entries.filter { it.requiresAds } }
    val featuredThemes = remember(adThemes) { adThemes.take(5) }
    val featuredIcons = remember {
        listOf(
            SHOP_APP_ICON_ITEMS[1], // Nutria River (Nivel 5 RPG!)
            SHOP_APP_ICON_ITEMS[4], // Mapache Neón Verde (Nivel 10 Especial!)
            SHOP_APP_ICON_ITEMS[0], // Nutria Azul Neón
            SHOP_APP_ICON_ITEMS[2], // Riolu Aura
            SHOP_APP_ICON_ITEMS[5], // Mapache Neón Púrpura
            SHOP_APP_ICON_ITEMS[9]  // AngX Deltarune
        )
    }
    val featuredVinyls = remember {
        listOf(
            SHOP_VINYL_ITEMS[15], // Sakura Estelar (Tito Dev)
            SHOP_VINYL_ITEMS[1],  // Disco de Oro 24K
            SHOP_VINYL_ITEMS[8],  // Código Ciberazul
            SHOP_VINYL_ITEMS[19], // Oro Rosa Perla (Tito Dev)
            SHOP_VINYL_ITEMS[2]   // Holográfico Prisma
        )
    }
    val iconRows = remember { SHOP_APP_ICON_ITEMS.chunked(2) }
    val avatarRows = remember { SHOP_AVATAR_ITEMS.chunked(2) }

    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(TAB_RECOMMENDED, TAB_AVATARS)) }
    val tabRowScrollState = rememberScrollState()
    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(TAB_RECOMMENDED, TAB_AVATARS)
    }
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val isTempAdminUnlocked = remember { stateStore.isTempAdminThemesUnlocked() }
    val isTempAdminIconsUnlocked = remember { stateStore.isTempAdminIconsUnlocked() }
    var activeIconCelebration by remember { androidx.compose.runtime.mutableStateOf<RewardCelebrationEvent?>(null) }

    val unlockedAdThemes by PlaybackStateStore.unlockedAdThemesFlow.collectAsState()
    val themeAdProgressMap by PlaybackStateStore.themeAdProgressFlow.collectAsState()
    val unlockedAdIcons by PlaybackStateStore.unlockedAdIconsFlow.collectAsState()
    val isAdReady by RewardedAdManager.isAdReady.collectAsState()
    val isAdLoading by RewardedAdManager.isLoading.collectAsState()

    LaunchedEffect(context, adThemes) {
        stateStore.getUnlockedAdThemes()
        stateStore.getThemeAdProgressMap(adThemes.map { it.name })
        stateStore.getUnlockedAdIcons()
        RewardedAdManager.preload(context)
    }

    val showSnackbarMessage: (String) -> Unit = remember(snackbarHostState, coroutineScope) {
        { msg ->
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = msg,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    val showComingSoon: (String) -> Unit = remember(showSnackbarMessage) {
        { itemName ->
            showSnackbarMessage("🔒 \"$itemName\" llegará próximamente a Rio Shop")
        }
    }

    val handleAdThemeClick: (PlayerThemeOption) -> Unit = { adTheme ->
        val isUnlocked = unlockedAdThemes.contains(adTheme.name) || isTempAdminUnlocked
        if (isUnlocked) {
            if (currentTheme == adTheme) {
                showSnackbarMessage("✅ Ya tienes aplicado el tema ${adTheme.title}")
            } else {
                onApplyTheme(adTheme)
            }
        } else {
            val activity = context.findActivity()
            if (activity == null) {
                showSnackbarMessage("⚠️ No se pudo abrir el anuncio en este momento.")
            } else {
                if (!isAdReady) {
                    showSnackbarMessage("⏳ Cargando anuncio recompensado...")
                }
                RewardedAdManager.showRewardedAd(
                    activity = activity,
                    onRewardEarned = {
                        val newCount = stateStore.recordThemeAdWatched(adTheme.name)
                        if (newCount >= PlaybackStateStore.ADS_REQUIRED_FOR_THEME) {
                            activeIconCelebration = RewardCelebrationFactory.forAdThemeUnlocked(adTheme)
                        } else {
                            val remaining = PlaybackStateStore.ADS_REQUIRED_FOR_THEME - newCount
                            showSnackbarMessage("🎬 Progreso: $newCount/${PlaybackStateStore.ADS_REQUIRED_FOR_THEME} anuncios para ${adTheme.title} (faltan $remaining)")
                        }
                    },
                    onDismissedWithoutReward = {
                        showSnackbarMessage("⚠️ Debes ver el anuncio completo para sumar progreso.")
                    },
                    onError = { errorMsg ->
                        showSnackbarMessage("⚠️ $errorMsg")
                    }
                )
            }
        }
    }

    val handleAppIconClick: (ShopAppIconEntry) -> Unit = { appIcon ->
        val pinnedOpt = appIcon.pinnedOption
        if (pinnedOpt == null) {
            showComingSoon(appIcon.name)
        } else if (appIcon.requiresAds) {
            val isUnlocked = unlockedAdIcons.contains(pinnedOpt.name) || isTempAdminUnlocked || isTempAdminIconsUnlocked
            if (!isUnlocked) {
                val activity = context.findActivity()
                if (activity == null) {
                    showSnackbarMessage("⚠️ No se pudo abrir el anuncio en este momento.")
                } else {
                    if (!isAdReady) {
                        showSnackbarMessage("⏳ Cargando anuncio recompensado...")
                    }
                    RewardedAdManager.showRewardedAd(
                        activity = activity,
                        onRewardEarned = {
                            stateStore.unlockAdIcon(pinnedOpt.name)
                            AppThemeIconManager.applyCustomPinnedIcon(context, pinnedOpt, currentTheme)
                            activeIconCelebration = RewardCelebrationFactory.forPinnedIconEquipped(pinnedOpt)
                        },
                        onDismissedWithoutReward = {
                            showSnackbarMessage("⚠️ Debes ver el anuncio completo para desbloquear ${appIcon.name}.")
                        },
                        onError = { errorMsg ->
                            showSnackbarMessage("⚠️ $errorMsg")
                        }
                    )
                }
            } else if (pinnedAppIconId == pinnedOpt.name) {
                AppThemeIconManager.applyCustomPinnedIcon(context, null, currentTheme)
                showSnackbarMessage("🔄 Ícono y vinilos restaurados al automático según tu tema actual")
            } else {
                AppThemeIconManager.applyCustomPinnedIcon(context, pinnedOpt, currentTheme)
                activeIconCelebration = RewardCelebrationFactory.forPinnedIconEquipped(pinnedOpt)
            }
        } else {
            val isUnlocked = (rpgProgress.level >= pinnedOpt.requiredLevel) || isTempAdminUnlocked || isTempAdminIconsUnlocked
            if (!isUnlocked) {
                val targetTier = RIO_RPG_LEVEL_TIERS.firstOrNull { it.level == pinnedOpt.requiredLevel }
                val xpMissing = ((targetTier?.requiredTotalXp ?: 700L) - rpgProgress.totalXp).coerceAtLeast(0L)
                showSnackbarMessage("🔒 Alcanza el Nivel ${pinnedOpt.requiredLevel} (te faltan $xpMissing XP) para desbloquear ${appIcon.name}")
            } else if (pinnedAppIconId == pinnedOpt.name) {
                AppThemeIconManager.applyCustomPinnedIcon(context, null, currentTheme)
                showSnackbarMessage("🔄 Ícono y vinilos restaurados al automático según tu tema actual")
            } else {
                AppThemeIconManager.applyCustomPinnedIcon(context, pinnedOpt, currentTheme)
                activeIconCelebration = RewardCelebrationFactory.forPinnedIconEquipped(pinnedOpt)
            }
        }
    }

    LaunchedEffect(selectedTab) {
        listState.scrollToItem(0)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = currentTheme.surfaceColor.copy(alpha = 1f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SpecialThemeBackgroundOverlay(theme = currentTheme)

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = currentTheme.surfaceColor.copy(alpha = 0.92f),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = currentTheme.cardContainerColor,
                    contentColor = currentTheme.textColorPrimary,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val iconBgBrush = remember(currentTheme) {
                            Brush.linearGradient(
                                listOf(
                                    currentTheme.primaryColor.copy(alpha = 0.32f),
                                    currentTheme.primaryColor.copy(alpha = 0.12f)
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(iconBgBrush)
                                .border(1.dp, currentTheme.primaryColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Rio Shop",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Catálogo de Recompensas",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = currentTheme.textColorPrimary
                        )
                    }
                },
                actions = {
                    Surface(
                        onClick = { onOpenAchievementsScreen(ACHIEVEMENTS_TAB_LEVELS) },
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFD54F).copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.65f)),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(text = "⭐", fontSize = 13.sp)
                            Text(
                                text = "Rio Nv.${rpgProgress.level} • ${rpgProgress.totalPoints} RP",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = Color(0xFFFFD54F)
                            )
                            if (claimableCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFFF5252)
                                ) {
                                    Text(
                                        text = "$claimableCount",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = currentTheme.cardContainerColor.copy(alpha = 0.96f)
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Horizontally scrollable category pill bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(tabRowScrollState)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShopCategoryChip(
                        label = "Recomendados ✨",
                        isSelected = selectedTab == TAB_RECOMMENDED,
                        theme = currentTheme,
                        onClick = { selectedTab = TAB_RECOMMENDED }
                    )
                    ShopCategoryChip(
                        label = "Temas 🎨",
                        count = adThemes.size,
                        isSelected = selectedTab == TAB_THEMES,
                        theme = currentTheme,
                        onClick = { selectedTab = TAB_THEMES }
                    )
                    ShopCategoryChip(
                        label = "Íconos 📱",
                        count = SHOP_APP_ICON_ITEMS.size,
                        isSelected = selectedTab == TAB_APP_ICONS,
                        theme = currentTheme,
                        onClick = { selectedTab = TAB_APP_ICONS }
                    )
                    ShopCategoryChip(
                        label = "Avatares 👤",
                        count = SHOP_AVATAR_ITEMS.size,
                        isSelected = selectedTab == TAB_AVATARS,
                        theme = currentTheme,
                        onClick = { selectedTab = TAB_AVATARS }
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (selectedTab) {
                        TAB_RECOMMENDED -> {
                            // 1. Hero Spotlight Banner
                            item(key = "hero_banner") {
                                ShopHeroSpotlightBanner(
                                    currentTheme = currentTheme,
                                    onExploreThemes = { selectedTab = TAB_THEMES },
                                    onExploreRewards = { onOpenAchievementsScreen(ACHIEVEMENTS_TAB_QUESTS) }
                                )
                            }

                            // 2. Quick Catalog Summary Tiles
                            item(key = "quick_stats") {
                                ShopCatalogSummaryRow(
                                    currentTheme = currentTheme,
                                    themeCount = adThemes.size,
                                    vinylCount = SHOP_VINYL_ITEMS.size,
                                    iconCount = SHOP_APP_ICON_ITEMS.size,
                                    avatarCount = SHOP_AVATAR_ITEMS.size,
                                    onSelectTab = { selectedTab = it }
                                )
                            }

                            // 3. Featured Themes Carousel
                            item(key = "rec_themes_header") {
                                ShopCarouselHeader(
                                    title = "Temas Recomendados 🎨",
                                    subtitle = "Estilos visuales exclusivos para tu reproductor",
                                    currentTheme = currentTheme,
                                    onSeeAll = { selectedTab = TAB_THEMES }
                                )
                            }
                            item(key = "rec_themes_carousel") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(featuredThemes, key = { it.name }) { adTheme ->
                                        val watchedAds = themeAdProgressMap[adTheme.name] ?: 0
                                        val isUnlocked = unlockedAdThemes.contains(adTheme.name) || isTempAdminUnlocked
                                        FeaturedThemeShowcaseCard(
                                            theme = adTheme,
                                            currentTheme = currentTheme,
                                            watchedAds = watchedAds,
                                            isUnlocked = isUnlocked,
                                            isCurrentTheme = currentTheme == adTheme,
                                            onClick = { handleAdThemeClick(adTheme) }
                                        )
                                    }
                                }
                            }

                            // 4. Popular App Icons Carousel
                            item(key = "rec_icons_header") {
                                ShopCarouselHeader(
                                    title = "Íconos de App Populares 📱",
                                    subtitle = "Nutrias, mapaches, zorros y ediciones especiales",
                                    currentTheme = currentTheme,
                                    onSeeAll = { selectedTab = TAB_APP_ICONS }
                                )
                            }
                            item(key = "rec_icons_carousel") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(featuredIcons, key = { it.name }) { appIcon ->
                                        val pinnedOpt = appIcon.pinnedOption
                                        val isUnlocked = pinnedOpt != null && (
                                            if (appIcon.requiresAds) {
                                                unlockedAdIcons.contains(pinnedOpt.name) || isTempAdminUnlocked || isTempAdminIconsUnlocked
                                            } else {
                                                (rpgProgress.level >= pinnedOpt.requiredLevel) || isTempAdminUnlocked || isTempAdminIconsUnlocked
                                            }
                                        )
                                        val isPinnedActive = pinnedOpt != null && pinnedAppIconId == pinnedOpt.name
                                        FeaturedAppIconShowcaseCard(
                                            appIcon = appIcon,
                                            currentTheme = currentTheme,
                                            isLevelUnlocked = isUnlocked,
                                            isPinnedActive = isPinnedActive,
                                            onClick = { handleAppIconClick(appIcon) }
                                        )
                                    }
                                }
                            }

                            // 6. Direct Shortcut Banner to Standalone Niveles y Logros Window
                            item(key = "rec_achievements_shortcut") {
                                Surface(
                                    onClick = { onOpenAchievementsScreen(ACHIEVEMENTS_TAB_QUESTS) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = currentTheme.cardContainerColor.copy(alpha = 0.92f),
                                    border = BorderStroke(1.2.dp, Color(0xFFFFD54F).copy(alpha = 0.65f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(text = "🏆", fontSize = 26.sp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Rio Niveles y Logros (Rio Nv.${rpgProgress.level})",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = Color(0xFFFFD54F)
                                            )
                                            Text(
                                                text = "Abre la ventana de Logros para subir a Nv.5 (Nutria River 🦦) y Nv.10 (Retro 64-Bit 🎮 + MichX Verde 🦝)",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary
                                            )
                                        }
                                        if (claimableCount > 0) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFFFF3D57),
                                                border = BorderStroke(1.dp, Color(0xFFFFD54F))
                                            ) {
                                                Text(
                                                    text = "$claimableCount",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        TAB_THEMES -> {
                            item(key = "themes_banner") {
                                ShopSectionBanner(
                                    title = "Temas del Reproductor 🎨",
                                    subtitle = "${adThemes.size} temas desbloqueables viendo ${PlaybackStateStore.ADS_REQUIRED_FOR_THEME} anuncios cada uno 🎬" +
                                        if (isAdLoading && !isAdReady) " • Cargando anuncios..." else "",
                                    accentColor = currentTheme.primaryColor,
                                    currentTheme = currentTheme
                                )
                            }
                            items(adThemes, key = { it.name }) { adTheme ->
                                val watchedAds = themeAdProgressMap[adTheme.name] ?: 0
                                val isUnlocked = unlockedAdThemes.contains(adTheme.name) || isTempAdminUnlocked
                                ShopThemeItemCard(
                                    theme = adTheme,
                                    currentTheme = currentTheme,
                                    watchedAds = watchedAds,
                                    isUnlocked = isUnlocked,
                                    isCurrentTheme = currentTheme == adTheme,
                                    onClick = { handleAdThemeClick(adTheme) }
                                )
                            }
                        }

                        TAB_VINYLS -> {
                            item(key = "vinyls_banner") {
                                ShopSectionBanner(
                                    title = "Colección de Vinilos 💿",
                                    subtitle = "${SHOP_VINYL_ITEMS.size} diseños LP de MichX, KriX y TitoX • Próximamente",
                                    accentColor = Color(0xFF00E5FF),
                                    currentTheme = currentTheme
                                )
                            }
                            items(SHOP_VINYL_ITEMS, key = { it.name }) { vinyl ->
                                ShopVinylItemCard(
                                    vinyl = vinyl,
                                    currentTheme = currentTheme,
                                    onClick = { showComingSoon(vinyl.name) }
                                )
                            }
                        }

                        TAB_APP_ICONS -> {
                            item(key = "icons_banner") {
                                ShopSectionBanner(
                                    title = "Íconos de Aplicación y Vinilos 📱",
                                    subtitle = "1 anuncio por ícono 🎬 • Nv.5 Nutria River y Nv.15 Mapache Verde por RPG • Se mantienen fijos al cambiar tema",
                                    accentColor = Color(0xFFFF8A3D),
                                    currentTheme = currentTheme
                                )
                            }
                            if (pinnedAppIconId != null) {
                                val activePinned = PinnedAppIconOption.entries.firstOrNull { it.name == pinnedAppIconId }
                                item(key = "pinned_icon_active_banner") {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color(0xFF2E7D32).copy(alpha = 0.2f),
                                        border = BorderStroke(1.2.dp, Color(0xFF66BB6A).copy(alpha = 0.7f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Ícono predefinido: ${activePinned?.displayName ?: pinnedAppIconId}",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary
                                                )
                                                Text(
                                                    text = "Se conserva al cambiar de tema y aparece en los vinilos",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                    color = currentTheme.textColorSecondary
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    AppThemeIconManager.applyCustomPinnedIcon(context, null, currentTheme)
                                                    coroutineScope.launch {
                                                        snackbarHostState.currentSnackbarData?.dismiss()
                                                        snackbarHostState.showSnackbar(
                                                            message = "🔄 Ícono y vinilos devueltos a modo automático",
                                                            duration = SnackbarDuration.Short
                                                        )
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text("Automático", fontSize = 11.sp, fontFamily = customization.fontFamily)
                                            }
                                        }
                                    }
                                }
                            }
                            items(iconRows, key = { row -> row.joinToString("|") { it.name } }) { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { appIcon ->
                                        val pinnedOpt = appIcon.pinnedOption
                                        val isUnlocked = pinnedOpt != null && (
                                            if (appIcon.requiresAds) {
                                                unlockedAdIcons.contains(pinnedOpt.name) || isTempAdminUnlocked || isTempAdminIconsUnlocked
                                            } else {
                                                (rpgProgress.level >= pinnedOpt.requiredLevel) || isTempAdminUnlocked || isTempAdminIconsUnlocked
                                            }
                                        )
                                        val isPinnedActive = pinnedOpt != null && pinnedAppIconId == pinnedOpt.name
                                        ShopAppIconGridCard(
                                            appIcon = appIcon,
                                            currentTheme = currentTheme,
                                            isLevelUnlocked = isUnlocked,
                                            isPinnedActive = isPinnedActive,
                                            onClick = { handleAppIconClick(appIcon) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        TAB_AVATARS -> {
                            item(key = "avatars_banner") {
                                ShopSectionBanner(
                                    title = "Avatares de Perfil 👤",
                                    subtitle = "${SHOP_AVATAR_ITEMS.size} avatares rápidos desbloqueables al subir de Rio Nivel 👤",
                                    accentColor = Color(0xFFE040FB),
                                    currentTheme = currentTheme
                                )
                            }
                            items(avatarRows, key = { row -> row.joinToString("|") { it.name } }) { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { avatar ->
                                        val isUnlocked = (rpgProgress.level >= avatar.requiredLevel) || isTempAdminUnlocked || isTempAdminIconsUnlocked
                                        ShopAvatarGridCard(
                                            avatar = avatar,
                                            currentTheme = currentTheme,
                                            currentRpgLevel = rpgProgress.level,
                                            isTempAdminUnlocked = isTempAdminUnlocked,
                                            onClick = {
                                                if (isUnlocked) {
                                                    val profileManager = UserProfileManager(context)
                                                    profileManager.saveUserAvatar(avatar.emoji)
                                                    profileManager.saveUserAvatarUri(null)
                                                    coroutineScope.launch {
                                                        snackbarHostState.currentSnackbarData?.dismiss()
                                                        snackbarHostState.showSnackbar("✅ Avatar \"${avatar.name}\" (${avatar.emoji}) equipado")
                                                    }
                                                } else {
                                                    coroutineScope.launch {
                                                        snackbarHostState.currentSnackbarData?.dismiss()
                                                        snackbarHostState.showSnackbar("🔒 Alcanza el Rio Nivel ${avatar.requiredLevel} para desbloquear a ${avatar.name} (${avatar.emoji})")
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        RewardUnlockCelebrationOverlay(
            event = activeIconCelebration,
            currentTheme = currentTheme,
            onApplyTheme = onApplyTheme,
            onEquipPinnedIcon = { iconOpt ->
                AppThemeIconManager.applyCustomPinnedIcon(context, iconOpt, currentTheme)
            },
            onDismiss = { activeIconCelebration = null }
        )
    }
}
}

// =========================================================================
// REUSABLE SHOP COMPONENTS
// =========================================================================

@Composable
private fun ShopCategoryChip(
    label: String,
    isSelected: Boolean,
    theme: PlayerThemeOption,
    onClick: () -> Unit,
    count: Int? = null,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    val contentColor = if (isSelected) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    } else {
        theme.textColorPrimary
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) theme.primaryColor else theme.cardContainerColor.copy(alpha = 0.92f),
        border = BorderStroke(
            width = if (isSelected) 1.25.dp else 1.dp,
            color = if (isSelected) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.25f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = contentColor,
                maxLines = 1
            )
            if (count != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isSelected) contentColor.copy(alpha = 0.18f)
                            else theme.primaryColor.copy(alpha = 0.18f)
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = if (isSelected) contentColor else theme.primaryColor
                    )
                }
            }
        }
    }
}

@Composable
private fun LockedComingSoonPill(
    accentColor: Color,
    currentTheme: PlayerThemeOption,
    compact: Boolean = false
) {
    val customization = currentTheme.getCustomization()
    Surface(
        color = Color.Black.copy(alpha = 0.48f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(if (compact) 11.dp else 12.dp)
            )
            Text(
                text = "Próximamente",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ShopHeroSpotlightBanner(
    currentTheme: PlayerThemeOption,
    onExploreThemes: () -> Unit,
    onExploreRewards: () -> Unit
) {
    val customization = currentTheme.getCustomization()
    val heroBrush = remember(currentTheme) {
        Brush.linearGradient(
            listOf(
                currentTheme.primaryColor.copy(alpha = 0.34f),
                currentTheme.cardContainerColor,
                Color(0xFFE040FB).copy(alpha = 0.22f)
            )
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.25.dp, currentTheme.primaryColor.copy(alpha = 0.55f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroBrush)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = currentTheme.primaryColor.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "DESTACADO DE TEMPORADA",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                        }
                    }

                    // Stacked preview emblems
                    Box(modifier = Modifier.width(74.dp).height(32.dp)) {
                        HeroMiniEmblem(
                            resId = R.drawable.logo_nut_player_blue,
                            borderColor = Color(0xFF00D4FF),
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                        HeroMiniEmblem(
                            resId = R.drawable.logo_mich_player_purple,
                            borderColor = Color(0xFFD500F9),
                            modifier = Modifier.align(Alignment.Center)
                        )
                        HeroMiniEmblem(
                            resId = R.drawable.logo_rio_player,
                            borderColor = Color(0xFF29B6F6),
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Personaliza Rio Player a tu estilo",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary
                    )
                    Text(
                        text = "Desbloquea temas neón, vinilos de colección, íconos de aplicación y avatares personalizados.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onExploreThemes,
                        shape = RoundedCornerShape(10.dp),
                        color = currentTheme.primaryColor
                    ) {
                        Text(
                            text = "Ver Temas 🎨",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (currentTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }

                    Surface(
                        onClick = onExploreRewards,
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Avatares GIF 🖼️",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMiniEmblem(
    @DrawableRes resId: Int,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .border(1.5.dp, borderColor, CircleShape)
    )
}

@Composable
private fun ShopCatalogSummaryRow(
    currentTheme: PlayerThemeOption,
    themeCount: Int,
    vinylCount: Int,
    iconCount: Int,
    avatarCount: Int,
    onSelectTab: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CatalogStatTile(
            emoji = "🎨",
            count = themeCount,
            label = "Temas",
            accent = currentTheme.primaryColor,
            currentTheme = currentTheme,
            onClick = { onSelectTab(TAB_THEMES) },
            modifier = Modifier.weight(1f)
        )
        CatalogStatTile(
            emoji = "📱",
            count = iconCount,
            label = "Íconos",
            accent = Color(0xFF29B6F6),
            currentTheme = currentTheme,
            onClick = { onSelectTab(TAB_APP_ICONS) },
            modifier = Modifier.weight(1f)
        )
        CatalogStatTile(
            emoji = "👤",
            count = avatarCount,
            label = "Avatares",
            accent = Color(0xFFE040FB),
            currentTheme = currentTheme,
            onClick = { onSelectTab(TAB_AVATARS) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CatalogStatTile(
    emoji: String,
    count: Int,
    label: String,
    accent: Color,
    currentTheme: PlayerThemeOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = currentTheme.getCustomization()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = emoji, fontSize = 18.sp)
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ShopCarouselHeader(
    title: String,
    subtitle: String,
    currentTheme: PlayerThemeOption,
    onSeeAll: () -> Unit
) {
    val customization = currentTheme.getCustomization()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onSeeAll)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Ver todos",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.primaryColor
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = currentTheme.primaryColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ShopSectionBanner(
    title: String,
    subtitle: String,
    accentColor: Color,
    currentTheme: PlayerThemeOption
) {
    val customization = currentTheme.getCustomization()
    val bannerBrush = remember(accentColor, currentTheme) {
        Brush.horizontalGradient(
            listOf(
                accentColor.copy(alpha = 0.22f),
                currentTheme.cardContainerColor
            )
        )
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bannerBrush)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorSecondary
            )
        }
    }
}

// =========================================================================
// FEATURED / RECOMMENDED CAROUSEL CARDS
// =========================================================================

@Composable
private fun FeaturedThemeShowcaseCard(
    theme: PlayerThemeOption,
    currentTheme: PlayerThemeOption,
    watchedAds: Int = 0,
    isUnlocked: Boolean = false,
    isCurrentTheme: Boolean = false,
    onClick: () -> Unit
) {
    val customization = currentTheme.getCustomization()
    val headerBrush = remember(theme) { Brush.linearGradient(theme.gradientColors) }
    val logoRes = remember(theme) { themeLogoRes(theme) }

    Surface(
        onClick = onClick,
        modifier = Modifier.width(164.dp),
        shape = RoundedCornerShape(16.dp),
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.25.dp, theme.primaryColor.copy(alpha = 0.55f))
    ) {
        Column {
            // Visual gradient header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .background(headerBrush)
                    .padding(10.dp)
            ) {
                if (theme.badgeText != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.52f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = theme.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (logoRes != null) {
                    Image(
                        painter = painterResource(id = logoRes),
                        contentDescription = theme.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = theme.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = currentTheme.textColorPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Theme color palette dots
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    theme.gradientColors.take(3).forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(0.75.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        )
                    }
                }

                Surface(
                    color = when {
                        isCurrentTheme -> Color(0xFF2E7D32).copy(alpha = 0.85f)
                        isUnlocked -> theme.primaryColor.copy(alpha = 0.88f)
                        else -> Color.Black.copy(alpha = 0.48f)
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isCurrentTheme) Color(0xFF69F0AE) else theme.primaryColor.copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = when {
                            isCurrentTheme -> "En uso ✅"
                            isUnlocked -> "Aplicar 🎨"
                            else -> "🎬 $watchedAds/${PlaybackStateStore.ADS_REQUIRED_FOR_THEME} anuncios"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = if (isUnlocked && !isCurrentTheme && theme.primaryColor.luminance() > 0.55f) Color.Black else Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedAppIconShowcaseCard(
    appIcon: ShopAppIconEntry,
    currentTheme: PlayerThemeOption,
    onClick: () -> Unit,
    isLevelUnlocked: Boolean = false,
    isPinnedActive: Boolean = false
) {
    val customization = currentTheme.getCustomization()
    val cardBrush = remember(appIcon.accentColor, currentTheme) {
        Brush.verticalGradient(
            listOf(
                appIcon.accentColor.copy(alpha = 0.16f),
                currentTheme.cardContainerColor
            )
        )
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.width(136.dp),
        shape = RoundedCornerShape(16.dp),
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.25.dp, appIcon.accentColor.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color(0xFF101018))
                    .border(1.5.dp, appIcon.accentColor.copy(alpha = 0.85f), RoundedCornerShape(15.dp))
            ) {
                Image(
                    painter = painterResource(id = appIcon.iconRes),
                    contentDescription = appIcon.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Surface(
                color = appIcon.accentColor.copy(alpha = 0.22f),
                shape = RoundedCornerShape(5.dp)
            ) {
                Text(
                    text = appIcon.badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = currentTheme.textColorPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }

            Text(
                text = appIcon.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (appIcon.pinnedOption != null) {
                Surface(
                    color = when {
                        isPinnedActive -> Color(0xFF2E7D32).copy(alpha = 0.85f)
                        isLevelUnlocked -> Color(0xFFFF6D00).copy(alpha = 0.88f)
                        else -> Color.Black.copy(alpha = 0.48f)
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isPinnedActive) Color(0xFF69F0AE) else appIcon.accentColor.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = when {
                            isPinnedActive -> "Activo ✅"
                            isLevelUnlocked -> "Equipar ✨"
                            appIcon.requiresAds -> "🎬 1 anuncio"
                            else -> "🔒 Nivel ${appIcon.pinnedOption.requiredLevel}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else {
                LockedComingSoonPill(
                    accentColor = appIcon.accentColor,
                    currentTheme = currentTheme,
                    compact = true
                )
            }
        }
    }
}

@Composable
private fun FeaturedVinylShowcaseCard(
    vinyl: ShopVinylEntry,
    currentTheme: PlayerThemeOption,
    onClick: () -> Unit
) {
    val customization = currentTheme.getCustomization()
    val cardBrush = remember(vinyl.accentColor, currentTheme) {
        Brush.verticalGradient(
            listOf(
                vinyl.accentColor.copy(alpha = 0.16f),
                currentTheme.cardContainerColor
            )
        )
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.width(148.dp),
        shape = RoundedCornerShape(16.dp),
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.25.dp, vinyl.accentColor.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            MiniVinylDiscVisual(accentColor = vinyl.accentColor, size = 56.dp)

            Surface(
                color = vinyl.accentColor.copy(alpha = 0.22f),
                shape = RoundedCornerShape(5.dp)
            ) {
                Text(
                    text = vinyl.badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = currentTheme.textColorPrimary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }

            Text(
                text = vinyl.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            LockedComingSoonPill(
                accentColor = vinyl.accentColor,
                currentTheme = currentTheme,
                compact = true
            )
        }
    }
}

@Composable
private fun MiniVinylDiscVisual(
    accentColor: Color,
    size: Dp
) {
    val discBrush = remember(accentColor) {
        Brush.radialGradient(
            listOf(
                accentColor.copy(alpha = 0.9f),
                Color(0xFF1A1A26),
                Color(0xFF090910)
            )
        )
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(discBrush)
            .border(1.5.dp, accentColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.66f)
                .clip(CircleShape)
                .border(0.75.dp, accentColor.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(size * 0.32f)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(size * 0.1f)
                        .clip(CircleShape)
                        .background(Color(0xFF0A0A10))
                )
            }
        }
    }
}

// =========================================================================
// FULL CATEGORY CARDS
// =========================================================================

@Composable
private fun ShopThemeItemCard(
    theme: PlayerThemeOption,
    currentTheme: PlayerThemeOption,
    watchedAds: Int = 0,
    isUnlocked: Boolean = false,
    isCurrentTheme: Boolean = false,
    onClick: () -> Unit
) {
    val customization = theme.getCustomization()
    val cardBrush = remember(theme, currentTheme) {
        Brush.horizontalGradient(
            listOf(
                theme.primaryColor.copy(alpha = 0.14f),
                currentTheme.cardContainerColor
            )
        )
    }
    val emblemBrush = remember(theme) { Brush.linearGradient(theme.gradientColors) }
    val logoRes = remember(theme) { themeLogoRes(theme) }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = customization.cardShape,
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.25.dp, theme.primaryColor.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(emblemBrush)
                    .border(1.5.dp, theme.primaryColor.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (logoRes != null) {
                    Image(
                        painter = painterResource(id = logoRes),
                        contentDescription = theme.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (theme.badgeText != null) {
                        Surface(
                            color = theme.primaryColor.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = theme.badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        theme.gradientColors.take(3).forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(0.5.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = theme.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = currentTheme.textColorPrimary
                )

                Text(
                    text = theme.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = currentTheme.textColorSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(7.dp))

                if (!isUnlocked) {
                    LinearProgressIndicator(
                        progress = { (watchedAds.toFloat() / PlaybackStateStore.ADS_REQUIRED_FOR_THEME.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = theme.primaryColor,
                        trackColor = currentTheme.surfaceColor.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Surface(
                    color = when {
                        isCurrentTheme -> Color(0xFF2E7D32).copy(alpha = 0.85f)
                        isUnlocked -> theme.primaryColor.copy(alpha = 0.9f)
                        else -> Color.Black.copy(alpha = 0.48f)
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isCurrentTheme) Color(0xFF69F0AE) else theme.primaryColor.copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = when {
                            isCurrentTheme -> "Tema en uso ✅"
                            isUnlocked -> "Desbloqueado • Aplicar tema 🎨"
                            else -> "🎬 Ver anuncio ($watchedAds/${PlaybackStateStore.ADS_REQUIRED_FOR_THEME})"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = if (isUnlocked && !isCurrentTheme && theme.primaryColor.luminance() > 0.55f) Color.Black else Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ShopVinylItemCard(
    vinyl: ShopVinylEntry,
    currentTheme: PlayerThemeOption,
    onClick: () -> Unit
) {
    val customization = currentTheme.getCustomization()
    val cardBrush = remember(vinyl.accentColor, currentTheme) {
        Brush.horizontalGradient(
            listOf(
                vinyl.accentColor.copy(alpha = 0.14f),
                currentTheme.cardContainerColor
            )
        )
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = customization.cardShape,
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.25.dp, vinyl.accentColor.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniVinylDiscVisual(accentColor = vinyl.accentColor, size = 52.dp)

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = vinyl.accentColor.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            text = vinyl.badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            text = vinyl.category,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = vinyl.accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = vinyl.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = currentTheme.textColorPrimary
                )

                Text(
                    text = vinyl.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = currentTheme.textColorSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(7.dp))

                LockedComingSoonPill(
                    accentColor = vinyl.accentColor,
                    currentTheme = currentTheme
                )
            }
        }
    }
}

@Composable
private fun ShopAppIconGridCard(
    appIcon: ShopAppIconEntry,
    currentTheme: PlayerThemeOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLevelUnlocked: Boolean = false,
    isPinnedActive: Boolean = false
) {
    val customization = currentTheme.getCustomization()
    val cardBrush = remember(appIcon.accentColor, currentTheme) {
        Brush.verticalGradient(
            listOf(
                appIcon.accentColor.copy(alpha = 0.16f),
                currentTheme.cardContainerColor
            )
        )
    }

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.25.dp, appIcon.accentColor.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF101018))
                    .border(1.5.dp, appIcon.accentColor.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = appIcon.iconRes),
                    contentDescription = appIcon.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Surface(
                color = appIcon.accentColor.copy(alpha = 0.22f),
                shape = RoundedCornerShape(5.dp)
            ) {
                Text(
                    text = "ÍCONO • ${appIcon.badgeLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = currentTheme.textColorPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }

            Text(
                text = appIcon.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = appIcon.description,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (appIcon.pinnedOption != null) {
                Surface(
                    color = when {
                        isPinnedActive -> Color(0xFF2E7D32).copy(alpha = 0.88f)
                        isLevelUnlocked -> Color(0xFFFF6D00).copy(alpha = 0.9f)
                        else -> Color.Black.copy(alpha = 0.52f)
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isPinnedActive) Color(0xFF69F0AE) else appIcon.accentColor.copy(alpha = 0.7f)
                    )
                ) {
                    Text(
                        text = when {
                            isPinnedActive -> "Ícono activo ✅"
                            isLevelUnlocked -> "Usar ícono ✨"
                            appIcon.requiresAds -> "🎬 Ver 1 anuncio"
                            else -> "🔒 Nivel ${appIcon.pinnedOption.requiredLevel}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            } else {
                LockedComingSoonPill(
                    accentColor = appIcon.accentColor,
                    currentTheme = currentTheme,
                    compact = true
                )
            }
        }
    }
}

@Composable
private fun ShopAvatarGridCard(
    avatar: ShopAvatarEntry,
    currentTheme: PlayerThemeOption,
    currentRpgLevel: Int,
    isTempAdminUnlocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = currentTheme.getCustomization()
    val isUnlocked = (currentRpgLevel >= avatar.requiredLevel) || isTempAdminUnlocked
    val cardBrush = remember(avatar.accentColor, currentTheme, isUnlocked) {
        Brush.verticalGradient(
            listOf(
                avatar.accentColor.copy(alpha = if (isUnlocked) 0.22f else 0.08f),
                currentTheme.cardContainerColor
            )
        )
    }
    val orbBrush = remember(avatar.accentColor, isUnlocked) {
        Brush.radialGradient(
            listOf(avatar.accentColor.copy(alpha = if (isUnlocked) 0.38f else 0.12f), Color(0xFF101018))
        )
    }

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = currentTheme.cardContainerColor,
        border = BorderStroke(
            1.25.dp,
            if (isUnlocked) avatar.accentColor.copy(alpha = 0.6f) else currentTheme.textColorSecondary.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(orbBrush)
                    .border(
                        1.5.dp,
                        if (isUnlocked) avatar.accentColor.copy(alpha = 0.8f) else currentTheme.textColorSecondary.copy(alpha = 0.25f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = avatar.emoji,
                    fontSize = 27.sp,
                    modifier = Modifier.graphicsLayer { alpha = if (isUnlocked) 1f else 0.42f }
                )
            }

            Text(
                text = avatar.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = if (isUnlocked) currentTheme.textColorPrimary else currentTheme.textColorSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = avatar.description,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = customization.fontFamily
                ),
                color = currentTheme.textColorSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = if (isUnlocked) avatar.accentColor.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.5f),
                border = BorderStroke(
                    1.dp,
                    if (isUnlocked) avatar.accentColor else Color(0xFFFFD54F).copy(alpha = 0.7f)
                )
            ) {
                Text(
                    text = if (isUnlocked) "EQUIPAR 👤" else "NV. ${avatar.requiredLevel} 🔒",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = if (isUnlocked) avatar.accentColor else Color(0xFFFFD54F),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun ShopRewardItemCard(
    reward: ShopRewardEntry,
    currentTheme: PlayerThemeOption,
    onClick: () -> Unit
) {
    val customization = currentTheme.getCustomization()
    val cardBrush = remember(reward.accentColor, currentTheme) {
        Brush.horizontalGradient(
            listOf(
                reward.accentColor.copy(alpha = 0.16f),
                currentTheme.cardContainerColor
            )
        )
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = customization.cardShape,
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.25.dp, reward.accentColor.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(reward.accentColor.copy(alpha = 0.22f))
                    .border(1.25.dp, reward.accentColor.copy(alpha = 0.75f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = reward.icon,
                    contentDescription = null,
                    tint = reward.accentColor,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = reward.accentColor.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text(
                        text = reward.badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = reward.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = currentTheme.textColorPrimary
                )

                Text(
                    text = reward.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = currentTheme.textColorSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(7.dp))

                LockedComingSoonPill(
                    accentColor = reward.accentColor,
                    currentTheme = currentTheme
                )
            }
        }
    }
}
