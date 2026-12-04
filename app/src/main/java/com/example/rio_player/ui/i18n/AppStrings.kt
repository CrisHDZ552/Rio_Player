package com.example.rio_player.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.example.rio_player.data.AppLanguageManager
import com.example.rio_player.data.AppLanguageOption
import com.example.rio_player.data.ResolvedLanguage

val LocalAppLanguage = compositionLocalOf { ResolvedLanguage.SPANISH }
val LocalAppLanguageOption = compositionLocalOf { AppLanguageOption.SYSTEM }
val LocalOnLanguageOptionChanged = compositionLocalOf<(AppLanguageOption) -> Unit> { {} }

@Composable
@ReadOnlyComposable
fun tr(es: String, en: String): String {
    return if (LocalAppLanguage.current == ResolvedLanguage.ENGLISH) en else es
}

fun tr(lang: ResolvedLanguage, es: String, en: String): String {
    return if (lang == ResolvedLanguage.ENGLISH) en else es
}

@Composable
fun ProvideAppLanguage(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    var selectedOption by remember { mutableStateOf(AppLanguageManager.getSavedLanguage(context)) }
    val resolvedLanguage = remember(selectedOption, configuration) {
        AppLanguageManager.resolveLanguage(selectedOption, configuration)
    }

    CompositionLocalProvider(
        LocalAppLanguage provides resolvedLanguage,
        LocalAppLanguageOption provides selectedOption,
        LocalOnLanguageOptionChanged provides { newOption ->
            selectedOption = newOption
            AppLanguageManager.saveLanguage(context, newOption)
        },
        content = content
    )
}
