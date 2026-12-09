package com.example.rio_player.data

import androidx.compose.ui.graphics.Color
import com.example.rio_player.ui.model.Playlist
import com.example.rio_player.ui.model.Song

/**
 * Generates live, auto-updating Smart Playlists directly from the user's library,
 * listening statistics, and saved online tracks.
 */
object SmartPlaylistEngine {

    const val SMART_MOST_PLAYED = "smart_most_played"
    const val SMART_RECENTLY_ADDED = "smart_recently_added"
    const val SMART_NEVER_PLAYED = "smart_never_played"
    const val SMART_QUICK_TRACKS = "smart_quick_tracks"
    const val SMART_LONG_JOURNEY = "smart_long_journey"
    const val SMART_ONLINE_MIX = "smart_online_mix"

    fun buildSmartPlaylists(
        librarySongs: List<Song>,
        statsSnapshot: ListeningStatsSnapshot,
        onlineSongs: List<Song> = emptyList(),
        maxPerList: Int = 40
    ): List<Playlist> {
        val localSongs = librarySongs.filter { !it.isOnline && it.id != "default" }
        val byId = localSongs.associateBy { it.id }
        val statsById = statsSnapshot.allTimeTopSongs.associateBy { it.songId }

        val result = mutableListOf<Playlist>()

        // 1. Más Escuchadas (ordered by real accumulated listening time)
        val mostPlayedIds = statsSnapshot.allTimeTopSongs
            .asSequence()
            .filter { it.totalListenMs > 0L || it.playCount > 0 }
            .mapNotNull { entry -> byId[entry.songId]?.id }
            .distinct()
            .take(maxPerList)
            .toList()
        if (mostPlayedIds.isNotEmpty()) {
            result.add(
                Playlist(
                    id = SMART_MOST_PLAYED,
                    name = "Más Escuchadas 🔥",
                    description = "Automática • Tus temas con mayor tiempo de escucha",
                    songCount = mostPlayedIds.size,
                    gradientColors = listOf(Color(0xFFFF512F), Color(0xFFDD2476)),
                    songIds = mostPlayedIds,
                    isSmart = true
                )
            )
        }

        // 2. Recién Agregadas (newest audio files in your device)
        val recentIds = localSongs
            .sortedByDescending { it.dateAddedSeconds }
            .take(maxPerList)
            .map { it.id }
        if (recentIds.isNotEmpty()) {
            result.add(
                Playlist(
                    id = SMART_RECENTLY_ADDED,
                    name = "Recién Agregadas ✨",
                    description = "Automática • Últimas canciones añadidas a tu dispositivo",
                    songCount = recentIds.size,
                    gradientColors = listOf(Color(0xFF00C6FF), Color(0xFF0072FF)),
                    songIds = recentIds,
                    isSmart = true
                )
            )
        }

        // 3. Nunca Escuchadas (rediscover forgotten songs in your library)
        val neverPlayedIds = localSongs
            .filter { song ->
                val st = statsById[song.id]
                st == null || (st.playCount <= 0 && st.totalListenMs < 5_000L)
            }
            .take(maxPerList)
            .map { it.id }
        if (neverPlayedIds.isNotEmpty()) {
            result.add(
                Playlist(
                    id = SMART_NEVER_PLAYED,
                    name = "Por Descubrir 🆕",
                    description = "Automática • Canciones de tu biblioteca que aún no reproduces",
                    songCount = neverPlayedIds.size,
                    gradientColors = listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0)),
                    songIds = neverPlayedIds,
                    isSmart = true
                )
            )
        }

        // 4. Sesiones Rápidas (< 3 min)
        val quickIds = localSongs
            .filter { it.durationSeconds in 15..180 }
            .sortedBy { it.durationSeconds }
            .take(maxPerList)
            .map { it.id }
        if (quickIds.isNotEmpty()) {
            result.add(
                Playlist(
                    id = SMART_QUICK_TRACKS,
                    name = "Ritmo Rápido ⚡",
                    description = "Automática • Pistas dinámicas de 3 minutos o menos",
                    songCount = quickIds.size,
                    gradientColors = listOf(Color(0xFFF7971E), Color(0xFFFFD200)),
                    songIds = quickIds,
                    isSmart = true
                )
            )
        }

        // 5. Viajes Largos (>= 4 min)
        val longIds = localSongs
            .filter { it.durationSeconds >= 240 }
            .sortedByDescending { it.durationSeconds }
            .take(maxPerList)
            .map { it.id }
        if (longIds.isNotEmpty()) {
            result.add(
                Playlist(
                    id = SMART_LONG_JOURNEY,
                    name = "Viajes Largos 🌙",
                    description = "Automática • Pistas extensas de 4 minutos o más",
                    songCount = longIds.size,
                    gradientColors = listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
                    songIds = longIds,
                    isSmart = true
                )
            )
        }

        // 6. Mix Online (all online tracks saved in playlists)
        val uniqueOnlineIds = onlineSongs.map { it.id }.distinct().take(maxPerList)
        if (uniqueOnlineIds.isNotEmpty()) {
            result.add(
                Playlist(
                    id = SMART_ONLINE_MIX,
                    name = "Mix Online ☁️",
                    description = "Automática • Todas tus pistas online guardadas en un solo lugar",
                    songCount = uniqueOnlineIds.size,
                    gradientColors = listOf(Color(0xFF00B4DB), Color(0xFF0083B0)),
                    songIds = uniqueOnlineIds,
                    onlineSongCount = uniqueOnlineIds.size,
                    isSmart = true
                )
            )
        }

        return result
    }
}
