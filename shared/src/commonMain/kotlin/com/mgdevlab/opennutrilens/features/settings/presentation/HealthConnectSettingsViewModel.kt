package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.platform.HealthConnectAvailability
import com.mgdevlab.opennutrilens.core.platform.HealthConnectBridge
import com.mgdevlab.opennutrilens.core.platform.HealthConnectPermission
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ExternalRecordRemovalScope
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncConfig
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncState
import com.mgdevlab.opennutrilens.features.healthconnect.domain.RemoveImportedHealthConnectDataUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Unidirectional MVI ViewModel managing Health Connect opt-in sync, granular read/write
 * permissions, smart Keep/Delete confirmation prompts, and manual sync triggers.
 */
class HealthConnectSettingsViewModel(
    private val appPreferencesRepository: AppPreferencesRepository,
    private val healthConnectBridge: HealthConnectBridge,
    private val healthConnectSyncGateway: HealthConnectSyncGateway,
    private val removeImportedHealthConnectDataUseCase: RemoveImportedHealthConnectDataUseCase,
) : ViewModel() {

    private var pendingMasterEnable = false

    private val _state = MutableStateFlow(
        HealthConnectSettingsState(
            availability = healthConnectBridge.getAvailability(),
        ),
    )
    val state: StateFlow<HealthConnectSettingsState> = _state.asStateFlow()

    private val _effects = Channel<HealthConnectSettingsEffect>(Channel.BUFFERED)
    val effects: Flow<HealthConnectSettingsEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            combine(
                appPreferencesRepository.observePreferences(),
                healthConnectSyncGateway.status,
            ) { prefs, syncStatus ->
                HealthConnectSyncConfig.fromPreferences(prefs) to syncStatus
            }.collect { (config, syncStatus) ->
                _state.update { current ->
                    current.copy(
                        availability = syncStatus.availability,
                        config = config,
                        grantedPermissions = syncStatus.permissionState.granted,
                        syncState = syncStatus.syncState,
                        lastSyncedEpochMs = syncStatus.lastSyncedEpochMs ?: config.lastSyncedEpochMs,
                        lastError = syncStatus.lastError,
                    )
                }
            }
        }
        refreshStatus()
    }

    fun onIntent(intent: HealthConnectSettingsIntent) {
        when (intent) {
            HealthConnectSettingsIntent.RefreshStatus -> refreshStatus()
            is HealthConnectSettingsIntent.ToggleMasterSync -> handleMasterToggle(intent.enabled)
            is HealthConnectSettingsIntent.ToggleNutritionRead ->
                handleReadToggle(
                    enabled = intent.enabled,
                    permission = HealthConnectPermission.READ_NUTRITION,
                    scope = ExternalRecordRemovalScope.NUTRITION_ONLY,
                    persist = { appPreferencesRepository.setHealthConnectNutritionReadEnabled(it) },
                )
            is HealthConnectSettingsIntent.ToggleNutritionWrite ->
                handleWriteToggle(
                    enabled = intent.enabled,
                    permission = HealthConnectPermission.WRITE_NUTRITION,
                    persist = { appPreferencesRepository.setHealthConnectNutritionWriteEnabled(it) },
                )
            is HealthConnectSettingsIntent.ToggleHydrationRead ->
                handleReadToggle(
                    enabled = intent.enabled,
                    permission = HealthConnectPermission.READ_HYDRATION,
                    scope = ExternalRecordRemovalScope.HYDRATION_ONLY,
                    persist = { appPreferencesRepository.setHealthConnectHydrationReadEnabled(it) },
                )
            is HealthConnectSettingsIntent.ToggleHydrationWrite ->
                handleWriteToggle(
                    enabled = intent.enabled,
                    permission = HealthConnectPermission.WRITE_HYDRATION,
                    persist = { appPreferencesRepository.setHealthConnectHydrationWriteEnabled(it) },
                )
            is HealthConnectSettingsIntent.ToggleWeightRead ->
                handleWeightReadToggle(intent.enabled)
            is HealthConnectSettingsIntent.ToggleWeightWrite ->
                handleWriteToggle(
                    enabled = intent.enabled,
                    permission = HealthConnectPermission.WRITE_WEIGHT,
                    persist = { appPreferencesRepository.setHealthConnectWeightWriteEnabled(it) },
                )
            is HealthConnectSettingsIntent.ToggleAutoRecalcGoals -> {
                viewModelScope.launch {
                    appPreferencesRepository.setHealthConnectAutoRecalcGoalsOnWeight(intent.enabled)
                }
            }
            HealthConnectSettingsIntent.RequestMissingPermissions -> requestMissingPermissions()
            is HealthConnectSettingsIntent.OnPermissionsResult ->
                handlePermissionsResult(intent.grantedPermissionStrings)
            HealthConnectSettingsIntent.SyncNow -> syncNow()
            HealthConnectSettingsIntent.OpenHealthConnectSettings -> {
                healthConnectBridge.openHealthConnectSettings()
            }
            HealthConnectSettingsIntent.ShowRationaleDialog ->
                _state.update { it.copy(showRationaleDialog = true) }
            HealthConnectSettingsIntent.DismissRationaleDialog ->
                _state.update { it.copy(showRationaleDialog = false) }
            HealthConnectSettingsIntent.ConfirmDisableKeepData -> confirmDisable(deleteImported = false)
            HealthConnectSettingsIntent.ConfirmDisableDeleteData -> confirmDisable(deleteImported = true)
            HealthConnectSettingsIntent.DismissDisableDialog ->
                _state.update { it.copy(disableConfirmPrompt = null) }
        }
    }

    private fun refreshStatus() {
        viewModelScope.launch {
            healthConnectSyncGateway.refreshStatus()
        }
    }

    private fun handleMasterToggle(enabled: Boolean) {
        if (enabled) {
            if (_state.value.availability != HealthConnectAvailability.AVAILABLE) return
            viewModelScope.launch {
                val snapshot = healthConnectSyncGateway.refreshStatus()
                val missing = _state.value.config.requiredPermissions() - snapshot.permissionState.granted
                if (missing.isEmpty()) {
                    pendingMasterEnable = false
                    appPreferencesRepository.setHealthConnectSyncEnabled(true)
                    healthConnectSyncGateway.syncTodayOutboundAndPullRecent()
                } else {
                    pendingMasterEnable = true
                    val strings = healthConnectBridge.toPlatformPermissionStrings(missing)
                    _effects.trySend(HealthConnectSettingsEffect.LaunchPermissionRequest(strings))
                }
            }
        } else {
            promptOrDisable(ExternalRecordRemovalScope.ALL_EXTERNAL)
        }
    }

    private fun handleReadToggle(
        enabled: Boolean,
        permission: HealthConnectPermission,
        scope: ExternalRecordRemovalScope,
        persist: suspend (Boolean) -> Unit,
    ) {
        if (enabled) {
            viewModelScope.launch {
                persist(true)
                if (_state.value.config.masterEnabled && !hasPermission(permission)) {
                    val strings = healthConnectBridge.toPlatformPermissionStrings(setOf(permission))
                    _effects.trySend(HealthConnectSettingsEffect.LaunchPermissionRequest(strings))
                }
            }
        } else {
            promptOrDisable(scope)
        }
    }

    private fun handleWeightReadToggle(enabled: Boolean) {
        viewModelScope.launch {
            appPreferencesRepository.setHealthConnectWeightReadEnabled(enabled)
            if (enabled && _state.value.config.masterEnabled &&
                !hasPermission(HealthConnectPermission.READ_WEIGHT)
            ) {
                val strings = healthConnectBridge.toPlatformPermissionStrings(
                    setOf(HealthConnectPermission.READ_WEIGHT),
                )
                _effects.trySend(HealthConnectSettingsEffect.LaunchPermissionRequest(strings))
            }
        }
    }

    private fun handleWriteToggle(
        enabled: Boolean,
        permission: HealthConnectPermission,
        persist: suspend (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            persist(enabled)
            if (enabled && _state.value.config.masterEnabled && !hasPermission(permission)) {
                val strings = healthConnectBridge.toPlatformPermissionStrings(setOf(permission))
                _effects.trySend(HealthConnectSettingsEffect.LaunchPermissionRequest(strings))
            }
        }
    }

    private fun requestMissingPermissions() {
        val missing = _state.value.missingPermissions
        if (missing.isEmpty()) return
        val strings = healthConnectBridge.toPlatformPermissionStrings(missing)
        _effects.trySend(HealthConnectSettingsEffect.LaunchPermissionRequest(strings))
    }

    private fun handlePermissionsResult(grantedPermissionStrings: Set<String>) {
        viewModelScope.launch {
            val snapshot = healthConnectSyncGateway.refreshStatus()
            val grantedNow = snapshot.permissionState.granted.ifEmpty {
                healthConnectBridge.fromPlatformPermissionStrings(grantedPermissionStrings)
            }
            if (pendingMasterEnable) {
                pendingMasterEnable = false
                if (grantedNow.isEmpty()) {
                    appPreferencesRepository.setHealthConnectSyncEnabled(false)
                    _effects.trySend(
                        HealthConnectSettingsEffect.ShowMessage(
                            HealthConnectSettingsMessage.PERMISSIONS_NOT_GRANTED,
                        ),
                    )
                } else {
                    appPreferencesRepository.setHealthConnectSyncEnabled(true)
                    healthConnectSyncGateway.syncTodayOutboundAndPullRecent()
                }
            } else if (grantedNow.isEmpty() && grantedPermissionStrings.isEmpty()) {
                _effects.trySend(
                    HealthConnectSettingsEffect.ShowMessage(
                        HealthConnectSettingsMessage.PERMISSIONS_NOT_GRANTED,
                    ),
                )
            }
        }
    }

    private fun promptOrDisable(scope: ExternalRecordRemovalScope) {
        viewModelScope.launch {
            val count = removeImportedHealthConnectDataUseCase.countImported(scope)
            if (count > 0) {
                _state.update {
                    it.copy(disableConfirmPrompt = DisableConfirmPrompt(scope = scope, importedCount = count))
                }
            } else {
                applyDisableScope(scope)
            }
        }
    }

    private fun confirmDisable(deleteImported: Boolean) {
        val prompt = _state.value.disableConfirmPrompt ?: return
        _state.update { it.copy(disableConfirmPrompt = null) }
        viewModelScope.launch {
            applyDisableScope(prompt.scope)
            if (deleteImported) {
                removeImportedHealthConnectDataUseCase(prompt.scope)
                _effects.trySend(
                    HealthConnectSettingsEffect.ShowMessage(
                        HealthConnectSettingsMessage.IMPORTED_DATA_DELETED,
                    ),
                )
            }
        }
    }

    private suspend fun applyDisableScope(scope: ExternalRecordRemovalScope) {
        when (scope) {
            ExternalRecordRemovalScope.ALL_EXTERNAL ->
                appPreferencesRepository.setHealthConnectSyncEnabled(false)
            ExternalRecordRemovalScope.NUTRITION_ONLY ->
                appPreferencesRepository.setHealthConnectNutritionReadEnabled(false)
            ExternalRecordRemovalScope.HYDRATION_ONLY ->
                appPreferencesRepository.setHealthConnectHydrationReadEnabled(false)
        }
    }

    private fun syncNow() {
        viewModelScope.launch {
            val result = healthConnectSyncGateway.syncNow()
            val message = when (result.syncState) {
                HealthConnectSyncState.SYNCED -> HealthConnectSettingsMessage.SYNC_COMPLETE
                HealthConnectSyncState.ERROR -> HealthConnectSettingsMessage.SYNC_FAILED
                else -> return@launch
            }
            _effects.trySend(HealthConnectSettingsEffect.ShowMessage(message))
        }
    }

    private fun hasPermission(permission: HealthConnectPermission): Boolean =
        permission in _state.value.grantedPermissions
}
