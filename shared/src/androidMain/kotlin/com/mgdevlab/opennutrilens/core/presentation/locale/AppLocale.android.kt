package com.mgdevlab.opennutrilens.core.presentation.locale

import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

@Volatile
private var activeAppLocale: String? = null

private val initialSystemLocaleList: LocaleList by lazy { LocaleList.getDefault() }

actual object LocalAppLocale {
    actual val rebuildsTreeOnChange: Boolean = false

    actual val current: String
        @Composable
        get() = LocalConfiguration.current.locales.get(0)?.toLanguageTag()
            ?: Locale.getDefault().toLanguageTag()

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        val currentConfig = LocalConfiguration.current
        activeAppLocale = value
        val targetLocaleList = if (value != null) {
            LocaleList.forLanguageTags(value)
        } else {
            initialSystemLocaleList
        }
        val targetLocale = targetLocaleList.get(0) ?: Locale.getDefault()
        LocaleList.setDefault(targetLocaleList)
        Locale.setDefault(targetLocale)

        val overriddenConfig = remember(currentConfig, value) {
            Configuration(currentConfig).apply {
                setLocales(targetLocaleList)
                setLayoutDirection(targetLocale)
            }
        }
        return LocalConfiguration provides overriddenConfig
    }
}

actual fun applyAppLocaleImmediately(languageTag: String) {
    activeAppLocale = languageTag
    val targetLocaleList = LocaleList.forLanguageTags(languageTag)
    val targetLocale = targetLocaleList.get(0) ?: Locale.forLanguageTag(languageTag)
    LocaleList.setDefault(targetLocaleList)
    Locale.setDefault(targetLocale)
}

/**
 * Re-applies the active in-app locale to the Android process so OS configuration or background
 * lifecycle transitions cannot silently reset it.
 */
fun reapplyAppLocale() {
    val tag = activeAppLocale ?: return
    applyAppLocaleImmediately(tag)
}

@Composable
actual fun KeepLocaleWhile(
    hold: Boolean,
    content: @Composable () -> Unit,
) {
    val currentConfig = LocalConfiguration.current
    val heldConfig = remember(hold) { currentConfig }
    val effectiveConfig = if (hold) heldConfig else currentConfig
    CompositionLocalProvider(LocalConfiguration provides effectiveConfig) {
        content()
    }
}
