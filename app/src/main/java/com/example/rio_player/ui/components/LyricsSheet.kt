package com.example.rio_player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import com.example.rio_player.data.LrclibSearchResult
import com.example.rio_player.data.NetworkAccessDecision
import com.example.rio_player.data.NetworkUsageManager
import java.util.Locale
import kotlin.math.abs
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.data.LyricLine
import com.example.rio_player.data.LyricsSource
import com.example.rio_player.data.LyricsStore
import com.example.rio_player.data.SongLyrics
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class LyricsSheetMode {
    KARAOKE_VIEW,
    TEXT_EDITOR,
    LIVE_TAP_SYNC
}

/**
 * Real-time synchronized karaoke lyrics viewer + user LRC creator & live Tap-to-Sync studio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SynchronizedLyricsSheet(
    song: Song,
    isPlaying: Boolean,
    theme: PlayerThemeOption,
    positionMsProvider: () -> Long,
    onSeekMillis: (Long) -> Unit,
    onPlayPauseToggle: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customization = theme.getCustomization()
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var mode by remember(song.id) { mutableStateOf(LyricsSheetMode.KARAOKE_VIEW) }
    var loadedLyrics by remember(song.id) { mutableStateOf<SongLyrics?>(null) }
    var isLoading by remember(song.id) { mutableStateOf(true) }
    var statusMessage by remember(song.id) { mutableStateOf<String?>(null) }
    var offsetAdjustMs by remember(song.id) { mutableLongStateOf(0L) }
    var showManualSearchDialog by remember(song.id) { mutableStateOf(false) }

    // Text editor buffer
    var editorText by remember(song.id) { mutableStateOf("") }

    // Live tap-to-sync lines
    val syncDraftLines = remember(song.id) { mutableStateListOf<LyricLine>() }
    var syncCursorIndex by remember(song.id) { mutableIntStateOf(0) }

    // Live 100ms playback clock while this sheet is open
    var livePositionMs by remember(song.id) { mutableLongStateOf(positionMsProvider()) }
    LaunchedEffect(song.id, isPlaying) {
        while (true) {
            livePositionMs = positionMsProvider()
            delay(if (isPlaying) 100L else 300L)
        }
    }

    // Load lyrics on open or song change
    fun reloadLyrics(forceOnline: Boolean = false) {
        isLoading = true
        statusMessage = null
        scope.launch {
            val result = LyricsStore.resolveLyrics(
                context = context,
                song = song,
                forceOnlineRefresh = forceOnline
            )
            loadedLyrics = result
            offsetAdjustMs = 0L
            if (result != null) {
                editorText = result.rawLrc
            } else if (forceOnline) {
                statusMessage = "Sin coincidencia exacta por título y duración. Usa «Buscar» para elegir manualmente."
            }
            isLoading = false
        }
    }

    LaunchedEffect(song.id) {
        reloadLyrics(forceOnline = false)
    }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(3200L)
            statusMessage = null
        }
    }

    if (showManualSearchDialog) {
        ManualLyricsSearchDialog(
            song = song,
            theme = theme,
            onResultSelected = { result ->
                val applied = LyricsStore.applyOnlineSearchResult(context, song, result)
                if (applied != null) {
                    loadedLyrics = applied
                    editorText = applied.rawLrc
                    offsetAdjustMs = 0L
                    statusMessage = "Letra seleccionada aplicada ✅"
                    mode = LyricsSheetMode.KARAOKE_VIEW
                } else {
                    statusMessage = "No se pudo aplicar la letra seleccionada"
                }
                showManualSearchDialog = false
            },
            onDismiss = { showManualSearchDialog = false }
        )
    }

    fun prepareTapSyncFromCurrentText() {
        val baseSource = editorText.ifBlank { loadedLyrics?.rawLrc.orEmpty() }
        val parsed = LyricsStore.parseLrc(baseSource)
        syncDraftLines.clear()
        if (parsed.isNotEmpty()) {
            syncDraftLines.addAll(parsed)
        } else {
            val rawPlain = baseSource.lines().map { it.trim() }.filter { it.isNotEmpty() }
            rawPlain.forEach { syncDraftLines.add(LyricLine(timeMs = -1L, text = it)) }
        }
        val firstUnsynced = syncDraftLines.indexOfFirst { !it.isSynced }
        syncCursorIndex = if (firstUnsynced >= 0) firstUnsynced else 0
        mode = LyricsSheetMode.LIVE_TAP_SYNC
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
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.primaryColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lyrics,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (mode) {
                                LyricsSheetMode.KARAOKE_VIEW -> "Letra en Tiempo Real"
                                LyricsSheetMode.TEXT_EDITOR -> "Crear / Editar Letra"
                                LyricsSheetMode.LIVE_TAP_SYNC -> "Sincronizador en Vivo"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${song.title} • ${song.artist}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = theme.textColorSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Switcher Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LyricsModePill(
                    label = "Karaoke",
                    icon = Icons.Default.Lyrics,
                    selected = mode == LyricsSheetMode.KARAOKE_VIEW,
                    theme = theme,
                    onPrimaryColor = onPrimaryColor,
                    modifier = Modifier.weight(1f),
                    onClick = { mode = LyricsSheetMode.KARAOKE_VIEW }
                )
                LyricsModePill(
                    label = "Editar",
                    icon = Icons.Default.Edit,
                    selected = mode == LyricsSheetMode.TEXT_EDITOR,
                    theme = theme,
                    onPrimaryColor = onPrimaryColor,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (editorText.isBlank() && loadedLyrics != null) {
                            editorText = loadedLyrics!!.rawLrc
                        }
                        mode = LyricsSheetMode.TEXT_EDITOR
                    }
                )
                LyricsModePill(
                    label = "Sincronizar",
                    icon = Icons.Default.Timer,
                    selected = mode == LyricsSheetMode.LIVE_TAP_SYNC,
                    theme = theme,
                    onPrimaryColor = onPrimaryColor,
                    modifier = Modifier.weight(1f),
                    onClick = { prepareTapSyncFromCurrentText() }
                )
            }

            if (!statusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = theme.primaryColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMessage ?: "",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = theme.textColorSecondary.copy(alpha = 0.15f))
            Spacer(modifier = Modifier.height(10.dp))

            when (mode) {
                LyricsSheetMode.KARAOKE_VIEW -> {
                    val effectiveLyrics = loadedLyrics
                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = theme.primaryColor)
                                Text(
                                    text = "Buscando letra sincronizada...",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                                    color = theme.textColorSecondary
                                )
                            }
                        }
                    } else if (effectiveLyrics == null || effectiveLyrics.lines.isEmpty()) {
                        // Empty state with Online Lookup & Create Custom CTA
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lyrics,
                                    contentDescription = null,
                                    tint = theme.primaryColor.copy(alpha = 0.7f),
                                    modifier = Modifier.size(52.dp)
                                )
                                Text(
                                    text = "Sin letra todavía",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorPrimary
                                )
                                Text(
                                    text = "Solo se cargan letras con coincidencia exacta de título y duración. Puedes buscar manualmente en LRCLIB o crear y sincronizar tu propia letra.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                    color = theme.textColorSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { reloadLyrics(forceOnline = true) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Auto", fontFamily = customization.fontFamily, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { showManualSearchDialog = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Buscar", fontFamily = customization.fontFamily, maxLines = 1)
                                    }
                                    Button(
                                        onClick = {
                                            editorText = ""
                                            mode = LyricsSheetMode.TEXT_EDITOR
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = theme.primaryColor,
                                            contentColor = onPrimaryColor
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Crear", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily, maxLines = 1)
                                    }
                                }
                            }
                        }
                    } else {
                        val displayLines = remember(effectiveLyrics.lines, offsetAdjustMs) {
                            LyricsStore.shiftTimestamps(effectiveLyrics.lines, offsetAdjustMs)
                        }
                        val activeIndex = if (effectiveLyrics.isSynced) {
                            LyricsStore.findActiveLineIndex(displayLines, livePositionMs)
                        } else {
                            -1
                        }
                        val listState = rememberLazyListState()

                        LaunchedEffect(activeIndex) {
                            if (activeIndex >= 0 && !listState.isScrollInProgress) {
                                val target = (activeIndex - 2).coerceAtLeast(0)
                                listState.animateScrollToItem(target)
                            }
                        }

                        // Source + Offset Controls Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = theme.primaryColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = buildString {
                                        append(effectiveLyrics.source.badgeLabel)
                                        append(if (effectiveLyrics.isSynced) " • Sincronizada" else " • Texto plano")
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.primaryColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (effectiveLyrics.isSynced) {
                                    TextButton(
                                        onClick = { offsetAdjustMs -= 250L },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("-0.25s", fontSize = 11.sp, color = theme.textColorSecondary)
                                    }
                                    if (offsetAdjustMs != 0L) {
                                        Text(
                                            text = "${if (offsetAdjustMs > 0) "+" else ""}${offsetAdjustMs / 1000f}s",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = theme.primaryColor
                                        )
                                    }
                                    TextButton(
                                        onClick = { offsetAdjustMs += 250L },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("+0.25s", fontSize = 11.sp, color = theme.textColorSecondary)
                                    }
                                }
                                Surface(
                                    onClick = { showManualSearchDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = theme.primaryColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Búsqueda manual de letra",
                                            tint = theme.primaryColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Buscar",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.primaryColor
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { reloadLyrics(forceOnline = true) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Reintentar búsqueda automática",
                                        tint = theme.textColorSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(displayLines) { idx, line ->
                                val isActive = (idx == activeIndex)
                                val isPast = (activeIndex >= 0 && idx < activeIndex)
                                val lineColor by animateColorAsState(
                                    targetValue = when {
                                        isActive -> theme.primaryColor
                                        !effectiveLyrics.isSynced -> theme.textColorPrimary
                                        isPast -> theme.textColorSecondary.copy(alpha = 0.55f)
                                        else -> theme.textColorPrimary.copy(alpha = 0.82f)
                                    },
                                    animationSpec = tween(220),
                                    label = "lyricLineColor"
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isActive) theme.primaryColor.copy(alpha = 0.14f) else Color.Transparent,
                                    border = if (isActive) BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.45f)) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = line.isSynced) {
                                            onSeekMillis(line.timeMs)
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = if (isActive) 12.dp else 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = line.text,
                                            style = if (isActive) {
                                                MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 19.sp,
                                                    fontFamily = customization.fontFamily
                                                )
                                            } else {
                                                MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 15.sp,
                                                    fontFamily = customization.fontFamily
                                                )
                                            },
                                            color = lineColor,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        if (!effectiveLyrics.isSynced) {
                            Button(
                                onClick = { prepareTapSyncFromCurrentText() },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = theme.primaryColor,
                                    contentColor = onPrimaryColor
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Sincronizar esta letra en tiempo real ⏱️",
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                )
                            }
                        } else if (offsetAdjustMs != 0L) {
                            Button(
                                onClick = {
                                    val shifted = LyricsStore.shiftTimestamps(effectiveLyrics.lines, offsetAdjustMs)
                                    val raw = LyricsStore.serializeToLrc(shifted, song.title, song.artist)
                                    val saved = LyricsStore.saveCustomLyrics(context, song, raw)
                                    if (saved != null) {
                                        loadedLyrics = saved
                                        editorText = saved.rawLrc
                                        offsetAdjustMs = 0L
                                        statusMessage = "Ajuste de tiempo guardado ✅"
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = theme.primaryColor,
                                    contentColor = onPrimaryColor
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Guardar ajuste de sincronización", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                            }
                        }
                    }
                }

                LyricsSheetMode.TEXT_EDITOR -> {
                    Text(
                        text = "Escribe o pega la letra (un verso por línea) o pega formato LRC [mm:ss.xx]. Después puedes sincronizarla al ritmo de la canción.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editorText,
                        onValueChange = { editorText = it },
                        placeholder = {
                            Text(
                                text = "[00:12.50] Primer verso de tu canción...\n[00:17.20] Segundo verso...\n\nO escribe solo el texto y usa 'Sincronizar'",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = theme.textColorSecondary.copy(alpha = 0.6f)
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            color = theme.textColorPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = theme.primaryColor,
                            unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.3f),
                            focusedContainerColor = theme.surfaceColor.copy(alpha = 0.65f),
                            unfocusedContainerColor = theme.surfaceColor.copy(alpha = 0.5f)
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (loadedLyrics?.source == LyricsSource.USER_CUSTOM) {
                            IconButton(
                                onClick = {
                                    LyricsStore.deleteCustomLyrics(context, song)
                                    editorText = ""
                                    statusMessage = "Letra personalizada eliminada"
                                    reloadLyrics(forceOnline = false)
                                    mode = LyricsSheetMode.KARAOKE_VIEW
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFFF5252).copy(alpha = 0.16f))
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar", tint = Color(0xFFFF5252))
                            }
                        }
                        OutlinedButton(
                            onClick = { prepareTapSyncFromCurrentText() },
                            enabled = editorText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sincronizar", fontFamily = customization.fontFamily, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                val saved = LyricsStore.saveCustomLyrics(context, song, editorText)
                                if (saved != null) {
                                    loadedLyrics = saved
                                    editorText = saved.rawLrc
                                    offsetAdjustMs = 0L
                                    statusMessage = "¡Letra guardada! ✅"
                                    mode = LyricsSheetMode.KARAOKE_VIEW
                                } else {
                                    statusMessage = "Escribe al menos una línea antes de guardar"
                                }
                            },
                            enabled = editorText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primaryColor,
                                contentColor = onPrimaryColor
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guardar", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily, maxLines = 1)
                        }
                    }
                }

                LyricsSheetMode.LIVE_TAP_SYNC -> {
                    if (syncDraftLines.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Primero escribe los versos en la pestaña Editar",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                                    color = theme.textColorSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { mode = LyricsSheetMode.TEXT_EDITOR },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = theme.primaryColor,
                                        contentColor = onPrimaryColor
                                    )
                                ) {
                                    Text("Ir a Editar", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                                }
                            }
                        }
                    } else {
                        val syncListState = rememberLazyListState()
                        LaunchedEffect(syncCursorIndex) {
                            if (syncCursorIndex in syncDraftLines.indices) {
                                syncListState.animateScrollToItem((syncCursorIndex - 1).coerceAtLeast(0))
                            }
                        }

                        // Mini Playback & Clock Bar for Live Sync
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = theme.surfaceColor.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { onSeekMillis((livePositionMs - 3000L).coerceAtLeast(0L)) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Replay, contentDescription = "-3s", tint = theme.textColorPrimary)
                                    }
                                    IconButton(
                                        onClick = onPlayPauseToggle,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(theme.primaryColor)
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Play/Pause",
                                            tint = onPrimaryColor
                                        )
                                    }
                                }
                                Text(
                                    text = "[${LyricsStore.formatLrcTimestamp(livePositionMs)}]",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = theme.primaryColor
                                )
                                TextButton(
                                    onClick = {
                                        for (i in syncDraftLines.indices) {
                                            syncDraftLines[i] = syncDraftLines[i].copy(timeMs = -1L)
                                        }
                                        syncCursorIndex = 0
                                    }
                                ) {
                                    Text("Reiniciar", fontSize = 12.sp, color = theme.textColorSecondary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LazyColumn(
                            state = syncListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(syncDraftLines) { idx, line ->
                                val isCursor = (idx == syncCursorIndex)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isCursor) theme.primaryColor.copy(alpha = 0.2f) else theme.surfaceColor.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (isCursor) 1.5.dp else 1.dp,
                                        color = if (isCursor) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.14f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { syncCursorIndex = idx }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (line.isSynced) theme.primaryColor.copy(alpha = 0.22f) else theme.textColorSecondary.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = if (line.isSynced) LyricsStore.formatLrcTimestamp(line.timeMs) else "--:--.--",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (line.isSynced) theme.primaryColor else theme.textColorSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = line.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isCursor) FontWeight.Bold else FontWeight.Normal,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Big ergonomic Tap-to-Sync button
                        Button(
                            onClick = {
                                if (syncCursorIndex in syncDraftLines.indices) {
                                    val stampMs = positionMsProvider()
                                    syncDraftLines[syncCursorIndex] = syncDraftLines[syncCursorIndex].copy(timeMs = stampMs)
                                    if (syncCursorIndex < syncDraftLines.lastIndex) {
                                        syncCursorIndex += 1
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primaryColor,
                                contentColor = onPrimaryColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "MARCAR LÍNEA #${(syncCursorIndex + 1).coerceAtMost(syncDraftLines.size)} AHORA",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                val serialized = LyricsStore.serializeToLrc(
                                    lines = syncDraftLines.toList(),
                                    title = song.title,
                                    artist = song.artist
                                )
                                val saved = LyricsStore.saveCustomLyrics(context, song, serialized)
                                if (saved != null) {
                                    loadedLyrics = saved
                                    editorText = saved.rawLrc
                                    offsetAdjustMs = 0L
                                    statusMessage = "¡Letra sincronizada guardada! 🎤"
                                    mode = LyricsSheetMode.KARAOKE_VIEW
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guardar letra sincronizada (.lrc)", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val customization = theme.getCustomization()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) theme.primaryColor else theme.surfaceColor.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.25f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) onPrimaryColor else theme.primaryColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = if (selected) onPrimaryColor else theme.textColorPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ManualLyricsSearchDialog(
    song: Song,
    theme: PlayerThemeOption,
    onResultSelected: (LrclibSearchResult) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val customization = theme.getCustomization()
    val scope = rememberCoroutineScope()

    val initialQuery = remember(song.id, song.title, song.artist) {
        LyricsStore.buildDefaultManualSearchQuery(song)
    }
    val targetDurationLabel = remember(song.durationSeconds) {
        if (song.durationSeconds > 0) {
            String.format(Locale.US, "%d:%02d", song.durationSeconds / 60, song.durationSeconds % 60)
        } else {
            null
        }
    }

    var searchQuery by remember(song.id) { mutableStateOf(initialQuery) }
    var searchResults by remember(song.id) { mutableStateOf<List<LrclibSearchResult>>(emptyList()) }
    var isSearching by remember(song.id) { mutableStateOf(false) }
    var hasSearched by remember(song.id) { mutableStateOf(false) }
    var searchError by remember(song.id) { mutableStateOf<String?>(null) }

    fun executeSearch() {
        val trimmed = searchQuery.trim()
        if (trimmed.isBlank()) return
        val decision = NetworkUsageManager.checkNetworkAllowed(context)
        if (decision is NetworkAccessDecision.Blocked) {
            searchResults = emptyList()
            hasSearched = true
            isSearching = false
            searchError = NetworkUsageManager.getBlockedMessage(context, decision.reason)
            return
        }
        isSearching = true
        hasSearched = true
        searchError = null
        scope.launch {
            val results = LyricsStore.searchOnlineLyrics(
                query = trimmed,
                context = context,
                referenceSong = song
            )
            searchResults = results
            isSearching = false
        }
    }

    LaunchedEffect(song.id) {
        if (initialQuery.isNotBlank()) {
            executeSearch()
        }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = theme.cardContainerColor,
            border = BorderStroke(1.2.dp, theme.primaryColor.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Búsqueda Manual de Letra",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("Actual: ")
                                    append(song.title)
                                    if (targetDurationLabel != null) {
                                        append(" • ")
                                        append(targetDurationLabel)
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                color = theme.textColorSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = theme.textColorSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search Bar Input
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Escribe título y artista...", color = theme.textColorSecondary.copy(alpha = 0.6f)) },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = customization.fontFamily,
                        color = theme.textColorPrimary
                    ),
                    singleLine = true,
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpiar",
                                        tint = theme.textColorSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { executeSearch() },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Buscar",
                                    tint = theme.primaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSearch = { executeSearch() }
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.primaryColor,
                        unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.3f),
                        focusedContainerColor = theme.surfaceColor.copy(alpha = 0.6f),
                        unfocusedContainerColor = theme.surfaceColor.copy(alpha = 0.4f)
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Content
                if (isSearching) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = theme.primaryColor, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Buscando en LRCLIB...", style = MaterialTheme.typography.bodySmall, color = theme.textColorSecondary)
                        }
                    }
                } else if (!searchError.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = searchError ?: "",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (hasSearched && searchResults.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No se encontraron letras para «$searchQuery».\nPrueba escribiendo el título y artista real de la canción.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                            color = theme.textColorSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(searchResults) { _, item ->
                            val durationFormatted = remember(item.durationSeconds) {
                                val mins = item.durationSeconds / 60
                                val secs = item.durationSeconds % 60
                                String.format(Locale.US, "%d:%02d", mins, secs)
                            }
                            val isDurationClose = remember(item.durationSeconds, song.durationSeconds) {
                                song.durationSeconds > 5 &&
                                    item.durationSeconds > 5 &&
                                    abs(item.durationSeconds - song.durationSeconds) <= 10
                            }
                            val previewSnippet = remember(item.id, item.syncedLyrics, item.plainLyrics) {
                                LyricsStore.buildLyricPreview(item, maxLines = 2)
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = theme.surfaceColor.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    width = if (isDurationClose) 1.2.dp else 1.dp,
                                    color = if (isDurationClose) theme.primaryColor.copy(alpha = 0.55f) else theme.textColorSecondary.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onResultSelected(item) }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.trackName,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = theme.textColorPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (item.hasSynced) theme.primaryColor.copy(alpha = 0.2f) else theme.textColorSecondary.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = if (item.hasSynced) "Sincronizada" else "Texto plano",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = if (item.hasSynced) theme.primaryColor else theme.textColorSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = buildString {
                                                if (item.artistName.isNotBlank()) append(item.artistName)
                                                if (item.albumName.isNotBlank()) {
                                                    if (isNotEmpty()) append(" • ")
                                                    append(item.albumName)
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                                            color = theme.textColorSecondary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.durationSeconds > 0) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (isDurationClose) {
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = theme.primaryColor.copy(alpha = 0.18f)
                                                    ) {
                                                        Text(
                                                            text = "≈ dur.",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = customization.fontFamily
                                                            ),
                                                            color = theme.primaryColor,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = durationFormatted,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                                    color = if (isDurationClose) theme.primaryColor else theme.textColorSecondary
                                                )
                                            }
                                        }
                                    }

                                    if (previewSnippet.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "«$previewSnippet»",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                            color = theme.textColorSecondary.copy(alpha = 0.8f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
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
