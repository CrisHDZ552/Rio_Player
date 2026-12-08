package com.example.rio_player.ui.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class MusicFolder(
    val id: String,
    val name: String,
    val path: String,
    val songCount: Int,
    val sizeMb: Double,
    val iconColor: Color
)

@Immutable
data class Playlist(
    val id: String,
    val name: String,
    val description: String,
    val songCount: Int,
    val gradientColors: List<Color>,
    val songIds: List<String> = emptyList(),
    val coverImagePath: String? = null,
    val onlineSongCount: Int = 0,
    val isSmart: Boolean = false
) {
    val hasOnlineSongs: Boolean get() = onlineSongCount > 0
}

val sampleFolders = listOf(
    MusicFolder("f1", "Música", "/storage/emulated/0/Music", 24, 185.4, Color(0xFF8E2DE2)),
    MusicFolder("f2", "Descargas", "/storage/emulated/0/Download", 12, 94.2, Color(0xFFFF416C)),
    MusicFolder("f3", "WhatsApp Audio", "/storage/emulated/0/Android/media/com.whatsapp/Audio", 45, 120.8, Color(0xFF00B4DB)),
    MusicFolder("f4", "Álbumes Locales", "/storage/emulated/0/Music/Albums", 8, 310.0, Color(0xFFF7971E)),
    MusicFolder("f5", "Telegram Audio", "/storage/emulated/0/Telegram/Audio", 19, 142.5, Color(0xFF11998E))
)

val samplePlaylists = listOf(
    Playlist("p1", "Mis Favoritas 💖", "Canciones que más escuchas", 28, listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0))),
    Playlist("p2", "Éxitos del Pop ⚡", "Top 50 Pop Internacional", 50, listOf(Color(0xFFFF416C), Color(0xFFFF4B2B))),
    Playlist("p3", "Chill & Relax ☕", "Para estudiar o descansar", 35, listOf(Color(0xFF00B4DB), Color(0xFF0083B0))),
    Playlist("p4", "Gym & Entrenamiento 🏋️‍♂️", "Energía al máximo", 42, listOf(Color(0xFFF7971E), Color(0xFFFFD200))),
    Playlist("p5", "Noches Urbanas 🌙", "Sintetizadores y Beats", 18, listOf(Color(0xFF11998E), Color(0xFF38EF7D)))
)

enum class SongSortMode(
    val label: String,
    val iconText: String,
    val snackbarText: String
) {
    ALPHABETICAL("Orden Alfabético (A-Z)", "🔤", "🔤 Orden Alfabético (A - Z) Activado"),
    REVERSE_ALPHABETICAL("Orden Invertido (Z-A)", "🔠", "🔠 Orden Invertido (Z - A) Activado"),
    RANDOM_SHUFFLE("Orden al Azar 🎲", "🎲", "🎲 Orden al Azar (Aleatorio) Activado"),
    MYSTERY("Orden Misterioso ❓", "❓", "❓ Orden Misterioso (Canciones Sorpresa) Activado");

    fun next(includeMystery: Boolean = true): SongSortMode {
        val available = if (includeMystery) entries else entries.filter { it != MYSTERY }
        val idx = available.indexOf(this)
        return if (idx < 0) ALPHABETICAL else available[(idx + 1) % available.size]
    }
}

enum class ShuffleMode(
    val label: String,
    val badgeText: String
) {
    OFF("Orden normal", "Normal"),
    SHUFFLE("Modo Aleatorio", "Aleatorio"),
    MYSTERY("Modo Misterio", "Misterio");

    fun next(includeMystery: Boolean = true): ShuffleMode {
        val available = if (includeMystery) entries else entries.filter { it != MYSTERY }
        val idx = available.indexOf(this)
        return if (idx < 0) OFF else available[(idx + 1) % available.size]
    }
}
