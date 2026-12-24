package com.mgdevlab.opennutrilens.core.data.preferences

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.mgdevlab.opennutrilens.core.database.App_preferences
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupKeyMode
import com.mgdevlab.opennutrilens.core.domain.preferences.DEFAULT_DRINK_CONTAINER_ID
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.domain.preferences.WearThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * SQLDelight-backed [AppPreferencesRepository] storing preferences in `app_preferences`.
 */
class LocalAppPreferencesRepository(
    private val database: OpenNutriLensDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AppPreferencesRepository {

    private val queries = database.appPreferencesQueries

    override fun observePreferences(): Flow<AppPreferences> =
        queries.selectPreferences()
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
            .map { row -> row?.toDomain() ?: AppPreferences() }
            .distinctUntilChanged()

    override suspend fun setLanguageTag(
        languageTag: String?,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateLanguageTag(languageTag)
    }

    override suspend fun setThemeMode(
        themeMode: ThemeMode,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateThemeMode(themeMode.name)
    }

    override suspend fun setAiModelTier(
        aiModelTier: AiModelTier,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateAiModelTier(aiModelTier.name)
    }

    override suspend fun setOnboardingCompleted(
        completed: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateOnboardingCompleted(if (completed) 1L else 0L)
    }

    override suspend fun setHealthConnectSyncEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateHealthConnectSyncEnabled(if (enabled) 1L else 0L)
    }

    override suspend fun setModelOverrides(
        fastModelId: String?,
        complexModelId: String?,
        liteModelId: String?,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        val normalizedLite = liteModelId?.trim()?.ifEmpty { null }
        val normalizedFast = fastModelId?.trim()?.ifEmpty { null }
        val normalizedComplex = complexModelId?.trim()?.ifEmpty { null }
        queries.updateModelOverrides(normalizedLite, normalizedFast, normalizedComplex)
    }

    override suspend fun setLastSelectedContainerId(
        containerId: String,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        val normalized = containerId.trim().ifEmpty { DEFAULT_DRINK_CONTAINER_ID }
        queries.updateLastSelectedContainerId(normalized)
    }

    override suspend fun setWearThemeMode(
        mode: WearThemeMode,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateWearThemeMode(mode.name)
    }

    override suspend fun setWearSyncEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateWearSyncEnabled(if (enabled) 1L else 0L)
    }

    override suspend fun setWearHasConnected(
        hasConnected: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateWearHasConnected(if (hasConnected) 1L else 0L)
    }

    override suspend fun updateWearSyncMeta(
        lastSyncedEpochMs: Long?,
        syncSeq: Long,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateWearSyncMeta(lastSyncedEpochMs, syncSeq)
    }

    override suspend fun setHealthConnectNutritionReadEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateHealthConnectNutritionRead(if (enabled) 1L else 0L)
    }

    override suspend fun setHealthConnectNutritionWriteEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateHealthConnectNutritionWrite(if (enabled) 1L else 0L)
    }

    override suspend fun setHealthConnectHydrationReadEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateHealthConnectHydrationRead(if (enabled) 1L else 0L)
    }

    override suspend fun setHealthConnectHydrationWriteEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateHealthConnectHydrationWrite(if (enabled) 1L else 0L)
    }

    override suspend fun setHealthConnectWeightReadEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateHealthConnectWeightRead(if (enabled) 1L else 0L)
    }

    override suspend fun setHealthConnectWeightWriteEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateHealthConnectWeightWrite(if (enabled) 1L else 0L)
    }

    override suspend fun setHealthConnectAutoRecalcGoalsOnWeight(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateHealthConnectAutoRecalcGoals(if (enabled) 1L else 0L)
    }

    override suspend fun setHealthConnectLastSyncedEpochMs(
        epochMs: Long?,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateHealthConnectLastSynced(epochMs)
    }

    override suspend fun setBackupEncryptionEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateBackupEncryptionEnabled(if (enabled) 1L else 0L)
    }

    override suspend fun setBackupKeyMode(
        mode: BackupKeyMode,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateBackupKeyMode(mode.name)
    }

    override suspend fun setBackupAutoFrequency(
        frequency: AutoBackupFrequency,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateBackupAutoFrequency(frequency.name)
    }

    override suspend fun setBackupAutoFolder(
        uri: String?,
        displayName: String?,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateBackupAutoFolder(uri, displayName)
    }

    override suspend fun setBackupLastManualEpochMs(
        epochMs: Long?,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateBackupLastManualEpochMs(epochMs)
    }

    override suspend fun recordAutoBackupSuccess(
        epochMs: Long,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateBackupAutoSuccess(epochMs)
    }

    override suspend fun recordAutoBackupError(
        error: BackupAutoError,
        epochMs: Long,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateBackupAutoError(error.name, epochMs)
    }

    override suspend fun setBackupErrorDismissedEpochMs(
        epochMs: Long?,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateBackupErrorDismissedEpochMs(epochMs)
    }

    override suspend fun setBackupReminderIntervalDays(
        days: Int,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateBackupReminderIntervalDays(days.coerceAtLeast(0).toLong())
    }

    override suspend fun setBackupReminderSnoozedUntilEpochMs(
        epochMs: Long?,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateBackupReminderSnoozedUntil(epochMs)
    }

    private suspend fun writePreference(
        block: () -> Unit,
    ): OperationResult<Unit, AppPreferencesError> = withContext(ioDispatcher) {
        try {
            queries.transaction {
                queries.insertDefaultIfMissing()
                block()
            }
            OperationResult.Success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            OperationResult.Error(AppPreferencesError.WRITE_FAILED)
        }
    }

    private fun App_preferences.toDomain(): AppPreferences = AppPreferences(
        languageTag = language_tag,
        themeMode = enumValueOrDefault(theme_mode, ThemeMode.SYSTEM),
        aiModelTier = enumValueOrDefault(ai_model_tier, AiModelTier.FAST),
        isOnboardingCompleted = onboarding_completed != 0L,
        healthConnectSyncEnabled = health_connect_sync_enabled != 0L,
        liteModelIdOverride = lite_model_id_override,
        fastModelIdOverride = fast_model_id_override,
        complexModelIdOverride = complex_model_id_override,
        lastSelectedContainerId = last_selected_container_id.ifBlank { DEFAULT_DRINK_CONTAINER_ID },
        wearThemeMode = enumValueOrDefault(wear_theme_mode, WearThemeMode.BASIC_OLED),
        wearSyncEnabled = wear_sync_enabled != 0L,
        wearHasConnected = wear_has_connected != 0L,
        wearLastSyncedEpochMs = wear_last_synced_epoch_ms,
        wearSyncSeq = wear_sync_seq,
        hcNutritionReadEnabled = hc_nutrition_read_enabled != 0L,
        hcNutritionWriteEnabled = hc_nutrition_write_enabled != 0L,
        hcHydrationReadEnabled = hc_hydration_read_enabled != 0L,
        hcHydrationWriteEnabled = hc_hydration_write_enabled != 0L,
        hcWeightReadEnabled = hc_weight_read_enabled != 0L,
        hcWeightWriteEnabled = hc_weight_write_enabled != 0L,
        hcAutoRecalcGoalsOnWeight = hc_auto_recalc_goals_on_weight != 0L,
        hcLastSyncedEpochMs = hc_last_synced_epoch_ms,
        backupEncryptionEnabled = backup_encryption_enabled != 0L,
        backupKeyMode = enumValueOrDefault(backup_key_mode, BackupKeyMode.GENERATED),
        backupAutoFrequency = enumValueOrDefault(backup_auto_frequency, AutoBackupFrequency.OFF),
        backupAutoFolderUri = backup_auto_folder_uri,
        backupAutoFolderDisplayName = backup_auto_folder_display_name,
        backupLastManualEpochMs = backup_last_manual_epoch_ms,
        backupLastAutoEpochMs = backup_last_auto_epoch_ms,
        backupLastAutoErrorCode = backup_last_auto_error_code?.let { code ->
            enumValues<BackupAutoError>().firstOrNull { it.name == code }
        },
        backupLastAutoErrorEpochMs = backup_last_auto_error_epoch_ms,
        backupErrorDismissedEpochMs = backup_error_dismissed_epoch_ms,
        backupReminderIntervalDays = backup_reminder_interval_days.toInt().coerceAtLeast(0),
        backupReminderSnoozedUntilEpochMs = backup_reminder_snoozed_until_epoch_ms,
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: default
}
