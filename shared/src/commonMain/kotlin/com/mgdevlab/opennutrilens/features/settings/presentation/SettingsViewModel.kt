package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import kotlin.time.Clock
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * ViewModel exposing live profile, today's goals, AI model tier, and encrypted API key status
 * for the main Settings tab.
 */
class SettingsViewModel(
    profileRepository: ProfileRepository,
    appPreferencesRepository: AppPreferencesRepository,
    private val geminiKeyRepository: GeminiKeyRepository,
    clock: Clock = Clock.System,
    timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {

    private val today = clock.now().toLocalDateTime(timeZoneProvider()).date

    val state: StateFlow<SettingsState> = combine(
        profileRepository.observeProfile(),
        profileRepository.observeDailyGoal(today),
        appPreferencesRepository.observePreferences(),
        geminiKeyRepository.observeHasApiKey(),
    ) { profile, todayGoals, preferences, hasApiKey ->
        SettingsState(
            isLoading = false,
            profile = profile,
            todayGoals = todayGoals,
            aiModelTier = preferences.aiModelTier,
            hasGeminiApiKey = hasApiKey,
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
