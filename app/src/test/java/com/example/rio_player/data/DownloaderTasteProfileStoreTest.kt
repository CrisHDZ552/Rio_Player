package com.example.rio_player.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DownloaderTasteProfileStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun persistsSearchesPreviewsAndDownloadsAcrossReloadAndRanksCandidates() {
        val file = File(tempFolder.root, "taste_profile.tsv")
        val now = 1_800_000_000_000L
        val store = DownloaderTasteProfileStore(file, asyncDiskWrite = false)

        store.recordSearch("Daft Punk", nowMs = now)
        store.recordSearch("lofi chill beats", nowMs = now)

        val downloadedTrack = DownloadableTrack(
            id = "audius_101",
            title = "Around The World",
            artist = "Daft Punk",
            source = MusicCatalogSource.AUDIUS,
            streamOrPageUrl = "https://api.audius.co/v1/tracks/101/stream",
            genre = "Electronic"
        )
        store.recordTrackDownload(downloadedTrack, nowMs = now)

        // Reload from disk to verify atomic persistence
        val reloaded = DownloaderTasteProfileStore(file, asyncDiskWrite = false)
        val plan = reloaded.buildRecommendationPlan(localStats = null, nowMs = now)

        assertTrue(plan.hasPersonalSignals)
        assertTrue(plan.seedQueries.any { it.contains("Daft Punk", ignoreCase = true) })
        assertTrue(plan.preferredGenres.contains("Electronic"))
        assertTrue(plan.downloadedTrackIds.contains("audius_101"))

        val freshMatch = DownloadableTrack(
            id = "audius_202",
            title = "Digital Love Remix",
            artist = "Daft Punk",
            source = MusicCatalogSource.AUDIUS,
            streamOrPageUrl = "https://api.audius.co/v1/tracks/202/stream",
            genre = "Electronic",
            artworkUrl = "https://img/cover.jpg",
            playCount = 12_000L
        )
        val unrelatedTrack = DownloadableTrack(
            id = "audius_303",
            title = "Random Unrelated Noise",
            artist = "Other Band",
            source = MusicCatalogSource.AUDIUS,
            streamOrPageUrl = "https://api.audius.co/v1/tracks/303/stream",
            genre = "Country"
        )

        val freshScore = reloaded.scoreCandidateTrack(freshMatch, plan)
        val alreadyDownloadedScore = reloaded.scoreCandidateTrack(downloadedTrack, plan)
        val unrelatedScore = reloaded.scoreCandidateTrack(unrelatedTrack, plan)

        assertTrue("Fresh personalized match should rank above unrelated track", freshScore > unrelatedScore)
        assertTrue("Fresh personalized match should rank above already downloaded track", freshScore > alreadyDownloadedScore)
    }

    @Test
    fun fusesLocalListeningStatsAndIgnoresUnknownArtists() {
        val file = File(tempFolder.root, "taste_local_fuse.tsv")
        val now = 1_800_000_000_000L
        val store = DownloaderTasteProfileStore(file, asyncDiskWrite = false)

        val localSnapshot = ListeningStatsSnapshot(
            version = 1L,
            allTimeTotalListenMs = 600_000L,
            allTimeTotalPlays = 12,
            allTimeTopSongs = listOf(
                SongListeningEntry(
                    songId = "1",
                    title = "Midnight City",
                    artist = "M83",
                    album = "Hurry Up",
                    folderName = "Electronic",
                    filePath = "/Music/Midnight.mp3",
                    durationSeconds = 240,
                    totalListenMs = 420_000L,
                    playCount = 8,
                    lastPlayedAtMs = now
                ),
                SongListeningEntry(
                    songId = "2",
                    title = "Track 01",
                    artist = "Artista desconocido",
                    album = "Unknown",
                    folderName = "Music",
                    filePath = "/Music/Track01.mp3",
                    durationSeconds = 180,
                    totalListenMs = 180_000L,
                    playCount = 4,
                    lastPlayedAtMs = now
                )
            )
        )

        val plan = store.buildRecommendationPlan(localStats = localSnapshot, nowMs = now)
        assertTrue(plan.hasPersonalSignals)
        assertEquals("M83", plan.seedQueries.first())
        assertTrue(plan.preferredGenres.contains("Electronic"))
        assertFalse(plan.preferredArtistsNormalized.contains("artista desconocido"))
    }

    @Test
    fun clearAllResetsPersonalTasteProfile() {
        val file = File(tempFolder.root, "taste_clear.tsv")
        val store = DownloaderTasteProfileStore(file, asyncDiskWrite = false)
        store.recordSearch("Synthwave")
        assertTrue(store.buildRecommendationPlan().hasPersonalSignals)

        store.clearAll()
        val clearedPlan = store.buildRecommendationPlan()
        assertFalse(clearedPlan.hasPersonalSignals)
        assertTrue(clearedPlan.seedQueries.isEmpty())
    }

    @Test
    fun incorporatesOnlinePlaylistAndRecentListeningIntoSeedsWithReasons() {
        val file = File(tempFolder.root, "taste_online_fuse.tsv")
        val now = 1_800_000_000_000L
        val store = DownloaderTasteProfileStore(file, asyncDiskWrite = false)
        val onlineSaved = listOf(
            OnlineSavedTrack(
                id = "yt_1",
                title = "Instant Crush",
                artist = "Daft Punk",
                source = MusicCatalogSource.YOUTUBE,
                onlineUrl = "https://youtu.be/a5uQMwRMHcs",
                genre = "Electronic",
                addedAtMs = now
            )
        )
        val plan = store.buildRecommendationPlan(localStats = null, onlineSavedTracks = onlineSaved, nowMs = now)
        assertTrue(plan.hasPersonalSignals)
        assertEquals("Daft Punk", plan.seedQueries.first())
        assertTrue(plan.seedsWithReasons.first().reasonLabel.contains("Playlist Online"))
    }
}
