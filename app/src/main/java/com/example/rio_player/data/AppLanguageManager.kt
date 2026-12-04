package com.example.rio_player.data

import android.content.Context
import android.content.res.Configuration
import com.example.rio_player.widget.RioPlayerWidgetProvider
import java.util.Locale

enum class AppLanguageOption(val code: String) {
    SYSTEM("system"),
    SPANISH("es"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String?): AppLanguageOption {
            return entries.find { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
        }
    }
}

enum class ResolvedLanguage {
    SPANISH,
    ENGLISH
}

object AppLanguageManager {
    private const val PREFS_NAME = "rio_player_language_prefs"
    private const val KEY_APP_LANGUAGE = "app_language"

    fun getSavedLanguage(context: Context): AppLanguageOption {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AppLanguageOption.fromCode(prefs.getString(KEY_APP_LANGUAGE, AppLanguageOption.SYSTEM.code))
    }

    fun saveLanguage(context: Context, option: AppLanguageOption) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_APP_LANGUAGE, option.code).apply()
        runCatching { RioPlayerWidgetProvider.updateAllWidgets(context) }
    }

    fun getSystemLocale(configuration: Configuration): Locale {
        val locales = configuration.locales
        return if (!locales.isEmpty) locales[0] else Locale.getDefault()
    }

    fun resolveSystemLanguage(configuration: Configuration): ResolvedLanguage {
        val langCode = getSystemLocale(configuration).language.lowercase(Locale.ROOT)
        return when (langCode) {
            "es" -> ResolvedLanguage.SPANISH
            else -> ResolvedLanguage.ENGLISH
        }
    }

    fun resolveLanguage(option: AppLanguageOption, configuration: Configuration): ResolvedLanguage {
        return when (option) {
            AppLanguageOption.SYSTEM -> resolveSystemLanguage(configuration)
            AppLanguageOption.SPANISH -> ResolvedLanguage.SPANISH
            AppLanguageOption.ENGLISH -> ResolvedLanguage.ENGLISH
        }
    }

    fun getSystemLanguageLabel(configuration: Configuration, uiLanguage: ResolvedLanguage): String {
        val resolvedSystem = resolveSystemLanguage(configuration)
        return when (resolvedSystem) {
            ResolvedLanguage.SPANISH -> if (uiLanguage == ResolvedLanguage.ENGLISH) "Spanish" else "Español"
            ResolvedLanguage.ENGLISH -> if (uiLanguage == ResolvedLanguage.ENGLISH) "English" else "Inglés"
        }
    }
}
