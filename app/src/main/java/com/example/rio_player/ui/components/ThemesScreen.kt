package com.example.rio_player.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.MainActivity
import com.example.rio_player.R
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.RewardedAdManager
import com.example.rio_player.data.RioAchievementsManager
import com.example.rio_player.data.findActivity
import com.example.rio_player.player.AppThemeIconManager
import com.example.rio_player.player.PinnedAppIconOption
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemesScreen(
    currentTheme: PlayerThemeOption,
    onThemeSelect: (PlayerThemeOption) -> Unit,
    onBackClick: () -> Unit,
    onOpenRioShop: (() -> Unit)? = null,
    onOpenLevels: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val stateStore = remember { PlaybackStateStore(context) }
    val customization = currentTheme.getCustomization()
    val seasonalThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "SEASONAL" } }
    val krixThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "KRIX" } }
    val angxThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "ANGX" } }
    val titoxThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "TITOX" } }
    val michxThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "MICHX" } }
    val standardThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "STANDARD" } }
    val developerThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "DEVELOPER" } }

    var unlockedDevThemes by remember { mutableStateOf(stateStore.getUnlockedDeveloperThemes()) }
    val isTempAdminUnlocked = remember { stateStore.isTempAdminThemesUnlocked() }
    val isAdminSessionUnlocked by com.example.rio_player.admin.AdminSessionState.isUnlocked.collectAsState()
    val isAdminVinylsVisible = isAdminSessionUnlocked || isTempAdminUnlocked
    val isTempAdminIconsUnlocked = remember { stateStore.isTempAdminIconsUnlocked() }
    val pinnedIcon by AppThemeIconManager.pinnedIconState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    val achievementsState by RioAchievementsManager.state.collectAsState()
    val unlockedAdThemes by PlaybackStateStore.unlockedAdThemesFlow.collectAsState()
    val themeAdProgressMap by PlaybackStateStore.themeAdProgressFlow.collectAsState()
    var adStatusMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(context) {
        RioAchievementsManager.ensureLoaded(context)
        AppThemeIconManager.ensurePinnedIconLoaded(context)
        stateStore.getUnlockedAdThemes()
        stateStore.getThemeAdProgressMap(PlayerThemeOption.entries.filter { it.requiresAds }.map { it.name })
        RewardedAdManager.preload(context)
    }
    val claimedAchievementIds = achievementsState.claimedIds
    val currentRpgLevel = remember(achievementsState.claimedBonusXp) {
        RioAchievementsManager.computeRpgProgress(achievementsState.claimedBonusXp).level
    }
    var pendingDevThemeToUnlock by remember { mutableStateOf<PlayerThemeOption?>(null) }
    var pendingAdThemeToUnlock by remember { mutableStateOf<PlayerThemeOption?>(null) }
    var pendingAchievementThemeToUnlock by remember { mutableStateOf<PlayerThemeOption?>(null) }
    var pendingLevelThemeToUnlock by remember { mutableStateOf<PlayerThemeOption?>(null) }

    val isMonochrome = currentTheme == PlayerThemeOption.MICHX_MONOCHROME
    val grayscaleRenderEffect = remember(isMonochrome) {
        if (isMonochrome && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            android.graphics.RenderEffect.createColorFilterEffect(
                android.graphics.ColorMatrixColorFilter(
                    android.graphics.ColorMatrix().apply { setSaturation(0f) }
                )
            ).asComposeRenderEffect()
        } else {
            null
        }
    }

    var pendingThemeToConfirm by remember { mutableStateOf<PlayerThemeOption?>(null) }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (grayscaleRenderEffect != null) {
                    Modifier.graphicsLayer { renderEffect = grayscaleRenderEffect }
                } else {
                    Modifier
                }
            ),
        color = currentTheme.surfaceColor.copy(alpha = 1f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SpecialThemeBackgroundOverlay(theme = currentTheme)

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = currentTheme.surfaceColor.copy(alpha = 0.92f),
                topBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(currentTheme.cardContainerColor.copy(alpha = 0.96f))
                    ) {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = when (selectedTab) {
                                            1 -> Icons.Default.Apps
                                            2 -> Icons.Default.Album
                                            else -> Icons.Default.Palette
                                        },
                                        contentDescription = null,
                                        tint = if (isMonochrome) Color.White else currentTheme.primaryColor
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tr("Personalización y Colección", "Customization Hub"),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onBackClick) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = tr("Volver", "Back"),
                                        tint = currentTheme.textColorPrimary
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent
                            )
                        )

                        // 3-Tab Selector Row (Temas | Íconos App | Vinilos LP)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CustomizationTabButton(
                                icon = Icons.Default.Palette,
                                label = "Temas 🎨",
                                isSelected = selectedTab == 0,
                                currentTheme = currentTheme,
                                onClick = { selectedTab = 0 },
                                modifier = Modifier.weight(1f)
                            )
                            CustomizationTabButton(
                                icon = Icons.Default.Apps,
                                label = "Íconos App 📱",
                                isSelected = selectedTab == 1,
                                currentTheme = currentTheme,
                                onClick = { selectedTab = 1 },
                                modifier = Modifier.weight(1f)
                            )
                            if (isAdminVinylsVisible) {
                                CustomizationTabButton(
                                    icon = Icons.Default.Album,
                                    label = "Vinilos LP 💿",
                                    isSelected = selectedTab == 2,
                                    currentTheme = currentTheme,
                                    onClick = { selectedTab = 2 },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            ) { paddingValues ->
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    color = Color.Transparent
                ) {
                    when (selectedTab) {
                        0 -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Section 0: Temas Especiales de Temporada 🎄 (Logros de Rio Shop)
                                if (seasonalThemes.isNotEmpty()) {
                                    item {
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(text = "🎄", fontSize = 24.sp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Temas Especiales de Temporada 🎄",
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = if (isMonochrome) Color.White else Color(0xFFFFD54F)
                                                )
                                            }
                                            Text(
                                                text = "Temas especiales desbloqueables con logros de temporada en Rio Shop",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary
                                            )
                                        }
                                    }

                                    items(seasonalThemes, key = { it.name }) { theme ->
                                        val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked, claimedAchievementIds)
                                        ThemeItemCard(
                                            theme = theme,
                                            isSelected = theme == currentTheme,
                                            isLocked = isLocked,
                                            onSelect = {
                                                if (theme != currentTheme) {
                                                    if (isLocked) {
                                                        pendingAchievementThemeToUnlock = theme
                                                    } else {
                                                        pendingThemeToConfirm = theme
                                                    }
                                                }
                                            }
                                        )
                                    }

                                    item {
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    }
                                }

                                // Section 1: Temas KriX 🦦
                                item {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(text = "🦦", fontSize = 24.sp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Temas KriX 🦦",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (isMonochrome) Color.White else currentTheme.textColorPrimary
                                            )
                                        }
                                        Text(
                                            text = "Estilos naturales e inspiraciones exclusivas creadas por KriX 🦦",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                            color = currentTheme.textColorSecondary
                                        )
                                    }
                                }

                                items(krixThemes, key = { it.name }) { theme ->
                                    val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked, claimedAchievementIds, currentRpgLevel, unlockedAdThemes)
                                    ThemeItemCard(
                                        theme = theme,
                                        isSelected = theme == currentTheme,
                                        isLocked = isLocked,
                                        onSelect = {
                                            if (theme != currentTheme) {
                                                if (isLocked) {
                                                    if (theme.requiredRpgLevel != null) {
                                                        pendingLevelThemeToUnlock = theme
                                                    } else if (theme.requiredPassword != null) {
                                                        pendingDevThemeToUnlock = theme
                                                    } else if (theme.requiresAds) {
                                                        pendingAdThemeToUnlock = theme
                                                    }
                                                } else {
                                                    pendingThemeToConfirm = theme
                                                }
                                            }
                                        }
                                    )
                                }

                                // Section: Temas AngX ♥ (Deltarune)
                                item {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(text = "♥", fontSize = 24.sp, color = Color(0xFFFF1744))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Temas AngX ♥",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = Color(0xFFFF1744)
                                            )
                                        }
                                        Text(
                                            text = "Estilo Dark World basado enteramente en Deltarune: Fuente Oscura, cajas RPG y Determinación",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                            color = currentTheme.textColorSecondary
                                        )
                                    }
                                }

                                items(angxThemes, key = { it.name }) { theme ->
                                    val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked, unlockedAdThemes = unlockedAdThemes)
                                    ThemeItemCard(
                                        theme = theme,
                                        isSelected = theme == currentTheme,
                                        isLocked = isLocked,
                                        onSelect = {
                                            if (theme != currentTheme) {
                                                if (isLocked) {
                                                    if (theme.requiredPassword != null) {
                                                        pendingDevThemeToUnlock = theme
                                                    } else if (theme.requiresAds) {
                                                        pendingAdThemeToUnlock = theme
                                                    }
                                                } else {
                                                    pendingThemeToConfirm = theme
                                                }
                                            }
                                        }
                                    )
                                }

                                // Section: Temas TitoX 💖 (Panda Rojo)
                                item {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(text = "💖", fontSize = 24.sp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Temas TitoX 💖",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (isMonochrome) Color.White else Color(0xFFFF80AB)
                                            )
                                        }
                                        Text(
                                            text = "Auras suaves, tonos rosa sakura pastel e inspiraciones acogedoras creadas por TitoX 💖",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                            color = currentTheme.textColorSecondary
                                        )
                                    }
                                }

                                items(titoxThemes, key = { it.name }) { theme ->
                                    val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked, unlockedAdThemes = unlockedAdThemes)
                                    ThemeItemCard(
                                        theme = theme,
                                        isSelected = theme == currentTheme,
                                        isLocked = isLocked,
                                        onSelect = {
                                            if (theme != currentTheme) {
                                                if (isLocked) {
                                                    if (theme.requiredPassword != null) {
                                                        pendingDevThemeToUnlock = theme
                                                    } else if (theme.requiresAds) {
                                                        pendingAdThemeToUnlock = theme
                                                    }
                                                } else {
                                                    pendingThemeToConfirm = theme
                                                }
                                            }
                                        }
                                    )
                                }

                                // Section 2: Temas MichX 🦝
                                item {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(text = "🦝", fontSize = 24.sp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Temas MichX 🦝",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (isMonochrome) Color.White else currentTheme.textColorPrimary
                                            )
                                        }
                                        Text(
                                            text = "Auras neón, estilo retro de consola y contrastes profundos diseñados por MichX 🦝",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                            color = currentTheme.textColorSecondary
                                        )
                                    }
                                }

                                items(michxThemes, key = { it.name }) { theme ->
                                    val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked, claimedAchievementIds, currentRpgLevel, unlockedAdThemes)
                                    ThemeItemCard(
                                        theme = theme,
                                        isSelected = theme == currentTheme,
                                        isLocked = isLocked,
                                        onSelect = {
                                            if (theme != currentTheme) {
                                                if (isLocked) {
                                                    if (theme.requiredRpgLevel != null) {
                                                        pendingLevelThemeToUnlock = theme
                                                    } else if (theme.requiredPassword != null) {
                                                        pendingDevThemeToUnlock = theme
                                                    } else if (theme.requiresAds) {
                                                        pendingAdThemeToUnlock = theme
                                                    }
                                                } else {
                                                    pendingThemeToConfirm = theme
                                                }
                                            }
                                        }
                                    )
                                }

                                // Section 3: Paletas Estándar 🎨
                                item {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Palette,
                                                contentDescription = null,
                                                tint = if (isMonochrome) Color.White else currentTheme.primaryColor
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Paletas Estándar 🎨",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (isMonochrome) Color.White else currentTheme.textColorPrimary
                                            )
                                        }
                                        Text(
                                            text = "Colores clásicos y limpios para todo momento",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                            color = currentTheme.textColorSecondary
                                        )
                                    }
                                }

                                items(standardThemes, key = { it.name }) { theme ->
                                    val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked, unlockedAdThemes = unlockedAdThemes)
                                    ThemeItemCard(
                                        theme = theme,
                                        isSelected = theme == currentTheme,
                                        isLocked = isLocked,
                                        onSelect = {
                                            if (theme != currentTheme) {
                                                if (isLocked) {
                                                    if (theme.requiredPassword != null) {
                                                        pendingDevThemeToUnlock = theme
                                                    } else if (theme.requiresAds) {
                                                        pendingAdThemeToUnlock = theme
                                                    }
                                                } else {
                                                    pendingThemeToConfirm = theme
                                                }
                                            }
                                        }
                                    )
                                }

                                // Section 4 (Bottom): Temas de Desarrollador
                                if (developerThemes.isNotEmpty()) {
                                    item {
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                        Column {
                                            val devSectionAccent = when {
                                                isMonochrome -> Color.White
                                                currentTheme == PlayerThemeOption.DEV_KRIS -> Color(0xFF00D4FF)
                                                currentTheme == PlayerThemeOption.DEV_MICH -> Color(0xFFE040FB)
                                                currentTheme == PlayerThemeOption.DEV_TITO -> Color(0xFFFFA6C9)
                                                currentTheme == PlayerThemeOption.DEV_JOEL -> Color(0xFFE5395B)
                                                else -> Color(0xFFD500F9)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Code,
                                                    contentDescription = null,
                                                    tint = devSectionAccent
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Temas Únicos",
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = devSectionAccent
                                                )
                                            }
                                            Text(
                                                text = "Ediciones exclusivas para el Staff",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary
                                            )
                                        }
                                    }

                                    items(developerThemes, key = { it.name }) { theme ->
                                        val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked, unlockedAdThemes = unlockedAdThemes)
                                        ThemeItemCard(
                                            theme = theme,
                                            isSelected = theme == currentTheme,
                                            isLocked = isLocked,
                                            onSelect = {
                                                if (theme != currentTheme) {
                                                    if (isLocked) {
                                                        if (theme.requiredPassword != null) {
                                                            pendingDevThemeToUnlock = theme
                                                        } else if (theme.requiresAds) {
                                                            pendingAdThemeToUnlock = theme
                                                        }
                                                    } else {
                                                        pendingThemeToConfirm = theme
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        1 -> {
                            // Tab 2: Íconos de App 📱
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item(key = "app_icon_header") {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = currentTheme.cardContainerColor.copy(alpha = 0.90f),
                                        border = BorderStroke(1.25.dp, currentTheme.primaryColor.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Apps,
                                                    contentDescription = null,
                                                    tint = currentTheme.primaryColor,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Ícono del Lanzador de la App 📱",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary
                                                )
                                            }
                                            Text(
                                                text = "Fija un ícono personalizado en tu pantalla de inicio y vinilos, o usa el modo automático que cambia según tu tema activo.",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary
                                            )
                                        }
                                    }
                                }

                                // Default Option Card: AUTOMÁTICO DEL TEMA
                                item(key = "app_icon_default") {
                                    val isDefaultActive = pinnedIcon == null
                                    Surface(
                                        onClick = {
                                            AppThemeIconManager.applyCustomPinnedIcon(context, null, currentTheme)
                                        },
                                        shape = customization.cardShape,
                                        color = currentTheme.cardContainerColor,
                                        border = BorderStroke(
                                            width = if (isDefaultActive) 2.dp else 1.25.dp,
                                            color = if (isDefaultActive) currentTheme.primaryColor else currentTheme.textColorSecondary.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(CircleShape)
                                                    .background(currentTheme.primaryColor.copy(alpha = 0.2f))
                                                    .border(1.5.dp, currentTheme.primaryColor, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(text = "🔄", fontSize = 26.sp)
                                            }
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Surface(
                                                    color = currentTheme.primaryColor.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(5.dp)
                                                ) {
                                                    Text(
                                                        text = if (isDefaultActive) "ACTIVO 🔄" else "MODO AUTOMÁTICO",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontFamily = customization.fontFamily
                                                        ),
                                                        color = currentTheme.primaryColor,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = "Automático del Tema (Default)",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary
                                                )
                                                Text(
                                                    text = "Cambia automáticamente el ícono del escritorio y vinilos para coincidir siempre con el tema que tengas activo.",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                    color = currentTheme.textColorSecondary
                                                )
                                            }
                                            if (isDefaultActive) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Activo",
                                                    tint = currentTheme.primaryColor,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            } else {
                                                OutlinedButton(
                                                    onClick = { AppThemeIconManager.applyCustomPinnedIcon(context, null, currentTheme) },
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Text("Usar Default", fontSize = 11.sp, fontFamily = customization.fontFamily)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Nutria River (Rio Nv. 5)
                                item(key = "app_icon_nutria") {
                                    val isNutriaUnlocked = (currentRpgLevel >= 5) || isTempAdminUnlocked || isTempAdminIconsUnlocked
                                    val isNutriaActive = pinnedIcon == PinnedAppIconOption.NUTRIA_RIVER
                                    AppIconCustomizationCard(
                                        title = "Nutria River 🦦",
                                        subtitle = "Ícono oficial Nutria River (Pardo e Iris Turquesa)",
                                        iconRes = R.drawable.logo_nut_player,
                                        requiredLevel = 5,
                                        isUnlocked = isNutriaUnlocked,
                                        isActive = isNutriaActive,
                                        currentTheme = currentTheme,
                                        onClick = {
                                            if (isNutriaUnlocked) {
                                                AppThemeIconManager.applyCustomPinnedIcon(context, PinnedAppIconOption.NUTRIA_RIVER, currentTheme)
                                            } else {
                                                onOpenLevels?.invoke()
                                            }
                                        }
                                    )
                                }

                                // MichX Verde (Rio Nv. 15)
                                item(key = "app_icon_mich") {
                                    val isMichUnlocked = (currentRpgLevel >= 15) || isTempAdminUnlocked || isTempAdminIconsUnlocked
                                    val isMichActive = pinnedIcon == PinnedAppIconOption.MICHX_GREEN
                                    AppIconCustomizationCard(
                                        title = "Mapache Neón Verde 🦝",
                                        subtitle = "Ícono oficial MichX Neón (Verde Radiactivo e Iris Dorado)",
                                        iconRes = R.drawable.logo_mich_player,
                                        requiredLevel = 15,
                                        isUnlocked = isMichUnlocked,
                                        isActive = isMichActive,
                                        currentTheme = currentTheme,
                                        onClick = {
                                            if (isMichUnlocked) {
                                                AppThemeIconManager.applyCustomPinnedIcon(context, PinnedAppIconOption.MICHX_GREEN, currentTheme)
                                            } else {
                                                onOpenLevels?.invoke()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        else -> {
                            // Tab 3: Vinilos LP 💿
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item(key = "vinyl_header") {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = currentTheme.cardContainerColor.copy(alpha = 0.90f),
                                        border = BorderStroke(1.25.dp, Color(0xFF00E5FF).copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Album,
                                                    contentDescription = null,
                                                    tint = Color(0xFF00E5FF),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Colección de Vinilos LP 💿",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary
                                                )
                                            }
                                            Text(
                                                text = "Los vinilos rotan en el reproductor principal. Explora diseños exclusivos desbloqueables en Rio Shop.",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary
                                            )
                                        }
                                    }
                                }

                                items(SHOP_VINYL_ITEMS, key = { it.name }) { vinyl ->
                                    ShopVinylItemCard(
                                        vinyl = vinyl,
                                        currentTheme = currentTheme,
                                        onClick = { onOpenRioShop?.invoke() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Password Unlock Dialog for Developer Themes
        pendingDevThemeToUnlock?.let { lockedTheme ->
            var passwordInput by remember(lockedTheme) { mutableStateOf("") }
            var isPasswordVisible by remember(lockedTheme) { mutableStateOf(false) }
            var passwordError by remember(lockedTheme) { mutableStateOf<String?>(null) }

            AlertDialog(
                modifier = Modifier.graphicsLayer {
                    renderEffect = grayscaleRenderEffect
                },
                onDismissRequest = { pendingDevThemeToUnlock = null },
                containerColor = currentTheme.cardContainerColor,
                shape = customization.cardShape,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(lockedTheme.primaryColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (isMonochrome) Color.White else lockedTheme.primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Tema de Desarrollador",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                            Text(
                                text = lockedTheme.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                color = if (isMonochrome) Color.White else lockedTheme.primaryColor
                            )
                        }
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Introduce la contraseña para desbloquear y usar este tema exclusivo:",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                passwordInput = it
                                passwordError = null
                            },
                            singleLine = true,
                            isError = passwordError != null,
                            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                    Icon(
                                        imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = currentTheme.textColorSecondary
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = if (isMonochrome) Color.White else lockedTheme.primaryColor,
                                unfocusedBorderColor = currentTheme.textColorSecondary.copy(alpha = 0.4f),
                                focusedTextColor = currentTheme.textColorPrimary,
                                unfocusedTextColor = currentTheme.textColorPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (passwordError != null) {
                            Text(
                                text = passwordError!!,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (passwordInput.trim() == lockedTheme.requiredPassword) {
                                stateStore.unlockDeveloperTheme(lockedTheme.name)
                                unlockedDevThemes = unlockedDevThemes + lockedTheme.name
                                pendingDevThemeToUnlock = null
                                pendingThemeToConfirm = lockedTheme
                            } else {
                                passwordError = "Contraseña incorrecta"
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMonochrome) Color.White else lockedTheme.primaryColor,
                            contentColor = if (isMonochrome) Color.Black else Color.White
                        )
                    ) {
                        Text("Desbloquear", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDevThemeToUnlock = null }) {
                        Text("Cancelar", color = currentTheme.textColorSecondary, fontFamily = customization.fontFamily)
                    }
                }
            )
        }

        // Rewarded Ad Unlock Dialog (3 ads per theme)
        pendingAdThemeToUnlock?.let { lockedTheme ->
            val watchedCount = themeAdProgressMap[lockedTheme.name] ?: stateStore.getThemeAdProgress(lockedTheme.name)
            val remaining = (PlaybackStateStore.ADS_REQUIRED_FOR_THEME - watchedCount).coerceAtLeast(0)
            AlertDialog(
                onDismissRequest = {
                    adStatusMessage = null
                    pendingAdThemeToUnlock = null
                },
                containerColor = currentTheme.cardContainerColor,
                shape = customization.cardShape,
                title = {
                    Text(
                        text = "Desbloquear ${lockedTheme.title}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Mira ${PlaybackStateStore.ADS_REQUIRED_FOR_THEME} anuncios recompensados para desbloquear este tema permanentemente.",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )
                        Text(
                            text = "Progreso: $watchedCount / ${PlaybackStateStore.ADS_REQUIRED_FOR_THEME} anuncios (faltan $remaining)",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = lockedTheme.primaryColor
                        )
                        adStatusMessage?.let { status ->
                            Text(
                                text = status,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                color = Color(0xFFFFD54F)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val activity = context.findActivity()
                            if (activity == null) {
                                adStatusMessage = "No se pudo abrir el anuncio en este momento."
                                return@Button
                            }
                            adStatusMessage = "Cargando anuncio..."
                            RewardedAdManager.showRewardedAd(
                                activity = activity,
                                onRewardEarned = {
                                    val newCount = stateStore.recordThemeAdWatched(lockedTheme.name)
                                    if (newCount >= PlaybackStateStore.ADS_REQUIRED_FOR_THEME) {
                                        adStatusMessage = null
                                        pendingAdThemeToUnlock = null
                                        pendingThemeToConfirm = lockedTheme
                                    } else {
                                        adStatusMessage = "¡Anuncio $newCount/${PlaybackStateStore.ADS_REQUIRED_FOR_THEME} completado!"
                                    }
                                },
                                onDismissedWithoutReward = {
                                    adStatusMessage = "Debes ver el anuncio completo para sumar progreso."
                                },
                                onError = { err ->
                                    adStatusMessage = err
                                }
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = lockedTheme.primaryColor,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Ver anuncio 🎬 ($watchedCount/${PlaybackStateStore.ADS_REQUIRED_FOR_THEME})",
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        adStatusMessage = null
                        pendingAdThemeToUnlock = null
                    }) {
                        Text("Cerrar", color = currentTheme.textColorSecondary, fontFamily = customization.fontFamily)
                    }
                }
            )
        }

        // Confirmation Dialog before applying a theme
        pendingThemeToConfirm?.let { newTheme ->
            AlertDialog(
                onDismissRequest = { pendingThemeToConfirm = null },
                containerColor = currentTheme.cardContainerColor,
                shape = customization.cardShape,
                title = {
                    Text(
                        text = "Aplicar Tema",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary
                    )
                },
                text = {
                    Text(
                        text = "¿Deseas aplicar el tema \"${newTheme.title}\"? Rio Player se reiniciará brevemente para aplicar todos los colores y recursos.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = currentTheme.textColorSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            pendingThemeToConfirm = null
                            onThemeSelect(newTheme)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = currentTheme.primaryColor,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Aplicar", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingThemeToConfirm = null }) {
                        Text("Cancelar", color = currentTheme.textColorSecondary, fontFamily = customization.fontFamily)
                    }
                }
            )
        }
    }
}

@Composable
private fun CustomizationTabButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    currentTheme: PlayerThemeOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = currentTheme.getCustomization()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) {
            currentTheme.primaryColor.copy(alpha = 0.28f)
        } else {
            currentTheme.surfaceColor.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 0.8.dp,
            color = if (isSelected) currentTheme.primaryColor else currentTheme.textColorSecondary.copy(alpha = 0.25f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) currentTheme.primaryColor else currentTheme.textColorSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = if (isSelected) currentTheme.textColorPrimary else currentTheme.textColorSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AppIconCustomizationCard(
    title: String,
    subtitle: String,
    @DrawableRes iconRes: Int,
    requiredLevel: Int,
    isUnlocked: Boolean,
    isActive: Boolean,
    currentTheme: PlayerThemeOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = currentTheme.getCustomization()
    Surface(
        onClick = onClick,
        shape = customization.cardShape,
        color = currentTheme.cardContainerColor,
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.25.dp,
            color = when {
                isActive -> currentTheme.primaryColor
                isUnlocked -> currentTheme.primaryColor.copy(alpha = 0.45f)
                else -> currentTheme.textColorSecondary.copy(alpha = 0.22f)
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isUnlocked) currentTheme.primaryColor.copy(alpha = 0.2f)
                        else Color.Black.copy(alpha = 0.4f)
                    )
                    .border(
                        1.5.dp,
                        if (isUnlocked) currentTheme.primaryColor else currentTheme.textColorSecondary.copy(alpha = 0.3f),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .graphicsLayer { alpha = if (isUnlocked) 1f else 0.42f }
                )
                if (!isUnlocked) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color(0xFFFFD54F)),
                        modifier = Modifier
                            .size(24.dp)
                            .align(Alignment.Center)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Bloqueado",
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = if (isActive) Color(0xFF2E7D32).copy(alpha = 0.35f)
                            else if (isUnlocked) currentTheme.primaryColor.copy(alpha = 0.2f)
                            else Color.Black.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(5.dp),
                    border = if (!isUnlocked) BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.7f)) else null
                ) {
                    Text(
                        text = when {
                            isActive -> "ACTIVADO EN ESCRITORIO ✅"
                            isUnlocked -> "DESBLOQUEADO 🔓"
                            else -> "RIO NV. $requiredLevel 🔒"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = when {
                            isActive -> Color(0xFF81C784)
                            isUnlocked -> currentTheme.primaryColor
                            else -> Color(0xFFFFD54F)
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = if (isUnlocked) currentTheme.textColorPrimary else currentTheme.textColorSecondary
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = currentTheme.textColorSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isActive) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Activo",
                    tint = Color(0xFF81C784),
                    modifier = Modifier.size(24.dp)
                )
            } else if (isUnlocked) {
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = currentTheme.primaryColor,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Equipar", fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                }
            } else {
                OutlinedButton(
                    onClick = onClick,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Rio Nv. $requiredLevel", fontSize = 11.sp, color = Color(0xFFFFD54F), fontFamily = customization.fontFamily)
                }
            }
        }
    }
}
