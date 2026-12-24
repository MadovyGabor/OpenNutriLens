package com.mgdevlab.opennutrilens.features.backup.domain

import com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

const val BACKUP_CURRENT_SCHEMA_VERSION: Int = 1

@Serializable
data class BackupPayloadV1(
    val schemaVersion: Int = BACKUP_CURRENT_SCHEMA_VERSION,
    val appVersion: String = "",
    val exportedAtEpochMs: Long = 0L,
    val data: BackupDataV1 = BackupDataV1(),
)

@Serializable
data class BackupDataV1(
    val userProfile: BackupUserProfile? = null,
    val dailyGoals: List<BackupDailyGoals> = emptyList(),
    val loggedMeals: List<BackupLoggedMeal> = emptyList(),
    val savedTemplates: List<BackupSavedTemplate> = emptyList(),
    val cachedBarcodes: List<BackupCachedBarcode> = emptyList(),
    val waterLogs: List<BackupWaterLog> = emptyList(),
    val drinkContainers: List<BackupDrinkContainer> = emptyList(),
    val portablePreferences: BackupPortablePreferences? = null,
)

@Serializable
data class BackupUserProfile(
    val sex: String,
    val ageYears: Int,
    val heightCm: Double,
    val weightKg: Double,
    val activityLevel: String,
    val goalType: String,
    val updatedAtEpochMs: Long,
    val firstName: String? = null,
    val isTakingCreatine: Boolean = false,
)

@Serializable
data class BackupDailyGoals(
    val effectiveFromDate: String,
    val caloriesKcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterGoalMl: Int? = null,
    val isCustomOverride: Boolean = false,
    val updatedAtEpochMs: Long,
)

@Serializable
data class BackupLoggedMeal(
    val uuid: String,
    val localDate: String,
    val mealSlot: String,
    val name: String,
    val source: String,
    val totalGrams: Double,
    val totalCaloriesKcal: Double,
    val totalProteinG: Double,
    val totalCarbsG: Double,
    val totalFatG: Double,
    val aiConfidence: String? = null,
    val healthConnectRecordId: String? = null,
    val externalSourceApp: String? = null,
    val isReadOnly: Boolean = false,
    val loggedAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val items: List<BackupMealItem> = emptyList(),
)

@Serializable
data class BackupMealItem(
    val uuid: String,
    val name: String,
    val grams: Double,
    val caloriesKcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val isHiddenFat: Boolean = false,
    val isMacroOverridden: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
data class BackupSavedTemplate(
    val uuid: String,
    val name: String,
    val defaultMealSlot: String,
    val totalGrams: Double,
    val totalCaloriesKcal: Double,
    val totalProteinG: Double,
    val totalCarbsG: Double,
    val totalFatG: Double,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val lastUsedAtEpochMs: Long? = null,
    val isLiquid: Boolean = false,
    val items: List<BackupTemplateItem> = emptyList(),
    val portions: List<BackupTemplatePortion> = emptyList(),
)

@Serializable
data class BackupTemplateItem(
    val uuid: String,
    val name: String,
    val grams: Double,
    val caloriesKcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val isHiddenFat: Boolean = false,
    val isMacroOverridden: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
data class BackupTemplatePortion(
    val uuid: String,
    val label: String,
    val grams: Double,
    val sortOrder: Int = 0,
)

@Serializable
data class BackupCachedBarcode(
    val barcode: String,
    val productName: String,
    val brand: String? = null,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val servingWeightG: Double? = null,
    val packageWeightG: Double? = null,
    val source: String,
    val isUserOverride: Boolean = false,
    val cachedAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val imageUrl: String? = null,
    val unit: String = "G",
    val portions: List<BackupBarcodePortion> = emptyList(),
)

@Serializable
data class BackupBarcodePortion(
    val uuid: String,
    val label: String,
    val grams: Double,
    val sortOrder: Int = 0,
    val isAiSuggested: Boolean = false,
)

@Serializable
data class BackupWaterLog(
    val uuid: String,
    val localDate: String,
    val amountMl: Int,
    val healthConnectRecordId: String? = null,
    val externalSourceApp: String? = null,
    val isReadOnly: Boolean = false,
    val loggedAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Serializable
data class BackupDrinkContainer(
    val id: String,
    val name: String,
    val amountMl: Int,
    val sortOrder: Int,
    val presetKey: String? = null,
    val updatedAtEpochMs: Long,
)

/**
 * Exact 16 portable preference columns exported/imported across devices.
 * Device-specific columns (HC master toggle, Wear sync state, auto-backup config, reminders)
 * are intentionally excluded.
 */
@Serializable
data class BackupPortablePreferences(
    val languageTag: String? = null,
    val themeMode: String = "SYSTEM",
    val aiModelTier: String = "FAST",
    val onboardingCompleted: Boolean = false,
    val liteModelIdOverride: String? = null,
    val fastModelIdOverride: String? = null,
    val complexModelIdOverride: String? = null,
    val lastSelectedContainerId: String = "preset_glass",
    val wearThemeMode: String = "BASIC_OLED",
    val hcNutritionReadEnabled: Boolean = true,
    val hcNutritionWriteEnabled: Boolean = true,
    val hcHydrationReadEnabled: Boolean = true,
    val hcHydrationWriteEnabled: Boolean = true,
    val hcWeightReadEnabled: Boolean = true,
    val hcWeightWriteEnabled: Boolean = true,
    val hcAutoRecalcGoalsOnWeight: Boolean = false,
)

enum class BackupImportMode {
    MERGE,
    FULL_OVERWRITE,
}

data class LocalDataCounts(
    val mealsCount: Long = 0L,
    val templatesCount: Long = 0L,
    val barcodesCount: Long = 0L,
    val waterLogsCount: Long = 0L,
    val dailyGoalsCount: Long = 0L,
    val hasProfile: Boolean = false,
)

data class BackupImportPreview(
    val payload: BackupPayloadV1,
    val localCounts: LocalDataCounts,
    val isEncrypted: Boolean,
    val mealsCount: Int = payload.data.loggedMeals.size,
    val externalMealsCount: Int = payload.data.loggedMeals.count { it.isReadOnly },
    val templatesCount: Int = payload.data.savedTemplates.size,
    val barcodesCount: Int = payload.data.cachedBarcodes.size,
    val waterLogsCount: Int = payload.data.waterLogs.size,
    val dailyGoalsCount: Int = payload.data.dailyGoals.size,
    val hasProfile: Boolean = payload.data.userProfile != null,
)

data class BackupImportResult(
    val mode: BackupImportMode,
    val mealsAdded: Int = 0,
    val mealsUpdated: Int = 0,
    val mealsSkipped: Int = 0,
    val templatesImported: Int = 0,
    val barcodesImported: Int = 0,
    val waterLogsImported: Int = 0,
    val goalsImported: Int = 0,
    val preferencesRestored: Boolean = false,
    val hadHealthConnectOrWearPreferences: Boolean = false,
)

sealed interface BackupImportError {
    data object InvalidFormat : BackupImportError
    data class UnsupportedSchemaVersion(val foundVersion: Int) : BackupImportError
    data object FileTooLarge : BackupImportError
    data object ReadFailed : BackupImportError
    data object WrongPassword : BackupImportError
    data object CorruptedArchive : BackupImportError
    data object MissingBackupEntry : BackupImportError
    data object UnsupportedPlatform : BackupImportError
}

data class BackupExportArtifact(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
    val isEncrypted: Boolean,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BackupExportArtifact) return false
        return fileName == other.fileName &&
            mimeType == other.mimeType &&
            isEncrypted == other.isEncrypted &&
            bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + bytes.contentHashCode()
        result = 31 * result + isEncrypted.hashCode()
        return result
    }
}

data class ReminderActivityStats(
    val earliestActivityDate: LocalDate? = null,
    val totalLoggedMeals: Long = 0L,
)

data class DashboardBackupBannerState(
    val autoBackupError: BackupAutoError? = null,
    val autoBackupErrorEpochMs: Long? = null,
    val showBackupReminder: Boolean = false,
)
