package com.example.rio_player.ui.components

import com.example.rio_player.BuildConfig

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.rio_player.R
import com.example.rio_player.data.AppUpdateManager
import com.example.rio_player.data.ReleaseInfo
import com.example.rio_player.data.UpdateCheckResult
import com.example.rio_player.ui.i18n.LocalAppLanguage
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.launch

data class RelatedAppInfo(
    val id: String,
    val title: String,
    val description: String,
    val iconResId: Int?,
    val isCurrentApp: Boolean = false,
    val statusText: String = "Instalada"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelatedAppsScreen(
    currentTheme: PlayerThemeOption,
    onBackClick: () -> Unit,
    hasUpdateAvailable: Boolean = false,
    onUpdateClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customization = currentTheme.getCustomization()

    var showPasswordDialog by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var isPasswordVisible by remember { mutableStateOf(false) }

    var isCheckingRioFinance by remember { mutableStateOf(false) }
    var rioFinanceRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var rioFinanceErrorDialog by remember { mutableStateOf<String?>(null) }

    val isRioFinanceInstalled = remember {
        AppUpdateManager.isPackageInstalled(context, "com.example.rio_finance") ||
        AppUpdateManager.isPackageInstalled(context, "com.crishdz.riofinance") ||
        AppUpdateManager.isPackageInstalled(context, "com.rio.finance")
    }

    val lang = LocalAppLanguage.current
    val appsList = listOf(
        RelatedAppInfo(
            id = "rio_player",
            title = "Rio Player",
            description = tr("Reproductor de Música Personalizada hecho por YO", "Custom Music Player made by ME"),
            iconResId = R.drawable.logo_nut_player_blue,
            isCurrentApp = true,
            statusText = if (hasUpdateAvailable) tr("Actualizar", "Update") else tr("Instalado", "Installed")
        ),
        RelatedAppInfo(
            id = "rio_finanzas",
            title = "Rio Finanzas",
            description = tr("Aplicación oficial para Manejar Finanzas Personales", "Official app for Personal Finance Management"),
            iconResId = null,
            isCurrentApp = false,
            statusText = if (isRioFinanceInstalled) tr("Actualizar", "Update") else tr("Instalar / Descargar", "Install / Download")
        )
    )

    Box(modifier = modifier.fillMaxSize()) {
        SpecialThemeBackgroundOverlay(theme = currentTheme)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Apps, contentDescription = null, tint = currentTheme.primaryColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Apps Relacionadas", "Related Apps"),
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
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    item {
                        Column {
                            Text(
                                text = "Rio Apps",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Aplicaciones de la Suite Rio",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary
                            )
                        }
                    }

                    items(appsList, key = { it.id }) { app ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(currentTheme.primaryColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (app.iconResId != null) {
                                            Image(
                                                painter = painterResource(id = app.iconResId),
                                                contentDescription = app.title,
                                                colorFilter = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) {
                                                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                                                } else null,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.RocketLaunch,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.textColorPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = app.description,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                            color = currentTheme.textColorSecondary
                                        )
                                    }
                                }

                                HorizontalDivider(color = currentTheme.primaryColor.copy(alpha = 0.15f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (app.isCurrentApp) {
                                        if (hasUpdateAvailable) {
                                            Button(
                                                onClick = onUpdateClick,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = currentTheme.primaryColor,
                                                    contentColor = Color.Black
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.SystemUpdate,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = tr("Actualizar", "Update"),
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    )
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = { },
                                                enabled = false,
                                                colors = ButtonDefaults.buttonColors(
                                                    disabledContainerColor = currentTheme.primaryColor.copy(alpha = 0.3f),
                                                    disabledContentColor = currentTheme.primaryColor
                                                )
                                            ) {
                                                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = tr("Instalado", "Installed"),
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    )
                                                )
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                passwordInput = ""
                                                passwordError = null
                                                showPasswordDialog = true
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = currentTheme.primaryColor,
                                                contentColor = Color.Black
                                            )
                                        ) {
                                            Icon(
                                                imageVector = if (isRioFinanceInstalled) Icons.Default.SystemUpdate else Icons.Default.Download,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isRioFinanceInstalled) tr("Actualizar", "Update") else tr("Instalar", "Install"),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                )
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

        // Dialog 1: Password Protection Dialog for Rio Finance
        if (showPasswordDialog) {
            AlertDialog(
                onDismissRequest = { showPasswordDialog = false },
                containerColor = currentTheme.cardContainerColor,
                shape = customization.cardShape,
                icon = {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(currentTheme.primaryColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = currentTheme.primaryColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                title = {
                    Text(
                        text = "🔑 Código de Acceso",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Introduce la contraseña autorizada para descargar e instalar Rio Finanzas:",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                passwordInput = it
                                passwordError = null
                            },
                            label = { Text("Contraseña de Acceso", fontFamily = customization.fontFamily) },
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
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (passwordError != null) {
                            Text(
                                text = passwordError!!,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = Color(0xFFFF5252)
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (passwordInput.trim() == BuildConfig.ADMIN_ACCESS_PASSWORD) {
                                showPasswordDialog = false
                                passwordError = null
                                isCheckingRioFinance = true
                                scope.launch {
                                    val result = AppUpdateManager.checkForUpdateForRepo(
                                        owner = "CrisHDZ552",
                                        repo = "Rio_Finance",
                                        forceAvailableIfFound = true,
                                        context = context
                                    )
                                    isCheckingRioFinance = false
                                    when (result) {
                                        is UpdateCheckResult.UpdateAvailable -> {
                                            rioFinanceRelease = result.release
                                        }
                                        is UpdateCheckResult.UpToDate -> {
                                            rioFinanceRelease = ReleaseInfo(
                                                tagName = "v1.0.0",
                                                versionName = result.latestVersion,
                                                releaseTitle = "Rio Finanzas v${result.latestVersion}",
                                                changelog = "Instalación oficial de Rio Finanzas.",
                                                apkDownloadUrl = "https://github.com/CrisHDZ552/Rio_Finance/releases/latest",
                                                apkFileName = "rio_finance.apk",
                                                apkSizeBytes = 0L,
                                                htmlUrl = "https://github.com/CrisHDZ552/Rio_Finance/releases"
                                            )
                                        }
                                        is UpdateCheckResult.NetworkBlocked -> {
                                            rioFinanceErrorDialog = result.message
                                        }
                                        is UpdateCheckResult.Error -> {
                                            rioFinanceErrorDialog = result.message
                                        }
                                        is UpdateCheckResult.NotConfigured -> {
                                            rioFinanceErrorDialog = tr(lang, "Servicio de descarga de Rio Finanzas no configurado.", "Rio Finanzas download service is not configured.")
                                        }
                                    }
                                }
                            } else {
                                passwordError = tr(lang, "Contraseña incorrecta. Acceso denegado.", "Incorrect password. Access denied.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = currentTheme.primaryColor,
                            contentColor = Color.Black
                        )
                    ) {
                        Text(
                            text = "Acceder / Descargar",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            )
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPasswordDialog = false }) {
                        Text(
                            text = "Cancelar",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorSecondary
                        )
                    }
                }
            )
        }

        // Dialog 2: Loading Status Indicator while querying GitHub for Rio Finance
        if (isCheckingRioFinance) {
            AlertDialog(
                onDismissRequest = { },
                containerColor = currentTheme.cardContainerColor,
                shape = customization.cardShape,
                confirmButton = { },
                text = {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = currentTheme.primaryColor
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Buscando paquete de Rio Finanzas...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                            color = currentTheme.textColorPrimary
                        )
                    }
                }
            )
        }

        // Dialog 3: Download & Installation Dialog for Rio Finance
        if (rioFinanceRelease != null) {
            AppUpdateDialog(
                release = rioFinanceRelease!!,
                currentVersion = if (isRioFinanceInstalled) "1.0.0" else "No instalada",
                currentTheme = currentTheme,
                dialogTitleOverride = if (isRioFinanceInstalled) "¡Actualizar Rio Finanzas!" else "¡Instalar Rio Finanzas!",
                onDismiss = { rioFinanceRelease = null }
            )
        }

        // Dialog 4: Error Dialog if Rio Finance Release/APK is not found
        if (rioFinanceErrorDialog != null) {
            AlertDialog(
                onDismissRequest = { rioFinanceErrorDialog = null },
                containerColor = currentTheme.cardContainerColor,
                shape = customization.cardShape,
                title = {
                    Text(
                        text = "Rio Finanzas",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorPrimary
                    )
                },
                text = {
                    Text(
                        text = rioFinanceErrorDialog!!,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                        color = currentTheme.textColorSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { rioFinanceErrorDialog = null },
                        colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primaryColor)
                    ) {
                        Text(
                            text = "Aceptar",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = Color.Black
                        )
                    }
                }
            )
        }
    }
}

