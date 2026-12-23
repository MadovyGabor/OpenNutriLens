package com.mgdevlab.opennutrilens.features.settings.presentation

import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyTestResult

/**
 * UI state for the live "Test Key" status banner.
 */
sealed interface KeyTestUiState {
    data object Idle : KeyTestUiState
    data object Testing : KeyTestUiState
    data class Completed(val result: GeminiKeyTestResult) : KeyTestUiState
}

/**
 * UI state for the AI & API Key (BYOK) Settings sub-screen.
 */
data class AiSettingsState(
    val apiKeyInput: String = "",
    val hasSavedKey: Boolean = false,
    val isKeyVisible: Boolean = false,
    val isGuideExpanded: Boolean = false,
    val selectedModelTier: AiModelTier = AiModelTier.FAST,
    val testState: KeyTestUiState = KeyTestUiState.Idle,
    val showRemoveConfirmation: Boolean = false,
    val isSaving: Boolean = false,
)

/**
 * User intents for the AI & API Key (BYOK) Settings sub-screen.
 */
sealed interface AiSettingsIntent {
    data class UpdateApiKey(val value: String) : AiSettingsIntent
    data object ToggleKeyVisibility : AiSettingsIntent
    data object ToggleGuide : AiSettingsIntent
    data class SelectModelTier(val tier: AiModelTier) : AiSettingsIntent
    data object SaveKey : AiSettingsIntent
    data object TestKey : AiSettingsIntent
    data object RequestRemoveKey : AiSettingsIntent
    data object ConfirmRemoveKey : AiSettingsIntent
    data object DismissRemoveKey : AiSettingsIntent
}

/**
 * One-shot UI messages emitted by [AiSettingsViewModel].
 */
enum class AiSettingsMessage {
    KEY_SAVED,
    KEY_REMOVED,
    KEY_SAVE_FAILED,
    KEY_REMOVE_FAILED,
    KEY_BLANK,
    MODEL_UPDATED,
    MODEL_UPDATE_FAILED,
}

sealed interface AiSettingsEffect {
    data class ShowMessage(val message: AiSettingsMessage) : AiSettingsEffect
}
