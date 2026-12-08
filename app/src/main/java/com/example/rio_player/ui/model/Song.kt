package com.example.rio_player.ui.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationSeconds: Int,
    val gradientColors: List<Color>,
    val folderPath: String = "/storage/emulated/0/Music",
    val folderName: String = "Música",
    val filePath: String = "",
    val isOnline: Boolean = false,
    val onlineUrl: String? = null,
    val streamUrl: String? = null,
    val artworkUrl: String? = null,
    val onlineSourceLabel: String? = null,
    val customCoverPath: String? = null,
    val dateAddedSeconds: Long = 0L
) {
    val isExternalOnlyOnline: Boolean
        get() = isOnline && streamUrl.isNullOrBlank()

    fun formatTime(seconds: Int): String {
        val safeSec = seconds.coerceAtLeast(0)
        val mins = safeSec / 60
        val secs = safeSec % 60
        return buildString(5) {
            if (mins < 10) append('0')
            append(mins)
            append(':')
            if (secs < 10) append('0')
            append(secs)
        }
    }
}

val sampleSongs = listOf(
    Song(
        id = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
        title = "Blinding Lights",
        artist = "The Weeknd",
        album = "After Hours",
        durationSeconds = 372,
        gradientColors = listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0)),
        folderPath = "/storage/emulated/0/Music",
        folderName = "Música"
    ),
    Song(
        id = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
        title = "Levitating",
        artist = "Dua Lipa",
        album = "Future Nostalgia",
        durationSeconds = 427,
        gradientColors = listOf(Color(0xFFFF416C), Color(0xFFFF4B2B)),
        folderPath = "/storage/emulated/0/Music",
        folderName = "Música"
    ),
    Song(
        id = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
        title = "As It Was",
        artist = "Harry Styles",
        album = "Harry's House",
        durationSeconds = 344,
        gradientColors = listOf(Color(0xFF00B4DB), Color(0xFF0083B0)),
        folderPath = "/storage/emulated/0/Download",
        folderName = "Download"
    ),
    Song(
        id = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
        title = "Save Your Tears",
        artist = "The Weeknd & Ariana Grande",
        album = "After Hours",
        durationSeconds = 502,
        gradientColors = listOf(Color(0xFFF7971E), Color(0xFFFFD200)),
        folderPath = "/storage/emulated/0/Download",
        folderName = "Download"
    ),
    Song(
        id = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3",
        title = "Midnight City",
        artist = "M83",
        album = "Hurry Up, We're Dreaming",
        durationSeconds = 533,
        gradientColors = listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
        folderPath = "/storage/emulated/0/Download",
        folderName = "Download"
    )
)
