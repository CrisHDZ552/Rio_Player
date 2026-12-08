package com.example.rio_player.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SignalCellularOff
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.data.ActiveNetworkTransport
import com.example.rio_player.data.HeaderDisplayMode
import com.example.rio_player.data.HeaderLeftDisplayMode
import com.example.rio_player.data.HeaderNetworkBadgeState
import com.example.rio_player.data.HeaderWeatherManager
import com.example.rio_player.data.HeaderWeatherSettings
import com.example.rio_player.data.NetworkUsageManager
import com.example.rio_player.data.NetworkUsageSettings
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.ResolvedLanguage
import com.example.rio_player.data.WeatherLoadState
import com.example.rio_player.data.WeatherNetworkAvailability
import com.example.rio_player.data.formatTemperature
import com.example.rio_player.data.resolveHeaderNetworkBadgeState
import com.example.rio_player.player.AudioPlayerManager
import com.example.rio_player.ui.i18n.LocalAppLanguage
import com.example.rio_player.ui.i18n.tr
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.performance.LocalPerformanceOptimization
import com.example.rio_player.ui.performance.LocalScreenAnimationsActive
import com.example.rio_player.ui.theme.Rio_PlayerTheme
import com.example.rio_player.ui.theme.getCustomization
import com.example.rio_player.ui.theme.getSwitchColors
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

data class AudioOutputDevice(
    val id: String,
    val name: String,
    val typeDescription: String,
    val icon: ImageVector,
    val deviceInfo: AudioDeviceInfo? = null,
    val deviceId: Int? = null,
    val sortPriority: Int = 5
)

val sampleAudioDevices = listOf(
    AudioOutputDevice(
        id = "dev_phone",
        name = "Altavoz del teléfono",
        typeDescription = "Altavoz integrado",
        icon = Icons.Default.PhoneAndroid,
        deviceInfo = null,
        deviceId = null,
        sortPriority = 5
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeaderStatusStrip(
    modifier: Modifier = Modifier,
    theme: PlayerThemeOption = PlayerThemeOption.NEON_PURPLE,
    isChristmasActive: Boolean = false
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val customization = theme.getCustomization()
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    val playerManager = remember(isPreview) {
        if (!isPreview) AudioPlayerManager.getInstance(context) else null
    }
    val preferredDeviceIdState = playerManager?.preferredAudioDeviceId?.collectAsState()
    val preferredDeviceId = preferredDeviceIdState?.value

    var realBatteryLevel by remember { mutableIntStateOf(100) }
    var isBatteryCharging by remember { mutableStateOf(false) }

    var connectedDevices by remember {
        mutableStateOf(if (isPreview) sampleAudioDevices else emptyList())
    }
    var showDevicePickerSheet by remember { mutableStateOf(false) }
    var showNetworkStatusSheet by remember { mutableStateOf(false) }
    var showWeatherDetailSheet by remember { mutableStateOf(false) }

    val weatherSettings by if (!isPreview) {
        HeaderWeatherManager.settings.collectAsState()
    } else {
        remember { mutableStateOf(HeaderWeatherSettings()) }
    }
    val achievementsState by if (!isPreview) {
        com.example.rio_player.data.RioAchievementsManager.state.collectAsState()
    } else {
        remember { mutableStateOf(com.example.rio_player.data.RioAchievementsState()) }
    }
    val isHeaderWeatherUnlocked = remember(achievementsState.claimedBonusXp, isPreview) {
        if (isPreview) true
        else com.example.rio_player.data.RioAchievementsManager.computeRpgProgress(achievementsState.claimedBonusXp).isHeaderWeatherUnlocked
    }
    val isHeaderNetworkStatusUnlocked = remember(achievementsState.claimedBonusXp, isPreview) {
        if (isPreview) true
        else com.example.rio_player.data.RioAchievementsManager.computeRpgProgress(achievementsState.claimedBonusXp).isHeaderNetworkStatusUnlocked
    }
    val isWeatherModeEffective = isHeaderWeatherUnlocked && weatherSettings.displayMode == HeaderDisplayMode.WEATHER
    val weatherState by if (!isPreview) {
        HeaderWeatherManager.weatherState.collectAsState()
    } else {
        remember { mutableStateOf<WeatherLoadState>(WeatherLoadState.Idle) }
    }
    val weatherNetworkAvailability by if (!isPreview) {
        HeaderWeatherManager.networkAvailability.collectAsState()
    } else {
        remember { mutableStateOf<WeatherNetworkAvailability>(WeatherNetworkAvailability.DeviceOffline) }
    }
    val networkUsageSettings by if (!isPreview) {
        NetworkUsageManager.settings.collectAsState()
    } else {
        remember { mutableStateOf(NetworkUsageSettings()) }
    }
    val activeNetworkTransport by if (!isPreview) {
        HeaderWeatherManager.activeTransport.collectAsState()
    } else {
        remember { mutableStateOf(ActiveNetworkTransport.WIFI) }
    }
    val networkBadgeState = remember(networkUsageSettings, activeNetworkTransport) {
        resolveHeaderNetworkBadgeState(networkUsageSettings, activeNetworkTransport)
    }
    val isEnglishUi = LocalAppLanguage.current == ResolvedLanguage.ENGLISH

    // Initialize weather manager & fetch initial connected audio devices off Main Thread
    LaunchedEffect(context, isPreview) {
        if (!isPreview) {
            HeaderWeatherManager.init(context)
            connectedDevices = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                fetchRealConnectedAudioDevices(context)
            }
        }
    }

    // Real-time listener for Audio Device connections (Bluetooth, Headphones, USB, Speakers)
    val deviceScope = androidx.compose.runtime.rememberCoroutineScope()
    DisposableEffect(context, isPreview) {
        if (isPreview) {
            onDispose {}
        } else {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val callback = object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                    deviceScope.launch {
                        connectedDevices = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            fetchRealConnectedAudioDevices(context)
                        }
                    }
                }

                override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                    val removedIds = removedDevices?.map { it.id }?.toSet() ?: emptySet()
                    if (removedIds.isNotEmpty()) {
                        playerManager?.clearPreferredAudioOutputIfDisconnected(removedIds)
                    }
                    deviceScope.launch {
                        connectedDevices = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            fetchRealConnectedAudioDevices(context)
                        }
                    }
                }
            }

            audioManager?.registerAudioDeviceCallback(callback, null)

            onDispose {
                audioManager?.unregisterAudioDeviceCallback(callback)
            }
        }
    }

    // Real-time listener for Battery status & charging changes (Power Connected / Disconnected)
    DisposableEffect(context, isPreview) {
        if (isPreview) {
            onDispose {}
        } else {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    when (intent?.action) {
                        Intent.ACTION_POWER_CONNECTED -> {
                            isBatteryCharging = true
                        }
                        Intent.ACTION_POWER_DISCONNECTED -> {
                            isBatteryCharging = false
                        }
                        else -> {
                            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

                            if (level >= 0 && scale > 0) {
                                realBatteryLevel = ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
                            }
                            isBatteryCharging = charging
                        }
                    }
                }
            }

            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            }
            context.registerReceiver(receiver, filter)

            onDispose {
                try {
                    context.unregisterReceiver(receiver)
                } catch (_: Exception) {}
            }
        }
    }

    // Determine currently active device for the top pill:
    // If user manually routed to a device, display that one; otherwise show the highest-priority connected device (BT/Wired/USB > Speaker)
    val activeDevice = remember(connectedDevices, preferredDeviceId) {
        if (preferredDeviceId != null) {
            connectedDevices.firstOrNull { it.deviceId == preferredDeviceId }
                ?: connectedDevices.firstOrNull()
                ?: sampleAudioDevices.first()
        } else {
            connectedDevices.firstOrNull() ?: sampleAudioDevices.first()
        }
    }

    val isKrisDev = (theme == PlayerThemeOption.DEV_KRIS)
    val isMichDev = (theme == PlayerThemeOption.DEV_MICH)
    val isTitoDev = (theme == PlayerThemeOption.DEV_TITO)
    val isJoelDev = (theme == PlayerThemeOption.DEV_JOEL)
    val isDevNeon = isKrisDev || isMichDev || isTitoDev || isJoelDev

    val stripBorder = remember(theme, customization) {
        if (isKrisDev) {
            BorderStroke(
                1.5.dp,
                Brush.horizontalGradient(
                    listOf(Color(0xFF0040D8), Color(0xFF00D4FF), Color(0xFF7CE8FF), Color(0xFF1A75FF))
                )
            )
        } else if (isMichDev) {
            BorderStroke(
                1.5.dp,
                Brush.horizontalGradient(
                    listOf(Color(0xFF4A00E0), Color(0xFFE040FB), Color(0xFFFF80FF), Color(0xFF7C4DFF))
                )
            )
        } else if (isTitoDev) {
            BorderStroke(
                1.5.dp,
                Brush.horizontalGradient(
                    listOf(Color(0xFFC25E8A), Color(0xFFFFA6C9), Color(0xFFFFD6E8), Color(0xFFF48FB1))
                )
            )
        } else if (isJoelDev) {
            BorderStroke(
                1.5.dp,
                Brush.horizontalGradient(
                    listOf(Color(0xFF7A0C26), Color(0xFFE5395B), Color(0xFFFF8FA3), Color(0xFFB8173D))
                )
            )
        } else {
            customization.borderColor?.let { BorderStroke(customization.borderWidth, it) }
                ?: BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.25f))
        }
    }
    val topHighlightBrush = remember(theme) {
        if (isKrisDev) {
            Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF1A75FF), Color(0xFF00F0FF), Color(0xFF1A75FF), Color.Transparent))
        } else if (isMichDev) {
            Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF7C4DFF), Color(0xFFFF5CFF), Color(0xFF7C4DFF), Color.Transparent))
        } else if (isTitoDev) {
            Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFF48FB1), Color(0xFFFFD6E8), Color(0xFFF48FB1), Color.Transparent))
        } else if (isJoelDev) {
            Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFB8173D), Color(0xFFFF8FA3), Color(0xFFB8173D), Color.Transparent))
        } else null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        color = theme.cardContainerColor,
        shape = customization.cardShape,
        border = stripBorder
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (topHighlightBrush != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(topHighlightBrush)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Real Connected Audio Device Selector OR Live Network Status / Quick Offline Toggle
                val isNetworkLeftMode = isHeaderNetworkStatusUnlocked &&
                    weatherSettings.leftDisplayMode == HeaderLeftDisplayMode.NETWORK_STATUS
                val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
                val leftChipTint = when {
                    !isNetworkLeftMode -> theme.primaryColor
                    networkBadgeState.isOnlineAndAllowed -> theme.primaryColor
                    isMonochrome -> Color.White.copy(alpha = 0.8f)
                    isDevNeon -> theme.primaryColor.copy(alpha = 0.85f)
                    else -> Color(0xFFFFB74D)
                }
                val leftChipBg = if (isNetworkLeftMode && !networkBadgeState.isOnlineAndAllowed && !isMonochrome && !isDevNeon) {
                    Color(0xFFFFB74D).copy(alpha = 0.16f)
                } else {
                    theme.primaryColor.copy(alpha = if (isDevNeon) 0.18f else 0.25f)
                }

                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .background(leftChipBg)
                        .clickable {
                            if (isNetworkLeftMode) {
                                if (!isPreview) {
                                    HeaderWeatherManager.recomputeNetworkAvailability(context)
                                }
                                showNetworkStatusSheet = true
                            } else {
                                if (!isPreview) {
                                    connectedDevices = fetchRealConnectedAudioDevices(context)
                                }
                                showDevicePickerSheet = true
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isDevNeon) {
                        DevHeaderPulsingLed(
                            ledColor = when {
                                isNetworkLeftMode && !networkBadgeState.isOnlineAndAllowed -> Color(0xFFFFB74D)
                                isKrisDev -> Color(0xFF00F0FF)
                                isTitoDev -> Color(0xFFFFD6E8)
                                isJoelDev -> Color(0xFFFF8FA3)
                                else -> Color(0xFFFF5CFF)
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Icon(
                        imageVector = if (isNetworkLeftMode) headerNetworkBadgeIcon(networkBadgeState) else activeDevice.icon,
                        contentDescription = if (isNetworkLeftMode) {
                            tr("Estado de red", "Network status")
                        } else {
                            tr("Dispositivo de Salida", "Output Device")
                        },
                        tint = leftChipTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isNetworkLeftMode) networkBadgeState.getCompactLabel(isEnglishUi) else activeDevice.name,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = leftChipTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isNetworkLeftMode) {
                            tr("Gestionar conexión", "Manage connection")
                        } else {
                            tr("Cambiar dispositivo", "Change device")
                        },
                        tint = leftChipTint,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Right: Real-Time Clock OR Live Weather + Real Battery Percentage
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.wrapContentWidth()
                ) {
                    val infoIconTint = when {
                        isKrisDev -> Color(0xFF00D4FF)
                        isMichDev -> Color(0xFFE040FB)
                        isTitoDev -> Color(0xFFFFA6C9)
                        isJoelDev -> Color(0xFFE5395B)
                        else -> theme.textColorSecondary
                    }
                    val infoTextColor = when {
                        isKrisDev -> Color(0xFFB8F6FF)
                        isMichDev -> Color(0xFFFFD6FF)
                        isTitoDev -> Color(0xFFFFE4F0)
                        isJoelDev -> Color(0xFFFFD6DE)
                        else -> theme.textColorSecondary
                    }

                    if (isWeatherModeEffective) {
                        HeaderWeatherStatusSlot(
                            theme = theme,
                            fontFamily = customization.fontFamily,
                            iconFallbackTint = infoIconTint,
                            textColor = infoTextColor,
                            weatherSettings = weatherSettings,
                            weatherState = weatherState,
                            networkAvailability = weatherNetworkAvailability,
                            isPreview = isPreview,
                            onClick = { showWeatherDetailSheet = true }
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = tr("Hora", "Time"),
                            tint = infoIconTint,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        HeaderLiveClockText(
                            fontFamily = customization.fontFamily,
                            color = infoTextColor
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    val batteryColor: Color = if (theme == PlayerThemeOption.MICHX_MONOCHROME) {
                        Color.White
                    } else if (isDevNeon) {
                        when {
                            isBatteryCharging -> when {
                                isKrisDev -> Color(0xFF00F0FF)
                                isTitoDev -> Color(0xFFFFD6E8)
                                isJoelDev -> Color(0xFFFF8FA3)
                                else -> Color(0xFFFF5CFF)
                            }
                            realBatteryLevel <= 20 -> Color(0xFFE53935)
                            realBatteryLevel <= 50 -> Color(0xFFFFB300)
                            else -> when {
                                isKrisDev -> Color(0xFF00D4FF)
                                isTitoDev -> Color(0xFFFFA6C9)
                                isJoelDev -> Color(0xFFE5395B)
                                else -> Color(0xFFE040FB)
                            }
                        }
                    } else {
                        when {
                            isBatteryCharging -> Color(0xFF4CAF50)
                            realBatteryLevel <= 20 -> Color(0xFFE53935)
                            realBatteryLevel <= 50 -> Color(0xFFFFB300)
                            else -> Color(0xFF4CAF50)
                        }
                    }

                    val batteryShellColor = if (theme == PlayerThemeOption.MICHX_MONOCHROME) {
                        Color.White.copy(alpha = 0.86f)
                    } else if (realBatteryLevel <= 20 && !isBatteryCharging) {
                        batteryColor.copy(alpha = 0.90f)
                    } else {
                        theme.textColorPrimary.copy(alpha = 0.72f)
                    }

                    DynamicBatteryIcon(
                        level = realBatteryLevel,
                        isCharging = isBatteryCharging,
                        fillColor = batteryColor,
                        shellColor = batteryShellColor,
                        modifier = Modifier.size(width = 11.dp, height = 16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$realBatteryLevel%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    // Modal Bottom Sheet for switching Real Connected Output Devices
    if (showDevicePickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDevicePickerSheet = false },
            sheetState = sheetState,
            containerColor = theme.cardContainerColor,
            contentColor = theme.textColorPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Salida de Audio",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary
                )
                Text(
                    text = "Toca un dispositivo para enviar la música de inmediato",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary,
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                )

                // Option 0: Automatic (System routing)
                val isAutoSelected = preferredDeviceId == null
                AudioOutputDeviceRow(
                    name = "Automático (Sistema)",
                    description = "Usa la salida activa del teléfono (${connectedDevices.firstOrNull()?.name ?: "Altavoz"})",
                    icon = Icons.Default.AutoAwesome,
                    isSelected = isAutoSelected,
                    theme = theme,
                    onPrimaryColor = onPrimaryColor,
                    onClick = {
                        playerManager?.setPreferredAudioOutputDevice(null)
                        showDevicePickerSheet = false
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Real Connected Output Devices
                connectedDevices.forEach { device ->
                    val isSelected = preferredDeviceId != null && preferredDeviceId == device.deviceId
                    AudioOutputDeviceRow(
                        name = device.name,
                        description = if (isSelected) "${device.typeDescription} • Seleccionado" else device.typeDescription,
                        icon = device.icon,
                        isSelected = isSelected,
                        theme = theme,
                        onPrimaryColor = onPrimaryColor,
                        onClick = {
                            if (device.deviceInfo != null) {
                                playerManager?.setPreferredAudioOutputDevice(device.deviceInfo)
                            } else {
                                playerManager?.setPreferredAudioOutputDevice(null)
                            }
                            showDevicePickerSheet = false
                        }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Modal Bottom Sheet for Network Status & Quick Offline Toggle
    if (showNetworkStatusSheet) {
        val networkSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showNetworkStatusSheet = false },
            sheetState = networkSheetState,
            containerColor = theme.cardContainerColor,
            contentColor = theme.textColorPrimary
        ) {
            HeaderNetworkStatusSheetContent(
                theme = theme,
                fontFamily = customization.fontFamily,
                networkBadgeState = networkBadgeState,
                networkUsageSettings = networkUsageSettings,
                isEnglish = isEnglishUi,
                onToggleOfflineMode = { enabled ->
                    NetworkUsageManager.setBlockAllNetwork(context, enabled)
                },
                onToggleBlockMobileData = { blocked ->
                    NetworkUsageManager.setBlockMobileData(context, blocked)
                },
                onToggleBlockWifi = { blocked ->
                    NetworkUsageManager.setBlockWifi(context, blocked)
                },
                onOpenAudioDevicesClick = {
                    showNetworkStatusSheet = false
                    if (!isPreview) {
                        connectedDevices = fetchRealConnectedAudioDevices(context)
                    }
                    showDevicePickerSheet = true
                }
            )
        }
    }

    // Modal Bottom Sheet for Weather Details / Offline Status
    if (showWeatherDetailSheet) {
        val weatherSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isEnglish = LocalAppLanguage.current == ResolvedLanguage.ENGLISH
        ModalBottomSheet(
            onDismissRequest = { showWeatherDetailSheet = false },
            sheetState = weatherSheetState,
            containerColor = theme.cardContainerColor,
            contentColor = theme.textColorPrimary
        ) {
            HeaderWeatherDetailSheetContent(
                theme = theme,
                fontFamily = customization.fontFamily,
                onPrimaryColor = onPrimaryColor,
                weatherSettings = weatherSettings,
                weatherState = weatherState,
                networkAvailability = weatherNetworkAvailability,
                isEnglish = isEnglish,
                onRefreshClick = {
                    deviceScope.launch {
                        HeaderWeatherManager.refreshWeatherIfNeeded(context, force = true)
                    }
                },
                onSwitchToClockClick = {
                    HeaderWeatherManager.setDisplayMode(context, HeaderDisplayMode.CLOCK)
                    showWeatherDetailSheet = false
                }
            )
        }
    }
}

@Composable
private fun AudioOutputDeviceRow(
    name: String,
    description: String,
    icon: ImageVector,
    isSelected: Boolean,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    onClick: () -> Unit
) {
    val customization = theme.getCustomization()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) theme.primaryColor else theme.textColorSecondary.copy(alpha = 0.16f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) theme.primaryColor.copy(alpha = 0.18f)
            else theme.surfaceColor.copy(alpha = 0.55f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) theme.primaryColor
                        else theme.primaryColor.copy(alpha = 0.16f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) onPrimaryColor else theme.primaryColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                        fontFamily = customization.fontFamily
                    ),
                    color = if (isSelected) theme.primaryColor else theme.textColorPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSelected) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(theme.primaryColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Seleccionado",
                        tint = onPrimaryColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

private fun fetchRealConnectedAudioDevices(context: Context): List<AudioOutputDevice> {
    val audioManager = try {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    } catch (_: Exception) {
        null
    } ?: return sampleAudioDevices

    val devices = try {
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    } catch (_: Exception) {
        null
    } ?: return sampleAudioDevices

    val realList = devices.mapNotNull { device ->
        val rawProductName = device.productName?.toString()?.trim().orEmpty()
        val hasFriendlyProductName = rawProductName.isNotBlank() &&
            rawProductName != "0" &&
            !rawProductName.startsWith("sdk_gphone", ignoreCase = true)

        when (device.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> AudioOutputDevice(
                id = "dev_${device.id}",
                name = if (hasFriendlyProductName) rawProductName else "Audífonos Bluetooth",
                typeDescription = "Bluetooth • Audio multimedia",
                icon = Icons.Default.BluetoothAudio,
                deviceInfo = device,
                deviceId = device.id,
                sortPriority = 1
            )
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER -> AudioOutputDevice(
                id = "dev_${device.id}",
                name = if (hasFriendlyProductName) rawProductName else "Bluetooth LE Audio",
                typeDescription = "Bluetooth LE • Audio multimedia",
                icon = Icons.Default.BluetoothAudio,
                deviceInfo = device,
                deviceId = device.id,
                sortPriority = 1
            )
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> AudioOutputDevice(
                id = "dev_${device.id}",
                name = "Auriculares con cable",
                typeDescription = "Conexión por cable (3.5 mm)",
                icon = Icons.Default.Headphones,
                deviceInfo = device,
                deviceId = device.id,
                sortPriority = 2
            )
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE -> AudioOutputDevice(
                id = "dev_${device.id}",
                name = if (hasFriendlyProductName) rawProductName else "Audio USB-C",
                typeDescription = "USB Audio • Conectado",
                icon = Icons.Default.Usb,
                deviceInfo = device,
                deviceId = device.id,
                sortPriority = 3
            )
            AudioDeviceInfo.TYPE_HDMI,
            AudioDeviceInfo.TYPE_HDMI_ARC,
            AudioDeviceInfo.TYPE_LINE_ANALOG,
            AudioDeviceInfo.TYPE_LINE_DIGITAL -> AudioOutputDevice(
                id = "dev_${device.id}",
                name = if (hasFriendlyProductName) rawProductName else "Salida de audio externa",
                typeDescription = "Salida externa / HDMI",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                deviceInfo = device,
                deviceId = device.id,
                sortPriority = 4
            )
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioOutputDevice(
                id = "dev_${device.id}",
                name = "Altavoz del teléfono",
                typeDescription = "Altavoz integrado",
                icon = Icons.Default.PhoneAndroid,
                deviceInfo = device,
                deviceId = device.id,
                sortPriority = 5
            )
            // Skip voice-call/internal-only endpoints (TYPE_BLUETOOTH_SCO, TYPE_BUILTIN_EARPIECE, TYPE_TELEPHONY, etc.)
            else -> null
        }
    }
        .sortedBy { it.sortPriority }
        .distinctBy { "${it.sortPriority}_${it.name.lowercase()}" }

    return if (realList.isNotEmpty()) realList else sampleAudioDevices
}

/** Isolated draw-layer pulsing LED (zero recompositions of HeaderStatusStrip). */
@Composable
private fun DevHeaderPulsingLed(ledColor: Color) {
    val canAnimate = LocalPerformanceOptimization.current.canAnimateGeneral && LocalScreenAnimationsActive.current
    if (canAnimate) {
        val pulseAnim = rememberInfiniteTransition(label = "DevHeaderLed")
        val alphaState = pulseAnim.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "DevHeaderLedAlpha"
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer { alpha = alphaState.value }
                .clip(CircleShape)
                .background(ledColor)
        )
    } else {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(ledColor.copy(alpha = 0.85f))
        )
    }
}

internal fun headerNetworkBadgeIcon(state: HeaderNetworkBadgeState): ImageVector {
    return when (state) {
        HeaderNetworkBadgeState.WIFI_CONNECTED -> Icons.Default.Wifi
        HeaderNetworkBadgeState.MOBILE_DATA_CONNECTED -> Icons.Default.SignalCellularAlt
        HeaderNetworkBadgeState.OTHER_CONNECTED -> Icons.Default.Wifi
        HeaderNetworkBadgeState.DEVICE_OFFLINE -> Icons.Default.CloudOff
        HeaderNetworkBadgeState.APP_OFFLINE -> Icons.Default.CloudOff
        HeaderNetworkBadgeState.WIFI_BLOCKED -> Icons.Default.WifiOff
        HeaderNetworkBadgeState.MOBILE_DATA_BLOCKED -> Icons.Default.SignalCellularOff
    }
}

@Composable
private fun HeaderNetworkStatusSheetContent(
    theme: PlayerThemeOption,
    fontFamily: FontFamily,
    networkBadgeState: HeaderNetworkBadgeState,
    networkUsageSettings: NetworkUsageSettings,
    isEnglish: Boolean,
    onToggleOfflineMode: (Boolean) -> Unit,
    onToggleBlockMobileData: (Boolean) -> Unit,
    onToggleBlockWifi: (Boolean) -> Unit,
    onOpenAudioDevicesClick: () -> Unit
) {
    val switchColors = theme.getSwitchColors()
    val isMonochrome = theme == PlayerThemeOption.MICHX_MONOCHROME
    val statusAccentColor = when {
        networkBadgeState.isOnlineAndAllowed -> theme.primaryColor
        isMonochrome -> Color.White
        else -> Color(0xFFFFB74D)
    }

    val statusHeadline = when (networkBadgeState) {
        HeaderNetworkBadgeState.WIFI_CONNECTED -> if (isEnglish) "Connected via Wi-Fi" else "Conectado por Wi-Fi"
        HeaderNetworkBadgeState.MOBILE_DATA_CONNECTED -> if (isEnglish) "Connected via mobile data" else "Conectado por datos móviles"
        HeaderNetworkBadgeState.OTHER_CONNECTED -> if (isEnglish) "Connected to network" else "Conectado a la red"
        HeaderNetworkBadgeState.DEVICE_OFFLINE -> if (isEnglish) "No internet connection" else "Sin conexión a internet"
        HeaderNetworkBadgeState.APP_OFFLINE -> if (isEnglish) "App offline mode active" else "Modo sin conexión activo"
        HeaderNetworkBadgeState.WIFI_BLOCKED -> if (isEnglish) "Wi-Fi blocked by Rio Player" else "Wi-Fi bloqueado por Rio Player"
        HeaderNetworkBadgeState.MOBILE_DATA_BLOCKED -> if (isEnglish) "Mobile data blocked by Rio Player" else "Datos móviles bloqueados"
    }
    val statusSubtitle = if (networkBadgeState.isOnlineAndAllowed) {
        if (isEnglish) "Weather, updates and online features are active."
        else "Clima, actualizaciones y funciones en línea disponibles."
    } else {
        if (isEnglish) "Only local music works. Weather and online features are paused."
        else "Solo música local. El clima y las funciones en línea están pausados."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isEnglish) "Network & Offline Mode" else "Estado de red y modo sin conexión",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFamily = fontFamily
            ),
            color = theme.textColorPrimary
        )

        // Current Live Connection Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = theme.surfaceColor.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, statusAccentColor.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(statusAccentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = headerNetworkBadgeIcon(networkBadgeState),
                        contentDescription = null,
                        tint = statusAccentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusHeadline,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }
        }

        // Quick Toggles Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = theme.surfaceColor.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.16f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Primary Quick Toggle: App Offline Mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleOfflineMode(!networkUsageSettings.isAllNetworkBlocked) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = if (networkUsageSettings.isAllNetworkBlocked) statusAccentColor else theme.primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Offline mode (Block all)" else "Modo sin conexión (Bloquear todo)",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                        Text(
                            text = if (isEnglish) "Blocks Wi-Fi and mobile data in Rio Player"
                            else "Bloquea Wi-Fi y datos móviles en Rio Player",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                            color = theme.textColorSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = networkUsageSettings.isAllNetworkBlocked,
                        onCheckedChange = onToggleOfflineMode,
                        colors = switchColors
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = theme.textColorSecondary.copy(alpha = 0.14f)
                )

                // Mobile Data Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleBlockMobileData(!networkUsageSettings.blockMobileData) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.SignalCellularOff,
                        contentDescription = null,
                        tint = theme.textColorSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isEnglish) "Block mobile data" else "Bloquear datos móviles",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFamily = fontFamily
                        ),
                        color = theme.textColorPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = networkUsageSettings.blockMobileData,
                        onCheckedChange = onToggleBlockMobileData,
                        colors = switchColors
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = theme.textColorSecondary.copy(alpha = 0.14f)
                )

                // Wi-Fi Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleBlockWifi(!networkUsageSettings.blockWifi) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = theme.textColorSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isEnglish) "Block Wi-Fi" else "Bloquear Wi-Fi",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFamily = fontFamily
                        ),
                        color = theme.textColorPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = networkUsageSettings.blockWifi,
                        onCheckedChange = onToggleBlockWifi,
                        colors = switchColors
                    )
                }
            }
        }

        // Quick shortcut to Audio Output Device picker so users don't lose access to it
        OutlinedButton(
            onClick = onOpenAudioDevicesClick,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Headphones,
                contentDescription = null,
                tint = theme.primaryColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isEnglish) "Audio output device" else "Cambiar salida de audio",
                color = theme.primaryColor,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/** Isolated live weather badge — auto-refreshes every 15 min only while foregrounded & online. */
@Composable
private fun HeaderWeatherStatusSlot(
    theme: PlayerThemeOption,
    fontFamily: FontFamily,
    iconFallbackTint: Color,
    textColor: Color,
    weatherSettings: HeaderWeatherSettings,
    weatherState: WeatherLoadState,
    networkAvailability: WeatherNetworkAvailability,
    isPreview: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val isForeground = LocalPerformanceOptimization.current.isAppInForeground
    val isScreenActive = LocalScreenAnimationsActive.current
    val shouldAutoRefresh = !isPreview &&
        isForeground &&
        isScreenActive &&
        weatherSettings.displayMode == HeaderDisplayMode.WEATHER &&
        com.example.rio_player.data.RioAchievementsManager.computeRpgProgress(
            com.example.rio_player.data.RioAchievementsManager.state.value.claimedBonusXp
        ).isHeaderWeatherUnlocked &&
        weatherSettings.region != null &&
        networkAvailability.isOnlineAndAllowed

    LaunchedEffect(shouldAutoRefresh, weatherSettings.region) {
        if (!shouldAutoRefresh) return@LaunchedEffect
        while (true) {
            HeaderWeatherManager.refreshWeatherIfNeeded(context, force = false)
            delay(15.minutes)
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 3.dp, vertical = 1.dp)
    ) {
        when {
            !networkAvailability.isOnlineAndAllowed || weatherState is WeatherLoadState.Offline -> {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = tr("Clima sin conexión", "Weather offline"),
                    tint = iconFallbackTint.copy(alpha = 0.75f),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = tr("Sin red", "Offline"),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
                    color = textColor.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
            weatherSettings.region == null || weatherState is WeatherLoadState.NoRegionConfigured -> {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = tr("Configurar región", "Set region"),
                    tint = iconFallbackTint,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = tr("Región", "Region"),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
                    color = textColor,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
            weatherState is WeatherLoadState.Ready -> {
                val snapshot = weatherState.snapshot
                WeatherConditionIcon(
                    condition = snapshot.condition,
                    theme = theme,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = formatTemperature(snapshot.temperatureCelsius, weatherSettings.temperatureUnit),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = fontFamily
                    ),
                    color = textColor,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
            weatherState is WeatherLoadState.Loading || weatherState is WeatherLoadState.Idle -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.5.dp,
                    color = iconFallbackTint
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "--°",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
                    color = textColor.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
            weatherState is WeatherLoadState.Error -> {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = tr("Error al cargar el clima", "Weather load error"),
                    tint = iconFallbackTint.copy(alpha = 0.75f),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "--°",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
                    color = textColor.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HeaderWeatherDetailSheetContent(
    theme: PlayerThemeOption,
    fontFamily: FontFamily,
    onPrimaryColor: Color,
    weatherSettings: HeaderWeatherSettings,
    weatherState: WeatherLoadState,
    networkAvailability: WeatherNetworkAvailability,
    isEnglish: Boolean,
    onRefreshClick: () -> Unit,
    onSwitchToClockClick: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = tr("Clima en la barra superior", "Header Weather"),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFamily = fontFamily
            ),
            color = theme.textColorPrimary
        )

        val region = weatherSettings.region
        when {
            !networkAvailability.isOnlineAndAllowed -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = theme.surfaceColor.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, theme.textColorSecondary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Modo sin conexión", "Offline mode"),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = fontFamily
                                ),
                                color = theme.textColorPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = HeaderWeatherManager.getOfflineExplanation(context, networkAvailability, isEnglish),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                                color = theme.textColorSecondary
                            )
                        }
                    }
                }
            }
            region == null -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = theme.surfaceColor.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = theme.primaryColor,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = tr(
                                "Configura tu región en Ajustes > Barra superior y clima para obtener la temperatura.",
                                "Set your region in Settings > Header Bar & Weather to fetch the temperature."
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                            color = theme.textColorSecondary
                        )
                    }
                }
            }
            weatherState is WeatherLoadState.Ready -> {
                val snap = weatherState.snapshot
                val unit = weatherSettings.temperatureUnit
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = theme.surfaceColor.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WeatherConditionIcon(
                                condition = snap.condition,
                                theme = theme,
                                modifier = Modifier.size(46.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatTemperature(snap.temperatureCelsius, unit),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = fontFamily
                                    ),
                                    color = theme.textColorPrimary
                                )
                                Text(
                                    text = snap.condition.getLabel(isEnglish),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = fontFamily
                                    ),
                                    color = theme.primaryColor
                                )
                                Text(
                                    text = region.displayLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                                    color = theme.textColorSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val detailItems = buildList {
                            snap.apparentTempCelsius?.let {
                                add((if (isEnglish) "Feels like" else "Sensación") to formatTemperature(it, unit))
                            }
                            if (snap.tempMinCelsius != null && snap.tempMaxCelsius != null) {
                                add(
                                    (if (isEnglish) "Min / Max" else "Mín / Máx") to
                                        "${formatTemperature(snap.tempMinCelsius, unit)} / ${formatTemperature(snap.tempMaxCelsius, unit)}"
                                )
                            }
                            snap.humidityPercent?.let {
                                add((if (isEnglish) "Humidity" else "Humedad") to "$it%")
                            }
                            snap.windSpeedKmh?.let {
                                add((if (isEnglish) "Wind" else "Viento") to "${it.roundToInt()} km/h")
                            }
                        }
                        if (detailItems.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                detailItems.take(3).forEach { (label, value) ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = theme.cardContainerColor.copy(alpha = 0.8f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
                                                color = theme.textColorSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = fontFamily
                                                ),
                                                color = theme.textColorPrimary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            weatherState is WeatherLoadState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = theme.primaryColor
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = tr("Actualizando clima de ${region.name}...", "Updating weather for ${region.name}..."),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }
            else -> {
                Text(
                    text = if (weatherState is WeatherLoadState.Error) weatherState.message
                    else tr("No se pudo obtener el clima en este momento.", "Unable to load weather right now."),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                    color = theme.textColorSecondary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (region != null && networkAvailability.isOnlineAndAllowed) {
                Button(
                    onClick = onRefreshClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.primaryColor,
                        contentColor = onPrimaryColor
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr("Actualizar", "Refresh"),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                    )
                }
            }
            OutlinedButton(
                onClick = onSwitchToClockClick,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, theme.primaryColor.copy(alpha = 0.5f)),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = theme.primaryColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr("Usar hora", "Use clock"),
                    color = theme.primaryColor,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/** Isolated live clock Text — pauses completely when app is backgrounded or occluded. */
@Composable
private fun HeaderLiveClockText(
    fontFamily: FontFamily,
    color: Color
) {
    val isForeground = LocalPerformanceOptimization.current.isAppInForeground
    val isScreenActive = LocalScreenAnimationsActive.current
    val isActiveClock = isForeground && isScreenActive

    var currentTimeString by remember { mutableStateOf(getCurrentTimeString()) }

    LaunchedEffect(isActiveClock) {
        if (!isActiveClock) return@LaunchedEffect
        while (true) {
            currentTimeString = getCurrentTimeString()
            delay(1.seconds)
        }
    }

    Text(
        text = currentTimeString,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily),
        color = color,
        fontSize = 11.sp
    )
}

private fun getCurrentTimeString(): String {
    val cal = Calendar.getInstance()
    val h = cal.get(Calendar.HOUR_OF_DAY)
    val m = cal.get(Calendar.MINUTE)
    val s = cal.get(Calendar.SECOND)
    return buildString(8) {
        if (h < 10) append('0')
        append(h)
        append(':')
        if (m < 10) append('0')
        append(m)
        append(':')
        if (s < 10) append('0')
        append(s)
    }
}

/**
 * Real-time dynamic vertical battery icon whose inner charge bar fills proportionally to the exact
 * battery percentage (0%..100%), with a crisp centered charging bolt overlay when plugged in.
 */
@Composable
private fun DynamicBatteryIcon(
    level: Int,
    isCharging: Boolean,
    fillColor: Color,
    shellColor: Color,
    modifier: Modifier = Modifier
) {
    val clampedLevel = level.coerceIn(0, 100)
    val animatedFraction by animateFloatAsState(
        targetValue = clampedLevel / 100f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "dynamicBatteryFill"
    )
    val cavityClipPath = remember { Path() }
    val boltPath = remember { Path() }
    val description = if (isCharging) "Batería cargando $clampedLevel%" else "Batería $clampedLevel%"

    Canvas(
        modifier = modifier.semantics { contentDescription = description }
    ) {
        val w = size.width
        val h = size.height
        val strokePx = 1.25.dp.toPx().coerceAtLeast(1f)
        val halfStroke = strokePx * 0.5f

        // 1. Top positive battery terminal cap
        val capW = w * 0.44f
        val capH = (h * 0.12f).coerceAtLeast(1.6.dp.toPx())
        val capLeft = (w - capW) * 0.5f
        val capCorner = (capH * 0.45f).coerceAtLeast(1f)
        val capColor = if (animatedFraction >= 0.98f) fillColor else shellColor
        drawRoundRect(
            color = capColor,
            topLeft = Offset(capLeft, 0f),
            size = Size(capW, capH + strokePx * 0.4f),
            cornerRadius = CornerRadius(capCorner, capCorner)
        )

        // 2. Main battery body outline & subtle translucent empty cavity
        val bodyTop = capH + 0.35.dp.toPx()
        val bodyH = (h - bodyTop).coerceAtLeast(4f)
        val bodyCorner = 2.1.dp.toPx()

        drawRoundRect(
            color = shellColor.copy(alpha = 0.16f),
            topLeft = Offset(halfStroke, bodyTop + halfStroke),
            size = Size((w - strokePx).coerceAtLeast(1f), (bodyH - strokePx).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(bodyCorner, bodyCorner)
        )

        // 3. Dynamic real-level inner fill (bottom-up, clipped cleanly to rounded inner cavity)
        val inset = strokePx + 0.75.dp.toPx()
        val innerLeft = inset
        val innerTop = bodyTop + inset
        val innerW = (w - inset * 2f).coerceAtLeast(1f)
        val innerH = (bodyH - inset * 2f).coerceAtLeast(1f)
        val innerCorner = (bodyCorner - 0.8.dp.toPx()).coerceAtLeast(0.8f)

        if (clampedLevel > 0 && animatedFraction > 0.005f) {
            val minVisibleH = 1.2.dp.toPx().coerceAtMost(innerH)
            val fillH = (innerH * animatedFraction).coerceIn(minVisibleH, innerH)
            val fillTop = innerTop + (innerH - fillH)

            cavityClipPath.reset()
            cavityClipPath.addRoundRect(
                RoundRect(
                    rect = Rect(innerLeft, innerTop, innerLeft + innerW, innerTop + innerH),
                    cornerRadius = CornerRadius(innerCorner, innerCorner)
                )
            )

            clipPath(cavityClipPath) {
                drawRect(
                    color = fillColor,
                    topLeft = Offset(innerLeft, fillTop),
                    size = Size(innerW, fillH)
                )
                // Subtle glossy vertical edge highlight for realistic battery depth
                drawRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(innerLeft, fillTop),
                    size = Size((innerW * 0.24f).coerceAtLeast(1f), fillH)
                )
            }
        }

        // Crisp rounded battery shell border on top
        drawRoundRect(
            color = shellColor,
            topLeft = Offset(halfStroke, bodyTop + halfStroke),
            size = Size((w - strokePx).coerceAtLeast(1f), (bodyH - strokePx).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(bodyCorner, bodyCorner),
            style = Stroke(width = strokePx)
        )

        // 4. Charging lightning bolt centered cleanly over the live charge level
        if (isCharging) {
            val cx = w * 0.5f
            val cy = bodyTop + bodyH * 0.5f
            val bw = innerW * 0.82f
            val bh = innerH * 0.76f

            boltPath.reset()
            boltPath.moveTo(cx + bw * 0.14f, cy - bh * 0.50f)
            boltPath.lineTo(cx - bw * 0.42f, cy + bh * 0.06f)
            boltPath.lineTo(cx - bw * 0.02f, cy + bh * 0.06f)
            boltPath.lineTo(cx - bw * 0.16f, cy + bh * 0.50f)
            boltPath.lineTo(cx + bw * 0.42f, cy - bh * 0.06f)
            boltPath.lineTo(cx + bw * 0.02f, cy - bh * 0.06f)
            boltPath.close()

            drawPath(
                path = boltPath,
                color = Color.Black.copy(alpha = 0.78f),
                style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
            )
            drawPath(
                path = boltPath,
                color = Color.White
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HeaderStatusStripPreview() {
    Rio_PlayerTheme(darkTheme = true) {
        HeaderStatusStrip()
    }
}
