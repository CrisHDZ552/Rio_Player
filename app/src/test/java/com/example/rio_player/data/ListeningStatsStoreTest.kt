package com.example.rio_player.data

import androidx.compose.ui.graphics.Color
import com.example.rio_player.ui.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Calendar

class ListeningStatsStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun testSong(id: String, title: String, artist: String = "Artista"): Song {
        return Song(
            id = id,
            title = title,
            artist = artist,
            album = "Álbum",
            durationSeconds = 210,
            gradientColors = listOf(Color.Cyan, Color.Blue),
            folderPath = "/storage/emulated/0/Music",
            folderName = "Music",
            filePath = "/storage/emulated/0/Music/$title.mp3"
        )
    }

    private fun wallMillisFor(year: Int, monthZeroBased: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun accumulatesListeningTimeRanksTopSongsAndPersistsAcrossReload() {
        val statsFile = File(tempFolder.root, "stats.json")
        val store = ListeningStatsStore(statsFile, asyncDiskWrite = false)

        val songA = testSong("content://audio/1", "PEPE", "Elvis Presley")
        val songB = testSong("content://audio/2", "Always On My Mind", "Elvis Presley")
        val tsNov = wallMillisFor(2026, Calendar.NOVEMBER, 15)
        val tsDec = wallMillisFor(2026, Calendar.DECEMBER, 20)

        // Song A listened 45s (3 x 15s), Song B listened 90s (6 x 15s)
        repeat(3) { idx ->
            store.recordListeningDelta(songA, 15_000L, incrementPlayCount = (idx == 0), nowWallMs = tsNov, forcePersist = false)
        }
        repeat(6) { idx ->
            store.recordListeningDelta(songB, 15_000L, incrementPlayCount = (idx == 0 || idx == 3), nowWallMs = tsDec, forcePersist = false)
        }
        store.flushToDisk()

        // Reload fresh instance from disk to verify persistence in app data
        val reloaded = ListeningStatsStore(statsFile, asyncDiskWrite = false)
        val snap = reloaded.snapshot.value

        assertEquals(135_000L, snap.allTimeTotalListenMs)
        assertEquals(3, snap.allTimeTotalPlays)
        assertEquals(2, snap.allTimeTopSongs.size)
        assertEquals(songB.id, snap.allTimeTopSongs[0].songId)
        assertEquals(90_000L, snap.allTimeTopSongs[0].totalListenMs)
        assertEquals(songA.id, snap.allTimeTopSongs[1].songId)
        assertEquals(45_000L, snap.allTimeTopSongs[1].totalListenMs)

        val summary2026 = snap.yearSummaries[2026]!!
        assertEquals(135_000L, summary2026.totalListenMs)
        assertEquals(Calendar.DECEMBER, summary2026.peakMonthIndex)
        assertEquals(45_000L, summary2026.monthlyListenMs[Calendar.NOVEMBER])
        assertEquals(90_000L, summary2026.monthlyListenMs[Calendar.DECEMBER])
        assertEquals("Elvis Presley", summary2026.topArtistName)
    }

    @Test
    fun renameMigratesMetadataWithoutLosingAccumulatedTime() {
        val statsFile = File(tempFolder.root, "stats_rename.json")
        val store = ListeningStatsStore(statsFile, asyncDiskWrite = false)

        val song = testSong("content://audio/99", "Nombre Viejo")
        store.recordListeningDelta(song, 12_000L, incrementPlayCount = true, forcePersist = true)

        store.updateSongMetadataOnRename(
            oldSongId = "content://audio/99",
            newSongId = "content://audio/99",
            newTitle = "Nombre Nuevo",
            newFilePath = "/storage/emulated/0/Music/Nombre Nuevo.mp3"
        )

        val reloaded = ListeningStatsStore(statsFile, asyncDiskWrite = false)
        val top = reloaded.snapshot.value.allTimeTopSongs.first()
        assertEquals("Nombre Nuevo", top.title)
        assertEquals(12_000L, top.totalListenMs)
        assertEquals(1, top.playCount)
    }

    @Test
    fun formatsDurationsClearlyInSpanish() {
        assertEquals("42 s", ListeningStatsStore.formatListenDuration(42_000L))
        assertEquals("5 min 10 s", ListeningStatsStore.formatListenDuration(310_000L))
        assertEquals("2 h 15 min", ListeningStatsStore.formatListenDuration((2 * 3600 + 15 * 60) * 1000L))
        assertTrue(ListeningStatsStore.formatCompactDuration(7_500_000L).contains("h"))
    }
}
