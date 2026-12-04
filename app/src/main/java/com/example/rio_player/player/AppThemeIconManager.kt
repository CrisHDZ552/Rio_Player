package com.example.rio_player.player

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.example.rio_player.MainActivity
import com.example.rio_player.data.PlaybackStateStore
import com.example.rio_player.ui.model.PlayerThemeOption

object AppThemeIconManager {

    fun updateIconForTheme(context: Context, theme: PlayerThemeOption) {
        try {
            val pm = context.packageManager
            val packageName = context.packageName // "com.krix.rioplayer"

            val otterBlueAlias = ComponentName(packageName, "$packageName.MainActivityOtterBlue")
            val rioluAlias = ComponentName(packageName, "$packageName.MainActivityRiolu")
            val otterAlias = ComponentName(packageName, "$packageName.MainActivityOtter")
            val foxAlias = ComponentName(packageName, "$packageName.MainActivityFox")
            val michxAlias = ComponentName(packageName, "$packageName.MainActivityMichX")
            val michxBwAlias = ComponentName(packageName, "$packageName.MainActivityMichXBw")
            val michxPurpleAlias = ComponentName(packageName, "$packageName.MainActivityMichXPurple")
            val titoxAlias = ComponentName(packageName, "$packageName.MainActivityTitoX")
            val titoxPinkAlias = ComponentName(packageName, "$packageName.MainActivityTitoXPink")
            val angxAlias = ComponentName(packageName, "$packageName.MainActivityAngX")

            val targetEnable = when {
                theme == PlayerThemeOption.KRIX_OTTER_BLUE || theme == PlayerThemeOption.DEV_KRIS -> otterBlueAlias
                theme == PlayerThemeOption.KRIX_RIOLU -> rioluAlias
                theme == PlayerThemeOption.KRIX_OTTER -> otterAlias
                theme == PlayerThemeOption.KRIX_FOX -> foxAlias
                theme == PlayerThemeOption.DEV_TITO -> titoxPinkAlias
                theme == PlayerThemeOption.TITOX_RED_PANDA || theme.themeCategory == "TITOX" -> titoxAlias
                theme == PlayerThemeOption.ANGX_DELTARUNE || theme.themeCategory == "ANGX" -> angxAlias
                theme == PlayerThemeOption.MICHX_NEON_PURPLE || theme == PlayerThemeOption.DEV_MICH -> michxPurpleAlias
                theme == PlayerThemeOption.MICHX_MONOCHROME -> michxBwAlias
                theme.themeCategory == "MICHX" -> michxAlias
                else -> otterBlueAlias
            }

            val aliases = listOf(otterBlueAlias, rioluAlias, otterAlias, foxAlias, michxAlias, michxBwAlias, michxPurpleAlias, titoxAlias, titoxPinkAlias, angxAlias)

            // Only update aliases whose effective state actually differs from the target.
            // Avoiding unnecessary setComponentEnabledSetting() calls on every cold launch prevents
            // OEM launchers / Android from killing the activity right after startup.
            fun isEffectivelyEnabled(alias: ComponentName): Boolean {
                val state = pm.getComponentEnabledSetting(alias)
                return when (state) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
                    else -> alias == otterBlueAlias // Only MainActivityOtterBlue is enabled="true" by default in AndroidManifest
                }
            }

            // 1. Enable target component FIRST (only if not already enabled)
            if (!isEffectivelyEnabled(targetEnable)) {
                pm.setComponentEnabledSetting(
                    targetEnable,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            // 2. Disable all other aliases SECOND (only if currently enabled)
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

    fun applyThemeAndRestartApp(context: Context, theme: PlayerThemeOption) {
        try {
            // 1. Synchronously persist the selected theme
            val stateStore = PlaybackStateStore(context)
            stateStore.saveLastTheme(theme.name)

            // 2. Change launcher icon alias components for home screen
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
