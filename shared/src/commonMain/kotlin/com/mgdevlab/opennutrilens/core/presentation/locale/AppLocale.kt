package com.mgdevlab.opennutrilens.core.presentation.locale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue

/**
 * Platform-aware CompositionLocal for overriding the active application locale in-place.
 */
expect object LocalAppLocale {
    /** Whether changing the locale requires rebuilding the Compose UI tree via `key(...)`. */
    val rebuildsTreeOnChange: Boolean

    /** Current active BCP-47 language tag. */
    val current: String
        @Composable get

    /** Provides a locale override (`null` selects the system default). */
    @Composable
    infix fun provides(value: String?): ProvidedValue<*>
}

/**
 * Synchronously applies [languageTag] to the process locale before navigating forward so the
 * next screen's first frame renders in the new language.
 */
expect fun applyAppLocaleImmediately(languageTag: String)

/**
 * Freezes the exiting screen's locale while [hold] is `true` during Navigation 3 transitions so
 * texts do not flicker mid-animation.
 */
@Composable
expect fun KeepLocaleWhile(
    hold: Boolean,
    content: @Composable () -> Unit,
)
