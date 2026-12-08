package com.example.rio_player.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Park
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import com.example.rio_player.ui.theme.getSwitchColors
import java.util.Calendar

val LocalChristmasPlaylistIconsActive = compositionLocalOf { false }
val LocalChristmasFolderIconsActive = compositionLocalOf { false }

object SeasonalEventsManager {
    fun isChristmasSeasonActiveByCalendar(): Boolean {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return month == Calendar.DECEMBER || (month == Calendar.JANUARY && day <= 7)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeasonsScreen(
    currentTheme: PlayerThemeOption,
    isSnowEnabled: Boolean,
    onSnowEnabledChanged: (Boolean) -> Unit,
    isChristmasPlaylistIconsEnabled: Boolean = true,
    onChristmasPlaylistIconsChanged: (Boolean) -> Unit = {},
    isChristmasFolderIconsEnabled: Boolean = true,
    onChristmasFolderIconsChanged: (Boolean) -> Unit = {},
    onChristmasMasterChanged: (Boolean) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val stateStore = remember { PlaybackStateStore(context) }
    val customization = currentTheme.getCustomization()

    val isCalendarActive = remember { SeasonalEventsManager.isChristmasSeasonActiveByCalendar() }
    val isTempAdminUnlocked = remember { stateStore.isTempAdminThemesUnlocked() }
    var isChristmasMasterEnabled by remember { mutableStateOf(stateStore.isChristmasMasterEnabled()) }
    val isEffectiveActive = (isCalendarActive || isTempAdminUnlocked) && isChristmasMasterEnabled

    var isChristmasWelcomeEnabled by remember { mutableStateOf(stateStore.isChristmasWelcomeEnabled()) }
    var showChristmasWelcomePreview by remember { mutableStateOf(false) }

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
            androidx.compose.runtime.CompositionLocalProvider(
                LocalScreenAnimationsActive provides !showChristmasWelcomePreview
            ) {
                SpecialThemeBackgroundOverlay(theme = currentTheme)

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = currentTheme.surfaceColor.copy(alpha = 0.92f),
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "🎄", fontSize = 24.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Temporadas del Año",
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
                                        contentDescription = "Volver",
                                        tint = currentTheme.textColorPrimary
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = currentTheme.cardContainerColor.copy(alpha = 0.96f)
                            )
                        )
                    }
                ) { paddingValues ->
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        color = Color.Transparent
                    ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header Card: Seasonal Calendar Status
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor),
                            border = BorderStroke(1.5.dp, currentTheme.primaryColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Park,
                                        contentDescription = null,
                                        tint = currentTheme.primaryColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isEffectiveActive) {
                                            "Temporada Navideña Activa 🎄❄️"
                                        } else {
                                            "Fuera de Temporada (Programada) 🗓️"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )
                                }
                                Text(
                                    text = if (isEffectiveActive) {
                                        "Efectos navideños activos: nieve en vivo por la pantalla, iconos festivos en playlists sin imagen, saludos y ambiente de Fin de Año."
                                    } else {
                                        "La Temporada Navideña se activa automáticamente del 1 de Diciembre al 7 de Enero."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = currentTheme.textColorSecondary
                                )
                            }
                        }
                    }

                    // Main Christmas Season Card with Snow Switch
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isEffectiveActive) currentTheme.primaryColor.copy(alpha = 0.18f)
                                else currentTheme.cardContainerColor
                            ),
                            border = BorderStroke(1.5.dp, currentTheme.primaryColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFC62828).copy(alpha = 0.25f))
                                            .border(1.5.dp, Color(0xFFFF5252), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = "🎄", fontSize = 24.sp)
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                color = Color(0xFFC62828).copy(alpha = 0.35f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "AUTOMÁTICO 🗓️",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Text(
                                            text = "Especial de Navidad y Fin de Año 🎄❄️",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.textColorPrimary
                                        )
                                    }
                                }

                                Text(
                                    text = "Se activa automáticamente del 1 de Diciembre al 7 de Enero. Tienes el control total para activar o desactivar la animación de nieve según tu preferencia.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = currentTheme.textColorSecondary
                                )

                                HorizontalDivider(
                                    color = currentTheme.primaryColor.copy(alpha = 0.25f)
                                )

                                // Master Switch: General Christmas Mode
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Park,
                                            contentDescription = null,
                                            tint = currentTheme.primaryColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Activar Modo Navideño General 🎄",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorPrimary
                                            )
                                            Text(
                                                text = if (isChristmasMasterEnabled) "Efectos, emojis y nieve activados" else "Desactivado (interfaz sin emojis ni nieve)",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary
                                            )
                                        }
                                    }

                                    Switch(
                                        checked = isChristmasMasterEnabled,
                                        onCheckedChange = { checked ->
                                            isChristmasMasterEnabled = checked
                                            stateStore.saveChristmasMasterEnabled(checked)
                                            onChristmasMasterChanged(checked)
                                        },
                                        colors = currentTheme.getSwitchColors()
                                    )
                                }

                                if (isChristmasMasterEnabled) {
                                    HorizontalDivider(
                                        color = currentTheme.primaryColor.copy(alpha = 0.20f)
                                    )

                                    // Local Switch 1: Snowfall
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.AcUnit,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Efecto de Nieve Cayendo ❄️",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary
                                                )
                                                Text(
                                                    text = if (isSnowEnabled) "Animación de nieve activada" else "Animación de nieve desactivada",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                    color = currentTheme.textColorSecondary
                                                )
                                            }
                                        }

                                        Switch(
                                            checked = isSnowEnabled,
                                            onCheckedChange = { checked ->
                                                onSnowEnabledChanged(checked)
                                            },
                                            colors = currentTheme.getSwitchColors()
                                        )
                                    }

                                    HorizontalDivider(
                                        color = currentTheme.primaryColor.copy(alpha = 0.20f)
                                    )

                                    // Local Switch 2: Christmas Splash Screen
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.CardGiftcard,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Pantalla de Inicio Navideña 🎄",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary
                                                )
                                                Text(
                                                    text = if (isChristmasWelcomeEnabled) "Diseño navideño activado al abrir la app" else "Diseño navideño desactivado",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                    color = currentTheme.textColorSecondary
                                                )
                                            }
                                        }

                                        Switch(
                                            checked = isChristmasWelcomeEnabled,
                                            onCheckedChange = { checked ->
                                                isChristmasWelcomeEnabled = checked
                                                stateStore.saveChristmasWelcomeEnabled(checked)
                                            },
                                            colors = currentTheme.getSwitchColors()
                                        )
                                    }

                                    HorizontalDivider(
                                        color = currentTheme.primaryColor.copy(alpha = 0.20f)
                                    )

                                    // Local Switch 3: Christmas Icons for Playlists without Custom Cover
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LibraryMusic,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Iconos Navideños en Playlists 🎁",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary
                                                )
                                                Text(
                                                    text = if (isChristmasPlaylistIconsEnabled) {
                                                        "Playlists sin imagen muestran iconos navideños"
                                                    } else {
                                                        "Usar iconos normales en playlists sin imagen"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                    color = currentTheme.textColorSecondary
                                                )
                                            }
                                        }

                                        Switch(
                                            checked = isChristmasPlaylistIconsEnabled,
                                            onCheckedChange = { checked ->
                                                onChristmasPlaylistIconsChanged(checked)
                                            },
                                            colors = currentTheme.getSwitchColors()
                                        )
                                    }

                                    HorizontalDivider(
                                        color = currentTheme.primaryColor.copy(alpha = 0.20f)
                                    )

                                    // Local Switch 4: Christmas Icons for Folders
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Folder,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Temática Navideña en Carpetas 🎄",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary
                                                )
                                                Text(
                                                    text = if (isChristmasFolderIconsEnabled) {
                                                        "Carpetas muestran iconos y detalles navideños"
                                                    } else {
                                                        "Usar iconos normales en carpetas"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                                    color = currentTheme.textColorSecondary
                                                )
                                            }
                                        }

                                        Switch(
                                            checked = isChristmasFolderIconsEnabled,
                                            onCheckedChange = { checked ->
                                                onChristmasFolderIconsChanged(checked)
                                            },
                                            colors = currentTheme.getSwitchColors()
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { showChristmasWelcomePreview = true },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Park,
                                            contentDescription = null,
                                            tint = currentTheme.primaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Probar Pantalla de Inicio 🎄",
                                            style = MaterialTheme.typography.labelMedium.copy(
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
            }
        }
        }
        }

        if (showChristmasWelcomePreview) {
            SplashScreen(
                theme = currentTheme,
                isChristmasMode = true,
                onSplashFinished = { showChristmasWelcomePreview = false }
            )
        }
    }
}
