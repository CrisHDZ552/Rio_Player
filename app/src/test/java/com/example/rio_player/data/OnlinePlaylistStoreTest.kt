package com.example.rio_player.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class OnlinePlaylistStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun savesPersistsAndRemovesOnlineOnlyTracksAcrossReload() {
        val file = File(tempFolder.root, "online_playlist.tsv")
        val store = OnlinePlaylistStore(file, asyncDiskWrite = false)

        val ytTrack = DownloadableTrack(
            id = "yt_12345",
            title = "Bohemian Rhapsody",
            artist = "Queen",
            album = "YouTube",
            source = MusicCatalogSource.YOUTUBE,
            streamOrPageUrl = "https://www.youtube.com/watch?v=fJ9rUzIMcZQ",
            externalWebUrl = "https://www.youtube.com/watch?v=fJ9rUzIMcZQ",
            artworkUrl = "https://i.ytimg.com/vi/fJ9rUzIMcZQ/hqdefault.jpg",
            canDownload = false
        )
        val deezerTrack = DownloadableTrack(
            id = "deezer_99",
            title = "Blinding Lights",
            artist = "The Weeknd",
            album = "After Hours",
            durationSeconds = 200,
            source = MusicCatalogSource.DEEZER,
            streamOrPageUrl = "https://cdns-preview.dzcdn.net/sample.mp3",
            externalWebUrl = "https://www.deezer.com/track/99",
            artworkUrl = "https://cdn-images.dzcdn.net/cover.jpg",
            genre = "Pop",
            canDownload = false
        )

        store.saveFromDownloadableTrack(ytTrack, nowMs = 1_000L)
        store.saveFromDownloadableTrack(deezerTrack, nowMs = 2_000L)

        // Reload fresh instance from disk
        val reloaded = OnlinePlaylistStore(file, asyncDiskWrite = false)
        assertEquals(2, reloaded.tracks.value.size)
        // Newest addition appears first
        assertEquals("deezer_99", reloaded.tracks.value[0].id)
        assertEquals("yt_12345", reloaded.tracks.value[1].id)
        assertTrue(reloaded.isSaved("yt_12345"))
        assertEquals("https://cdns-preview.dzcdn.net/sample.mp3", reloaded.tracks.value[0].previewStreamUrl)
        assertEquals(null, reloaded.tracks.value[1].previewStreamUrl)

        reloaded.removeTrack("yt_12345")
        assertFalse(reloaded.isSaved("yt_12345"))
        assertEquals(1, reloaded.tracks.value.size)
    }

    @Test
    fun detectsYouTubeUrlsProperly() {
        assertTrue(MusicCatalogDownloaderEngine.isYouTubeUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(MusicCatalogDownloaderEngine.isYouTubeUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertTrue(MusicCatalogDownloaderEngine.isYouTubeUrl("https://music.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(MusicCatalogDownloaderEngine.isYouTubeUrl("https://audius.co/artist/song"))
        assertFalse(MusicCatalogDownloaderEngine.isYouTubeUrl("https://example.com/audio.mp3"))
    }

    @Test
    fun convertsOnlineTracksToPlaylistSongsAndPrunesUnreferenced() {
        val file = File(tempFolder.root, "online_unified.tsv")
        val store = OnlinePlaylistStore(file, asyncDiskWrite = false)

        val ytTrack = DownloadableTrack(
            id = "yt_abc",
            title = "Test Video",
            artist = "Creator",
            album = "YouTube",
            source = MusicCatalogSource.YOUTUBE,
            streamOrPageUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            externalWebUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            canDownload = false
        )
        val deezerTrack = DownloadableTrack(
            id = "deezer_77",
            title = "Online Stream Song",
            artist = "Artist",
            album = "Album",
            durationSeconds = 180,
            source = MusicCatalogSource.DEEZER,
            streamOrPageUrl = "https://cdns-preview.dzcdn.net/test.mp3",
            externalWebUrl = "https://www.deezer.com/track/77",
            canDownload = false
        )

        store.saveFromDownloadableTrack(ytTrack, nowMs = 1_000L)
        store.saveFromDownloadableTrack(deezerTrack, nowMs = 2_000L)

        val ytSong = store.getTrack("yt_abc")!!.toSong()
        val deezerSong = store.getTrack("deezer_77")!!.toSong()

        assertTrue(ytSong.isOnline)
        assertTrue(ytSong.isExternalOnlyOnline)
        assertEquals("YOUTUBE", ytSong.onlineSourceLabel)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", ytSong.onlineUrl)

        assertTrue(deezerSong.isOnline)
        assertFalse(deezerSong.isExternalOnlyOnline)
        assertEquals("https://cdns-preview.dzcdn.net/test.mp3", deezerSong.streamUrl)
        assertEquals("DEEZER", deezerSong.onlineSourceLabel)

        // Prune tracks not referenced by any user playlist
        store.pruneUnreferencedTracks(setOf("deezer_77"))
        assertFalse(store.isSaved("yt_abc"))
        assertTrue(store.isSaved("deezer_77"))
        assertEquals(1, store.tracks.value.size)
    }
}
