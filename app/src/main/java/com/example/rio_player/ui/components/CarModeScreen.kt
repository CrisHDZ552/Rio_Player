package com.example.rio_player.ui.components

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.player.AudioVisualizerEngine
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.ShuffleMode
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private data class CarAudioOutputSummary(
    val label: String,
    val icon: ImageVector,
    val isExternal: Boolean
)

private fun detectCarAudioOutput(context: Context): CarAudioOutputSummary {
    return try {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val outputs = am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        val bt = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }
        if (bt != null) {
            val name = bt.productName?.toString()?.trim().takeUnless { it.isNullOrBlank() } ?: "Bluetooth"
            return CarAudioOutputSummary(name, Icons.Default.BluetoothAudio, true)
        }
        val usb = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }
        if (usb != null) {
            return CarAudioOutputSummary("USB Audio", Icons.Default.Usb, true)
        }
        val wired = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_AUX_LINE
        }
        if (wired != null) {
            return CarAudioOutputSummary("AUX / Cable", Icons.Default.Headphones, true)
        }
        CarAudioOutputSummary("Altavoz", Icons.AutoMirrored.Filled.VolumeUp, false)
    } catch (_: Exception) {
        CarAudioOutputSummary("Audio", Icons.AutoMirrored.Filled.VolumeUp, false)
    }
}

/**
 * Theme-personalized Driving / Car Cockpit screen:
 * - Honors the user's active Rio Player theme, custom vinyl style, fonts, shapes, and live audio visualizer
 * - Glanceable cockpit telemetry (live clock, audio output device, battery, keep-screen-on lock)
 * - Adaptive Portrait & Landscape layouts for vertical or horizontal car mounts
 * - Oversized safe-touch transport deck, swipe left/right to skip, double-tap to play/pause
 */
@Composable
fun CarModeScreen(
    song: Song,
    isPlaying: Boolean,
    positionSecondsFlow: StateFlow<Int>?,
    fallbackPositionSeconds: Int,
    isFavorite: Boolean,
    shuffleMode: ShuffleMode,
    repeatState: RepeatState,
    theme: PlayerThemeOption,
    isCensored: Boolean = false,
    visualizerEngine: AudioVisualizerEngine? = null,
    playbackSpeed: Float = 1.0f,
    nextSong: Song? = null,
    onSeek: (Int) -> Unit = {},
    onPlayPauseToggle: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onShuffleToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    onExitCarMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExitCarMode)

    val context = LocalContext.current
    val config = LocalConfiguration.current
    val isLandscape = config.screenWidthDp > config.screenHeightDp
    val customization = theme.getCustomization()
    val isLightTheme = remember(theme) { theme.surfaceColor.luminance() > 0.45f }
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    // Load user's personalized custom vinyl styles so Modo Auto showcases their exact customization
    val stateStore = remember(context) { PlaybackStateStore(context) }
    val michDevVinylStyle = remember(stateStore, theme) {
        MichDevVinylStyle.entries.firstOrNull { it.name == stateStore.getMichDevVinylStyle() }
            ?: MichDevVinylStyle.PARTY_STAR_BOARD
    }
    val krisDevVinylStyle = remember(stateStore, theme) {
        KrisDevVinylStyle.entries.firstOrNull { it.name == stateStore.getKrisDevVinylStyle() }
            ?: KrisDevVinylStyle.CYBER_COBALT
    }
    val titoDevVinylStyle = remember(stateStore, theme) {
        TitoDevVinylStyle.entries.firstOrNull { it.name == stateStore.getTitoDevVinylStyle() }
            ?: TitoDevVinylStyle.SAKURA_STARLIGHT
    }
    val joelDevVinylStyle = remember(stateStore, theme) {
        JoelDevVinylStyle.entries.firstOrNull { it.name == stateStore.getJoelDevVinylStyle() }
            ?: JoelDevVinylStyle.GARNET_PASTURE
    }

    var keepScreenOn by remember { mutableStateOf(true) }
    var gestureBanner by remember { mutableStateOf<String?>(null) }

    // Live digital clock & audio output polling for Car HUD
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    var currentTimeText by remember { mutableStateOf(timeFormatter.format(Date())) }
    var audioOutput by remember(context) { mutableStateOf(detectCarAudioOutput(context)) }
    LaunchedEffect(context) {
        while (true) {
            currentTimeText = timeFormatter.format(Date())
            audioOutput = detectCarAudioOutput(context)
            delay(5_000L)
        }
    }

    // Live battery level & charging status
    var batteryPercent by remember { mutableIntStateOf(-1) }
    var isCharging by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                if (level >= 0) {
                    batteryPercent = ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
                }
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        val sticky = runCatching {
            context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        sticky?.let { receiver.onReceive(context, it) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    // Manage Activity FLAG_KEEP_SCREEN_ON cleanly
    DisposableEffect(context, keepScreenOn) {
        val window = context.findActivity()?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(gestureBanner) {
        if (gestureBanner != null) {
            delay(1300L)
            gestureBanner = null
        }
    }

    val liveSecState = positionSecondsFlow?.collectAsState()
    val liveSec = liveSecState?.value ?: fallbackPositionSeconds
    val totalSec = song.durationSeconds.coerceAtLeast(1)
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubSeconds by remember(song.id) { mutableFloatStateOf(liveSec.toFloat()) }
    val displaySec = if (isScrubbing) scrubSeconds.toInt().coerceIn(0, totalSec) else liveSec.coerceIn(0, totalSec)

    val displayTitle = if (isCensored) "🎵 Canción Sorpresa" else song.title
    val displayArtist = if (isCensored) "??? • MISTERIO" else song.artist
    val nextTitle = if (isCensored) "Siguiente sorpresa" else nextSong?.title

    val accentBrush = remember(theme) {
        val cols = when {
            theme == PlayerThemeOption.NINTENDO_64 -> listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF4CAF50), Color(0xFF1E88E5))
            theme == PlayerThemeOption.CHRISTMAS_NOEL -> listOf(Color(0xFFC62828), Color(0xFFFFD54F), Color(0xFF2E7D32), Color(0xFFFFD54F))
            theme.gradientColors.size >= 2 -> theme.gradientColors
            else -> listOf(theme.primaryColor, theme.secondaryColor)
        }
        Brush.horizontalGradient(cols)
    }

    // Subtle breathing glow around Play/Pause when playing
    val infiniteTransition = rememberInfiniteTransition(label = "CarPlayPulse")
    val playPulse by infiniteTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "CarPlayGlow"
    )

    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.surfaceColor)
            .pointerInput(isPlaying) {
                detectTapGestures(
                    onDoubleTap = {
                        gestureBanner = if (isPlaying) "⏸️ Pausado" else "▶️ Reproduciendo"
                        onPlayPauseToggle()
                    }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                    onDragEnd = {
                        if (dragAccumulated < -110f) {
                            gestureBanner = "⏭️ Siguiente canción"
                            onNextClick()
                        } else if (dragAccumulated > 110f) {
                            gestureBanner = "⏮️ Canción anterior"
                            onPreviousClick()
                        }
                        dragAccumulated = 0f
                    }
                )
            }
    ) {
        // Full personalized theme background overlay (vaquitas, stars, snow, cyber grid, CRT, etc.)
        SpecialThemeBackgroundOverlay(theme = theme)

        // Subtle theme-tinted readability veil (preserves custom animations instead of drowning them in pitch black)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            theme.surfaceColor.copy(alpha = if (isLightTheme) 0.14f else 0.34f),
                            theme.surfaceColor.copy(alpha = if (isLightTheme) 0.08f else 0.18f),
                            theme.surfaceColor.copy(alpha = if (isLightTheme) 0.24f else 0.56f)
                        )
                    )
                )
        )

        // Top signature theme accent bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .align(Alignment.TopCenter)
                .background(accentBrush)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 10.dp else 14.dp)
        ) {
            // 1. TOP CAR COCKPIT TELEMETRY HUD
            CarCockpitTopHud(
                currentTimeText = currentTimeText,
                audioOutput = audioOutput,
                batteryPercent = batteryPercent,
                isCharging = isCharging,
                keepScreenOn = keepScreenOn,
                theme = theme,
                onToggleKeepScreenOn = {
                    keepScreenOn = !keepScreenOn
                    gestureBanner = if (keepScreenOn) "☀️ Pantalla siempre activa" else "🌙 Apagado normal"
                },
                onExitCarMode = onExitCarMode
            )

            // 2. ADAPTIVE BODY (Landscape Android-Auto Split OR Portrait Cockpit Stack)
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Personalized Spinning AlbumArtCard / Custom Vinyl
                    Box(
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        AlbumArtCard(
                            song = song,
                            isPlaying = isPlaying,
                            visualizerEngine = visualizerEngine,
                            playbackSpeed = playbackSpeed,
                            theme = theme,
                            isCensored = isCensored,
                            michDevVinylStyle = michDevVinylStyle,
                            krisDevVinylStyle = krisDevVinylStyle,
                            titoDevVinylStyle = titoDevVinylStyle,
                            joelDevVinylStyle = joelDevVinylStyle,
                            syncedPositionSeconds = displaySec.toFloat(),
                            isScrubbing = isScrubbing,
                            modifier = Modifier.size(210.dp)
                        )
                    }

                    // Right: Info + Progress + Oversized Transport Dock
                    Column(
                        modifier = Modifier
                            .weight(0.56f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        CarTrackInfoCard(
                            displayTitle = displayTitle,
                            displayArtist = displayArtist,
                            nextTitle = nextTitle,
                            displaySec = displaySec,
                            totalSec = totalSec,
                            song = song,
                            theme = theme,
                            onValueChange = {
                                isScrubbing = true
                                scrubSeconds = it
                            },
                            onValueChangeFinished = {
                                onSeek(scrubSeconds.toInt().coerceIn(0, totalSec))
                                isScrubbing = false
                            },
                            onNextSongTap = {
                                gestureBanner = "⏭️ Siguiente canción"
                                onNextClick()
                            }
                        )

                        CarControlDock(
                            isPlaying = isPlaying,
                            isFavorite = isFavorite,
                            shuffleMode = shuffleMode,
                            repeatState = repeatState,
                            theme = theme,
                            onPrimaryColor = onPrimaryColor,
                            accentBrush = accentBrush,
                            playPulse = playPulse,
                            compact = true,
                            onPlayPauseToggle = onPlayPauseToggle,
                            onPreviousClick = onPreviousClick,
                            onNextClick = onNextClick,
                            onFavoriteToggle = onFavoriteToggle,
                            onShuffleToggle = onShuffleToggle,
                            onRepeatToggle = onRepeatToggle
                        )
                    }
                }
            } else {
                // PORTRAIT COCKPIT LAYOUT (Balanced, zero dead space, full theme showcase)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    AlbumArtCard(
                        song = song,
                        isPlaying = isPlaying,
                        visualizerEngine = visualizerEngine,
                        playbackSpeed = playbackSpeed,
                        theme = theme,
                        isCensored = isCensored,
                        michDevVinylStyle = michDevVinylStyle,
                        krisDevVinylStyle = krisDevVinylStyle,
                        titoDevVinylStyle = titoDevVinylStyle,
                        joelDevVinylStyle = joelDevVinylStyle,
                        syncedPositionSeconds = displaySec.toFloat(),
                        isScrubbing = isScrubbing,
                        modifier = Modifier.size(248.dp)
                    )
                }

                // Now Playing Info + Interactive Progress + Up Next Card
                CarTrackInfoCard(
                    displayTitle = displayTitle,
                    displayArtist = displayArtist,
                    nextTitle = nextTitle,
                    displaySec = displaySec,
                    totalSec = totalSec,
                    song = song,
                    theme = theme,
                    onValueChange = {
                        isScrubbing = true
                        scrubSeconds = it
                    },
                    onValueChangeFinished = {
                        onSeek(scrubSeconds.toInt().coerceIn(0, totalSec))
                        isScrubbing = false
                    },
                    onNextSongTap = {
                        gestureBanner = "⏭️ Siguiente canción"
                        onNextClick()
                    }
                )

                // Themed Infotainment Control Deck
                CarControlDock(
                    isPlaying = isPlaying,
                    isFavorite = isFavorite,
                    shuffleMode = shuffleMode,
                    repeatState = repeatState,
                    theme = theme,
                    onPrimaryColor = onPrimaryColor,
                    accentBrush = accentBrush,
                    playPulse = playPulse,
                    compact = false,
                    onPlayPauseToggle = onPlayPauseToggle,
                    onPreviousClick = onPreviousClick,
                    onNextClick = onNextClick,
                    onFavoriteToggle = onFavoriteToggle,
                    onShuffleToggle = onShuffleToggle,
                    onRepeatToggle = onRepeatToggle
                )

                // Clean unobtrusive gesture cue centered at very bottom
                Text(
                    text = "Desliza ◀ ▶ para cambiar de pista • Doble toque para pausar",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Gesture Feedback Overlay Pill
        AnimatedVisibility(
            visible = gestureBanner != null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = customization.cardShape,
                color = theme.cardContainerColor.copy(alpha = 0.94f),
                border = BorderStroke(1.6.dp, theme.primaryColor),
                shadowElevation = 12.dp
            ) {
                Text(
                    text = gestureBanner ?: "",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun CarCockpitTopHud(
    currentTimeText: String,
    audioOutput: CarAudioOutputSummary,
    batteryPercent: Int,
    isCharging: Boolean,
    keepScreenOn: Boolean,
    theme: PlayerThemeOption,
    onToggleKeepScreenOn: () -> Unit,
    onExitCarMode: () -> Unit
) {
    val customization = theme.getCustomization()
    val batteryColor = when {
        isCharging -> Color(0xFF4CAF50)
        batteryPercent in 0..20 -> Color(0xFFFF5252)
        batteryPercent in 21..45 -> Color(0xFFFFB74D)
        else -> theme.textColorPrimary
    }

    Surface(
        shape = customization.cardShape,
        color = theme.cardContainerColor.copy(alpha = 0.80f),
        border = BorderStroke(1.2.dp, theme.primaryColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Car badge + Live Digital Clock + Active Theme label
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.primaryColor.copy(alpha = 0.22f))
                        .border(1.dp, theme.primaryColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = "Modo Auto",
                        tint = theme.primaryColor,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = currentTimeText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary,
                            maxLines = 1
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = theme.primaryColor.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "AUTO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = audioOutput.icon,
                            contentDescription = null,
                            tint = if (audioOutput.isExternal) theme.primaryColor else theme.textColorSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = audioOutput.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (batteryPercent >= 0) {
                            Text(
                                text = "•",
                                fontSize = 10.sp,
                                color = theme.textColorSecondary.copy(alpha = 0.6f)
                            )
                            CarDynamicBatteryIcon(
                                percent = batteryPercent,
                                isCharging = isCharging,
                                tint = batteryColor,
                                modifier = Modifier.size(width = 16.dp, height = 10.dp)
                            )
                            Text(
                                text = if (isCharging) "$batteryPercent%⚡" else "$batteryPercent%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = batteryColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Right: Keep-Screen-On + Exit button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onToggleKeepScreenOn,
                    shape = RoundedCornerShape(12.dp),
                    color = if (keepScreenOn) Color(0xFFFFD54F).copy(alpha = 0.2f) else theme.surfaceColor.copy(alpha = 0.6f),
                    border = BorderStroke(
                        1.dp,
                        if (keepScreenOn) Color(0xFFFFD54F).copy(alpha = 0.85f) else theme.textColorSecondary.copy(alpha = 0.3f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BrightnessHigh,
                            contentDescription = "Pantalla activa",
                            tint = if (keepScreenOn) Color(0xFFFFD54F) else theme.textColorSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (keepScreenOn) "Activa" else "Auto",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = if (keepScreenOn) Color(0xFFFFD54F) else theme.textColorSecondary
                        )
                    }
                }

                Surface(
                    onClick = onExitCarMode,
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFF5252).copy(alpha = 0.22f),
                    border = BorderStroke(1.2.dp, Color(0xFFFF5252).copy(alpha = 0.85f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Salir de Modo Auto",
                            tint = theme.textColorPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CarTrackInfoCard(
    displayTitle: String,
    displayArtist: String,
    nextTitle: String?,
    displaySec: Int,
    totalSec: Int,
    song: Song,
    theme: PlayerThemeOption,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onNextSongTap: () -> Unit
) {
    val customization = theme.getCustomization()
    Surface(
        shape = customization.cardShape,
        color = theme.cardContainerColor.copy(alpha = 0.82f),
        border = BorderStroke(
            1.2.dp,
            Brush.horizontalGradient(
                listOf(
                    theme.primaryColor.copy(alpha = 0.72f),
                    theme.secondaryColor.copy(alpha = 0.45f)
                )
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp,
                    fontFamily = customization.fontFamily
                ),
                color = theme.textColorPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = displayArtist,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = theme.primaryColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(2.dp))

            Slider(
                value = displaySec.toFloat(),
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = 0f..totalSec.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = theme.primaryColor,
                    activeTrackColor = theme.primaryColor,
                    inactiveTrackColor = theme.textColorSecondary.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = song.formatTime(displaySec),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorPrimary
                )
                if (!nextTitle.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onNextSongTap)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            tint = theme.primaryColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Sigue: $nextTitle",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = song.formatTime(totalSec),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = theme.textColorSecondary
                )
            }
        }
    }
}

@Composable
private fun CarControlDock(
    isPlaying: Boolean,
    isFavorite: Boolean,
    shuffleMode: ShuffleMode,
    repeatState: RepeatState,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    accentBrush: Brush,
    playPulse: Float,
    compact: Boolean,
    onPlayPauseToggle: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onShuffleToggle: () -> Unit,
    onRepeatToggle: () -> Unit
) {
    val customization = theme.getCustomization()
    val skipSize = if (compact) 68.dp else 78.dp
    val playSize = if (compact) 86.dp else 102.dp

    Surface(
        shape = customization.cardShape,
        color = theme.cardContainerColor.copy(alpha = 0.84f),
        border = BorderStroke(1.2.dp, theme.primaryColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
        ) {
            // Primary Oversized Transport Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onPreviousClick,
                    shape = CircleShape,
                    color = theme.surfaceColor.copy(alpha = 0.72f),
                    border = BorderStroke(1.5.dp, theme.primaryColor.copy(alpha = 0.5f)),
                    modifier = Modifier.size(skipSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Anterior",
                            tint = theme.textColorPrimary,
                            modifier = Modifier.size(if (compact) 38.dp else 44.dp)
                        )
                    }
                }

                // Hero Play/Pause Button with Theme Gradient + Live Playing Glow
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(playSize + 10.dp)
                        .clip(CircleShape)
                        .background(
                            theme.primaryColor.copy(alpha = if (isPlaying) playPulse * 0.34f else 0.12f)
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .size(playSize)
                            .shadow(elevation = if (isPlaying) 14.dp else 6.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .background(accentBrush)
                            .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                            .clickable(onClick = onPlayPauseToggle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                            tint = onPrimaryColor,
                            modifier = Modifier.size(if (compact) 46.dp else 54.dp)
                        )
                    }
                }

                Surface(
                    onClick = onNextClick,
                    shape = CircleShape,
                    color = theme.surfaceColor.copy(alpha = 0.72f),
                    border = BorderStroke(1.5.dp, theme.primaryColor.copy(alpha = 0.5f)),
                    modifier = Modifier.size(skipSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Siguiente",
                            tint = theme.textColorPrimary,
                            modifier = Modifier.size(if (compact) 38.dp else 44.dp)
                        )
                    }
                }
            }

            // Equal-Weight Secondary Car Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CarQuickActionTile(
                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                    label = if (isFavorite) "Favorita" else "Favorito",
                    active = isFavorite,
                    activeColor = Color(0xFFFF4081),
                    theme = theme,
                    onClick = onFavoriteToggle,
                    modifier = Modifier.weight(1f)
                )
                CarQuickActionTile(
                    icon = Icons.Default.Shuffle,
                    label = when (shuffleMode) {
                        ShuffleMode.OFF -> "Orden"
                        ShuffleMode.SHUFFLE -> "Aleatorio"
                        ShuffleMode.MYSTERY -> "Misterio"
                    },
                    active = shuffleMode != ShuffleMode.OFF,
                    activeColor = theme.primaryColor,
                    theme = theme,
                    onClick = onShuffleToggle,
                    modifier = Modifier.weight(1f)
                )
                CarQuickActionTile(
                    icon = when (repeatState) {
                        RepeatState.ONE -> Icons.Default.RepeatOne
                        RepeatState.SEGMENT -> Icons.Default.RepeatOn
                        else -> Icons.Default.Repeat
                    },
                    label = when (repeatState) {
                        RepeatState.OFF -> "Repetir"
                        RepeatState.ALL -> "Todas"
                        RepeatState.ONE -> "Una"
                        RepeatState.SEGMENT -> "A-B"
                    },
                    active = repeatState != RepeatState.OFF,
                    activeColor = theme.primaryColor,
                    theme = theme,
                    onClick = onRepeatToggle,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CarDynamicBatteryIcon(
    percent: Int,
    isCharging: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val fillFraction = (percent.coerceIn(0, 100) / 100f)
    val fillColor = when {
        isCharging -> Color(0xFF4CAF50)
        percent <= 20 -> Color(0xFFFF5252)
        percent <= 45 -> Color(0xFFFFB74D)
        else -> tint
    }
    Canvas(modifier = modifier) {
        val strokeW = 1.2.dp.toPx()
        val capW = 2.dp.toPx()
        val bodyW = (size.width - capW - strokeW).coerceAtLeast(4f)
        val bodyH = (size.height - strokeW).coerceAtLeast(4f)
        val radius = 2.dp.toPx()

        // Outer battery shell
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(strokeW / 2f, strokeW / 2f),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = strokeW)
        )
        // Positive battery terminal cap on the right
        val capH = bodyH * 0.48f
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(bodyW + strokeW, (size.height - capH) / 2f),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
        // Real proportional fill level
        val pad = strokeW * 1.4f
        val innerMaxW = (bodyW - pad * 2f).coerceAtLeast(0f)
        val innerH = (bodyH - pad * 2f).coerceAtLeast(0f)
        val fillW = innerMaxW * fillFraction
        if (fillW > 0.5f) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(strokeW / 2f + pad, strokeW / 2f + pad),
                size = Size(fillW, innerH),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )
        }
    }
}

@Composable
private fun CarQuickActionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    theme: PlayerThemeOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) activeColor.copy(alpha = 0.22f) else theme.surfaceColor.copy(alpha = 0.62f),
        border = BorderStroke(
            1.2.dp,
            if (active) activeColor.copy(alpha = 0.9f) else theme.textColorSecondary.copy(alpha = 0.28f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else theme.textColorPrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = customization.fontFamily
                ),
                color = if (active) activeColor else theme.textColorPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
