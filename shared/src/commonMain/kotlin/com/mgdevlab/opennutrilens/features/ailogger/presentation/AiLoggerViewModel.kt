package com.mgdevlab.opennutrilens.features.ailogger.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiDraftCalculator
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiEditableItem
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiLoggerError
import com.mgdevlab.opennutrilens.features.ailogger.domain.AnalyzeMealUseCase
import com.mgdevlab.opennutrilens.features.ailogger.domain.RefineMealUseCase
import com.mgdevlab.opennutrilens.features.ailogger.domain.SaveAiMealUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.LocalSearchCorpus
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchLocalFoodsUseCase
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import kotlin.math.roundToInt
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalUuidApi::class)
class AiLoggerViewModel(
    private val geminiKeyRepository: GeminiKeyRepository,
    private val mealPhotoStorage: MealPhotoStorage,
    private val analyzeMealUseCase: AnalyzeMealUseCase,
    private val refineMealUseCase: RefineMealUseCase,
    private val saveAiMealUseCase: SaveAiMealUseCase,
    private val searchLocalFoodsUseCase: SearchLocalFoodsUseCase? = null,
    private val idGenerator: () -> String = { Uuid.random().toString() },
) : ViewModel() {

    private val _state = MutableStateFlow(
        AiLoggerState(
            hasApiKey = !geminiKeyRepository.getApiKey().isNullOrBlank(),
        ),
    )
    val state: StateFlow<AiLoggerState> = _state.asStateFlow()

    private val _effects = Channel<AiLoggerEffect>(Channel.BUFFERED)
    val effects: Flow<AiLoggerEffect> = _effects.receiveAsFlow()

    private val unsavedPhotoPaths = mutableSetOf<String>()
    private var localSearchCorpus: LocalSearchCorpus? = null

    init {
        viewModelScope.launch {
            geminiKeyRepository.observeHasApiKey().collect { hasKey ->
                _state.update { it.copy(hasApiKey = hasKey) }
            }
        }
    }

    fun onIntent(intent: AiLoggerIntent) {
        when (intent) {
            is AiLoggerIntent.StartSession -> startSession(intent)
            is AiLoggerIntent.UpdateLanguageTag -> _state.update { it.copy(languageTag = intent.languageTag) }
            is AiLoggerIntent.SelectDictationLanguage -> _state.update {
                it.copy(dictationLanguageTag = intent.languageTag)
            }
            is AiLoggerIntent.SelectSlot -> _state.update { it.copy(selectedSlot = intent.slot) }
            is AiLoggerIntent.AttachPhoto -> attachPhoto(intent.relativePath)
            AiLoggerIntent.RemovePhoto -> removePhoto()
            is AiLoggerIntent.UpdatePromptText -> _state.update {
                it.copy(promptText = intent.text, inputError = null)
            }
            is AiLoggerIntent.AppendDictatedPrompt -> appendDictatedPrompt(intent.transcript)
            AiLoggerIntent.Analyze -> analyze(overrideTier = null, navigateToPreview = true)
            AiLoggerIntent.RetryAnalysis -> analyze(overrideTier = null, navigateToPreview = true)
            AiLoggerIntent.OpenAiSettings -> _effects.trySend(AiLoggerEffect.NavigateToAiSettings)
            AiLoggerIntent.DiscardSession -> discardSession()

            is AiLoggerIntent.UpdateMealName -> _state.update { current ->
                current.copy(draft = current.draft?.copy(mealName = intent.name))
            }
            is AiLoggerIntent.UpdateItemGrams -> updateItemGrams(intent.itemId, intent.rawGrams)
            is AiLoggerIntent.ToggleItemMacroOverrideExpanded -> _state.update { current ->
                val next = if (current.expandedItemId == intent.itemId) null else intent.itemId
                current.copy(expandedItemId = next)
            }
            is AiLoggerIntent.UpdateItemManualMacros -> updateItem(intent.itemId) { item ->
                AiDraftCalculator.overrideItemMacros(
                    item = item,
                    caloriesKcal = intent.calories,
                    proteinG = intent.protein,
                    carbsG = intent.carbs,
                    fatG = intent.fat,
                )
            }
            is AiLoggerIntent.ResetItemMacroOverride -> updateItem(intent.itemId) { item ->
                AiDraftCalculator.resetItemMacroOverride(item)
            }
            is AiLoggerIntent.DeleteItem -> deleteItem(intent.itemId)
            is AiLoggerIntent.OpenAddItem -> openAddItem(intent.isHiddenFat)
            AiLoggerIntent.DismissAddItem -> _state.update {
                it.copy(
                    addingItemMode = null,
                    ingredientSearchQuery = "",
                    isManualAddFormVisible = false,
                )
            }
            is AiLoggerIntent.UpdateIngredientSearchQuery -> updateIngredientSearchQuery(intent.query)
            is AiLoggerIntent.AddIngredientFromSearch -> addIngredientFromSearch(intent.result, intent.grams)
            AiLoggerIntent.ShowManualAddForm -> _state.update { it.copy(isManualAddFormVisible = true) }
            AiLoggerIntent.HideManualAddForm -> _state.update { it.copy(isManualAddFormVisible = false) }
            is AiLoggerIntent.ConfirmAddItem -> confirmAddItem(intent)

            is AiLoggerIntent.UpdateRefinementInput -> _state.update {
                it.copy(refinementInput = intent.text, previewError = null)
            }
            is AiLoggerIntent.AppendDictatedRefinement -> appendDictatedRefinement(intent.transcript)
            AiLoggerIntent.SubmitRefinement -> submitRefinement()
            AiLoggerIntent.ReanalyzeWithComplex -> reanalyzeWithComplex()
            AiLoggerIntent.ToggleSaveAsTemplate -> _state.update {
                it.copy(saveAsTemplate = !it.saveAsTemplate)
            }
            AiLoggerIntent.SaveMeal -> saveMeal()
            AiLoggerIntent.RequestLeavePreview -> {
                if (_state.value.draft != null) {
                    _state.update { it.copy(showDiscardPreviewDialog = true) }
                } else {
                    _effects.trySend(AiLoggerEffect.PopPreview)
                }
            }
            AiLoggerIntent.DismissLeavePreview -> _state.update {
                it.copy(showDiscardPreviewDialog = false)
            }
            AiLoggerIntent.ConfirmLeavePreview -> {
                _state.update { it.copy(showDiscardPreviewDialog = false) }
                _effects.trySend(AiLoggerEffect.PopPreview)
            }
        }
    }

    fun emitMessage(message: AiLoggerMessage) {
        _effects.trySend(AiLoggerEffect.ShowMessage(message))
    }

    private fun startSession(intent: AiLoggerIntent.StartSession) {
        cleanupUnsavedPhotos()
        localSearchCorpus = null
        geminiKeyRepository.refreshKeyStatus()
        val hasKey = !geminiKeyRepository.getApiKey().isNullOrBlank()
        _state.value = AiLoggerState(
            targetDate = intent.date,
            selectedSlot = intent.slot,
            languageTag = intent.languageTag,
            hasApiKey = hasKey,
        )
    }

    private fun attachPhoto(relativePath: String) {
        val cleaned = relativePath.trim()
        if (cleaned.isEmpty()) return
        val previous = _state.value.attachedPhotoPath
        unsavedPhotoPaths.add(cleaned)
        _state.update {
            it.copy(attachedPhotoPath = cleaned, inputError = null)
        }
        if (previous != null && previous != cleaned && unsavedPhotoPaths.remove(previous)) {
            deletePhotoAsync(previous)
        }
    }

    private fun removePhoto() {
        val previous = _state.value.attachedPhotoPath
        _state.update { it.copy(attachedPhotoPath = null) }
        if (previous != null && unsavedPhotoPaths.remove(previous)) {
            deletePhotoAsync(previous)
        }
    }

    private fun discardSession() {
        cleanupUnsavedPhotos()
        _state.update { current ->
            AiLoggerState(
                targetDate = current.targetDate,
                selectedSlot = current.selectedSlot,
                languageTag = current.languageTag,
                hasApiKey = current.hasApiKey,
            )
        }
    }

    private fun appendDictatedPrompt(transcript: String) {
        val cleaned = transcript.trim()
        if (cleaned.isEmpty()) return
        _state.update { current ->
            val updated = if (current.promptText.isBlank()) {
                cleaned
            } else {
                "${current.promptText.trim()} $cleaned"
            }
            current.copy(promptText = updated, inputError = null)
        }
    }

    private fun appendDictatedRefinement(transcript: String) {
        val cleaned = transcript.trim()
        if (cleaned.isEmpty()) return
        _state.update { current ->
            val updated = if (current.refinementInput.isBlank()) {
                cleaned
            } else {
                "${current.refinementInput.trim()} $cleaned"
            }
            current.copy(refinementInput = updated, previewError = null)
        }
    }

    private fun analyze(
        overrideTier: AiModelTier?,
        navigateToPreview: Boolean,
    ) {
        val current = _state.value
        if (current.isAnalyzing || current.isReanalyzingWithComplex) return

        _state.update {
            it.copy(
                isAnalyzing = navigateToPreview,
                isReanalyzingWithComplex = !navigateToPreview,
                inputError = null,
                previewError = null,
            )
        }

        viewModelScope.launch {
            val result = analyzeMealUseCase(
                promptText = current.promptText,
                photoRelativePath = current.attachedPhotoPath,
                languageTag = current.languageTag,
                overrideTier = overrideTier,
            )
            when (result) {
                is OperationResult.Success -> {
                    val newDraft = AiDraftCalculator.fromAnalysisResult(result.data, idGenerator)
                    _state.update {
                        it.copy(
                            isAnalyzing = false,
                            isReanalyzingWithComplex = false,
                            inputError = null,
                            previewError = null,
                            draft = newDraft,
                            expandedItemId = null,
                            addingItemMode = null,
                        )
                    }
                    if (navigateToPreview) {
                        _effects.trySend(AiLoggerEffect.NavigateToPreview)
                    }
                }
                is OperationResult.Error -> {
                    _state.update {
                        it.copy(
                            isAnalyzing = false,
                            isReanalyzingWithComplex = false,
                            inputError = if (navigateToPreview) result.error else it.inputError,
                            previewError = if (!navigateToPreview) result.error else it.previewError,
                            hasApiKey = if (result.error == AiLoggerError.MissingApiKey) false else it.hasApiKey,
                        )
                    }
                }
            }
        }
    }

    private fun reanalyzeWithComplex() {
        if (_state.value.draft == null) return
        analyze(overrideTier = AiModelTier.COMPLEX, navigateToPreview = false)
    }

    private fun submitRefinement() {
        val current = _state.value
        val draft = current.draft ?: return
        val instruction = current.refinementInput.trim()
        if (instruction.isEmpty() || current.isRefining || current.isReanalyzingWithComplex) return

        _state.update { it.copy(isRefining = true, previewError = null) }
        viewModelScope.launch {
            val result = refineMealUseCase(
                currentDraft = draft,
                refinementInstruction = instruction,
                photoRelativePath = current.attachedPhotoPath,
                languageTag = current.languageTag,
            )
            when (result) {
                is OperationResult.Success -> {
                    val refinedDraft = AiDraftCalculator.fromAnalysisResult(result.data, idGenerator)
                    _state.update {
                        it.copy(
                            isRefining = false,
                            previewError = null,
                            draft = refinedDraft,
                            refinementInput = "",
                            expandedItemId = null,
                        )
                    }
                }
                is OperationResult.Error -> {
                    _state.update {
                        it.copy(
                            isRefining = false,
                            previewError = result.error,
                        )
                    }
                }
            }
        }
    }

    private fun updateItemGrams(itemId: String, rawGrams: String) {
        val parsed = rawGrams.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() } ?: return
        updateItem(itemId) { item -> AiDraftCalculator.scaleItemGrams(item, parsed) }
    }

    private fun updateItem(itemId: String, transform: (AiEditableItem) -> AiEditableItem) {
        _state.update { current ->
            val draft = current.draft ?: return@update current
            val updated = draft.copy(
                items = draft.items.map { if (it.id == itemId) transform(it) else it },
                hiddenFats = draft.hiddenFats.map { if (it.id == itemId) transform(it) else it },
            )
            current.copy(draft = updated)
        }
    }

    private fun deleteItem(itemId: String) {
        _state.update { current ->
            val draft = current.draft ?: return@update current
            current.copy(
                draft = draft.copy(
                    items = draft.items.filterNot { it.id == itemId },
                    hiddenFats = draft.hiddenFats.filterNot { it.id == itemId },
                ),
                expandedItemId = if (current.expandedItemId == itemId) null else current.expandedItemId,
            )
        }
    }

    private fun openAddItem(isHiddenFat: Boolean) {
        val mode = if (isHiddenFat) AddItemMode.HIDDEN_FAT else AddItemMode.INGREDIENT
        _state.update {
            it.copy(
                addingItemMode = mode,
                ingredientSearchQuery = "",
                isManualAddFormVisible = false,
            )
        }
        val searchUseCase = searchLocalFoodsUseCase ?: return
        viewModelScope.launch {
            val corpus = localSearchCorpus ?: searchUseCase.loadSnapshot().also {
                localSearchCorpus = it
            }
            val currentState = _state.value
            val output = searchUseCase.filterAndRank(
                corpus = corpus,
                query = currentState.ingredientSearchQuery,
                filter = SearchFilter.ALL,
                languageTag = currentState.languageTag,
            )
            _state.update { it.copy(ingredientSearchResults = output.localResults) }
        }
    }

    private fun updateIngredientSearchQuery(query: String) {
        _state.update { it.copy(ingredientSearchQuery = query) }
        val searchUseCase = searchLocalFoodsUseCase ?: return
        val corpus = localSearchCorpus
        if (corpus != null) {
            val output = searchUseCase.filterAndRank(
                corpus = corpus,
                query = query,
                filter = SearchFilter.ALL,
                languageTag = _state.value.languageTag,
            )
            _state.update { it.copy(ingredientSearchResults = output.localResults) }
        } else {
            viewModelScope.launch {
                val loaded = searchUseCase.loadSnapshot().also { localSearchCorpus = it }
                val latest = _state.value
                val output = searchUseCase.filterAndRank(
                    corpus = loaded,
                    query = latest.ingredientSearchQuery,
                    filter = SearchFilter.ALL,
                    languageTag = latest.languageTag,
                )
                _state.update { it.copy(ingredientSearchResults = output.localResults) }
            }
        }
    }

    private fun addIngredientFromSearch(result: FoodSearchResult, grams: Double) {
        val safeGrams = if (grams.isFinite() && grams > 0.0) grams else 100.0
        val macros = result.macrosForGrams(safeGrams)
        val isHiddenFat = _state.value.addingItemMode == AddItemMode.HIDDEN_FAT
        val newItem = AiDraftCalculator.createEmptyManualItem(
            id = idGenerator(),
            name = result.title.trim(),
            grams = macros.grams,
            caloriesKcal = macros.caloriesKcal,
            proteinG = macros.proteinG,
            carbsG = macros.carbsG,
            fatG = macros.fatG,
            isHiddenFat = isHiddenFat,
        )
        _state.update { current ->
            val draft = current.draft ?: return@update current
            val updatedDraft = if (isHiddenFat) {
                draft.copy(hiddenFats = draft.hiddenFats + newItem)
            } else {
                draft.copy(items = draft.items + newItem)
            }
            current.copy(
                draft = updatedDraft,
                addingItemMode = null,
                ingredientSearchQuery = "",
                isManualAddFormVisible = false,
            )
        }
    }

    private fun confirmAddItem(intent: AiLoggerIntent.ConfirmAddItem) {
        val trimmedName = intent.name.trim()
        if (trimmedName.isEmpty() || !intent.grams.isFinite() || intent.grams < 0.0) {
            _effects.trySend(AiLoggerEffect.ShowMessage(AiLoggerMessage.INVALID_ITEM_INPUT))
            return
        }
        val newItem = AiDraftCalculator.createEmptyManualItem(
            id = idGenerator(),
            name = trimmedName,
            grams = intent.grams,
            caloriesKcal = intent.calories,
            proteinG = intent.protein,
            carbsG = intent.carbs,
            fatG = intent.fat,
            isHiddenFat = intent.isHiddenFat,
        )
        _state.update { current ->
            val draft = current.draft ?: return@update current
            val updatedDraft = if (intent.isHiddenFat) {
                draft.copy(hiddenFats = draft.hiddenFats + newItem)
            } else {
                draft.copy(items = draft.items + newItem)
            }
            current.copy(
                draft = updatedDraft,
                addingItemMode = null,
                ingredientSearchQuery = "",
                isManualAddFormVisible = false,
            )
        }
    }

    private fun saveMeal() {
        val current = _state.value
        val draft = current.draft ?: return
        val targetDate = current.targetDate ?: return
        if (!current.canSave) return

        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = saveAiMealUseCase(
                draft = draft,
                slot = current.selectedSlot,
                date = targetDate,
                photoRelativePath = current.attachedPhotoPath,
                saveAsTemplate = current.saveAsTemplate,
            )
            when (result) {
                is OperationResult.Success -> {
                    val savedPhoto = current.attachedPhotoPath
                    if (savedPhoto != null) {
                        unsavedPhotoPaths.remove(savedPhoto)
                    }
                    cleanupUnsavedPhotos()
                    val savedMeal = result.data.meal
                    _state.update {
                        AiLoggerState(
                            targetDate = current.targetDate,
                            selectedSlot = current.selectedSlot,
                            languageTag = current.languageTag,
                            hasApiKey = current.hasApiKey,
                        )
                    }
                    _effects.trySend(
                        AiLoggerEffect.ShowMessage(
                            message = if (result.data.savedTemplate) {
                                AiLoggerMessage.MEAL_SAVED_WITH_TEMPLATE
                            } else {
                                AiLoggerMessage.MEAL_SAVED
                            },
                            mealName = savedMeal.name,
                            caloriesKcal = savedMeal.totalCaloriesKcal.roundToInt(),
                        ),
                    )
                    _effects.trySend(AiLoggerEffect.PopToDashboard)
                }
                is OperationResult.Error -> {
                    _state.update { it.copy(isSaving = false) }
                    _effects.trySend(AiLoggerEffect.ShowMessage(AiLoggerMessage.SAVE_FAILED))
                }
            }
        }
    }

    private fun cleanupUnsavedPhotos() {
        val toDelete = unsavedPhotoPaths.toList()
        unsavedPhotoPaths.clear()
        toDelete.forEach { deletePhotoAsync(it) }
    }

    private fun deletePhotoAsync(path: String) {
        viewModelScope.launch {
            mealPhotoStorage.deleteIfExists(path)
        }
    }

    override fun onCleared() {
        cleanupUnsavedPhotos()
        super.onCleared()
    }
}
