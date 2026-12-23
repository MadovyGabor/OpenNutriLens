package com.mgdevlab.opennutrilens.core.domain.preferences

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for observing and updating application-level preferences.
 */
interface AppPreferencesRepository {
    /** Emits the latest [AppPreferences] whenever they change. */
    fun observePreferences(): Flow<AppPreferences>

    /** Persists [languageTag] (`null` resets to system default). */
    suspend fun setLanguageTag(languageTag: String?): OperationResult<Unit, AppPreferencesError>

    /** Persists the user's preferred [themeMode]. */
    suspend fun setThemeMode(themeMode: ThemeMode): OperationResult<Unit, AppPreferencesError>

    /** Persists the selected [aiModelTier]. */
    suspend fun setAiModelTier(aiModelTier: AiModelTier): OperationResult<Unit, AppPreferencesError>

    /** Persists whether onboarding has been completed. */
    suspend fun setOnboardingCompleted(completed: Boolean): OperationResult<Unit, AppPreferencesError>

    /** Persists whether bidirectional Health Connect sync is enabled. */
    suspend fun setHealthConnectSyncEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError>

    /** Persists optional custom Gemini model ID overrides (`null` resets each tier to default). */
    suspend fun setModelOverrides(
        fastModelId: String?,
        complexModelId: String?,
        liteModelId: String? = null,
    ): OperationResult<Unit, AppPreferencesError>
}
