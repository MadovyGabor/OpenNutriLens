package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.platform.WearNodeAvailability
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncConfig
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncStatusSnapshot
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainer
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainerRepository
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncStatusSnapshot
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * ViewModel exposing live profile, today's goals, AI model tier, encrypted API key status,
 * active drink container, and Wear OS sync status for the main Settings tab.
 */
class SettingsViewModel(
    profileRepository: ProfileRepository,
    appPreferencesRepository: AppPreferencesRepository,
    private val geminiKeyRepository: GeminiKeyRepository,
    drinkContainerRepository: DrinkContainerRepository? = null,
    wearSyncStatus: StateFlow<WearSyncStatusSnapshot>? = null,
    healthConnectSyncStatus: StateFlow<HealthConnectSyncStatusSnapshot>? = null,
    clock: Clock = Clock.System,
    timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {

    private val today = clock.now().toLocalDateTime(timeZoneProvider()).date
    private val containersFlow = drinkContainerRepository?.observeContainers()
        ?: flowOf(DrinkContainer.DEFAULT_DRINK_CONTAINERS)
    private val wearFlow = wearSyncStatus ?: MutableStateFlow(WearSyncStatusSnapshot())
    private val hcFlow = healthConnectSyncStatus ?: MutableStateFlow(HealthConnectSyncStatusSnapshot())

    val state: StateFlow<SettingsState> = combine(
        profileRepository.observeProfile(),
        profileRepository.observeDailyGoal(today),
        appPreferencesRepository.observePreferences(),
        geminiKeyRepository.observeHasApiKey(),
        combine(containersFlow, wearFlow, hcFlow) { containers, wear, hc ->
            Triple(containers, wear, hc)
        },
    ) { profile, todayGoals, preferences, hasApiKey, (containers, wear, hc) ->
        val hcConfig = HealthConnectSyncConfig.fromPreferences(preferences)
        SettingsState(
            isLoading = false,
            profile = profile,
            todayGoals = todayGoals,
            aiModelTier = preferences.aiModelTier,
            hasGeminiApiKey = hasApiKey,
            activeDrinkContainer = DrinkContainer.resolveSelected(
                containers = containers,
                selectedId = preferences.lastSelectedContainerId,
            ),
            isWearSupported = wear.isSupported,
            wearNodeAvailability = if (wear.isSupported) {
                wear.nodeStatus.availability
            } else {
                WearNodeAvailability.NOT_SUPPORTED
            },
            wearSyncState = wear.syncState,
            healthConnectAvailability = hc.availability,
            healthConnectEnabled = preferences.healthConnectSyncEnabled,
            healthConnectPermissionsMissing = preferences.healthConnectSyncEnabled &&
                !hc.permissionState.hasAllFor(hcConfig),
            healthConnectLastSyncedEpochMs = hc.lastSyncedEpochMs ?: preferences.hcLastSyncedEpochMs,
            backupAutoFrequency = preferences.backupAutoFrequency,
            backupAutoError = preferences.backupLastAutoErrorCode,
            backupLastManualEpochMs = preferences.backupLastManualEpochMs,
            backupLastAutoEpochMs = preferences.backupLastAutoEpochMs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsState(),
    )

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.RefreshKeyStatus -> geminiKeyRepository.refreshKeyStatus()
        }
    }
}
