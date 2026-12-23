package com.mgdevlab.opennutrilens.features.settings.presentation

import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile

/**
 * UI state for the main Settings tab.
 */
data class SettingsState(
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val todayGoals: DailyGoals? = null,
    val aiModelTier: AiModelTier = AiModelTier.FAST,
    val hasGeminiApiKey: Boolean = false,
)

/**
 * User intents for the main Settings tab.
 */
sealed interface SettingsIntent {
    data object RefreshKeyStatus : SettingsIntent
}
