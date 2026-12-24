package com.mgdevlab.opennutrilens.features.settings.presentation

import com.mgdevlab.opennutrilens.core.platform.HealthConnectAvailability
import com.mgdevlab.opennutrilens.core.platform.HealthConnectPermission
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ExternalRecordRemovalScope
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncConfig
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncError
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncState

/** Confirmation prompt shown before disabling sync when imported external records exist locally. */
data class DisableConfirmPrompt(
    val scope: ExternalRecordRemovalScope,
    val importedCount: Int,
)

/** Transient messages emitted by [HealthConnectSettingsViewModel]. */
enum class HealthConnectSettingsMessage {
    SYNC_COMPLETE,
    PERMISSIONS_NOT_GRANTED,
    IMPORTED_DATA_DELETED,
    SYNC_FAILED,
}

/** Immutable MVI state for [HealthConnectSettingsScreen]. */
data class HealthConnectSettingsState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.NOT_SUPPORTED,
    val config: HealthConnectSyncConfig = HealthConnectSyncConfig(),
    val grantedPermissions: Set<HealthConnectPermission> = emptySet(),
    val syncState: HealthConnectSyncState = HealthConnectSyncState.IDLE,
    val lastSyncedEpochMs: Long? = null,
    val lastError: HealthConnectSyncError? = null,
    val disableConfirmPrompt: DisableConfirmPrompt? = null,
    val showRationaleDialog: Boolean = false,
) {
    val isAvailable: Boolean get() = availability == HealthConnectAvailability.AVAILABLE
    val hasAnyGrantedPermission: Boolean get() = grantedPermissions.isNotEmpty()
    val missingPermissions: Set<HealthConnectPermission>
        get() = config.requiredPermissions() - grantedPermissions
    val hasAllRequiredPermissions: Boolean
        get() = missingPermissions.isEmpty()

    fun hasPermission(permission: HealthConnectPermission): Boolean =
        permission in grantedPermissions
}

/** User intents handled by [HealthConnectSettingsViewModel]. */
sealed interface HealthConnectSettingsIntent {
    data object RefreshStatus : HealthConnectSettingsIntent
    data class ToggleMasterSync(val enabled: Boolean) : HealthConnectSettingsIntent
    data class ToggleNutritionRead(val enabled: Boolean) : HealthConnectSettingsIntent
    data class ToggleNutritionWrite(val enabled: Boolean) : HealthConnectSettingsIntent
    data class ToggleHydrationRead(val enabled: Boolean) : HealthConnectSettingsIntent
    data class ToggleHydrationWrite(val enabled: Boolean) : HealthConnectSettingsIntent
    data class ToggleWeightRead(val enabled: Boolean) : HealthConnectSettingsIntent
    data class ToggleWeightWrite(val enabled: Boolean) : HealthConnectSettingsIntent
    data class ToggleAutoRecalcGoals(val enabled: Boolean) : HealthConnectSettingsIntent
    data object RequestMissingPermissions : HealthConnectSettingsIntent
    data class OnPermissionsResult(val grantedPermissionStrings: Set<String>) : HealthConnectSettingsIntent
    data object SyncNow : HealthConnectSettingsIntent
    data object OpenHealthConnectSettings : HealthConnectSettingsIntent
    data object ShowRationaleDialog : HealthConnectSettingsIntent
    data object DismissRationaleDialog : HealthConnectSettingsIntent
    data object ConfirmDisableKeepData : HealthConnectSettingsIntent
    data object ConfirmDisableDeleteData : HealthConnectSettingsIntent
    data object DismissDisableDialog : HealthConnectSettingsIntent
}

/** One-shot side effects emitted by [HealthConnectSettingsViewModel]. */
sealed interface HealthConnectSettingsEffect {
    data class LaunchPermissionRequest(val permissionStrings: Set<String>) : HealthConnectSettingsEffect
    data class ShowMessage(val message: HealthConnectSettingsMessage) : HealthConnectSettingsEffect
}
