package com.mgdevlab.opennutrilens.features.settings.presentation

import com.mgdevlab.opennutrilens.core.domain.preferences.WearThemeMode
import com.mgdevlab.opennutrilens.core.platform.WearNodeAvailability
import com.mgdevlab.opennutrilens.core.platform.WearNodeStatus
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncError
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncState

data class WearSettingsState(
    val isSupported: Boolean = false,
    val isSyncEnabled: Boolean = false,
    val nodeStatus: WearNodeStatus = WearNodeStatus(availability = WearNodeAvailability.NOT_SUPPORTED),
    val syncState: WearSyncState = WearSyncState.IDLE,
    val lastSyncedEpochMs: Long? = null,
    val lastError: WearSyncError? = null,
    val watchThemeMode: WearThemeMode = WearThemeMode.BASIC_OLED,
)

sealed interface WearSettingsIntent {
    data object RefreshStatus : WearSettingsIntent
    data class SetSyncEnabled(val enabled: Boolean) : WearSettingsIntent
    data object SyncNow : WearSettingsIntent
    data class SelectThemeMode(val mode: WearThemeMode) : WearSettingsIntent
}
