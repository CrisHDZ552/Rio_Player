package com.example.rio_player.ui.components

import android.content.Intent
import android.os.Build
import com.example.rio_player.MainActivity
import androidx.compose.foundation.background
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.player.AppThemeIconManager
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val stateStore = remember { PlaybackStateStore(context) }
    val customization = currentTheme.getCustomization()
    val krixThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "KRIX" } }
    val angxThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "ANGX" } }
    val titoxThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "TITOX" } }
    val michxThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "MICHX" } }
    val standardThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "STANDARD" } }
    val developerThemes = remember { PlayerThemeOption.entries.filter { it.themeCategory == "DEVELOPER" } }

    var unlockedDevThemes by remember { mutableStateOf(stateStore.getUnlockedDeveloperThemes()) }
    val isTempAdminUnlocked = remember { stateStore.isTempAdminThemesUnlocked() }
    var pendingDevThemeToUnlock by remember { mutableStateOf<PlayerThemeOption?>(null) }
    var pendingAdThemeToUnlock by remember { mutableStateOf<PlayerThemeOption?>(null) }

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (grayscaleRenderEffect != null) {
                    Modifier.graphicsLayer { renderEffect = grayscaleRenderEffect }
                } else {
                    Modifier
                }
            )
    ) {
        SpecialThemeBackgroundOverlay(theme = currentTheme)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = if (isMonochrome) Color.White else currentTheme.primaryColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Personalización de Temas", "Theme Customization"),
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
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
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
                        val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked)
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
                        val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked)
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

                    // Section 2: Temas TitoX 🐼
                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "🐼", fontSize = 24.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Temas TitoX 🐼",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = Color(0xFFFF6D00)
                                )
                            }
                            Text(
                                text = "Estilo salvaje y aventurero inspirado en el Panda Rojo 🐼",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary
                            )
                        }
                    }

                    items(titoxThemes, key = { it.name }) { theme ->
                        val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked)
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

                    // Section 2: Temas MichX 🎮
                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.SportsEsports,
                                    contentDescription = null,
                                    tint = Color(0xFFFFB300)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Temas MichX 🎮",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = Color(0xFFFFB300)
                                )
                            }
                            Text(
                                text = "Estilos retro inspirados en consolas clásicas de 64-bit y 8-bit",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary
                            )
                        }
                    }

                    items(michxThemes, key = { it.name }) { theme ->
                        val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked)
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

                    // Section 3: Temas Estándar
                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    tint = Color(0xFF00E5FF)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Temas Estándar 🎨",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = Color(0xFF00E5FF)
                                )
                            }
                            Text(
                                text = "Acentos de color sólido y neón moderno",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary
                            )
                        }
                    }

                    items(standardThemes, key = { it.name }) { theme ->
                        val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked)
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

                    // Section 4 (Bottom): Temas de Desarrollador (protegidos con contraseña)
                    if (developerThemes.isNotEmpty()) {
                        item {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Column {
                                val devSectionAccent = when {
                                    isMonochrome -> Color.White
                                    currentTheme == PlayerThemeOption.DEV_KRIS -> Color(0xFF00D4FF)
                                    currentTheme == PlayerThemeOption.DEV_MICH -> Color(0xFFE040FB)
                                    currentTheme == PlayerThemeOption.DEV_TITO -> Color(0xFFFFA6C9)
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
                                        text = "Temas Unicos",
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
                            val isLocked = !theme.isUnlocked(unlockedDevThemes, isTempAdminUnlocked)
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
                            label = {
                                Text(
                                    text = "Contraseña",
                                    fontFamily = customization.fontFamily,
                                    color = currentTheme.textColorSecondary
                                )
                            },
                            singleLine = true,
                            isError = passwordError != null,
                            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                    Icon(
                                        imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Mostrar u ocultar contraseña",
                                        tint = currentTheme.textColorSecondary
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            textStyle = TextStyle(
                                color = currentTheme.textColorPrimary,
                                fontFamily = customization.fontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = if (isMonochrome) Color.White else lockedTheme.primaryColor,
                                unfocusedBorderColor = currentTheme.textColorSecondary.copy(alpha = 0.4f),
                                cursorColor = if (isMonochrome) Color.White else lockedTheme.primaryColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (passwordError != null) {
                            Text(
                                text = passwordError!!,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = if (isMonochrome) Color.White else Color(0xFFFF6E6E)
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
                                passwordError = "Contraseña incorrecta. Acceso denegado."
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMonochrome) Color.White else lockedTheme.primaryColor
                        )
                    ) {
                        Text(
                            text = "Desbloquear",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (isMonochrome || lockedTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDevThemeToUnlock = null }) {
                        Text(
                            text = "Cancelar",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )
                    }
                }
            )
        }

        // Ad-Locked Theme Blocked Dialog
        pendingAdThemeToUnlock?.let { lockedTheme ->
            AlertDialog(
                modifier = Modifier.graphicsLayer {
                    renderEffect = grayscaleRenderEffect
                },
                onDismissRequest = { pendingAdThemeToUnlock = null },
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
                                text = "Tema Bloqueado",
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
                    Text(
                        text = "Este tema se desbloqueará con anuncios próximamente.\n\nActualmente los anuncios no están disponibles, por lo que este tema se encuentra bloqueado.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                        color = currentTheme.textColorSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { pendingAdThemeToUnlock = null },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMonochrome) Color.White else lockedTheme.primaryColor
                        )
                    ) {
                        Text(
                            text = "Entendido",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (isMonochrome || lockedTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                        )
                    }
                }
            )
        }

        // Restart Confirmation Dialog when selecting a new theme
        if (pendingThemeToConfirm != null) {
            val targetTheme = pendingThemeToConfirm!!
            AlertDialog(
                modifier = Modifier.graphicsLayer {
                    renderEffect = grayscaleRenderEffect
                },
                onDismissRequest = { pendingThemeToConfirm = null },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = if (isMonochrome) Color.White else targetTheme.primaryColor
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cambiar Tema e Icono",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                    }
                },
                text = {
                    Text(
                        text = "Se aplicará el tema \"${targetTheme.title}\" y su icono personalizado.\n\nLa aplicación se reiniciará para aplicar los cambios correctamente.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                        color = currentTheme.textColorSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val themeToApply = targetTheme
                            pendingThemeToConfirm = null
                            onThemeSelect(themeToApply)
                            AppThemeIconManager.applyThemeAndRestartApp(context, themeToApply)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMonochrome) Color.White else targetTheme.primaryColor
                        )
                    ) {
                        Text(
                            text = "Aplicar y Reiniciar",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (isMonochrome || targetTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingThemeToConfirm = null }) {
                        Text(
                            text = "Cancelar",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )
                    }
                },
                containerColor = currentTheme.cardContainerColor
            )
        }
    }
}
