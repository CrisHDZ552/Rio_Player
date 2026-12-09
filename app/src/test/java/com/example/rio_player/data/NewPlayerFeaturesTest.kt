package com.example.rio_player.data

import androidx.compose.ui.graphics.Color
import com.example.rio_player.player.ShakeGestureManager
import com.example.rio_player.player.ShakeSensitivity
import com.example.rio_player.ui.components.isRioWrappedDecemberActive
import com.example.rio_player.ui.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Calendar

class NewPlayerFeaturesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun parsesSyncedLrcMultiTimestampsAndFindsActiveLine() {
        val raw = """
            [ti:Test Song]
            [ar:Rio Artist]
            [00:05.00] Primera linea
            [00:12.50][00:30.00] Coro repetido
            [00:20.25] Segunda linea
        """.trimIndent()

        val lines = LyricsStore.parseLrc(raw)
        assertEquals(4, lines.size)
        assertEquals(5_000L, lines[0].timeMs)
        assertEquals("Primera linea", lines[0].text)
        assertEquals(12_500L, lines[1].timeMs)
        assertEquals("Coro repetido", lines[1].text)
        assertEquals(20_250L, lines[2].timeMs)
        assertEquals(30_000L, lines[3].timeMs)

        assertEquals(-1, LyricsStore.findActiveLineIndex(lines, 1_000L))
        assertEquals(0, LyricsStore.findActiveLineIndex(lines, 5_000L))
        assertEquals(0, LyricsStore.findActiveLineIndex(lines, 12_499L))
        assertEquals(1, LyricsStore.findActiveLineIndex(lines, 15_000L))
        assertEquals(3, LyricsStore.findActiveLineIndex(lines, 45_000L))

        val serialized = LyricsStore.serializeToLrc(lines, title = "Test Song", artist = "Rio Artist")
        val reparsed = LyricsStore.parseLrc(serialized)
        assertEquals(lines, reparsed)

        val shifted = LyricsStore.shiftTimestamps(lines, -6_000L)
        assertEquals(0L, shifted[0].timeMs)
        assertEquals(6_500L, shifted[1].timeMs)
    }

    @Test
    fun parsesPlainLyricsWhenNoTimestampsPresent() {
        val raw = "Verso uno\n\nVerso dos\nVerso tres"
        val lines = LyricsStore.parseLrc(raw)
        assertEquals(3, lines.size)
        assertTrue(lines.none { it.isSynced })
        assertEquals(-1, LyricsStore.findActiveLineIndex(lines, 10_000L))
    }

    @Test
    fun activatesRioWrappedOnlyInDecemberUnlessAdminOverride() {
        val decCal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 7) }
        val julCal = Calendar.getInstance().apply { set(2026, Calendar.JULY, 15) }

        assertTrue(isRioWrappedDecemberActive(calendar = decCal, adminSeasonalOverride = false))
        assertFalse(isRioWrappedDecemberActive(calendar = julCal, adminSeasonalOverride = false))
        assertTrue(isRioWrappedDecemberActive(calendar = julCal, adminSeasonalOverride = true))
    }

    @Test
    fun evaluatesDecemberListeningAchievementThresholdsAccurately() {
        val monthlyUnder = LongArray(12).apply { this[Calendar.DECEMBER] = 59L * 60_000L }
        val snapshotUnder = ListeningStatsSnapshot(
            allTimeTotalListenMs = 59L * 60_000L,
            yearSummaries = mapOf(
                2026 to YearListeningSummary(
                    year = 2026,
                    totalListenMs = 59L * 60_000L,
                    totalPlays = 18,
                    uniqueSongsCount = 9,
                    topSongs = emptyList(),
                    monthlyListenMs = monthlyUnder,
                    topArtistName = "Artist",
                    topArtistListenMs = 30L * 60_000L
                )
            )
        )
        val underProgress = RioAchievementsManager.evaluateAll(
            snapshot = snapshotUnder,
            playlistsCount = 1,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            year = 2026
        ).first { it.achievement == RioAchievementId.DECEMBER_LISTENER_1H }
        assertFalse(underProgress.isUnlocked)
        assertTrue(underProgress.progressFraction > 0.95f)

        val monthlyUnlocked = LongArray(12).apply { this[Calendar.DECEMBER] = 75L * 60_000L }
        val snapshotUnlocked = snapshotUnder.copy(
            allTimeTotalListenMs = 75L * 60_000L,
            yearSummaries = mapOf(
                2026 to snapshotUnder.yearSummaries[2026]!!.copy(
                    totalListenMs = 75L * 60_000L,
                    monthlyListenMs = monthlyUnlocked
                )
            )
        )
        val unlockedList = RioAchievementsManager.evaluateAll(
            snapshot = snapshotUnlocked,
            playlistsCount = 4,
            customLyricsCount = 2,
            state = RioAchievementsState(),
            year = 2026
        )
        assertTrue(unlockedList.first { it.achievement == RioAchievementId.DECEMBER_LISTENER_1H }.isUnlocked)
        assertTrue(unlockedList.first { it.achievement == RioAchievementId.CUSTOM_LYRICS_CREATOR }.isUnlocked)
        assertTrue(unlockedList.first { it.achievement == RioAchievementId.PLAYLIST_ARCHITECT }.isUnlocked)
        assertFalse(unlockedList.first { it.achievement == RioAchievementId.DECEMBER_MARATHON_5H }.isUnlocked)

        // Synthetic snapshot without calendarDecemberListenMs combining Dec 1..6 (2026) + Dec 7..31 rollover (2027)
        val dec7Cal = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 7, 15, 0, 0) }
        val rolloverSnapshot = ListeningStatsSnapshot(
            allTimeTotalListenMs = 63L * 60_000L,
            yearSummaries = mapOf(
                2026 to YearListeningSummary(
                    year = 2026,
                    totalListenMs = 2L * 60_000L,
                    totalPlays = 1,
                    uniqueSongsCount = 1,
                    topSongs = emptyList(),
                    monthlyListenMs = LongArray(12).apply { this[Calendar.DECEMBER] = 2L * 60_000L },
                    topArtistName = "Artist",
                    topArtistListenMs = 2L * 60_000L
                ),
                2027 to YearListeningSummary(
                    year = 2027,
                    totalListenMs = 61L * 60_000L,
                    totalPlays = 20,
                    uniqueSongsCount = 10,
                    topSongs = listOf(
                        SongListeningEntry("s2", "Track", "Art", "Alb", "Music", "", 200, 61L * 60_000L, 20, dec7Cal.timeInMillis)
                    ),
                    monthlyListenMs = LongArray(12).apply { this[Calendar.DECEMBER] = 61L * 60_000L },
                    topArtistName = "Art",
                    topArtistListenMs = 61L * 60_000L
                )
            )
        )
        assertEquals(63L * 60_000L, RioAchievementsManager.getDecemberListenMs(rolloverSnapshot, 2026))
        val rolloverChristmas = RioAchievementsManager.evaluateAll(
            snapshot = rolloverSnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            year = 2026
        ).first { it.achievement == RioAchievementId.DECEMBER_LISTENER_1H }
        assertTrue(rolloverChristmas.isUnlocked)
    }

    @Test
    fun buildsSmartPlaylistsCorrectlyFromLibraryAndStats() {
        val grad = listOf(Color(0xFF000000), Color(0xFFFFFFFF))
        val s1 = Song("s1", "Old Hit", "Art1", "Alb", 150, grad, dateAddedSeconds = 100L)
        val s2 = Song("s2", "Fresh Long Epic", "Art2", "Alb", 310, grad, dateAddedSeconds = 500L)
        val s3 = Song("s3", "Never Played Short", "Art3", "Alb", 120, grad, dateAddedSeconds = 300L)
        val online = Song("on1", "Online Track", "Net", "Cloud", 200, grad, isOnline = true, streamUrl = "https://a/b.mp3")

        val stats = ListeningStatsSnapshot(
            allTimeTopSongs = listOf(
                SongListeningEntry("s1", "Old Hit", "Art1", "Alb", "Music", "", 150, 900_000L, 6, 1_000L),
                SongListeningEntry("s2", "Fresh Long Epic", "Art2", "Alb", "Music", "", 310, 300_000L, 1, 2_000L)
            )
        )

        val smarts = SmartPlaylistEngine.buildSmartPlaylists(
            librarySongs = listOf(s1, s2, s3),
            statsSnapshot = stats,
            onlineSongs = listOf(online)
        )

        assertTrue(smarts.all { it.isSmart })
        val mostPlayed = smarts.first { it.id == SmartPlaylistEngine.SMART_MOST_PLAYED }
        assertEquals(listOf("s1", "s2"), mostPlayed.songIds)

        val recent = smarts.first { it.id == SmartPlaylistEngine.SMART_RECENTLY_ADDED }
        assertEquals(listOf("s2", "s3", "s1"), recent.songIds)

        val neverPlayed = smarts.first { it.id == SmartPlaylistEngine.SMART_NEVER_PLAYED }
        assertEquals(listOf("s3"), neverPlayed.songIds)

        val quick = smarts.first { it.id == SmartPlaylistEngine.SMART_QUICK_TRACKS }
        assertEquals(listOf("s3", "s1"), quick.songIds)

        val long = smarts.first { it.id == SmartPlaylistEngine.SMART_LONG_JOURNEY }
        assertEquals(listOf("s2"), long.songIds)

        val onlineMix = smarts.first { it.id == SmartPlaylistEngine.SMART_ONLINE_MIX }
        assertEquals(listOf("on1"), onlineMix.songIds)
        assertTrue(onlineMix.hasOnlineSongs)
    }

    @Test
    fun validatesShakeDetectorForceAndCooldown() {
        val restG = ShakeGestureManager.computeGForce(0f, 9.81f, 0f)
        assertTrue(restG in 0.98f..1.02f)
        assertFalse(ShakeGestureManager.shouldTriggerShake(restG, ShakeSensitivity.LOW, 5000L, 0L))

        val sharpShakeG = ShakeGestureManager.computeGForce(22f, 18f, 5f)
        assertTrue(sharpShakeG > ShakeSensitivity.MEDIUM.gForceThreshold)
        assertTrue(ShakeGestureManager.shouldTriggerShake(sharpShakeG, ShakeSensitivity.MEDIUM, 5000L, 0L))
        // Within cooldown window should be suppressed
        assertFalse(ShakeGestureManager.shouldTriggerShake(sharpShakeG, ShakeSensitivity.MEDIUM, 5500L, 5000L))
        // After cooldown window should trigger again
        assertTrue(ShakeGestureManager.shouldTriggerShake(sharpShakeG, ShakeSensitivity.MEDIUM, 6500L, 5000L))
    }

    @Test
    fun persistsAndAppliesSongMetadataOverrides() {
        val file = File(tempFolder.root, "overrides.json")
        val cover = File(tempFolder.root, "cover.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val savedMap = mapOf(
            "content://audio/42" to SongMetadataOverride(
                songId = "content://audio/42",
                title = "Edited Title",
                artist = "Edited Artist",
                album = "Edited Album",
                customCoverPath = cover.absolutePath
            )
        )
        SongMetadataOverrideStore.saveMapToFile(file, savedMap)
        val reloaded = SongMetadataOverrideStore.loadMapFromFile(file)
        assertEquals(1, reloaded.size)

        val original = Song("content://audio/42", "Old", "Old Art", "Old Alb", 200, listOf(Color.Black, Color.White))
        val applied = SongMetadataOverrideStore.applyOverrideToSong(original, reloaded["content://audio/42"])
        assertEquals("Edited Title", applied.title)
        assertEquals("Edited Artist", applied.artist)
        assertEquals("Edited Album", applied.album)
        assertEquals(cover.absolutePath, applied.customCoverPath)
    }

    @Test
    fun unlocksSpecialChristmasThemeViaDecemberAchievementWithoutBeingDev() {
        val theme = com.example.rio_player.ui.model.PlayerThemeOption.CHRISTMAS_NOEL
        assertTrue(theme.isSpecialTheme)
        assertEquals("SEASONAL", theme.themeCategory)
        assertEquals(null, theme.requiredPassword)
        assertFalse(theme.requiresAds)
        assertEquals(RioAchievementId.DECEMBER_LISTENER_1H.name, theme.requiredAchievementId)
        assertEquals(theme, RioAchievementId.DECEMBER_LISTENER_1H.rewardTheme)

        // Locked before claiming December achievement
        assertFalse(theme.isUnlocked(unlockedDevThemes = emptySet(), isTempAdminUnlocked = false, claimedAchievementIds = emptySet()))
        // Unlocked once December achievement is claimed
        assertTrue(
            theme.isUnlocked(
                unlockedDevThemes = emptySet(),
                isTempAdminUnlocked = false,
                claimedAchievementIds = setOf(RioAchievementId.DECEMBER_LISTENER_1H.name)
            )
        )
    }

    @Test
    fun triggersSteamPopupOnlyOncePerNewlyUnlockedAchievement() {
        val monthly = LongArray(12).apply { this[Calendar.DECEMBER] = 65L * 60_000L }
        val snap = ListeningStatsSnapshot(
            allTimeTotalListenMs = 65L * 60_000L,
            yearSummaries = mapOf(
                2026 to YearListeningSummary(
                    year = 2026,
                    totalListenMs = 65L * 60_000L,
                    totalPlays = 20,
                    uniqueSongsCount = 10,
                    topSongs = emptyList(),
                    monthlyListenMs = monthly,
                    topArtistName = "Artist",
                    topArtistListenMs = 40L * 60_000L
                )
            )
        )
        val evaluated = RioAchievementsManager.evaluateAll(
            snapshot = snap,
            playlistsCount = 3,
            customLyricsCount = 1,
            state = RioAchievementsState(),
            year = 2026
        )

        val firstPass = RioAchievementsManager.findNewlyUnlockedToNotify(evaluated, notifiedIds = emptySet())
        assertEquals(
            listOf(
                RioAchievementId.DECEMBER_LISTENER_1H,
                RioAchievementId.CUSTOM_LYRICS_CREATOR,
                RioAchievementId.PLAYLIST_ARCHITECT
            ),
            firstPass
        )

        // Already notified achievements must NOT fire popup again
        val secondPass = RioAchievementsManager.findNewlyUnlockedToNotify(
            evaluated,
            notifiedIds = firstPass.map { it.name }.toSet()
        )
        assertTrue(secondPass.isEmpty())
    }

    @Test
    fun rpgLevelScaleUnlocksNutriaAtLevel5CustomAvatarAtLevel10AndRetro64PlusMichGreenAtLevel15() {
        // Everyone starts cleanly at Level 1 with 0 XP until achievements are claimed
        val lvl1 = RioAchievementsManager.computeRpgProgress(claimedBonusXp = 0L)
        assertEquals(1, lvl1.level)
        assertEquals(0L, lvl1.totalXp)
        assertEquals("Oyente Novato", lvl1.rankTitle)
        assertFalse(lvl1.isNutriaIconUnlocked)
        assertFalse(lvl1.isCustomAvatarPhotoUnlocked)
        assertFalse(lvl1.isMichGreenIconUnlocked)
        assertFalse(lvl1.isRetro64ThemeUnlocked)

        // Retro 64-Bit is a Special Level 15 RPG unlock!
        val retro64 = com.example.rio_player.ui.model.PlayerThemeOption.NINTENDO_64
        assertFalse(retro64.requiresAds)
        assertEquals(15, retro64.requiredRpgLevel)
        assertFalse(retro64.isUnlocked(currentRpgLevel = 1))
        assertFalse(retro64.isUnlocked(currentRpgLevel = 5))
        assertFalse(retro64.isUnlocked(currentRpgLevel = 10))
        assertTrue(retro64.isUnlocked(currentRpgLevel = 15))

        // 450 XP from achievements -> Level 4 (Nutria River still locked)
        val lvl4 = RioAchievementsManager.computeRpgProgress(claimedBonusXp = 450L)
        assertEquals(4, lvl4.level)
        assertFalse(lvl4.isNutriaIconUnlocked)
        assertFalse(lvl4.isCustomAvatarPhotoUnlocked)

        // 700 XP strictly from claimed achievements -> Level 5 (Guardián Nutria) -> Nutria River icon unlocked!
        val lvl5 = RioAchievementsManager.computeRpgProgress(claimedBonusXp = 700L)
        assertEquals(5, lvl5.level)
        assertTrue(lvl5.isNutriaIconUnlocked)
        assertFalse(lvl5.isCustomAvatarPhotoUnlocked)
        assertFalse(lvl5.isMichGreenIconUnlocked)
        assertEquals("Guardián Nutria", lvl5.rankTitle)

        // 3,200 XP -> Level 10 (Artista Personalizado) -> Custom Avatar Photo/GIF unlocked!
        val lvl10 = RioAchievementsManager.computeRpgProgress(claimedBonusXp = 3_200L)
        assertEquals(10, lvl10.level)
        assertTrue(lvl10.isNutriaIconUnlocked)
        assertTrue(lvl10.isCustomAvatarPhotoUnlocked)
        assertFalse(lvl10.isMichGreenIconUnlocked)
        assertFalse(lvl10.isRetro64ThemeUnlocked)

        // 8,200 XP -> Level 15 (Leyenda Rio Player) -> Retro 64-Bit + MichX Green icon unlocked!
        val lvl15 = RioAchievementsManager.computeRpgProgress(claimedBonusXp = 8_200L)
        assertEquals(15, lvl15.level)
        assertTrue(lvl15.isNutriaIconUnlocked)
        assertTrue(lvl15.isCustomAvatarPhotoUnlocked)
        assertTrue(lvl15.isMichGreenIconUnlocked)
        assertTrue(lvl15.isRetro64ThemeUnlocked)

        // Level-gated pacing: at Level 1, even with maxed stats, only Nv.1 achievements are claimable,
        // and claiming ALL Nv.1 achievements moves to Level 2 (never skipping straight to Level 5!)
        val maxedSnapshot = ListeningStatsSnapshot(allTimeTotalListenMs = 250L * 60L * 60_000L)
        val level1Eval = RioAchievementsManager.evaluateAll(
            snapshot = maxedSnapshot,
            playlistsCount = 12,
            customLyricsCount = 10,
            state = RioAchievementsState(),
            favoritesCount = 40,
            year = 2026
        )
        val claimableAtLv1 = level1Eval.filter { it.isClaimableNow }
        assertTrue(claimableAtLv1.isNotEmpty())
        assertTrue(claimableAtLv1.all { it.achievement.requiredLevel == 1 })
        assertFalse(level1Eval.first { it.achievement == RioAchievementId.ALL_TIME_10H }.isClaimableNow)

        // Verify tier-by-tier progression WITHOUT December achievements reaches Level 5 and Level 10 cleanly
        var simulatedXp = 0L
        val nonDecAchievements = RioAchievementId.entries.filterNot {
            it == RioAchievementId.DECEMBER_LISTENER_1H || it == RioAchievementId.DECEMBER_MARATHON_5H
        }
        for (tierLevel in 1..9) {
            val currentLvl = RioAchievementsManager.computeRpgProgress(simulatedXp).level
            assertTrue("Expected progressive level at tier $tierLevel", currentLvl >= tierLevel)
            simulatedXp += nonDecAchievements.filter { it.requiredLevel == tierLevel }.sumOf { it.rewardXp.toLong() }
        }
        assertTrue(RioAchievementsManager.computeRpgProgress(simulatedXp).level >= 10)

        // Pinned Nutria River (Nv.5) & MichX Green (Nv.10) icons MUST persist across theme switches AND drive vinyl art!
        assertEquals(
            "MainActivityOtter",
            com.example.rio_player.player.AppThemeIconManager.resolveTargetAliasSuffix(
                theme = com.example.rio_player.ui.model.PlayerThemeOption.CHRISTMAS_NOEL,
                pinnedIconId = com.example.rio_player.player.PinnedAppIconOption.NUTRIA_RIVER.name
            )
        )
        assertEquals(
            "MainActivityMichX",
            com.example.rio_player.player.AppThemeIconManager.resolveTargetAliasSuffix(
                theme = com.example.rio_player.ui.model.PlayerThemeOption.DEV_JOEL,
                pinnedIconId = com.example.rio_player.player.PinnedAppIconOption.MICHX_GREEN.name
            )
        )
        assertEquals(
            com.example.rio_player.R.drawable.logo_mich_player,
            com.example.rio_player.player.AppThemeIconManager.resolveVinylDrawableRes(
                defaultRes = com.example.rio_player.R.drawable.logo_joel_player,
                pinnedIcon = com.example.rio_player.player.PinnedAppIconOption.MICHX_GREEN
            )
        )
        assertEquals(
            com.example.rio_player.R.drawable.logo_nut_player,
            com.example.rio_player.player.AppThemeIconManager.resolveVinylDrawableRes(
                defaultRes = com.example.rio_player.R.drawable.logo_joel_player,
                pinnedIcon = com.example.rio_player.player.PinnedAppIconOption.NUTRIA_RIVER
            )
        )
        // Without pinned icon, theme drives the alias and vinyl normally
        assertEquals(
            "MainActivityJoel",
            com.example.rio_player.player.AppThemeIconManager.resolveTargetAliasSuffix(
                theme = com.example.rio_player.ui.model.PlayerThemeOption.DEV_JOEL,
                pinnedIconId = null
            )
        )
        assertEquals(
            com.example.rio_player.R.drawable.logo_joel_player,
            com.example.rio_player.player.AppThemeIconManager.resolveVinylDrawableRes(
                defaultRes = com.example.rio_player.R.drawable.logo_joel_player,
                pinnedIcon = null
            )
        )
    }

    @Test
    fun strictLyricsMatchingRejectsArtistOnlyAndDurationMismatches() {
        val grad = listOf(Color.Black, Color.White)
        val pepeSong = Song("s_pepe", "PEPE", "Artista desconocido", "Álbum", 217, grad)

        // Default manual search query must NOT include "Artista desconocido"
        assertEquals("PEPE", LyricsStore.buildDefaultManualSearchQuery(pepeSong))

        // Romanian song by artist "Pepe" whose track title is completely unrelated MUST be rejected
        val romanianMismatch = LrclibSearchResult(
            id = 1L,
            trackName = "Puterea de a mai iubi",
            artistName = "Pepe",
            albumName = "Album",
            durationSeconds = 217,
            syncedLyrics = "[00:05.00] Puterea de a mai iubi...",
            plainLyrics = null
        )
        assertTrue(LyricsStore.scoreCandidate(romanianMismatch, pepeSong) < 0.0)

        // Same title "Pepe" but wrong duration (>10s diff without artist) MUST be rejected
        val wrongDuration = LrclibSearchResult(
            id = 2L,
            trackName = "Pepe",
            artistName = "Alguien",
            albumName = "",
            durationSeconds = 180,
            syncedLyrics = "[00:05.00] Linea",
            plainLyrics = null
        )
        assertTrue(LyricsStore.scoreCandidate(wrongDuration, pepeSong) < 0.0)

        // Matching title + matching duration passes cleanly and prefers synced lyrics
        val validSynced = LrclibSearchResult(
            id = 3L,
            trackName = "Pepe",
            artistName = "Artista Real",
            albumName = "",
            durationSeconds = 215,
            syncedLyrics = "[00:05.00] Primera línea real\n[00:10.00] Segunda línea real",
            plainLyrics = null
        )
        val validPlain = validSynced.copy(id = 4L, syncedLyrics = null, plainLyrics = "Primera línea real")
        val syncedScore = LyricsStore.scoreCandidate(validSynced, pepeSong)
        val plainScore = LyricsStore.scoreCandidate(validPlain, pepeSong)
        assertTrue(syncedScore > 0.0)
        assertTrue(syncedScore > plainScore)
        assertEquals("Primera línea real • Segunda línea real", LyricsStore.buildLyricPreview(validSynced, 2))

        // Explicit artist tag rejects same-title songs by completely different artists
        val adeleSong = Song("s_adele", "Hello", "Adele", "25", 295, grad)
        val lionelHello = LrclibSearchResult(5L, "Hello", "Lionel Richie", "", 295, "[00:01.00] Hello", null)
        val adeleHello = LrclibSearchResult(6L, "Hello", "Adele", "25", 294, "[00:01.00] Hello, it's me", null)
        assertTrue(LyricsStore.scoreCandidate(lionelHello, adeleSong) < 0.0)
        assertTrue(LyricsStore.scoreCandidate(adeleHello, adeleSong) > 0.0)

        // Diacritics / Spanish accents & "Artist - Title" splitting work accurately
        val spanishSong = Song("s_es", "Canción Bonita (Official Video)", "Carlos Vives", "", 171, grad)
        val spanishNoAccent = LrclibSearchResult(7L, "Cancion Bonita", "Carlos Vives & Ricky Martin", "", 170, "[00:02.00] Qué bonita", null)
        assertTrue(LyricsStore.scoreCandidate(spanishNoAccent, spanishSong) > 0.0)

        val hyphenSong = Song("s_hy", "Elvis Presley - Always On My Mind", "Artista desconocido", "", 218, grad)
        assertEquals("Always On My Mind" to "Elvis Presley", LyricsStore.resolveEffectiveQueryParts(hyphenSong))
        val elvisCandidate = LrclibSearchResult(8L, "Always On My Mind", "Elvis Presley", "", 218, "[00:03.00] Maybe I didn't treat you", null)
        assertTrue(LyricsStore.scoreCandidate(elvisCandidate, hyphenSong) > 0.0)
    }

    @Test
    fun unlocksZeldaShareSongAchievementWhenUserSharesASong() {
        val emptySnapshot = ListeningStatsSnapshot()

        val locked = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasSharedSong = false,
            year = 2026
        ).first { it.achievement == RioAchievementId.SHARE_SONG_ZELDA }
        assertFalse(locked.isUnlocked)
        assertFalse(locked.isClaimableNow)
        assertEquals("0 / 1 canción compartida", locked.progressLabel)

        val unlockedList = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasSharedSong = true,
            year = 2026
        )
        val unlocked = unlockedList.first { it.achievement == RioAchievementId.SHARE_SONG_ZELDA }
        assertTrue(unlocked.isUnlocked)
        assertTrue(unlocked.isClaimableNow)
        assertEquals("Es Peligroso Ir Solo 🗡️", unlocked.achievement.title)
        assertEquals("1 / 1 canción compartida", unlocked.progressLabel)
        assertEquals(
            listOf(RioAchievementId.SHARE_SONG_ZELDA),
            RioAchievementsManager.findNewlyUnlockedToNotify(unlockedList, notifiedIds = emptySet())
        )
    }

    @Test
    fun unlocksSixSevenAchievementAfterPlayingSameSong67Times() {
        val level2State = RioAchievementsState(claimedBonusXp = 100L)

        // 66 plays on Song A + 40 plays on Song B -> total 106 plays, but NO single song has 67 plays yet!
        val underSnapshot = ListeningStatsSnapshot(
            allTimeTotalPlays = 106,
            allTimeTopSongs = listOf(
                SongListeningEntry("s1", "Pacify Her", "Melanie Martinez", "Cry Baby", "Download", "", 193, 66 * 180_000L, 66, 1_000L),
                SongListeningEntry("s2", "Pity Party", "Melanie Martinez", "Cry Baby", "Download", "", 204, 40 * 180_000L, 40, 2_000L)
            )
        )
        val under = RioAchievementsManager.evaluateAll(
            snapshot = underSnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = level2State,
            year = 2026
        ).first { it.achievement == RioAchievementId.SIX_SEVEN_REPEAT }
        assertFalse(under.isUnlocked)
        assertEquals(66L, under.currentValue)
        assertEquals(67L, under.targetValue)
        assertTrue(under.progressLabel.contains("66 / 67"))
        assertTrue(under.progressLabel.contains("Pacify Her"))

        // 67 plays on the same song -> unlocked & claimable at Level 2!
        val unlockedSnapshot = underSnapshot.copy(
            allTimeTotalPlays = 107,
            allTimeTopSongs = listOf(
                underSnapshot.allTimeTopSongs[0].copy(playCount = 67),
                underSnapshot.allTimeTopSongs[1]
            )
        )
        val unlocked = RioAchievementsManager.evaluateAll(
            snapshot = unlockedSnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = level2State,
            year = 2026
        ).first { it.achievement == RioAchievementId.SIX_SEVEN_REPEAT }
        assertTrue(unlocked.isUnlocked)
        assertTrue(unlocked.isClaimableNow)
        assertEquals(67L, unlocked.currentValue)
        assertEquals("Six Seven 🔁", unlocked.achievement.title)
    }

    @Test
    fun unlocksNewYearsEveTopSongAchievementOnlyWhenPlayingTop1SongOnDec31() {
        val grad = listOf(Color.Black, Color.White)
        val topSong = Song("s1", "Pacify Her", "Melanie Martinez", "Cry Baby", 193, grad)
        val secondSong = Song("s2", "Pity Party", "Melanie Martinez", "Cry Baby", 204, grad)

        val dec5 = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 5, 18, 0, 0) }.timeInMillis
        val dec30 = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 30, 23, 59, 0) }.timeInMillis
        val dec31 = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 31, 23, 55, 0) }.timeInMillis

        val topEntry = SongListeningEntry("s1", "Pacify Her", "Melanie Martinez", "Cry Baby", "Download", "", 193, 900_000L, 10, dec5)
        val secondEntry = SongListeningEntry("s2", "Pity Party", "Melanie Martinez", "Cry Baby", "Download", "", 204, 400_000L, 4, dec5)

        val snap = ListeningStatsSnapshot(
            allTimeTotalListenMs = 1_300_000L,
            allTimeTotalPlays = 14,
            allTimeTopSongs = listOf(topEntry, secondEntry),
            yearSummaries = mapOf(
                2026 to YearListeningSummary(
                    year = 2026,
                    totalListenMs = 1_300_000L,
                    totalPlays = 14,
                    uniqueSongsCount = 2,
                    topSongs = listOf(topEntry, secondEntry),
                    monthlyListenMs = LongArray(12),
                    topArtistName = "Melanie Martinez",
                    topArtistListenMs = 1_300_000L
                )
            )
        )

        // Wrong date (Dec 30) -> must NOT unlock even for #1 song
        assertFalse(RioAchievementsManager.shouldUnlockNewYearsEveTopSong(snap, topSong, dec30))
        // Right date (Dec 31) but #2 song -> must NOT unlock
        assertFalse(RioAchievementsManager.shouldUnlockNewYearsEveTopSong(snap, secondSong, dec31))
        // Right date (Dec 31) AND #1 song of the year -> MUST unlock!
        assertTrue(RioAchievementsManager.shouldUnlockNewYearsEveTopSong(snap, topSong, dec31))

        val locked = RioAchievementsManager.evaluateAll(
            snapshot = snap,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasPlayedTopSongOnDec31 = false,
            year = 2026
        ).first { it.achievement == RioAchievementId.NEW_YEARS_EVE_TOP_SONG }
        assertFalse(locked.isUnlocked)
        assertTrue(locked.progressLabel.contains("Pacify Her"))

        // Unlocked via persisted flag (stays unlocked even on Jan 1+!)
        val unlockedViaFlag = RioAchievementsManager.evaluateAll(
            snapshot = snap,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasPlayedTopSongOnDec31 = true,
            year = 2026
        ).first { it.achievement == RioAchievementId.NEW_YEARS_EVE_TOP_SONG }
        assertTrue(unlockedViaFlag.isUnlocked)
        assertTrue(unlockedViaFlag.isClaimableNow)
        assertEquals("La última y nos vamos 🥂", unlockedViaFlag.achievement.title)

        // Also unlocks from stats snapshot timestamp on Dec 31
        val snapWithDec31Timestamp = snap.copy(
            allTimeTopSongs = listOf(topEntry.copy(lastPlayedAtMs = dec31), secondEntry)
        )
        val unlockedViaStats = RioAchievementsManager.evaluateAll(
            snapshot = snapWithDec31Timestamp,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasPlayedTopSongOnDec31 = false,
            year = 2026
        ).first { it.achievement == RioAchievementId.NEW_YEARS_EVE_TOP_SONG }
        assertTrue(unlockedViaStats.isUnlocked)
    }

    @Test
    fun unlocksAcmeBugReportAchievementWhenUserReportsABug() {
        val emptySnapshot = ListeningStatsSnapshot()

        val locked = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasReportedBug = false,
            year = 2026
        ).first { it.achievement == RioAchievementId.BUG_REPORT_ACME }
        assertFalse(locked.isUnlocked)
        assertFalse(locked.isClaimableNow)
        assertEquals("0 / 1 error reportado", locked.progressLabel)

        val unlockedList = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasReportedBug = true,
            year = 2026
        )
        val unlocked = unlockedList.first { it.achievement == RioAchievementId.BUG_REPORT_ACME }
        assertTrue(unlocked.isUnlocked)
        assertTrue(unlocked.isClaimableNow)
        assertEquals("Rio App marca ACME 🧨", unlocked.achievement.title)
        assertEquals("1 / 1 error reportado", unlocked.progressLabel)
        assertEquals(
            listOf(RioAchievementId.BUG_REPORT_ACME),
            RioAchievementsManager.findNewlyUnlockedToNotify(unlockedList, notifiedIds = emptySet())
        )
    }

    @Test
    fun unlocksFortnitePirateTokenAchievementAndConfiguresCustomAudio() {
        val emptySnapshot = ListeningStatsSnapshot()

        val locked = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasFoundPirateToken = false,
            year = 2026
        ).first { it.achievement == RioAchievementId.FORTNITE_PIRATE_TOKEN }
        assertFalse(locked.isUnlocked)
        assertFalse(locked.isClaimableNow)
        assertEquals("has_conseguido_el_token_pirata", locked.achievement.unlockSoundResName)
        assertEquals(10_000, RioAchievementsManager.PIRATE_TOKEN_DROP_CHANCE_DENOMINATOR)

        val unlockedList = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasFoundPirateToken = true,
            year = 2026
        )
        val unlocked = unlockedList.first { it.achievement == RioAchievementId.FORTNITE_PIRATE_TOKEN }
        assertTrue(unlocked.isUnlocked)
        assertTrue(unlocked.isClaimableNow)
        assertEquals("¡Has conseguido el Token Pirata! 🪙", unlocked.achievement.title)
        assertEquals(
            listOf(RioAchievementId.FORTNITE_PIRATE_TOKEN),
            RioAchievementsManager.findNewlyUnlockedToNotify(unlockedList, notifiedIds = emptySet())
        )

        // Verify deterministic roll hits when Random returns 0 and misses otherwise
        val alwaysHit = object : kotlin.random.Random() {
            override fun nextBits(bitCount: Int): Int = 0
            override fun nextInt(until: Int): Int = 0
        }
        val alwaysMiss = object : kotlin.random.Random() {
            override fun nextBits(bitCount: Int): Int = 1
            override fun nextInt(until: Int): Int = 1
        }
        assertTrue(RioAchievementsManager.rollForPirateToken(alwaysHit))
        assertFalse(RioAchievementsManager.rollForPirateToken(alwaysMiss))
    }

    @Test
    fun unlocksUndertaleWrappedAchievementWhenUserOpensRioWrapped() {
        val emptySnapshot = ListeningStatsSnapshot()

        val locked = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasOpenedWrapped = false,
            year = 2026
        ).first { it.achievement == RioAchievementId.WRAPPED_VIEWED_UNDERTALE }
        assertFalse(locked.isUnlocked)
        assertFalse(locked.isClaimableNow)
        assertEquals("0 / 1 abre tu Rio Wrapped", locked.progressLabel)

        val unlockedList = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasOpenedWrapped = true,
            year = 2026
        )
        val unlocked = unlockedList.first { it.achievement == RioAchievementId.WRAPPED_VIEWED_UNDERTALE }
        assertTrue(unlocked.isUnlocked)
        assertTrue(unlocked.isClaimableNow)
        assertEquals("Después de todo, sigues siendo tú 🪞", unlocked.achievement.title)
        assertEquals("1 / 1 Rio Wrapped abierto", unlocked.progressLabel)
        assertEquals(
            listOf(RioAchievementId.WRAPPED_VIEWED_UNDERTALE),
            RioAchievementsManager.findNewlyUnlockedToNotify(unlockedList, notifiedIds = emptySet())
        )
    }

    @Test
    fun unlocksCinderellaTwelvePauseAchievementOnlyBetween1200And1201AmOrPm() {
        fun timeAt(hour24: Int, minute: Int, second: Int = 0): Long {
            return Calendar.getInstance().apply {
                set(2026, Calendar.DECEMBER, 7, hour24, minute, second)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        // Midnight window: 12:00 AM – 12:01:59 AM
        assertFalse(RioAchievementsManager.isCinderellaTwelveWindow(timeAt(23, 59, 59)))
        assertTrue(RioAchievementsManager.isCinderellaTwelveWindow(timeAt(0, 0, 0)))
        assertTrue(RioAchievementsManager.isCinderellaTwelveWindow(timeAt(0, 1, 59)))
        assertFalse(RioAchievementsManager.isCinderellaTwelveWindow(timeAt(0, 2, 0)))

        // Noon window: 12:00 PM – 12:01:59 PM
        assertFalse(RioAchievementsManager.isCinderellaTwelveWindow(timeAt(11, 59, 59)))
        assertTrue(RioAchievementsManager.isCinderellaTwelveWindow(timeAt(12, 0, 0)))
        assertTrue(RioAchievementsManager.isCinderellaTwelveWindow(timeAt(12, 1, 59)))
        assertFalse(RioAchievementsManager.isCinderellaTwelveWindow(timeAt(12, 2, 0)))

        val emptySnapshot = ListeningStatsSnapshot()
        val locked = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasPausedAtTwelve = false,
            year = 2026
        ).first { it.achievement == RioAchievementId.CINDERELLA_TWELVE_PAUSE }
        assertFalse(locked.isUnlocked)
        assertFalse(locked.isClaimableNow)

        val unlockedList = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasPausedAtTwelve = true,
            year = 2026
        )
        val unlocked = unlockedList.first { it.achievement == RioAchievementId.CINDERELLA_TWELVE_PAUSE }
        assertTrue(unlocked.isUnlocked)
        assertTrue(unlocked.isClaimableNow)
        assertEquals("Cuando den las 12 🕛", unlocked.achievement.title)
        assertEquals(
            listOf(RioAchievementId.CINDERELLA_TWELVE_PAUSE),
            RioAchievementsManager.findNewlyUnlockedToNotify(unlockedList, notifiedIds = emptySet())
        )
    }

    @Test
    fun unlocksMajorasMaskFinalHoursSecretLegendaryOnlyOnDec31From6PmTo1159Pm() {
        val grad = listOf(Color.Black, Color.White)
        val finalHoursSong = Song("s_mm", "Final Hours (Majora's Mask)", "Koji Kondo", "OST", 210, grad)
        val otherSong = Song("s_other", "Song of Healing", "Koji Kondo", "OST", 180, grad)

        fun ts(year: Int, month: Int, day: Int, hour24: Int, min: Int, sec: Int): Long {
            return Calendar.getInstance().apply {
                set(year, month, day, hour24, min, sec)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val dec30Evening = ts(2026, Calendar.DECEMBER, 30, 20, 0, 0)
        val dec31Before6Pm = ts(2026, Calendar.DECEMBER, 31, 17, 59, 59)
        val dec31At6Pm = ts(2026, Calendar.DECEMBER, 31, 18, 0, 0)
        val dec31At1159Pm = ts(2026, Calendar.DECEMBER, 31, 23, 59, 59)
        val jan1Midnight = ts(2027, Calendar.JANUARY, 1, 0, 0, 0)

        assertFalse(RioAchievementsManager.shouldUnlockFinalHoursAchievement(finalHoursSong, dec30Evening))
        assertFalse(RioAchievementsManager.shouldUnlockFinalHoursAchievement(finalHoursSong, dec31Before6Pm))
        assertFalse(RioAchievementsManager.shouldUnlockFinalHoursAchievement(otherSong, dec31At6Pm))
        assertFalse(RioAchievementsManager.shouldUnlockFinalHoursAchievement(finalHoursSong, jan1Midnight))

        assertTrue(RioAchievementsManager.shouldUnlockFinalHoursAchievement(finalHoursSong, dec31At6Pm))
        assertTrue(RioAchievementsManager.shouldUnlockFinalHoursAchievement(finalHoursSong, dec31At1159Pm))

        val locked = RioAchievementsManager.evaluateAll(
            snapshot = ListeningStatsSnapshot(),
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasListenedFinalHours = false,
            year = 2026
        ).first { it.achievement == RioAchievementId.SECRET_FINAL_HOURS_MAJORA }
        assertFalse(locked.isUnlocked)
        assertTrue(locked.achievement.isHiddenSecret)
        assertEquals("LEGENDARIO • SECRETO", locked.achievement.categoryTag)
        assertEquals("??? (Logro Legendario Secreto)", locked.progressLabel)

        val unlockedByFlag = RioAchievementsManager.evaluateAll(
            snapshot = ListeningStatsSnapshot(),
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasListenedFinalHours = true,
            year = 2026
        ).first { it.achievement == RioAchievementId.SECRET_FINAL_HOURS_MAJORA }
        assertTrue(unlockedByFlag.isUnlocked)
        assertTrue(unlockedByFlag.isClaimableNow)
        assertEquals("Final Hours 🌑", unlockedByFlag.achievement.title)

        // Also unlocks from stats snapshot timestamp in window
        val statsSnap = ListeningStatsSnapshot(
            allTimeTopSongs = listOf(
                SongListeningEntry("s_mm", "Final Hours", "Koji Kondo", "OST", "Music", "", 210, 60_000L, 1, dec31At1159Pm)
            )
        )
        val unlockedByStats = RioAchievementsManager.evaluateAll(
            snapshot = statsSnap,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasListenedFinalHours = false,
            year = 2026
        ).first { it.achievement == RioAchievementId.SECRET_FINAL_HOURS_MAJORA }
        assertTrue(unlockedByStats.isUnlocked)
    }

    @Test
    fun payToWinGhostAchievementRemainsLockedUntilAdWatched() {
        val emptySnapshot = ListeningStatsSnapshot()

        val locked = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            year = 2026
        ).first { it.achievement == RioAchievementId.PAY_TO_WIN_GHOST }
        assertFalse(locked.isUnlocked)
        assertFalse(locked.isClaimableNow)
        assertEquals("Pay to Win 💸", locked.achievement.title)
        assertEquals("GHOST 👻", locked.achievement.categoryTag)
        assertTrue(locked.progressLabel.contains("sin anuncios"))

        val unlocked = RioAchievementsManager.evaluateAll(
            snapshot = emptySnapshot,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            hasWatchedAd = true,
            year = 2026
        ).first { it.achievement == RioAchievementId.PAY_TO_WIN_GHOST }
        assertTrue(unlocked.isUnlocked)
        assertTrue(unlocked.isClaimableNow)
        assertEquals("1 / 1 anuncio visto", unlocked.progressLabel)
    }

    @Test
    fun copiesFolderSongsIntoNewOrExistingPlaylistWithoutDuplicates() {
        val grad = listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0))
        val s1 = Song("f1", "Track 1", "Art", "Alb", 180, grad)
        val s2 = Song("f2", "Track 2", "Art", "Alb", 200, grad)
        val s3 = Song("f3", "Track 3", "Art", "Alb", 220, grad)
        val defaultPlaceholder = Song("default", "Placeholder", "", "", 0, grad)

        // 1. Build brand-new playlist directly from a folder (deduplicates & ignores default placeholder)
        val created = PlaylistStore.buildPlaylistFromFolder(
            id = "pl_from_folder",
            name = "Download",
            description = "Basada en la carpeta Download",
            folderSongs = listOf(s1, s2, s1, defaultPlaceholder, s3),
            gradientColors = grad,
            coverImagePath = null
        )
        assertEquals("Download", created.name)
        assertEquals(listOf("f1", "f2", "f3"), created.songIds)
        assertEquals(3, created.songCount)

        // 2. Merge folder into an existing playlist that already contains f1 and f3
        val existing = com.example.rio_player.ui.model.Playlist(
            id = "pl_existing",
            name = "Mi Mix",
            description = "",
            songCount = 2,
            gradientColors = grad,
            songIds = listOf("f1", "f3")
        )
        val (merged, addedCount) = PlaylistStore.mergeFolderSongsIntoPlaylist(
            playlist = existing,
            folderSongs = listOf(s1, s2, s3)
        )
        assertEquals(1, addedCount)
        assertEquals(listOf("f1", "f3", "f2"), merged.songIds)
        assertEquals(3, merged.songCount)

        // 3. Re-merging the same folder adds 0 duplicates
        val (unchanged, addedSecondPass) = PlaylistStore.mergeFolderSongsIntoPlaylist(
            playlist = merged,
            folderSongs = listOf(s1, s2, s3)
        )
        assertEquals(0, addedSecondPass)
        assertEquals(merged.songIds, unchanged.songIds)
    }

    @Test
    fun unlocksSecretFnfAchievementWhenListeningToSongWithFnfInTitle() {
        val noFnfSnap = ListeningStatsSnapshot(
            allTimeTopSongs = listOf(
                SongListeningEntry("s1", "Normal Track", "Art", "Alb", "Music", "", 180, 60_000L, 1, 1_000L),
                SongListeningEntry("s2", "FNF Too Short", "Kawai Sprite", "OST", "Music", "", 150, 2_000L, 0, 2_000L)
            )
        )
        val locked = RioAchievementsManager.evaluateAll(
            snapshot = noFnfSnap,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            year = 2026
        ).first { it.achievement == RioAchievementId.SECRET_FNF_FUNKIN }
        assertFalse(locked.isUnlocked)
        assertTrue(locked.achievement.isHiddenSecret)
        assertEquals("SECRETO", locked.achievement.categoryTag)
        assertEquals("??? (Logro Secreto • Solo en Viernes)", locked.progressLabel)

        val fnfSnap = ListeningStatsSnapshot(
            allTimeTopSongs = listOf(
                SongListeningEntry("s3", "FNF - Dadbattle", "Kawai Sprite", "OST", "Music", "", 130, 15_000L, 1, 3_000L)
            )
        )
        val unlockedList = RioAchievementsManager.evaluateAll(
            snapshot = fnfSnap,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            year = 2026
        )
        val unlocked = unlockedList.first { it.achievement == RioAchievementId.SECRET_FNF_FUNKIN }
        assertTrue(unlocked.isUnlocked)
        assertTrue(unlocked.isClaimableNow)
        assertEquals("Noche de Viernes Funkin' 🎤", unlocked.achievement.title)
        assertEquals(
            listOf(RioAchievementId.SECRET_FNF_FUNKIN),
            RioAchievementsManager.findNewlyUnlockedToNotify(unlockedList, notifiedIds = emptySet())
        )
    }

    @Test
    fun unlocksLegendaryHereWeGoAgainAfterPlayingSameSong1000Times() {
        val underSnap = ListeningStatsSnapshot(
            allTimeTotalPlays = 1_500,
            allTimeTopSongs = listOf(
                SongListeningEntry("s1", "Welcome to San Andreas", "Young Maylay", "OST", "Music", "", 190, 999 * 180_000L, 999, 1_000L),
                SongListeningEntry("s2", "Other Track", "Art", "Alb", "Music", "", 180, 501 * 180_000L, 501, 2_000L)
            )
        )
        val locked = RioAchievementsManager.evaluateAll(
            snapshot = underSnap,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            year = 2026
        ).first { it.achievement == RioAchievementId.LEGENDARY_REPEAT_1000 }
        assertFalse(locked.isUnlocked)
        assertEquals(999L, locked.currentValue)
        assertEquals(1_000L, locked.targetValue)
        assertEquals("LEGENDARIO", locked.achievement.categoryTag)
        assertTrue(locked.progressLabel.contains("999 / 1000"))

        val unlockedSnap = underSnap.copy(
            allTimeTopSongs = listOf(
                underSnap.allTimeTopSongs[0].copy(playCount = 1_000),
                underSnap.allTimeTopSongs[1]
            )
        )
        val unlocked = RioAchievementsManager.evaluateAll(
            snapshot = unlockedSnap,
            playlistsCount = 0,
            customLyricsCount = 0,
            state = RioAchievementsState(),
            year = 2026
        ).first { it.achievement == RioAchievementId.LEGENDARY_REPEAT_1000 }
        assertTrue(unlocked.isUnlocked)
        assertTrue(unlocked.isClaimableNow)
        assertEquals("Oh Shit, Here We Go Again 🚲", unlocked.achievement.title)
        assertEquals(1_000L, unlocked.currentValue)
    }
}
