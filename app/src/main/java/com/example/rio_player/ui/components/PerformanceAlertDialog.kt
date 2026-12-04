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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.rio_player.data.PerformanceAlertEvent
import com.example.rio_player.data.PerformanceAlertReason
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.theme.getCustomization

/**
 * Lightweight, animation-free alert dialog shown immediately when Rio Player
 * detects UI lag/stuttering or excessive resource usage.
 *
 * By design this dialog renders NO continuous animations so it adds zero overhead
 * while animations are emergency-paused and music keeps playing.
 */
@Composable
fun PerformanceAlertDialog(
    alert: PerformanceAlertEvent,
    currentTheme: PlayerThemeOption,
    onConfirmOptimize: (dontRemindAgain: Boolean) -> Unit,
    onKeepAnimations: (dontRemindAgain: Boolean) -> Unit,
    onOpenOptimizationSettings: () -> Unit,
    onReportProblemClick: (() -> Unit)? = null
) {
    val customization = currentTheme.getCustomization()
    val isMonochrome = currentTheme == PlayerThemeOption.MICHX_MONOCHROME
    val accentColor = if (isMonochrome) Color.White else Color(0xFFFFB74D)
    val onPrimaryColor = remember(currentTheme, isMonochrome) {
        if (isMonochrome || currentTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    val borderColor = remember(currentTheme, accentColor) {
        accentColor.copy(alpha = 0.42f)
    }
    var dontRemindAgain by remember(alert.timestampMs) { mutableStateOf(false) }

    val headlineText = when (alert.reason) {
        PerformanceAlertReason.UI_STUTTER -> tr(
            "Se detectó que la app se trabó",
            "App stutter detected"
        )
        PerformanceAlertReason.LOW_FPS -> tr(
            "Caída de rendimiento detectada",
            "Performance drop detected"
        )
        PerformanceAlertReason.HIGH_MEMORY -> tr(
            "Alto consumo de memoria",
            "High memory consumption"
        )
        PerformanceAlertReason.HIGH_CPU -> tr(
            "Alto consumo de recursos",
            "High resource consumption"
        )
        PerformanceAlertReason.HIGH_THERMAL -> tr(
            "Temperatura elevada detectada",
            "High device temperature detected"
        )
    }

    val metricDetail = tr(alert.metricDetailEs, alert.metricDetailEn)

    Dialog(
        onDismissRequest = { onKeepAnimations(dontRemindAgain) },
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
            border = BorderStroke(1.2.dp, borderColor),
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
                // Header with warning icon + title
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
                            .border(1.dp, accentColor.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("AVISO DE OPTIMIZACIÓN", "OPTIMIZATION ALERT"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp,
                                fontFamily = customization.fontFamily
                            ),
                            color = accentColor
                        )
                        Text(
                            text = headlineText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                    }
                }

                // Live status pill confirming animations are paused & music is still playing
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = currentTheme.surfaceColor.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = currentTheme.primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(
                                    "Animaciones pausadas al instante • Música activa",
                                    "Animations paused immediately • Music still playing"
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                            Text(
                                text = metricDetail,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorSecondary
                            )
                        }
                    }
                }

                // Explanation + reassurance about re-enabling in Optimization Settings
                Text(
                    text = tr(
                        "¿Quieres desactivar las animaciones (fondos animados, visualizador en vivo, vinilo giratorio, GIFs y nieve) para que la app funcione más fluida y consuma menos recursos?",
                        "Would you like to disable animations (animated backgrounds, live visualizer, spinning vinyl, GIFs, and snowfall) so the app runs smoother and uses fewer resources?"
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = customization.fontFamily,
                        lineHeight = 20.sp
                    ),
                    color = currentTheme.textColorPrimary
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = currentTheme.primaryColor.copy(alpha = 0.10f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = currentTheme.primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr(
                                "Puedes reactivar las animaciones cuando quieras en Ajustes > Optimización.",
                                "You can re-enable animations anytime in Settings > Optimization."
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = customization.fontFamily,
                                fontWeight = FontWeight.Medium
                            ),
                            color = currentTheme.textColorSecondary
                        )
                    }
                }

                // "Don't remind me again" checkable option
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { dontRemindAgain = !dontRemindAgain },
                    shape = RoundedCornerShape(12.dp),
                    color = if (dontRemindAgain) {
                        accentColor.copy(alpha = 0.14f)
                    } else {
                        currentTheme.surfaceColor.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (dontRemindAgain) accentColor.copy(alpha = 0.52f)
                        else currentTheme.textColorSecondary.copy(alpha = 0.22f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = dontRemindAgain,
                            onCheckedChange = { dontRemindAgain = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = currentTheme.primaryColor,
                                uncheckedColor = currentTheme.textColorSecondary,
                                checkmarkColor = onPrimaryColor
                            )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(
                                    "No recordármelo de nuevo",
                                    "Don't remind me again"
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                            Text(
                                text = tr(
                                    "Desactiva estos avisos automáticos (puedes reactivarlos en Ajustes)",
                                    "Turns off these automatic alerts (you can re-enable them in Settings)"
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorSecondary
                            )
                        }
                    }
                }

                HorizontalDivider(color = currentTheme.textColorSecondary.copy(alpha = 0.14f))

                // Actions
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onConfirmOptimize(dontRemindAgain) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = currentTheme.primaryColor,
                            contentColor = onPrimaryColor
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Desactivar animaciones y optimizar", "Disable animations & optimize"),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onKeepAnimations(dontRemindAgain) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, currentTheme.textColorSecondary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = tr("Mantener activas", "Keep active"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.textColorPrimary
                            )
                        }

                        TextButton(
                            onClick = onOpenOptimizationSettings,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = currentTheme.primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = tr("Ajustes", "Settings"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = currentTheme.primaryColor
                            )
                        }
                    }

                    if (onReportProblemClick != null) {
                        TextButton(
                            onClick = onReportProblemClick,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BugReport,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Reportar este fallo por Telegram", "Report this issue on Telegram"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = accentColor
                            )
                        }
                    }
                }
            }
        }
    }
}
