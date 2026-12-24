package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainer
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainerRepository
import com.mgdevlab.opennutrilens.features.hydration.domain.HydrationError
import com.mgdevlab.opennutrilens.features.hydration.domain.SaveDrinkContainerUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DrinkContainersSettingsViewModel(
    private val drinkContainerRepository: DrinkContainerRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val saveDrinkContainerUseCase: SaveDrinkContainerUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(DrinkContainersSettingsState())
    val state: StateFlow<DrinkContainersSettingsState> = _state.asStateFlow()

    private val _effects = Channel<DrinkContainersSettingsEffect>(Channel.BUFFERED)
    val effects: Flow<DrinkContainersSettingsEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            combine(
                drinkContainerRepository.observeContainers(),
                appPreferencesRepository.observePreferences(),
            ) { containers, prefs ->
                containers to prefs.lastSelectedContainerId
            }.collect { (containers, selectedId) ->
                _state.update { current ->
                    current.copy(
                        containers = containers,
                        selectedContainerId = DrinkContainer.resolveSelected(containers, selectedId).id,
                        isLoading = false,
                    )
                }
            }
        }
    }

    fun onIntent(intent: DrinkContainersSettingsIntent) {
        when (intent) {
            is DrinkContainersSettingsIntent.SelectDefault -> selectDefault(intent.containerId)
            DrinkContainersSettingsIntent.OpenAddDialog -> {
                _state.update {
                    it.copy(
                        editorDraft = DrinkContainerEditorDraft(
                            editingContainer = null,
                            nameInput = "",
                            amountInput = "250",
                        ),
                    )
                }
            }
            is DrinkContainersSettingsIntent.OpenEditDialog -> {
                _state.update {
                    it.copy(
                        editorDraft = DrinkContainerEditorDraft(
                            editingContainer = intent.container,
                            nameInput = intent.container.name,
                            amountInput = intent.container.amountMl.toString(),
                        ),
                    )
                }
            }
            DrinkContainersSettingsIntent.DismissDialog -> _state.update { it.copy(editorDraft = null) }
            is DrinkContainersSettingsIntent.UpdateName -> {
                _state.update { current ->
                    val draft = current.editorDraft ?: return@update current
                    current.copy(
                        editorDraft = draft.copy(
                            nameInput = intent.input.take(DrinkContainer.MAX_CONTAINER_NAME_LENGTH),
                            validationError = null,
                        ),
                    )
                }
            }
            is DrinkContainersSettingsIntent.UpdateAmount -> {
                val digitsOnly = intent.input.filter { it.isDigit() }.take(4)
                _state.update { current ->
                    val draft = current.editorDraft ?: return@update current
                    current.copy(
                        editorDraft = draft.copy(
                            amountInput = digitsOnly,
                            validationError = null,
                        ),
                    )
                }
            }
            DrinkContainersSettingsIntent.SaveDraft -> saveDraft()
            is DrinkContainersSettingsIntent.DeleteContainer -> deleteContainer(intent.containerId)
            DrinkContainersSettingsIntent.ResetToDefaults -> resetToDefaults()
        }
    }

    private fun selectDefault(containerId: String) {
        viewModelScope.launch {
            saveDrinkContainerUseCase.select(containerId)
        }
    }

    private fun saveDraft() {
        val draft = _state.value.editorDraft ?: return
        if (draft.isSaving) return
        val amountMl = draft.amountInput.toIntOrNull()
        val keepsPresetName = draft.editingContainer?.presetKey != null && draft.nameInput.trim().isEmpty()
        if (amountMl == null ||
            amountMl !in DrinkContainer.MIN_CONTAINER_ML..DrinkContainer.MAX_CONTAINER_ML ||
            (!keepsPresetName && draft.nameInput.trim().isEmpty())
        ) {
            _state.update {
                it.copy(editorDraft = draft.copy(validationError = DrinkContainerMessage.ERROR_INVALID_INPUT))
            }
            return
        }

        _state.update { it.copy(editorDraft = draft.copy(isSaving = true, validationError = null)) }
        viewModelScope.launch {
            when (
                val result = saveDrinkContainerUseCase.save(
                    existing = draft.editingContainer,
                    rawName = draft.nameInput,
                    amountMl = amountMl,
                )
            ) {
                is OperationResult.Success -> {
                    _state.update { it.copy(editorDraft = null) }
                    _effects.trySend(DrinkContainersSettingsEffect.ShowMessage(DrinkContainerMessage.SAVED))
                }
                is OperationResult.Error -> {
                    val message = result.error.toMessage()
                    _state.update { current ->
                        current.copy(editorDraft = current.editorDraft?.copy(isSaving = false, validationError = message))
                    }
                    _effects.trySend(DrinkContainersSettingsEffect.ShowMessage(message))
                }
            }
        }
    }

    private fun deleteContainer(containerId: String) {
        viewModelScope.launch {
            when (val result = saveDrinkContainerUseCase.delete(containerId)) {
                is OperationResult.Success -> {
                    _effects.trySend(DrinkContainersSettingsEffect.ShowMessage(DrinkContainerMessage.DELETED))
                }
                is OperationResult.Error -> {
                    _effects.trySend(DrinkContainersSettingsEffect.ShowMessage(result.error.toMessage()))
                }
            }
        }
    }

    private fun resetToDefaults() {
        viewModelScope.launch {
            when (val result = saveDrinkContainerUseCase.resetToDefaults()) {
                is OperationResult.Success -> {
                    _effects.trySend(DrinkContainersSettingsEffect.ShowMessage(DrinkContainerMessage.RESET))
                }
                is OperationResult.Error -> {
                    _effects.trySend(DrinkContainersSettingsEffect.ShowMessage(result.error.toMessage()))
                }
            }
        }
    }

    private fun HydrationError.toMessage(): DrinkContainerMessage = when (this) {
        HydrationError.INVALID_INPUT -> DrinkContainerMessage.ERROR_INVALID_INPUT
        HydrationError.CANNOT_DELETE_LAST_CONTAINER -> DrinkContainerMessage.ERROR_LAST_CONTAINER
        HydrationError.LIMIT_REACHED -> DrinkContainerMessage.ERROR_LIMIT_REACHED
        HydrationError.READ_FAILED, HydrationError.WRITE_FAILED -> DrinkContainerMessage.ERROR_SAVE_FAILED
    }
}
