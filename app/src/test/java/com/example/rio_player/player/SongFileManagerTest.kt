package com.example.rio_player.player

import androidx.compose.ui.graphics.Color
import com.example.rio_player.ui.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongFileManagerTest {

    @Test
    fun sanitizeFileBaseNameRemovesIllegalCharactersAndCollapsesSpaces() {
        assertEquals(
            "Elvis Presley - Always On My Mind",
            SongFileManager.sanitizeFileBaseName("  Elvis Presley - Always On My Mind  ")
        )
        assertEquals(
            "Mi Cancion 2026",
            SongFileManager.sanitizeFileBaseName("Mi/Cancion:*?\"<>|   2026...")
        )
        assertEquals(
            "AC DC - Back In Black",
            SongFileManager.sanitizeFileBaseName("AC/DC - Back In Black?")
        )
        assertEquals("", SongFileManager.sanitizeFileBaseName("///:::...   "))
    }

    @Test
    fun sanitizeFileBaseNameEnforcesMaxLength() {
        val longName = "a".repeat(150)
        assertEquals(100, SongFileManager.sanitizeFileBaseName(longName).length)
    }

    @Test
    fun isLocalAudioSongRejectsHttpAndDefaultEntries() {
        val remoteSong = Song(
            id = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            title = "Demo",
            artist = "Artist",
            album = "Album",
            durationSeconds = 180,
            gradientColors = listOf(Color.Cyan, Color.Blue)
        )
        val defaultSong = remoteSong.copy(id = "default")

        assertFalse(SongFileManager.isLocalAudioSong(remoteSong))
        assertFalse(SongFileManager.isLocalAudioSong(defaultSong))
    }

    @Test
    fun sanitizePreservesSpanishAccentsAndParentheses() {
        assertEquals(
            "Canción de Otoño (En Vivo)",
            SongFileManager.sanitizeFileBaseName("Canción de Otoño (En Vivo)")
        )
        assertTrue(SongFileManager.sanitizeFileBaseName("PEPE").isNotBlank())
    }
}
