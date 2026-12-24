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

    /** Persists the last selected drink container ID shared between phone and watch. */
    suspend fun setLastSelectedContainerId(
        containerId: String,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists the preferred Wear OS theme mode. */
    suspend fun setWearThemeMode(
        mode: WearThemeMode,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists whether Wear OS synchronization is explicitly enabled. */
    suspend fun setWearSyncEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists whether a Wear OS watch has ever connected to this phone. */
    suspend fun setWearHasConnected(
        hasConnected: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists the last confirmed Wear OS sync timestamp and monotonic sequence counter. */
    suspend fun updateWearSyncMeta(
        lastSyncedEpochMs: Long?,
        syncSeq: Long,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
}
