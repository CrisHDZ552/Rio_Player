package com.example.rio_player.data

import androidx.compose.ui.graphics.Color
import com.example.rio_player.ui.components.resolveWrappedYearSummary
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
        val tsDecBeforeCutoff = wallMillisFor(2026, Calendar.DECEMBER, 5)

        // Song A listened 45s (3 x 15s), Song B listened 90s (6 x 15s)
        repeat(3) { idx ->
            store.recordListeningDelta(songA, 15_000L, incrementPlayCount = (idx == 0), nowWallMs = tsNov, forcePersist = false)
        }
        repeat(6) { idx ->
            store.recordListeningDelta(songB, 15_000L, incrementPlayCount = (idx == 0 || idx == 3), nowWallMs = tsDecBeforeCutoff, forcePersist = false)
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
    fun verifiesDecember7thCutoffRuleForWrappedYears() {
        val statsFile = File(tempFolder.root, "stats_cutoff.json")
        val store = ListeningStatsStore(statsFile, asyncDiskWrite = false)

        val songBefore = testSong("content://audio/1", "Cancion De Antes")
        val songAfter = testSong("content://audio/2", "Cancion De Despues")

        val tsDec6 = wallMillisFor(2026, Calendar.DECEMBER, 6)
        val tsDec7 = wallMillisFor(2026, Calendar.DECEMBER, 7)

        // Dec 6 -> counts toward 2026 (4 x 15s = 60s)
        repeat(4) { idx ->
            store.recordListeningDelta(songBefore, 15_000L, incrementPlayCount = (idx == 0), nowWallMs = tsDec6)
        }
        // Dec 7 -> counts toward 2027 (8 x 15s = 120s)
        repeat(8) { idx ->
            store.recordListeningDelta(songAfter, 15_000L, incrementPlayCount = (idx == 0), nowWallMs = tsDec7)
        }
        store.flushToDisk()

        // Reload from disk to verify both wrapped buckets and real calendar December stats persist cleanly
        val reloaded = ListeningStatsStore(statsFile, asyncDiskWrite = false)
        val snap = reloaded.snapshot.value
        val summary2026 = resolveWrappedYearSummary(snap, 2026)
        val summary2027 = resolveWrappedYearSummary(snap, 2027)

        assertEquals(60_000L, summary2026.totalListenMs)
        assertEquals(1, summary2026.topSongs.size)
        assertEquals("Cancion De Antes", summary2026.topSongs[0].title)

        assertEquals(120_000L, summary2027.totalListenMs)
        assertEquals(1, summary2027.topSongs.size)
        assertEquals("Cancion De Despues", summary2027.topSongs[0].title)

        // Real calendar December listening (Dec 1..31) still accumulates both for December 2026 achievements
        assertEquals(180_000L, snap.calendarDecemberListenMs[2026])
        assertEquals(180_000L, RioAchievementsManager.getDecemberListenMs(snap, 2026))
        // Next year's December must remain 0 so Dec 7..31 of 2026 never leaks into Dec 2027
        assertEquals(0L, RioAchievementsManager.getDecemberListenMs(snap, 2027))
    }

    @Test
    fun migratesLegacyV1PostDec7ListeningIntoCalendarDecemberAndUnlocksChristmasAchievement() {
        val statsFile = File(tempFolder.root, "stats_legacy_dec7.json")
        val tsDec5 = wallMillisFor(2026, Calendar.DECEMBER, 5)
        val tsDec7 = wallMillisFor(2026, Calendar.DECEMBER, 7)

        // Legacy v1 JSON saved before calendarDecemberListenMs existed:
        // 2 min recorded Dec 5 in 2026 bucket + 61 min recorded Dec 7 in 2027 wrapped rollover bucket.
        val legacyJson = """
            {
              "schemaVersion": 1,
              "updatedAtMs": $tsDec7,
              "allTimeSongs": [
                {"songId":"s1","title":"Song Dec 5","artist":"Art","album":"Alb","folderName":"Music","filePath":"","durationSeconds":180,"totalListenMs":120000,"playCount":1,"lastPlayedAtMs":$tsDec5},
                {"songId":"s2","title":"Song Dec 7","artist":"Art","album":"Alb","folderName":"Music","filePath":"","durationSeconds":200,"totalListenMs":3660000,"playCount":18,"lastPlayedAtMs":$tsDec7}
              ],
              "years": {
                "2026": {
                  "monthlyListenMs": [0,0,0,0,0,0,0,0,0,0,0,120000],
                  "songs": [
                    {"songId":"s1","title":"Song Dec 5","artist":"Art","album":"Alb","folderName":"Music","filePath":"","durationSeconds":180,"totalListenMs":120000,"playCount":1,"lastPlayedAtMs":$tsDec5}
                  ]
                },
                "2027": {
                  "monthlyListenMs": [0,0,0,0,0,0,0,0,0,0,0,3660000],
                  "songs": [
                    {"songId":"s2","title":"Song Dec 7","artist":"Art","album":"Alb","folderName":"Music","filePath":"","durationSeconds":200,"totalListenMs":3660000,"playCount":18,"lastPlayedAtMs":$tsDec7}
                  ]
                }
              }
            }
        """.trimIndent()
        statsFile.writeText(legacyJson, Charsets.UTF_8)

        val store = ListeningStatsStore(statsFile, asyncDiskWrite = false)
        val snap = store.snapshot.value

        assertEquals(3_780_000L, snap.calendarDecemberListenMs[2026])
        assertEquals(3_780_000L, RioAchievementsManager.getDecemberListenMs(snap, 2026))
        assertEquals(0L, RioAchievementsManager.getDecemberListenMs(snap, 2027))

        val christmasProgress = RioAchievementsManager.evaluateAll(
            snapshot = snap,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            year = 2026
        ).first { it.achievement == RioAchievementId.DECEMBER_LISTENER_1H }
        assertTrue(christmasProgress.isUnlocked)
        assertTrue(christmasProgress.isClaimableNow)

        // Flush repaired calendarDecemberListenMs to disk and confirm persistence on reload
        store.flushToDisk()
        val reloadedSnap = ListeningStatsStore(statsFile, asyncDiskWrite = false).snapshot.value
        assertEquals(3_780_000L, RioAchievementsManager.getDecemberListenMs(reloadedSnap, 2026))
        assertEquals(0L, RioAchievementsManager.getDecemberListenMs(reloadedSnap, 2027))
    }

    @Test
    fun selfHealsMisattributedPostDec7CalendarDecemberKeyOnReload() {
        val statsFile = File(tempFolder.root, "stats_misattributed_dec7.json")
        val tsDec5 = wallMillisFor(2026, Calendar.DECEMBER, 5)
        val tsDec7 = wallMillisFor(2026, Calendar.DECEMBER, 7)

        val brokenMigratedJson = """
            {
              "schemaVersion": 1,
              "updatedAtMs": $tsDec7,
              "allTimeSongs": [],
              "years": {
                "2026": {
                  "monthlyListenMs": [0,0,0,0,0,0,0,0,0,0,0,120000],
                  "songs": [
                    {"songId":"s1","title":"Song Dec 5","artist":"Art","album":"Alb","folderName":"Music","filePath":"","durationSeconds":180,"totalListenMs":120000,"playCount":1,"lastPlayedAtMs":$tsDec5}
                  ]
                },
                "2027": {
                  "monthlyListenMs": [0,0,0,0,0,0,0,0,0,0,0,3660000],
                  "songs": [
                    {"songId":"s2","title":"Song Dec 7","artist":"Art","album":"Alb","folderName":"Music","filePath":"","durationSeconds":200,"totalListenMs":3660000,"playCount":18,"lastPlayedAtMs":$tsDec7}
                  ]
                }
              },
              "calendarDecemberListenMs": {"2026": 120000, "2027": 3660000}
            }
        """.trimIndent()
        statsFile.writeText(brokenMigratedJson, Charsets.UTF_8)

        val store = ListeningStatsStore(statsFile, asyncDiskWrite = false)
        val snap = store.snapshot.value

        assertEquals(3_780_000L, RioAchievementsManager.getDecemberListenMs(snap, 2026))
        assertEquals(0L, RioAchievementsManager.getDecemberListenMs(snap, 2027))
    }

    @Test
    fun wrappedSummaryFor2026NeverLeaksPostDec7OrAllTimeSongs() {
        val statsFile = File(tempFolder.root, "stats_no_leak.json")
        val store = ListeningStatsStore(statsFile, asyncDiskWrite = false)
        val songAfterCutoff = testSong("content://audio/2027", "Solo Para 2027")
        val tsDec7 = wallMillisFor(2026, Calendar.DECEMBER, 7)

        repeat(4) { idx ->
            store.recordListeningDelta(songAfterCutoff, 15_000L, incrementPlayCount = (idx == 0), nowWallMs = tsDec7)
        }
        store.flushToDisk()

        val snap = ListeningStatsStore(statsFile, asyncDiskWrite = false).snapshot.value
        val summary2026 = resolveWrappedYearSummary(snap, 2026)
        val summary2027 = resolveWrappedYearSummary(snap, 2027)

        assertEquals(2026, summary2026.year)
        assertEquals(0L, summary2026.totalListenMs)
        assertEquals(0, summary2026.totalPlays)
        assertTrue(summary2026.topSongs.isEmpty())

        assertEquals(2027, summary2027.year)
        assertEquals(60_000L, summary2027.totalListenMs)
        assertEquals(1, summary2027.topSongs.size)
        assertEquals("Solo Para 2027", summary2027.topSongs[0].title)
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
