package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyTestResult
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyValidator
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVI ViewModel managing encrypted BYOK Gemini API key CRUD, lightweight key testing,
 * and 2-way model tier persistence (`FAST` vs. `COMPLEX`).
 */
class AiSettingsViewModel(
    private val geminiKeyRepository: GeminiKeyRepository,
    private val geminiKeyValidator: GeminiKeyValidator,
    private val appPreferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        AiSettingsState(
            apiKeyInput = geminiKeyRepository.getApiKey().orEmpty(),
            hasSavedKey = !geminiKeyRepository.getApiKey().isNullOrBlank(),
        ),
    )
    val state: StateFlow<AiSettingsState> = _state.asStateFlow()

    private val _effects = Channel<AiSettingsEffect>(Channel.BUFFERED)
    val effects: Flow<AiSettingsEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            appPreferencesRepository.observePreferences().collect { prefs ->
                _state.update { it.copy(selectedModelTier = prefs.aiModelTier) }
            }
        }
        viewModelScope.launch {
            geminiKeyRepository.observeHasApiKey().collect { hasKey ->
                _state.update { it.copy(hasSavedKey = hasKey) }
            }
        }
    }

    fun onIntent(intent: AiSettingsIntent) {
        when (intent) {
            is AiSettingsIntent.UpdateApiKey -> _state.update {
                it.copy(
                    apiKeyInput = intent.value.replace("\n", "").replace("\r", ""),
                    testState = if (it.testState is KeyTestUiState.Completed) KeyTestUiState.Idle else it.testState,
                )
            }
            AiSettingsIntent.ToggleKeyVisibility -> _state.update {
                it.copy(isKeyVisible = !it.isKeyVisible)
            }
            AiSettingsIntent.ToggleGuide -> _state.update {
                it.copy(isGuideExpanded = !it.isGuideExpanded)
            }
            is AiSettingsIntent.SelectModelTier -> selectModelTier(intent.tier)
            AiSettingsIntent.SaveKey -> saveKey()
            AiSettingsIntent.TestKey -> testKey()
            AiSettingsIntent.RequestRemoveKey -> _state.update { it.copy(showRemoveConfirmation = true) }
            AiSettingsIntent.DismissRemoveKey -> _state.update { it.copy(showRemoveConfirmation = false) }
            AiSettingsIntent.ConfirmRemoveKey -> removeKey()
        }
    }

    private fun selectModelTier(tier: AiModelTier) {
        if (tier == _state.value.selectedModelTier) return
        viewModelScope.launch {
            when (appPreferencesRepository.setAiModelTier(tier)) {
                is OperationResult.Success -> {
                    _effects.send(AiSettingsEffect.ShowMessage(AiSettingsMessage.MODEL_UPDATED))
                }
                is OperationResult.Error -> {
                    _effects.send(AiSettingsEffect.ShowMessage(AiSettingsMessage.MODEL_UPDATE_FAILED))
                }
            }
        }
    }

    private fun saveKey() {
        val cleaned = _state.value.apiKeyInput.trim()
        if (cleaned.isEmpty()) {
            _state.update {
                it.copy(testState = KeyTestUiState.Completed(GeminiKeyTestResult.BlankKey))
            }
            viewModelScope.launch {
                _effects.send(AiSettingsEffect.ShowMessage(AiSettingsMessage.KEY_BLANK))
            }
            return
        }

        _state.update { it.copy(isSaving = true) }
        val result = geminiKeyRepository.saveApiKey(cleaned)
        _state.update { it.copy(isSaving = false, apiKeyInput = cleaned) }
        viewModelScope.launch {
            when (result) {
                is OperationResult.Success -> {
                    _effects.send(AiSettingsEffect.ShowMessage(AiSettingsMessage.KEY_SAVED))
                }
                is OperationResult.Error -> {
                    _effects.send(AiSettingsEffect.ShowMessage(AiSettingsMessage.KEY_SAVE_FAILED))
                }
            }
        }
    }

    private fun testKey() {
        val current = _state.value
        if (current.testState is KeyTestUiState.Testing) return

        val keyToTest = current.apiKeyInput.trim()
        if (keyToTest.isEmpty()) {
            _state.update {
                it.copy(testState = KeyTestUiState.Completed(GeminiKeyTestResult.BlankKey))
            }
            return
        }

        _state.update { it.copy(testState = KeyTestUiState.Testing) }
        viewModelScope.launch {
            val result = geminiKeyValidator.testApiKey(
                apiKey = keyToTest,
                modelTier = current.selectedModelTier,
            )
            _state.update { it.copy(testState = KeyTestUiState.Completed(result)) }
        }
    }

    private fun removeKey() {
        _state.update { it.copy(showRemoveConfirmation = false) }
        val result = geminiKeyRepository.clearApiKey()
        viewModelScope.launch {
            when (result) {
                is OperationResult.Success -> {
                    _state.update {
                        it.copy(
                            apiKeyInput = "",
                            isKeyVisible = false,
                            testState = KeyTestUiState.Idle,
                        )
                    }
                    _effects.send(AiSettingsEffect.ShowMessage(AiSettingsMessage.KEY_REMOVED))
                }
                is OperationResult.Error -> {
                    _effects.send(AiSettingsEffect.ShowMessage(AiSettingsMessage.KEY_REMOVE_FAILED))
                }
            }
        }
    }
}
