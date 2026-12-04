package com.example.rio_player.data

import android.content.Context
import android.content.SharedPreferences
import com.example.rio_player.widget.RioPlayerWidgetProvider

class PlaybackStateStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("rio_player_playback_state", Context.MODE_PRIVATE)

    fun saveLastSongId(songId: String) {
        prefs.edit().putString("last_song_id", songId).apply()
    }

    fun getLastSongId(): String? {
        return prefs.getString("last_song_id", null)
    }

    fun saveLastSongIndex(index: Int) {
        prefs.edit().putInt("last_song_index", index).apply()
    }

    fun getLastSongIndex(): Int {
        return prefs.getInt("last_song_index", 0)
    }

    fun saveLastPositionSeconds(seconds: Int) {
        prefs.edit().putInt("last_position_seconds", seconds).apply()
    }

    fun getLastPositionSeconds(): Int {
        return prefs.getInt("last_position_seconds", 0)
    }

    fun saveLastTheme(themeName: String) {
        val previous = prefs.getString("last_theme", null)
        if (previous == themeName) return
        prefs.edit().putString("last_theme", themeName).apply()
        runCatching { RioPlayerWidgetProvider.updateAllWidgets(appContext) }
    }

    /**
     * Batches playback metadata writes into a single async SharedPreferences transaction
     * so multiple properties never trigger separate disk edits.
     */
    fun savePlaybackMetadataBatch(
        songId: String?,
        songIndex: Int?,
        repeatMode: String,
        isShuffle: Boolean,
        isCensored: Boolean,
        sortMode: String
    ) {
        val editor = prefs.edit()
        if (songId != null) editor.putString("last_song_id", songId)
        if (songIndex != null) editor.putInt("last_song_index", songIndex)
        editor
            .putString("repeat_mode", repeatMode)
            .putBoolean("is_shuffle", isShuffle)
            .putBoolean("is_censored_shuffle", isCensored)
            .putString("sort_mode", sortMode)
            .apply()
    }

    fun getLastTheme(): String {
        return prefs.getString("last_theme", "KRIX_OTTER_BLUE") ?: "KRIX_OTTER_BLUE"
    }

    fun saveRepeatMode(mode: String) {
        prefs.edit().putString("repeat_mode", mode).apply()
    }

    fun getRepeatMode(): String {
        return prefs.getString("repeat_mode", "OFF") ?: "OFF"
    }

    fun saveIsShuffle(isShuffle: Boolean) {
        prefs.edit().putBoolean("is_shuffle", isShuffle).apply()
    }

    fun getIsShuffle(): Boolean {
        return prefs.getBoolean("is_shuffle", false)
    }

    fun saveIsCensoredShuffle(isCensored: Boolean) {
        prefs.edit().putBoolean("is_censored_shuffle", isCensored).apply()
    }

    fun getIsCensoredShuffle(): Boolean {
        return prefs.getBoolean("is_censored_shuffle", false)
    }

    fun saveBlockedFolders(blockedSet: Set<String>) {
        prefs.edit().putStringSet("blocked_folders", blockedSet).apply()
    }

    fun getBlockedFolders(): Set<String> {
        return prefs.getStringSet("blocked_folders", emptySet()) ?: emptySet()
    }

    fun saveSortMode(modeName: String) {
        prefs.edit().putString("sort_mode", modeName).apply()
    }

    fun getSortMode(): String {
        return prefs.getString("sort_mode", "ALPHABETICAL") ?: "ALPHABETICAL"
    }

    fun saveSegmentStartSeconds(seconds: Int) {
        prefs.edit().putInt("segment_start_seconds", seconds).apply()
    }

    fun getSegmentStartSeconds(): Int {
        return prefs.getInt("segment_start_seconds", 0)
    }

    fun saveSegmentEndSeconds(seconds: Int) {
        prefs.edit().putInt("segment_end_seconds", seconds).apply()
    }

    fun getSegmentEndSeconds(): Int {
        return prefs.getInt("segment_end_seconds", 30)
    }

    fun saveSongSegmentConfig(songId: String, enabled: Boolean, startSec: Int, endSec: Int) {
        prefs.edit()
            .putBoolean("segment_enabled_$songId", enabled)
            .putInt("segment_start_$songId", startSec)
            .putInt("segment_end_$songId", endSec)
            .apply()
    }

    fun getSongSegmentEnabled(songId: String): Boolean {
        return prefs.getBoolean("segment_enabled_$songId", false)
    }

    fun getSongSegmentStart(songId: String): Int {
        return prefs.getInt("segment_start_$songId", 0)
    }

    fun getSongSegmentEnd(songId: String, defaultDuration: Int): Int {
        return prefs.getInt("segment_end_$songId", (defaultDuration / 2).coerceAtLeast(15))
    }

    fun savePlaybackSpeed(speed: Float) {
        prefs.edit().putFloat("playback_speed", speed.coerceIn(0.5f, 10.0f)).apply()
    }

    fun getPlaybackSpeed(): Float {
        return prefs.getFloat("playback_speed", 1.0f).coerceIn(0.5f, 10.0f)
    }

    fun saveSeekStepSeconds(seconds: Int) {
        prefs.edit().putInt("seek_step_seconds", seconds.coerceIn(3, 60)).apply()
    }

    fun getSeekStepSeconds(): Int {
        return prefs.getInt("seek_step_seconds", 10).coerceIn(3, 60)
    }

    fun saveNotificationControlMode(mode: String) {
        val valid = if (mode == NOTIFICATION_MODE_MODES) NOTIFICATION_MODE_MODES else NOTIFICATION_MODE_SEEK
        prefs.edit().putString("notification_control_mode", valid).apply()
    }

    fun getNotificationControlMode(): String {
        return prefs.getString("notification_control_mode", NOTIFICATION_MODE_SEEK) ?: NOTIFICATION_MODE_SEEK
    }

    fun hasSeenWelcomeOnboarding(): Boolean {
        return prefs.getBoolean("has_seen_welcome_onboarding", false)
    }

    fun setHasSeenWelcomeOnboarding(seen: Boolean) {
        prefs.edit().putBoolean("has_seen_welcome_onboarding", seen).apply()
    }

    fun getUnlockedDeveloperThemes(): Set<String> {
        return prefs.getStringSet("unlocked_dev_themes", emptySet())?.toSet() ?: emptySet()
    }

    fun unlockDeveloperTheme(themeName: String) {
        val updated = getUnlockedDeveloperThemes() + themeName
        prefs.edit().putStringSet("unlocked_dev_themes", updated).apply()
    }

    fun isTempAdminThemesUnlocked(): Boolean {
        return prefs.getBoolean("temp_admin_themes_unlocked", false)
    }

    fun setTempAdminThemesUnlocked(unlocked: Boolean) {
        prefs.edit().putBoolean("temp_admin_themes_unlocked", unlocked).apply()
    }

    fun getActiveSeason(): String {
        return prefs.getString("active_season", "NONE") ?: "NONE"
    }

    fun saveActiveSeason(season: String) {
        prefs.edit().putString("active_season", season).apply()
    }

    fun isSnowEffectEnabled(): Boolean {
        return prefs.getBoolean("snow_effect_enabled", true)
    }

    fun saveSnowEffectEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("snow_effect_enabled", enabled).apply()
    }

    fun isChristmasMasterEnabled(): Boolean {
        return prefs.getBoolean("christmas_master_enabled", true)
    }

    fun saveChristmasMasterEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("christmas_master_enabled", enabled).apply()
    }

    fun isChristmasWelcomeEnabled(): Boolean {
        return prefs.getBoolean("christmas_welcome_enabled", true)
    }

    fun saveChristmasWelcomeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("christmas_welcome_enabled", enabled).apply()
    }

    fun isChristmasPlaylistIconsEnabled(): Boolean {
        return prefs.getBoolean("christmas_playlist_icons_enabled", true)
    }

    fun saveChristmasPlaylistIconsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("christmas_playlist_icons_enabled", enabled).apply()
    }

    fun isChristmasFolderIconsEnabled(): Boolean {
        return prefs.getBoolean("christmas_folder_icons_enabled", true)
    }

    fun saveChristmasFolderIconsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("christmas_folder_icons_enabled", enabled).apply()
    }

    fun isPlaylistsGridView(): Boolean {
        return prefs.getBoolean("playlists_grid_view", true)
    }

    fun savePlaylistsGridView(isGrid: Boolean) {
        prefs.edit().putBoolean("playlists_grid_view", isGrid).apply()
    }

    fun isFoldersGridView(): Boolean {
        return prefs.getBoolean("folders_grid_view", true)
    }

    fun saveFoldersGridView(isGrid: Boolean) {
        prefs.edit().putBoolean("folders_grid_view", isGrid).apply()
    }

    fun hasSeenChristmasWelcome(): Boolean {
        return prefs.getBoolean("has_seen_christmas_welcome", false)
    }

    fun setHasSeenChristmasWelcome(seen: Boolean) {
        prefs.edit().putBoolean("has_seen_christmas_welcome", seen).apply()
    }

    fun getMichDevVinylStyle(): String {
        return prefs.getString("mich_dev_vinyl_style", "PARTY_STAR_BOARD") ?: "PARTY_STAR_BOARD"
    }

    fun saveMichDevVinylStyle(styleName: String) {
        prefs.edit().putString("mich_dev_vinyl_style", styleName).apply()
    }

    fun getKrisDevVinylStyle(): String {
        return prefs.getString("kris_dev_vinyl_style", "CYBER_COBALT") ?: "CYBER_COBALT"
    }

    fun saveKrisDevVinylStyle(styleName: String) {
        prefs.edit().putString("kris_dev_vinyl_style", styleName).apply()
    }

    fun getTitoDevVinylStyle(): String {
        return prefs.getString("tito_dev_vinyl_style", "SAKURA_STARLIGHT") ?: "SAKURA_STARLIGHT"
    }

    fun saveTitoDevVinylStyle(styleName: String) {
        prefs.edit().putString("tito_dev_vinyl_style", styleName).apply()
    }

    companion object {
        const val NOTIFICATION_MODE_SEEK = "SEEK"
        const val NOTIFICATION_MODE_MODES = "MODES"
    }
}
