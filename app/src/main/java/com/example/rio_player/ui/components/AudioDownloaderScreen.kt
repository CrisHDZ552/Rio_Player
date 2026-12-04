package com.example.rio_player.ui.components

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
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
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.DetectedProblem
import com.example.rio_player.data.NetworkAccessDecision
import com.example.rio_player.data.NetworkPolicyBlockedException
import com.example.rio_player.data.NetworkUsageManager
import com.example.rio_player.data.ProblemCategory
import com.example.rio_player.data.ProblemSeverity
import com.example.rio_player.player.AudioPlayerManager
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class SearchResultItem(
    val videoId: String,
    val title: String,
    val author: String,
    val durationText: String,
    val webUrl: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioDownloaderScreen(
    currentTheme: PlayerThemeOption,
    onBackClick: () -> Unit,
    onDownloadCompleted: () -> Unit,
    onReportBugClick: (DetectedProblem) -> Unit = {},
    modifier: Modifier = Modifier,
    playerManager: AudioPlayerManager? = null
) {
    val context = LocalContext.current
    val customization = currentTheme.getCustomization()
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<SearchResultItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }

    var selectedTargetFolder by remember { mutableStateOf(getSavedDownloadFolder(context)) }
    var isFolderDropdownExpanded by remember { mutableStateOf(false) }

    var activePreviewSong by remember { mutableStateOf<SearchResultItem?>(null) }
    var isPreviewLoading by remember { mutableStateOf(false) }

    val isPlayingState = playerManager?.isPlaying?.collectAsState()
    val isPlaying = isPlayingState?.value ?: false
    val networkUsageSettings by NetworkUsageManager.settings.collectAsState()
    val currentNetworkDecision = remember(networkUsageSettings) {
        NetworkUsageManager.checkNetworkAllowed(context)
    }

    var directMp3Url by remember { mutableStateOf("") }
    var mp3Title by remember { mutableStateOf("") }
    var isDownloading by remember { mutableStateOf(false) }

    var showProgressDialog by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(-1f) }
    var statusText by remember { mutableStateOf("Iniciando...") }
    var isDownloadFinished by remember { mutableStateOf(false) }
    var lastDownloadErrorProblem by remember { mutableStateOf<DetectedProblem?>(null) }
    val toastState = rememberRioToastState()

    var showBetaWarningDialog by remember {
        mutableStateOf(!hasAcknowledgedDownloaderBeta(context))
    }

    val availableFolderOptions = listOf(
        "Music" to "📁 /Música (Predeterminada)",
        "Download" to "📁 /Downloads (Descargas)",
        "Music/RioPlayer" to "📁 /Música/RioPlayer",
        "Podcasts" to "📁 /Podcasts"
    )

    if (showBetaWarningDialog) {
        AlertDialog(
            onDismissRequest = {
                showBetaWarningDialog = false
                onBackClick()
            },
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
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = currentTheme.primaryColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Función Beta (Fase temprana)",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = currentTheme.textColorPrimary
                )
            },
            text = {
                Text(
                    text = "La opción de Descargar MP3 se encuentra en una fase temprana de desarrollo y puede presentar fallos o resultados inestables.\n\nSe recomienda abstenerse de su uso por el momento hasta próximas actualizaciones.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = customization.fontFamily
                    ),
                    color = currentTheme.textColorSecondary
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        saveDownloaderBetaAcknowledged(context)
                        showBetaWarningDialog = false
                    }
                ) {
                    Text(
                        text = "Entiendo, continuar",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = customization.fontFamily
                        ),
                        color = currentTheme.textColorSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBetaWarningDialog = false
                        onBackClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primaryColor)
                ) {
                    Text(
                        text = "Volver",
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

    Box(modifier = modifier.fillMaxSize()) {
        SpecialThemeBackgroundOverlay(theme = currentTheme)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { RioToastHost(toastState = toastState, theme = currentTheme) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = currentTheme.primaryColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "MP3 Malvados y Asociados",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = currentTheme.primaryColor.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "BETA",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.primaryColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
                    // Banner informativo de Función Beta
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(containerColor = currentTheme.primaryColor.copy(alpha = 0.14f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = currentTheme.primaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Función BETA en fase temprana: se recomienda abstenerse de su uso mientras seguimos estabilizándola.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorPrimary
                                )
                            }
                        }
                    }

                    // Banner si el usuario bloqueó el uso de datos / Wi-Fi en Ajustes
                    if (currentNetworkDecision is NetworkAccessDecision.Blocked) {
                        item {
                            val blockedMsg = NetworkUsageManager.getBlockedMessage(context, currentNetworkDecision.reason)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = customization.cardShape,
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFB74D).copy(alpha = 0.16f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudOff,
                                        contentDescription = null,
                                        tint = Color(0xFFFFB74D),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = blockedMsg,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Section 1: Integrated Responsive Search Bar (Audius - Catálogo Musical Abierto)
                    item {
                        val runSearch: () -> Unit = {
                            val netCheck = NetworkUsageManager.checkNetworkAllowed(context)
                            if (netCheck is NetworkAccessDecision.Blocked) {
                                toastState.show(NetworkUsageManager.getBlockedMessage(context, netCheck.reason), durationMs = 3600L)
                            } else if (searchQuery.isNotBlank() && !isSearching) {
                                isSearching = true
                                hasSearched = true
                                scope.launch {
                                    val items = fetchAudiusSearchResults(searchQuery)
                                    searchResults = items
                                    isSearching = false
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Buscar Canción o Artista (Audius) 🔍",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorPrimary
                                )

                                Text(
                                    text = "Plataforma musical abierta tipo SoundCloud con streaming y descarga en MP3 (320 kbps).",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = currentTheme.textColorSecondary
                                )

                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Buscar canción, artista, remix o género...", color = currentTheme.textColorSecondary, fontFamily = customization.fontFamily) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                                    trailingIcon = {
                                        IconButton(
                                            onClick = runSearch,
                                            enabled = !isSearching
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = "Buscar",
                                                tint = currentTheme.primaryColor
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = currentTheme.primaryColor,
                                        unfocusedBorderColor = currentTheme.textColorSecondary.copy(alpha = 0.4f)
                                    )
                                )

                                if (isSearching) {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = currentTheme.primaryColor,
                                        trackColor = currentTheme.primaryColor.copy(alpha = 0.2f)
                                    )
                                }
                            }
                        }
                    }

                    // Section 2: Destination Folder Choice Selector Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(imageVector = Icons.Default.Folder, contentDescription = null, tint = currentTheme.primaryColor)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) "Carpeta de Destino de Descargas" else "Carpeta de Destino de Descargas 📁",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )
                                }

                                Text(
                                    text = "Elige dónde deseas que se guarden tus archivos MP3 descargados:",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = currentTheme.textColorSecondary
                                )

                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { isFolderDropdownExpanded = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val rawLabel = availableFolderOptions.find { it.first == selectedTargetFolder }?.second
                                            ?: "📁 /$selectedTargetFolder"
                                        val displayLabel = if (currentTheme == PlayerThemeOption.MICHX_MONOCHROME) {
                                            rawLabel.replace("📁 ", "").trim()
                                        } else rawLabel

                                        Text(
                                            text = displayLabel,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily),
                                            color = currentTheme.primaryColor
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = isFolderDropdownExpanded,
                                        onDismissRequest = { isFolderDropdownExpanded = false }
                                    ) {
                                        availableFolderOptions.forEach { (folderKey, folderLabel) ->
                                            DropdownMenuItem(
                                                text = { Text(text = folderLabel, fontFamily = customization.fontFamily) },
                                                onClick = {
                                                    selectedTargetFolder = folderKey
                                                    saveDownloadFolder(context, folderKey)
                                                    isFolderDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Section 2.5: Active Preview Player Card (Barra de Vista Previa e Interacción)
                    if (activePreviewSong != null) {
                        item {
                            val totalDurationSec = remember(activePreviewSong!!.durationText) {
                                parseDurationToSeconds(activePreviewSong!!.durationText)
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = customization.cardShape,
                                colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(currentTheme.primaryColor.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(imageVector = Icons.Default.MusicNote, contentDescription = null, tint = currentTheme.primaryColor)
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = activePreviewSong!!.title,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = customization.fontFamily
                                                    ),
                                                    color = currentTheme.textColorPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (isPreviewLoading) "Obteniendo audio de vista previa..." else activePreviewSong!!.author,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                    color = if (isPreviewLoading) currentTheme.primaryColor else currentTheme.textColorSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        IconButton(
                                            onClick = { playerManager?.togglePlayPause(theme = currentTheme) },
                                            enabled = !isPreviewLoading
                                        ) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = "Reproducir / Pausar",
                                                tint = currentTheme.primaryColor,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }

                                    // Barra para Adelantar / Atrasar Vista Previa (Seek Bar — solo se suscribe al tiempo cuando hay preview activa)
                                    if (!isPreviewLoading) {
                                        val previewPosState = playerManager?.currentPositionSeconds?.collectAsState()
                                        val currentPositionSeconds = previewPosState?.value ?: 0
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                val currentFormatted = "%02d:%02d".format(currentPositionSeconds / 60, currentPositionSeconds % 60)
                                                Text(
                                                    text = currentFormatted,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                    color = currentTheme.primaryColor
                                                )
                                                Text(
                                                    text = activePreviewSong!!.durationText.ifBlank { "03:00" },
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                    color = currentTheme.textColorSecondary
                                                )
                                            }

                                            Slider(
                                                value = currentPositionSeconds.coerceIn(0, totalDurationSec).toFloat(),
                                                onValueChange = { newSecs ->
                                                    playerManager?.seekToSeconds(newSecs.toInt())
                                                },
                                                valueRange = 0f..totalDurationSec.toFloat(),
                                                colors = SliderDefaults.colors(
                                                    thumbColor = currentTheme.primaryColor,
                                                    activeTrackColor = currentTheme.primaryColor,
                                                    inactiveTrackColor = currentTheme.textColorSecondary.copy(alpha = 0.3f)
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Empty Search State
                    if (hasSearched && !isSearching && searchResults.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = customization.cardShape,
                                colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                            ) {
                                Text(
                                    text = "No se encontraron canciones para \"$searchQuery\". Prueba con otro artista, título o género.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                                    color = currentTheme.textColorSecondary,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    // Section 3: Search Results with Preview ▶️ and Download ⬇️ Buttons
                    if (searchResults.isNotEmpty()) {
                        item {
                            Text(
                                text = "Canciones Encontradas (${searchResults.size}) 🎵",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor
                            )
                        }

                        items(searchResults, key = { it.videoId }) { item ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = customization.cardShape,
                                colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(currentTheme.primaryColor.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = currentTheme.primaryColor
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.author} ${if (item.durationText.isNotBlank()) "• ${item.durationText}" else ""}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                                color = currentTheme.textColorSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = currentTheme.primaryColor.copy(alpha = 0.15f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Vista Previa Button ▶️
                                        OutlinedButton(
                                            onClick = {
                                                val netCheck = NetworkUsageManager.checkNetworkAllowed(context)
                                                if (netCheck is NetworkAccessDecision.Blocked) {
                                                    toastState.show(
                                                        NetworkUsageManager.getBlockedMessage(context, netCheck.reason),
                                                        durationMs = 3600L
                                                    )
                                                    return@OutlinedButton
                                                }
                                                activePreviewSong = item
                                                isPreviewLoading = true
                                                scope.launch {
                                                    val resolved = fetchDirectAudioStream(item.webUrl)
                                                    if (resolved != null && (resolved.url.startsWith("http://") || resolved.url.startsWith("https://"))) {
                                                        val durationSec = resolved.durationSeconds ?: parseDurationToSeconds(item.durationText)
                                                        val resolvedDurationText = "%02d:%02d".format(durationSec / 60, durationSec % 60)
                                                        activePreviewSong = item.copy(durationText = resolvedDurationText)
                                                        val previewSong = Song(
                                                            id = resolved.url,
                                                            title = item.title,
                                                            artist = item.author,
                                                            album = "Audius",
                                                            durationSeconds = durationSec,
                                                            gradientColors = listOf(currentTheme.primaryColor, currentTheme.secondaryColor)
                                                        )
                                                        playerManager?.playSong(previewSong, currentTheme)
                                                        toastState.show("Reproduciendo vista previa (${resolved.extension.uppercase()}) 🎵")
                                                    } else {
                                                        activePreviewSong = null
                                                        toastState.show("No se pudo cargar la vista previa de esta pista")
                                                    }
                                                    isPreviewLoading = false
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Vista Previa", modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Vista Previa ▶️", style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily))
                                        }

                                        // Descargar Button ⬇️
                                        Button(
                                            onClick = {
                                                val netCheck = NetworkUsageManager.checkNetworkAllowed(context)
                                                if (netCheck is NetworkAccessDecision.Blocked) {
                                                    toastState.show(
                                                        NetworkUsageManager.getBlockedMessage(context, netCheck.reason),
                                                        durationMs = 3600L
                                                    )
                                                    return@Button
                                                }
                                                directMp3Url = item.webUrl
                                                mp3Title = item.title

                                                isDownloading = true
                                                showProgressDialog = true
                                                downloadProgress = -1f
                                                statusText = "Obteniendo enlace de audio válido..."
                                                isDownloadFinished = false
                                                lastDownloadErrorProblem = null

                                                scope.launch {
                                                    startAudioDownloadFlow(
                                                        context = context,
                                                        targetFolder = selectedTargetFolder,
                                                        url = item.webUrl,
                                                        title = item.title,
                                                        artist = item.author,
                                                        onProgress = { progress, msg ->
                                                            downloadProgress = progress
                                                            statusText = msg
                                                        },
                                                        onSuccess = {
                                                            isDownloading = false
                                                            downloadProgress = 1f
                                                            statusText = "¡Canción guardada e importada en /$selectedTargetFolder! 🎵"
                                                            isDownloadFinished = true
                                                            lastDownloadErrorProblem = null
                                                            scope.launch {
                                                                delay(800)
                                                                onDownloadCompleted()
                                                            }
                                                        },
                                                        onError = { errorMsg ->
                                                            isDownloading = false
                                                            downloadProgress = 0f
                                                            statusText = "Error: $errorMsg"
                                                            isDownloadFinished = true
                                                            lastDownloadErrorProblem = if (NetworkUsageManager.checkNetworkAllowed(context) is NetworkAccessDecision.Blocked) {
                                                                null
                                                            } else {
                                                                BugReportManager.recordProblem(
                                                                    context = context,
                                                                    category = ProblemCategory.DOWNLOAD_ERROR,
                                                                    severity = ProblemSeverity.INFO_WARNING,
                                                                    titleEs = "Fallo al descargar MP3",
                                                                    titleEn = "MP3 download failed",
                                                                    summaryEs = errorMsg,
                                                                    summaryEn = errorMsg,
                                                                    technicalDetails = "Track: ${item.title}\nFolder: $selectedTargetFolder\nError: $errorMsg"
                                                                )
                                                            }
                                                        }
                                                    )
                                                }
                                            },
                                            enabled = !isDownloading,
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primaryColor)
                                        ) {
                                            Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Descargar ⬇️", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Section 4: Optional Direct URL Import Box
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            colors = CardDefaults.cardColors(containerColor = currentTheme.cardContainerColor)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Importación Manual por URL Directa 🔗",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorPrimary
                                )

                                OutlinedTextField(
                                    value = mp3Title,
                                    onValueChange = { mp3Title = it },
                                    label = { Text("Nombre personalizado (ej. MiCancion.mp3)", color = currentTheme.textColorSecondary) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = currentTheme.primaryColor,
                                        unfocusedBorderColor = currentTheme.textColorSecondary.copy(alpha = 0.4f)
                                    )
                                )

                                OutlinedTextField(
                                    value = directMp3Url,
                                    onValueChange = { directMp3Url = it },
                                    label = { Text("Pegar enlace directo de audio o video", color = currentTheme.textColorSecondary) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = currentTheme.primaryColor,
                                        unfocusedBorderColor = currentTheme.textColorSecondary.copy(alpha = 0.4f)
                                    )
                                )

                                Button(
                                    onClick = {
                                        val netCheck = NetworkUsageManager.checkNetworkAllowed(context)
                                        if (netCheck is NetworkAccessDecision.Blocked) {
                                            toastState.show(
                                                NetworkUsageManager.getBlockedMessage(context, netCheck.reason),
                                                durationMs = 3600L
                                            )
                                            return@Button
                                        }
                                        if (directMp3Url.isNotBlank()) {
                                            isDownloading = true
                                            showProgressDialog = true
                                            downloadProgress = -1f
                                            statusText = "Obteniendo audio MP3..."
                                            isDownloadFinished = false
                                            lastDownloadErrorProblem = null

                                            val titleToUse = mp3Title.ifBlank { "Audio_Descargado_${System.currentTimeMillis() / 1000}" }

                                            scope.launch {
                                                startAudioDownloadFlow(
                                                    context = context,
                                                    targetFolder = selectedTargetFolder,
                                                    url = directMp3Url,
                                                    title = titleToUse,
                                                    onProgress = { progress, message ->
                                                        downloadProgress = progress
                                                        statusText = message
                                                    },
                                                    onSuccess = {
                                                        isDownloading = false
                                                        downloadProgress = 1f
                                                        statusText = "¡Canción guardada en /$selectedTargetFolder! 🎵"
                                                        isDownloadFinished = true
                                                        lastDownloadErrorProblem = null
                                                        scope.launch {
                                                            delay(800)
                                                            onDownloadCompleted()
                                                        }
                                                    },
                                                    onError = { errorMsg ->
                                                        isDownloading = false
                                                        downloadProgress = 0f
                                                        statusText = "Error: $errorMsg"
                                                        isDownloadFinished = true
                                                        lastDownloadErrorProblem = if (NetworkUsageManager.checkNetworkAllowed(context) is NetworkAccessDecision.Blocked) {
                                                            null
                                                        } else {
                                                            BugReportManager.recordProblem(
                                                                context = context,
                                                                category = ProblemCategory.DOWNLOAD_ERROR,
                                                                severity = ProblemSeverity.INFO_WARNING,
                                                                titleEs = "Fallo al descargar enlace directo",
                                                                titleEn = "Direct link download failed",
                                                                summaryEs = errorMsg,
                                                                summaryEn = errorMsg,
                                                                technicalDetails = "Title: $titleToUse\nFolder: $selectedTargetFolder\nError: $errorMsg"
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        } else {
                                            toastState.show("Introduce o pega un enlace de audio")
                                        }
                                    },
                                    enabled = !isDownloading,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = currentTheme.primaryColor)
                                ) {
                                    Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = Color.Black)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isDownloading) "Descargando..." else "Descargar enlace directo ⬇️",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Progress Dialog Box (Cuadrito de Progreso)
        if (showProgressDialog) {
            AlertDialog(
                onDismissRequest = {
                    if (isDownloadFinished) showProgressDialog = false
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = currentTheme.primaryColor
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Descargando Música 🎵",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = mp3Title.ifBlank { "Canción MP3" },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.primaryColor
                        )

                        if (downloadProgress >= 0f) {
                            LinearProgressIndicator(
                                progress = { downloadProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = currentTheme.primaryColor,
                                trackColor = currentTheme.primaryColor.copy(alpha = 0.2f)
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = currentTheme.primaryColor,
                                trackColor = currentTheme.primaryColor.copy(alpha = 0.2f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                color = currentTheme.textColorSecondary,
                                modifier = Modifier.weight(1f)
                            )

                            if (downloadProgress >= 0f) {
                                Text(
                                    text = "${(downloadProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.primaryColor
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    if (isDownloadFinished) {
                        Button(
                            onClick = { showProgressDialog = false },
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
                },
                dismissButton = {
                    val errProblem = lastDownloadErrorProblem
                    if (isDownloadFinished && errProblem != null) {
                        TextButton(
                            onClick = {
                                showProgressDialog = false
                                onReportBugClick(errProblem)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.BugReport,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Reportar fallo",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor
                            )
                        }
                    }
                },
                containerColor = currentTheme.cardContainerColor
            )
        }
    }
}

private fun parseDurationToSeconds(text: String): Int {
    if (text.isBlank()) return 180
    try {
        val parts = text.split(":")
        if (parts.size == 2) {
            val min = parts[0].trim().toIntOrNull() ?: 0
            val sec = parts[1].trim().toIntOrNull() ?: 0
            return (min * 60 + sec).coerceAtLeast(10)
        } else if (parts.size == 3) {
            val hrs = parts[0].trim().toIntOrNull() ?: 0
            val min = parts[1].trim().toIntOrNull() ?: 0
            val sec = parts[2].trim().toIntOrNull() ?: 0
            return (hrs * 3600 + min * 60 + sec).coerceAtLeast(10)
        }
    } catch (_: Exception) {}
    return 180
}

private fun getSavedDownloadFolder(context: Context): String {
    val prefs = context.getSharedPreferences("rio_player_playback_state", Context.MODE_PRIVATE)
    return prefs.getString("download_folder", "Music") ?: "Music"
}

private fun saveDownloadFolder(context: Context, folder: String) {
    val prefs = context.getSharedPreferences("rio_player_playback_state", Context.MODE_PRIVATE)
    prefs.edit().putString("download_folder", folder).apply()
}

private const val AUDIUS_APP_NAME = "RioPlayer"
private const val ARCHIVE_USER_AGENT = "RioPlayer/1.0 (Android Audio Player)"

private suspend fun resolveAudiusHosts(): List<String> = withContext(Dispatchers.IO) {
    if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
        return@withContext emptyList()
    }
    val hosts = mutableListOf<String>()
    var conn: HttpURLConnection? = null
    try {
        conn = URL("https://api.audius.co").openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("User-Agent", ARCHIVE_USER_AGENT)
        conn.setRequestProperty("Accept", "application/json")
        conn.connectTimeout = 5000
        conn.readTimeout = 5000
        if (conn.responseCode == 200) {
            val responseText = conn.inputStream.bufferedReader().readText()
            val dataArray = JSONObject(responseText).optJSONArray("data")
            if (dataArray != null) {
                for (i in 0 until dataArray.length().coerceAtMost(4)) {
                    val host = dataArray.optString(i).trim().trimEnd('/')
                    if (host.startsWith("https://")) {
                        hosts.add(host)
                    }
                }
            }
        }
    } catch (e: Exception) {
        Log.e("AudioDownloader", "Audius host discovery failed, using fallbacks", e)
    } finally {
        conn?.disconnect()
    }

    val fallbacks = listOf(
        "https://discoveryprovider.audius.co",
        "https://discoveryprovider2.audius.co",
        "https://api.audius.co"
    )
    for (fb in fallbacks) {
        if (!hosts.contains(fb)) hosts.add(fb)
    }
    return@withContext hosts
}

private suspend fun fetchAudiusSearchResults(query: String): List<SearchResultItem> = withContext(Dispatchers.IO) {
    if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
        return@withContext emptyList()
    }
    val cleanQuery = query.trim()
    if (cleanQuery.isBlank()) return@withContext emptyList()

    val encodedQuery = Uri.encode(cleanQuery)
    val hosts = resolveAudiusHosts()

    for (host in hosts) {
        var conn: HttpURLConnection? = null
        try {
            val apiUrl = "$host/v1/tracks/search?query=$encodedQuery&app_name=$AUDIUS_APP_NAME"
            conn = URL(apiUrl).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", ARCHIVE_USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            conn.connectTimeout = 7000
            conn.readTimeout = 7000

            if (conn.responseCode == 200) {
                val responseText = conn.inputStream.bufferedReader().readText()
                val data = JSONObject(responseText).optJSONArray("data")
                if (data != null) {
                    val results = mutableListOf<SearchResultItem>()
                    for (i in 0 until data.length().coerceAtMost(15)) {
                        val track = data.getJSONObject(i)
                        if (track.optBoolean("is_stream_gated", false)) continue
                        if (!track.optBoolean("is_streamable", true)) continue

                        val trackId = track.optString("id").trim()
                        val title = track.optString("title").trim()
                        if (trackId.isBlank() || title.isBlank()) continue

                        val userObj = track.optJSONObject("user")
                        val artistName = userObj?.optString("name")?.trim()
                            ?.ifBlank { userObj.optString("handle").trim() }
                            ?.ifBlank { "Artista" }
                            ?: "Artista"
                        val durationSec = track.optInt("duration", 0)
                        val durationText = if (durationSec > 0) {
                            "${durationSec / 60}:${"%02d".format(durationSec % 60)}"
                        } else ""

                        val streamUrl = "$host/v1/tracks/${Uri.encode(trackId)}/stream?app_name=$AUDIUS_APP_NAME"
                        results.add(
                            SearchResultItem(
                                videoId = trackId,
                                title = title,
                                author = artistName,
                                durationText = durationText,
                                webUrl = streamUrl
                            )
                        )
                    }
                    return@withContext results
                }
            }
        } catch (e: Exception) {
            Log.e("AudioDownloader", "Audius search failed on $host", e)
        } finally {
            conn?.disconnect()
        }
    }

    return@withContext emptyList()
}

private fun extractArchiveIdentifier(url: String): String? {
    return try {
        val uri = Uri.parse(url.trim())
        val host = uri.host?.lowercase() ?: return null
        if (!host.endsWith("archive.org")) return null
        val segments = uri.pathSegments
        if (segments.size >= 2 && (segments[0] == "details" || segments[0] == "metadata" || segments[0] == "download")) {
            segments[1].takeIf { it.isNotBlank() }
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }
}

private data class ResolvedAudioStream(
    val url: String,
    val mimeType: String,
    val extension: String,
    val durationSeconds: Int? = null
)

private data class DetectedAudioFormat(
    val mimeType: String,
    val extension: String
)

private fun mimeToExtension(mimeType: String): String {
    val clean = mimeType.substringBefore(";").trim().lowercase()
    return when {
        clean.contains("mpeg") || clean.contains("mp3") -> "mp3"
        clean.contains("mp4") || clean.contains("m4a") || clean.contains("aac") -> "m4a"
        clean.contains("ogg") || clean.contains("opus") -> "ogg"
        clean.contains("flac") -> "flac"
        clean.contains("wav") -> "wav"
        clean.contains("webm") -> "webm"
        else -> "m4a"
    }
}

private fun looksLikeWebOrTextPayload(bytes: ByteArray, length: Int): Boolean {
    if (length <= 0) return true
    val previewLen = length.coerceAtMost(256)
    val header = String(bytes, 0, previewLen, Charsets.UTF_8).trimStart().lowercase()
    return header.startsWith("<!doctype") ||
        header.startsWith("<html") ||
        header.startsWith("<head") ||
        header.startsWith("<?xml") ||
        header.startsWith("<body") ||
        header.startsWith("<script") ||
        header.startsWith("{\"") ||
        header.startsWith("[{\"")
}

private fun detectAudioFormatFromMagicBytes(bytes: ByteArray, length: Int): DetectedAudioFormat? {
    if (length < 4) return null
    val b0 = bytes[0].toInt() and 0xFF
    val b1 = bytes[1].toInt() and 0xFF
    val b2 = bytes[2].toInt() and 0xFF
    val b3 = bytes[3].toInt() and 0xFF

    // ID3v2 header (MP3)
    if (b0 == 0x49 && b1 == 0x44 && b2 == 0x33) {
        return DetectedAudioFormat("audio/mpeg", "mp3")
    }
    // MPEG audio frame sync (MP3) or ADTS AAC
    if (b0 == 0xFF && (b1 and 0xE0) == 0xE0) {
        val layer = (b1 shr 1) and 0x03
        return if (layer == 0) {
            DetectedAudioFormat("audio/aac", "aac")
        } else {
            DetectedAudioFormat("audio/mpeg", "mp3")
        }
    }
    // ISO BMFF / MP4 / M4A ("ftyp" at bytes 4..7)
    if (length >= 8 &&
        bytes[4].toInt() == 0x66 &&
        bytes[5].toInt() == 0x74 &&
        bytes[6].toInt() == 0x79 &&
        bytes[7].toInt() == 0x70
    ) {
        return DetectedAudioFormat("audio/mp4", "m4a")
    }
    // Ogg container ("OggS")
    if (b0 == 0x4F && b1 == 0x67 && b2 == 0x67 && b3 == 0x53) {
        return DetectedAudioFormat("audio/ogg", "ogg")
    }
    // FLAC ("fLaC")
    if (b0 == 0x66 && b1 == 0x4C && b2 == 0x61 && b3 == 0x43) {
        return DetectedAudioFormat("audio/flac", "flac")
    }
    // WAV ("RIFF"...."WAVE")
    if (length >= 12 &&
        b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46 &&
        bytes[8].toInt() == 0x57 && bytes[9].toInt() == 0x41 &&
        bytes[10].toInt() == 0x56 && bytes[11].toInt() == 0x45
    ) {
        return DetectedAudioFormat("audio/wav", "wav")
    }
    // Matroska / WebM EBML header (1A 45 DF A3)
    if (b0 == 0x1A && b1 == 0x45 && b2 == 0xDF && b3 == 0xA3) {
        return DetectedAudioFormat("audio/webm", "webm")
    }
    return null
}

private fun extractJsonStringField(obj: JSONObject, key: String): String {
    val raw = obj.opt(key) ?: return ""
    return when (raw) {
        is String -> raw.trim()
        is org.json.JSONArray -> {
            (0 until raw.length())
                .mapNotNull { idx -> raw.optString(idx).takeIf { it.isNotBlank() } }
                .firstOrNull()
                ?.trim()
                ?: ""
        }
        else -> raw.toString().trim()
    }
}

private fun parseArchiveDurationSeconds(lengthRaw: String): Int? {
    val clean = lengthRaw.trim()
    if (clean.isBlank()) return null
    clean.toDoubleOrNull()?.let { sec ->
        if (sec > 0.0) return sec.toInt().coerceAtLeast(1)
    }
    if (clean.contains(":")) {
        return parseDurationToSeconds(clean)
    }
    return null
}

private suspend fun fetchArchiveSearchResults(query: String): List<SearchResultItem> = withContext(Dispatchers.IO) {
    if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
        return@withContext emptyList()
    }
    val sanitized = query.replace(Regex("[()\\[\\]{}:\"*?\\\\^~]"), " ").trim()
    if (sanitized.isBlank()) return@withContext emptyList()

    val encodedTerms = Uri.encode(sanitized)
    val searchUrls = listOf(
        "https://archive.org/advancedsearch.php?q=($encodedTerms)+AND+mediatype:(audio)+AND+(format:%22VBR%20MP3%22+OR+format:%22MP3%22+OR+format:%22Ogg%20Vorbis%22)&fl[]=identifier&fl[]=title&fl[]=creator&sort[]=downloads+desc&rows=15&page=1&output=json",
        "https://archive.org/advancedsearch.php?q=($encodedTerms)+AND+mediatype:(audio)&fl[]=identifier&fl[]=title&fl[]=creator&sort[]=downloads+desc&rows=15&page=1&output=json"
    )

    for (apiUrl in searchUrls) {
        var conn: HttpURLConnection? = null
        try {
            conn = URL(apiUrl).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", ARCHIVE_USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            conn.connectTimeout = 8000
            conn.readTimeout = 8000

            if (conn.responseCode == 200) {
                val responseText = conn.inputStream.bufferedReader().readText()
                val docs = JSONObject(responseText)
                    .optJSONObject("response")
                    ?.optJSONArray("docs")
                if (docs != null && docs.length() > 0) {
                    val results = mutableListOf<SearchResultItem>()
                    for (i in 0 until docs.length()) {
                        val doc = docs.getJSONObject(i)
                        val identifier = doc.optString("identifier").trim()
                        val title = extractJsonStringField(doc, "title")
                        val creator = extractJsonStringField(doc, "creator").ifBlank { "Internet Archive" }

                        if (identifier.isNotBlank() && title.isNotBlank()) {
                            results.add(
                                SearchResultItem(
                                    videoId = identifier,
                                    title = title,
                                    author = creator,
                                    durationText = "Audio Libre",
                                    webUrl = "https://archive.org/details/$identifier"
                                )
                            )
                        }
                    }
                    if (results.isNotEmpty()) return@withContext results
                }
            }
        } catch (e: Exception) {
            Log.e("AudioDownloader", "Internet Archive search failed", e)
        } finally {
            conn?.disconnect()
        }
    }

    return@withContext emptyList()
}

private suspend fun fetchDirectAudioStream(inputUrl: String): ResolvedAudioStream? = withContext(Dispatchers.IO) {
    if (NetworkUsageManager.checkNetworkAllowed() is NetworkAccessDecision.Blocked) {
        return@withContext null
    }
    val cleanInput = inputUrl.trim()
    val lowerInput = cleanInput.lowercase()

    // Direct Audius v1 stream/download URLs (320 kbps MP3)
    if (lowerInput.contains("/v1/tracks/") && (lowerInput.contains("/stream") || lowerInput.contains("/download"))) {
        return@withContext ResolvedAudioStream(cleanInput, "audio/mpeg", "mp3")
    }

    val pathNoQuery = lowerInput.substringBefore("?")
    when {
        pathNoQuery.endsWith(".mp3") -> return@withContext ResolvedAudioStream(cleanInput, "audio/mpeg", "mp3")
        pathNoQuery.endsWith(".m4a") -> return@withContext ResolvedAudioStream(cleanInput, "audio/mp4", "m4a")
        pathNoQuery.endsWith(".wav") -> return@withContext ResolvedAudioStream(cleanInput, "audio/wav", "wav")
        pathNoQuery.endsWith(".ogg") -> return@withContext ResolvedAudioStream(cleanInput, "audio/ogg", "ogg")
        pathNoQuery.endsWith(".flac") -> return@withContext ResolvedAudioStream(cleanInput, "audio/flac", "flac")
        pathNoQuery.endsWith(".aac") -> return@withContext ResolvedAudioStream(cleanInput, "audio/aac", "aac")
    }

    val archiveId = extractArchiveIdentifier(cleanInput)
    if (!archiveId.isNullOrBlank()) {
        var conn: HttpURLConnection? = null
        try {
            val metadataUrl = "https://archive.org/metadata/${Uri.encode(archiveId)}"
            conn = URL(metadataUrl).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", ARCHIVE_USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            conn.connectTimeout = 10000
            conn.readTimeout = 10000

            if (conn.responseCode == 200) {
                val responseText = conn.inputStream.bufferedReader().readText()
                val files = JSONObject(responseText).optJSONArray("files")
                if (files != null) {
                    var bestCandidate: ResolvedAudioStream? = null
                    var bestScore = Int.MIN_VALUE

                    for (i in 0 until files.length()) {
                        val fileObj = files.getJSONObject(i)
                        if (fileObj.optString("private").equals("true", ignoreCase = true)) continue

                        val name = fileObj.optString("name").trim()
                        if (name.isBlank()) continue
                        val lowerName = name.lowercase()
                        val sizeBytes = fileObj.optString("size").toLongOrNull() ?: -1L
                        if (sizeBytes in 0..16383) continue

                        val format = fileObj.optString("format").lowercase()
                        val (mime, ext, baseScore) = when {
                            lowerName.endsWith(".mp3") -> {
                                val bonus = when {
                                    format.contains("vbr mp3") -> 35
                                    format == "mp3" -> 32
                                    format.contains("128kbps") -> 30
                                    format.contains("64kbps") -> 20
                                    else -> 28
                                }
                                Triple("audio/mpeg", "mp3", 100 + bonus)
                            }
                            lowerName.endsWith(".ogg") -> Triple("audio/ogg", "ogg", 90)
                            lowerName.endsWith(".m4a") -> Triple("audio/mp4", "m4a", 85)
                            lowerName.endsWith(".flac") -> Triple("audio/flac", "flac", 70)
                            lowerName.endsWith(".wav") -> Triple("audio/wav", "wav", 60)
                            else -> continue
                        }

                        var score = baseScore
                        if (lowerName.contains("sample") || lowerName.contains("preview")) {
                            score -= 25
                        }
                        val durationSec = parseArchiveDurationSeconds(fileObj.optString("length"))
                        if (durationSec != null && durationSec in 15..900) {
                            score += 10
                        }

                        if (score > bestScore) {
                            bestScore = score
                            val encodedPath = name.split("/").joinToString("/") { Uri.encode(it) }
                            val downloadUrl = "https://archive.org/download/${Uri.encode(archiveId)}/$encodedPath"
                            bestCandidate = ResolvedAudioStream(
                                url = downloadUrl,
                                mimeType = mime,
                                extension = ext,
                                durationSeconds = durationSec
                            )
                        }
                    }

                    if (bestCandidate != null) {
                        return@withContext bestCandidate
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("AudioDownloader", "Failed to resolve Internet Archive metadata for $archiveId", e)
        } finally {
            conn?.disconnect()
        }
        return@withContext null
    }

    // Reject obvious non-direct webpage URLs (e.g., YouTube pages)
    if (cleanInput.contains("youtube.com", ignoreCase = true) || cleanInput.contains("youtu.be", ignoreCase = true)) {
        return@withContext null
    }

    return@withContext ResolvedAudioStream(cleanInput, "audio/mpeg", "mp3")
}

private suspend fun startAudioDownloadFlow(
    context: Context,
    targetFolder: String,
    url: String,
    title: String,
    artist: String = "Artista desconocido",
    onProgress: (Float, String) -> Unit,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    suspend fun reportProgress(progress: Float, msg: String) = withContext(Dispatchers.Main) {
        onProgress(progress, msg)
    }

    suspend fun reportSuccess() = withContext(Dispatchers.Main) {
        onSuccess()
    }

    suspend fun reportError(msg: String) = withContext(Dispatchers.Main) {
        onError(msg)
    }

    withContext(Dispatchers.IO) {
        var urlConnection: HttpURLConnection? = null
        var audioUri: Uri? = null
        val resolver = context.contentResolver
        try {
            NetworkUsageManager.requireNetworkAllowed(context)
            reportProgress(-1f, "Obteniendo archivo de audio...")
            val resolved = fetchDirectAudioStream(url)
            if (resolved == null || resolved.url.isBlank()) {
                reportError("No se encontró un archivo MP3/OGG descargable en este enlace. Ningún archivo fue guardado.")
                return@withContext
            }

            var activeConn = URL(resolved.url).openConnection() as HttpURLConnection
            urlConnection = activeConn
            activeConn.setRequestProperty("User-Agent", ARCHIVE_USER_AGENT)
            activeConn.connectTimeout = 15000
            activeConn.readTimeout = 15000
            activeConn.instanceFollowRedirects = true
            activeConn.connect()

            var status = activeConn.responseCode
            var redirectCount = 0
            while ((status == HttpURLConnection.HTTP_MOVED_TEMP || status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_SEE_OTHER || status == 307 || status == 308) && redirectCount < 5) {
                val newUrl = activeConn.getHeaderField("Location")
                if (newUrl.isNullOrBlank()) break
                val resolvedRedirect = URL(activeConn.url, newUrl)
                activeConn.disconnect()
                activeConn = resolvedRedirect.openConnection() as HttpURLConnection
                urlConnection = activeConn
                activeConn.setRequestProperty("User-Agent", ARCHIVE_USER_AGENT)
                activeConn.connectTimeout = 15000
                activeConn.readTimeout = 15000
                activeConn.connect()
                status = activeConn.responseCode
                redirectCount++
            }

            if (status != HttpURLConnection.HTTP_OK && status != HttpURLConnection.HTTP_PARTIAL) {
                reportError("El servidor de audio respondió con código HTTP $status")
                return@withContext
            }

            val serverContentType = activeConn.contentType?.substringBefore(";")?.trim()?.lowercase() ?: ""
            if (serverContentType.startsWith("text/") ||
                serverContentType.contains("html") ||
                serverContentType.contains("json") ||
                serverContentType.contains("xml") ||
                serverContentType.startsWith("image/")
            ) {
                reportError("El enlace devolvió contenido web ($serverContentType) en lugar de audio. No se guardó ningún archivo.")
                return@withContext
            }

            val fileLength = activeConn.contentLengthLong
            val input = activeConn.inputStream

            // Read and inspect the first chunk BEFORE creating any file in MediaStore
            val firstChunk = ByteArray(8192)
            var firstChunkBytes = 0
            while (firstChunkBytes < 64) {
                val n = input.read(firstChunk, firstChunkBytes, firstChunk.size - firstChunkBytes)
                if (n == -1) break
                firstChunkBytes += n
            }

            if (firstChunkBytes < 16 || looksLikeWebOrTextPayload(firstChunk, firstChunkBytes)) {
                input.close()
                reportError("La respuesta descargada no es un archivo de audio válido (contenido HTML o vacío). Descarga cancelada.")
                return@withContext
            }

            val detectedFromBytes = detectAudioFormatFromMagicBytes(firstChunk, firstChunkBytes)
            val finalMimeType = detectedFromBytes?.mimeType
                ?: serverContentType.takeIf { it.startsWith("audio/") }
                ?: resolved.mimeType
            val finalExtension = detectedFromBytes?.extension
                ?: mimeToExtension(finalMimeType)

            val displayTitle = title.trim().ifBlank { "Audio Descargado" }
            val safeBaseName = displayTitle
                .replace(Regex("\\.(mp3|m4a|ogg|wav|flac|webm|aac)$", RegexOption.IGNORE_CASE), "")
                .replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
                .trim()
                .ifBlank { "Audio_${System.currentTimeMillis() / 1000}" }
            val fileName = "$safeBaseName.$finalExtension"

            val relPath = when {
                targetFolder.startsWith("Download") -> Environment.DIRECTORY_DOWNLOADS
                targetFolder.startsWith("Podcasts") -> Environment.DIRECTORY_PODCASTS
                targetFolder.contains("RioPlayer") -> Environment.DIRECTORY_MUSIC + "/RioPlayer"
                else -> Environment.DIRECTORY_MUSIC
            }

            val contentValues = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.TITLE, displayTitle)
                put(MediaStore.Audio.Media.ARTIST, artist.ifBlank { "Artista desconocido" })
                put(MediaStore.Audio.Media.MIME_TYPE, finalMimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, relPath)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }

            audioUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, contentValues)
            val createdUri = audioUri
            if (createdUri == null) {
                input.close()
                reportError("No se pudo crear el archivo en el almacenamiento")
                return@withContext
            }

            var downloadedBytes: Long = 0
            try {
                resolver.openOutputStream(createdUri)?.use { output ->
                    input.use { stream ->
                        output.write(firstChunk, 0, firstChunkBytes)
                        downloadedBytes = firstChunkBytes.toLong()

                        val data = ByteArray(8192)
                        var count: Int
                        var lastUiUpdateMs = 0L
                        while (stream.read(data).also { count = it } != -1) {
                            downloadedBytes += count
                            output.write(data, 0, count)

                            val now = System.currentTimeMillis()
                            if (now - lastUiUpdateMs >= 150L) {
                                lastUiUpdateMs = now
                                if (fileLength > 0) {
                                    val progress = (downloadedBytes.toFloat() / fileLength.toFloat()).coerceIn(0f, 1f)
                                    val mbDownloaded = downloadedBytes / (1024 * 1024f)
                                    val mbTotal = fileLength / (1024 * 1024f)
                                    reportProgress(progress, "Descargando %.1f MB / %.1f MB".format(mbDownloaded, mbTotal))
                                } else {
                                    val mbDownloaded = downloadedBytes / (1024 * 1024f)
                                    reportProgress(-1f, "Descargando %.1f MB...".format(mbDownloaded))
                                }
                            }
                        }
                    }
                }

                if (downloadedBytes < 16_384) {
                    resolver.delete(createdUri, null, null)
                    audioUri = null
                    reportError("El archivo descargado es demasiado pequeño o está incompleto (${downloadedBytes / 1024} KB). Eliminado automáticamente.")
                    return@withContext
                }

                // Verify with MediaMetadataRetriever BEFORE exposing the file to MediaStore
                reportProgress(0.98f, "Verificando integridad del audio...")
                val isAudioValid = verifyPlayableAudioUri(context, createdUri)
                if (!isAudioValid) {
                    resolver.delete(createdUri, null, null)
                    audioUri = null
                    reportError("El archivo descargado resultó dañado o sin pista de audio reproducible. Se eliminó automáticamente.")
                    return@withContext
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val publishValues = ContentValues().apply {
                        put(MediaStore.Audio.Media.IS_PENDING, 0)
                    }
                    resolver.update(createdUri, publishValues, null, null)
                }
            } catch (e: Exception) {
                resolver.delete(createdUri, null, null)
                audioUri = null
                throw e
            }

            reportProgress(1.0f, "Audio verificado y guardado en /$targetFolder")
            reportSuccess()
        } catch (e: NetworkPolicyBlockedException) {
            audioUri?.let {
                try { resolver.delete(it, null, null) } catch (_: Exception) {}
            }
            reportError(e.message ?: NetworkUsageManager.getBlockedMessage(context, e.reason))
        } catch (e: Exception) {
            Log.e("AudioDownloader", "Download failed", e)
            audioUri?.let {
                try { resolver.delete(it, null, null) } catch (_: Exception) {}
            }
            reportError(e.message ?: "Error al descargar el archivo de audio")
        } finally {
            urlConnection?.disconnect()
        }
    }
}

private fun hasAcknowledgedDownloaderBeta(context: Context): Boolean {
    val prefs = context.getSharedPreferences("rio_player_downloader_prefs", Context.MODE_PRIVATE)
    return prefs.getBoolean("beta_warning_acknowledged", false)
}

private fun saveDownloaderBetaAcknowledged(context: Context) {
    val prefs = context.getSharedPreferences("rio_player_downloader_prefs", Context.MODE_PRIVATE)
    prefs.edit().putBoolean("beta_warning_acknowledged", true).apply()
}

private fun verifyPlayableAudioUri(context: Context, uri: Uri): Boolean {
    val mmr = MediaMetadataRetriever()
    return try {
        mmr.setDataSource(context, uri)
        val hasAudio = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
        val durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        hasAudio.equals("yes", ignoreCase = true) || durationMs > 0L
    } catch (e: Exception) {
        Log.e("AudioDownloader", "Audio integrity verification failed for $uri", e)
        false
    } finally {
        try {
            mmr.release()
        } catch (_: Exception) {}
    }
}
