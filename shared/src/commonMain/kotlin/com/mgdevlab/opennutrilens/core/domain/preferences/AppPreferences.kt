package com.mgdevlab.opennutrilens.core.domain.preferences

import com.mgdevlab.opennutrilens.core.domain.error.Error

/**
 * Persisted application-level preferences loaded at startup.
 *
 * @property languageTag Active BCP-47 language override (`"en"`, `"hu"`, `"sk"`), or `null` for
 * the system default.
 * @property isOnboardingCompleted Whether initial daily macro goals have been configured.
 */
data class AppPreferences(
    val languageTag: String? = null,
    val isOnboardingCompleted: Boolean = false,
)

/** Typed domain errors for [AppPreferencesRepository] operations. */
enum class AppPreferencesError : Error {
    READ_FAILED,
    WRITE_FAILED,
}
