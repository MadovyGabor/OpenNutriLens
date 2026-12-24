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
    LITE,
    FAST,
    COMPLEX,
}

/** Theme palette mode used by the Wear OS companion app and Water Tile. */
enum class WearThemeMode {
    BASIC_OLED,
    APP_THEME,
}

/** Scheduled automatic backup cadence. */
enum class AutoBackupFrequency {
    OFF,
    DAILY,
    WEEKLY,
}

/** Mode for encrypted ZIP backup key management. */
enum class BackupKeyMode {
    GENERATED,
    CUSTOM,
}

/** Typed, language-independent failure reasons for automatic background backups. */
enum class BackupAutoError {
    FOLDER_NOT_SELECTED,
    FOLDER_PERMISSION_REVOKED,
    FOLDER_NOT_FOUND,
    ENCRYPTION_KEY_MISSING,
    STORAGE_OR_IO_ERROR,
    UNKNOWN,
}

/** Default drink container ID preselected when no custom container has been chosen yet. */
const val DEFAULT_DRINK_CONTAINER_ID: String = "preset_glass"

/**
 * Persisted application-level preferences loaded at startup.
 *
 * @property languageTag Active BCP-47 language override (`"en"`, `"hu"`, `"sk"`), or `null` for
 * the system default.
 * @property themeMode Active theme preference ([ThemeMode.SYSTEM] by default).
 * @property aiModelTier Selected AI model tier ([AiModelTier.FAST] by default).
 * @property isOnboardingCompleted Whether initial daily macro goals have been configured.
 * @property healthConnectSyncEnabled Whether bidirectional Health Connect sync is enabled.
 * @property liteModelIdOverride Optional custom Gemini model ID override for [AiModelTier.LITE].
 * @property fastModelIdOverride Optional custom Gemini model ID override for [AiModelTier.FAST].
 * @property complexModelIdOverride Optional custom Gemini model ID override for [AiModelTier.COMPLEX].
 */
data class AppPreferences(
    val languageTag: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val aiModelTier: AiModelTier = AiModelTier.FAST,
    val isOnboardingCompleted: Boolean = false,
    val healthConnectSyncEnabled: Boolean = false,
    val liteModelIdOverride: String? = null,
    val fastModelIdOverride: String? = null,
    val complexModelIdOverride: String? = null,
    val lastSelectedContainerId: String = DEFAULT_DRINK_CONTAINER_ID,
    val wearThemeMode: WearThemeMode = WearThemeMode.BASIC_OLED,
    val wearSyncEnabled: Boolean = false,
    val wearHasConnected: Boolean = false,
    val wearLastSyncedEpochMs: Long? = null,
    val wearSyncSeq: Long = 0L,
    val hcNutritionReadEnabled: Boolean = true,
    val hcNutritionWriteEnabled: Boolean = true,
    val hcHydrationReadEnabled: Boolean = true,
    val hcHydrationWriteEnabled: Boolean = true,
    val hcWeightReadEnabled: Boolean = true,
    val hcWeightWriteEnabled: Boolean = true,
    val hcAutoRecalcGoalsOnWeight: Boolean = false,
    val hcLastSyncedEpochMs: Long? = null,
    val backupEncryptionEnabled: Boolean = false,
    val backupKeyMode: BackupKeyMode = BackupKeyMode.GENERATED,
    val backupAutoFrequency: AutoBackupFrequency = AutoBackupFrequency.OFF,
    val backupAutoFolderUri: String? = null,
    val backupAutoFolderDisplayName: String? = null,
    val backupLastManualEpochMs: Long? = null,
    val backupLastAutoEpochMs: Long? = null,
    val backupLastAutoErrorCode: BackupAutoError? = null,
    val backupLastAutoErrorEpochMs: Long? = null,
    val backupErrorDismissedEpochMs: Long? = null,
    val backupReminderIntervalDays: Int = 30,
    val backupReminderSnoozedUntilEpochMs: Long? = null,
)

/** Typed domain errors for [AppPreferencesRepository] operations. */
enum class AppPreferencesError : Error {
    READ_FAILED,
    WRITE_FAILED,
}
