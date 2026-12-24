package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.WearThemeMode
import com.mgdevlab.opennutrilens.features.wear.data.PhoneWearSyncCoordinator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WearSettingsViewModel(
    private val appPreferencesRepository: AppPreferencesRepository,
    private val phoneWearSyncCoordinator: PhoneWearSyncCoordinator,
) : ViewModel() {

    val state: StateFlow<WearSettingsState> = combine(
        phoneWearSyncCoordinator.status,
        appPreferencesRepository.observePreferences(),
    ) { syncStatus, prefs ->
        WearSettingsState(
            isSupported = syncStatus.isSupported,
            isSyncEnabled = prefs.wearSyncEnabled,
            nodeStatus = syncStatus.nodeStatus,
            syncState = syncStatus.syncState,
            lastSyncedEpochMs = syncStatus.lastSyncedEpochMs ?: prefs.wearLastSyncedEpochMs,
            lastError = syncStatus.lastError,
            watchThemeMode = prefs.wearThemeMode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WearSettingsState(),
    )

    fun onIntent(intent: WearSettingsIntent) {
        when (intent) {
            WearSettingsIntent.RefreshStatus -> viewModelScope.launch {
                phoneWearSyncCoordinator.refreshConnectionStatus()
            }
            is WearSettingsIntent.SetSyncEnabled -> viewModelScope.launch {
                appPreferencesRepository.setWearSyncEnabled(intent.enabled)
                if (intent.enabled) {
                    phoneWearSyncCoordinator.syncNow()
                }
            }
            WearSettingsIntent.SyncNow -> viewModelScope.launch {
                phoneWearSyncCoordinator.syncNow()
            }
            is WearSettingsIntent.SelectThemeMode -> viewModelScope.launch {
                appPreferencesRepository.setWearThemeMode(intent.mode)
            }
        }
    }
}
