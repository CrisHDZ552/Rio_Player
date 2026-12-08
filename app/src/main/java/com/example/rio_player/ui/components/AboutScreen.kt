package com.example.rio_player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.R
import com.example.rio_player.data.AppUpdateManager
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    currentTheme: PlayerThemeOption,
    onBackClick: () -> Unit,
    isCheckingUpdates: Boolean = false,
    onCheckForUpdatesClick: () -> Unit = {},
    onReportBugClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customization = currentTheme.getCustomization()
    val installedVersion = remember { AppUpdateManager.getInstalledVersionName(context) }

    Box(modifier = modifier.fillMaxSize()) {
        SpecialThemeBackgroundOverlay(theme = currentTheme)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = currentTheme.primaryColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Acerca de Rio Player", "About Rio Player"),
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
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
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
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // App Logo & Version Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(CircleShape)
                                        .border(2.5.dp, currentTheme.primaryColor, CircleShape)
                                        .background(currentTheme.primaryColor.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val logoRes = when {
                                        currentTheme == PlayerThemeOption.KRIX_OTTER_BLUE || currentTheme == PlayerThemeOption.DEV_KRIS -> R.drawable.logo_nut_player_blue
                                        currentTheme == PlayerThemeOption.KRIX_RIOLU -> R.drawable.logo_rio_player
                                        currentTheme == PlayerThemeOption.KRIX_OTTER -> R.drawable.logo_nut_player
                                        currentTheme == PlayerThemeOption.KRIX_FOX -> R.drawable.logo_fox_player
                                        currentTheme == PlayerThemeOption.TITOX_RED_PANDA -> R.drawable.logo_tito_player
                                        currentTheme == PlayerThemeOption.DEV_TITO -> R.drawable.logo_tito_player_pink
                                        currentTheme == PlayerThemeOption.DEV_JOEL -> R.drawable.logo_joel_player
                                        currentTheme == PlayerThemeOption.ANGX_DELTARUNE || currentTheme.themeCategory == "ANGX" -> R.drawable.logo_angx_deltarune
                                        currentTheme == PlayerThemeOption.MICHX_NEON_PURPLE || currentTheme == PlayerThemeOption.DEV_MICH -> R.drawable.logo_mich_player_purple
                                        currentTheme == PlayerThemeOption.MICHX_MONOCHROME -> R.drawable.logo_mich_player_bw
                                        currentTheme.themeCategory == "MICHX" -> R.drawable.logo_mich_player
                                        else -> R.drawable.logo_nut_player_blue
                                    }
                                    Image(
                                        painter = painterResource(id = logoRes),
                                        contentDescription = "Logo Rio Player",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "Rio Player",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorPrimary
                                )

                                Text(
                                    text = tr("Versión $installedVersion", "Version $installedVersion"),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.primaryColor
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = tr(
                                        "Reproductor de música avanzado con temas retro, soporte de salida de audio en tiempo real y personalización local",
                                        "Advanced music player with retro themes, real-time audio processing, and local customization"
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = currentTheme.textColorSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Button(
                                    onClick = onCheckForUpdatesClick,
                                    enabled = !isCheckingUpdates,
                                    colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primaryColor)
                                ) {
                                    if (isCheckingUpdates) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.Black
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = tr("Buscando...", "Checking..."),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = Color.Black
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.SystemUpdate,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = tr("Buscar actualizaciones", "Check for updates"),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = Color.Black
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedButton(
                                    onClick = onReportBugClick,
                                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.55f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BugReport,
                                        contentDescription = null,
                                        tint = currentTheme.primaryColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tr("Reportar un fallo (Telegram)", "Report a bug (Telegram)"),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.primaryColor
                                    )
                                }
                            }
                        }
                    }

                    // Programmer Credit Card: Kris 🦦
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = 2.dp,
                                            color = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) Color.White else Color(0xFF00E5FF),
                                            shape = CircleShape
                                        )
                                        .background(Color(0xFF061A2B)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_nut_player),
                                        contentDescription = "Logo Nutria de Kris",
                                        contentScale = ContentScale.Crop,
                                        colorFilter = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) {
                                            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                                        } else null,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = tr("Programador Principal", "Lead Developer"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                                        color = currentTheme.textColorSecondary
                                    )
                                    Text(
                                        text = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) "Kris" else "Kris 🦦",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tr("Desarrollo de Software & Temas MichX / KriX", "Software Development & MichX / KriX Themes"),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                        color = currentTheme.primaryColor
                                    )
                                }
                            }
                        }
                    }

                    // Testing & Best Friend Credit Card: Mich 💜
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = 2.dp,
                                            color = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) Color.White else Color(0xFFD500F9),
                                            shape = CircleShape
                                        )
                                        .background(Color(0xFF1E0A38)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_mich_player_purple),
                                        contentDescription = "Logo Mapache Morado de Mich",
                                        contentScale = ContentScale.Crop,
                                        colorFilter = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) {
                                            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                                        } else null,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = tr("Equipo de Testing & Mejor Amigo", "Testing Team & Best Friend"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                                        color = currentTheme.textColorSecondary
                                    )
                                    Text(
                                        text = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) "Mich" else "Mich 🦝",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tr("Parte del equipo de testing y mi mejor amigo", "Part of the testing team and my best friend"),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                        color = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) currentTheme.primaryColor else Color(0xFFEA80FC)
                                    )
                                }
                            }
                        }
                    }

                    // Testing & Friend Credit Card: Yael 🐄
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = 2.dp,
                                            color = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) Color.White else Color(0xFFE5395B),
                                            shape = CircleShape
                                        )
                                        .background(Color(0xFF2B0610)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_joel_player),
                                        contentDescription = "Logo Vaca de Yael",
                                        contentScale = ContentScale.Crop,
                                        colorFilter = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) {
                                            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                                        } else null,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = tr("Equipo de Testing & Amigo", "Testing Team & Friend"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                                        color = currentTheme.textColorSecondary
                                    )
                                    Text(
                                        text = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) "Yael" else "Yael 🐄",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tr("Parte del equipo de testing y mi amigo", "Part of the testing team and my friend"),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                        color = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) currentTheme.primaryColor else Color(0xFFFF8FA3)
                                    )
                                }
                            }
                        }
                    }

                    // Technologies Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tr("Tecnologías y Componentes", "Technologies & Components"),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorPrimary
                                )

                                HorizontalDivider(color = currentTheme.primaryColor.copy(alpha = 0.3f))

                                Text(
                                    text = tr(
                                        "• Lenguaje: Kotlin\n• UI Framework: Jetpack Compose & Material 3\n• Reproducción de Audio: Android Media3 ExoPlayer\n• Efectos de Audio: Android Equalizer & BassBoost 320 kbps\n• Temas Especiales: Retro 64-Bit 🎮, Game Boy 👾, Cassette 📼 y KriX Nutria 🦦",
                                        "• Language: Kotlin\n• UI Framework: Jetpack Compose & Material 3\n• Audio Playback: Android Media3 ExoPlayer\n• Audio Effects: Android Equalizer & BassBoost 320 kbps\n• Special Themes: Retro 64-Bit 🎮, Game Boy 👾, Cassette 📼 & KriX Otter 🦦"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                                    color = currentTheme.textColorSecondary
                                )
                            }
                        }
                    }

                    // Footer Copyright
                    item {
                        Text(
                            text = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) {
                                tr("© 2025 Rio Player. Hecho por Kris • Todos los derechos Reservados", "© 2025 Rio Player. Made by Kris • All rights reserved")
                            } else {
                                tr("© 2025 Rio Player. Hecho con pasión por Kris 🦦", "© 2025 Rio Player. Made with passion by Kris 🦦")
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                }
            }
        }
    }
}
