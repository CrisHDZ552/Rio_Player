package com.example.rio_player.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.example.rio_player.R

/**
 * Lightweight sound-effect player for special achievement unlocks (e.g. `res/raw/has_conseguido_el_token_pirata.mp3`).
 * Uses direct `R.raw` references for bundled clips (preventing R8/resource-shrinking removal in release builds)
 * with a dynamic `getIdentifier` fallback, plays on [AudioAttributes.USAGE_MEDIA] so it remains audible
 * even when the device is on vibrate/silent, and always releases native resources cleanly.
 */
object AchievementSoundPlayer {

    private const val TAG = "AchievementSoundPlayer"
    private val lock = Any()
    private var activePlayer: MediaPlayer? = null

    private fun resolveRawResId(appContext: Context, rawResName: String): Int {
        return when (rawResName.trim().lowercase()) {
            "has_conseguido_el_token_pirata" -> R.raw.has_conseguido_el_token_pirata
            else -> appContext.resources.getIdentifier(rawResName, "raw", appContext.packageName)
        }
    }

    fun playRawSound(context: Context, rawResName: String, volume: Float = 0.35f): Boolean {
        if (rawResName.isBlank()) return false
        val appContext = context.applicationContext
        val resId = resolveRawResId(appContext, rawResName)
        if (resId == 0) {
            Log.d(TAG, "Raw sound resource '$rawResName' not bundled yet; skipping playback.")
            return false
        }

        val clampedVolume = volume.coerceIn(0f, 1f)
        return try {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            val player = MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                setVolume(clampedVolume, clampedVolume)
                val afd = try {
                    appContext.resources.openRawResourceFd(resId)
                } catch (_: Exception) {
                    null
                }
                if (afd != null) {
                    afd.use { descriptor ->
                        setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
                    }
                } else {
                    val uri = Uri.parse("android.resource://${appContext.packageName}/$resId")
                    setDataSource(appContext, uri)
                }
                setOnCompletionListener { mp -> releasePlayer(mp) }
                setOnErrorListener { mp, what, extra ->
                    Log.w(TAG, "MediaPlayer error ($what/$extra) for '$rawResName'")
                    releasePlayer(mp)
                    true
                }
                prepare()
            }

            synchronized(lock) {
                releasePlayerLocked(activePlayer)
                activePlayer = player
            }
            player.start()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed playing achievement sound '$rawResName'", e)
            false
        }
    }

    fun stop() {
        synchronized(lock) {
            releasePlayerLocked(activePlayer)
            activePlayer = null
        }
    }

    private fun releasePlayer(player: MediaPlayer?) {
        synchronized(lock) {
            if (activePlayer === player) {
                activePlayer = null
            }
            releasePlayerLocked(player)
        }
    }

    private fun releasePlayerLocked(player: MediaPlayer?) {
        if (player == null) return
        try {
            if (player.isPlaying) player.stop()
        } catch (_: Exception) {}
        try {
            player.release()
        } catch (_: Exception) {}
    }
}
