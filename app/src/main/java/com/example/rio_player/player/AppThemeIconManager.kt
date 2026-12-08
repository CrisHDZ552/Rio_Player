package com.example.rio_player.player

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.rio_player.MainActivity
import com.example.rio_player.R
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.ui.model.PlayerThemeOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Unlockable custom app launcher & vinyl center icons that remain pinned even when the user switches themes.
 * - Level 5: Nutria River 🦦 (logo_nut_player / MainActivityOtter)
 * - Level 10: Mapache Neón Verde 🦝 (logo_mich_player / MainActivityMichX)
 */
enum class PinnedAppIconOption(
    val aliasSuffix: String,
    val displayName: String,
    val requiredLevel: Int,
    @param:DrawableRes val iconDrawableRes: Int,
    val requiresAds: Boolean = false
) {
    NUTRIA_RIVER(
        aliasSuffix = "MainActivityOtter",
        displayName = "Nutria River 🦦",
        requiredLevel = 5,
        iconDrawableRes = R.drawable.logo_nut_player
    ),
    MICHX_GREEN(
        aliasSuffix = "MainActivityMichX",
        displayName = "Mapache Neón Verde 🦝",
        requiredLevel = 15,
        iconDrawableRes = R.drawable.logo_mich_player
    ),
    NUTRIA_BLUE(
        aliasSuffix = "MainActivityOtterBlue",
        displayName = "Nutria Azul Neón 🦦",
        requiredLevel = 0,
        iconDrawableRes = R.drawable.logo_nut_player_blue,
        requiresAds = true
    ),
    RIOLU_AURA(
        aliasSuffix = "MainActivityRiolu",
        displayName = "Riolu Aura 💙",
        requiredLevel = 0,
        iconDrawableRes = R.drawable.logo_rio_player,
        requiresAds = true
    ),
    FOX_FLAME(
        aliasSuffix = "MainActivityFox",
        displayName = "Zorro Flame 🦊",
        requiredLevel = 0,
        iconDrawableRes = R.drawable.logo_fox_player,
        requiresAds = true
    ),
    MICHX_PURPLE(
        aliasSuffix = "MainActivityMichXPurple",
        displayName = "Mapache Neón Púrpura 💜",
        requiredLevel = 0,
        iconDrawableRes = R.drawable.logo_mich_player_purple,
        requiresAds = true
    ),
    MICHX_BW(
        aliasSuffix = "MainActivityMichXBw",
        displayName = "Mapache Monocromo B&W 🦝",
        requiredLevel = 0,
        iconDrawableRes = R.drawable.logo_mich_player_bw,
        requiresAds = true
    ),
    TITOX_PANDA(
        aliasSuffix = "MainActivityTitoX",
        displayName = "Panda Rojo TitoX 🐾",
        requiredLevel = 0,
        iconDrawableRes = R.drawable.logo_tito_player,
        requiresAds = true
    ),
    TITOX_PINK(
        aliasSuffix = "MainActivityTitoXPink",
        displayName = "Panda Rojo Rosa 🌸",
        requiredLevel = 0,
        iconDrawableRes = R.drawable.logo_tito_player_pink,
        requiresAds = true
    ),
    ANGX_DELTARUNE(
        aliasSuffix = "MainActivityAngX",
        displayName = "AngX Deltarune ♠️",
        requiredLevel = 0,
        iconDrawableRes = R.drawable.logo_angx_deltarune,
        requiresAds = true
    )
}

object AppThemeIconManager {

    private val _pinnedIconState = MutableStateFlow<PinnedAppIconOption?>(null)
    val pinnedIconState: StateFlow<PinnedAppIconOption?> = _pinnedIconState.asStateFlow()

    @Volatile
    private var pinnedStateLoaded = false

    fun ensurePinnedIconLoaded(context: Context): PinnedAppIconOption? {
        if (!pinnedStateLoaded) {
            val savedId = PlaybackStateStore(context.applicationContext).getCustomPinnedAppIconId()
            _pinnedIconState.value = savedId?.let { id ->
                PinnedAppIconOption.entries.firstOrNull { it.name == id }
            }
            pinnedStateLoaded = true
        }
        return _pinnedIconState.value
    }

    /**
     * Resolves the drawable resource to display at the center of spinning vinyls / emblems.
     * When the user has chosen a pinned icon (Nutria River or MichX Green), it always takes precedence.
     */
    @DrawableRes
    fun resolveVinylDrawableRes(
        @DrawableRes defaultRes: Int,
        pinnedIcon: PinnedAppIconOption?
    ): Int = pinnedIcon?.iconDrawableRes ?: defaultRes

    /**
     * Pure alias resolver: if the user explicitly pinned a custom app icon (e.g., Fox at Level 5),
     * that chosen icon ALWAYS takes precedence and is preserved across theme changes.
     */
    fun resolveTargetAliasSuffix(
        theme: PlayerThemeOption,
        pinnedIconId: String? = null
    ): String {
        val pinned = pinnedIconId
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let { id -> PinnedAppIconOption.entries.firstOrNull { it.name == id } }
        if (pinned != null) {
            return pinned.aliasSuffix
        }
        return when {
            theme == PlayerThemeOption.KRIX_OTTER_BLUE || theme == PlayerThemeOption.DEV_KRIS -> "MainActivityOtterBlue"
            theme == PlayerThemeOption.KRIX_RIOLU -> "MainActivityRiolu"
            theme == PlayerThemeOption.KRIX_OTTER -> "MainActivityOtter"
            theme == PlayerThemeOption.KRIX_FOX -> "MainActivityFox"
            theme == PlayerThemeOption.DEV_TITO -> "MainActivityTitoXPink"
            theme == PlayerThemeOption.DEV_JOEL -> "MainActivityJoel"
            theme == PlayerThemeOption.TITOX_RED_PANDA || theme.themeCategory == "TITOX" -> "MainActivityTitoX"
            theme == PlayerThemeOption.ANGX_DELTARUNE || theme.themeCategory == "ANGX" -> "MainActivityAngX"
            theme == PlayerThemeOption.MICHX_NEON_PURPLE || theme.themeCategory == "DEV_MICH" || theme == PlayerThemeOption.DEV_MICH -> "MainActivityMichXPurple"
            theme == PlayerThemeOption.MICHX_MONOCHROME -> "MainActivityMichXBw"
            theme.themeCategory == "MICHX" -> "MainActivityMichX"
            else -> "MainActivityOtterBlue"
        }
    }

    fun updateIconForTheme(context: Context, theme: PlayerThemeOption) {
        try {
            val pm = context.packageManager
            val packageName = context.packageName // "com.krix.rioplayer"
            val pinnedIconId = PlaybackStateStore(context).getCustomPinnedAppIconId()

            val otterBlueAlias = ComponentName(packageName, "$packageName.MainActivityOtterBlue")
            val rioluAlias = ComponentName(packageName, "$packageName.MainActivityRiolu")
            val otterAlias = ComponentName(packageName, "$packageName.MainActivityOtter")
            val foxAlias = ComponentName(packageName, "$packageName.MainActivityFox")
            val michxAlias = ComponentName(packageName, "$packageName.MainActivityMichX")
            val michxBwAlias = ComponentName(packageName, "$packageName.MainActivityMichXBw")
            val michxPurpleAlias = ComponentName(packageName, "$packageName.MainActivityMichXPurple")
            val titoxAlias = ComponentName(packageName, "$packageName.MainActivityTitoX")
            val titoxPinkAlias = ComponentName(packageName, "$packageName.MainActivityTitoXPink")
            val joelAlias = ComponentName(packageName, "$packageName.MainActivityJoel")
            val angxAlias = ComponentName(packageName, "$packageName.MainActivityAngX")

            val targetSuffix = resolveTargetAliasSuffix(theme = theme, pinnedIconId = pinnedIconId)
            val targetEnable = ComponentName(packageName, "$packageName.$targetSuffix")

            val aliases = listOf(
                otterBlueAlias,
                rioluAlias,
                otterAlias,
                foxAlias,
                michxAlias,
                michxBwAlias,
                michxPurpleAlias,
                titoxAlias,
                titoxPinkAlias,
                joelAlias,
                angxAlias
            )

            // Only update aliases whose effective state actually differs from the target.
            fun isEffectivelyEnabled(alias: ComponentName): Boolean {
                val state = pm.getComponentEnabledSetting(alias)
                return when (state) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
                    else -> alias == otterBlueAlias
                }
            }

            // 1. Enable target component FIRST
            if (!isEffectivelyEnabled(targetEnable)) {
                pm.setComponentEnabledSetting(
                    targetEnable,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            // 2. Disable all other aliases SECOND
            for (alias in aliases) {
                if (alias != targetEnable && isEffectivelyEnabled(alias)) {
                    pm.setComponentEnabledSetting(
                        alias,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Pins a chosen custom app icon (or clears it when [iconOption] is null so the active theme drives the icon)
     * and updates the launcher alias immediately.
     */
    fun applyCustomPinnedIcon(
        context: Context,
        iconOption: PinnedAppIconOption?,
        activeTheme: PlayerThemeOption
    ) {
        val stateStore = PlaybackStateStore(context)
        stateStore.saveCustomPinnedAppIconId(iconOption?.name)
        _pinnedIconState.value = iconOption
        pinnedStateLoaded = true
        updateIconForTheme(context, activeTheme)
    }

    fun applyThemeAndRestartApp(context: Context, theme: PlayerThemeOption) {
        try {
            // 1. Synchronously persist the selected theme
            val stateStore = PlaybackStateStore(context)
            stateStore.saveLastTheme(theme.name)

            // 2. Update launcher icon alias (automatically preserves any user-chosen pinned icon!)
            updateIconForTheme(context, theme)

            // 3. Launch MainActivity directly (always enabled)
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
            }

            // 4. Start MainActivity and finish current task
            context.startActivity(launchIntent)
            (context as? Activity)?.finishAffinity()
        } catch (_: Exception) {
            (context as? Activity)?.recreate()
        }
    }
}
