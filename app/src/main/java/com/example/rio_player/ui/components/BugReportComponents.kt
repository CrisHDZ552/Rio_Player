package com.example.rio_player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.rio_player.data.BugReportConfig
import com.example.rio_player.data.BugReportManager
import com.example.rio_player.data.DetectedProblem
import com.example.rio_player.data.ProblemCategory
import com.example.rio_player.data.ResolvedLanguage
import com.example.rio_player.data.TelegramLaunchResult
import com.example.rio_player.ui.i18n.LocalAppLanguage
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.getCustomization
import com.example.rio_player.ui.theme.getSwitchColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TelegramAccentBlue = Color(0xFF2AABEE)

/**
 * Interactive dialog allowing the user to report bugs directly to the developer's Telegram
 * with automatic technical diagnostics and detected-problem logs attached.
 */
@Composable
fun BugReportDialog(
    currentTheme: PlayerThemeOption,
    initialProblem: DetectedProblem? = null,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    val isEnglish = currentLanguage == ResolvedLanguage.ENGLISH
    val customization = currentTheme.getCustomization()
    val switchColors = currentTheme.getSwitchColors()
    val isMonochrome = currentTheme == PlayerThemeOption.MICHX_MONOCHROME

    val telegramTarget = remember { BugReportManager.resolveTelegramTarget() }
    val recentProblems by BugReportManager.recentProblems.collectAsState()

    val effectiveDetectedProblem = remember(initialProblem, recentProblems) {
        initialProblem ?: recentProblems.firstOrNull()
    }
    var attachDetectedProblem by remember(effectiveDetectedProblem) {
        mutableStateOf(initialProblem != null)
    }
    var selectedCategory by remember(initialProblem) {
        mutableStateOf(initialProblem?.category ?: ProblemCategory.PLAYBACK_ERROR)
    }
    var userDescription by remember { mutableStateOf("") }
    var includeTechnicalDetails by remember { mutableStateOf(true) }
    var showTechnicalPreview by remember { mutableStateOf(false) }

    val telegramColor = if (isMonochrome) Color.White else TelegramAccentBlue
    val telegramContentColor = if (telegramColor.luminance() > 0.45f) Color.Black else Color.White
    val warningAccent = if (isMonochrome) Color.White else Color(0xFFFFB74D)
    val dividerColor = currentTheme.textColorSecondary.copy(alpha = 0.16f)

    val envSnapshot = remember(currentTheme, currentLanguage) {
        BugReportManager.collectEnvironmentSnapshot(
            context = context,
            activeThemeName = currentTheme.name,
            activeLanguage = currentLanguage.name
        )
    }

    val attachedProblemForReport = if (attachDetectedProblem) effectiveDetectedProblem else null

    val generatedReport = remember(
        selectedCategory,
        userDescription,
        attachedProblemForReport,
        includeTechnicalDetails,
        envSnapshot,
        recentProblems,
        isEnglish
    ) {
        BugReportManager.formatDiagnosticReport(
            category = selectedCategory,
            userDescription = userDescription,
            detectedProblem = attachedProblemForReport,
            includeTechnicalDetails = includeTechnicalDetails,
            environment = envSnapshot,
            recentProblemsFallback = recentProblems,
            isEnglish = isEnglish
        )
    }

    val categoriesToPick = remember {
        listOf(
            ProblemCategory.PLAYBACK_ERROR,
            ProblemCategory.APP_CRASH,
            ProblemCategory.PERFORMANCE,
            ProblemCategory.DOWNLOAD_ERROR,
            ProblemCategory.FILE_OR_IMPORT,
            ProblemCategory.UPDATE_ERROR,
            ProblemCategory.USER_MANUAL
        )
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = currentTheme.cardContainerColor,
            border = BorderStroke(1.2.dp, currentTheme.primaryColor.copy(alpha = 0.38f)),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                currentTheme.primaryColor.copy(alpha = 0.12f),
                                Color.Transparent,
                                Color.Transparent
                            )
                        )
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(currentTheme.primaryColor.copy(alpha = 0.18f))
                            .border(1.dp, currentTheme.primaryColor.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = null,
                            tint = currentTheme.primaryColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Reportar un fallo", "Report a bug"),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                        Text(
                            text = tr(
                                "Envía el reporte directo por Telegram",
                                "Send the report directly via Telegram"
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = tr("Cerrar", "Close"),
                            tint = currentTheme.textColorSecondary
                        )
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Developer Telegram Contact Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = telegramColor.copy(alpha = if (isMonochrome) 0.12f else 0.14f),
                        border = BorderStroke(1.dp, telegramColor.copy(alpha = 0.48f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(telegramColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Telegram",
                                        tint = telegramContentColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr(
                                            "Telegram de soporte (${BugReportConfig.DEVELOPER_DISPLAY_NAME})",
                                            "Support Telegram (${BugReportConfig.DEVELOPER_DISPLAY_NAME})"
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = telegramColor
                                    )
                                    Text(
                                        text = telegramTarget.displayHandle,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    onClick = {
                                        val copied = BugReportManager.copyTextToClipboard(
                                            context = context,
                                            label = "Telegram",
                                            text = telegramTarget.displayHandle
                                        )
                                        if (copied) {
                                            onShowToast(
                                                tr(
                                                    currentLanguage,
                                                    "Telegram copiado: ${telegramTarget.displayHandle}",
                                                    "Telegram copied: ${telegramTarget.displayHandle}"
                                                )
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = currentTheme.surfaceColor.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, telegramColor.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = tr("Copiar Telegram", "Copy Telegram"),
                                            tint = telegramColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = tr("Copiar", "Copy"),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.textColorPrimary
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (telegramTarget.isConfigured) {
                                    tr(
                                        "Al tocar \"Abrir Telegram\", el reporte se copia automáticamente y se abre el chat listo para enviar.",
                                        "Tapping \"Open Telegram\" copies the report automatically and opens the chat ready to send."
                                    )
                                } else {
                                    tr(
                                        "Aún falta configurar tu usuario de Telegram en BugReportManager.kt (DEVELOPER_TELEGRAM). Puedes copiar o compartir el reporte igualmente.",
                                        "Telegram handle is not configured yet in BugReportManager.kt (DEVELOPER_TELEGRAM). You can still copy or share the report."
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = customization.fontFamily,
                                    lineHeight = 16.sp
                                ),
                                color = currentTheme.textColorSecondary
                            )
                        }
                    }

                    // 2. Detected Problem Banner (if a problem was detected or exists in recent history)
                    if (effectiveDetectedProblem != null) {
                        val problemTitle = tr(effectiveDetectedProblem.titleEs, effectiveDetectedProblem.titleEn)
                        val problemSummary = tr(effectiveDetectedProblem.summaryEs, effectiveDetectedProblem.summaryEn)
                        val problemTime = timeFormat.format(Date(effectiveDetectedProblem.timestampMs))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = warningAccent.copy(alpha = if (attachDetectedProblem) 0.14f else 0.06f),
                            border = BorderStroke(
                                1.dp,
                                warningAccent.copy(alpha = if (attachDetectedProblem) 0.52f else 0.25f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = warningAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tr("Fallo detectado ($problemTime)", "Detected issue ($problemTime)"),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = warningAccent
                                        )
                                        Text(
                                            text = problemTitle,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = customization.fontFamily
                                            ),
                                            color = currentTheme.textColorPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Switch(
                                        checked = attachDetectedProblem,
                                        onCheckedChange = { checked ->
                                            attachDetectedProblem = checked
                                            if (checked) {
                                                selectedCategory = effectiveDetectedProblem.category
                                            }
                                        },
                                        colors = switchColors
                                    )
                                }
                                Text(
                                    text = problemSummary,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.textColorSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 3. Category Chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tr("Tipo de fallo", "Issue type"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categoriesToPick) { cat ->
                                val isSelected = selectedCategory == cat
                                val chipContentColor = if (isSelected) {
                                    if (currentTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
                                } else {
                                    currentTheme.textColorPrimary
                                }
                                Surface(
                                    onClick = { selectedCategory = cat },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) currentTheme.primaryColor else currentTheme.surfaceColor.copy(alpha = 0.7f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) currentTheme.primaryColor else dividerColor
                                    )
                                ) {
                                    Text(
                                        text = tr(cat.labelEs, cat.labelEn),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = chipContentColor,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 4. Optional User Description
                    OutlinedTextField(
                        value = userDescription,
                        onValueChange = { userDescription = it },
                        label = {
                            Text(
                                text = tr(
                                    "¿Qué ocurrió? (opcional)",
                                    "What happened? (optional)"
                                ),
                                fontFamily = customization.fontFamily,
                                color = currentTheme.textColorSecondary
                            )
                        },
                        placeholder = {
                            Text(
                                text = tr(
                                    "Ej.: Al cambiar de canción o abrir el ecualizador la app falló...",
                                    "E.g. Switching tracks or opening the equalizer caused an error..."
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorSecondary.copy(alpha = 0.65f)
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        textStyle = TextStyle(
                            color = currentTheme.textColorPrimary,
                            fontFamily = customization.fontFamily
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = currentTheme.primaryColor,
                            unfocusedBorderColor = currentTheme.textColorSecondary.copy(alpha = 0.35f),
                            cursorColor = currentTheme.primaryColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 5. Technical Diagnostics Switch + Expandable Preview
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = currentTheme.surfaceColor.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, dividerColor)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { includeTechnicalDetails = !includeTechnicalDetails }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Adjuntar diagnóstico técnico", "Attach technical diagnostics"),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorPrimary
                                    )
                                    Text(
                                        text = tr(
                                            "Versión, Android, modelo, tema y registro de errores",
                                            "Version, Android, model, theme & error log"
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = customization.fontFamily
                                        ),
                                        color = currentTheme.textColorSecondary
                                    )
                                }
                                Switch(
                                    checked = includeTechnicalDetails,
                                    onCheckedChange = { includeTechnicalDetails = it },
                                    colors = switchColors
                                )
                            }

                            HorizontalDivider(color = dividerColor)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showTechnicalPreview = !showTechnicalPreview }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (showTechnicalPreview) {
                                        tr("Ocultar vista previa del reporte", "Hide report preview")
                                    } else {
                                        tr("Ver vista previa del reporte", "Preview report text")
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = currentTheme.primaryColor
                                )
                                Icon(
                                    imageVector = if (showTechnicalPreview) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = currentTheme.primaryColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (showTechnicalPreview) {
                                HorizontalDivider(color = dividerColor)
                                Text(
                                    text = generatedReport,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    ),
                                    color = currentTheme.textColorSecondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = dividerColor)

                // Footer Action Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (initialProblem?.isFromPreviousCrash == true) {
                                BugReportManager.consumePendingCrash(context)
                            }
                            when (val result = BugReportManager.openTelegramWithReport(context, generatedReport)) {
                                is TelegramLaunchResult.Opened -> {
                                    onShowToast(
                                        if (result.copiedToClipboard) {
                                            tr(
                                                currentLanguage,
                                                "Abriendo Telegram • Reporte copiado por si necesitas pegarlo",
                                                "Opening Telegram • Report copied in case you need to paste it"
                                            )
                                        } else {
                                            tr(currentLanguage, "Abriendo Telegram...", "Opening Telegram...")
                                        }
                                    )
                                    onDismiss()
                                }
                                is TelegramLaunchResult.NotConfigured -> {
                                    onShowToast(
                                        tr(
                                            currentLanguage,
                                            "Configura tu usuario en BugReportManager.kt (reporte copiado al portapapeles)",
                                            "Set your handle in BugReportManager.kt (report copied to clipboard)"
                                        )
                                    )
                                }
                                is TelegramLaunchResult.Failed -> {
                                    onShowToast(
                                        tr(
                                            currentLanguage,
                                            "No se pudo abrir Telegram. El reporte se copió al portapapeles.",
                                            "Could not open Telegram. Report copied to clipboard."
                                        )
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = telegramColor,
                            contentColor = telegramContentColor
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Abrir Telegram y reportar", "Open Telegram & report"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val copied = BugReportManager.copyTextToClipboard(
                                    context = context,
                                    label = "Rio Player Bug Report",
                                    text = generatedReport
                                )
                                if (copied) {
                                    onShowToast(
                                        tr(currentLanguage, "Reporte copiado al portapapeles", "Report copied to clipboard")
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, currentTheme.textColorSecondary.copy(alpha = 0.35f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = currentTheme.textColorPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Copiar", "Copy"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val shared = BugReportManager.shareDiagnosticReportFile(context, generatedReport)
                                if (!shared) {
                                    onShowToast(
                                        tr(currentLanguage, "No se pudo compartir el archivo .txt", "Could not share the .txt file")
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.48f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Enviar .txt", "Share .txt"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lightweight, animation-free alert dialog shown automatically whenever Rio Player detects
 * a crash from the previous session or a critical/repeated runtime problem, offering one-tap
 * access to the Bug Report option to contact the developer on Telegram.
 */
@Composable
fun DetectedProblemPromptDialog(
    problem: DetectedProblem,
    currentTheme: PlayerThemeOption,
    onOpenBugReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val customization = currentTheme.getCustomization()
    val isMonochrome = currentTheme == PlayerThemeOption.MICHX_MONOCHROME
    val accentColor = if (isMonochrome) {
        Color.White
    } else if (problem.isFromPreviousCrash) {
        Color(0xFFFF6E6E)
    } else {
        Color(0xFFFFB74D)
    }
    val telegramColor = if (isMonochrome) Color.White else TelegramAccentBlue
    val telegramContentColor = if (telegramColor.luminance() > 0.45f) Color.Black else Color.White
    val telegramTarget = remember { BugReportManager.resolveTelegramTarget() }
    val detectedDateTime = remember(problem.timestampMs) {
        SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(problem.timestampMs))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = currentTheme.cardContainerColor,
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.48f)),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.18f))
                            .border(1.dp, accentColor.copy(alpha = 0.52f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (problem.isFromPreviousCrash) {
                                tr("CIERRE INESPERADO DETECTADO", "CRASH DETECTED")
                            } else {
                                tr("PROBLEMA DETECTADO", "PROBLEM DETECTED")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp,
                                fontFamily = customization.fontFamily
                            ),
                            color = accentColor
                        )
                        Text(
                            text = tr(problem.titleEs, problem.titleEn),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                    }
                }

                // Problem Summary Box
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = currentTheme.surfaceColor.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(problem.category.labelEs, problem.category.labelEn),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor
                            )
                            Text(
                                text = detectedDateTime,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorSecondary
                            )
                        }
                        Text(
                            text = tr(problem.summaryEs, problem.summaryEn),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = customization.fontFamily,
                                lineHeight = 18.sp
                            ),
                            color = currentTheme.textColorPrimary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = if (problem.isFromPreviousCrash) {
                        tr(
                            "Rio Player se cerró inesperadamente la última vez. ¿Quieres enviarle el reporte del crasheo al desarrollador (${BugReportConfig.DEVELOPER_DISPLAY_NAME}) por Telegram (${telegramTarget.displayHandle}) para corregirlo?",
                            "Rio Player closed unexpectedly last time. Would you like to send the crash report to the developer (${BugReportConfig.DEVELOPER_DISPLAY_NAME}) via Telegram (${telegramTarget.displayHandle}) so it can be fixed?"
                        )
                    } else {
                        tr(
                            "¿Quieres abrir la opción de reportar fallos para enviarle los detalles al desarrollador por Telegram (${telegramTarget.displayHandle}) y ayudar a solucionarlo?",
                            "Would you like to open the bug report option to send the technical details to the developer via Telegram (${telegramTarget.displayHandle})?"
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = customization.fontFamily,
                        lineHeight = 20.sp
                    ),
                    color = currentTheme.textColorSecondary
                )

                HorizontalDivider(color = currentTheme.textColorSecondary.copy(alpha = 0.14f))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenBugReport,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = telegramColor,
                            contentColor = telegramContentColor
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (problem.isFromPreviousCrash) {
                                tr("Enviar reporte al desarrollador", "Send crash report to developer")
                            } else {
                                tr("Reportar fallo por Telegram", "Report bug on Telegram")
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            textAlign = TextAlign.Center
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (problem.isFromPreviousCrash) {
                                tr("No enviar", "Don't send")
                            } else {
                                tr("Ahora no", "Not now")
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorSecondary
                        )
                    }
                }
            }
        }
    }
}
