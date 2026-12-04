package com.example.rio_player.admin

import android.Manifest
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.rio_player.R
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.PerformanceAlertEvent
import com.example.rio_player.data.PerformanceAlertReason
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.ReleaseChangelogEntry
import com.example.rio_player.data.ReleaseInfo
import com.example.rio_player.BuildConfig
import com.example.rio_player.player.AppAlertNotificationHelper
import com.example.rio_player.ui.components.AppUpdateDialog
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.LocalPerformanceController
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.theme.getCustomization

private val ADMIN_ACCESS_PASSWORD = BuildConfig.ADMIN_ACCESS_PASSWORD

private data class ShopVinylEntry(
    val name: String,
    val subtitle: String,
    val badgeLabel: String,
    val category: String,
    val accentColor: Color
)

private val SHOP_VINYL_ITEMS = listOf(
    // Colección Mich Dev
    ShopVinylEntry("Fiesta Estelar", "Vinilo púrpura de tablero • Dados y estrellas", "PARTY STAR LP", "MICHX", Color(0xFFFFD54F)),
    ShopVinylEntry("Disco de Oro 24K", "Edición dorada 24K de colección", "GOLD 24K LP", "MICHX", Color(0xFFFFD54F)),
    ShopVinylEntry("Holográfico Prisma", "Brillo iridiscente multicolor", "PRISM HOLO LP", "MICHX", Color(0xFF00E5FF)),
    ShopVinylEntry("Galaxia Splatter", "Salpicado cósmico neón", "GALAXY SPLATTER", "MICHX", Color(0xFFFF2E97)),
    ShopVinylEntry("Púrpura Translúcido", "Prensado violeta cristalino", "ULTRAVIOLET LP", "MICHX", Color(0xFFE040FB)),
    ShopVinylEntry("Clásico Obsidiana", "Vinilo negro brillante • Aro neón", "OBSIDIAN LP", "MICHX", Color(0xFFD500F9)),
    ShopVinylEntry("Blanco Perla", "Vinilo marfil edición limitada", "PEARL WHITE LP", "MICHX", Color(0xFFE1BEE7)),
    ShopVinylEntry("Vinilo 8-Bit Pixel", "Disco y mapache pixel art retro", "8-BIT PIXEL LP", "MICHX", Color(0xFF00E5FF)),
    // Colección Kris Dev
    ShopVinylEntry("Código Ciberazul", "Lluvia de datos en azul neón cristalino", "CYBER CODE LP", "KRIX", Color(0xFF00F0FF)),
    ShopVinylEntry("Aurora Ártica", "Olas iridiscentes azul glaciar y zafiro", "ARCTIC AURORA", "KRIX", Color(0xFF80F0FF)),
    ShopVinylEntry("Reactor Arc Azul", "Núcleo eléctrico plasma azul sobrecargado", "ARC REACTOR LP", "KRIX", Color(0xFF00D4FF)),
    ShopVinylEntry("Circuito Ciber-PCB", "Edición titanio con pistas azul neón", "CYBER PCB LP", "KRIX", Color(0xFF7CE8FF)),
    ShopVinylEntry("Nebulosa Abisal", "Salpicado galáctico cian neón y zafiro", "ABYSS NEBULA", "KRIX", Color(0xFF00E5FF)),
    ShopVinylEntry("Cobalto Neón", "Vinilo obsidiana • Aro azul neón eléctrico", "CYBER BLUE LP", "KRIX", Color(0xFF1A75FF)),
    ShopVinylEntry("Nutria 8-Bit Azul", "Disco y nutria azul neón en pixel art retro", "8-BIT BLUE LP", "KRIX", Color(0xFF00D4FF))
)

private data class ShopRewardEntry(
    val title: String,
    val description: String,
    val badge: String,
    val icon: ImageVector,
    val accentColor: Color
)

private val SHOP_REWARD_ITEMS = listOf(
    ShopRewardEntry("Insignia Melómano Navideño 🎄", "Escucha más de 1 hora de música en Diciembre", "LOGRO ESPECIAL", Icons.Default.Park, Color(0xFFFF5252)),
    ShopRewardEntry("Coleccionista de Temas 🎨", "Desbloquea 3 temas en la tienda", "RECOMPENSA", Icons.Default.Palette, Color(0xFF00E5FF)),
    ShopRewardEntry("Perfiles de Ecualizador Pro 🎛️", "Perfiles exclusivos calibrados para audífonos", "EXCLUSIVO", Icons.Default.Album, Color(0xFFFFD54F))
)

/**
 * Botón de Diamante en la Barra Superior (Rio Shop 🛒💎)
 */
@Composable
fun AdUnlockCatalogButton(
    theme: PlayerThemeOption
) {
    var showCatalogDialog by remember { mutableStateOf(false) }

    IconButton(
        onClick = { showCatalogDialog = true }
    ) {
        Icon(
            imageVector = Icons.Default.Diamond,
            contentDescription = "Rio Shop 🛒💎",
            tint = theme.primaryColor,
            modifier = Modifier.size(22.dp)
        )
    }

    if (showCatalogDialog) {
        AdUnlockCatalogDialog(
            theme = theme,
            onDismiss = { showCatalogDialog = false }
        )
    }
}

/**
 * Diálogo de Rio Shop 🛒💎: Catálogo completo de Temas, Vinilos Coleccionables y Recompensas por Anuncios.
 */
@Composable
fun AdUnlockCatalogDialog(
    theme: PlayerThemeOption,
    onDismiss: () -> Unit
) {
    val customization = theme.getCustomization()
    val adThemes = remember { PlayerThemeOption.entries.filter { it.requiresAds } }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Temas 🎨, 1: Vinilos 💿, 2: Premios 🎖️

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Diamond,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Rio Shop 🛒💎",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Catálogo de Recompensas por Anuncios",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(410.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Category Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShopCategoryChip(
                        label = "Temas 🎨",
                        isSelected = selectedTab == 0,
                        theme = theme,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    ShopCategoryChip(
                        label = "Vinilos 💿",
                        isSelected = selectedTab == 1,
                        theme = theme,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                    ShopCategoryChip(
                        label = "Premios 🎖️",
                        isSelected = selectedTab == 2,
                        theme = theme,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = theme.primaryColor.copy(alpha = 0.25f))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            items(adThemes) { adTheme ->
                                AdCatalogItemCard(theme = adTheme)
                            }
                        }
                        1 -> {
                            items(SHOP_VINYL_ITEMS) { vinyl ->
                                VinylCatalogItemCard(vinyl = vinyl, currentTheme = theme)
                            }
                        }
                        2 -> {
                            items(SHOP_REWARD_ITEMS) { reward ->
                                RewardCatalogItemCard(reward = reward, currentTheme = theme)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cerrar",
                    fontFamily = customization.fontFamily,
                    fontWeight = FontWeight.Bold,
                    color = theme.primaryColor
                )
            }
        }
    )
}

@Composable
private fun ShopCategoryChip(
    label: String,
    isSelected: Boolean,
    theme: PlayerThemeOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) theme.primaryColor else theme.cardContainerColor,
        border = BorderStroke(1.dp, if (isSelected) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = if (isSelected) {
                    if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                } else theme.textColorPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AdCatalogItemCard(theme: PlayerThemeOption) {
    val customization = theme.getCustomization()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = customization.cardShape,
        color = theme.cardContainerColor,
        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(theme.gradientColors)),
                contentAlignment = Alignment.Center
            ) {
                if (theme == PlayerThemeOption.KRIX_OTTER_BLUE || theme == PlayerThemeOption.DEV_KRIS) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_nut_player_blue),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else if (theme == PlayerThemeOption.KRIX_RIOLU) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_rio_player),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else if (theme == PlayerThemeOption.KRIX_OTTER) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_nut_player),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else if (theme == PlayerThemeOption.MICHX_NEON_PURPLE || theme == PlayerThemeOption.DEV_MICH) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_mich_player_purple),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else if (theme == PlayerThemeOption.MICHX_MONOCHROME) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_mich_player_bw),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else if (theme.themeCategory == "MICHX") {
                    Image(
                        painter = painterResource(id = R.drawable.logo_mich_player),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else if (theme == PlayerThemeOption.KRIX_FOX) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_fox_player),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else if (theme == PlayerThemeOption.TITOX_RED_PANDA) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_tito_player),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else if (theme == PlayerThemeOption.DEV_TITO) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_tito_player_pink),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else if (theme == PlayerThemeOption.ANGX_DELTARUNE || theme.themeCategory == "ANGX") {
                    Image(
                        painter = painterResource(id = R.drawable.logo_angx_deltarune),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                if (theme.badgeText != null) {
                    Surface(
                        color = theme.primaryColor.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = theme.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }

                Text(
                    text = theme.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary
                )

                Text(
                    text = theme.description,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    color = Color.Black.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = "Próximamente con Anuncios 🎬",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VinylCatalogItemCard(
    vinyl: ShopVinylEntry,
    currentTheme: PlayerThemeOption
) {
    val customization = currentTheme.getCustomization()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = customization.cardShape,
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.dp, vinyl.accentColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(vinyl.accentColor.copy(alpha = 0.8f), Color(0xFF101018))
                        )
                    )
                    .border(1.dp, vinyl.accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Album,
                    contentDescription = null,
                    tint = vinyl.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = vinyl.accentColor.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = vinyl.badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = vinyl.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = currentTheme.textColorPrimary
                )

                Text(
                    text = vinyl.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                    color = currentTheme.textColorSecondary,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    color = Color.Black.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, vinyl.accentColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = vinyl.accentColor,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = "Próximamente con Anuncios 🎬",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardCatalogItemCard(
    reward: ShopRewardEntry,
    currentTheme: PlayerThemeOption
) {
    val customization = currentTheme.getCustomization()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = customization.cardShape,
        color = currentTheme.cardContainerColor,
        border = BorderStroke(1.dp, reward.accentColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(reward.accentColor.copy(alpha = 0.22f))
                    .border(1.dp, reward.accentColor.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = reward.icon,
                    contentDescription = null,
                    tint = reward.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = reward.accentColor.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = reward.badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = reward.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = currentTheme.textColorPrimary
                )

                Text(
                    text = reward.description,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                    color = currentTheme.textColorSecondary,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    color = Color.Black.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, reward.accentColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Próximamente 🚀",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * Botoncito Flotante exclusivo para acceder al Modo Admin cuando el tema activo es Kris Dev (DEV_KRIS).
 */
@Composable
fun AdminFloatingButton(
    theme: PlayerThemeOption,
    onOpenWelcomeTest: (simulateMissingPermission: Boolean) -> Unit,
    onResetWelcomeFlag: () -> Unit,
    onOpenBugReportTest: () -> Unit = {},
    onShowToast: (String) -> Unit
) {
    if (theme != PlayerThemeOption.DEV_KRIS) return

    val context = LocalContext.current
    val stateStore = remember { PlaybackStateStore(context) }
    val perfState = LocalPerformanceOptimization.current
    val perfController = LocalPerformanceController.current
    var isTempUnlocked by remember { mutableStateOf(stateStore.isTempAdminThemesUnlocked()) }

    var isAdminUnlocked by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showAdminPanelDialog by remember { mutableStateOf(false) }
    var showNotificationPreviewDialog by remember { mutableStateOf(false) }
    var previewUpdateRelease by remember { mutableStateOf<Pair<ReleaseInfo, String>?>(null) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingNotificationAction?.invoke()
        } else {
            onShowToast("Permiso de notificaciones denegado")
        }
        pendingNotificationAction = null
    }

    val runWithNotificationPermission: (() -> Unit) -> Unit = { action ->
        if (AppAlertNotificationHelper.hasNotificationPermission(context)) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val isScreenActive = com.example.rio_player.ui.performance.LocalScreenAnimationsActive.current
    val glowAlphaState: androidx.compose.runtime.State<Float> = if (perfState.canAnimateGeneral && isScreenActive) {
        val pulseAnim = rememberInfiniteTransition(label = "KrisAdminBtnPulse")
        pulseAnim.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "KrisAdminGlowAlpha"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.55f) }
    }
    val adminHaloBrush = remember {
        Brush.radialGradient(
            listOf(
                Color(0xFF00E5FF).copy(alpha = 0.42f),
                Color(0xFF1A75FF).copy(alpha = 0.18f),
                Color.Transparent
            )
        )
    }

    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .graphicsLayer {
                    alpha = glowAlphaState.value
                }
                .clip(CircleShape)
                .background(adminHaloBrush)
        )
        Surface(
            onClick = {
                if (isAdminUnlocked) {
                    showAdminPanelDialog = true
                } else {
                    showPasswordDialog = true
                }
            },
            shape = CircleShape,
            color = Color(0xFF061630),
            border = BorderStroke(
                width = 1.6.dp,
                brush = Brush.sweepGradient(
                    listOf(Color(0xFF00F0FF), Color(0xFF1A75FF), Color(0xFF7CE8FF), Color(0xFF00D4FF), Color(0xFF00F0FF))
                )
            ),
            modifier = Modifier
                .size(42.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = Color(0xFF00E5FF).copy(alpha = 0.65f),
                    spotColor = Color(0xFF1A75FF).copy(alpha = 0.75f)
                )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = "Modo Admin Kris",
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }

    if (showPasswordDialog) {
        AdminPasswordDialog(
            theme = theme,
            onDismiss = { showPasswordDialog = false },
            onPasswordVerified = {
                isAdminUnlocked = true
                showPasswordDialog = false
                showAdminPanelDialog = true
                onShowToast("Modo Admin desbloqueado (Kris)")
            }
        )
    }

    if (showAdminPanelDialog) {
        AdminPanelDialog(
            theme = theme,
            isTempUnlocked = isTempUnlocked,
            onDismiss = { showAdminPanelDialog = false },
            onLaunchWelcomeReal = {
                showAdminPanelDialog = false
                onOpenWelcomeTest(false)
            },
            onLaunchWelcomeNoPermission = {
                showAdminPanelDialog = false
                onOpenWelcomeTest(true)
            },
            onResetWelcomeNextStart = {
                onResetWelcomeFlag()
            },
            onToggleTempUnlockThemes = {
                val newState = !stateStore.isTempAdminThemesUnlocked()
                stateStore.setTempAdminThemesUnlocked(newState)
                isTempUnlocked = newState
                if (newState) {
                    onShowToast("Todos los temas desbloqueados temporalmente")
                } else {
                    onShowToast("Desbloqueo temporal de temas desactivado")
                }
            },
            onPreviewUpdateMultiVersion = {
                showAdminPanelDialog = false
                previewUpdateRelease = buildMockMultiVersionRelease() to "0.1.5"
            },
            onPreviewUpdateSingleVersion = {
                showAdminPanelDialog = false
                previewUpdateRelease = buildMockSingleVersionRelease() to "0.1.7"
            },
            onPreviewOptimizationLagAlert = {
                showAdminPanelDialog = false
                perfController.triggerTestLagAlert(PerformanceAlertReason.UI_STUTTER)
            },
            onPreviewOptimizationResourceAlert = {
                showAdminPanelDialog = false
                perfController.triggerTestLagAlert(PerformanceAlertReason.HIGH_MEMORY)
            },
            onPreviewOptimizationThermalAlert = {
                showAdminPanelDialog = false
                perfController.triggerTestLagAlert(PerformanceAlertReason.HIGH_THERMAL)
            },
            onOpenNotificationPreview = {
                showAdminPanelDialog = false
                showNotificationPreviewDialog = true
            },
            onPreviewBugReportDialog = {
                showAdminPanelDialog = false
                onOpenBugReportTest()
            },
            onSimulateDetectedProblem = {
                showAdminPanelDialog = false
                BugReportManager.triggerTestDetectedProblem()
            },
            onSimulateCrashAlertNow = {
                showAdminPanelDialog = false
                BugReportManager.triggerTestCrashAlertNow()
            },
            onTriggerRealTestCrash = {
                showAdminPanelDialog = false
                // Post to main Looper so the exception reaches Thread.defaultUncaughtExceptionHandler
                // and closes the app cleanly as a real crash to test on-launch recovery.
                Handler(Looper.getMainLooper()).postDelayed({
                    throw RuntimeException("Crasheo de prueba provocado desde Modo Admin (Kris)")
                }, 150L)
            },
            onLockAdmin = {
                isAdminUnlocked = false
                showAdminPanelDialog = false
                onShowToast("Modo Admin bloqueado")
            }
        )
    }

    previewUpdateRelease?.let { (mockRelease, mockCurrentVersion) ->
        AppUpdateDialog(
            release = mockRelease,
            currentVersion = mockCurrentVersion,
            currentTheme = theme,
            onDismiss = { previewUpdateRelease = null }
        )
    }

    if (showNotificationPreviewDialog) {
        AdminNotificationPreviewDialog(
            theme = theme,
            onDismiss = { showNotificationPreviewDialog = false },
            onSendCustomMessage = { customTitle, customMessage ->
                runWithNotificationPermission {
                    val posted = AppAlertNotificationHelper.showMessageNotification(
                        context = context,
                        title = customTitle.ifBlank { "Nuevo mensaje en Rio Player" },
                        message = customMessage.ifBlank { "Vista previa de notificación en la barra de estado." },
                        theme = theme
                    )
                    if (posted) {
                        onShowToast("Notificación enviada a la barra de notificaciones")
                    } else {
                        onShowToast("Activa el permiso de notificaciones para verla")
                    }
                }
            },
            onSendOptimizationNotice = {
                runWithNotificationPermission {
                    val posted = AppAlertNotificationHelper.showPerformanceAlertNotification(
                        context = context,
                        alert = PerformanceAlertEvent(
                            reason = PerformanceAlertReason.UI_STUTTER,
                            metricDetailEs = "Vista previa: se detectaron trabas visuales (480 ms)",
                            metricDetailEn = "Preview: visual stutter detected (480 ms)"
                        ),
                        theme = theme
                    )
                    if (posted) {
                        onShowToast("Notificación de optimización enviada")
                    } else {
                        onShowToast("Activa el permiso de notificaciones para verla")
                    }
                }
            }
        )
    }
}

private fun buildMockMultiVersionRelease(): ReleaseInfo {
    val entries = listOf(
        ReleaseChangelogEntry(
            tagName = "v0.1.8",
            versionName = "0.1.8",
            releaseTitle = "Nutria Azul Neón y Playlists Renovadas",
            changelog = """
                ### Novedades principales
                - **Nuevo tema predeterminado**: KriX Nutria Azul Neón con icono actualizado y fondo animado.
                - **Playlists personalizadas**: ahora puedes editar, eliminar y elegir portadas con imagen recortable o GIF.
                - **Pantalla de actualización completa**: historial acumulado de versiones que te perdiste.
            """.trimIndent(),
            publishedAt = "2026-11-29T20:00:00Z"
        ),
        ReleaseChangelogEntry(
            tagName = "v0.1.7",
            versionName = "0.1.7",
            releaseTitle = "Ecualizador Pro y Paquetes .riosong",
            changelog = """
                - **Perillas giratorias** en todas las bandas y efectos del ecualizador.
                - Exporta e importa perfiles en formato exclusivo **.rioeq** y canciones en **.riosong**.
                - Nuevo enfoque de canal **Estéreo / Mono** en ambos audífonos.
            """.trimIndent(),
            publishedAt = "2026-11-24T16:30:00Z"
        ),
        ReleaseChangelogEntry(
            tagName = "v0.1.6",
            versionName = "0.1.6",
            releaseTitle = "Mejoras de Audio y Ajustes",
            changelog = """
                - Cambio real e instantáneo de **dispositivo de salida de audio**.
                - Pantalla de Ajustes reorganizada y avisos flotantes sin cola.
                - Foto de perfil con recorte circular y soporte para **GIFs animados**.
            """.trimIndent(),
            publishedAt = "2026-11-18T12:00:00Z"
        )
    )
    return ReleaseInfo(
        tagName = "v0.1.8",
        versionName = "0.1.8",
        releaseTitle = entries.first().releaseTitle,
        changelog = entries.first().changelog,
        apkDownloadUrl = "https://github.com/CrisHDZ552/Rio_Player/releases/latest",
        apkFileName = "RioPlayer-v0.1.8-preview.apk",
        apkSizeBytes = 15_414_067L,
        htmlUrl = "https://github.com/CrisHDZ552/Rio_Player/releases",
        publishedAt = entries.first().publishedAt,
        includedReleases = entries
    )
}

private fun buildMockSingleVersionRelease(): ReleaseInfo {
    val latest = ReleaseChangelogEntry(
        tagName = "v0.1.8",
        versionName = "0.1.8",
        releaseTitle = "Nutria Azul Neón y Playlists Renovadas",
        changelog = """
            ### Cambios en esta versión
            - **Nuevo tema insignia**: KriX Nutria Azul Neón como tema e icono por defecto.
            - **Editor de playlists**: crea, edita, elimina y personaliza portadas con fotos o GIFs.
            - Rediseño completo de la pantalla interior de cada playlist y de avisos de actualización.
        """.trimIndent(),
        publishedAt = "2026-11-29T20:00:00Z"
    )
    return ReleaseInfo(
        tagName = latest.tagName,
        versionName = latest.versionName,
        releaseTitle = latest.releaseTitle,
        changelog = latest.changelog,
        apkDownloadUrl = "https://github.com/CrisHDZ552/Rio_Player/releases/latest",
        apkFileName = "RioPlayer-v0.1.8-preview.apk",
        apkSizeBytes = 15_414_067L,
        htmlUrl = "https://github.com/CrisHDZ552/Rio_Player/releases",
        publishedAt = latest.publishedAt,
        includedReleases = listOf(latest)
    )
}

@Composable
private fun AdminPasswordDialog(
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onPasswordVerified: () -> Unit
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    var passwordInput by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Acceso Modo Admin",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Herramientas internas de prueba (Kris)",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Introduce la contraseña autorizada de Kris para abrir el panel de pruebas:",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = {
                        passwordInput = it
                        errorMessage = null
                    },
                    label = {
                        Text(
                            "Contraseña",
                            fontFamily = customization.fontFamily,
                            color = theme.textColorSecondary
                        )
                    },
                    singleLine = true,
                    isError = errorMessage != null,
                    visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Mostrar u ocultar contraseña",
                                tint = theme.textColorSecondary
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TextStyle(
                        color = theme.textColorPrimary,
                        fontFamily = customization.fontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.primaryColor,
                        unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.4f),
                        cursorColor = theme.primaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = if (theme == PlayerThemeOption.MICHX_MONOCHROME) Color.White else Color(0xFFFF6E6E)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (passwordInput.trim() == ADMIN_ACCESS_PASSWORD) {
                        onPasswordVerified()
                    } else {
                        errorMessage = "Contraseña incorrecta. Acceso denegado."
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.primaryColor,
                    contentColor = onPrimaryColor
                )
            ) {
                Text(
                    text = "Desbloquear",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", fontFamily = customization.fontFamily, color = theme.textColorSecondary)
            }
        }
    )
}

@Composable
private fun AdminPanelDialog(
    theme: PlayerThemeOption,
    isTempUnlocked: Boolean,
    onDismiss: () -> Unit,
    onLaunchWelcomeReal: () -> Unit,
    onLaunchWelcomeNoPermission: () -> Unit,
    onResetWelcomeNextStart: () -> Unit,
    onToggleTempUnlockThemes: () -> Unit,
    onPreviewUpdateMultiVersion: () -> Unit,
    onPreviewUpdateSingleVersion: () -> Unit,
    onPreviewOptimizationLagAlert: () -> Unit,
    onPreviewOptimizationResourceAlert: () -> Unit,
    onPreviewOptimizationThermalAlert: () -> Unit,
    onOpenNotificationPreview: () -> Unit,
    onPreviewBugReportDialog: () -> Unit,
    onSimulateDetectedProblem: () -> Unit,
    onSimulateCrashAlertNow: () -> Unit,
    onTriggerRealTestCrash: () -> Unit,
    onLockAdmin: () -> Unit
) {
    val customization = theme.getCustomization()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Modo Admin (Kris)",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Módulo aislado de pruebas (fácil de borrar)",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminActionCard(
                    icon = Icons.Default.WavingHand,
                    title = "Probar ventana de bienvenida",
                    subtitle = "Abre la bienvenida ahora mismo (estado real de permisos)",
                    theme = theme,
                    onClick = onLaunchWelcomeReal
                )

                AdminActionCard(
                    icon = Icons.Default.PlayArrow,
                    title = "Simular bienvenida sin permiso",
                    subtitle = "Previsualiza el botón de pedir acceso a archivos aunque ya esté concedido",
                    theme = theme,
                    onClick = onLaunchWelcomeNoPermission
                )

                AdminActionCard(
                    icon = Icons.Default.RestartAlt,
                    title = "Restablecer bienvenida al abrir",
                    subtitle = "Vuelve a mostrarla automáticamente en el próximo inicio",
                    theme = theme,
                    onClick = onResetWelcomeNextStart
                )

                AdminActionCard(
                    icon = Icons.Default.History,
                    title = "Probar aviso de update (3 versiones)",
                    subtitle = "Abre la pantalla completa simulando v0.1.5 → v0.1.8 con cambios acumulados",
                    theme = theme,
                    onClick = onPreviewUpdateMultiVersion
                )

                AdminActionCard(
                    icon = Icons.Default.SystemUpdate,
                    title = "Probar aviso de update (1 versión)",
                    subtitle = "Abre la pantalla completa simulando una actualización directa v0.1.7 → v0.1.8",
                    theme = theme,
                    onClick = onPreviewUpdateSingleVersion
                )

                AdminActionCard(
                    icon = Icons.Default.Bolt,
                    title = "Probar aviso de optimización (trabas)",
                    subtitle = "Pausa todas las animaciones al instante (sin parar la música) y muestra el aviso de lag",
                    theme = theme,
                    onClick = onPreviewOptimizationLagAlert
                )

                AdminActionCard(
                    icon = Icons.Default.Speed,
                    title = "Probar aviso de alto consumo (RAM)",
                    subtitle = "Simula alto uso de memoria, pausa animaciones y muestra el aviso de optimización",
                    theme = theme,
                    onClick = onPreviewOptimizationResourceAlert
                )

                AdminActionCard(
                    icon = Icons.Default.WarningAmber,
                    title = "Probar aviso de sobrecalentamiento",
                    subtitle = "Simula temperatura elevada del dispositivo para probar el aviso y «No recordármelo»",
                    theme = theme,
                    onClick = onPreviewOptimizationThermalAlert
                )

                AdminActionCard(
                    icon = Icons.Default.NotificationsActive,
                    title = "Vista previa de notificación (barra)",
                    subtitle = "Envía una notificación real de mensaje o aviso a la barra de notificaciones",
                    theme = theme,
                    onClick = onOpenNotificationPreview
                )

                AdminActionCard(
                    icon = Icons.Default.BugReport,
                    title = "Probar reporte de fallos (Telegram)",
                    subtitle = "Abre la opción de reportar fallos con tu Telegram y vista previa técnica",
                    theme = theme,
                    onClick = onPreviewBugReportDialog
                )

                AdminActionCard(
                    icon = Icons.Default.WarningAmber,
                    title = "Simular problema detectado",
                    subtitle = "Muestra el aviso automático de fallo detectado que abre la opción de reporte",
                    theme = theme,
                    onClick = onSimulateDetectedProblem
                )

                AdminActionCard(
                    icon = Icons.Default.WarningAmber,
                    title = "Probar aviso de crasheo ahora",
                    subtitle = "Previsualiza el aviso que aparece al detectar un crasheo para enviar el reporte al desarrollador",
                    theme = theme,
                    onClick = onSimulateCrashAlertNow
                )

                AdminActionCard(
                    icon = Icons.Default.Bolt,
                    title = "Generar crasheo real de prueba 💥",
                    subtitle = "Provoca un cierre inesperado real de la app para probar la detección y reporte al volver a abrirla",
                    theme = theme,
                    onClick = onTriggerRealTestCrash
                )

                AdminActionCard(
                    icon = if (isTempUnlocked) Icons.Default.LockOpen else Icons.Default.Palette,
                    title = if (isTempUnlocked) "Bloquear temas (Desbloqueo activo)" else "Desbloquear temas temporalmente",
                    subtitle = if (isTempUnlocked) "Toca para volver a bloquear los temas por anuncios" else "Toca para desbloquear temporalmente todos los temas con anuncios",
                    theme = theme,
                    onClick = onToggleTempUnlockThemes
                )

                HorizontalDivider(color = theme.textColorSecondary.copy(alpha = 0.16f))

                OutlinedButton(
                    onClick = onLockAdmin,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = theme.textColorSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Bloquear sesión Admin",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cerrar",
                    fontFamily = customization.fontFamily,
                    fontWeight = FontWeight.Bold,
                    color = theme.primaryColor
                )
            }
        }
    )
}

@Composable
private fun AdminNotificationPreviewDialog(
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onSendCustomMessage: (title: String, message: String) -> Unit,
    onSendOptimizationNotice: () -> Unit
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    var titleInput by remember { mutableStateOf("Nuevo aviso de Rio Player") }
    var messageInput by remember {
        mutableStateOf("¡Hola! Esta es una vista previa de cómo se ven los mensajes y avisos en tu barra de notificaciones.")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Vista previa de notificación",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Envía un aviso real a la barra del sistema",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = {
                        Text(
                            "Título de la notificación",
                            fontFamily = customization.fontFamily,
                            color = theme.textColorSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TextStyle(
                        color = theme.textColorPrimary,
                        fontFamily = customization.fontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.primaryColor,
                        unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.4f),
                        cursorColor = theme.primaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = messageInput,
                    onValueChange = { messageInput = it },
                    label = {
                        Text(
                            "Mensaje / texto de vista previa",
                            fontFamily = customization.fontFamily,
                            color = theme.textColorSecondary
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TextStyle(
                        color = theme.textColorPrimary,
                        fontFamily = customization.fontFamily
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.primaryColor,
                        unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.4f),
                        cursorColor = theme.primaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onSendCustomMessage(titleInput.trim(), messageInput.trim()) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.primaryColor,
                        contentColor = onPrimaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Enviar notificación de mensaje",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        )
                    )
                }

                OutlinedButton(
                    onClick = onSendOptimizationNotice,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Enviar notificación de optimización",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cerrar",
                    fontFamily = customization.fontFamily,
                    fontWeight = FontWeight.Bold,
                    color = theme.primaryColor
                )
            }
        }
    )
}

@Composable
private fun AdminActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    theme: PlayerThemeOption,
    onClick: () -> Unit
) {
    val customization = theme.getCustomization()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = theme.surfaceColor.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(theme.primaryColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = theme.primaryColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )
            }
        }
    }
}
