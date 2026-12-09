package com.example.rio_player.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.rio_player.data.ListeningStatsSnapshot
import com.example.rio_player.data.ListeningStatsStore
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.data.RioAchievementsManager
import com.example.rio_player.data.SongListeningEntry
import com.example.rio_player.data.YearListeningSummary
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.ui.model.Song
import com.example.rio_player.ui.theme.SpecialThemeBackgroundOverlay
import com.example.rio_player.ui.theme.getCustomization
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale

private val WRAPPED_MONTH_SHORT = listOf(
    "Ene", "Feb", "Mar", "Abr", "May", "Jun",
    "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
)

private val WRAPPED_MONTH_FULL = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

/**
 * Rio Wrapped automatically unlocks during December (or when seasonal admin preview is active).
 */
fun isRioWrappedDecemberActive(
    calendar: Calendar = Calendar.getInstance(),
    adminSeasonalOverride: Boolean = false
): Boolean {
    return calendar.get(Calendar.MONTH) == Calendar.DECEMBER || adminSeasonalOverride
}

private fun formatWrappedDuration(ms: Long): String {
    val totalMin = (ms / 60_000L).coerceAtLeast(0L)
    val hrs = totalMin / 60L
    val mins = totalMin % 60L
    return when {
        hrs > 0L -> "${hrs}h ${mins}m"
        totalMin > 0L -> "$totalMin min"
        ms > 0L -> "${(ms / 1000L).coerceAtLeast(1L)} s"
        else -> "0 min"
    }
}

private fun resolveWrappedPersonaTitle(totalListenMs: Long): Pair<String, String> {
    val hours = totalListenMs / 3_600_000.0
    return when {
        hours >= 100.0 -> "Leyenda del Sonido 👑" to "La música fue la banda sonora imparable de tu año."
        hours >= 40.0 -> "Melómano Imparable 🔥" to "Ritmo constante, playlists encendidas y oído fino."
        hours >= 10.0 -> "Viajero Musical 🎧" to "Siempre tuviste la canción perfecta para cada momento."
        hours >= 1.0 -> "Explorador del Ritmo ✨" to "Cada sesión dejó una nueva pista favorita en tu año."
        totalListenMs > 0L -> "Primeros Acordes 🎵" to "Cada minuto antes del 7 de Diciembre dejó huella en tu año."
        else -> "Nuevo Capítulo Musical 🎵" to "Sin escucha antes del 7 de Dic: lo que escuches hoy ya suma para el próximo año."
    }
}

/**
 * Resolves the exact [YearListeningSummary] for [targetYear] strictly honoring the Dec 7 cutoff.
 * Never falls back to [targetYear + 1] or all-time totals so plays on or after December 7
 * (which belong to [targetYear + 1]) never leak into [targetYear]'s Rio Wrapped.
 */
fun resolveWrappedYearSummary(
    statsSnapshot: ListeningStatsSnapshot,
    targetYear: Int
): YearListeningSummary {
    return statsSnapshot.yearSummaries[targetYear] ?: YearListeningSummary(
        year = targetYear,
        totalListenMs = 0L,
        totalPlays = 0,
        uniqueSongsCount = 0,
        topSongs = emptyList(),
        monthlyListenMs = LongArray(12),
        topArtistName = null,
        topArtistListenMs = 0L
    )
}

/**
 * Festive December Rio Wrapped promotional banner displayed on HomeScreen during December.
 */
@Composable
fun RioWrappedDecemberBannerCard(
    year: Int,
    decemberListenMs: Long,
    theme: PlayerThemeOption,
    onOpenWrappedClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = theme.getCustomization()
    val onPrimaryColor = remember(theme) {
        if (theme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }
    val bannerGradient = remember(theme) {
        Brush.horizontalGradient(
            listOf(
                theme.primaryColor.copy(alpha = 0.34f),
                theme.secondaryColor.copy(alpha = 0.24f),
                Color(0xFFFFD54F).copy(alpha = 0.22f)
            )
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(customization.cardShape)
            .clickable(onClick = onOpenWrappedClick),
        shape = customization.cardShape,
        colors = CardDefaults.cardColors(containerColor = theme.cardContainerColor.copy(alpha = 0.9f)),
        border = BorderStroke(
            1.5.dp,
            Brush.horizontalGradient(listOf(theme.primaryColor, Color(0xFFFFD54F), Color(0xFFFF4081)))
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bannerGradient)
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.primaryColor.copy(alpha = 0.28f))
                        .border(1.dp, Color(0xFFFFD54F).copy(alpha = 0.75f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = Color(0xFFFFD54F).copy(alpha = 0.24f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "EDICIÓN DICIEMBRE $year ✨",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = Color(0xFFFFD54F),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "¡Tu Rio Wrapped $year ya está listo!",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (decemberListenMs > 0L) {
                            "Antes del ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} Dic • Desde el ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} cuenta para ${year + 1}"
                        } else {
                            "Lo más escuchado antes del ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} Dic • Desde el ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} → ${year + 1}"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = theme.primaryColor,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Abrir Rio Wrapped",
                            tint = onPrimaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-screen interactive 5-slide Rio Wrapped story experience for December.
 */
@Composable
fun RioWrappedScreen(
    statsSnapshot: ListeningStatsSnapshot,
    librarySongs: List<Song>,
    userName: String,
    currentTheme: PlayerThemeOption,
    onPlaySongClick: (Song) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        PlaybackStateStore(context).markWrappedOpened()
    }
    val customization = currentTheme.getCustomization()
    val onPrimaryColor = remember(currentTheme) {
        if (currentTheme.primaryColor.luminance() > 0.45f) Color.Black else Color.White
    }

    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val yearSummary = remember(statsSnapshot, currentYear) {
        resolveWrappedYearSummary(statsSnapshot, currentYear)
    }

    val realDecemberListenMs = remember(statsSnapshot, currentYear) {
        RioAchievementsManager.getDecemberListenMs(statsSnapshot, currentYear)
    }
    val nextYearRolloverMs = remember(statsSnapshot, currentYear) {
        statsSnapshot.yearSummaries[currentYear + 1]?.totalListenMs ?: 0L
    }
    val topSongEntry = yearSummary.topSongs.firstOrNull()
    val topFive = remember(yearSummary) {
        yearSummary.topSongs.take(5)
    }
    val (personaTitle, personaDesc) = remember(yearSummary.totalListenMs) {
        resolveWrappedPersonaTitle(yearSummary.totalListenMs)
    }

    val totalSlides = 5
    var slideIndex by remember { mutableIntStateOf(0) }
    var shareFeedback by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        SpecialThemeBackgroundOverlay(theme = currentTheme)

        // Subtle celebratory gradient tint per slide
        val slideBgBrush = remember(slideIndex, currentTheme) {
            val accent = when (slideIndex) {
                0 -> currentTheme.primaryColor
                1 -> Color(0xFF00E5FF)
                2 -> Color(0xFFFFD54F)
                3 -> Color(0xFFFF4081)
                else -> Color(0xFF69F0AE)
            }
            Brush.verticalGradient(
                listOf(
                    accent.copy(alpha = 0.28f),
                    currentTheme.surfaceColor.copy(alpha = 0.82f),
                    currentTheme.surfaceColor.copy(alpha = 0.94f)
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(slideBgBrush)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // Story progress indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0 until totalSlides) {
                    LinearProgressIndicator(
                        progress = { if (i <= slideIndex) 1f else 0f },
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (i == slideIndex) Color(0xFFFFD54F) else currentTheme.primaryColor,
                        trackColor = Color.White.copy(alpha = 0.22f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = currentTheme.cardContainerColor.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, currentTheme.primaryColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "RIO WRAPPED ${yearSummary.year}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = currentTheme.textColorPrimary
                        )
                    }
                }
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(currentTheme.cardContainerColor.copy(alpha = 0.75f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar Rio Wrapped",
                        tint = currentTheme.textColorPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Animated Story Slide Body
            AnimatedContent(
                targetState = slideIndex,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                transitionSpec = {
                    val forward = targetState >= initialState
                    if (forward) {
                        (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(220)) { -it / 4 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(260)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(180)))
                    }
                },
                label = "rioWrappedSlide"
            ) { currentSlide ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (currentSlide) {
                        0 -> WrappedIntroSlide(
                            year = yearSummary.year,
                            userName = userName,
                            totalPlays = yearSummary.totalPlays,
                            uniqueSongs = yearSummary.uniqueSongsCount,
                            nextYearRolloverMs = nextYearRolloverMs,
                            personaTitle = personaTitle,
                            personaDesc = personaDesc,
                            theme = currentTheme
                        )
                        1 -> WrappedTimeSlide(
                            year = yearSummary.year,
                            totalListenMs = yearSummary.totalListenMs,
                            realDecemberListenMs = realDecemberListenMs,
                            nextYearRolloverMs = nextYearRolloverMs,
                            totalPlays = yearSummary.totalPlays,
                            theme = currentTheme
                        )
                        2 -> WrappedTopSongSlide(
                            year = yearSummary.year,
                            topSong = topSongEntry,
                            librarySongs = librarySongs,
                            theme = currentTheme,
                            onPrimaryColor = onPrimaryColor,
                            onPlaySongClick = onPlaySongClick
                        )
                        3 -> WrappedTopFiveSlide(
                            year = yearSummary.year,
                            topFive = topFive,
                            theme = currentTheme
                        )
                        else -> WrappedSummaryShareSlide(
                            summary = yearSummary,
                            userName = userName,
                            personaTitle = personaTitle,
                            shareFeedback = shareFeedback,
                            theme = currentTheme,
                            onPrimaryColor = onPrimaryColor,
                            onShareCardClick = {
                                scope.launch {
                                    shareFeedback = "Generando tarjeta HD..."
                                    val shared = shareRioWrappedCard(
                                        context = context,
                                        summary = yearSummary,
                                        userName = userName,
                                        personaTitle = personaTitle,
                                        theme = currentTheme
                                    )
                                    shareFeedback = if (shared) null else "No se pudo compartir la tarjeta"
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Navigation Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { if (slideIndex > 0) slideIndex-- else onBackClick() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (slideIndex > 0) "Anterior" else "Salir",
                        fontFamily = customization.fontFamily
                    )
                }

                Button(
                    onClick = { if (slideIndex < totalSlides - 1) slideIndex++ else onBackClick() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = currentTheme.primaryColor,
                        contentColor = onPrimaryColor
                    ),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text(
                        text = if (slideIndex < totalSlides - 1) "Siguiente (${slideIndex + 1}/$totalSlides)" else "Finalizar ✨",
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    )
                    if (slideIndex < totalSlides - 1) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedIntroSlide(
    year: Int,
    userName: String,
    totalPlays: Int,
    uniqueSongs: Int,
    nextYearRolloverMs: Long,
    personaTitle: String,
    personaDesc: String,
    theme: PlayerThemeOption
) {
    val customization = theme.getCustomization()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFD54F).copy(alpha = 0.45f), theme.primaryColor.copy(alpha = 0.18f))
                    )
                )
                .border(2.dp, Color(0xFFFFD54F), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "🎄", fontSize = 44.sp)
        }
        Text(
            text = "¡Hola, $userName!",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = customization.fontFamily),
            color = theme.textColorSecondary
        )
        Text(
            text = "Tu Año Musical $year",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Black,
                fontFamily = customization.fontFamily
            ),
            color = theme.textColorPrimary,
            textAlign = TextAlign.Center
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFFFFD54F).copy(alpha = 0.18f),
            border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.6f))
        ) {
            Text(
                text = "✨ Corte: antes del ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} de Dic $year",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = Color(0xFFFFD54F),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                textAlign = TextAlign.Center
            )
        }
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = theme.cardContainerColor.copy(alpha = 0.85f),
            border = BorderStroke(1.2.dp, Color(0xFFFFD54F).copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = personaTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = customization.fontFamily
                    ),
                    color = Color(0xFFFFD54F),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = personaDesc,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    WrappedMiniStat(label = "Reproducciones", value = "$totalPlays", theme = theme)
                    WrappedMiniStat(label = "Canciones", value = "$uniqueSongs", theme = theme)
                }
            }
        }
        Text(
            text = if (nextYearRolloverMs > 0L) {
                "Lo escuchado desde el ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} de Dic (${formatWrappedDuration(nextYearRolloverMs)}) ya cuenta para Wrapped ${year + 1}."
            } else {
                "Lo escuchado a partir del ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} de Dic contará para Wrapped ${year + 1}."
            },
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
            color = theme.textColorSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun WrappedTimeSlide(
    year: Int,
    totalListenMs: Long,
    realDecemberListenMs: Long,
    nextYearRolloverMs: Long,
    totalPlays: Int,
    theme: PlayerThemeOption
) {
    val customization = theme.getCustomization()
    val totalMinutes = (totalListenMs / 60_000L).coerceAtLeast(0L)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Default.Schedule,
            contentDescription = null,
            tint = Color(0xFF00E5FF),
            modifier = Modifier.size(50.dp)
        )
        Text(
            text = "En $year escuchaste",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = customization.fontFamily),
            color = theme.textColorSecondary
        )
        Text(
            text = formatWrappedDuration(totalListenMs),
            style = MaterialTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Black,
                fontFamily = customization.fontFamily
            ),
            color = Color(0xFF00E5FF),
            textAlign = TextAlign.Center
        )
        Text(
            text = "$totalMinutes minutos totales • $totalPlays sesiones completas",
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
            color = theme.textColorPrimary,
            textAlign = TextAlign.Center
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFFFFD54F).copy(alpha = 0.2f),
            border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.6f))
        ) {
            Text(
                text = "✨ Recopilado antes del ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} de Dic $year",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = customization.fontFamily
                ),
                color = Color(0xFFFFD54F),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                textAlign = TextAlign.Center
            )
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = theme.cardContainerColor.copy(alpha = 0.88f),
            border = BorderStroke(1.2.dp, Color(0xFF00E5FF).copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(text = "📅", fontSize = 28.sp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (nextYearRolloverMs > 0L) {
                            "Adelanto Rio Wrapped ${year + 1}"
                        } else {
                            "Corte hacia Rio Wrapped ${year + 1}"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = Color(0xFF00E5FF)
                    )
                    if (nextYearRolloverMs > 0L) {
                        Text(
                            text = formatWrappedDuration(nextYearRolloverMs),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                    }
                    Text(
                        text = if (nextYearRolloverMs > 0L) {
                            "Escuchado desde el ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} de Dic — ya cuenta para ${year + 1}."
                        } else {
                            "Todo lo que escuches a partir del ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} de Dic contará para ${year + 1}."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = theme.cardContainerColor.copy(alpha = 0.88f),
            border = BorderStroke(1.2.dp, Color(0xFFFF5252).copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(text = "🎅", fontSize = 28.sp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tiempo total en Diciembre $year",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = customization.fontFamily
                        ),
                        color = Color(0xFFFFD54F)
                    )
                    Text(
                        text = formatWrappedDuration(realDecemberListenMs),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary
                    )
                    Text(
                        text = "¡Cuenta directo para tu logro Noche Navideña $year en Logros 🏆!",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun WrappedTopSongSlide(
    year: Int,
    topSong: SongListeningEntry?,
    librarySongs: List<Song>,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    onPlaySongClick: (Song) -> Unit
) {
    val customization = theme.getCustomization()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Default.EmojiEvents,
            contentDescription = null,
            tint = Color(0xFFFFD54F),
            modifier = Modifier.size(58.dp)
        )
        Text(
            text = "Tu Canción #1 de $year",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFamily = customization.fontFamily
            ),
            color = Color(0xFFFFD54F)
        )
        if (topSong == null) {
            Text(
                text = "No hay reproducciones registradas antes del ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} de Diciembre $year. Lo que escuches ahora ya cuenta para tu #1 de ${year + 1}.",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                color = theme.textColorSecondary,
                textAlign = TextAlign.Center
            )
        } else {
            val matchingSong = remember(topSong, librarySongs) {
                librarySongs.firstOrNull { it.id == topSong.songId }
                    ?: librarySongs.firstOrNull { it.title.equals(topSong.title, ignoreCase = true) }
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = theme.cardContainerColor.copy(alpha = 0.9f),
                border = BorderStroke(1.5.dp, Color(0xFFFFD54F).copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(theme.primaryColor.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Text(
                        text = topSong.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontFamily = customization.fontFamily
                        ),
                        color = theme.textColorPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = topSong.artist,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = customization.fontFamily),
                        color = theme.primaryColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatWrappedDuration(topSong.totalListenMs)} escuchados • ${topSong.playCount} reproducciones",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = customization.fontFamily),
                        color = theme.textColorSecondary
                    )
                    if (matchingSong != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { onPlaySongClick(matchingSong) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primaryColor,
                                contentColor = onPrimaryColor
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reproducir ahora", fontWeight = FontWeight.Bold, fontFamily = customization.fontFamily)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedTopFiveSlide(
    year: Int,
    topFive: List<SongListeningEntry>,
    theme: PlayerThemeOption
) {
    val customization = theme.getCustomization()
    val maxMs = (topFive.maxOfOrNull { it.totalListenMs } ?: 1L).coerceAtLeast(1L)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Tu Top 5 de $year 🔥",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Black,
                fontFamily = customization.fontFamily
            ),
            color = theme.textColorPrimary
        )
        if (topFive.isEmpty()) {
            Text(
                text = "No hay canciones registradas antes del ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} de Diciembre $year. Lo que escuches desde el ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} ya cuenta para tu Top 5 de ${year + 1}.",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = customization.fontFamily),
                color = theme.textColorSecondary,
                textAlign = TextAlign.Center
            )
        } else {
            topFive.forEachIndexed { idx, entry ->
                val ratio = (entry.totalListenMs.toFloat() / maxMs.toFloat()).coerceIn(0.08f, 1f)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = theme.cardContainerColor.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.dp,
                        if (idx == 0) Color(0xFFFFD54F).copy(alpha = 0.7f) else theme.primaryColor.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    fontFamily = customization.fontFamily
                                ),
                                color = if (idx == 0) Color(0xFFFFD54F) else theme.primaryColor,
                                modifier = Modifier.width(34.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = customization.fontFamily
                                    ),
                                    color = theme.textColorPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.artist,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                                    color = theme.textColorSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = formatWrappedDuration(entry.totalListenMs),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = customization.fontFamily
                                ),
                                color = theme.primaryColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (idx == 0) Color(0xFFFFD54F) else theme.primaryColor,
                            trackColor = theme.surfaceColor.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedSummaryShareSlide(
    summary: YearListeningSummary,
    userName: String,
    personaTitle: String,
    shareFeedback: String?,
    theme: PlayerThemeOption,
    onPrimaryColor: Color,
    onShareCardClick: () -> Unit
) {
    val customization = theme.getCustomization()
    val peakMonthIdx = summary.peakMonthIndex
    val peakMonthLabel = if (peakMonthIdx in WRAPPED_MONTH_FULL.indices) WRAPPED_MONTH_FULL[peakMonthIdx] else "—"
    val maxMonthMs = (summary.monthlyListenMs.maxOrNull() ?: 1L).coerceAtLeast(1L)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Tu Tarjeta Rio Wrapped ${summary.year}",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Black,
                fontFamily = customization.fontFamily
            ),
            color = theme.textColorPrimary,
            textAlign = TextAlign.Center
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = theme.cardContainerColor.copy(alpha = 0.92f),
            border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(theme.primaryColor, Color(0xFFFFD54F), Color(0xFF69F0AE)))),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = userName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = customization.fontFamily
                            ),
                            color = theme.textColorPrimary
                        )
                        Text(
                            text = personaTitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                            color = Color(0xFFFFD54F)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = null,
                        tint = theme.primaryColor,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    WrappedMiniStat(label = "Tiempo total", value = formatWrappedDuration(summary.totalListenMs), theme = theme)
                    WrappedMiniStat(label = "Artista #1", value = summary.topArtistName?.take(14) ?: "—", theme = theme)
                    WrappedMiniStat(label = "Mes pico", value = peakMonthLabel, theme = theme)
                }

                // 12-Month Bar Chart (Jan..Dec)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    for (m in 0 until 12) {
                        val ms = summary.monthlyListenMs.getOrElse(m) { 0L }
                        val barFraction = if (ms > 0L) (ms.toFloat() / maxMonthMs.toFloat()).coerceIn(0.14f, 1f) else 0.08f
                        val isDec = m == Calendar.DECEMBER
                        val isPeak = m == peakMonthIdx
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((56f * barFraction).dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(
                                        when {
                                            isDec -> Color(0xFFFF5252)
                                            isPeak -> Color(0xFFFFD54F)
                                            ms > 0L -> theme.primaryColor
                                            else -> theme.textColorSecondary.copy(alpha = 0.22f)
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = WRAPPED_MONTH_SHORT[m].take(1),
                                fontSize = 9.sp,
                                fontWeight = if (isDec || isPeak) FontWeight.ExtraBold else FontWeight.Normal,
                                color = if (isDec) Color(0xFFFF5252) else theme.textColorSecondary
                            )
                        }
                    }
                }
                Text(
                    text = "Corte anual: antes del ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} Dic ${summary.year} • Desde el ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} cuenta para ${summary.year + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
                    color = theme.textColorSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Button(
            onClick = onShareCardClick,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFFFD54F),
                contentColor = Color.Black
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Compartir mi Rio Wrapped ${summary.year}",
                fontWeight = FontWeight.ExtraBold,
                fontFamily = customization.fontFamily
            )
        }

        if (!shareFeedback.isNullOrBlank()) {
            Text(
                text = shareFeedback,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = customization.fontFamily),
                color = theme.primaryColor
            )
        }
    }
}

@Composable
private fun WrappedMiniStat(
    label: String,
    value: String,
    theme: PlayerThemeOption
) {
    val customization = theme.getCustomization()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFamily = customization.fontFamily
            ),
            color = theme.primaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = customization.fontFamily),
            color = theme.textColorSecondary
        )
    }
}

/**
 * Renders a crisp 1080x1350 PNG summary card of Rio Wrapped and opens Android's share sheet.
 */
private suspend fun shareRioWrappedCard(
    context: Context,
    summary: YearListeningSummary,
    userName: String,
    personaTitle: String,
    theme: PlayerThemeOption
): Boolean = withContext(Dispatchers.IO) {
    try {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    theme.surfaceColor.toArgb(),
                    theme.cardContainerColor.toArgb(),
                    theme.primaryColor.copy(alpha = 0.55f).toArgb()
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            color = theme.primaryColor.toArgb()
        }
        canvas.drawRoundRect(RectF(36f, 36f, width - 36f, height - 36f), 42f, 42f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 72f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#FFD54F")
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#CFD8DC")
            textSize = 36f
        }
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        canvas.drawText("RIO WRAPPED ${summary.year}", 84f, 150f, accentPaint)
        canvas.drawText(userName.take(24), 84f, 240f, titlePaint)
        canvas.drawText(personaTitle, 84f, 305f, subPaint)

        canvas.drawText("TIEMPO TOTAL ESCUCHADO", 84f, 430f, subPaint)
        canvas.drawText(formatWrappedDuration(summary.totalListenMs), 84f, 515f, titlePaint)

        val artist = summary.topArtistName ?: "—"
        canvas.drawText("ARTISTA #1: ${artist.take(26)}", 84f, 600f, accentPaint)

        canvas.drawText("TOP 5 CANCIONES", 84f, 705f, subPaint)
        var y = 775f
        val top5 = summary.topSongs.take(5)
        if (top5.isEmpty()) {
            canvas.drawText("Sin reproducciones antes del ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} Dic ${summary.year}", 84f, y, rowPaint)
        } else {
            top5.forEachIndexed { idx, entry ->
                val line = "${idx + 1}. ${entry.title.take(28)} — ${entry.artist.take(16)}"
                canvas.drawText(line, 84f, y, rowPaint)
                y += 74f
            }
        }

        canvas.drawText("Rio Player • Corte antes del ${ListeningStatsStore.WRAPPED_CUTOFF_DAY} Dic ${summary.year}", 84f, height - 96f, subPaint)

        val dir = File(context.cacheDir, "rio_wrapped").apply { if (!exists()) mkdirs() }
        val file = File(dir, "rio_wrapped_${summary.year}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "¡Mi Rio Wrapped ${summary.year} en Rio Player! 🎧✨")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "Compartir Rio Wrapped ${summary.year}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(chooser)
        }
        true
    } catch (_: Exception) {
        false
    }
}
