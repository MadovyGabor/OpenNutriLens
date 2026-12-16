package com.mgdevlab.opennutrilens.core.domain.preferences

import com.mgdevlab.opennutrilens.core.domain.error.Error

/** Preferred color theme mode for the application UI. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/** Selected Gemini model tier for AI meal & label analysis. */
enum class AiModelTier {
    FAST,
    COMPLEX,
}

/**
 * Persisted application-level preferences loaded at startup.
 *
 * @property languageTag Active BCP-47 language override (`"en"`, `"hu"`, `"sk"`), or `null` for
 * the system default.
 * @property themeMode Active theme preference ([ThemeMode.SYSTEM] by default).
 * @property aiModelTier Selected AI model tier ([AiModelTier.FAST] by default).
 * @property isOnboardingCompleted Whether initial daily macro goals have been configured.
 * @property healthConnectSyncEnabled Whether bidirectional Health Connect sync is enabled.
 */
data class AppPreferences(
    val languageTag: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val aiModelTier: AiModelTier = AiModelTier.FAST,
    val isOnboardingCompleted: Boolean = false,
    val healthConnectSyncEnabled: Boolean = false,
)

/** Typed domain errors for [AppPreferencesRepository] operations. */
enum class AppPreferencesError : Error {
    READ_FAILED,
    WRITE_FAILED,
}
