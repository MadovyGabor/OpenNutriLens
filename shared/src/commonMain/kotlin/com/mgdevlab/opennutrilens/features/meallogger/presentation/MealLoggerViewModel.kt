package com.mgdevlab.opennutrilens.features.meallogger.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.LocalSearchCorpus
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogManualMealUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogSearchResultUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualIngredientInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualMealInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.PortionOption
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchLocalFoodsUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchTextNormalizer
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVI ViewModel driving the dedicated Meal Logger bottom sheets (Search, Manual, Templates,
 * and Milestone 6/7 placeholders).
 */
class MealLoggerViewModel(
    private val searchLocalFoodsUseCase: SearchLocalFoodsUseCase,
    private val logManualMealUseCase: LogManualMealUseCase,
    private val logSearchResultUseCase: LogSearchResultUseCase,
    private val logTemplateUseCase: LogTemplateUseCase,
    private val templateRepository: TemplateRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(MealLoggerState())
    val state: StateFlow<MealLoggerState> = _state.asStateFlow()

    private val _effects = Channel<MealLoggerEffect>(Channel.BUFFERED)
    val effects: Flow<MealLoggerEffect> = _effects.receiveAsFlow()

    private var cachedCorpus: LocalSearchCorpus = LocalSearchCorpus()
    private var allTemplates: List<SavedTemplate> = emptyList()
    private var nextIngredientRowId: Int = 1
    private var clearBannerJob: Job? = null

    init {
        observeTemplates()
    }

    fun onIntent(intent: MealLoggerIntent) {
        when (intent) {
            is MealLoggerIntent.Open -> openSheet(intent)
            MealLoggerIntent.Dismiss -> dismissSheet()
            is MealLoggerIntent.SelectSlot -> _state.update { it.copy(selectedSlot = intent.slot) }
            is MealLoggerIntent.UpdateLanguageTag -> updateLanguageTag(intent.languageTag)

            // Search
            is MealLoggerIntent.UpdateSearchQuery -> updateSearchQuery(intent.query)
            is MealLoggerIntent.SelectSearchFilter -> selectSearchFilter(intent.filter)
            is MealLoggerIntent.ToggleSearchResultExpanded -> toggleSearchResultExpanded(intent.result)
            is MealLoggerIntent.SelectPortionOption -> selectPortionOption(intent.option)
            is MealLoggerIntent.UpdatePortionGrams -> updatePortionGrams(intent.input)
            MealLoggerIntent.AddExpandedSearchResult -> addExpandedSearchResult()
            MealLoggerIntent.ClearSearchAddedBanner -> clearSearchAddedBanner()
            MealLoggerIntent.SwitchToManualFromSearch -> switchToManual(
                initialName = _state.value.search.query.trim(),
                saveAsTemplate = false,
            )

            // Manual
            is MealLoggerIntent.UpdateManualName -> _state.update {
                it.copy(manual = it.manual.copy(name = intent.name, validationError = null))
            }
            is MealLoggerIntent.UpdateManualGrams -> _state.update {
                it.copy(manual = it.manual.copy(gramsInput = sanitizeDecimalInput(intent.input), validationError = null))
            }
            is MealLoggerIntent.UpdateManualProtein -> updateManualMacro {
                copy(proteinInput = sanitizeDecimalInput(intent.input))
            }
            is MealLoggerIntent.UpdateManualCarbs -> updateManualMacro {
                copy(carbsInput = sanitizeDecimalInput(intent.input))
            }
            is MealLoggerIntent.UpdateManualFat -> updateManualMacro {
                copy(fatInput = sanitizeDecimalInput(intent.input))
            }
            is MealLoggerIntent.UpdateManualCalories -> updateManualCalories(intent.input)
            MealLoggerIntent.ToggleIngredientsExpanded -> toggleIngredientsExpanded()
            MealLoggerIntent.AddIngredientRow -> addIngredientRow()
            is MealLoggerIntent.RemoveIngredientRow -> removeIngredientRow(intent.id)
            is MealLoggerIntent.UpdateIngredientName -> updateIngredientRow(intent.id) {
                copy(name = intent.name)
            }
            is MealLoggerIntent.UpdateIngredientGrams -> updateIngredientRow(intent.id) {
                copy(gramsInput = sanitizeDecimalInput(intent.input))
            }
            is MealLoggerIntent.UpdateIngredientProtein -> updateIngredientMacro(intent.id) {
                copy(proteinInput = sanitizeDecimalInput(intent.input))
            }
            is MealLoggerIntent.UpdateIngredientCarbs -> updateIngredientMacro(intent.id) {
                copy(carbsInput = sanitizeDecimalInput(intent.input))
            }
            is MealLoggerIntent.UpdateIngredientFat -> updateIngredientMacro(intent.id) {
                copy(fatInput = sanitizeDecimalInput(intent.input))
            }
            is MealLoggerIntent.UpdateIngredientCalories -> updateIngredientCalories(intent.id, intent.input)
            MealLoggerIntent.ToggleSaveAsTemplate -> _state.update {
                it.copy(manual = it.manual.copy(saveAsTemplate = !it.manual.saveAsTemplate))
            }
            MealLoggerIntent.SubmitManualMeal -> submitManualMeal()

            // Templates
            is MealLoggerIntent.UpdateTemplateQuery -> updateTemplateQuery(intent.query)
            is MealLoggerIntent.LogTemplate -> logTemplate(intent.template)
            is MealLoggerIntent.RequestDeleteTemplate -> _state.update {
                it.copy(templates = it.templates.copy(pendingDeleteTemplate = intent.template))
            }
            MealLoggerIntent.CancelDeleteTemplate -> _state.update {
                it.copy(templates = it.templates.copy(pendingDeleteTemplate = null))
            }
            MealLoggerIntent.ConfirmDeleteTemplate -> confirmDeleteTemplate()
            MealLoggerIntent.SwitchToManualWithTemplateEnabled -> switchToManual(
                initialName = "",
                saveAsTemplate = true,
            )
        }
    }

    private fun observeTemplates() {
        viewModelScope.launch {
            templateRepository.observeTemplates()
                .catch { /* preserve previous list on transient read error */ }
                .collect { templates ->
                    allTemplates = templates
                    _state.update { current ->
                        current.copy(
                            templates = current.templates.copy(
                                templates = filterTemplates(templates, current.templates.query),
                            ),
                        )
                    }
                }
        }
    }

    private fun openSheet(intent: MealLoggerIntent.Open) {
        clearBannerJob?.cancel()
        val sheet = when (intent.mode) {
            LoggerEntryMode.SEARCH -> ActiveLoggerSheet.SEARCH
            LoggerEntryMode.MANUAL -> ActiveLoggerSheet.MANUAL
            LoggerEntryMode.TEMPLATES -> ActiveLoggerSheet.TEMPLATES
            LoggerEntryMode.AI_PHOTO_VOICE -> ActiveLoggerSheet.COMING_SOON_AI
            LoggerEntryMode.BARCODE -> ActiveLoggerSheet.COMING_SOON_BARCODE
        }

        _state.update { current ->
            current.copy(
                activeSheet = sheet,
                targetDate = intent.date,
                selectedSlot = intent.slot,
                languageTag = intent.languageTag,
                search = if (sheet == ActiveLoggerSheet.SEARCH) {
                    SearchSheetState(isLoading = true)
                } else {
                    current.search
                },
                manual = if (sheet == ActiveLoggerSheet.MANUAL) {
                    ManualSheetState()
                } else {
                    current.manual
                },
                templates = if (sheet == ActiveLoggerSheet.TEMPLATES) {
                    TemplatesSheetState(templates = allTemplates)
                } else {
                    current.templates
                },
            )
        }

        if (sheet == ActiveLoggerSheet.SEARCH) {
            loadSearchCorpus()
        }
    }

    private fun dismissSheet() {
        clearBannerJob?.cancel()
        _state.update {
            it.copy(
                activeSheet = null,
                search = SearchSheetState(),
                manual = ManualSheetState(),
                templates = TemplatesSheetState(templates = allTemplates),
            )
        }
    }

    private fun updateLanguageTag(languageTag: String) {
        if (_state.value.languageTag == languageTag) return
        _state.update { current ->
            val updated = current.copy(languageTag = languageTag)
            if (updated.activeSheet == ActiveLoggerSheet.SEARCH) {
                val output = searchLocalFoodsUseCase.filterAndRank(
                    corpus = cachedCorpus,
                    query = updated.search.query,
                    filter = updated.search.activeFilter,
                    languageTag = languageTag,
                )
                updated.copy(
                    search = updated.search.copy(
                        isShowingRecentEmptyState = output.isShowingRecentEmptyState,
                        localResults = output.localResults,
                    ),
                )
            } else {
                updated
            }
        }
    }

    private fun loadSearchCorpus() {
        viewModelScope.launch {
            val corpus = searchLocalFoodsUseCase.loadSnapshot()
            cachedCorpus = corpus
            _state.update { current ->
                val output = searchLocalFoodsUseCase.filterAndRank(
                    corpus = corpus,
                    query = current.search.query,
                    filter = current.search.activeFilter,
                    languageTag = current.languageTag,
                )
                current.copy(
                    search = current.search.copy(
                        isLoading = false,
                        isShowingRecentEmptyState = output.isShowingRecentEmptyState,
                        localResults = output.localResults,
                    ),
                )
            }
        }
    }

    private fun updateSearchQuery(query: String) {
        _state.update { current ->
            val output = searchLocalFoodsUseCase.filterAndRank(
                corpus = cachedCorpus,
                query = query,
                filter = current.search.activeFilter,
                languageTag = current.languageTag,
            )
            current.copy(
                search = current.search.copy(
                    query = query,
                    isShowingRecentEmptyState = output.isShowingRecentEmptyState,
                    localResults = output.localResults,
                    expandedPortion = null,
                ),
            )
        }
    }

    private fun selectSearchFilter(filter: SearchFilter) {
        _state.update { current ->
            val output = searchLocalFoodsUseCase.filterAndRank(
                corpus = cachedCorpus,
                query = current.search.query,
                filter = filter,
                languageTag = current.languageTag,
            )
            current.copy(
                search = current.search.copy(
                    activeFilter = filter,
                    isShowingRecentEmptyState = output.isShowingRecentEmptyState,
                    localResults = output.localResults,
                    expandedPortion = null,
                ),
            )
        }
    }

    private fun toggleSearchResultExpanded(result: FoodSearchResult) {
        _state.update { current ->
            val existing = current.search.expandedPortion
            val nextExpanded = if (existing?.resultId == result.id) {
                null
            } else {
                val defaultOption = result.portionOptions.firstOrNull { it.isDefault }
                    ?: result.portionOptions.firstOrNull()
                val initialGrams = defaultOption?.grams ?: result.defaultGrams
                ExpandedPortionDraft(
                    resultId = result.id,
                    selectedOptionId = defaultOption?.id,
                    gramsInput = formatNumberInput(initialGrams),
                )
            }
            current.copy(search = current.search.copy(expandedPortion = nextExpanded))
        }
    }

    private fun selectPortionOption(option: PortionOption) {
        _state.update { current ->
            val draft = current.search.expandedPortion ?: return@update current
            current.copy(
                search = current.search.copy(
                    expandedPortion = draft.copy(
                        selectedOptionId = option.id,
                        gramsInput = formatNumberInput(option.grams),
                        isInvalidGrams = false,
                    ),
                ),
            )
        }
    }

    private fun updatePortionGrams(input: String) {
        val sanitized = sanitizeDecimalInput(input)
        _state.update { current ->
            val draft = current.search.expandedPortion ?: return@update current
            current.copy(
                search = current.search.copy(
                    expandedPortion = draft.copy(
                        selectedOptionId = null,
                        gramsInput = sanitized,
                        isInvalidGrams = false,
                    ),
                ),
            )
        }
    }

    private fun addExpandedSearchResult() {
        val snapshot = _state.value
        val draft = snapshot.search.expandedPortion ?: return
        if (snapshot.search.isAddingItem) return
        val targetDate = snapshot.targetDate ?: return
        val result = snapshot.search.localResults.firstOrNull { it.id == draft.resultId } ?: return

        val grams = parseDecimal(draft.gramsInput)
        if (grams == null || grams < 0.0 || (grams == 0.0 && result.directTotalCaloriesKcal == null)) {
            _state.update {
                it.copy(
                    search = it.search.copy(
                        expandedPortion = draft.copy(isInvalidGrams = true),
                    ),
                )
            }
            return
        }

        _state.update { it.copy(search = it.search.copy(isAddingItem = true)) }
        viewModelScope.launch {
            when (
                logSearchResultUseCase(
                    result = result,
                    grams = grams,
                    localDate = targetDate,
                    mealSlot = snapshot.selectedSlot,
                )
            ) {
                is OperationResult.Success -> {
                    _state.update { current ->
                        current.copy(
                            search = current.search.copy(
                                isAddingItem = false,
                                expandedPortion = null,
                                lastAddedName = result.title,
                                sessionAddedCount = current.search.sessionAddedCount + 1,
                            ),
                        )
                    }
                    scheduleSearchBannerClear()
                    refreshSearchCorpusSilently()
                }
                is OperationResult.Error -> {
                    _state.update { it.copy(search = it.search.copy(isAddingItem = false)) }
                    _effects.trySend(MealLoggerEffect.ShowMessage(MealLoggerMessage.SAVE_FAILED))
                }
            }
        }
    }

    private fun scheduleSearchBannerClear() {
        clearBannerJob?.cancel()
        clearBannerJob = viewModelScope.launch {
            delay(SEARCH_BANNER_AUTO_DISMISS_MS)
            _state.update { it.copy(search = it.search.copy(lastAddedName = null)) }
        }
    }

    private fun clearSearchAddedBanner() {
        clearBannerJob?.cancel()
        _state.update { it.copy(search = it.search.copy(lastAddedName = null)) }
    }

    private fun refreshSearchCorpusSilently() {
        viewModelScope.launch {
            val corpus = searchLocalFoodsUseCase.loadSnapshot()
            cachedCorpus = corpus
            _state.update { current ->
                if (current.activeSheet != ActiveLoggerSheet.SEARCH) return@update current
                val output = searchLocalFoodsUseCase.filterAndRank(
                    corpus = corpus,
                    query = current.search.query,
                    filter = current.search.activeFilter,
                    languageTag = current.languageTag,
                )
                current.copy(
                    search = current.search.copy(
                        isShowingRecentEmptyState = output.isShowingRecentEmptyState,
                        localResults = output.localResults,
                    ),
                )
            }
        }
    }

    private fun switchToManual(initialName: String, saveAsTemplate: Boolean) {
        clearBannerJob?.cancel()
        _state.update { current ->
            current.copy(
                activeSheet = ActiveLoggerSheet.MANUAL,
                manual = ManualSheetState(
                    name = initialName,
                    saveAsTemplate = saveAsTemplate,
                ),
            )
        }
    }

    private fun updateManualMacro(transform: ManualSheetState.() -> ManualSheetState) {
        _state.update { current ->
            val updated = current.manual.transform().copy(validationError = null)
            val withAutoKcal = if (!updated.isCaloriesManuallyEdited) {
                val p = parseDecimal(updated.proteinInput) ?: 0.0
                val c = parseDecimal(updated.carbsInput) ?: 0.0
                val f = parseDecimal(updated.fatInput) ?: 0.0
                val hasAnyMacro = updated.proteinInput.isNotBlank() ||
                    updated.carbsInput.isNotBlank() ||
                    updated.fatInput.isNotBlank()
                updated.copy(
                    caloriesInput = if (hasAnyMacro) {
                        formatNumberInput(MacroCalculator.autoCaloriesKcal(p, c, f))
                    } else {
                        ""
                    },
                )
            } else {
                updated
            }
            current.copy(manual = withAutoKcal)
        }
    }

    private fun updateManualCalories(input: String) {
        val sanitized = sanitizeDecimalInput(input)
        _state.update { current ->
            val manual = current.manual
            if (sanitized.isBlank()) {
                val p = parseDecimal(manual.proteinInput) ?: 0.0
                val c = parseDecimal(manual.carbsInput) ?: 0.0
                val f = parseDecimal(manual.fatInput) ?: 0.0
                val hasAnyMacro = manual.proteinInput.isNotBlank() ||
                    manual.carbsInput.isNotBlank() ||
                    manual.fatInput.isNotBlank()
                current.copy(
                    manual = manual.copy(
                        caloriesInput = if (hasAnyMacro) {
                            formatNumberInput(MacroCalculator.autoCaloriesKcal(p, c, f))
                        } else {
                            ""
                        },
                        isCaloriesManuallyEdited = false,
                        validationError = null,
                    ),
                )
            } else {
                current.copy(
                    manual = manual.copy(
                        caloriesInput = sanitized,
                        isCaloriesManuallyEdited = true,
                        validationError = null,
                    ),
                )
            }
        }
    }

    private fun toggleIngredientsExpanded() {
        _state.update { current ->
            val manual = current.manual
            val nextExpanded = !manual.isIngredientsExpanded
            val nextIngredients = if (nextExpanded && manual.ingredients.isEmpty()) {
                listOf(IngredientDraftRow(id = nextIngredientRowId++.toString()))
            } else {
                manual.ingredients
            }
            current.copy(
                manual = manual.copy(
                    isIngredientsExpanded = nextExpanded,
                    ingredients = nextIngredients,
                    validationError = null,
                ),
            )
        }
    }

    private fun addIngredientRow() {
        _state.update { current ->
            val nextRow = IngredientDraftRow(id = nextIngredientRowId++.toString())
            current.copy(
                manual = current.manual.copy(
                    isIngredientsExpanded = true,
                    ingredients = current.manual.ingredients + nextRow,
                    validationError = null,
                ),
            )
        }
    }

    private fun removeIngredientRow(id: String) {
        _state.update { current ->
            val remaining = current.manual.ingredients.filterNot { it.id == id }
            current.copy(
                manual = current.manual.copy(
                    ingredients = remaining,
                    isIngredientsExpanded = remaining.isNotEmpty(),
                    validationError = null,
                ),
            )
        }
    }

    private fun updateIngredientRow(
        id: String,
        transform: IngredientDraftRow.() -> IngredientDraftRow,
    ) {
        _state.update { current ->
            val updatedRows = current.manual.ingredients.map { row ->
                if (row.id == id) row.transform() else row
            }
            current.copy(
                manual = current.manual.copy(
                    ingredients = updatedRows,
                    validationError = null,
                ),
            )
        }
    }

    private fun updateIngredientMacro(
        id: String,
        transform: IngredientDraftRow.() -> IngredientDraftRow,
    ) {
        updateIngredientRow(id) {
            val updated = transform()
            if (!updated.isCaloriesManuallyEdited) {
                val p = parseDecimal(updated.proteinInput) ?: 0.0
                val c = parseDecimal(updated.carbsInput) ?: 0.0
                val f = parseDecimal(updated.fatInput) ?: 0.0
                val hasAnyMacro = updated.proteinInput.isNotBlank() ||
                    updated.carbsInput.isNotBlank() ||
                    updated.fatInput.isNotBlank()
                updated.copy(
                    caloriesInput = if (hasAnyMacro) {
                        formatNumberInput(MacroCalculator.autoCaloriesKcal(p, c, f))
                    } else {
                        ""
                    },
                )
            } else {
                updated
            }
        }
    }

    private fun updateIngredientCalories(id: String, input: String) {
        val sanitized = sanitizeDecimalInput(input)
        updateIngredientRow(id) {
            if (sanitized.isBlank()) {
                val p = parseDecimal(proteinInput) ?: 0.0
                val c = parseDecimal(carbsInput) ?: 0.0
                val f = parseDecimal(fatInput) ?: 0.0
                val hasAnyMacro = proteinInput.isNotBlank() || carbsInput.isNotBlank() || fatInput.isNotBlank()
                copy(
                    caloriesInput = if (hasAnyMacro) {
                        formatNumberInput(MacroCalculator.autoCaloriesKcal(p, c, f))
                    } else {
                        ""
                    },
                    isCaloriesManuallyEdited = false,
                )
            } else {
                copy(
                    caloriesInput = sanitized,
                    isCaloriesManuallyEdited = true,
                )
            }
        }
    }

    private fun submitManualMeal() {
        val snapshot = _state.value
        val manual = snapshot.manual
        if (manual.isSaving) return
        val targetDate = snapshot.targetDate ?: return

        val trimmedName = manual.name.trim()
        if (trimmedName.isEmpty()) {
            _state.update { it.copy(manual = manual.copy(validationError = ManualValidationError.NAME_REQUIRED)) }
            return
        }

        val useCompositeIngredients = manual.isIngredientsExpanded && manual.ingredients.isNotEmpty()
        val input: ManualMealInput = if (useCompositeIngredients) {
            val parsedIngredients = manual.ingredients.map { row ->
                val rowName = row.name.trim()
                val grams = parseDecimal(row.gramsInput) ?: 0.0
                val protein = parseDecimal(row.proteinInput) ?: 0.0
                val carbs = parseDecimal(row.carbsInput) ?: 0.0
                val fat = parseDecimal(row.fatInput) ?: 0.0
                val calories = parseDecimal(row.caloriesInput) ?: MacroCalculator.autoCaloriesKcal(protein, carbs, fat)
                if (rowName.isEmpty() || grams < 0.0 || protein < 0.0 || carbs < 0.0 || fat < 0.0 || calories < 0.0) {
                    _state.update {
                        it.copy(manual = manual.copy(validationError = ManualValidationError.INVALID_INGREDIENTS))
                    }
                    return
                }
                ManualIngredientInput(
                    name = rowName,
                    grams = grams,
                    caloriesKcal = calories,
                    proteinG = protein,
                    carbsG = carbs,
                    fatG = fat,
                    isMacroOverridden = row.isCaloriesManuallyEdited,
                )
            }
            ManualMealInput(
                localDate = targetDate,
                mealSlot = snapshot.selectedSlot,
                name = trimmedName,
                grams = parsedIngredients.sumOf { it.grams },
                caloriesKcal = parsedIngredients.sumOf { it.caloriesKcal },
                proteinG = parsedIngredients.sumOf { it.proteinG },
                carbsG = parsedIngredients.sumOf { it.carbsG },
                fatG = parsedIngredients.sumOf { it.fatG },
                ingredients = parsedIngredients,
                saveAsTemplate = manual.saveAsTemplate,
            )
        } else {
            val grams = if (manual.gramsInput.isBlank()) 0.0 else parseDecimal(manual.gramsInput)
            if (grams == null || grams < 0.0) {
                _state.update { it.copy(manual = manual.copy(validationError = ManualValidationError.INVALID_GRAMS)) }
                return
            }
            val protein = if (manual.proteinInput.isBlank()) 0.0 else parseDecimal(manual.proteinInput)
            val carbs = if (manual.carbsInput.isBlank()) 0.0 else parseDecimal(manual.carbsInput)
            val fat = if (manual.fatInput.isBlank()) 0.0 else parseDecimal(manual.fatInput)
            val calories = if (manual.caloriesInput.isBlank()) {
                MacroCalculator.autoCaloriesKcal(protein ?: 0.0, carbs ?: 0.0, fat ?: 0.0)
            } else {
                parseDecimal(manual.caloriesInput)
            }
            if (protein == null || protein < 0.0 ||
                carbs == null || carbs < 0.0 ||
                fat == null || fat < 0.0 ||
                calories == null || calories < 0.0
            ) {
                _state.update { it.copy(manual = manual.copy(validationError = ManualValidationError.INVALID_MACROS)) }
                return
            }
            ManualMealInput(
                localDate = targetDate,
                mealSlot = snapshot.selectedSlot,
                name = trimmedName,
                grams = grams,
                caloriesKcal = calories,
                proteinG = protein,
                carbsG = carbs,
                fatG = fat,
                ingredients = emptyList(),
                saveAsTemplate = manual.saveAsTemplate,
            )
        }

        _state.update { it.copy(manual = manual.copy(isSaving = true, validationError = null)) }
        viewModelScope.launch {
            when (val result = logManualMealUseCase(input)) {
                is OperationResult.Success -> {
                    val msg = if (input.saveAsTemplate) {
                        MealLoggerMessage.MEAL_AND_TEMPLATE_SAVED
                    } else {
                        MealLoggerMessage.MEAL_LOGGED
                    }
                    dismissSheet()
                    _effects.trySend(MealLoggerEffect.ShowMessage(msg, mealName = result.data.name))
                }
                is OperationResult.Error -> {
                    _state.update { it.copy(manual = it.manual.copy(isSaving = false)) }
                    _effects.trySend(MealLoggerEffect.ShowMessage(MealLoggerMessage.SAVE_FAILED))
                }
            }
        }
    }

    private fun updateTemplateQuery(query: String) {
        _state.update { current ->
            current.copy(
                templates = current.templates.copy(
                    query = query,
                    templates = filterTemplates(allTemplates, query),
                ),
            )
        }
    }

    private fun logTemplate(template: SavedTemplate) {
        val snapshot = _state.value
        val targetDate = snapshot.targetDate ?: return
        if (snapshot.templates.isLoggingUuid != null) return

        _state.update {
            it.copy(templates = it.templates.copy(isLoggingUuid = template.uuid))
        }
        viewModelScope.launch {
            when (
                logTemplateUseCase(
                    template = template,
                    localDate = targetDate,
                    mealSlot = snapshot.selectedSlot,
                )
            ) {
                is OperationResult.Success -> {
                    dismissSheet()
                    _effects.trySend(
                        MealLoggerEffect.ShowMessage(
                            message = MealLoggerMessage.TEMPLATE_LOGGED,
                            mealName = template.name,
                        ),
                    )
                }
                is OperationResult.Error -> {
                    _state.update {
                        it.copy(templates = it.templates.copy(isLoggingUuid = null))
                    }
                    _effects.trySend(MealLoggerEffect.ShowMessage(MealLoggerMessage.SAVE_FAILED))
                }
            }
        }
    }

    private fun confirmDeleteTemplate() {
        val pending = _state.value.templates.pendingDeleteTemplate ?: return
        _state.update {
            it.copy(templates = it.templates.copy(pendingDeleteTemplate = null))
        }
        viewModelScope.launch {
            when (templateRepository.deleteTemplate(pending.uuid)) {
                is OperationResult.Success -> {
                    _effects.trySend(
                        MealLoggerEffect.ShowMessage(
                            message = MealLoggerMessage.TEMPLATE_DELETED,
                            mealName = pending.name,
                        ),
                    )
                }
                is OperationResult.Error -> {
                    _effects.trySend(MealLoggerEffect.ShowMessage(MealLoggerMessage.DELETE_FAILED))
                }
            }
        }
    }

    private fun filterTemplates(
        source: List<SavedTemplate>,
        query: String,
    ): List<SavedTemplate> {
        val normalizedQuery = SearchTextNormalizer.normalize(query)
        if (normalizedQuery.isEmpty()) return source
        return source.filter { template ->
            val normalizedName = SearchTextNormalizer.normalize(template.name)
            SearchTextNormalizer.matchScore(normalizedQuery, listOf(normalizedName)) > 0
        }
    }

    private fun sanitizeDecimalInput(input: String): String {
        val normalized = input.replace(',', '.')
        val builder = StringBuilder()
        var hasDot = false
        for (ch in normalized) {
            when {
                ch.isDigit() -> builder.append(ch)
                ch == '.' && !hasDot -> {
                    hasDot = true
                    builder.append(ch)
                }
            }
        }
        return builder.toString().take(8)
    }

    private fun parseDecimal(input: String): Double? =
        input.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    private fun formatNumberInput(value: Double): String {
        if (!value.isFinite()) return "0"
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.roundToInt().toString()
        } else {
            rounded.toString()
        }
    }

    companion object {
        private const val SEARCH_BANNER_AUTO_DISMISS_MS = 2500L
    }
}
