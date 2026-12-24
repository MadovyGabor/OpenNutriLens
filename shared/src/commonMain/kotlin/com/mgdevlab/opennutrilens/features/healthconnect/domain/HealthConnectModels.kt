package com.mgdevlab.opennutrilens.features.healthconnect.domain

import com.mgdevlab.opennutrilens.core.domain.error.Error
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.platform.HealthConnectAvailability
import com.mgdevlab.opennutrilens.core.platform.HealthConnectPermission

/** Health Connect data domains managed independently by OpenNutriLens. */
enum class HealthConnectDataType {
    NUTRITION,
    HYDRATION,
    WEIGHT,
}

/** Normalized Health Connect sync configuration derived from [AppPreferences]. */
data class HealthConnectSyncConfig(
    val masterEnabled: Boolean = false,
    val nutritionRead: Boolean = true,
    val nutritionWrite: Boolean = true,
    val hydrationRead: Boolean = true,
    val hydrationWrite: Boolean = true,
    val weightRead: Boolean = true,
    val weightWrite: Boolean = true,
    val autoRecalcGoalsOnWeight: Boolean = false,
    val lastSyncedEpochMs: Long? = null,
) {
    /** Returns the logical permissions needed for all currently enabled read/write directions. */
    fun requiredPermissions(): Set<HealthConnectPermission> = buildSet {
        if (nutritionRead) add(HealthConnectPermission.READ_NUTRITION)
        if (nutritionWrite) add(HealthConnectPermission.WRITE_NUTRITION)
        if (hydrationRead) add(HealthConnectPermission.READ_HYDRATION)
        if (hydrationWrite) add(HealthConnectPermission.WRITE_HYDRATION)
        if (weightRead) add(HealthConnectPermission.READ_WEIGHT)
        if (weightWrite) add(HealthConnectPermission.WRITE_WEIGHT)
    }

    companion object {
        fun fromPreferences(prefs: AppPreferences): HealthConnectSyncConfig =
            HealthConnectSyncConfig(
                masterEnabled = prefs.healthConnectSyncEnabled,
                nutritionRead = prefs.hcNutritionReadEnabled,
                nutritionWrite = prefs.hcNutritionWriteEnabled,
                hydrationRead = prefs.hcHydrationReadEnabled,
                hydrationWrite = prefs.hcHydrationWriteEnabled,
                weightRead = prefs.hcWeightReadEnabled,
                weightWrite = prefs.hcWeightWriteEnabled,
                autoRecalcGoalsOnWeight = prefs.hcAutoRecalcGoalsOnWeight,
                lastSyncedEpochMs = prefs.hcLastSyncedEpochMs,
            )
    }
}

/** Current OS-level Health Connect permission grant snapshot. */
data class HealthConnectPermissionState(
    val granted: Set<HealthConnectPermission> = emptySet(),
) {
    fun has(permission: HealthConnectPermission): Boolean = permission in granted

    fun missingFor(config: HealthConnectSyncConfig): Set<HealthConnectPermission> =
        config.requiredPermissions() - granted

    fun hasAllFor(config: HealthConnectSyncConfig): Boolean = missingFor(config).isEmpty()
}

/** High-level execution state of the Health Connect sync coordinator. */
enum class HealthConnectSyncState {
    IDLE,
    SYNCING,
    SYNCED,
    ERROR,
}

/** Typed domain errors surfaced by Health Connect sync operations. */
enum class HealthConnectSyncError : Error {
    NOT_AVAILABLE,
    PERMISSIONS_MISSING,
    READ_FAILED,
    WRITE_FAILED,
}

/** Live status snapshot exposed by [HealthConnectSyncGateway.status]. */
data class HealthConnectSyncStatusSnapshot(
    val availability: HealthConnectAvailability = HealthConnectAvailability.NOT_SUPPORTED,
    val permissionState: HealthConnectPermissionState = HealthConnectPermissionState(),
    val syncState: HealthConnectSyncState = HealthConnectSyncState.IDLE,
    val lastSyncedEpochMs: Long? = null,
    val lastError: HealthConnectSyncError? = null,
)

/** One-shot notification emitted when an external weight record updates the local profile. */
data class HealthConnectWeightUpdateEvent(
    val weightKg: Double,
    val goalsRecalculated: Boolean,
)

/** Scope for deleting imported read-only Health Connect records on toggle-off. */
enum class ExternalRecordRemovalScope {
    ALL_EXTERNAL,
    NUTRITION_ONLY,
    HYDRATION_ONLY,
}
