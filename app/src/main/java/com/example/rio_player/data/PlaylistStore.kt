package com.example.rio_player.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import com.example.rio_player.ui.model.Playlist
import com.example.rio_player.ui.model.Song
import org.json.JSONArray
import org.json.JSONObject

class PlaylistStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("rio_player_playlists_store", Context.MODE_PRIVATE)

    fun savePlaylists(playlists: List<Playlist>) {
        val jsonArray = JSONArray()
        for (p in playlists) {
            val obj = JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("description", p.description)
                put("songCount", p.songIds.size)
                put("songIds", JSONArray(p.songIds))
                put("gradientColor1", p.gradientColors.firstOrNull()?.toArgbHex() ?: "#8E2DE2")
                put("gradientColor2", p.gradientColors.lastOrNull()?.toArgbHex() ?: "#4A00E0")
                if (!p.coverImagePath.isNullOrBlank()) {
                    put("coverImagePath", p.coverImagePath)
                }
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString("playlists_json", jsonArray.toString()).apply()
    }

    fun getPlaylists(): List<Playlist> {
        val jsonStr = prefs.getString("playlists_json", null) ?: return defaultPlaylists()
        try {
            val jsonArray = JSONArray(jsonStr)
            val list = mutableListOf<Playlist>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val songIdsArray = obj.optJSONArray("songIds")
                val songIds = mutableListOf<String>()
                if (songIdsArray != null) {
                    for (j in 0 until songIdsArray.length()) {
                        songIds.add(songIdsArray.getString(j))
                    }
                }
                val c1Str = obj.optString("gradientColor1", "#8E2DE2")
                val c2Str = obj.optString("gradientColor2", "#4A00E0")
                val coverPath = obj.optString("coverImagePath", "").trim().takeIf { it.isNotEmpty() }
                list.add(
                    Playlist(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        description = obj.optString("description", ""),
                        songCount = songIds.size,
                        gradientColors = listOf(parseHexColor(c1Str), parseHexColor(c2Str)),
                        songIds = songIds,
                        coverImagePath = coverPath
                    )
                )
            }
            return list
        } catch (_: Exception) {
            return defaultPlaylists()
        }
    }

    fun saveFavoriteSongIds(favoriteIds: Set<String>) {
        prefs.edit().putStringSet("favorite_song_ids", favoriteIds).apply()
    }

    fun getFavoriteSongIds(): Set<String> {
        return prefs.getStringSet("favorite_song_ids", emptySet()) ?: emptySet()
    }

    fun hasMigratedStandaloneOnlineTracks(): Boolean {
        return prefs.getBoolean("migrated_standalone_online_v1", false)
    }

    fun markStandaloneOnlineTracksMigrated() {
        prefs.edit().putBoolean("migrated_standalone_online_v1", true).apply()
    }

    private fun defaultPlaylists(): List<Playlist> {
        return listOf(
            Playlist(
                id = "favorites",
                name = "Mis Favoritas 💖",
                description = "Canciones guardadas como favoritas",
                songCount = 0,
                gradientColors = listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0)),
                songIds = emptyList()
            ),
            Playlist(
                id = "pop_hits",
                name = "Éxitos del Pop ⚡",
                description = "Las mejores canciones pop del momento",
                songCount = 0,
                gradientColors = listOf(Color(0xFFFF416C), Color(0xFFFF4B2B)),
                songIds = emptyList()
            ),
            Playlist(
                id = "chill",
                name = "Chill & Relax ☕",
                description = "Música tranquila para relajarte",
                songCount = 0,
                gradientColors = listOf(Color(0xFF00B4DB), Color(0xFF0083B0)),
                songIds = emptyList()
            ),
            Playlist(
                id = "workout",
                name = "Gym & Entrenamiento 🏋️",
                description = "Energía pura para entrenar",
                songCount = 0,
                gradientColors = listOf(Color(0xFFF7971E), Color(0xFFFFD200)),
                songIds = emptyList()
            )
        )
    }

    private fun Color.toArgbHex(): String {
        val a = (this.alpha * 255).toInt()
        val r = (this.red * 255).toInt()
        val g = (this.green * 255).toInt()
        val b = (this.blue * 255).toInt()
        return String.format("#%02X%02X%02X%02X", a, r, g, b)
    }

    private fun parseHexColor(hex: String): Color {
        return try {
            val argb = android.graphics.Color.parseColor(hex)
            Color(argb)
        } catch (_: Exception) {
            Color(0xFF8E2DE2)
        }
    }

    companion object {
        /**
         * Creates a new [Playlist] pre-populated with all valid distinct song IDs from [folderSongs],
         * preserving the order provided by the folder view.
         */
        fun buildPlaylistFromFolder(
            id: String,
            name: String,
            description: String,
            folderSongs: List<Song>,
            gradientColors: List<Color>,
            coverImagePath: String? = null
        ): Playlist {
            val distinctSongIds = folderSongs
                .map { it.id }
                .filter { it.isNotBlank() && it != "default" }
                .distinct()
            return Playlist(
                id = id,
                name = name,
                description = description,
                songCount = distinctSongIds.size,
                gradientColors = gradientColors,
                songIds = distinctSongIds,
                coverImagePath = coverImagePath
            )
        }

        /**
         * Appends any songs from [folderSongs] not already present in [playlist], preserving order.
         * Returns the updated [Playlist] paired with the count of newly added tracks.
         */
        fun mergeFolderSongsIntoPlaylist(
            playlist: Playlist,
            folderSongs: List<Song>
        ): Pair<Playlist, Int> {
            val existingSet = playlist.songIds.toHashSet()
            val newIds = folderSongs
                .map { it.id }
                .filter { it.isNotBlank() && it != "default" && existingSet.add(it) }
            if (newIds.isEmpty()) return playlist to 0
            val merged = playlist.songIds + newIds
            return playlist.copy(songIds = merged, songCount = merged.size) to newIds.size
        }
    }
}
