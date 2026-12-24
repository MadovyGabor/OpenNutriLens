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

    /** Persists whether Health Connect Nutrition read sync is enabled. */
    suspend fun setHealthConnectNutritionReadEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists whether Health Connect Nutrition write sync is enabled. */
    suspend fun setHealthConnectNutritionWriteEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists whether Health Connect Hydration read sync is enabled. */
    suspend fun setHealthConnectHydrationReadEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists whether Health Connect Hydration write sync is enabled. */
    suspend fun setHealthConnectHydrationWriteEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists whether Health Connect Weight read sync is enabled. */
    suspend fun setHealthConnectWeightReadEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists whether Health Connect Weight write sync is enabled. */
    suspend fun setHealthConnectWeightWriteEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists whether external Health Connect weight updates recalculate daily goals. */
    suspend fun setHealthConnectAutoRecalcGoalsOnWeight(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists the last successful Health Connect sync timestamp. */
    suspend fun setHealthConnectLastSyncedEpochMs(
        epochMs: Long?,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists whether manual and automatic backups are encrypted as AES-256 ZIP archives. */
    suspend fun setBackupEncryptionEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists the active encryption key mode (generated recovery key vs custom password). */
    suspend fun setBackupKeyMode(
        mode: BackupKeyMode,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists the scheduled automatic backup frequency. */
    suspend fun setBackupAutoFrequency(
        frequency: AutoBackupFrequency,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists the SAF tree URI and display name of the automatic backup folder. */
    suspend fun setBackupAutoFolder(
        uri: String?,
        displayName: String?,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists the timestamp of the last successful manual backup export. */
    suspend fun setBackupLastManualEpochMs(
        epochMs: Long?,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Records a successful automatic backup and clears any prior automatic backup error. */
    suspend fun recordAutoBackupSuccess(
        epochMs: Long,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Records a failed automatic backup error code and timestamp. */
    suspend fun recordAutoBackupError(
        error: BackupAutoError,
        epochMs: Long,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists the timestamp up to which the Dashboard auto-backup error banner was dismissed. */
    suspend fun setBackupErrorDismissedEpochMs(
        epochMs: Long?,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists the soft backup reminder interval in days (`0` disables reminders). */
    suspend fun setBackupReminderIntervalDays(
        days: Int,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    /** Persists the epoch timestamp until which the soft backup reminder is snoozed. */
    suspend fun setBackupReminderSnoozedUntilEpochMs(
        epochMs: Long?,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
}
