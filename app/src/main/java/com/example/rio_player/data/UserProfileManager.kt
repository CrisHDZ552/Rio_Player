package com.example.rio_player.data

import android.content.Context
import android.content.SharedPreferences

class UserProfileManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("rio_player_user_profile", Context.MODE_PRIVATE)

    fun getUserName(): String {
        return prefs.getString(KEY_USER_NAME, DEFAULT_NAME) ?: DEFAULT_NAME
    }

    fun saveUserName(name: String) {
        prefs.edit().putString(KEY_USER_NAME, name.ifBlank { DEFAULT_NAME }).apply()
    }

    fun getUserAvatar(): String {
        return prefs.getString(KEY_USER_AVATAR, "🎵") ?: "🎵"
    }

    fun saveUserAvatar(avatar: String) {
        prefs.edit().putString(KEY_USER_AVATAR, avatar).apply()
    }

    fun getUserAvatarUri(): String? {
        return prefs.getString(KEY_USER_AVATAR_URI, null)
    }

    fun saveUserAvatarUri(uri: String?) {
        if (uri.isNullOrEmpty()) {
            prefs.edit()
                .remove(KEY_USER_AVATAR_URI)
                .remove(KEY_AVATAR_SCALE)
                .remove(KEY_AVATAR_OFFSET_X)
                .remove(KEY_AVATAR_OFFSET_Y)
                .apply()
        } else {
            prefs.edit().putString(KEY_USER_AVATAR_URI, uri).apply()
        }
    }

    fun saveAvatarFraming(scale: Float, normOffsetX: Float, normOffsetY: Float) {
        prefs.edit()
            .putFloat(KEY_AVATAR_SCALE, scale.coerceIn(1f, 4f))
            .putFloat(KEY_AVATAR_OFFSET_X, normOffsetX.coerceIn(-1f, 1f))
            .putFloat(KEY_AVATAR_OFFSET_Y, normOffsetY.coerceIn(-1f, 1f))
            .apply()
    }

    fun getAvatarScale(): Float = prefs.getFloat(KEY_AVATAR_SCALE, 1f).coerceIn(1f, 4f)

    fun getAvatarOffsetX(): Float = prefs.getFloat(KEY_AVATAR_OFFSET_X, 0f).coerceIn(-1f, 1f)

    fun getAvatarOffsetY(): Float = prefs.getFloat(KEY_AVATAR_OFFSET_Y, 0f).coerceIn(-1f, 1f)

    companion object {
        const val DEFAULT_NAME = "Lapiz Tola"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_AVATAR = "user_avatar"
        private const val KEY_USER_AVATAR_URI = "user_avatar_uri"
        private const val KEY_AVATAR_SCALE = "user_avatar_scale"
        private const val KEY_AVATAR_OFFSET_X = "user_avatar_offset_x"
        private const val KEY_AVATAR_OFFSET_Y = "user_avatar_offset_y"

        val AVATAR_PRESETS = listOf(
            "🎵", "🎧", "⚡", "🦊", "🚀", "🦦", "🐱", "🎛️",
            "👾", "✨", "🎮", "🔥", "👑", "🦝"
        )

        fun getRequiredLevelForAvatar(avatarEmoji: String): Int {
            return when (avatarEmoji) {
                "🎵" -> 1
                "🎧" -> 2
                "⚡" -> 3
                "🦊" -> 4
                "🚀" -> 5
                "🦦" -> 6
                "🐱" -> 7
                "🎛️" -> 8
                "👾" -> 9
                "✨" -> 10
                "🎮" -> 11
                "🔥" -> 12
                "👑" -> 14
                "🦝" -> 15
                else -> 1
            }
        }
    }
}
