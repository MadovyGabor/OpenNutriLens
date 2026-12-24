package com.mgdevlab.opennutrilens.features.settings.presentation

import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError
import com.mgdevlab.opennutrilens.core.domain.preferences.DEFAULT_DRINK_CONTAINER_ID
import com.mgdevlab.opennutrilens.core.platform.HealthConnectAvailability
import com.mgdevlab.opennutrilens.core.platform.WearNodeAvailability
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainer
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncState

/**
 * UI state for the main Settings tab.
 */
data class SettingsState(
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val todayGoals: DailyGoals? = null,
    val aiModelTier: AiModelTier = AiModelTier.FAST,
    val hasGeminiApiKey: Boolean = false,
    val activeDrinkContainer: DrinkContainer = DrinkContainer.resolveSelected(
        DrinkContainer.DEFAULT_DRINK_CONTAINERS,
        DEFAULT_DRINK_CONTAINER_ID,
    ),
    val isWearSupported: Boolean = false,
    val wearNodeAvailability: WearNodeAvailability = WearNodeAvailability.NOT_SUPPORTED,
    val wearSyncState: WearSyncState = WearSyncState.IDLE,
    val healthConnectAvailability: HealthConnectAvailability = HealthConnectAvailability.NOT_SUPPORTED,
    val healthConnectEnabled: Boolean = false,
    val healthConnectPermissionsMissing: Boolean = false,
    val healthConnectLastSyncedEpochMs: Long? = null,
    val backupAutoFrequency: AutoBackupFrequency = AutoBackupFrequency.OFF,
    val backupAutoError: BackupAutoError? = null,
    val backupLastManualEpochMs: Long? = null,
    val backupLastAutoEpochMs: Long? = null,
)

/**
 * User intents for the main Settings tab.
 */
sealed interface SettingsIntent {
    data object RefreshKeyStatus : SettingsIntent
}
