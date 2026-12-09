package com.example.rio_player.data

import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL

/**
 * Provides a tamper-resistant wall-clock timestamp anchored to real internet time
 * (via HTTPS Date headers) and advanced using the hardware monotonic clock
 * [SystemClock.elapsedRealtime], which cannot be altered in Android Date & Time settings.
 */
object TrustedTimeManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val TIME_ENDPOINTS = listOf(
        "https://www.google.com/generate_204",
        "https://clients3.google.com/generate_204",
        "https://www.cloudflare.com/cdn-cgi/trace"
    )

    @Volatile
    private var syncedServerUtcMs: Long = 0L

    @Volatile
    private var syncedElapsedRealtimeMs: Long = 0L

    @Volatile
    private var isSyncing: Boolean = false

    fun hasVerifiedTime(): Boolean = syncedServerUtcMs > 0L

    /**
     * Returns the verified real-world UTC timestamp in milliseconds, or null if
     * internet time has not been verified yet in this session.
     * Immune to manual clock changes in Android Settings.
     */
    fun nowTrustedMillis(): Long? {
        val baseUtc = syncedServerUtcMs
        if (baseUtc <= 0L) return null
        val elapsedDelta = (SystemClock.elapsedRealtime() - syncedElapsedRealtimeMs).coerceAtLeast(0L)
        return baseUtc + elapsedDelta
    }

    /**
     * Triggers an asynchronous sync with HTTPS time servers if not already synced
     * (or if [force] is true).
     */
    fun syncAsync(force: Boolean = false) {
        if (!force && hasVerifiedTime()) return
        if (isSyncing) return
        isSyncing = true
        scope.launch {
            try {
                for (endpoint in TIME_ENDPOINTS) {
                    val serverMs = fetchHttpsDateMillis(endpoint)
                    if (serverMs != null && serverMs > 1_700_000_000_000L) {
                        syncedServerUtcMs = serverMs
                        syncedElapsedRealtimeMs = SystemClock.elapsedRealtime()
                        break
                    }
                }
            } finally {
                isSyncing = false
            }
        }
    }

    private fun fetchHttpsDateMillis(urlString: String): Long? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 5_000
                readTimeout = 5_000
                useCaches = false
                instanceFollowRedirects = false
            }
            connection.connect()
            val dateMs = connection.date
            if (dateMs > 0L) dateMs else null
        } catch (_: Exception) {
            null
        } finally {
            try {
                connection?.disconnect()
            } catch (_: Exception) {}
        }
    }
}
