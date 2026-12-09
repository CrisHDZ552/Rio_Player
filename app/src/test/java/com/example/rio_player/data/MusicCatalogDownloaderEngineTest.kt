package com.example.rio_player.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicCatalogDownloaderEngineTest {

    @Test
    fun formatsDurationsAndPlayCountsProperly() {
        assertEquals("", MusicCatalogDownloaderEngine.formatDuration(0))
        assertEquals("0:45", MusicCatalogDownloaderEngine.formatDuration(45))
        assertEquals("3:05", MusicCatalogDownloaderEngine.formatDuration(185))
        assertEquals("1:02:09", MusicCatalogDownloaderEngine.formatDuration(3729))

        assertEquals(185, MusicCatalogDownloaderEngine.parseDurationToSeconds("3:05"))
        assertEquals(3729, MusicCatalogDownloaderEngine.parseDurationToSeconds("1:02:09"))
        assertEquals(180, MusicCatalogDownloaderEngine.parseDurationToSeconds(""))

        assertEquals("", MusicCatalogDownloaderEngine.formatPlayCount(0L))
        assertEquals("842", MusicCatalogDownloaderEngine.formatPlayCount(842L))
        assertEquals("14.5K", MusicCatalogDownloaderEngine.formatPlayCount(14_500L))
        assertEquals("2.4M", MusicCatalogDownloaderEngine.formatPlayCount(2_400_000L))
    }

    @Test
    fun detectsAudioFormatsFromMagicBytesAndRejectsHtmlPayloads() {
        val id3 = byteArrayOf(0x49, 0x44, 0x33, 0x04, 0x00, 0x00, 0x00, 0x00)
        val mp3Fmt = MusicCatalogDownloaderEngine.detectAudioFormatFromMagicBytes(id3, id3.size)
        assertNotNull(mp3Fmt)
        assertEquals("mp3", mp3Fmt?.extension)
        assertEquals("audio/mpeg", mp3Fmt?.mimeType)

        val flac = byteArrayOf(0x66, 0x4C, 0x61, 0x43, 0x00, 0x00, 0x00, 0x22)
        val flacFmt = MusicCatalogDownloaderEngine.detectAudioFormatFromMagicBytes(flac, flac.size)
        assertEquals("flac", flacFmt?.extension)

        val ogg = byteArrayOf(0x4F, 0x67, 0x67, 0x53, 0x00, 0x02, 0x00, 0x00)
        assertEquals("ogg", MusicCatalogDownloaderEngine.detectAudioFormatFromMagicBytes(ogg, ogg.size)?.extension)

        val m4a = byteArrayOf(0x00, 0x00, 0x00, 0x20, 0x66, 0x74, 0x79, 0x70)
        assertEquals("m4a", MusicCatalogDownloaderEngine.detectAudioFormatFromMagicBytes(m4a, m4a.size)?.extension)

        val wav = "RIFF\u0024\u0000\u0000\u0000WAVEfmt ".toByteArray(Charsets.US_ASCII)
        assertEquals("wav", MusicCatalogDownloaderEngine.detectAudioFormatFromMagicBytes(wav, wav.size)?.extension)

        val html = "<!DOCTYPE html><html><body>Not audio</body></html>".toByteArray(Charsets.UTF_8)
        assertTrue(MusicCatalogDownloaderEngine.looksLikeWebOrTextPayload(html, html.size))
        assertNull(MusicCatalogDownloaderEngine.detectAudioFormatFromMagicBytes(html, html.size))
        assertFalse(MusicCatalogDownloaderEngine.looksLikeWebOrTextPayload(id3, id3.size))
    }

    @Test
    fun mapsMimeTypesAndUrlsToExtensions() {
        assertEquals("mp3", MusicCatalogDownloaderEngine.mimeToExtension("audio/mpeg; charset=binary"))
        assertEquals("m4a", MusicCatalogDownloaderEngine.mimeToExtension("https://example.com/track.m4a?token=1"))
        assertEquals("flac", MusicCatalogDownloaderEngine.mimeToExtension("audio/flac"))
        assertEquals("ogg", MusicCatalogDownloaderEngine.mimeToExtension("audio/ogg"))
        assertEquals("wav", MusicCatalogDownloaderEngine.mimeToExtension("https://cdn.site/song.wav"))
    }

    @Test
    fun mergesDownloadableTracksFromOpenverseAndArchiveWhenAudiusIsEmpty() {
        val openverse = listOf(
            DownloadableTrack(
                id = "openverse_1",
                title = "Midnight Drive",
                artist = "Synth Lab",
                source = MusicCatalogSource.OPENVERSE,
                streamOrPageUrl = "https://cdn.openverse.org/1.mp3",
                canDownload = true
            ),
            DownloadableTrack(
                id = "openverse_2",
                title = "Neon Sunset",
                artist = "Wave Maker",
                source = MusicCatalogSource.OPENVERSE,
                streamOrPageUrl = "https://cdn.openverse.org/2.mp3",
                canDownload = true
            ),
            DownloadableTrack(
                id = "openverse_3",
                title = "Ocean Breeze",
                artist = "Chill Beats",
                source = MusicCatalogSource.OPENVERSE,
                streamOrPageUrl = "https://cdn.openverse.org/3.ogg",
                canDownload = true
            )
        )
        val archive = listOf(
            DownloadableTrack(
                id = "archive_1",
                title = "Midnight Drive", // duplicate title+artist should be deduplicated
                artist = "Synth Lab",
                source = MusicCatalogSource.ARCHIVE,
                streamOrPageUrl = "https://archive.org/details/dup",
                canDownload = true
            ),
            DownloadableTrack(
                id = "archive_2",
                title = "Retro Beats Vol 1",
                artist = "Archive Crew",
                source = MusicCatalogSource.ARCHIVE,
                streamOrPageUrl = "https://archive.org/details/retro1",
                canDownload = true
            ),
            DownloadableTrack(
                id = "non_dl",
                title = "Preview Only",
                artist = "Locked Artist",
                source = MusicCatalogSource.DEEZER,
                streamOrPageUrl = "https://example.com/preview.mp3",
                canDownload = false
            )
        )

        val merged = MusicCatalogDownloaderEngine.mergeDownloadableTracks(
            audiusTracks = emptyList(),
            openverseTracks = openverse,
            archiveTracks = archive,
            maxItems = 10
        )

        assertEquals(4, merged.size)
        assertTrue(merged.all { it.canDownload })
        assertEquals(listOf("openverse_1", "openverse_2", "openverse_3", "archive_2"), merged.map { it.id })
    }

    @Test
    fun interleavesAllThreeDownloadableSourcesAndRespectsMaxItems() {
        val audius = listOf(
            DownloadableTrack("a1", "Track A1", "Artist A", source = MusicCatalogSource.AUDIUS, streamOrPageUrl = "https://api.audius.co/v1/tracks/1/stream"),
            DownloadableTrack("a2", "Track A2", "Artist A", source = MusicCatalogSource.AUDIUS, streamOrPageUrl = "https://api.audius.co/v1/tracks/2/stream")
        )
        val openverse = listOf(
            DownloadableTrack("o1", "Track O1", "Artist O", source = MusicCatalogSource.OPENVERSE, streamOrPageUrl = "https://cdn.openverse.org/o1.mp3"),
            DownloadableTrack("o2", "Track O2", "Artist O", source = MusicCatalogSource.OPENVERSE, streamOrPageUrl = "https://cdn.openverse.org/o2.mp3")
        )
        val archive = listOf(
            DownloadableTrack("r1", "Track R1", "Artist R", source = MusicCatalogSource.ARCHIVE, streamOrPageUrl = "https://archive.org/details/r1")
        )

        val merged = MusicCatalogDownloaderEngine.mergeDownloadableTracks(audius, openverse, archive, maxItems = 4)
        assertEquals(4, merged.size)
        assertEquals(listOf("a1", "o1", "o2", "r1"), merged.map { it.id })
    }
}
