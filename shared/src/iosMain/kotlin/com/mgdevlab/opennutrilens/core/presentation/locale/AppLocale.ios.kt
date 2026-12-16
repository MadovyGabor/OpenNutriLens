package com.mgdevlab.opennutrilens.core.presentation.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

private const val APPLE_LANGUAGES_KEY = "AppleLanguages"

private val LocalIosAppLocale = staticCompositionLocalOf {
    (NSLocale.preferredLanguages.firstOrNull() as? String) ?: "en"
}

actual object LocalAppLocale {
    actual val rebuildsTreeOnChange: Boolean = true

    actual val current: String
        @Composable
        get() = LocalIosAppLocale.current

    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        val defaults = NSUserDefaults.standardUserDefaults
        if (value != null) {
            defaults.setObject(listOf(value), forKey = APPLE_LANGUAGES_KEY)
        } else {
            defaults.removeObjectForKey(APPLE_LANGUAGES_KEY)
        }
        val resolved = value ?: (NSLocale.preferredLanguages.firstOrNull() as? String) ?: "en"
        return LocalIosAppLocale provides resolved
    }
}

actual fun applyAppLocaleImmediately(languageTag: String) {
    NSUserDefaults.standardUserDefaults.setObject(
        listOf(languageTag),
        forKey = APPLE_LANGUAGES_KEY,
    )
}

@Composable
actual fun KeepLocaleWhile(
    hold: Boolean,
    content: @Composable () -> Unit,
) {
    content()
}
