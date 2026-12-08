package com.example.rio_player.player

import android.content.Context
import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Immutable
data class EqualizerPreset(
    val name: String,
    val bandLevels: List<Short>, // 5 band levels in millibels (-1500..+1500)
    val bassBoostLevel: Short? = null, // Optional bass boost strength (0..1000)
    val isCustom: Boolean = false,
    val author: String? = null,
    val isMono: Boolean? = null,
    val channelBalance: Float? = null, // -1f..+1f
    val mirrorBalanceToBothEars: Boolean? = null
)

class EqualizerManager(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("rio_player_equalizer_prefs", Context.MODE_PRIVATE)

    private var dynamicsProcessing: DynamicsProcessing? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    @Volatile
    private var activeAudioSessionId: Int = -1

    // Dedicated single-thread worker so native AudioFlinger / DynamicsProcessing Binder IPC NEVER stalls Main Thread
    private val effectExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "RioAudioFxWorker").apply { isDaemon = true }
    }
    private val pendingApplyAll = AtomicBoolean(false)
    private val pendingApplyBass = AtomicBoolean(false)
    private val pendingApplyBands = Array(5) { AtomicBoolean(false) }

    @Volatile
    var isEnabled: Boolean = prefs.getBoolean("eq_enabled", true)
        private set

    @Volatile
    var bassBoostLevel: Short = prefs.getInt("bass_boost_level", 500).coerceIn(0, 1000).toShort()
        private set

    // Audio channel routing (Stereo/Mono, Balance, Dual-Ear Side Focus — saved & shared in custom .rioeq profiles)
    val stereoChannelProcessor = StereoChannelAudioProcessor()

    var isMonoOutput: Boolean = prefs.getBoolean(KEY_MONO_OUTPUT, false)
        private set

    var channelBalance: Float = prefs.getFloat(KEY_CHANNEL_BALANCE, 0f).coerceIn(-1f, 1f)
        private set

    var mirrorBalanceToBothEars: Boolean = prefs.getBoolean(KEY_MIRROR_BOTH_EARS, false)
        private set

    init {
        syncStereoProcessor()
    }

    // Default 5-band levels (60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz) in millibels (-1500 to +1500)
    var bandLevels: MutableList<Short> = mutableListOf(
        prefs.getInt("band_0", 0).coerceIn(-1500, 1500).toShort(),
        prefs.getInt("band_1", 200).coerceIn(-1500, 1500).toShort(),
        prefs.getInt("band_2", 0).coerceIn(-1500, 1500).toShort(),
        prefs.getInt("band_3", 300).coerceIn(-1500, 1500).toShort(),
        prefs.getInt("band_4", 400).coerceIn(-1500, 1500).toShort()
    )

    var currentPresetName: String = prefs.getString("preset_name", "Pop 🎤") ?: "Pop 🎤"

    private val _stateVersion = MutableStateFlow(0)
    val stateVersion: StateFlow<Int> = _stateVersion.asStateFlow()

    private val _customPresets: MutableList<EqualizerPreset> = loadCustomPresetsFromPrefs()

    val presets = listOf(
        EqualizerPreset("Plano", listOf(0, 0, 0, 0, 0), bassBoostLevel = 0),
        EqualizerPreset("Bass Boost 🔊", listOf(900, 600, 0, 100, 200), bassBoostLevel = 850),
        EqualizerPreset("Pop 🎤", listOf(200, 400, 600, 300, 100), bassBoostLevel = 400),
        EqualizerPreset("Rock 🎸", listOf(700, 400, -100, 400, 800), bassBoostLevel = 550),
        EqualizerPreset("Electrónica ⚡", listOf(700, 500, 0, 400, 700), bassBoostLevel = 700),
        EqualizerPreset("Clásica 🎻", listOf(500, 300, -200, 400, 500), bassBoostLevel = 200),
        EqualizerPreset("Personalizado 🎛️", listOf(0, 200, 0, 300, 400), bassBoostLevel = null)
    )

    fun getCustomPresets(): List<EqualizerPreset> = _customPresets.toList()

    fun findCustomProfile(name: String): EqualizerPreset? {
        val trimmed = name.trim()
        return _customPresets.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
    }

    fun hasCustomProfileWithName(name: String): Boolean {
        val trimmed = name.trim()
        return _customPresets.any { it.name.equals(trimmed, ignoreCase = true) }
    }

    fun saveCustomProfile(name: String, author: String? = null): EqualizerPreset {
        val cleanName = name.trim().ifBlank { "Mi Perfil EQ" }
        val profile = EqualizerPreset(
            name = cleanName,
            bandLevels = bandLevels.map { it.coerceIn(-1500, 1500) },
            bassBoostLevel = bassBoostLevel.coerceIn(0, 1000),
            isCustom = true,
            author = author?.trim()?.takeIf { it.isNotEmpty() },
            isMono = isMonoOutput,
            channelBalance = channelBalance.coerceIn(-1f, 1f),
            mirrorBalanceToBothEars = mirrorBalanceToBothEars
        )
        upsertCustomProfile(profile)
        currentPresetName = profile.name
        prefs.edit().putString("preset_name", currentPresetName).apply()
        bumpStateVersion()
        return profile
    }

    fun updateCustomProfile(originalName: String, newName: String, author: String? = null): EqualizerPreset {
        val cleanNewName = newName.trim().ifBlank { originalName.trim().ifBlank { "Mi Perfil EQ" } }
        val existingIdx = _customPresets.indexOfFirst { it.name.equals(originalName.trim(), ignoreCase = true) }
        val previousAuthor = if (existingIdx >= 0) _customPresets[existingIdx].author else null
        val updatedProfile = EqualizerPreset(
            name = cleanNewName,
            bandLevels = bandLevels.map { it.coerceIn(-1500, 1500) },
            bassBoostLevel = bassBoostLevel.coerceIn(0, 1000),
            isCustom = true,
            author = author?.trim()?.takeIf { it.isNotEmpty() } ?: previousAuthor,
            isMono = isMonoOutput,
            channelBalance = channelBalance.coerceIn(-1f, 1f),
            mirrorBalanceToBothEars = mirrorBalanceToBothEars
        )

        if (existingIdx >= 0) {
            // Remove any other entry colliding with cleanNewName
            val collidingIdx = _customPresets.indexOfFirst {
                it.name.equals(cleanNewName, ignoreCase = true) && !it.name.equals(originalName.trim(), ignoreCase = true)
            }
            _customPresets[existingIdx] = updatedProfile
            if (collidingIdx >= 0) {
                _customPresets.removeAt(collidingIdx)
            }
            persistCustomPresetsToPrefs()
        } else {
            upsertCustomProfile(updatedProfile)
        }

        currentPresetName = updatedProfile.name
        prefs.edit().putString("preset_name", currentPresetName).apply()
        bumpStateVersion()
        return updatedProfile
    }

    fun renameCustomProfile(oldName: String, newName: String): EqualizerPreset? {
        val cleanNew = newName.trim()
        if (cleanNew.isEmpty()) return null
        val idx = _customPresets.indexOfFirst { it.name.equals(oldName.trim(), ignoreCase = true) }
        if (idx < 0) return null
        val renamed = _customPresets[idx].copy(name = cleanNew)
        val collidingIdx = _customPresets.indexOfFirst {
            it.name.equals(cleanNew, ignoreCase = true) && !it.name.equals(oldName.trim(), ignoreCase = true)
        }
        _customPresets[idx] = renamed
        if (collidingIdx >= 0) {
            _customPresets.removeAt(collidingIdx)
        }
        persistCustomPresetsToPrefs()
        if (currentPresetName.equals(oldName.trim(), ignoreCase = true)) {
            currentPresetName = cleanNew
            prefs.edit().putString("preset_name", currentPresetName).apply()
        }
        bumpStateVersion()
        return renamed
    }

    fun importCustomProfile(profile: EqualizerPreset, applyImmediately: Boolean = true): EqualizerPreset {
        val cleanProfile = EqualizerPreset(
            name = profile.name.trim().ifBlank { "Perfil Importado" },
            bandLevels = List(5) { idx ->
                profile.bandLevels.getOrElse(idx) { 0 }.coerceIn(-1500, 1500)
            },
            bassBoostLevel = (profile.bassBoostLevel ?: 0).coerceIn(0, 1000),
            isCustom = true,
            author = profile.author?.trim()?.takeIf { it.isNotEmpty() },
            isMono = profile.isMono ?: false,
            channelBalance = (profile.channelBalance ?: 0f).coerceIn(-1f, 1f),
            mirrorBalanceToBothEars = profile.mirrorBalanceToBothEars ?: false
        )
        upsertCustomProfile(cleanProfile)
        if (applyImmediately) {
            isEnabled = true
            prefs.edit().putBoolean("eq_enabled", true).apply()
            applyPreset(cleanProfile)
        } else {
            bumpStateVersion()
        }
        return cleanProfile
    }

    fun deleteCustomProfile(name: String) {
        val removed = _customPresets.removeAll { it.name.equals(name.trim(), ignoreCase = true) }
        if (removed) {
            persistCustomPresetsToPrefs()
            if (currentPresetName.equals(name.trim(), ignoreCase = true)) {
                currentPresetName = "Personalizado 🎛️"
                prefs.edit().putString("preset_name", currentPresetName).apply()
            }
            bumpStateVersion()
        }
    }

    private fun upsertCustomProfile(profile: EqualizerPreset) {
        val existingIdx = _customPresets.indexOfFirst { it.name.equals(profile.name, ignoreCase = true) }
        if (existingIdx >= 0) {
            _customPresets[existingIdx] = profile
        } else {
            _customPresets.add(0, profile)
        }
        persistCustomPresetsToPrefs()
    }

    private fun loadCustomPresetsFromPrefs(): MutableList<EqualizerPreset> {
        val raw = prefs.getString(KEY_CUSTOM_PROFILES, null) ?: return mutableListOf()
        val result = mutableListOf<EqualizerPreset>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                val bandsArr = obj.optJSONArray("bands") ?: continue
                val bands = List(5) { idx ->
                    bandsArr.optInt(idx, 0).coerceIn(-1500, 1500).toShort()
                }
                val bass = obj.optInt("bassBoost", 0).coerceIn(0, 1000).toShort()
                val author = obj.optString("author", "").trim().takeIf { it.isNotEmpty() }
                val mono = if (obj.has("isMono")) obj.optBoolean("isMono", false) else false
                val balance = if (obj.has("channelBalance")) obj.optDouble("channelBalance", 0.0).toFloat().coerceIn(-1f, 1f) else 0f
                val mirrorBoth = if (obj.has("mirrorBothEars")) obj.optBoolean("mirrorBothEars", false) else false
                result.add(
                    EqualizerPreset(
                        name = name,
                        bandLevels = bands,
                        bassBoostLevel = bass,
                        isCustom = true,
                        author = author,
                        isMono = mono,
                        channelBalance = balance,
                        mirrorBalanceToBothEars = mirrorBoth
                    )
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed parsing custom equalizer profiles", e)
        }
        return result
    }

    private fun persistCustomPresetsToPrefs() {
        try {
            val array = JSONArray()
            _customPresets.forEach { preset ->
                val bandsArr = JSONArray()
                for (i in 0 until 5) {
                    bandsArr.put(preset.bandLevels.getOrElse(i) { 0 }.toInt())
                }
                val obj = JSONObject().apply {
                    put("name", preset.name)
                    put("bands", bandsArr)
                    put("bassBoost", (preset.bassBoostLevel ?: 0).toInt())
                    put("isMono", preset.isMono ?: false)
                    put("channelBalance", (preset.channelBalance ?: 0f).toDouble())
                    put("mirrorBothEars", preset.mirrorBalanceToBothEars ?: false)
                    if (!preset.author.isNullOrBlank()) {
                        put("author", preset.author)
                    }
                }
                array.put(obj)
            }
            prefs.edit().putString(KEY_CUSTOM_PROFILES, array.toString()).apply()
        } catch (e: Exception) {
            Log.w(TAG, "Failed saving custom equalizer profiles", e)
        }
    }

    private fun bumpStateVersion() {
        _stateVersion.value = _stateVersion.value + 1
    }

    private var attachedAudioSessionId: Int = -1

    private fun hasActiveToneModifications(): Boolean {
        if (!isEnabled) return false
        if (bassBoostLevel > 0) return true
        for (i in 0 until bandLevels.size) {
            if (bandLevels[i].toInt() != 0) return true
        }
        return false
    }

    private fun ensureNativeEffectsAttachedOnWorker(targetSessionId: Int): Boolean {
        if (targetSessionId <= 0) return false
        val alreadyAttached = attachedAudioSessionId == targetSessionId &&
            (dynamicsProcessing != null || equalizer != null || bassBoost != null)
        if (alreadyAttached) return true

        releaseNativeEffectsOnWorker()
        attachedAudioSessionId = targetSessionId

        // Xiaomi / Redmi / POCO HyperOS & MIUI run a system-wide Misound/Dolby/Dirac post-processing
        // chain inside audioserver. Attaching Android DynamicsProcessing on top of that HAL frequently
        // deadlocks AudioFlinger on track transitions / sample-rate changes and freezes the whole phone.
        // Use standard Equalizer + BassBoost directly on Xiaomi-family devices for rock-solid stability.
        val allowDynamicsProcessing = !shouldAvoidDynamicsProcessing()
        val dpInitialized = if (allowDynamicsProcessing) {
            tryInitDynamicsProcessing(targetSessionId)
        } else {
            false
        }

        if (!dpInitialized) {
            // Standard Equalizer + BassBoost (in separate try/catch so one never kills the other)
            try {
                equalizer = Equalizer(0, targetSessionId).apply {
                    enabled = isEnabled
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Legacy Equalizer init failed", e)
                equalizer = null
            }

            try {
                bassBoost = BassBoost(0, targetSessionId).apply {
                    enabled = isEnabled && bassBoostLevel > 0
                    if (strengthSupported) {
                        setStrength(bassBoostLevel)
                    }
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Legacy BassBoost init failed", e)
                bassBoost = null
            }
        }
        return dynamicsProcessing != null || equalizer != null || bassBoost != null
    }

    fun initAudioEffects(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (activeAudioSessionId == audioSessionId) return
        activeAudioSessionId = audioSessionId
        effectExecutor.execute {
            if (activeAudioSessionId != audioSessionId) return@execute
            if (!hasActiveToneModifications()) {
                // Keep AudioFlinger 100% untouched when EQ is off or flat (zero HAL overhead)
                releaseNativeEffectsOnWorker()
                return@execute
            }
            if (ensureNativeEffectsAttachedOnWorker(audioSessionId)) {
                applyAllSettingsOnWorker()
            }
        }
    }

    private fun tryInitDynamicsProcessing(audioSessionId: Int): Boolean {
        return try {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                true,
                PRE_EQ_CUTOFFS_HZ.size,
                false,
                0,
                true,
                BASS_POST_EQ_CUTOFFS_HZ.size,
                true
            ).build()

            val dp = DynamicsProcessing(0, audioSessionId, config)

            // Configure Pre-EQ band cutoffs (60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz)
            val preEq = DynamicsProcessing.Eq(true, true, PRE_EQ_CUTOFFS_HZ.size)
            for (i in PRE_EQ_CUTOFFS_HZ.indices) {
                preEq.setBand(i, DynamicsProcessing.EqBand(true, PRE_EQ_CUTOFFS_HZ[i], 0f))
            }
            dp.setPreEqAllChannelsTo(preEq)

            // Configure Post-EQ dedicated Bass Boost bands (0-70Hz, 70-140Hz, 140-250Hz, 250-20kHz)
            val postEq = DynamicsProcessing.Eq(true, true, BASS_POST_EQ_CUTOFFS_HZ.size)
            for (i in BASS_POST_EQ_CUTOFFS_HZ.indices) {
                postEq.setBand(i, DynamicsProcessing.EqBand(true, BASS_POST_EQ_CUTOFFS_HZ[i], 0f))
            }
            dp.setPostEqAllChannelsTo(postEq)

            // Configure clean soft Limiter so heavy bass boost stays punchy without harsh clipping
            val limiter = DynamicsProcessing.Limiter(
                true,   // inUse
                true,   // enabled
                0,      // linkGroup
                1.0f,   // attackTime (ms)
                60.0f,  // releaseTime (ms)
                10.0f,  // ratio
                -1.5f,  // threshold (dB)
                0.0f    // postGain (dB)
            )
            dp.setLimiterAllChannelsTo(limiter)
            dp.enabled = isEnabled

            dynamicsProcessing = dp
            true
        } catch (e: Throwable) {
            Log.w(TAG, "DynamicsProcessing init failed, falling back to legacy AudioFX", e)
            try {
                dynamicsProcessing?.release()
            } catch (_: Throwable) {}
            dynamicsProcessing = null
            false
        }
    }

    fun toggleEnabled(enabled: Boolean) {
        isEnabled = enabled
        prefs.edit().putBoolean("eq_enabled", enabled).apply()
        applyAllSettings()
    }

    fun setMonoOutput(mono: Boolean) {
        isMonoOutput = mono
        prefs.edit().putBoolean(KEY_MONO_OUTPUT, mono).apply()
        syncStereoProcessor()
    }

    fun setChannelBalance(balance: Float, persist: Boolean = true) {
        val clamped = balance.coerceIn(-1f, 1f)
        val snapped = if (kotlin.math.abs(clamped) < 0.02f) 0f else clamped
        channelBalance = snapped
        if (persist) {
            prefs.edit().putFloat(KEY_CHANNEL_BALANCE, snapped).apply()
        }
        syncStereoProcessor()
    }

    fun setMirrorBalanceToBothEars(mirror: Boolean) {
        mirrorBalanceToBothEars = mirror
        prefs.edit().putBoolean(KEY_MIRROR_BOTH_EARS, mirror).apply()
        syncStereoProcessor()
    }

    private fun syncStereoProcessor() {
        stereoChannelProcessor.isMono = isMonoOutput
        stereoChannelProcessor.channelBalance = channelBalance
        stereoChannelProcessor.mirrorBalanceToBothEars = mirrorBalanceToBothEars
    }

    fun setBassBoost(strength: Short, persist: Boolean = true) {
        bassBoostLevel = strength.coerceIn(0, 1000)
        if (persist) {
            prefs.edit().putInt("bass_boost_level", bassBoostLevel.toInt()).apply()
        }
        applyBassBoostSettings()
    }

    fun setBandLevel(bandIndex: Int, level: Short, persist: Boolean = true) {
        if (bandIndex in 0..4) {
            val clamped = level.coerceIn(-1500, 1500)
            bandLevels[bandIndex] = clamped
            currentPresetName = "Personalizado 🎛️"
            if (persist) {
                prefs.edit()
                    .putInt("band_$bandIndex", clamped.toInt())
                    .putString("preset_name", currentPresetName)
                    .apply()
            }
            applySingleBandSetting(bandIndex)
        }
    }

    /** Persists all current slider/knob tone values in a single batched SharedPreferences edit. */
    fun persistCurrentToneSettings() {
        val editor = prefs.edit()
            .putString("preset_name", currentPresetName)
            .putInt("bass_boost_level", bassBoostLevel.toInt())
            .putFloat(KEY_CHANNEL_BALANCE, channelBalance)
        for (i in 0 until 5) {
            editor.putInt("band_$i", bandLevels.getOrElse(i) { 0 }.toInt())
        }
        editor.apply()
    }

    private fun applySingleBandSetting(bandIndex: Int) {
        if (bandIndex !in pendingApplyBands.indices) return
        if (!pendingApplyBands[bandIndex].compareAndSet(false, true)) return
        effectExecutor.execute {
            pendingApplyBands[bandIndex].set(false)
            val sessionId = activeAudioSessionId
            if (!hasActiveToneModifications()) {
                releaseNativeEffectsOnWorker()
                return@execute
            }
            if (sessionId > 0) {
                ensureNativeEffectsAttachedOnWorker(sessionId)
            }
            val dp = dynamicsProcessing
            if (dp != null && bandIndex in PRE_EQ_CUTOFFS_HZ.indices) {
                try {
                    if (dp.enabled != isEnabled) {
                        dp.enabled = isEnabled
                    }
                    val gainDb = (bandLevels.getOrElse(bandIndex) { 0 } / 100f).coerceIn(-15f, 15f)
                    dp.setPreEqBandAllChannelsTo(
                        bandIndex,
                        DynamicsProcessing.EqBand(true, PRE_EQ_CUTOFFS_HZ[bandIndex], gainDb)
                    )
                } catch (e: Throwable) {
                    Log.w(TAG, "Failed updating DynamicsProcessing Pre-EQ band $bandIndex", e)
                }
                return@execute
            }
            applyLegacyEqualizerBands()
        }
    }

    fun applyPreset(preset: EqualizerPreset) {
        currentPresetName = preset.name
        val editor = prefs.edit().putString("preset_name", currentPresetName)
        for (i in 0 until 5) {
            val lvl = preset.bandLevels.getOrElse(i) { 0 }.coerceIn(-1500, 1500)
            bandLevels[i] = lvl
            editor.putInt("band_$i", lvl.toInt())
        }
        preset.bassBoostLevel?.let { presetBass ->
            bassBoostLevel = presetBass.coerceIn(0, 1000)
            editor.putInt("bass_boost_level", bassBoostLevel.toInt())
        }
        preset.isMono?.let { mono ->
            isMonoOutput = mono
            editor.putBoolean(KEY_MONO_OUTPUT, mono)
        }
        preset.channelBalance?.let { bal ->
            val clamped = bal.coerceIn(-1f, 1f)
            val snapped = if (kotlin.math.abs(clamped) < 0.02f) 0f else clamped
            channelBalance = snapped
            editor.putFloat(KEY_CHANNEL_BALANCE, snapped)
        }
        preset.mirrorBalanceToBothEars?.let { mirror ->
            mirrorBalanceToBothEars = mirror
            editor.putBoolean(KEY_MIRROR_BOTH_EARS, mirror)
        }
        editor.apply()
        syncStereoProcessor()
        applyAllSettings()
        bumpStateVersion()
    }

    private fun applyBandSettings() {
        val dp = dynamicsProcessing
        if (dp != null) {
            try {
                dp.enabled = isEnabled
                for (i in PRE_EQ_CUTOFFS_HZ.indices) {
                    val gainDb = (bandLevels.getOrElse(i) { 0 } / 100f).coerceIn(-15f, 15f)
                    dp.setPreEqBandAllChannelsTo(
                        i,
                        DynamicsProcessing.EqBand(true, PRE_EQ_CUTOFFS_HZ[i], gainDb)
                    )
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Failed updating DynamicsProcessing Pre-EQ bands", e)
            }
            return
        }

        applyLegacyEqualizerBands()
    }

    private fun applyBassBoostSettings() {
        if (!pendingApplyBass.compareAndSet(false, true)) return
        effectExecutor.execute {
            pendingApplyBass.set(false)
            applyBassBoostSettingsOnWorker()
        }
    }

    private fun applyBassBoostSettingsOnWorker() {
        val sessionId = activeAudioSessionId
        if (!hasActiveToneModifications()) {
            releaseNativeEffectsOnWorker()
            return
        }
        if (sessionId > 0) {
            ensureNativeEffectsAttachedOnWorker(sessionId)
        }
        val dp = dynamicsProcessing
        if (dp != null) {
            try {
                dp.enabled = isEnabled
                val ratio = (bassBoostLevel / 1000f).coerceIn(0f, 1f)
                val postGains = floatArrayOf(
                    ratio * MAX_SUB_BASS_DB,    // 0..70 Hz sub-bass punch
                    ratio * MAX_DEEP_BASS_DB,   // 70..140 Hz deep bass body
                    ratio * MAX_UPPER_BASS_DB,  // 140..250 Hz warm transition
                    0f                          // 250..20kHz transparent mids/highs
                )
                for (i in BASS_POST_EQ_CUTOFFS_HZ.indices) {
                    dp.setPostEqBandAllChannelsTo(
                        i,
                        DynamicsProcessing.EqBand(true, BASS_POST_EQ_CUTOFFS_HZ[i], postGains[i])
                    )
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Failed updating DynamicsProcessing Bass Boost", e)
            }
            return
        }

        // Legacy fallback: combine BassBoost strength + low-band EQ reinforcement
        try {
            bassBoost?.let { bb ->
                bb.enabled = isEnabled && bassBoostLevel > 0
                if (bb.strengthSupported) {
                    bb.setStrength(bassBoostLevel)
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed updating legacy BassBoost", e)
        }
        applyLegacyEqualizerBands()
    }

    private fun applyLegacyEqualizerBands() {
        try {
            equalizer?.let { eq ->
                eq.enabled = isEnabled
                val range = eq.bandLevelRange
                val minLvl = range.getOrElse(0) { (-1500).toShort() }.toInt()
                val maxLvl = range.getOrElse(1) { 1500.toShort() }.toInt()
                val numBands = eq.numberOfBands.toInt().coerceAtMost(5)
                val bassRatio = (bassBoostLevel / 1000f).coerceIn(0f, 1f)

                for (i in 0 until numBands) {
                    val baseLvl = bandLevels.getOrElse(i) { 0 }.toInt()
                    val extraBass = when (i) {
                        0 -> (bassRatio * 800f).toInt()
                        1 -> (bassRatio * 450f).toInt()
                        else -> 0
                    }
                    val targetLvl = (baseLvl + extraBass).coerceIn(minLvl, maxLvl).toShort()
                    eq.setBandLevel(i.toShort(), targetLvl)
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed updating legacy Equalizer bands", e)
        }
    }

    fun applyAllSettings() {
        if (!pendingApplyAll.compareAndSet(false, true)) return
        effectExecutor.execute {
            pendingApplyAll.set(false)
            applyAllSettingsOnWorker()
        }
    }

    /** Reloads EQ settings and custom profiles from SharedPreferences after a cloud restore. */
    fun reloadFromPrefs() {
        isEnabled = prefs.getBoolean("eq_enabled", true)
        bassBoostLevel = prefs.getInt("bass_boost_level", 500).coerceIn(0, 1000).toShort()
        isMonoOutput = prefs.getBoolean(KEY_MONO_OUTPUT, false)
        channelBalance = prefs.getFloat(KEY_CHANNEL_BALANCE, 0f).coerceIn(-1f, 1f)
        mirrorBalanceToBothEars = prefs.getBoolean(KEY_MIRROR_BOTH_EARS, false)
        bandLevels = mutableListOf(
            prefs.getInt("band_0", 0).coerceIn(-1500, 1500).toShort(),
            prefs.getInt("band_1", 200).coerceIn(-1500, 1500).toShort(),
            prefs.getInt("band_2", 0).coerceIn(-1500, 1500).toShort(),
            prefs.getInt("band_3", 300).coerceIn(-1500, 1500).toShort(),
            prefs.getInt("band_4", 400).coerceIn(-1500, 1500).toShort()
        )
        currentPresetName = prefs.getString("preset_name", "Pop 🎤") ?: "Pop 🎤"
        _customPresets.clear()
        _customPresets.addAll(loadCustomPresetsFromPrefs())
        syncStereoProcessor()
        applyAllSettings()
        _stateVersion.value += 1
    }

    private fun applyAllSettingsOnWorker() {
        if (!hasActiveToneModifications()) {
            releaseNativeEffectsOnWorker()
            return
        }
        val sessionId = activeAudioSessionId
        if (sessionId > 0) {
            ensureNativeEffectsAttachedOnWorker(sessionId)
        }
        applyBandSettings()
        applyBassBoostSettingsOnWorker()
    }

    fun release() {
        activeAudioSessionId = -1
        effectExecutor.execute {
            releaseNativeEffectsOnWorker()
        }
    }

    private fun releaseNativeEffectsOnWorker() {
        try {
            dynamicsProcessing?.release()
        } catch (_: Throwable) {}
        try {
            equalizer?.release()
        } catch (_: Throwable) {}
        try {
            bassBoost?.release()
        } catch (_: Throwable) {}
        dynamicsProcessing = null
        equalizer = null
        bassBoost = null
        attachedAudioSessionId = -1
    }

    companion object {
        private const val TAG = "EqualizerManager"

        internal fun shouldAvoidDynamicsProcessing(
            manufacturer: String = Build.MANUFACTURER.orEmpty(),
            brand: String = Build.BRAND.orEmpty()
        ): Boolean {
            val m = manufacturer.lowercase(Locale.US)
            val b = brand.lowercase(Locale.US)
            return m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ||
                b.contains("xiaomi") || b.contains("redmi") || b.contains("poco")
        }
        private const val KEY_CUSTOM_PROFILES = "custom_eq_profiles_json"
        private const val KEY_MONO_OUTPUT = "local_audio_mono"
        private const val KEY_CHANNEL_BALANCE = "local_audio_balance"
        private const val KEY_MIRROR_BOTH_EARS = "local_audio_mirror_both_ears"

        // Upper cutoff frequencies in Hz for 5-band Pre-EQ centered around 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz
        private val PRE_EQ_CUTOFFS_HZ = floatArrayOf(120f, 460f, 1800f, 7100f, 20000f)

        // Upper cutoff frequencies in Hz for dedicated Bass Boost Post-EQ shelf
        private val BASS_POST_EQ_CUTOFFS_HZ = floatArrayOf(70f, 140f, 250f, 20000f)

        const val MAX_SUB_BASS_DB = 12.0f
        private const val MAX_DEEP_BASS_DB = 9.0f
        private const val MAX_UPPER_BASS_DB = 4.0f
    }
}
