package com.mgdevlab.opennutrilens.features.settings.presentation

import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelConfig
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyTestResult
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiModelInfo
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiModelsFetchResult

/**
 * UI state for the live "Test Key" status banner.
 */
sealed interface KeyTestUiState {
    data object Idle : KeyTestUiState
    data object Testing : KeyTestUiState
    data class Completed(val result: GeminiKeyTestResult) : KeyTestUiState
}

/**
 * UI state for fetching available Gemini models from `/v1beta/models`.
 */
sealed interface ModelsFetchUiState {
    data object Idle : ModelsFetchUiState
    data object Loading : ModelsFetchUiState
    data class Loaded(val models: List<GeminiModelInfo>) : ModelsFetchUiState
    data class Error(val result: GeminiModelsFetchResult) : ModelsFetchUiState
}

/**
 * Which tier's model ID override is currently open in the picker dialog.
 */
enum class ModelPickerTarget {
    LITE,
    FAST,
    COMPLEX,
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
    val isAdvancedExpanded: Boolean = false,
    val liteModelIdOverride: String? = null,
    val fastModelIdOverride: String? = null,
    val complexModelIdOverride: String? = null,
    val modelsFetchState: ModelsFetchUiState = ModelsFetchUiState.Idle,
    val activeModelPickerTarget: ModelPickerTarget? = null,
) {
    val effectiveLiteModelId: String
        get() = AiModelConfig.modelIdFor(
            tier = AiModelTier.LITE,
            fastOverride = fastModelIdOverride,
            complexOverride = complexModelIdOverride,
            liteOverride = liteModelIdOverride,
        )

    val effectiveFastModelId: String
        get() = AiModelConfig.modelIdFor(
            tier = AiModelTier.FAST,
            fastOverride = fastModelIdOverride,
            complexOverride = complexModelIdOverride,
            liteOverride = liteModelIdOverride,
        )

    val effectiveComplexModelId: String
        get() = AiModelConfig.modelIdFor(
            tier = AiModelTier.COMPLEX,
            fastOverride = fastModelIdOverride,
            complexOverride = complexModelIdOverride,
            liteOverride = liteModelIdOverride,
        )

    val activeModelIdOverride: String?
        get() = when (selectedModelTier) {
            AiModelTier.LITE -> liteModelIdOverride
            AiModelTier.FAST -> fastModelIdOverride
            AiModelTier.COMPLEX -> complexModelIdOverride
        }

    val hasAnyModelOverride: Boolean
        get() = !liteModelIdOverride.isNullOrBlank() ||
            !fastModelIdOverride.isNullOrBlank() ||
            !complexModelIdOverride.isNullOrBlank()
}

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
    data object ToggleAdvanced : AiSettingsIntent
    data object FetchAvailableModels : AiSettingsIntent
    data class OpenModelPicker(val target: ModelPickerTarget) : AiSettingsIntent
    data object DismissModelPicker : AiSettingsIntent
    data class SelectModelOverride(val target: ModelPickerTarget, val modelId: String) : AiSettingsIntent
    data object ResetModelOverrides : AiSettingsIntent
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
    MODEL_OVERRIDES_RESET,
}

sealed interface AiSettingsEffect {
    data class ShowMessage(val message: AiSettingsMessage) : AiSettingsEffect
}
