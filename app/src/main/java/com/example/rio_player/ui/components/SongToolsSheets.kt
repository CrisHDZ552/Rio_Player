package com.example.rio_player.ui.components

import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.data.SongCoverImageCache
import com.example.rio_player.data.SongMetadataOverrideStore
import com.example.rio_player.player.RingtoneCutResult
import com.example.rio_player.player.RingtoneCutterEngine
import com.example.rio_player.player.SongFileManager
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Lightweight cached Image renderer for user-assigned local song covers.
 */
@Composable
fun CustomSongCoverImage(
    coverPath: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = "Portada personalizada"
) {
    var imageBitmap by remember(coverPath) { mutableStateOf<ImageBitmap?>(SongCoverImageCache.get(coverPath)) }
    LaunchedEffect(coverPath) {
        if (imageBitmap == null && !coverPath.isNullOrBlank()) {
            imageBitmap = SongCoverImageCache.load(coverPath)
        }
    }
    val bmp = imageBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

/**
 * Song Metadata & Custom Cover Editor Modal Bottom Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongMetadataEditorSheet(
    song: Song,
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onSaved: (Song) -> Unit,
    onResetOriginal: (Song) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customization = theme.getCustomization()
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(song.id) { mutableStateOf(song.title) }
    var artist by remember(song.id) { mutableStateOf(song.artist) }
    var album by remember(song.id) { mutableStateOf(song.album) }
    var coverPath by remember(song.id) { mutableStateOf(song.customCoverPath) }
    var isImportingCover by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { pickedUri ->
        if (pickedUri != null) {
            isImportingCover = true
            scope.launch {
                val savedPath = SongMetadataOverrideStore.importCoverImageFromUri(
                    context = context,
                    songId = song.id,
                    sourceUri = pickedUri
                )
                if (savedPath != null) {
                    coverPath = savedPath
                }
                isImportingCover = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.cardContainerColor,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = theme.primaryColor)
                    Text(
                        text = "Editar Metadatos y Portada",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = theme.textColorSecondary)
                }
            }

            // Cover Art Picker Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(song.gradientColors))
                        .border(1.5.dp, theme.primaryColor.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .clickable { imagePickerLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (!coverPath.isNullOrBlank()) {
                        CustomSongCoverImage(
                            coverPath = coverPath,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    if (isImportingCover) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = theme.primaryColor,
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Carátula de la canción",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Elegir imagen", fontSize = 12.sp, fontFamily = customization.fontFamily)
                        }
                        if (!coverPath.isNullOrBlank()) {
                            IconButton(
                                onClick = { coverPath = null },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFF5252).copy(alpha = 0.16f))
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Quitar portada", tint = Color(0xFFFF5252))
                            }
                        }
                    }
                }
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = theme.primaryColor,
                unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.35f),
                focusedLabelColor = theme.primaryColor,
                unfocusedLabelColor = theme.textColorSecondary,
                focusedTextColor = theme.textColorPrimary,
                unfocusedTextColor = theme.textColorPrimary
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título", fontFamily = customization.fontFamily) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = artist,
                onValueChange = { artist = it },
                label = { Text("Artista", fontFamily = customization.fontFamily) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = album,
                onValueChange = { album = it },
                label = { Text("Álbum", fontFamily = customization.fontFamily) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        SongMetadataOverrideStore.clearOverride(context, song.id)
                        onResetOriginal(song)
                    }
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = theme.textColorSecondary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Restaurar", color = theme.textColorSecondary, fontFamily = customization.fontFamily)
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        val updated = SongMetadataOverrideStore.saveOverride(
                            context = context,
                            song = song,
                            title = title,
                            artist = artist,
                            album = album,
                            customCoverPath = coverPath
                        )
                        onSaved(updated)
                    },
                    enabled = title.isNotBlank() && !isImportingCover,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.primaryColor,
                        contentColor = onPrimaryColor
                    )
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar cambios", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                }
            }
        }
    }
}

/**
 * Interactive Ringtone Cutter Bottom Sheet with live snippet preview, range selector,
 * waveform visualization, MediaStore /Ringtones saving, and default ringtone assignment.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RingtoneCutterSheet(
    song: Song,
    theme: PlayerThemeOption,
    onPauseMainPlayer: () -> Unit,
    onDismiss: () -> Unit,
    onRingtoneSavedToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customization = theme.getCustomization()
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val totalDurationSec = song.durationSeconds.coerceAtLeast(5)
    val initialEnd = minOf(30f, totalDurationSec.toFloat())
    var range by remember(song.id) { mutableStateOf(0f..initialEnd) }
    var ringtoneName by remember(song.id) { mutableStateOf("${song.title} (Tono)") }
    var isPreviewing by remember { mutableStateOf(false) }
    var isCutting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var savedResult by remember { mutableStateOf<RingtoneCutResult.Success?>(null) }

    val previewPlayerHolder = remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopPreview() {
        runCatching {
            previewPlayerHolder.value?.stop()
            previewPlayerHolder.value?.release()
        }
        previewPlayerHolder.value = null
        isPreviewing = false
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    // Auto-stop preview when reaching selected end point
    LaunchedEffect(isPreviewing, range) {
        if (isPreviewing) {
            val endMs = (range.endInclusive * 1000f).toInt()
            while (isPreviewing) {
                val mp = previewPlayerHolder.value ?: break
                val cur = runCatching { mp.currentPosition }.getOrDefault(endMs)
                if (cur >= endMs || !runCatching { mp.isPlaying }.getOrDefault(false)) {
                    stopPreview()
                    break
                }
                delay(120L)
            }
        }
    }

    fun startSnippetPreview() {
        stopPreview()
        onPauseMainPlayer()
        val uri = SongFileManager.resolveSourceUri(song)
        if (uri == null) {
            statusMessage = "No se encontró el archivo local para previsualizar."
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    setDataSource(uri.path!!)
                } else {
                    setDataSource(context, uri)
                }
                prepare()
                seekTo((range.start * 1000f).toInt())
                start()
            }
            previewPlayerHolder.value = mp
            isPreviewing = true
            statusMessage = null
        }.onFailure {
            stopPreview()
            statusMessage = "No se pudo previsualizar este formato."
        }
    }

    val startSec = range.start.roundToInt()
    val endSec = range.endInclusive.roundToInt().coerceAtLeast(startSec + 1)
    val cutLengthSec = (endSec - startSec).coerceAtLeast(1)

    ModalBottomSheet(
        onDismissRequest = {
            stopPreview()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = theme.cardContainerColor,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.ContentCut, contentDescription = null, tint = theme.primaryColor)
                    Column {
                        Text(
                            text = "Cortador de Tonos",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = {
                    stopPreview()
                    onDismiss()
                }) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = theme.textColorSecondary)
                }
            }

            // Visual Waveform Bar highlighting cut window
            val barSeed = remember(song.id) { abs(song.id.hashCode()) }
            val startFrac = (range.start / totalDurationSec.toFloat()).coerceIn(0f, 1f)
            val endFrac = (range.endInclusive / totalDurationSec.toFloat()).coerceIn(0f, 1f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(theme.surfaceColor.copy(alpha = 0.72f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                val barCount = 46
                val gap = 3.dp.toPx()
                val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                for (i in 0 until barCount) {
                    val posFrac = i.toFloat() / (barCount - 1).coerceAtLeast(1)
                    val inRange = posFrac in startFrac..endFrac
                    val amp = (0.28f + 0.68f * abs(sin((i + (barSeed % 17)) * 0.63))).toFloat()
                    val h = size.height * amp
                    val top = (size.height - h) / 2f
                    val x = i * (barW + gap)
                    drawRoundRect(
                        color = if (inRange) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.25f),
                        topLeft = Offset(x, top),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            // Range Slider & Live Timestamps
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RangeSlider(
                    value = range,
                    onValueChange = { newRange ->
                        val minGap = 2f
                        val s = newRange.start.coerceIn(0f, (totalDurationSec - minGap).coerceAtLeast(0f))
                        val e = newRange.endInclusive.coerceIn(s + minGap, totalDurationSec.toFloat())
                        range = s..e
                    },
                    valueRange = 0f..totalDurationSec.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = theme.primaryColor,
                        activeTrackColor = theme.primaryColor,
                        inactiveTrackColor = theme.textColorSecondary.copy(alpha = 0.25f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Inicio: ${song.formatTime(startSec)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily),
                        color = theme.textColorPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = theme.primaryColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Duración: ${cutLengthSec}s",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontFamily = customization.fontFamily),
                            color = theme.primaryColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Fin: ${song.formatTime(endSec)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily),
                        color = theme.textColorPrimary
                    )
                }
            }

            OutlinedTextField(
                value = ringtoneName,
                onValueChange = { ringtoneName = it },
                label = { Text("Nombre del tono", fontFamily = customization.fontFamily) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.primaryColor,
                    unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.35f),
                    focusedTextColor = theme.textColorPrimary,
                    unfocusedTextColor = theme.textColorPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (!statusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = theme.primaryColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMessage ?: "",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Preview + Cut Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { if (isPreviewing) stopPreview() else startSnippetPreview() },
                    enabled = !isCutting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isPreviewing) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPreviewing) "Detener" else "Escuchar",
                        fontFamily = customization.fontFamily
                    )
                }

                Button(
                    onClick = {
                        stopPreview()
                        isCutting = true
                        statusMessage = "Recortando y guardando en /Ringtones..."
                        scope.launch {
                            val result = RingtoneCutterEngine.trimAndSaveAsRingtone(
                                context = context,
                                song = song,
                                startMs = startSec * 1000L,
                                endMs = endSec * 1000L,
                                ringtoneTitle = ringtoneName
                            )
                            isCutting = false
                            when (result) {
                                is RingtoneCutResult.Success -> {
                                    savedResult = result
                                    statusMessage = "✅ Tono guardado: /Ringtones/${result.displayFileName} (${result.durationSeconds}s)"
                                    onRingtoneSavedToast("Tono guardado: ${result.displayFileName} ✂️")
                                }
                                is RingtoneCutResult.Failure -> {
                                    statusMessage = result.message
                                }
                            }
                        }
                    },
                    enabled = !isCutting && ringtoneName.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.primaryColor,
                        contentColor = onPrimaryColor
                    ),
                    modifier = Modifier.weight(1.3f)
                ) {
                    if (isCutting) {
                        CircularProgressIndicator(
                            color = onPrimaryColor,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar Tono", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                    }
                }
            }

            // Apply as default phone ringtone once saved
            savedResult?.let { saved ->
                Button(
                    onClick = {
                        if (!RingtoneCutterEngine.canWriteSystemRingtone(context)) {
                            statusMessage = "Activa el permiso 'Modificar configuración del sistema' y vuelve a tocar este botón."
                            RingtoneCutterEngine.openWriteSettingsPermission(context)
                        } else {
                            val ok = RingtoneCutterEngine.setAsDefaultRingtone(context, saved.mediaUri)
                            statusMessage = if (ok) {
                                "🔔 ¡Listo! Establecido como tono de llamada predeterminado."
                            } else {
                                "No se pudo aplicar automáticamente; puedes elegirlo en Ajustes → Sonido → Tono."
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Usar como tono de llamada 🔔", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                }
            }
        }
    }
}
