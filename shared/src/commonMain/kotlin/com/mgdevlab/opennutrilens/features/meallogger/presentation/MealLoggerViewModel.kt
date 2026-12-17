package com.mgdevlab.opennutrilens.features.meallogger.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateIngredientInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.LocalSearchCorpus
import com.mgdevlab.opennutrilens.features.meallogger.domain.LocalSearchOutput
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogManualMealUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogSearchResultUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualAmountUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualMealInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.MeasurementUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchLocalFoodsUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchTextNormalizer
import com.mgdevlab.opennutrilens.features.meallogger.domain.SizePreset
import com.mgdevlab.opennutrilens.features.meallogger.domain.SizePresetKind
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
 * MVI ViewModel driving the full-screen Meal Logger Navigation 3 routes:
 * `FoodSearchScreen`, `FoodDetailScreen`, `ManualEntryScreen`, `TemplatesScreen`,
 * and `TemplateComposerScreen`.
 */
class MealLoggerViewModel(
    private val searchLocalFoodsUseCase: SearchLocalFoodsUseCase,
    private val logManualMealUseCase: LogManualMealUseCase,
    private val logSearchResultUseCase: LogSearchResultUseCase,
    private val logTemplateUseCase: LogTemplateUseCase,
    private val createTemplateUseCase: CreateTemplateUseCase,
    private val templateRepository: TemplateRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(MealLoggerState())
    val state: StateFlow<MealLoggerState> = _state.asStateFlow()

    private val _effects = Channel<MealLoggerEffect>(Channel.BUFFERED)
    val effects: Flow<MealLoggerEffect> = _effects.receiveAsFlow()

    private var cachedCorpus: LocalSearchCorpus = LocalSearchCorpus()
    private var allTemplates: List<SavedTemplate> = emptyList()
    private var nextComposerIngredientId: Int = 1
    private var clearBannerJob: Job? = null

    init {
        observeTemplates()
    }

    fun onIntent(intent: MealLoggerIntent) {
        when (intent) {
            is MealLoggerIntent.StartSession -> startSession(intent)
            is MealLoggerIntent.SelectSlot -> _state.update { it.copy(selectedSlot = intent.slot) }
            is MealLoggerIntent.UpdateLanguageTag -> updateLanguageTag(intent.languageTag)

            // Search
            is MealLoggerIntent.StartPickerSearch -> startPickerSearch(intent.languageTag)
            is MealLoggerIntent.UpdateSearchQuery -> updateSearchQuery(intent.query)
            is MealLoggerIntent.SelectSearchFilter -> selectSearchFilter(intent.filter)
            is MealLoggerIntent.SelectFoodForDetail -> selectFoodForDetail(intent.result, intent.pickerMode)
            MealLoggerIntent.ClearSearchAddedBanner -> clearSearchAddedBanner()

            // Food Detail
            is MealLoggerIntent.SelectDetailUnit -> selectDetailUnit(intent.unit)
            is MealLoggerIntent.SelectDetailSizePreset -> selectDetailSizePreset(intent.preset)
            is MealLoggerIntent.UpdateDetailAmount -> updateDetailAmount(intent.input)
            is MealLoggerIntent.UpdateDetailPieceQuantity -> updateDetailPieceQuantity(intent.input)
            is MealLoggerIntent.StepDetailPieceQuantity -> stepDetailPieceQuantity(intent.delta)
            is MealLoggerIntent.UpdateDetailGramsPerPiece -> updateDetailGramsPerPiece(intent.input)
            MealLoggerIntent.ConfirmFoodDetail -> confirmFoodDetail()

            // Manual Entry
            is MealLoggerIntent.PrepareManualEntry -> prepareManualEntry(intent)
            is MealLoggerIntent.UpdateManualName -> _state.update {
                it.copy(manual = it.manual.copy(name = intent.name, validationError = null))
            }
            is MealLoggerIntent.UpdateManualAmount -> _state.update {
                it.copy(manual = it.manual.copy(amountInput = sanitizeDecimalInput(intent.input), validationError = null))
            }
            is MealLoggerIntent.SelectManualAmountUnit -> _state.update {
                it.copy(manual = it.manual.copy(amountUnit = intent.unit, validationError = null))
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

            // Template Composer
            is MealLoggerIntent.StartTemplateComposer -> _state.update {
                it.copy(templateComposer = TemplateComposerState(defaultSlot = intent.defaultSlot))
            }
            is MealLoggerIntent.UpdateComposerName -> _state.update {
                it.copy(templateComposer = it.templateComposer.copy(name = intent.name, validationError = null))
            }
            is MealLoggerIntent.SelectComposerSlot -> _state.update {
                it.copy(templateComposer = it.templateComposer.copy(defaultSlot = intent.slot))
            }
            is MealLoggerIntent.RemoveComposerIngredient -> _state.update { current ->
                current.copy(
                    templateComposer = current.templateComposer.copy(
                        ingredients = current.templateComposer.ingredients.filterNot { it.id == intent.id },
                        validationError = null,
                    ),
                )
            }
            MealLoggerIntent.OpenComposerManualIngredient -> _state.update {
                it.copy(
                    templateComposer = it.templateComposer.copy(
                        manualIngredientDraft = ManualIngredientDialogDraft(),
                    ),
                )
            }
            MealLoggerIntent.DismissComposerManualIngredient -> _state.update {
                it.copy(templateComposer = it.templateComposer.copy(manualIngredientDraft = null))
            }
            is MealLoggerIntent.UpdateComposerManualIngredientName -> updateComposerDialog {
                copy(name = intent.name, validationError = null)
            }
            is MealLoggerIntent.UpdateComposerManualIngredientGrams -> updateComposerDialog {
                copy(gramsInput = sanitizeDecimalInput(intent.input), validationError = null)
            }
            is MealLoggerIntent.UpdateComposerManualIngredientProtein -> updateComposerDialogMacro {
                copy(proteinInput = sanitizeDecimalInput(intent.input))
            }
            is MealLoggerIntent.UpdateComposerManualIngredientCarbs -> updateComposerDialogMacro {
                copy(carbsInput = sanitizeDecimalInput(intent.input))
            }
            is MealLoggerIntent.UpdateComposerManualIngredientFat -> updateComposerDialogMacro {
                copy(fatInput = sanitizeDecimalInput(intent.input))
            }
            is MealLoggerIntent.UpdateComposerManualIngredientCalories -> updateComposerDialogCalories(intent.input)
            MealLoggerIntent.ConfirmComposerManualIngredient -> confirmComposerManualIngredient()
            MealLoggerIntent.SubmitTemplateComposer -> submitTemplateComposer()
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

    private fun startSession(intent: MealLoggerIntent.StartSession) {
        clearBannerJob?.cancel()
        _state.update { current ->
            current.copy(
                targetDate = intent.date,
                selectedSlot = intent.slot,
                languageTag = intent.languageTag,
                search = if (intent.mode == LoggerEntryMode.SEARCH) {
                    SearchScreenState(isLoading = true, isPickerMode = false)
                } else {
                    current.search
                },
                manual = if (intent.mode == LoggerEntryMode.MANUAL) {
                    ManualEntryState()
                } else {
                    current.manual
                },
                templates = if (intent.mode == LoggerEntryMode.TEMPLATES) {
                    TemplatesScreenState(templates = allTemplates)
                } else {
                    current.templates
                },
            )
        }
        if (intent.mode == LoggerEntryMode.SEARCH) {
            loadSearchCorpus()
        }
    }

    private fun startPickerSearch(languageTag: String) {
        clearBannerJob?.cancel()
        _state.update { current ->
            current.copy(
                languageTag = languageTag,
                search = SearchScreenState(
                    isLoading = true,
                    isPickerMode = true,
                ),
            )
        }
        loadSearchCorpus()
    }

    private fun updateLanguageTag(languageTag: String) {
        if (_state.value.languageTag == languageTag) return
        _state.update { current ->
            val updated = current.copy(languageTag = languageTag)
            applySearchOutput(updated, updated.search.query, updated.search.activeFilter)
        }
    }

    private fun loadSearchCorpus() {
        viewModelScope.launch {
            val corpus = searchLocalFoodsUseCase.loadSnapshot()
            cachedCorpus = corpus
            _state.update { current ->
                applySearchOutput(
                    current.copy(search = current.search.copy(isLoading = false)),
                    current.search.query,
                    current.search.activeFilter,
                )
            }
        }
    }

    private fun updateSearchQuery(query: String) {
        _state.update { current ->
            applySearchOutput(current, query, current.search.activeFilter)
        }
    }

    private fun selectSearchFilter(filter: SearchFilter) {
        _state.update { current ->
            applySearchOutput(current, current.search.query, filter)
        }
    }

    private fun applySearchOutput(
        state: MealLoggerState,
        query: String,
        requestedFilter: SearchFilter,
    ): MealLoggerState {
        var effectiveFilter = requestedFilter
        var output: LocalSearchOutput = searchLocalFoodsUseCase.filterAndRank(
            corpus = cachedCorpus,
            query = query,
            filter = effectiveFilter,
            languageTag = state.languageTag,
        )
        // Auto-reset hidden filter to ALL when blank query & filter has no items
        if (query.isBlank() && (
                (effectiveFilter == SearchFilter.HISTORY && !output.hasHistory) ||
                    (effectiveFilter == SearchFilter.TEMPLATES && (!output.hasTemplates || state.search.isPickerMode))
                )
        ) {
            effectiveFilter = SearchFilter.ALL
            output = searchLocalFoodsUseCase.filterAndRank(
                corpus = cachedCorpus,
                query = query,
                filter = effectiveFilter,
                languageTag = state.languageTag,
            )
        }
        return state.copy(
            search = state.search.copy(
                query = query,
                activeFilter = effectiveFilter,
                isShowingRecentEmptyState = output.isShowingRecentEmptyState,
                isShowingPopularFallback = output.isShowingPopularFallback,
                hasHistory = output.hasHistory,
                hasTemplates = output.hasTemplates,
                localResults = output.localResults,
            ),
        )
    }

    private fun selectFoodForDetail(result: FoodSearchResult, pickerMode: Boolean) {
        val defaultUnit: MeasurementUnit
        val amountInput: String
        val pieceQtyInput = "1"
        val gramsPerPieceInput: String

        when {
            result.isLiquid -> {
                defaultUnit = MeasurementUnit.MILLILITERS
                val density = result.densityGPerMl.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
                amountInput = formatNumberInput(result.defaultGrams / density)
                gramsPerPieceInput = formatNumberInput(result.typicalPieceGrams ?: 100.0)
            }
            result.typicalPieceGrams != null -> {
                defaultUnit = MeasurementUnit.PIECE
                amountInput = formatNumberInput(result.typicalPieceGrams)
                gramsPerPieceInput = formatNumberInput(result.typicalPieceGrams)
            }
            else -> {
                defaultUnit = MeasurementUnit.GRAMS
                amountInput = formatNumberInput(result.defaultGrams)
                gramsPerPieceInput = "100"
            }
        }

        val matchingPreset = result.sizePresets.firstOrNull { preset ->
            preset.displayUnit == defaultUnit &&
                MacroCalculator.roundOneDecimal(preset.grams) == MacroCalculator.roundOneDecimal(result.defaultGrams)
        } ?: result.sizePresets.firstOrNull { preset ->
            result.typicalPieceGrams != null &&
                preset.kind == SizePresetKind.MEDIUM &&
                MacroCalculator.roundOneDecimal(preset.grams) == MacroCalculator.roundOneDecimal(result.typicalPieceGrams)
        }

        _state.update {
            it.copy(
                detail = FoodDetailState(
                    result = result,
                    selectedUnit = defaultUnit,
                    amountInput = amountInput,
                    pieceQuantityInput = pieceQtyInput,
                    gramsPerPieceInput = gramsPerPieceInput,
                    selectedPresetId = matchingPreset?.id,
                    isInvalidAmount = false,
                    isSaving = false,
                    isPickerMode = pickerMode,
                ),
            )
        }
    }

    private fun selectDetailUnit(unit: MeasurementUnit) {
        _state.update { current ->
            val detail = current.detail
            val result = detail.result ?: return@update current
            if (detail.selectedUnit == unit) return@update current

            val currentGrams = detail.computedGrams() ?: result.defaultGrams.takeIf { it > 0.0 } ?: 100.0
            val density = result.densityGPerMl.takeIf { it.isFinite() && it > 0.0 } ?: 1.0

            val updated = when (unit) {
                MeasurementUnit.GRAMS -> detail.copy(
                    selectedUnit = unit,
                    amountInput = formatNumberInput(currentGrams),
                    selectedPresetId = null,
                    isInvalidAmount = false,
                )
                MeasurementUnit.MILLILITERS -> detail.copy(
                    selectedUnit = unit,
                    amountInput = formatNumberInput(currentGrams / density),
                    selectedPresetId = null,
                    isInvalidAmount = false,
                )
                MeasurementUnit.LITERS -> detail.copy(
                    selectedUnit = unit,
                    amountInput = formatLitersInput(currentGrams / (1000.0 * density)),
                    selectedPresetId = null,
                    isInvalidAmount = false,
                )
                MeasurementUnit.PIECE -> {
                    val perPiece = parseDecimal(detail.gramsPerPieceInput)?.takeIf { it > 0.0 }
                        ?: result.typicalPieceGrams
                        ?: 100.0
                    detail.copy(
                        selectedUnit = unit,
                        pieceQuantityInput = detail.pieceQuantityInput.ifBlank { "1" },
                        gramsPerPieceInput = formatNumberInput(perPiece),
                        selectedPresetId = null,
                        isInvalidAmount = false,
                    )
                }
            }
            current.copy(detail = updated)
        }
    }

    private fun selectDetailSizePreset(preset: SizePreset) {
        _state.update { current ->
            val detail = current.detail
            val result = detail.result ?: return@update current
            val isSmlCountable = preset.kind in setOf(
                SizePresetKind.SMALL,
                SizePresetKind.MEDIUM,
                SizePresetKind.LARGE,
            ) && !result.isLiquid

            val updated = if (isSmlCountable) {
                detail.copy(
                    selectedUnit = MeasurementUnit.PIECE,
                    pieceQuantityInput = detail.pieceQuantityInput.ifBlank { "1" },
                    gramsPerPieceInput = formatNumberInput(preset.grams),
                    selectedPresetId = preset.id,
                    isInvalidAmount = false,
                )
            } else {
                detail.copy(
                    selectedUnit = preset.displayUnit,
                    amountInput = formatNumberInput(preset.displayAmount),
                    selectedPresetId = preset.id,
                    isInvalidAmount = false,
                )
            }
            current.copy(detail = updated)
        }
    }

    private fun updateDetailAmount(input: String) {
        val sanitized = sanitizeDecimalInput(input)
        _state.update { current ->
            current.copy(
                detail = current.detail.copy(
                    amountInput = sanitized,
                    selectedPresetId = null,
                    isInvalidAmount = false,
                ),
            )
        }
    }

    private fun updateDetailPieceQuantity(input: String) {
        val sanitized = sanitizeDecimalInput(input)
        _state.update { current ->
            current.copy(
                detail = current.detail.copy(
                    pieceQuantityInput = sanitized,
                    isInvalidAmount = false,
                ),
            )
        }
    }

    private fun stepDetailPieceQuantity(delta: Int) {
        _state.update { current ->
            val currentQty = parseDecimal(current.detail.pieceQuantityInput)?.roundToInt() ?: 1
            val nextQty = (currentQty + delta).coerceAtLeast(1)
            current.copy(
                detail = current.detail.copy(
                    pieceQuantityInput = nextQty.toString(),
                    isInvalidAmount = false,
                ),
            )
        }
    }

    private fun updateDetailGramsPerPiece(input: String) {
        val sanitized = sanitizeDecimalInput(input)
        _state.update { current ->
            current.copy(
                detail = current.detail.copy(
                    gramsPerPieceInput = sanitized,
                    selectedPresetId = null,
                    isInvalidAmount = false,
                ),
            )
        }
    }

    private fun confirmFoodDetail() {
        val snapshot = _state.value
        val detail = snapshot.detail
        val result = detail.result ?: return
        if (detail.isSaving) return

        val grams = detail.computedGrams()
        val isZeroAllowed = result.directTotalCaloriesKcal != null
        if (grams == null || grams < 0.0 || (grams == 0.0 && !isZeroAllowed)) {
            _state.update { it.copy(detail = detail.copy(isInvalidAmount = true)) }
            return
        }

        if (detail.isPickerMode) {
            val scaled = result.macrosForGrams(grams)
            val newIngredient = TemplateComposerIngredient(
                id = "ing-${nextComposerIngredientId++}",
                name = result.title,
                grams = scaled.grams,
                caloriesKcal = scaled.caloriesKcal,
                proteinG = scaled.proteinG,
                carbsG = scaled.carbsG,
                fatG = scaled.fatG,
                isMacroOverridden = false,
            )
            _state.update { current ->
                current.copy(
                    templateComposer = current.templateComposer.copy(
                        ingredients = current.templateComposer.ingredients + newIngredient,
                        validationError = null,
                    ),
                )
            }
            _effects.trySend(MealLoggerEffect.PopToTemplateComposer)
            return
        }

        val targetDate = snapshot.targetDate ?: return
        _state.update { it.copy(detail = detail.copy(isSaving = true)) }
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
                            detail = current.detail.copy(isSaving = false),
                            search = current.search.copy(
                                lastAddedName = result.title,
                                sessionAddedCount = current.search.sessionAddedCount + 1,
                            ),
                        )
                    }
                    scheduleSearchBannerClear()
                    refreshSearchCorpusSilently()
                    _effects.trySend(MealLoggerEffect.PopBack)
                }
                is OperationResult.Error -> {
                    _state.update { it.copy(detail = it.detail.copy(isSaving = false)) }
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
                applySearchOutput(current, current.search.query, current.search.activeFilter)
            }
        }
    }

    private fun prepareManualEntry(intent: MealLoggerIntent.PrepareManualEntry) {
        _state.update {
            it.copy(
                targetDate = intent.date,
                selectedSlot = intent.slot,
                manual = ManualEntryState(
                    name = intent.initialName,
                    saveAsTemplate = intent.preselectSaveAsTemplate,
                ),
            )
        }
    }

    private fun updateManualMacro(transform: ManualEntryState.() -> ManualEntryState) {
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

        val grams = if (manual.amountInput.isBlank()) 0.0 else parseDecimal(manual.amountInput)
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

        val input = ManualMealInput(
            localDate = targetDate,
            mealSlot = snapshot.selectedSlot,
            name = trimmedName,
            grams = grams,
            amountUnit = manual.amountUnit,
            caloriesKcal = calories,
            proteinG = protein,
            carbsG = carbs,
            fatG = fat,
            saveAsTemplate = manual.saveAsTemplate,
        )

        _state.update { it.copy(manual = manual.copy(isSaving = true, validationError = null)) }
        viewModelScope.launch {
            when (val result = logManualMealUseCase(input)) {
                is OperationResult.Success -> {
                    val msg = if (input.saveAsTemplate) {
                        MealLoggerMessage.MEAL_AND_TEMPLATE_SAVED
                    } else {
                        MealLoggerMessage.MEAL_LOGGED
                    }
                    _state.update { it.copy(manual = ManualEntryState()) }
                    _effects.trySend(MealLoggerEffect.ShowMessage(msg, mealName = result.data.name))
                    _effects.trySend(MealLoggerEffect.PopBack)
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
                    _state.update {
                        it.copy(templates = it.templates.copy(isLoggingUuid = null))
                    }
                    _effects.trySend(
                        MealLoggerEffect.ShowMessage(
                            message = MealLoggerMessage.TEMPLATE_LOGGED,
                            mealName = template.name,
                        ),
                    )
                    _effects.trySend(MealLoggerEffect.PopBack)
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

    private fun updateComposerDialog(
        transform: ManualIngredientDialogDraft.() -> ManualIngredientDialogDraft,
    ) {
        _state.update { current ->
            val draft = current.templateComposer.manualIngredientDraft ?: return@update current
            current.copy(
                templateComposer = current.templateComposer.copy(
                    manualIngredientDraft = draft.transform(),
                ),
            )
        }
    }

    private fun updateComposerDialogMacro(
        transform: ManualIngredientDialogDraft.() -> ManualIngredientDialogDraft,
    ) {
        updateComposerDialog {
            val updated = transform().copy(validationError = null)
            if (!updated.isCaloriesManuallyEdited) {
                val p = parseDecimal(updated.proteinInput) ?: 0.0
                val c = parseDecimal(updated.carbsInput) ?: 0.0
                val f = parseDecimal(updated.fatInput) ?: 0.0
                val hasAny = updated.proteinInput.isNotBlank() ||
                    updated.carbsInput.isNotBlank() ||
                    updated.fatInput.isNotBlank()
                updated.copy(
                    caloriesInput = if (hasAny) {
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

    private fun updateComposerDialogCalories(input: String) {
        val sanitized = sanitizeDecimalInput(input)
        updateComposerDialog {
            if (sanitized.isBlank()) {
                val p = parseDecimal(proteinInput) ?: 0.0
                val c = parseDecimal(carbsInput) ?: 0.0
                val f = parseDecimal(fatInput) ?: 0.0
                val hasAny = proteinInput.isNotBlank() || carbsInput.isNotBlank() || fatInput.isNotBlank()
                copy(
                    caloriesInput = if (hasAny) {
                        formatNumberInput(MacroCalculator.autoCaloriesKcal(p, c, f))
                    } else {
                        ""
                    },
                    isCaloriesManuallyEdited = false,
                    validationError = null,
                )
            } else {
                copy(
                    caloriesInput = sanitized,
                    isCaloriesManuallyEdited = true,
                    validationError = null,
                )
            }
        }
    }

    private fun confirmComposerManualIngredient() {
        val draft = _state.value.templateComposer.manualIngredientDraft ?: return
        val name = draft.name.trim()
        if (name.isEmpty()) {
            updateComposerDialog { copy(validationError = ManualIngredientDialogError.NAME_REQUIRED) }
            return
        }
        val grams = if (draft.gramsInput.isBlank()) 0.0 else parseDecimal(draft.gramsInput)
        val protein = if (draft.proteinInput.isBlank()) 0.0 else parseDecimal(draft.proteinInput)
        val carbs = if (draft.carbsInput.isBlank()) 0.0 else parseDecimal(draft.carbsInput)
        val fat = if (draft.fatInput.isBlank()) 0.0 else parseDecimal(draft.fatInput)
        val calories = if (draft.caloriesInput.isBlank()) {
            MacroCalculator.autoCaloriesKcal(protein ?: 0.0, carbs ?: 0.0, fat ?: 0.0)
        } else {
            parseDecimal(draft.caloriesInput)
        }
        if (grams == null || grams < 0.0 ||
            protein == null || protein < 0.0 ||
            carbs == null || carbs < 0.0 ||
            fat == null || fat < 0.0 ||
            calories == null || calories < 0.0
        ) {
            updateComposerDialog { copy(validationError = ManualIngredientDialogError.INVALID_VALUES) }
            return
        }

        val item = TemplateComposerIngredient(
            id = "ing-${nextComposerIngredientId++}",
            name = name,
            grams = MacroCalculator.roundOneDecimal(grams),
            caloriesKcal = MacroCalculator.roundOneDecimal(calories),
            proteinG = MacroCalculator.roundOneDecimal(protein),
            carbsG = MacroCalculator.roundOneDecimal(carbs),
            fatG = MacroCalculator.roundOneDecimal(fat),
            isMacroOverridden = draft.isCaloriesManuallyEdited,
        )
        _state.update { current ->
            current.copy(
                templateComposer = current.templateComposer.copy(
                    ingredients = current.templateComposer.ingredients + item,
                    manualIngredientDraft = null,
                    validationError = null,
                ),
            )
        }
    }

    private fun submitTemplateComposer() {
        val composer = _state.value.templateComposer
        if (composer.isSaving) return

        val trimmedName = composer.name.trim()
        if (trimmedName.isEmpty()) {
            _state.update {
                it.copy(templateComposer = composer.copy(validationError = TemplateComposerValidationError.NAME_REQUIRED))
            }
            return
        }
        if (composer.ingredients.isEmpty()) {
            _state.update {
                it.copy(templateComposer = composer.copy(validationError = TemplateComposerValidationError.INGREDIENTS_REQUIRED))
            }
            return
        }

        val input = CreateTemplateInput(
            name = trimmedName,
            defaultMealSlot = composer.defaultSlot,
            ingredients = composer.ingredients.map { ing ->
                CreateTemplateIngredientInput(
                    name = ing.name,
                    grams = ing.grams,
                    caloriesKcal = ing.caloriesKcal,
                    proteinG = ing.proteinG,
                    carbsG = ing.carbsG,
                    fatG = ing.fatG,
                    isMacroOverridden = ing.isMacroOverridden,
                )
            },
        )

        _state.update {
            it.copy(templateComposer = composer.copy(isSaving = true, validationError = null))
        }
        viewModelScope.launch {
            when (val result = createTemplateUseCase(input)) {
                is OperationResult.Success -> {
                    _state.update { it.copy(templateComposer = TemplateComposerState()) }
                    _effects.trySend(
                        MealLoggerEffect.ShowMessage(
                            message = MealLoggerMessage.TEMPLATE_CREATED,
                            mealName = result.data.name,
                        ),
                    )
                    _effects.trySend(MealLoggerEffect.PopBack)
                }
                is OperationResult.Error -> {
                    _state.update {
                        it.copy(templateComposer = it.templateComposer.copy(isSaving = false))
                    }
                    _effects.trySend(MealLoggerEffect.ShowMessage(MealLoggerMessage.SAVE_FAILED))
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

    private fun formatLitersInput(value: Double): String {
        if (!value.isFinite()) return "0"
        val rounded = (value * 100.0).roundToInt() / 100.0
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
