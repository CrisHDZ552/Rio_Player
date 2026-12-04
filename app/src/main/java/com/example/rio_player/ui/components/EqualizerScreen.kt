package com.example.rio_player.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.data.UserProfileManager
import com.example.rio_player.player.EqualizerManager
import com.example.rio_player.player.EqualizerPreset
import com.example.rio_player.player.EqualizerProfileIO
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import com.example.rio_player.ui.theme.getSwitchColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    currentTheme: PlayerThemeOption,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    equalizerManager: EqualizerManager? = null
) {
    val context = LocalContext.current
    val eqManager = remember(equalizerManager) { equalizerManager ?: EqualizerManager(context) }
    val userProfileManager = remember { UserProfileManager(context) }
    val customization = currentTheme.getCustomization()
    val isMonochrome = currentTheme == PlayerThemeOption.MICHX_MONOCHROME
    val onPrimaryColor = remember(currentTheme) {
        if (currentTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    val cardBorderColor = remember(currentTheme, customization) {
        (customization.borderColor ?: currentTheme.primaryColor).copy(alpha = 0.24f)
    }
    val dividerColor = currentTheme.textColorSecondary.copy(alpha = 0.14f)

    val toastState = rememberRioToastState()
    val eqStateVersion by eqManager.stateVersion.collectAsState()

    var isEqEnabled by remember(eqManager) { mutableStateOf(eqManager.isEnabled) }
    var bassBoostValue by remember(eqManager) { mutableFloatStateOf(eqManager.bassBoostLevel.toFloat()) }
    var currentPresetName by remember(eqManager) { mutableStateOf(eqManager.currentPresetName) }
    var customProfiles by remember(eqManager) { mutableStateOf(eqManager.getCustomPresets()) }
    var isMonoOutput by remember(eqManager) { mutableStateOf(eqManager.isMonoOutput) }
    var channelBalance by remember(eqManager) { mutableFloatStateOf(eqManager.channelBalance) }
    var mirrorBalanceToBothEars by remember(eqManager) { mutableStateOf(eqManager.mirrorBalanceToBothEars) }

    // Tracks which saved custom profile is currently loaded for editing/updating
    var activeCustomProfileName by remember(eqManager) {
        mutableStateOf(
            if (eqManager.hasCustomProfileWithName(eqManager.currentPresetName)) eqManager.currentPresetName else null
        )
    }

    val bandFrequencies = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
    var bandValues by remember(eqManager) {
        mutableStateOf(eqManager.bandLevels.map { it.toFloat() })
    }

    // Keep UI synced whenever profiles/presets are imported externally
    LaunchedEffect(eqStateVersion) {
        isEqEnabled = eqManager.isEnabled
        bassBoostValue = eqManager.bassBoostLevel.toFloat()
        currentPresetName = eqManager.currentPresetName
        bandValues = eqManager.bandLevels.map { it.toFloat() }
        customProfiles = eqManager.getCustomPresets()
        isMonoOutput = eqManager.isMonoOutput
        channelBalance = eqManager.channelBalance
        mirrorBalanceToBothEars = eqManager.mirrorBalanceToBothEars
        activeCustomProfileName = if (eqManager.hasCustomProfileWithName(eqManager.currentPresetName)) {
            eqManager.currentPresetName
        } else {
            activeCustomProfileName?.takeIf { eqManager.hasCustomProfileWithName(it) }
        }
    }

    // Detect if the user modified any parameter relative to the currently loaded custom profile
    val loadedCustomProfile = remember(activeCustomProfileName, customProfiles) {
        activeCustomProfileName?.let { target ->
            customProfiles.firstOrNull { it.name.equals(target, ignoreCase = true) }
        }
    }
    val hasUnsavedChanges = remember(
        loadedCustomProfile,
        bandValues,
        bassBoostValue,
        isMonoOutput,
        channelBalance,
        mirrorBalanceToBothEars
    ) {
        if (loadedCustomProfile == null) {
            false
        } else {
            val bandsChanged = (0 until 5).any { idx ->
                val savedVal = loadedCustomProfile.bandLevels.getOrElse(idx) { 0 }.toInt()
                abs(bandValues.getOrElse(idx) { 0f }.roundToInt() - savedVal) >= 20
            }
            val bassChanged = abs(bassBoostValue.roundToInt() - (loadedCustomProfile.bassBoostLevel ?: 0).toInt()) >= 10
            val monoChanged = isMonoOutput != (loadedCustomProfile.isMono ?: false)
            val balanceChanged = abs(channelBalance - (loadedCustomProfile.channelBalance ?: 0f)) >= 0.02f
            val mirrorChanged = mirrorBalanceToBothEars != (loadedCustomProfile.mirrorBalanceToBothEars ?: false)
            bandsChanged || bassChanged || monoChanged || balanceChanged || mirrorChanged
        }
    }

    var showSaveDialog by remember { mutableStateOf(false) }
    var saveDialogEditingTarget by remember { mutableStateOf<String?>(null) }
    var profileToEditOptions by remember { mutableStateOf<EqualizerPreset?>(null) }
    var profileToDelete by remember { mutableStateOf<EqualizerPreset?>(null) }
    var profilePendingExport by remember { mutableStateOf<EqualizerPreset?>(null) }
    var manualImportedProfile by remember { mutableStateOf<EqualizerPreset?>(null) }

    val eqIoScope = rememberCoroutineScope()

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { targetUri ->
        val preset = profilePendingExport
        profilePendingExport = null
        if (targetUri != null && preset != null) {
            val authorName = userProfileManager.getUserName()
            eqIoScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    EqualizerProfileIO.exportProfileToUri(
                        context = context,
                        uri = targetUri,
                        preset = preset,
                        authorFallback = authorName
                    )
                }
                toastState.show(
                    if (saved) "Archivo .rioeq guardado para \"${preset.name}\""
                    else "No se pudo guardar el archivo .rioeq"
                )
            }
        }
    }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { sourceUri ->
        if (sourceUri != null) {
            eqIoScope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    EqualizerProfileIO.readProfileFromUri(context, sourceUri)
                }
                if (parsed != null) {
                    manualImportedProfile = parsed
                } else {
                    toastState.show("El archivo seleccionado no es un perfil válido de Rio Player (.rioeq)")
                }
            }
        }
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
                        Column {
                            Text(
                                text = tr("Ecualizador", "Equalizer"),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val activeLabel = loadedCustomProfile?.let { prof ->
                                if (hasUnsavedChanges) "${prof.name} • Modificado" else prof.name
                            } ?: if (isMonochrome) stripEmojis(currentPresetName) else currentPresetName
                            Text(
                                text = if (isEqEnabled) activeLabel else "Ecualizador apagado",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = customization.fontFamily,
                                    fontWeight = if (hasUnsavedChanges) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (hasUnsavedChanges) currentTheme.primaryColor else currentTheme.textColorSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(currentTheme.cardContainerColor.copy(alpha = 0.85f))
                                .border(1.dp, cardBorderColor, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = currentTheme.textColorPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { importDocumentLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(currentTheme.cardContainerColor.copy(alpha = 0.85f))
                                .border(1.dp, cardBorderColor, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileUpload,
                                contentDescription = "Importar .rioeq",
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // =========================================================================
                // 1. MASTER CONSOLE HEADER & SMART PROFILE SAVE / UPDATE BAR
                // =========================================================================
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = customization.cardShape,
                        color = currentTheme.cardContainerColor,
                        border = BorderStroke(1.dp, cardBorderColor),
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            currentTheme.primaryColor.copy(alpha = 0.14f),
                                            Color.Transparent,
                                            currentTheme.secondaryColor.copy(alpha = 0.08f)
                                        )
                                    )
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isEqEnabled) currentTheme.primaryColor.copy(alpha = 0.2f)
                                            else currentTheme.surfaceColor.copy(alpha = 0.6f)
                                        )
                                        .border(
                                            1.dp,
                                            if (isEqEnabled) currentTheme.primaryColor.copy(alpha = 0.5f) else dividerColor,
                                            RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = null,
                                        tint = if (isEqEnabled) currentTheme.primaryColor else currentTheme.textColorSecondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Motor de Ecualizador",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )
                                    Text(
                                        text = if (isEqEnabled) "Procesamiento HD activo" else "Efectos de bandas en pausa",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = if (isEqEnabled) currentTheme.primaryColor else currentTheme.textColorSecondary
                                    )
                                }

                                Switch(
                                    checked = isEqEnabled,
                                    onCheckedChange = { enabled ->
                                        isEqEnabled = enabled
                                        eqManager.toggleEnabled(enabled)
                                    },
                                    colors = currentTheme.getSwitchColors()
                                )
                            }

                            HorizontalDivider(color = dividerColor)

                            // Smart Action Bar: Update active modified profile OR Save new profile
                            AnimatedVisibility(
                                visible = loadedCustomProfile != null && hasUnsavedChanges,
                                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val target = loadedCustomProfile ?: return@Button
                                                val updated = eqManager.updateCustomProfile(
                                                    originalName = target.name,
                                                    newName = target.name,
                                                    author = userProfileManager.getUserName()
                                                )
                                                activeCustomProfileName = updated.name
                                                currentPresetName = updated.name
                                                customProfiles = eqManager.getCustomPresets()
                                                toastState.show("Perfil \"${updated.name}\" actualizado")
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = currentTheme.primaryColor,
                                                contentColor = onPrimaryColor
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                            modifier = Modifier.weight(1.3f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Save,
                                                contentDescription = null,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Actualizar \"${loadedCustomProfile?.name ?: ""}\"",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                saveDialogEditingTarget = null
                                                showSaveDialog = true
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.5f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier.weight(0.7f)
                                        ) {
                                            Text(
                                                text = "Nuevo",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorPrimary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            if (loadedCustomProfile == null || !hasUnsavedChanges) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            saveDialogEditingTarget = loadedCustomProfile?.name
                                            showSaveDialog = true
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = currentTheme.primaryColor,
                                            contentColor = onPrimaryColor
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BookmarkAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Guardar perfil",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { importDocumentLauncher.launch(arrayOf("*/*")) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.5f)),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FileUpload,
                                            contentDescription = null,
                                            tint = currentTheme.primaryColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Importar .rioeq",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.textColorPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // =========================================================================
                // 2. PRESETS INTEGRADOS (Clean horizontal strip)
                // =========================================================================
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EqSectionHeader(
                            label = "PRESETS RÁPIDOS",
                            theme = currentTheme,
                            fontFamily = customization.fontFamily
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(eqManager.presets, key = { it.name }) { preset ->
                                val isSelected = preset.name == currentPresetName && loadedCustomProfile == null
                                val displayName = if (isMonochrome) stripEmojis(preset.name) else preset.name
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable(enabled = isEqEnabled) {
                                            activeCustomProfileName = null
                                            eqManager.applyPreset(preset)
                                            currentPresetName = preset.name
                                            bandValues = eqManager.bandLevels.map { it.toFloat() }
                                            bassBoostValue = eqManager.bassBoostLevel.toFloat()
                                        },
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) currentTheme.primaryColor else currentTheme.cardContainerColor,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) currentTheme.primaryColor else cardBorderColor
                                    )
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = if (isSelected) onPrimaryColor else currentTheme.textColorPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // =========================================================================
                // 3. STUDIO 5-BAND CONSOLE (Live Frequency Curve + 5 Rotary Knobs!)
                // =========================================================================
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EqSectionHeader(
                            label = "CONSOLA DE 5 BANDAS",
                            theme = currentTheme,
                            fontFamily = customization.fontFamily
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isEqEnabled) 1f else 0.55f),
                            shape = customization.cardShape,
                            color = currentTheme.cardContainerColor,
                            border = BorderStroke(1.dp, cardBorderColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Top bar inside card
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = null,
                                            tint = currentTheme.primaryColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "Curva y Perillas de Frecuencia",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorPrimary
                                            )
                                            Text(
                                                text = "Desliza ← → para girar • Doble toque = 0 dB",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = customization.fontFamily
                                                ),
                                                color = currentTheme.textColorSecondary
                                            )
                                        }
                                    }

                                    TextButton(
                                        enabled = isEqEnabled,
                                        onClick = {
                                            val updated = List(5) { 0f }
                                            bandValues = updated
                                            for (i in 0 until 5) {
                                                eqManager.setBandLevel(i, 0)
                                            }
                                            if (loadedCustomProfile == null) {
                                                currentPresetName = "Plano"
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RestartAlt,
                                            contentDescription = null,
                                            tint = currentTheme.primaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "0 dB",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.primaryColor
                                        )
                                    }
                                }

                                // Live Smooth Frequency Response Visualizer
                                LiveFrequencyCurveGraph(
                                    bandValues = bandValues,
                                    theme = currentTheme,
                                    fontFamily = customization.fontFamily
                                )

                                // Row 1 of Knobs: 60 Hz, 230 Hz, 910 Hz
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    for (index in 0..2) {
                                        val lvl = bandValues.getOrElse(index) { 0f }
                                        val db = (lvl / 100f).roundToInt()
                                        StudioRotaryKnob(
                                            value = (lvl / 1500f).coerceIn(-1f, 1f),
                                            isBipolar = true,
                                            enabled = isEqEnabled,
                                            knobSize = 84.dp,
                                            title = bandFrequencies[index],
                                            readout = if (db > 0) "+$db dB" else "$db dB",
                                            theme = currentTheme,
                                            fontFamily = customization.fontFamily,
                                            onValueChange = { norm ->
                                                val millibels = (norm * 1500f).coerceIn(-1500f, 1500f)
                                                val snapped = if (abs(millibels) < 40f) 0f else millibels
                                                val updated = bandValues.toMutableList()
                                                updated[index] = snapped
                                                bandValues = updated
                                                eqManager.setBandLevel(index, snapped.roundToInt().toShort(), persist = false)
                                                if (loadedCustomProfile == null) {
                                                    currentPresetName = "Personalizado 🎛️"
                                                }
                                            },
                                            onDragFinished = {
                                                eqManager.persistCurrentToneSettings()
                                            },
                                            onDoubleTapReset = {
                                                val updated = bandValues.toMutableList()
                                                updated[index] = 0f
                                                bandValues = updated
                                                eqManager.setBandLevel(index, 0)
                                                if (loadedCustomProfile == null) {
                                                    currentPresetName = "Personalizado 🎛️"
                                                }
                                            }
                                        )
                                    }
                                }

                                // Row 2 of Knobs: 3.6 kHz, 14 kHz (centered cleanly)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    for (index in 3..4) {
                                        val lvl = bandValues.getOrElse(index) { 0f }
                                        val db = (lvl / 100f).roundToInt()
                                        StudioRotaryKnob(
                                            value = (lvl / 1500f).coerceIn(-1f, 1f),
                                            isBipolar = true,
                                            enabled = isEqEnabled,
                                            knobSize = 84.dp,
                                            title = bandFrequencies[index],
                                            readout = if (db > 0) "+$db dB" else "$db dB",
                                            theme = currentTheme,
                                            fontFamily = customization.fontFamily,
                                            onValueChange = { norm ->
                                                val millibels = (norm * 1500f).coerceIn(-1500f, 1500f)
                                                val snapped = if (abs(millibels) < 40f) 0f else millibels
                                                val updated = bandValues.toMutableList()
                                                updated[index] = snapped
                                                bandValues = updated
                                                eqManager.setBandLevel(index, snapped.roundToInt().toShort(), persist = false)
                                                if (loadedCustomProfile == null) {
                                                    currentPresetName = "Personalizado 🎛️"
                                                }
                                            },
                                            onDragFinished = {
                                                eqManager.persistCurrentToneSettings()
                                            },
                                            onDoubleTapReset = {
                                                val updated = bandValues.toMutableList()
                                                updated[index] = 0f
                                                bandValues = updated
                                                eqManager.setBandLevel(index, 0)
                                                if (loadedCustomProfile == null) {
                                                    currentPresetName = "Personalizado 🎛️"
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // =========================================================================
                // 4. MASTER KNOBS DECK: BASS BOOST + BALANCE + ESTÉREO/MONO + AMBOS AUDÍFONOS
                // =========================================================================
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EqSectionHeader(
                            label = "POTENCIA Y SALIDA DE AUDIO",
                            theme = currentTheme,
                            fontFamily = customization.fontFamily
                        )

                        MasterOutputDeckCard(
                            isEqEnabled = isEqEnabled,
                            bassBoostValue = bassBoostValue,
                            isMono = isMonoOutput,
                            balance = channelBalance,
                            mirrorToBothEars = mirrorBalanceToBothEars,
                            theme = currentTheme,
                            cardBorderColor = cardBorderColor,
                            dividerColor = dividerColor,
                            onPrimaryColor = onPrimaryColor,
                            onBassBoostChanged = { newBass, persist ->
                                bassBoostValue = newBass
                                eqManager.setBassBoost(newBass.roundToInt().toShort(), persist = persist)
                            },
                            onMonoChanged = { mono ->
                                isMonoOutput = mono
                                eqManager.setMonoOutput(mono)
                            },
                            onBalanceChanged = { newBal, persist ->
                                val clamped = newBal.coerceIn(-1f, 1f)
                                val snapped = if (abs(clamped) < 0.025f) 0f else clamped
                                channelBalance = snapped
                                eqManager.setChannelBalance(snapped, persist = persist)
                            },
                            onToneDragFinished = {
                                eqManager.persistCurrentToneSettings()
                            },
                            onMirrorToBothEarsChanged = { mirror ->
                                mirrorBalanceToBothEars = mirror
                                eqManager.setMirrorBalanceToBothEars(mirror)
                            }
                        )
                    }
                }

                // =========================================================================
                // 5. MIS PERFILES GUARDADOS (Aplicar, Editar, Compartir .rioeq, Exportar, Borrar)
                // =========================================================================
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EqSectionHeader(
                                label = "MIS PERFILES GUARDADOS",
                                theme = currentTheme,
                                fontFamily = customization.fontFamily,
                                includeHorizontalPadding = false
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = currentTheme.primaryColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${customProfiles.size}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.primaryColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = customization.cardShape,
                            color = currentTheme.cardContainerColor,
                            border = BorderStroke(1.dp, cardBorderColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (customProfiles.isEmpty()) {
                                    Text(
                                        text = "Gira las perillas a tu gusto y toca \"Guardar perfil\" para guardar tu configuración completa (bandas, bajos, estéreo/mono y balance) y compartirla en archivo .rioeq.",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorSecondary
                                    )
                                } else {
                                    customProfiles.forEach { profile ->
                                        val isSelected = profile.name.equals(activeCustomProfileName, ignoreCase = true)
                                        val bassPct = ((profile.bassBoostLevel ?: 0) / 10)
                                        val audioSummary = buildProfileRoutingTag(profile)

                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    activeCustomProfileName = profile.name
                                                    eqManager.applyPreset(profile)
                                                    currentPresetName = profile.name
                                                    bandValues = eqManager.bandLevels.map { it.toFloat() }
                                                    bassBoostValue = eqManager.bassBoostLevel.toFloat()
                                                    isMonoOutput = eqManager.isMonoOutput
                                                    channelBalance = eqManager.channelBalance
                                                    mirrorBalanceToBothEars = eqManager.mirrorBalanceToBothEars
                                                },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isSelected) {
                                                currentTheme.primaryColor.copy(alpha = 0.14f)
                                            } else {
                                                currentTheme.surfaceColor.copy(alpha = 0.55f)
                                            },
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) currentTheme.primaryColor else dividerColor
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Text(
                                                                text = profile.name,
                                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontFamily = customization.fontFamily
                                                                ),
                                                                color = if (isSelected) currentTheme.primaryColor else currentTheme.textColorPrimary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            if (isSelected) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(50),
                                                                    color = currentTheme.primaryColor.copy(alpha = 0.2f)
                                                                ) {
                                                                    Text(
                                                                        text = if (hasUnsavedChanges) "Editando" else "Activo",
                                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontFamily = customization.fontFamily
                                                                        ),
                                                                        color = currentTheme.primaryColor,
                                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        val bandSummary = profile.bandLevels.take(5).joinToString(" ") { lvl ->
                                                            val db = lvl / 100
                                                            if (db > 0) "+$db" else "$db"
                                                        }
                                                        Text(
                                                            text = "dB [$bandSummary] • Bass $bassPct% • $audioSummary",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFamily = customization.fontFamily
                                                            ),
                                                            color = currentTheme.textColorSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }

                                                // Clean Action Row for each profile: Editar, Compartir, Exportar, Eliminar
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    ProfileMiniActionPill(
                                                        icon = Icons.Default.Edit,
                                                        label = "Editar",
                                                        tint = currentTheme.primaryColor,
                                                        theme = currentTheme,
                                                        fontFamily = customization.fontFamily,
                                                        modifier = Modifier.weight(1f),
                                                        onClick = {
                                                            // Load the profile into console so user can edit knobs or rename
                                                            activeCustomProfileName = profile.name
                                                            eqManager.applyPreset(profile)
                                                            currentPresetName = profile.name
                                                            bandValues = eqManager.bandLevels.map { it.toFloat() }
                                                            bassBoostValue = eqManager.bassBoostLevel.toFloat()
                                                            isMonoOutput = eqManager.isMonoOutput
                                                            channelBalance = eqManager.channelBalance
                                                            mirrorBalanceToBothEars = eqManager.mirrorBalanceToBothEars
                                                            profileToEditOptions = profile
                                                        }
                                                    )

                                                    ProfileMiniActionPill(
                                                        icon = Icons.Default.Share,
                                                        label = "Enviar",
                                                        tint = currentTheme.primaryColor,
                                                        theme = currentTheme,
                                                        fontFamily = customization.fontFamily,
                                                        modifier = Modifier.weight(1f),
                                                        onClick = {
                                                            val ok = EqualizerProfileIO.shareProfile(
                                                                context = context,
                                                                preset = profile,
                                                                authorFallback = userProfileManager.getUserName()
                                                            )
                                                            if (!ok) {
                                                                toastState.show("No se pudo compartir el perfil")
                                                            }
                                                        }
                                                    )

                                                    IconButton(
                                                        onClick = {
                                                            profilePendingExport = profile
                                                            exportDocumentLauncher.launch(
                                                                EqualizerProfileIO.buildSuggestedFileName(profile.name)
                                                            )
                                                        },
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .background(currentTheme.cardContainerColor)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.FileDownload,
                                                            contentDescription = "Exportar archivo .rioeq",
                                                            tint = currentTheme.textColorPrimary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }

                                                    IconButton(
                                                        onClick = { profileToDelete = profile },
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .background(currentTheme.cardContainerColor)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.DeleteOutline,
                                                            contentDescription = "Eliminar perfil",
                                                            tint = if (isMonochrome) currentTheme.textColorSecondary else Color(0xFFFF6E6E),
                                                            modifier = Modifier.size(18.dp)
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

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }

        // Save / Update Custom Profile Dialog
        if (showSaveDialog) {
            SaveEqualizerProfileDialog(
                theme = currentTheme,
                bandLevels = bandValues.map { it.roundToInt().toShort() },
                bassBoostLevel = bassBoostValue.roundToInt().toShort(),
                isMono = isMonoOutput,
                channelBalance = channelBalance,
                mirrorBothEars = mirrorBalanceToBothEars,
                initialName = saveDialogEditingTarget ?: "",
                isUpdatingExisting = saveDialogEditingTarget != null,
                alreadyExistsCheck = { name ->
                    eqManager.hasCustomProfileWithName(name) &&
                        !name.equals(saveDialogEditingTarget ?: "", ignoreCase = true)
                },
                onDismiss = {
                    showSaveDialog = false
                    saveDialogEditingTarget = null
                },
                onSave = { chosenName, shareAfterSave ->
                    val savedProfile = if (saveDialogEditingTarget != null) {
                        eqManager.updateCustomProfile(
                            originalName = saveDialogEditingTarget!!,
                            newName = chosenName,
                            author = userProfileManager.getUserName()
                        )
                    } else {
                        eqManager.saveCustomProfile(
                            name = chosenName,
                            author = userProfileManager.getUserName()
                        )
                    }
                    activeCustomProfileName = savedProfile.name
                    currentPresetName = savedProfile.name
                    customProfiles = eqManager.getCustomPresets()
                    showSaveDialog = false
                    saveDialogEditingTarget = null

                    if (shareAfterSave) {
                        EqualizerProfileIO.shareProfile(
                            context = context,
                            preset = savedProfile,
                            authorFallback = userProfileManager.getUserName()
                        )
                    } else {
                        toastState.show("Perfil \"${savedProfile.name}\" guardado")
                    }
                }
            )
        }

        // Edit / Rename Loaded Profile Dialog
        profileToEditOptions?.let { target ->
            EditProfileDialog(
                profile = target,
                theme = currentTheme,
                onDismiss = { profileToEditOptions = null },
                onRename = { newName ->
                    val renamed = eqManager.renameCustomProfile(target.name, newName)
                    if (renamed != null) {
                        activeCustomProfileName = renamed.name
                        currentPresetName = renamed.name
                        customProfiles = eqManager.getCustomPresets()
                        toastState.show("Perfil renombrado a \"${renamed.name}\"")
                    }
                    profileToEditOptions = null
                },
                onEditKnobs = {
                    profileToEditOptions = null
                    toastState.show(
                        "Ajusta las perillas y toca \"Actualizar ${target.name}\" arriba para guardar"
                    )
                }
            )
        }

        // Delete Custom Profile Confirmation Dialog
        profileToDelete?.let { target ->
            AlertDialog(
                onDismissRequest = { profileToDelete = null },
                containerColor = currentTheme.cardContainerColor,
                shape = customization.cardShape,
                title = {
                    Text(
                        text = "Eliminar perfil",
                        fontFamily = customization.fontFamily,
                        fontWeight = FontWeight.Bold,
                        color = currentTheme.textColorPrimary
                    )
                },
                text = {
                    Text(
                        text = "¿Seguro que quieres eliminar el perfil \"${target.name}\"?",
                        fontFamily = customization.fontFamily,
                        color = currentTheme.textColorSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            eqManager.deleteCustomProfile(target.name)
                            if (activeCustomProfileName.equals(target.name, ignoreCase = true)) {
                                activeCustomProfileName = null
                            }
                            customProfiles = eqManager.getCustomPresets()
                            currentPresetName = eqManager.currentPresetName
                            profileToDelete = null
                            toastState.show("Perfil \"${target.name}\" eliminado")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMonochrome) Color.White else Color(0xFFFF5252),
                            contentColor = if (isMonochrome) Color.Black else Color.White
                        )
                    ) {
                        Text("Eliminar", fontFamily = customization.fontFamily, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { profileToDelete = null }) {
                        Text("Cancelar", fontFamily = customization.fontFamily, color = currentTheme.textColorSecondary)
                    }
                }
            )
        }

        // Manual Import Confirmation Dialog
        manualImportedProfile?.let { incoming ->
            ImportEqualizerProfileDialog(
                profile = incoming,
                theme = currentTheme,
                alreadyExistsCheck = { eqManager.hasCustomProfileWithName(it) },
                onDismiss = { manualImportedProfile = null },
                onConfirmImport = { finalName ->
                    val saved = eqManager.importCustomProfile(
                        profile = incoming.copy(name = finalName),
                        applyImmediately = true
                    )
                    manualImportedProfile = null
                    isEqEnabled = eqManager.isEnabled
                    activeCustomProfileName = saved.name
                    currentPresetName = saved.name
                    bandValues = eqManager.bandLevels.map { it.toFloat() }
                    bassBoostValue = eqManager.bassBoostLevel.toFloat()
                    isMonoOutput = eqManager.isMonoOutput
                    channelBalance = eqManager.channelBalance
                    mirrorBalanceToBothEars = eqManager.mirrorBalanceToBothEars
                    customProfiles = eqManager.getCustomPresets()
                    toastState.show("Perfil \"${saved.name}\" importado y aplicado")
                }
            )
        }
    }
}

@Composable
private fun EqSectionHeader(
    label: String,
    theme: PlayerThemeOption,
    fontFamily: FontFamily,
    includeHorizontalPadding: Boolean = true
) {
    Row(
        modifier = if (includeHorizontalPadding) Modifier.padding(horizontal = 6.dp) else Modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(theme.primaryColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
                fontFamily = fontFamily
            ),
            color = theme.textColorSecondary
        )
    }
}

@Composable
private fun LiveFrequencyCurveGraph(
    bandValues: List<Float>,
    theme: PlayerThemeOption,
    fontFamily: FontFamily
) {
    val labels = remember { listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz") }
    val linePath = remember { Path() }
    val fillPath = remember { Path() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = theme.surfaceColor.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
            ) {
                val w = size.width
                val h = size.height
                val padX = 14.dp.toPx()
                val padY = 10.dp.toPx()
                val usableW = (w - padX * 2f).coerceAtLeast(1f)
                val usableH = (h - padY * 2f).coerceAtLeast(1f)
                val midY = padY + usableH / 2f

                // Subtle reference horizontal lines (+15, 0, -15 dB)
                drawLine(
                    color = theme.textColorSecondary.copy(alpha = 0.14f),
                    start = Offset(padX, padY),
                    end = Offset(w - padX, padY),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = theme.textColorSecondary.copy(alpha = 0.28f),
                    start = Offset(padX, midY),
                    end = Offset(w - padX, midY),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = theme.textColorSecondary.copy(alpha = 0.14f),
                    start = Offset(padX, h - padY),
                    end = Offset(w - padX, h - padY),
                    strokeWidth = 1.dp.toPx()
                )

                val points = Array(5) { i ->
                    val norm = (bandValues.getOrElse(i) { 0f } / 1500f).coerceIn(-1f, 1f)
                    val x = padX + (usableW * i / 4f)
                    val y = midY - (norm * (usableH / 2f))
                    Offset(x, y)
                }

                linePath.rewind()
                linePath.moveTo(points[0].x, points[0].y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    linePath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }

                fillPath.rewind()
                fillPath.addPath(linePath)
                fillPath.lineTo(points[4].x, h - padY)
                fillPath.lineTo(points[0].x, h - padY)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            theme.primaryColor.copy(alpha = 0.32f),
                            theme.primaryColor.copy(alpha = 0.02f)
                        ),
                        startY = padY,
                        endY = h - padY
                    )
                )

                drawPath(
                    path = linePath,
                    color = theme.primaryColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )

                // Glowing frequency points
                points.forEach { pt ->
                    drawCircle(
                        color = theme.primaryColor.copy(alpha = 0.28f),
                        radius = 7.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = theme.primaryColor,
                        radius = 3.8.dp.toPx(),
                        center = pt
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                labels.forEachIndexed { idx, freq ->
                    val db = (bandValues.getOrElse(idx) { 0f } / 100f).roundToInt()
                    Text(
                        text = "$freq ${if (db > 0) "+$db" else "$db"}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = theme.textColorSecondary
                    )
                }
            }
        }
    }
}

/**
 * Reusable studio rotary knob supporting both:
 * - Bipolar mode (`isBipolar = true`): value in [-1f, +1f], arc sweeps from 12 o'clock center
 * - Unipolar mode (`isBipolar = false`): value in [0f, 1f], arc sweeps clockwise from 7 o'clock
 *
 * Uses horizontal drag (`← →`) so it NEVER conflicts with vertical LazyColumn scrolling,
 * and supports double-tap to reset to default!
 */
@Composable
private fun StudioRotaryKnob(
    value: Float,
    isBipolar: Boolean,
    enabled: Boolean,
    knobSize: Dp,
    title: String,
    readout: String,
    theme: PlayerThemeOption,
    fontFamily: FontFamily,
    subtitle: String? = null,
    onValueChange: (Float) -> Unit,
    onDoubleTapReset: () -> Unit,
    onDragFinished: (() -> Unit)? = null
) {
    val latestValue by rememberUpdatedState(value)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnDoubleTapReset by rememberUpdatedState(onDoubleTapReset)
    val latestOnDragFinished by rememberUpdatedState(onDragFinished)

    val minVal = if (isBipolar) -1f else 0f
    val maxVal = 1f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(isBipolar) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (latestEnabled) latestOnDoubleTapReset()
                        }
                    )
                }
                .pointerInput(isBipolar) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (latestEnabled) latestOnDragFinished?.invoke()
                        },
                        onDragCancel = {
                            if (latestEnabled) latestOnDragFinished?.invoke()
                        }
                    ) { change, dragAmount ->
                        if (!latestEnabled) return@detectHorizontalDragGestures
                        change.consume()
                        val sensitivity = if (isBipolar) 135f else 190f
                        val next = (latestValue + (dragAmount / sensitivity)).coerceIn(minVal, maxVal)
                        latestOnValueChange(next)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 4.5.dp.toPx()
                val arcInset = strokeWidth + 1.dp.toPx()
                val arcSize = Size(size.width - arcInset * 2f, size.height - arcInset * 2f)
                val center = Offset(size.width / 2f, size.height / 2f)
                val knobRadius = (size.minDimension / 2f) - 9.dp.toPx()
                val accent = if (enabled) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.45f)

                // Full 270-degree background arc (135° to 405°)
                drawArc(
                    color = theme.textColorSecondary.copy(alpha = 0.22f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                val pointerAngleDeg: Float
                if (isBipolar) {
                    val clamped = value.coerceIn(-1f, 1f)
                    val sweep = clamped * 135f
                    pointerAngleDeg = -90f + sweep
                    if (abs(sweep) > 1.5f) {
                        drawArc(
                            color = accent,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(arcInset, arcInset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    } else {
                        drawCircle(
                            color = accent,
                            radius = 3.dp.toPx(),
                            center = Offset(center.x, arcInset)
                        )
                    }
                } else {
                    val clamped = value.coerceIn(0f, 1f)
                    val sweep = clamped * 270f
                    pointerAngleDeg = 135f + sweep
                    if (sweep > 1.5f) {
                        drawArc(
                            color = accent,
                            startAngle = 135f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(arcInset, arcInset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                // Metallic-style dark dial body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            theme.cardContainerColor,
                            theme.surfaceColor
                        ),
                        center = Offset(center.x - knobRadius * 0.2f, center.y - knobRadius * 0.2f),
                        radius = knobRadius * 1.4f
                    ),
                    radius = knobRadius,
                    center = center
                )
                drawCircle(
                    color = theme.textColorSecondary.copy(alpha = 0.34f),
                    radius = knobRadius,
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx())
                )

                // Pointer needle inside the dial
                val angleRad = pointerAngleDeg * PI / 180.0
                val startOffset = Offset(
                    x = center.x + (knobRadius * 0.38f * cos(angleRad)).toFloat(),
                    y = center.y + (knobRadius * 0.38f * sin(angleRad)).toFloat()
                )
                val endOffset = Offset(
                    x = center.x + (knobRadius * 0.78f * cos(angleRad)).toFloat(),
                    y = center.y + (knobRadius * 0.78f * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = accent,
                    start = startOffset,
                    end = endOffset,
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Text(
            text = readout,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFamily = fontFamily
            ),
            color = if (enabled) theme.primaryColor else theme.textColorSecondary
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            ),
            color = theme.textColorPrimary,
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontFamily = fontFamily
                ),
                color = theme.textColorSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MasterOutputDeckCard(
    isEqEnabled: Boolean,
    bassBoostValue: Float,
    isMono: Boolean,
    balance: Float,
    mirrorToBothEars: Boolean,
    theme: PlayerThemeOption,
    cardBorderColor: Color,
    dividerColor: Color,
    onPrimaryColor: Color,
    onBassBoostChanged: (Float, Boolean) -> Unit,
    onMonoChanged: (Boolean) -> Unit,
    onBalanceChanged: (Float, Boolean) -> Unit,
    onToneDragFinished: () -> Unit,
    onMirrorToBothEarsChanged: (Boolean) -> Unit
) {
    val customization = theme.getCustomization()
    val bassPct = (bassBoostValue / 10f).roundToInt().coerceIn(0, 100)
    val bassDb = (bassBoostValue / 1000f) * EqualizerManager.MAX_SUB_BASS_DB
    val leftPct = if (balance > 0f) ((1f - balance) * 100f).roundToInt().coerceIn(0, 100) else 100
    val rightPct = if (balance < 0f) ((1f + balance) * 100f).roundToInt().coerceIn(0, 100) else 100

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = customization.cardShape,
        color = theme.cardContainerColor,
        border = BorderStroke(1.dp, cardBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Side-by-Side Big Knobs: Bass Boost (Left) + Channel Balance (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .alpha(if (isEqEnabled) 1f else 0.55f),
                    contentAlignment = Alignment.Center
                ) {
                    StudioRotaryKnob(
                        value = (bassBoostValue / 1000f).coerceIn(0f, 1f),
                        isBipolar = false,
                        enabled = isEqEnabled,
                        knobSize = 112.dp,
                        title = "Aumento de bajos",
                        readout = "$bassPct%",
                        subtitle = if (bassPct > 0) "+${"%.1f".format(bassDb)} dB" else "Apagado",
                        theme = theme,
                        fontFamily = customization.fontFamily,
                        onValueChange = { norm ->
                            onBassBoostChanged((norm * 1000f).coerceIn(0f, 1000f), false)
                        },
                        onDragFinished = onToneDragFinished,
                        onDoubleTapReset = { onBassBoostChanged(0f, true) }
                    )
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    StudioRotaryKnob(
                        value = balance.coerceIn(-1f, 1f),
                        isBipolar = true,
                        enabled = true,
                        knobSize = 112.dp,
                        title = "Balance de canal",
                        readout = if (abs(balance) < 0.025f) "Centro" else "I:$leftPct%  D:$rightPct%",
                        subtitle = if (abs(balance) < 0.025f) "100% / 100%" else if (balance < 0f) "Enfoque Izq" else "Enfoque Der",
                        theme = theme,
                        fontFamily = customization.fontFamily,
                        onValueChange = { onBalanceChanged(it, false) },
                        onDragFinished = onToneDragFinished,
                        onDoubleTapReset = { onBalanceChanged(0f, true) }
                    )
                }
            }

            HorizontalDivider(color = dividerColor)

            // Estéreo / Mono Segmented Control
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(theme.surfaceColor.copy(alpha = 0.7f))
                    .border(1.dp, dividerColor, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(false to "Estéreo", true to "Mono").forEach { (monoVal, label) ->
                    val selected = isMono == monoVal
                    val bg by animateColorAsState(
                        targetValue = if (selected) theme.primaryColor else Color.Transparent,
                        animationSpec = tween(180),
                        label = "monoSegBg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .clickable { onMonoChanged(monoVal) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (selected) onPrimaryColor else theme.textColorSecondary
                        )
                    }
                }
            }

            // Quick 1-Tap L / Centro / R Balance Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    -1f to "100% Izq",
                    0f to "Centro",
                    1f to "100% Der"
                ).forEach { (targetVal, label) ->
                    val isSelected = abs(balance - targetVal) < 0.03f
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onBalanceChanged(targetVal, true) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) theme.primaryColor.copy(alpha = 0.2f) else theme.surfaceColor.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) theme.primaryColor else dividerColor
                        )
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (isSelected) theme.primaryColor else theme.textColorPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            // Dual-Ear Side Focus ("Escuchar el lado elegido en ambos audífonos")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (mirrorToBothEars) {
                    theme.primaryColor.copy(alpha = 0.14f)
                } else {
                    theme.surfaceColor.copy(alpha = 0.55f)
                },
                border = BorderStroke(
                    width = if (mirrorToBothEars) 1.5.dp else 1.dp,
                    color = if (mirrorToBothEars) theme.primaryColor else dividerColor
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMirrorToBothEarsChanged(!mirrorToBothEars) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Headphones,
                            contentDescription = null,
                            tint = if (mirrorToBothEars) theme.primaryColor else theme.textColorSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Escuchar el lado elegido en ambos audífonos",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.textColorPrimary
                            )
                            val modeDesc = when {
                                !mirrorToBothEars -> "Modo clásico: baja el volumen del audífono contrario"
                                balance < -0.025f -> "Lado Izquierdo (${leftPct}% I / ${rightPct}% D) en ambos audífonos"
                                balance > 0.025f -> "Lado Derecho (${leftPct}% I / ${rightPct}% D) en ambos audífonos"
                                else -> "Gira el balance a Izq o Der para oír solo ese lado en ambos oídos"
                            }
                            Text(
                                text = modeDesc,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = if (mirrorToBothEars) theme.primaryColor else theme.textColorSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = mirrorToBothEars,
                            onCheckedChange = onMirrorToBothEarsChanged,
                            colors = theme.getSwitchColors()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val leftEarLabel = when {
                            mirrorToBothEars && balance <= -0.97f -> "Izq: Canal Izq (100%)"
                            mirrorToBothEars && balance >= 0.97f -> "Izq: Canal Der (100%)"
                            mirrorToBothEars -> "Izq: Activo (100%)"
                            else -> "Audífono Izq: $leftPct%"
                        }
                        val rightEarLabel = when {
                            mirrorToBothEars && balance <= -0.97f -> "Der: Canal Izq (100%)"
                            mirrorToBothEars && balance >= 0.97f -> "Der: Canal Der (100%)"
                            mirrorToBothEars -> "Der: Activo (100%)"
                            else -> "Audífono Der: $rightPct%"
                        }
                        EarbudStatusPill(
                            text = leftEarLabel,
                            isActive = mirrorToBothEars || leftPct > 15,
                            theme = theme,
                            fontFamily = customization.fontFamily,
                            modifier = Modifier.weight(1f)
                        )
                        EarbudStatusPill(
                            text = rightEarLabel,
                            isActive = mirrorToBothEars || rightPct > 15,
                            theme = theme,
                            fontFamily = customization.fontFamily,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Estéreo/Mono, balance y este modo se incluyen completos al guardar o compartir perfiles .rioeq.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorSecondary.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileMiniActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    theme: PlayerThemeOption,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(9.dp),
        color = theme.cardContainerColor,
        border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.16f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                ),
                color = theme.textColorPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: EqualizerPreset,
    theme: PlayerThemeOption,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onEditKnobs: () -> Unit
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    var nameInput by remember(profile) { mutableStateOf(profile.name) }
    val trimmed = nameInput.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Editar perfil",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "El perfil ya se cargó en la consola. Puedes renombrarlo aquí o volver a ajustar sus perillas y luego tocar Actualizar.",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 36) nameInput = it },
                    label = {
                        Text(
                            "Nombre del perfil",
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
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onEditKnobs,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "Ajustar perillas",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor
                    )
                }

                Button(
                    enabled = trimmed.isNotEmpty() && !trimmed.equals(profile.name, ignoreCase = false),
                    onClick = { onRename(trimmed) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.primaryColor,
                        contentColor = onPrimaryColor
                    )
                ) {
                    Text(
                        text = "Renombrar",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        )
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", fontFamily = customization.fontFamily, color = theme.textColorSecondary)
            }
        }
    )
}

@Composable
private fun SaveEqualizerProfileDialog(
    theme: PlayerThemeOption,
    bandLevels: List<Short>,
    bassBoostLevel: Short,
    isMono: Boolean,
    channelBalance: Float,
    mirrorBothEars: Boolean,
    initialName: String,
    isUpdatingExisting: Boolean,
    alreadyExistsCheck: (String) -> Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, shareAfterSave: Boolean) -> Unit
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    var nameInput by remember { mutableStateOf(initialName) }
    val trimmed = nameInput.trim()
    val willOverwrite = trimmed.isNotEmpty() && alreadyExistsCheck(trimmed)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.cardContainerColor,
        shape = customization.cardShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdd,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isUpdatingExisting) "Guardar cambios" else "Guardar perfil EQ",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 36) nameInput = it },
                    label = {
                        Text(
                            "Nombre del perfil",
                            fontFamily = customization.fontFamily,
                            color = theme.textColorSecondary
                        )
                    },
                    placeholder = {
                        Text(
                            "ej. Bajos Coche, Estudio, Fiesta",
                            fontFamily = customization.fontFamily,
                            color = theme.textColorSecondary.copy(alpha = 0.55f)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TextStyle(
                        color = theme.textColorPrimary,
                        fontFamily = customization.fontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.primaryColor,
                        unfocusedBorderColor = theme.textColorSecondary.copy(alpha = 0.4f),
                        cursorColor = theme.primaryColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (willOverwrite) {
                    Text(
                        text = "Ya existe un perfil con este nombre; se actualizará con tu configuración actual.",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor
                    )
                }

                EqualizerCurvePreviewBox(
                    bandLevels = bandLevels,
                    bassBoostLevel = bassBoostLevel,
                    isMono = isMono,
                    channelBalance = channelBalance,
                    mirrorBothEars = mirrorBothEars,
                    theme = theme
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = trimmed.isNotEmpty(),
                    onClick = { onSave(trimmed, true) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Compartir",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor
                    )
                }

                Button(
                    enabled = trimmed.isNotEmpty(),
                    onClick = { onSave(trimmed, false) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.primaryColor,
                        contentColor = onPrimaryColor
                    )
                ) {
                    Text(
                        text = "Guardar",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        )
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancelar",
                    fontFamily = customization.fontFamily,
                    color = theme.textColorSecondary
                )
            }
        }
    )
}

@Composable
fun ImportEqualizerProfileDialog(
    profile: EqualizerPreset,
    theme: PlayerThemeOption,
    alreadyExistsCheck: (String) -> Boolean,
    onDismiss: () -> Unit,
    onConfirmImport: (finalName: String) -> Unit
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    var nameInput by remember(profile) { mutableStateOf(profile.name) }
    val trimmed = nameInput.trim()
    val willOverwrite = trimmed.isNotEmpty() && alreadyExistsCheck(trimmed)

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
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "¿Importar perfil EQ?",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = profile.author?.let { "Compartido por $it • .rioeq" } ?: "Archivo exclusivo Rio Player (.rioeq)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.primaryColor
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Se guardará en tus perfiles y se aplicará la configuración completa al audio.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 36) nameInput = it },
                    label = {
                        Text(
                            "Guardar como",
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

                if (willOverwrite) {
                    Text(
                        text = "Ya tienes un perfil con este nombre (se actualizará si lo dejas igual).",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor
                    )
                }

                EqualizerCurvePreviewBox(
                    bandLevels = profile.bandLevels,
                    bassBoostLevel = profile.bassBoostLevel ?: 0,
                    isMono = profile.isMono ?: false,
                    channelBalance = profile.channelBalance ?: 0f,
                    mirrorBothEars = profile.mirrorBalanceToBothEars ?: false,
                    theme = theme
                )
            }
        },
        confirmButton = {
            Button(
                enabled = trimmed.isNotEmpty(),
                onClick = { onConfirmImport(trimmed) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.primaryColor,
                    contentColor = onPrimaryColor
                )
            ) {
                Text(
                    text = "Importar y aplicar",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancelar",
                    fontFamily = customization.fontFamily,
                    color = theme.textColorSecondary
                )
            }
        }
    )
}

@Composable
private fun EqualizerCurvePreviewBox(
    bandLevels: List<Short>,
    bassBoostLevel: Short,
    isMono: Boolean,
    channelBalance: Float,
    mirrorBothEars: Boolean,
    theme: PlayerThemeOption
) {
    val customization = theme.getCustomization()
    val labels = listOf("60", "230", "910", "3.6k", "14k")
    val bassPct = (bassBoostLevel.toInt() / 10).coerceIn(0, 100)
    val routingLabel = buildRoutingTag(isMono, channelBalance, mirrorBothEars)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = theme.surfaceColor.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                labels.forEachIndexed { idx, freq ->
                    val raw = bandLevels.getOrElse(idx) { 0 }.coerceIn(-1500, 1500)
                    val db = raw / 100
                    val normalized = ((raw + 1500f) / 3000f).coerceIn(0.08f, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (db > 0) "+$db" else "$db",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.primaryColor
                        )
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(theme.textColorSecondary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((42f * normalized).dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(theme.primaryColor)
                            )
                        }
                        Text(
                            text = freq,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorSecondary
                        )
                    }
                }
            }

            HorizontalDivider(color = theme.textColorSecondary.copy(alpha = 0.15f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bass Boost",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary
                )
                Text(
                    text = "$bassPct%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.primaryColor
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Salida y Balance",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary
                )
                Text(
                    text = routingLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EarbudStatusPill(
    text: String,
    isActive: Boolean,
    theme: PlayerThemeOption,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (isActive) theme.primaryColor.copy(alpha = 0.16f) else theme.surfaceColor.copy(alpha = 0.5f),
        border = BorderStroke(
            1.dp,
            if (isActive) theme.primaryColor.copy(alpha = 0.55f) else theme.textColorSecondary.copy(alpha = 0.16f)
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                fontFamily = fontFamily
            ),
            color = if (isActive) theme.textColorPrimary else theme.textColorSecondary.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        )
    }
}

private fun buildProfileRoutingTag(profile: EqualizerPreset): String {
    return buildRoutingTag(
        isMono = profile.isMono ?: false,
        balance = profile.channelBalance ?: 0f,
        mirrorBothEars = profile.mirrorBalanceToBothEars ?: false
    )
}

private fun buildRoutingTag(isMono: Boolean, balance: Float, mirrorBothEars: Boolean): String {
    val mode = if (isMono) "Mono" else "Estéreo"
    if (abs(balance) < 0.025f) return mode
    val leftPct = if (balance > 0f) ((1f - balance) * 100f).roundToInt().coerceIn(0, 100) else 100
    val rightPct = if (balance < 0f) ((1f + balance) * 100f).roundToInt().coerceIn(0, 100) else 100
    return if (mirrorBothEars) {
        val side = if (balance < 0f) "Izq" else "Der"
        "$mode • $side → Ambos"
    } else {
        "$mode • I:$leftPct% D:$rightPct%"
    }
}

private fun stripEmojis(text: String): String {
    return text
        .replace("🔊", "")
        .replace("🎤", "")
        .replace("🎸", "")
        .replace("🎷", "")
        .replace("💃", "")
        .replace("⚡", "")
        .replace("🎻", "")
        .replace("🎛️", "")
        .trim()
}
