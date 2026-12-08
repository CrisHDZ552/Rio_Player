package com.example.rio_player.data

import android.content.Context
import android.content.SharedPreferences
import com.example.rio_player.ui.model.PlayerThemeOption
import com.example.rio_player.widget.RioPlayerWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
        val clamped = speed.coerceIn(0.5f, 10.0f)
        val editor = prefs.edit().putFloat("playback_speed", clamped)
        if (clamped > 1.05f) {
            editor.putBoolean("has_increased_playback_speed", true)
        } else if (clamped < 0.95f) {
            editor.putBoolean("has_decreased_playback_speed", true)
        }
        editor.apply()
    }

    fun getPlaybackSpeed(): Float {
        return prefs.getFloat("playback_speed", 1.0f).coerceIn(0.5f, 10.0f)
    }

    fun hasIncreasedPlaybackSpeed(): Boolean {
        return prefs.getBoolean("has_increased_playback_speed", false)
    }

    fun hasDecreasedPlaybackSpeed(): Boolean {
        return prefs.getBoolean("has_decreased_playback_speed", false)
    }

    fun markPlaybackSpeedIncreased() {
        prefs.edit().putBoolean("has_increased_playback_speed", true).apply()
    }

    fun markPlaybackSpeedDecreased() {
        prefs.edit().putBoolean("has_decreased_playback_speed", true).apply()
    }

    fun markSongShared() {
        prefs.edit().putBoolean("has_shared_song", true).apply()
        _sharedSongFlow.value = true
    }

    fun clearSongShared() {
        prefs.edit().putBoolean("has_shared_song", false).apply()
        _sharedSongFlow.value = false
    }

    fun hasSharedSong(): Boolean {
        val shared = prefs.getBoolean("has_shared_song", false)
        if (shared && !_sharedSongFlow.value) {
            _sharedSongFlow.value = true
        }
        return shared
    }

    fun markPlayedTopSongOnDec31() {
        prefs.edit().putBoolean("has_played_top_song_on_dec31", true).apply()
        _playedTopSongOnDec31Flow.value = true
    }

    fun clearPlayedTopSongOnDec31() {
        prefs.edit().putBoolean("has_played_top_song_on_dec31", false).apply()
        _playedTopSongOnDec31Flow.value = false
    }

    fun hasPlayedTopSongOnDec31(): Boolean {
        val played = prefs.getBoolean("has_played_top_song_on_dec31", false)
        if (played && !_playedTopSongOnDec31Flow.value) {
            _playedTopSongOnDec31Flow.value = true
        }
        return played
    }

    fun markBugReported() {
        prefs.edit().putBoolean("has_reported_bug", true).apply()
        _reportedBugFlow.value = true
    }

    fun clearBugReported() {
        prefs.edit().putBoolean("has_reported_bug", false).apply()
        _reportedBugFlow.value = false
    }

    fun hasReportedBug(): Boolean {
        val reported = prefs.getBoolean("has_reported_bug", false)
        if (reported && !_reportedBugFlow.value) {
            _reportedBugFlow.value = true
        }
        return reported
    }

    fun markPirateTokenFound() {
        prefs.edit().putBoolean("has_found_pirate_token", true).apply()
        _pirateTokenFoundFlow.value = true
    }

    fun clearPirateTokenFound() {
        prefs.edit().putBoolean("has_found_pirate_token", false).apply()
        _pirateTokenFoundFlow.value = false
    }

    fun hasFoundPirateToken(): Boolean {
        val found = prefs.getBoolean("has_found_pirate_token", false)
        if (found && !_pirateTokenFoundFlow.value) {
            _pirateTokenFoundFlow.value = true
        }
        return found
    }

    fun markWrappedOpened() {
        prefs.edit().putBoolean("has_opened_wrapped", true).apply()
        _wrappedOpenedFlow.value = true
    }

    fun clearWrappedOpened() {
        prefs.edit().putBoolean("has_opened_wrapped", false).apply()
        _wrappedOpenedFlow.value = false
    }

    fun hasOpenedWrapped(): Boolean {
        val opened = prefs.getBoolean("has_opened_wrapped", false)
        if (opened && !_wrappedOpenedFlow.value) {
            _wrappedOpenedFlow.value = true
        }
        return opened
    }

    fun markPausedAtTwelve() {
        prefs.edit().putBoolean("has_paused_at_twelve", true).apply()
        _pausedAtTwelveFlow.value = true
    }

    fun clearPausedAtTwelve() {
        prefs.edit().putBoolean("has_paused_at_twelve", false).apply()
        _pausedAtTwelveFlow.value = false
    }

    fun hasPausedAtTwelve(): Boolean {
        val paused = prefs.getBoolean("has_paused_at_twelve", false)
        if (paused && !_pausedAtTwelveFlow.value) {
            _pausedAtTwelveFlow.value = true
        }
        return paused
    }

    fun markFinalHoursListened() {
        prefs.edit().putBoolean("has_listened_final_hours", true).apply()
        _finalHoursListenedFlow.value = true
    }

    fun clearFinalHoursListened() {
        prefs.edit().putBoolean("has_listened_final_hours", false).apply()
        _finalHoursListenedFlow.value = false
    }

    fun hasListenedFinalHours(): Boolean {
        val listened = prefs.getBoolean("has_listened_final_hours", false)
        if (listened && !_finalHoursListenedFlow.value) {
            _finalHoursListenedFlow.value = true
        }
        return listened
    }

    fun markAdWatched() {
        prefs.edit().putBoolean("has_watched_ad", true).apply()
        _adWatchedFlow.value = true
    }

    fun clearAdWatched() {
        prefs.edit().putBoolean("has_watched_ad", false).apply()
        _adWatchedFlow.value = false
    }

    fun hasWatchedAd(): Boolean {
        val watched = prefs.getBoolean("has_watched_ad", false)
        if (watched && !_adWatchedFlow.value) {
            _adWatchedFlow.value = true
        }
        return watched
    }

    fun markMysteryModeUnlocked() {
        prefs.edit().putBoolean("has_unlocked_mystery_mode", true).apply()
        _mysteryModeUnlockedFlow.value = true
    }

    fun clearMysteryModeUnlocked() {
        prefs.edit().putBoolean("has_unlocked_mystery_mode", false).apply()
        _mysteryModeUnlockedFlow.value = false
    }

    fun hasUnlockedMysteryMode(): Boolean {
        val unlocked = prefs.getBoolean("has_unlocked_mystery_mode", false)
        if (unlocked && !_mysteryModeUnlockedFlow.value) {
            _mysteryModeUnlockedFlow.value = true
        }
        return unlocked
    }

    fun markUsedMysteryInPlaylistOrFolder() {
        prefs.edit().putBoolean("has_used_mystery_in_playlist_or_folder", true).apply()
        _usedMysteryInPlaylistOrFolderFlow.value = true
    }

    fun clearUsedMysteryInPlaylistOrFolder() {
        prefs.edit().putBoolean("has_used_mystery_in_playlist_or_folder", false).apply()
        _usedMysteryInPlaylistOrFolderFlow.value = false
    }

    fun hasUsedMysteryInPlaylistOrFolder(): Boolean {
        val used = prefs.getBoolean("has_used_mystery_in_playlist_or_folder", false)
        if (used && !_usedMysteryInPlaylistOrFolderFlow.value) {
            _usedMysteryInPlaylistOrFolderFlow.value = true
        }
        return used
    }

    fun markUsernameChanged() {
        prefs.edit().putBoolean("has_changed_username", true).apply()
        _usernameChangedFlow.value = true
    }

    fun clearUsernameChanged() {
        prefs.edit().putBoolean("has_changed_username", false).apply()
        _usernameChangedFlow.value = false
    }

    fun hasChangedUsername(): Boolean {
        val changed = prefs.getBoolean("has_changed_username", false)
        if (changed && !_usernameChangedFlow.value) {
            _usernameChangedFlow.value = true
        }
        return changed
    }

    fun markListenedMexicoIndependence() {
        prefs.edit().putBoolean("has_listened_mexico_independence", true).apply()
        _mexicoIndependenceListenedFlow.value = true
    }

    fun clearListenedMexicoIndependence() {
        prefs.edit().putBoolean("has_listened_mexico_independence", false).apply()
        _mexicoIndependenceListenedFlow.value = false
    }

    fun hasListenedMexicoIndependence(): Boolean {
        val listened = prefs.getBoolean("has_listened_mexico_independence", false)
        if (listened && !_mexicoIndependenceListenedFlow.value) {
            _mexicoIndependenceListenedFlow.value = true
        }
        return listened
    }

    fun markShakenToChangeSong() {
        prefs.edit().putBoolean("has_shaken_to_change_song", true).apply()
        _shakenToChangeSongFlow.value = true
    }

    fun clearShakenToChangeSong() {
        prefs.edit().putBoolean("has_shaken_to_change_song", false).apply()
        _shakenToChangeSongFlow.value = false
    }

    fun hasShakenToChangeSong(): Boolean {
        val shaken = prefs.getBoolean("has_shaken_to_change_song", false)
        if (shaken && !_shakenToChangeSongFlow.value) {
            _shakenToChangeSongFlow.value = true
        }
        return shaken
    }

    fun markSearchedOnlyF() {
        prefs.edit().putBoolean("has_searched_only_f", true).apply()
        _searchedOnlyFFlow.value = true
    }

    fun clearSearchedOnlyF() {
        prefs.edit().putBoolean("has_searched_only_f", false).apply()
        _searchedOnlyFFlow.value = false
    }

    fun hasSearchedOnlyF(): Boolean {
        val searched = prefs.getBoolean("has_searched_only_f", false)
        if (searched && !_searchedOnlyFFlow.value) {
            _searchedOnlyFFlow.value = true
        }
        return searched
    }

    fun markCheckedUpdateUpToDate() {
        prefs.edit().putBoolean("has_checked_update_up_to_date", true).apply()
        _checkedUpdateUpToDateFlow.value = true
    }

    fun clearCheckedUpdateUpToDate() {
        prefs.edit().putBoolean("has_checked_update_up_to_date", false).apply()
        _checkedUpdateUpToDateFlow.value = false
    }

    fun hasCheckedUpdateUpToDate(): Boolean {
        val checked = prefs.getBoolean("has_checked_update_up_to_date", false)
        if (checked && !_checkedUpdateUpToDateFlow.value) {
            _checkedUpdateUpToDateFlow.value = true
        }
        return checked
    }

    fun markLevel3FpsRewardClaimed() {
        prefs.edit().putBoolean("claimed_level3_fps_reward", true).apply()
        _level3FpsRewardClaimedFlow.value = true
    }

    fun clearLevel3FpsRewardClaimed() {
        prefs.edit().putBoolean("claimed_level3_fps_reward", false).apply()
        _level3FpsRewardClaimedFlow.value = false
    }

    fun hasClaimedLevel3FpsReward(): Boolean {
        val claimed = prefs.getBoolean("claimed_level3_fps_reward", false)
        if (claimed && !_level3FpsRewardClaimedFlow.value) {
            _level3FpsRewardClaimedFlow.value = true
        }
        return claimed
    }

    fun isCobaltVinylEquipped(): Boolean {
        val equipped = prefs.getBoolean("cobalt_vinyl_equipped", false)
        if (equipped != _cobaltVinylEquippedFlow.value) {
            _cobaltVinylEquippedFlow.value = equipped
        }
        return equipped
    }

    fun setCobaltVinylEquipped(equipped: Boolean) {
        prefs.edit().putBoolean("cobalt_vinyl_equipped", equipped).apply()
        _cobaltVinylEquippedFlow.value = equipped
    }

    fun clearAllAchievementActionFlags() {
        prefs.edit()
            .putBoolean("has_shared_song", false)
            .putBoolean("has_played_top_song_on_dec31", false)
            .putBoolean("has_reported_bug", false)
            .putBoolean("has_found_pirate_token", false)
            .putBoolean("has_opened_wrapped", false)
            .putBoolean("has_paused_at_twelve", false)
            .putBoolean("has_listened_final_hours", false)
            .putBoolean("has_watched_ad", false)
            .putBoolean("has_unlocked_mystery_mode", false)
            .putBoolean("has_used_mystery_in_playlist_or_folder", false)
            .putBoolean("has_changed_username", false)
            .putBoolean("has_listened_mexico_independence", false)
            .putBoolean("has_shaken_to_change_song", false)
            .putBoolean("has_searched_only_f", false)
            .putBoolean("has_checked_update_up_to_date", false)
            .apply()
        _sharedSongFlow.value = false
        _playedTopSongOnDec31Flow.value = false
        _reportedBugFlow.value = false
        _pirateTokenFoundFlow.value = false
        _wrappedOpenedFlow.value = false
        _pausedAtTwelveFlow.value = false
        _finalHoursListenedFlow.value = false
        _adWatchedFlow.value = false
        _mysteryModeUnlockedFlow.value = false
        _usedMysteryInPlaylistOrFolderFlow.value = false
        _usernameChangedFlow.value = false
        _mexicoIndependenceListenedFlow.value = false
        _shakenToChangeSongFlow.value = false
        _searchedOnlyFFlow.value = false
        _checkedUpdateUpToDateFlow.value = false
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

    /**
     * Security lock on app close/start: locks all developer themes except the one currently active.
     * If the user is not using any developer theme, all developer themes are relocked.
     */
    fun lockDeveloperThemesExceptActive(activeThemeName: String) {
        val devThemeNames = PlayerThemeOption.entries
            .filter { it.themeCategory == "DEVELOPER" }
            .map { it.name }
            .toSet()

        val isCurrentlyUsingDevTheme = devThemeNames.contains(activeThemeName)
        val remainingUnlocked = if (isCurrentlyUsingDevTheme) {
            setOf(activeThemeName)
        } else {
            emptySet()
        }

        prefs.edit()
            .putStringSet("unlocked_dev_themes", remainingUnlocked)
            .putBoolean("temp_admin_themes_unlocked", false)
            .putBoolean("temp_admin_icons_unlocked", false)
            .apply()
    }

    fun isTempAdminThemesUnlocked(): Boolean {
        return prefs.getBoolean("temp_admin_themes_unlocked", false)
    }

    fun setTempAdminThemesUnlocked(unlocked: Boolean) {
        prefs.edit().putBoolean("temp_admin_themes_unlocked", unlocked).apply()
    }

    fun isTempAdminIconsUnlocked(): Boolean {
        return prefs.getBoolean("temp_admin_icons_unlocked", false)
    }

    fun setTempAdminIconsUnlocked(unlocked: Boolean) {
        prefs.edit().putBoolean("temp_admin_icons_unlocked", unlocked).apply()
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

    fun getJoelDevVinylStyle(): String {
        return prefs.getString("joel_dev_vinyl_style", "GARNET_PASTURE") ?: "GARNET_PASTURE"
    }

    fun saveJoelDevVinylStyle(styleName: String) {
        prefs.edit().putString("joel_dev_vinyl_style", styleName).apply()
    }

    /**
     * Stores a user-chosen custom launcher app icon (e.g. "FOX") that persists across theme changes.
     * Null or blank restores automatic theme-driven icons.
     */
    fun getCustomPinnedAppIconId(): String? {
        return prefs.getString("custom_pinned_app_icon_id", null)?.takeIf { it.isNotBlank() }
    }

    fun saveCustomPinnedAppIconId(iconId: String?) {
        prefs.edit().putString("custom_pinned_app_icon_id", iconId.orEmpty()).apply()
    }

    // -------------------------------------------------------------------------
    // AdMob Rewarded Ads progress (3 ads per theme, 1 ad per icon)
    // -------------------------------------------------------------------------

    fun getUnlockedAdThemes(): Set<String> {
        val unlocked = prefs.getStringSet("unlocked_ad_themes", emptySet())?.toSet() ?: emptySet()
        if (_unlockedAdThemesFlow.value != unlocked) {
            _unlockedAdThemesFlow.value = unlocked
        }
        return unlocked
    }

    fun getThemeAdProgress(themeName: String): Int {
        if (getUnlockedAdThemes().contains(themeName)) return ADS_REQUIRED_FOR_THEME
        return prefs.getInt("ad_theme_progress_$themeName", 0).coerceIn(0, ADS_REQUIRED_FOR_THEME)
    }

    fun getThemeAdProgressMap(themeNames: Collection<String>): Map<String, Int> {
        val unlocked = getUnlockedAdThemes()
        val map = themeNames.associateWith { name ->
            if (unlocked.contains(name)) ADS_REQUIRED_FOR_THEME
            else prefs.getInt("ad_theme_progress_$name", 0).coerceIn(0, ADS_REQUIRED_FOR_THEME)
        }
        _themeAdProgressFlow.value = map
        return map
    }

    fun recordThemeAdWatched(themeName: String): Int {
        val current = getThemeAdProgress(themeName)
        val updated = (current + 1).coerceAtMost(ADS_REQUIRED_FOR_THEME)
        val editor = prefs.edit().putInt("ad_theme_progress_$themeName", updated)
        val unlocked = getUnlockedAdThemes().toMutableSet()
        if (updated >= ADS_REQUIRED_FOR_THEME) {
            unlocked.add(themeName)
            editor.putStringSet("unlocked_ad_themes", unlocked)
        }
        editor.apply()
        markAdWatched()
        _unlockedAdThemesFlow.value = unlocked.toSet()
        _themeAdProgressFlow.value = _themeAdProgressFlow.value.toMutableMap().apply {
            put(themeName, updated)
        }
        return updated
    }

    fun getUnlockedAdIcons(): Set<String> {
        val unlocked = prefs.getStringSet("unlocked_ad_icons", emptySet())?.toSet() ?: emptySet()
        if (_unlockedAdIconsFlow.value != unlocked) {
            _unlockedAdIconsFlow.value = unlocked
        }
        return unlocked
    }

    fun isAdIconUnlocked(iconId: String): Boolean {
        return getUnlockedAdIcons().contains(iconId)
    }

    fun unlockAdIcon(iconId: String) {
        val unlocked = getUnlockedAdIcons().toMutableSet()
        unlocked.add(iconId)
        prefs.edit().putStringSet("unlocked_ad_icons", unlocked).apply()
        markAdWatched()
        _unlockedAdIconsFlow.value = unlocked.toSet()
    }

    fun restoreAdUnlocksAndProgress(
        unlockedThemes: Set<String>,
        themeProgress: Map<String, Int>,
        unlockedIcons: Set<String>
    ) {
        val editor = prefs.edit()
            .putStringSet("unlocked_ad_themes", unlockedThemes)
            .putStringSet("unlocked_ad_icons", unlockedIcons)
        themeProgress.forEach { (themeName, count) ->
            editor.putInt("ad_theme_progress_$themeName", count.coerceIn(0, ADS_REQUIRED_FOR_THEME))
        }
        editor.apply()
        _unlockedAdThemesFlow.value = unlockedThemes.toSet()
        _themeAdProgressFlow.value = themeProgress.toMap()
        _unlockedAdIconsFlow.value = unlockedIcons.toSet()
    }

    companion object {
        const val NOTIFICATION_MODE_SEEK = "SEEK"
        const val NOTIFICATION_MODE_MODES = "MODES"
        const val ADS_REQUIRED_FOR_THEME = 3
        const val ADS_REQUIRED_FOR_ICON = 1

        private val _sharedSongFlow = MutableStateFlow(false)
        val sharedSongFlow: StateFlow<Boolean> = _sharedSongFlow.asStateFlow()

        private val _playedTopSongOnDec31Flow = MutableStateFlow(false)
        val playedTopSongOnDec31Flow: StateFlow<Boolean> = _playedTopSongOnDec31Flow.asStateFlow()

        private val _reportedBugFlow = MutableStateFlow(false)
        val reportedBugFlow: StateFlow<Boolean> = _reportedBugFlow.asStateFlow()

        private val _pirateTokenFoundFlow = MutableStateFlow(false)
        val pirateTokenFoundFlow: StateFlow<Boolean> = _pirateTokenFoundFlow.asStateFlow()

        private val _wrappedOpenedFlow = MutableStateFlow(false)
        val wrappedOpenedFlow: StateFlow<Boolean> = _wrappedOpenedFlow.asStateFlow()

        private val _pausedAtTwelveFlow = MutableStateFlow(false)
        val pausedAtTwelveFlow: StateFlow<Boolean> = _pausedAtTwelveFlow.asStateFlow()

        private val _finalHoursListenedFlow = MutableStateFlow(false)
        val finalHoursListenedFlow: StateFlow<Boolean> = _finalHoursListenedFlow.asStateFlow()

        private val _adWatchedFlow = MutableStateFlow(false)
        val adWatchedFlow: StateFlow<Boolean> = _adWatchedFlow.asStateFlow()

        private val _mysteryModeUnlockedFlow = MutableStateFlow(false)
        val mysteryModeUnlockedFlow: StateFlow<Boolean> = _mysteryModeUnlockedFlow.asStateFlow()

        private val _usedMysteryInPlaylistOrFolderFlow = MutableStateFlow(false)
        val usedMysteryInPlaylistOrFolderFlow: StateFlow<Boolean> = _usedMysteryInPlaylistOrFolderFlow.asStateFlow()

        private val _usernameChangedFlow = MutableStateFlow(false)
        val usernameChangedFlow: StateFlow<Boolean> = _usernameChangedFlow.asStateFlow()

        private val _mexicoIndependenceListenedFlow = MutableStateFlow(false)
        val mexicoIndependenceListenedFlow: StateFlow<Boolean> = _mexicoIndependenceListenedFlow.asStateFlow()

        private val _shakenToChangeSongFlow = MutableStateFlow(false)
        val shakenToChangeSongFlow: StateFlow<Boolean> = _shakenToChangeSongFlow.asStateFlow()

        private val _searchedOnlyFFlow = MutableStateFlow(false)
        val searchedOnlyFFlow: StateFlow<Boolean> = _searchedOnlyFFlow.asStateFlow()

        private val _checkedUpdateUpToDateFlow = MutableStateFlow(false)
        val checkedUpdateUpToDateFlow: StateFlow<Boolean> = _checkedUpdateUpToDateFlow.asStateFlow()

        private val _level3FpsRewardClaimedFlow = MutableStateFlow(false)
        val level3FpsRewardClaimedFlow: StateFlow<Boolean> = _level3FpsRewardClaimedFlow.asStateFlow()

        private val _cobaltVinylEquippedFlow = MutableStateFlow(false)
        val cobaltVinylEquippedFlow: StateFlow<Boolean> = _cobaltVinylEquippedFlow.asStateFlow()

        private val _unlockedAdThemesFlow = MutableStateFlow<Set<String>>(emptySet())
        val unlockedAdThemesFlow: StateFlow<Set<String>> = _unlockedAdThemesFlow.asStateFlow()

        private val _themeAdProgressFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
        val themeAdProgressFlow: StateFlow<Map<String, Int>> = _themeAdProgressFlow.asStateFlow()

        private val _unlockedAdIconsFlow = MutableStateFlow<Set<String>>(emptySet())
        val unlockedAdIconsFlow: StateFlow<Set<String>> = _unlockedAdIconsFlow.asStateFlow()
    }
}
