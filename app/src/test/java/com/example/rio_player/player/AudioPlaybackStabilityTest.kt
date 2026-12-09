package com.example.rio_player.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioPlaybackStabilityTest {

    @Test
    fun exoWindowBoundsKeepMediaSessionPayloadBoundedForLargeLibraries() {
        // Small playlists fit completely inside the window
        assertEquals(0 to 0, AudioPlayerManager.computeExoWindowBounds(0, 0))
        assertEquals(0 to 5, AudioPlayerManager.computeExoWindowBounds(5, 2))
        assertEquals(0 to 9, AudioPlayerManager.computeExoWindowBounds(9, 4))

        // Large 1,500-song library stays bounded to MAX_EXO_WINDOW_SIZE (9) items around target
        val (start0, end0) = AudioPlayerManager.computeExoWindowBounds(1500, 0)
        assertEquals(0, start0)
        assertEquals(AudioPlayerManager.MAX_EXO_WINDOW_SIZE, end0 - start0)

        val (startMid, endMid) = AudioPlayerManager.computeExoWindowBounds(1500, 750)
        assertEquals(750 - AudioPlayerManager.EXO_WINDOW_BACK, startMid)
        assertEquals(AudioPlayerManager.MAX_EXO_WINDOW_SIZE, endMid - startMid)
        assertTrue(750 in startMid until endMid)

        val (startEnd, endEnd) = AudioPlayerManager.computeExoWindowBounds(1500, 1499)
        assertEquals(1500, endEnd)
        assertEquals(AudioPlayerManager.MAX_EXO_WINDOW_SIZE, endEnd - startEnd)
        assertTrue(1499 in startEnd until endEnd)
    }

    @Test
    fun equalizerAvoidsDynamicsProcessingOnXiaomiHyperOsFamilyDevices() {
        assertTrue(EqualizerManager.shouldAvoidDynamicsProcessing("Xiaomi", "Redmi"))
        assertTrue(EqualizerManager.shouldAvoidDynamicsProcessing("xiaomi", "xiaomi"))
        assertTrue(EqualizerManager.shouldAvoidDynamicsProcessing("Xiaomi", "POCO"))
        assertTrue(EqualizerManager.shouldAvoidDynamicsProcessing("REDMI", "Redmi"))
        assertFalse(EqualizerManager.shouldAvoidDynamicsProcessing("samsung", "samsung"))
        assertFalse(EqualizerManager.shouldAvoidDynamicsProcessing("Google", "google"))
        assertFalse(EqualizerManager.shouldAvoidDynamicsProcessing("motorola", "motorola"))
    }

    @Test
    fun notificationArtworkSizeStaysCompactForBinderSafety() {
        assertTrue(ThemeArtworkGenerator.NOTIFICATION_ARTWORK_SIZE_PX <= 256)
    }
}
