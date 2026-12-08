package com.example.rio_player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.player.ImportFolderOption
import com.example.rio_player.player.SongFileInfo
import com.example.rio_player.player.SongFileManager
import com.example.rio_player.player.SongPackageIO
import com.example.rio_player.ui.model.MusicFolder
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Long-press context BottomSheet for any song in the library, folders, playlists, or search.
 * Provides quick playback, playlist, favorite, rename, copy, share, file details, and delete actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongLongPressOptionsSheet(
    song: Song,
    isFavorite: Boolean,
    theme: PlayerThemeOption,
    isCensored: Boolean = false,
    showRemoveFromPlaylist: Boolean = false,
    onDismiss: () -> Unit,
    onPlayNextClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onRemoveFromPlaylistClick: (() -> Unit)? = null,
    onToggleFavoriteClick: () -> Unit,
    onEditMetadataClick: () -> Unit = {},
    onCutRingtoneClick: () -> Unit = {},
    onRenameClick: () -> Unit,
    onCopyToClick: () -> Unit,
    onShareAudioClick: () -> Unit,
    onShareRioSongClick: () -> Unit,
    onDetailsClick: () -> Unit,
    onDeleteFileClick: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customization = theme.getCustomization()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val isGameBoy = theme == PlayerThemeOption.GAME_BOY_8BIT

    var fileInfo by remember(song.id) { mutableStateOf<SongFileInfo?>(null) }
    LaunchedEffect(song.id, song.filePath) {
        fileInfo = withContext(Dispatchers.IO) {
            SongFileManager.inspectSongFile(context, song)
        }
    }

    val isLocalFile = fileInfo?.isLocalFile ?: SongFileManager.isLocalAudioSong(song)
    val displayTitle = if (isCensored) {
        if (isMonochrome) "Canción Sorpresa" else "🎵 Canción Sorpresa"
    } else {
        if (isMonochrome) song.title.replace("🎵", "").trim() else song.title
    }
    val displaySubtitle = if (isCensored) {
        "??? • MISTERIO"
    } else {
        "${song.artist} • ${song.folderName.ifBlank { song.album }}"
    }
    val metaBadgeText = remember(fileInfo, song.durationSeconds, isCensored) {
        val parts = mutableListOf<String>()
        if (!isCensored) {
            parts.add(song.formatTime(song.durationSeconds))
        }
        fileInfo?.let { info ->
            if (info.extension.isNotBlank()) parts.add(info.extension.uppercase())
            if (info.sizeBytes > 0L) parts.add(SongPackageIO.formatFileSize(info.sizeBytes))
        }
        parts.joinToString(" • ")
    }

    val artGradient = when {
        isMonochrome -> listOf(Color(0xFF454545), Color(0xFF1C1C1C))
        isGameBoy -> listOf(Color(0xFF0F380F), Color(0xFF306230))
        else -> song.gradientColors
    }
    val dangerColor = if (isMonochrome) Color(0xFFFF6B6B) else Color(0xFFFF4D6D)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.cardContainerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            // Song Summary Header Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = theme.surfaceColor.copy(alpha = 0.72f),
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
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(artGradient)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!isCensored && !song.customCoverPath.isNullOrBlank()) {
                            CustomSongCoverImage(
                                coverPath = song.customCoverPath,
                                modifier = Modifier.matchParentSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = if (isGameBoy) Color(0xFF9BBC0F) else Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displaySubtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (metaBadgeText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = metaBadgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(onClick = onToggleFavoriteClick) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                            tint = if (isFavorite) dangerColor else theme.textColorSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section 1: Playback & Playlists
            SongMenuSectionHeader(text = "REPRODUCCIÓN Y LISTAS", theme = theme)
            Spacer(modifier = Modifier.height(6.dp))

            SongMenuOptionRow(
                icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                title = "Reproducir a continuación",
                subtitle = "Colocar justo después de la canción actual",
                accentColor = theme.primaryColor,
                theme = theme,
                onClick = onPlayNextClick
            )
            SongMenuOptionRow(
                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                title = "Añadir a playlist",
                subtitle = "Guardar en tus listas personalizadas",
                accentColor = theme.secondaryColor,
                theme = theme,
                onClick = onAddToPlaylistClick
            )
            if (showRemoveFromPlaylist && onRemoveFromPlaylistClick != null) {
                SongMenuOptionRow(
                    icon = Icons.Default.RemoveCircleOutline,
                    title = "Quitar de esta playlist",
                    subtitle = "Solo la quita de la lista, conserva el archivo",
                    accentColor = Color(0xFFFFB300),
                    theme = theme,
                    onClick = onRemoveFromPlaylistClick
                )
            }
            SongMenuOptionRow(
                icon = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                title = if (isFavorite) "Quitar de Favoritos" else "Añadir a Favoritos",
                subtitle = if (isFavorite) "Eliminar de tu colección de favoritos" else "Marcar esta canción como favorita",
                accentColor = if (isFavorite) dangerColor else theme.primaryColor,
                theme = theme,
                onClick = onToggleFavoriteClick
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = theme.textColorSecondary.copy(alpha = 0.14f))
            Spacer(modifier = Modifier.height(10.dp))

            // Section 2: File & Sharing Actions
            SongMenuSectionHeader(text = "ARCHIVO Y COMPARTIR", theme = theme)
            Spacer(modifier = Modifier.height(6.dp))

            SongMenuOptionRow(
                icon = Icons.Default.Edit,
                title = "Editar metadatos y portada",
                subtitle = if (isLocalFile) "Cambiar título, artista, álbum y carátula personalizada" else "Solo disponible para archivos locales",
                accentColor = theme.primaryColor,
                theme = theme,
                enabled = isLocalFile,
                onClick = onEditMetadataClick
            )
            SongMenuOptionRow(
                icon = Icons.Default.ContentCut,
                title = "Cortar como tono de llamada",
                subtitle = if (isLocalFile) "Recorta un fragmento y guárdalo directo en /Ringtones" else "Solo disponible para archivos locales",
                accentColor = theme.secondaryColor,
                theme = theme,
                enabled = isLocalFile,
                onClick = onCutRingtoneClick
            )
            SongMenuOptionRow(
                icon = Icons.Default.DriveFileRenameOutline,
                title = "Cambiar nombre",
                subtitle = if (isLocalFile) "Renombrar el archivo de audio y su título" else "Solo disponible para archivos locales",
                accentColor = theme.primaryColor,
                theme = theme,
                enabled = isLocalFile,
                onClick = onRenameClick
            )
            SongMenuOptionRow(
                icon = Icons.Default.FileCopy,
                title = "Copiar en...",
                subtitle = if (isLocalFile) "Guardar una copia en otra carpeta del dispositivo" else "Solo disponible para archivos locales",
                accentColor = theme.secondaryColor,
                theme = theme,
                enabled = isLocalFile,
                onClick = onCopyToClick
            )
            SongMenuOptionRow(
                icon = Icons.Default.Share,
                title = "Compartir archivo de audio",
                subtitle = if (isLocalFile) "Enviar el archivo original (${fileInfo?.extension?.uppercase() ?: "MP3"}) por WhatsApp, Telegram, etc." else "Solo disponible para archivos locales",
                accentColor = theme.primaryColor,
                theme = theme,
                enabled = isLocalFile,
                onClick = onShareAudioClick
            )
            SongMenuOptionRow(
                icon = Icons.Default.AudioFile,
                title = "Compartir como paquete .riosong",
                subtitle = if (isLocalFile) "Formato exclusivo de Rio Player con metadatos" else "Solo disponible para archivos locales",
                accentColor = theme.secondaryColor,
                theme = theme,
                enabled = isLocalFile,
                onClick = onShareRioSongClick
            )
            SongMenuOptionRow(
                icon = Icons.Default.Info,
                title = "Detalles del archivo",
                subtitle = "Ver ruta, carpeta, formato, peso y duración",
                accentColor = theme.textColorSecondary,
                theme = theme,
                onClick = onDetailsClick
            )

            Spacer(modifier = Modifier.height(6.dp))

            SongMenuOptionRow(
                icon = Icons.Default.DeleteForever,
                title = "Borrar canción de archivos",
                subtitle = if (isLocalFile) "Eliminar permanentemente del almacenamiento" else "Solo disponible para archivos locales",
                accentColor = dangerColor,
                titleColor = if (isLocalFile) dangerColor else theme.textColorSecondary.copy(alpha = 0.5f),
                containerTint = dangerColor.copy(alpha = 0.08f),
                theme = theme,
                enabled = isLocalFile,
                onClick = onDeleteFileClick
            )

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SongMenuSectionHeader(
    text: String,
    theme: PlayerThemeOption
) {
    val customization = theme.getCustomization()
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.1.sp,
            fontFamily = customization.fontFamily
        ),
        color = theme.textColorSecondary.copy(alpha = 0.8f),
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SongMenuOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    theme: PlayerThemeOption,
    enabled: Boolean = true,
    titleColor: Color = if (enabled) theme.textColorPrimary else theme.textColorSecondary.copy(alpha = 0.5f),
    containerTint: Color = Color.Transparent,
    onClick: () -> Unit
) {
    val customization = theme.getCustomization()
    val effectiveAccent = if (enabled) accentColor else theme.textColorSecondary.copy(alpha = 0.4f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) containerTint else Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(effectiveAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = effectiveAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary.copy(alpha = if (enabled) 0.85f else 0.45f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Dialog to rename a local audio file while preserving its real file extension.
 */
@Composable
fun RenameSongDialog(
    song: Song,
    theme: PlayerThemeOption,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onConfirmRename: (newBaseName: String, extension: String, previousPath: String) -> Unit
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    var fileInfo by remember(song.id) { mutableStateOf<SongFileInfo?>(null) }
    var nameInput by remember(song.id) { mutableStateOf(song.title) }
    var initializedFromDisk by remember(song.id) { mutableStateOf(false) }

    LaunchedEffect(song.id) {
        val inspected = withContext(Dispatchers.IO) {
            SongFileManager.inspectSongFile(context, song)
        }
        fileInfo = inspected
        if (!initializedFromDisk) {
            nameInput = inspected.baseName.ifBlank { song.title }
            initializedFromDisk = true
        }
    }

    val extension = fileInfo?.extension ?: "mp3"
    val sanitizedPreview = remember(nameInput) { SongFileManager.sanitizeFileBaseName(nameInput) }
    val isValid = sanitizedPreview.isNotBlank() &&
        (sanitizedPreview != (fileInfo?.baseName ?: song.title) || sanitizedPreview != song.title.trim())

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DriveFileRenameOutline,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Cambiar nombre",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "Renombra el archivo en el dispositivo",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 110) nameInput = it },
                    enabled = !isProcessing,
                    singleLine = true,
                    label = {
                        Text(
                            text = "Nuevo nombre",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily)
                        )
                    },
                    suffix = {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = theme.primaryColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = ".$extension",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.primaryColor,
                        unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.35f),
                        focusedTextColor = theme.textColorPrimary,
                        unfocusedTextColor = theme.textColorPrimary,
                        focusedLabelColor = theme.primaryColor,
                        unfocusedLabelColor = theme.textColorSecondary,
                        cursorColor = theme.primaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (sanitizedPreview.isNotBlank()) {
                    Text(
                        text = "Archivo resultante: $sanitizedPreview.$extension",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Escribe al menos un carácter válido (sin / \\ : * ? \" < > |).",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = Color(0xFFFF6B6B)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmRename(
                        sanitizedPreview,
                        extension,
                        fileInfo?.fullPath ?: song.filePath
                    )
                },
                enabled = !isProcessing && isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.primaryColor,
                    contentColor = onPrimaryColor
                )
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        color = onPrimaryColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (isProcessing) "Guardando..." else "Guardar",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isProcessing) {
                Text(
                    text = "Cancelar",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )
            }
        }
    )
}

/**
 * Dialog to copy a local song into any existing music folder, a new subfolder under Music/,
 * or any folder chosen via Android's system folder picker (SAF OpenDocumentTree).
 */
@Composable
fun CopySongToFolderDialog(
    song: Song,
    availableFolders: List<MusicFolder>,
    theme: PlayerThemeOption,
    isCopying: Boolean,
    onDismiss: () -> Unit,
    onConfirmCopyToFolder: (ImportFolderOption) -> Unit,
    onPickSystemFolderClick: () -> Unit
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    val folderOptions = remember(availableFolders) {
        SongPackageIO.listImportFolders(availableFolders)
    }
    var selectedFolder by remember(folderOptions) {
        mutableStateOf(
            folderOptions.firstOrNull {
                !it.fullPath.trimEnd('/').equals(song.folderPath.trimEnd('/'), ignoreCase = true)
            } ?: folderOptions.firstOrNull()
        )
    }
    var useNewSubfolder by remember { mutableStateOf(false) }
    var customSubfolderName by remember { mutableStateOf("") }

    val cleanCustomSubfolder = remember(customSubfolderName) {
        SongFileManager.sanitizeFileBaseName(customSubfolderName)
    }
    val canConfirm = if (useNewSubfolder) {
        cleanCustomSubfolder.isNotBlank()
    } else {
        selectedFolder != null
    }

    AlertDialog(
        onDismissRequest = { if (!isCopying) onDismiss() },
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FileCopy,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Copiar canción en...",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Elige una carpeta de destino:",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 205.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(folderOptions, key = { it.relativePath }) { folder ->
                        val isSelected = !useNewSubfolder && selectedFolder?.relativePath == folder.relativePath
                        val isCurrentFolder = song.folderPath.trimEnd('/')
                            .equals(folder.fullPath.trimEnd('/'), ignoreCase = true)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isCopying) {
                                    useNewSubfolder = false
                                    selectedFolder = folder
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                theme.primaryColor.copy(alpha = 0.18f)
                            } else {
                                theme.surfaceColor.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.16f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = if (isSelected) theme.primaryColor else theme.textColorSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isCurrentFolder) {
                                            Text(
                                                text = "• Actual",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = theme.primaryColor
                                            )
                                        }
                                    }
                                    Text(
                                        text = "/${folder.relativePath}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = theme.textColorSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Seleccionada",
                                        tint = theme.primaryColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick toggle to create a new subfolder inside /Music/
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isCopying) {
                            useNewSubfolder = !useNewSubfolder
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (useNewSubfolder) theme.primaryColor.copy(alpha = 0.14f) else theme.surfaceColor.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (useNewSubfolder) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.2f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CreateNewFolder,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Nueva subcarpeta en /Music/",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (useNewSubfolder) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = theme.primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (useNewSubfolder) {
                    OutlinedTextField(
                        value = customSubfolderName,
                        onValueChange = { if (it.length <= 50) customSubfolderName = it },
                        enabled = !isCopying,
                        singleLine = true,
                        label = { Text("Nombre de la carpeta") },
                        placeholder = { Text("Ej. Favoritas") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = theme.primaryColor,
                            unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.35f),
                            focusedTextColor = theme.textColorPrimary,
                            unfocusedTextColor = theme.textColorPrimary,
                            focusedLabelColor = theme.primaryColor,
                            unfocusedLabelColor = theme.textColorSecondary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // System Folder Picker (SAF OpenDocumentTree)
                OutlinedButton(
                    onClick = onPickSystemFolderClick,
                    enabled = !isCopying,
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Elegir otra carpeta del dispositivo...",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = if (useNewSubfolder) {
                        val rel = "Music/$cleanCustomSubfolder"
                        ImportFolderOption(
                            name = cleanCustomSubfolder,
                            relativePath = rel,
                            fullPath = "/storage/emulated/0/$rel",
                            songCount = 0
                        )
                    } else {
                        selectedFolder
                    }
                    if (target != null) {
                        onConfirmCopyToFolder(target)
                    }
                },
                enabled = !isCopying && canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.primaryColor,
                    contentColor = onPrimaryColor
                )
            ) {
                if (isCopying) {
                    CircularProgressIndicator(
                        color = onPrimaryColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (isCopying) "Copiando..." else "Copiar aquí",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isCopying) {
                Text(
                    text = "Cancelar",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )
            }
        }
    )
}

/**
 * Confirmation dialog before permanently deleting an audio file from device storage.
 * Always displays the real file name and path (even in Mystery Mode) to avoid accidental deletion.
 */
@Composable
fun DeleteSongConfirmDialog(
    song: Song,
    theme: PlayerThemeOption,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()
    val dangerColor = Color(0xFFFF4D6D)

    var fileInfo by remember(song.id) { mutableStateOf<SongFileInfo?>(null) }
    LaunchedEffect(song.id) {
        fileInfo = withContext(Dispatchers.IO) {
            SongFileManager.inspectSongFile(context, song)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(dangerColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = dangerColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "¿Borrar de archivos?",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Esta acción eliminará permanentemente el archivo de audio del almacenamiento de tu dispositivo y lo quitará de tus playlists.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = dangerColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, dangerColor.copy(alpha = 0.30f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = fileInfo?.displayName ?: song.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val folderAndSize = buildString {
                            append("Carpeta: ${fileInfo?.folderName ?: song.folderName}")
                            val sz = fileInfo?.sizeBytes ?: 0L
                            if (sz > 0L) append(" • ${SongPackageIO.formatFileSize(sz)}")
                        }
                        Text(
                            text = folderAndSize,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = dangerColor,
                    contentColor = Color.White
                )
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (isDeleting) "Eliminando..." else "Eliminar archivo",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDeleting) {
                Text(
                    text = "Cancelar",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )
            }
        }
    )
}

/**
 * Clean metadata & file details dialog showing real path, format, size, folder, and tags.
 */
@Composable
fun SongFileDetailsDialog(
    song: Song,
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onCopyPathClick: (String) -> Unit
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()

    var fileInfo by remember(song.id) { mutableStateOf<SongFileInfo?>(null) }
    LaunchedEffect(song.id) {
        fileInfo = withContext(Dispatchers.IO) {
            SongFileManager.inspectSongFile(context, song)
        }
    }

    val resolvedPath = fileInfo?.fullPath?.ifBlank { song.filePath.ifBlank { song.folderPath } }
        ?: song.filePath.ifBlank { song.folderPath }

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
                        .background(theme.primaryColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Detalles del archivo",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailInfoRow("Título", song.title, theme)
                DetailInfoRow("Artista", song.artist, theme)
                DetailInfoRow("Álbum", song.album, theme)
                DetailInfoRow("Duración", song.formatTime(song.durationSeconds), theme)
                DetailInfoRow("Archivo", fileInfo?.displayName ?: "—", theme)
                DetailInfoRow(
                    "Formato",
                    fileInfo?.let { "${it.extension.uppercase()} (${it.mimeType})" } ?: "—",
                    theme
                )
                DetailInfoRow(
                    "Tamaño",
                    fileInfo?.takeIf { it.sizeBytes > 0L }?.let { SongPackageIO.formatFileSize(it.sizeBytes) } ?: "Desconocido",
                    theme
                )
                DetailInfoRow("Carpeta", fileInfo?.folderName ?: song.folderName, theme)
                DetailInfoRow("Ubicación", resolvedPath, theme)

                if (resolvedPath.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = { onCopyPathClick(resolvedPath) },
                        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Copiar ruta del archivo",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cerrar",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.primaryColor
                )
            }
        }
    )
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    theme: PlayerThemeOption
) {
    val customization = theme.getCustomization()
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                fontFamily = customization.fontFamily
            ),
            color = theme.primaryColor
        )
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = customization.fontFamily
            ),
            color = theme.textColorPrimary
        )
    }
}
