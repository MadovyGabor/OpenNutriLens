package com.mgdevlab.opennutrilens.features.meallogger.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsError
import com.mgdevlab.opennutrilens.features.barcode.domain.SearchOpenFoodFactsUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateIngredientInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.DailyConsumedMacros
import com.mgdevlab.opennutrilens.features.meallogger.domain.DailyMacroTargets
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchSource
import com.mgdevlab.opennutrilens.features.meallogger.domain.toFoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.LocalSearchCorpus
import com.mgdevlab.opennutrilens.features.meallogger.domain.LocalSearchOutput
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogManualMealUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogSearchResultUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualCustomPortionInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualMealInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.PortionOptionKind
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchLocalFoodsUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchTextNormalizer
import com.mgdevlab.opennutrilens.features.meallogger.domain.buildDetailPortionOptions
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * MVI ViewModel driving the full-screen Meal Logger Navigation 3 routes:
 * `FoodSearchScreen`, `FoodDetailScreen`, `ManualEntryScreen`, `TemplatesScreen`,
 * and `TemplateComposerScreen`.
 */
class MealLoggerViewModel(
    private val searchLocalFoodsUseCase: SearchLocalFoodsUseCase,
    private val searchOpenFoodFactsUseCase: SearchOpenFoodFactsUseCase,
    private val barcodeCacheRepository: BarcodeCacheRepository,
    private val logManualMealUseCase: LogManualMealUseCase,
    private val logSearchResultUseCase: LogSearchResultUseCase,
    private val logTemplateUseCase: LogTemplateUseCase,
    private val createTemplateUseCase: CreateTemplateUseCase,
    private val mealRepository: MealRepository,
    private val templateRepository: TemplateRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(MealLoggerState())
    val state: StateFlow<MealLoggerState> = _state.asStateFlow()

    private val _effects = Channel<MealLoggerEffect>(Channel.BUFFERED)
    val effects: Flow<MealLoggerEffect> = _effects.receiveAsFlow()

    private var cachedCorpus: LocalSearchCorpus = LocalSearchCorpus()
    private var allTemplates: List<SavedTemplate> = emptyList()
    private var nextComposerIngredientId: Int = 1
    private var nextCustomPortionId: Int = 1
    private var dailyGoalJob: Job? = null
    private var dailyMealsJob: Job? = null
    private var onlineSearchJob: Job? = null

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
            MealLoggerIntent.RetryOnlineSearch -> {
                val current = _state.value
                scheduleOnlineSearch(
                    query = current.search.query,
                    filter = current.search.activeFilter,
                    languageTag = current.languageTag,
                    debounceMillis = 0L,
                )
            }

            // Food Detail
            is MealLoggerIntent.UpdateDetailQuantity -> updateDetailQuantity(intent.input)
            is MealLoggerIntent.SelectDetailPortionOption -> selectDetailPortionOption(intent.optionId)
            is MealLoggerIntent.SelectDetailQuickPortion -> _state.update { current ->
                current.copy(
                    detail = current.detail.copy(
                        selectedOptionId = intent.optionId,
                        quantityInput = sanitizeDecimalInput(intent.quantityInput),
                        isInvalidAmount = false,
                    ),
                )
            }
            is MealLoggerIntent.RefreshFoodDetailProduct -> refreshFoodDetailProduct(intent.product)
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
                it.copy(manual = it.manual.copy(saveAsTemplate = !it.manual.saveAsTemplate, validationError = null))
            }
            is MealLoggerIntent.AddManualCustomPortionPreset -> addManualCustomPortionPreset(
                label = intent.label,
                presetKind = intent.presetKind,
            )
            is MealLoggerIntent.UpdateManualCustomPortionWeight -> updateManualCustomPortionWeight(
                id = intent.id,
                input = intent.input,
            )
            is MealLoggerIntent.RemoveManualCustomPortion -> _state.update { current ->
                current.copy(
                    manual = current.manual.copy(
                        customPortions = current.manual.customPortions.filterNot { it.id == intent.id },
                        validationError = null,
                    ),
                )
            }
            MealLoggerIntent.OpenCustomPortionDialog -> _state.update {
                it.copy(
                    manual = it.manual.copy(
                        customPortionDialog = CustomPortionDialogDraft(),
                    ),
                )
            }
            MealLoggerIntent.DismissCustomPortionDialog -> _state.update {
                it.copy(manual = it.manual.copy(customPortionDialog = null))
            }
            is MealLoggerIntent.UpdateCustomPortionDialogLabel -> updateCustomPortionDialog {
                copy(label = intent.label, isLabelError = false)
            }
            is MealLoggerIntent.UpdateCustomPortionDialogWeight -> updateCustomPortionDialog {
                copy(gramsInput = sanitizeDecimalInput(intent.input), isWeightError = false)
            }
            MealLoggerIntent.ConfirmCustomPortionDialog -> confirmCustomPortionDialog()
            MealLoggerIntent.SubmitManualMeal -> submitManualMeal()

            // Templates
            is MealLoggerIntent.UpdateTemplateQuery -> updateTemplateQuery(intent.query)
            is MealLoggerIntent.LogTemplate -> logTemplate(intent.template)
            is MealLoggerIntent.SelectTemplateForDetail -> selectFoodForDetail(
                result = searchLocalFoodsUseCase.toSearchResult(intent.template),
                pickerMode = false,
            )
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

    private fun observeDailyTargets(date: LocalDate) {
        dailyGoalJob?.cancel()
        dailyGoalJob = viewModelScope.launch {
            profileRepository.observeDailyGoal(date)
                .catch { /* keep previous/default targets on transient read error */ }
                .collect { goals ->
                    _state.update { it.copy(dailyTargets = goals.toDailyMacroTargets()) }
                }
        }
    }

    private fun observeDailyConsumed(date: LocalDate) {
        dailyMealsJob?.cancel()
        dailyMealsJob = viewModelScope.launch {
            mealRepository.observeMealsForDate(date)
                .catch { /* keep previous totals on transient read error */ }
                .collect { meals ->
                    _state.update { it.copy(dailyConsumed = meals.toDailyConsumedMacros()) }
                }
        }
    }

    private fun List<LoggedMeal>.toDailyConsumedMacros(): DailyConsumedMacros = DailyConsumedMacros(
        caloriesKcal = sumOf { it.totalCaloriesKcal },
        proteinG = sumOf { it.totalProteinG },
        carbsG = sumOf { it.totalCarbsG },
        fatG = sumOf { it.totalFatG },
    )

    private fun DailyGoals?.toDailyMacroTargets(): DailyMacroTargets = if (this == null) {
        DailyMacroTargets()
    } else {
        DailyMacroTargets(
            caloriesKcal = caloriesKcal,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
        )
    }

    private fun startSession(intent: MealLoggerIntent.StartSession) {
        observeDailyTargets(intent.date)
        observeDailyConsumed(intent.date)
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
            onlineSearchJob?.cancel()
            loadSearchCorpus()
        }
    }

    private fun startPickerSearch(languageTag: String) {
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
        val current = _state.value
        scheduleOnlineSearch(current.search.query, current.search.activeFilter, current.languageTag)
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
        val current = _state.value
        scheduleOnlineSearch(current.search.query, current.search.activeFilter, current.languageTag)
    }

    private fun selectSearchFilter(filter: SearchFilter) {
        _state.update { current ->
            applySearchOutput(current, current.search.query, filter)
        }
        val current = _state.value
        scheduleOnlineSearch(current.search.query, current.search.activeFilter, current.languageTag)
    }

    private fun scheduleOnlineSearch(
        query: String,
        filter: SearchFilter,
        languageTag: String,
        debounceMillis: Long = ONLINE_SEARCH_DEBOUNCE_MS,
    ) {
        onlineSearchJob?.cancel()
        val trimmed = query.trim()
        if (filter != SearchFilter.ALL || trimmed.length < SearchOpenFoodFactsUseCase.MIN_QUERY_LENGTH) {
            _state.update { it.copy(search = it.search.copy(onlineSearch = OnlineSearchState.Idle)) }
            return
        }
        onlineSearchJob = viewModelScope.launch {
            if (debounceMillis > 0L) {
                delay(debounceMillis)
            }
            _state.update { it.copy(search = it.search.copy(onlineSearch = OnlineSearchState.Loading)) }
            when (val result = searchOpenFoodFactsUseCase(trimmed, languageTag)) {
                is OperationResult.Success -> {
                    if (!isActive ||
                        _state.value.search.query.trim() != trimmed ||
                        _state.value.search.activeFilter != filter
                    ) {
                        return@launch
                    }
                    val localBarcodes = _state.value.search.localResults
                        .mapNotNull { it.cachedProduct?.barcode }
                        .toSet()
                    val mapped = result.data
                        .filterNot { it.barcode in localBarcodes }
                        .map { it.toFoodSearchResult(FoodSearchSource.ONLINE_OPEN_FOOD_FACTS) }
                    _state.update { current ->
                        current.copy(
                            search = current.search.copy(
                                onlineSearch = if (mapped.isEmpty()) {
                                    OnlineSearchState.Empty
                                } else {
                                    OnlineSearchState.Success(mapped)
                                },
                            ),
                        )
                    }
                }
                is OperationResult.Error -> {
                    if (!isActive ||
                        _state.value.search.query.trim() != trimmed ||
                        _state.value.search.activeFilter != filter
                    ) {
                        return@launch
                    }
                    val isOffline = result.error is OpenFoodFactsError.OfflineOrNetwork
                    _state.update { current ->
                        current.copy(
                            search = current.search.copy(
                                onlineSearch = OnlineSearchState.Error(isOffline = isOffline),
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun applySearchOutput(
        state: MealLoggerState,
        query: String,
        requestedFilter: SearchFilter,
    ): MealLoggerState {
        val effectiveFilter = if (state.search.isPickerMode && requestedFilter == SearchFilter.TEMPLATES) {
            SearchFilter.ALL
        } else {
            requestedFilter
        }
        val output: LocalSearchOutput = searchLocalFoodsUseCase.filterAndRank(
            corpus = cachedCorpus,
            query = query,
            filter = effectiveFilter,
            languageTag = state.languageTag,
        )
        return state.copy(
            search = state.search.copy(
                query = query,
                activeFilter = effectiveFilter,
                hasHistory = output.hasHistory,
                hasTemplates = output.hasTemplates,
                recentHistoryResults = output.recentHistoryResults,
                popularBaseResults = output.popularBaseResults,
                localResults = output.localResults,
            ),
        )
    }

    private fun selectFoodForDetail(result: FoodSearchResult, pickerMode: Boolean) {
        val isOnlineProduct = result.source == FoodSearchSource.ONLINE_OPEN_FOOD_FACTS && result.cachedProduct != null
        val effectiveResult = result
        val options = buildDetailPortionOptions(effectiveResult)
        val roundedDefault = MacroCalculator.roundOneDecimal(effectiveResult.defaultGrams)
        val exactUnitOption = options.firstOrNull {
            it.kind == PortionOptionKind.MILLILITER || it.kind == PortionOptionKind.GRAM
        }
        val matchingNamedOption = options.firstOrNull {
            it.kind != PortionOptionKind.GRAM &&
                it.kind != PortionOptionKind.MILLILITER &&
                MacroCalculator.roundOneDecimal(it.gramsPerUnit) == roundedDefault
        }
        val defaultOption = when {
            effectiveResult.directTotalCaloriesKcal != null -> options.firstOrNull()
            matchingNamedOption != null -> matchingNamedOption
            options.firstOrNull()?.kind == PortionOptionKind.GRAM ||
                options.firstOrNull()?.kind == PortionOptionKind.MILLILITER -> options.firstOrNull()
            else -> options.firstOrNull() ?: exactUnitOption
        }

        val initialQuantity = when {
            defaultOption == null -> "1"
            defaultOption.kind == PortionOptionKind.MILLILITER -> {
                val density = defaultOption.gramsPerUnit.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
                formatNumberInput(effectiveResult.defaultGrams / density)
            }
            defaultOption.kind == PortionOptionKind.GRAM -> formatNumberInput(effectiveResult.defaultGrams)
            else -> "1"
        }

        _state.update {
            it.copy(
                detail = FoodDetailState(
                    result = effectiveResult,
                    portionOptions = options,
                    selectedOptionId = defaultOption?.id.orEmpty(),
                    quantityInput = initialQuantity,
                    isInvalidAmount = false,
                    isSaving = false,
                    isPickerMode = pickerMode,
                ),
            )
        }

        if (isOnlineProduct) {
            val remoteProduct = result.cachedProduct!!
            viewModelScope.launch {
                val existing = when (val lookup = barcodeCacheRepository.getByBarcode(remoteProduct.barcode)) {
                    is OperationResult.Success -> lookup.data
                    is OperationResult.Error -> null
                }
                if (existing != null && existing.isUserOverride) {
                    if (_state.value.detail.result?.cachedProduct?.barcode == existing.barcode) {
                        refreshFoodDetailProduct(existing)
                    }
                }
                // Do NOT persist unconfirmed online peeks into cached_barcodes;
                // caching happens only when the user actually adds/logs the food.
            }
        }
    }

    private fun refreshFoodDetailProduct(product: CachedProduct) {
        val currentPickerMode = _state.value.detail.isPickerMode
        selectFoodForDetail(
            result = product.toFoodSearchResult(FoodSearchSource.CACHED_BARCODE),
            pickerMode = currentPickerMode,
        )
        refreshSearchCorpusSilently()
    }

    private fun updateDetailQuantity(input: String) {
        val sanitized = sanitizeDecimalInput(input)
        _state.update { current ->
            current.copy(
                detail = current.detail.copy(
                    quantityInput = sanitized,
                    isInvalidAmount = false,
                ),
            )
        }
    }

    private fun selectDetailPortionOption(optionId: String) {
        _state.update { current ->
            val detail = current.detail
            val result = detail.result ?: return@update current
            val oldOption = detail.selectedOption
            val newOption = detail.portionOptions.firstOrNull { it.id == optionId } ?: return@update current
            if (oldOption?.id == newOption.id) return@update current

            val oldIsExact = oldOption?.kind == PortionOptionKind.GRAM || oldOption?.kind == PortionOptionKind.MILLILITER
            val newIsExact = newOption.kind == PortionOptionKind.GRAM || newOption.kind == PortionOptionKind.MILLILITER
            val currentGrams = detail.computedGrams() ?: result.defaultGrams.takeIf { it > 0.0 } ?: 100.0

            val nextQuantity = when {
                !oldIsExact && newIsExact -> {
                    if (newOption.kind == PortionOptionKind.MILLILITER) {
                        val density = newOption.gramsPerUnit.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
                        formatNumberInput(currentGrams / density)
                    } else {
                        formatNumberInput(currentGrams)
                    }
                }
                oldIsExact && !newIsExact -> "1"
                oldIsExact && newIsExact -> {
                    val unitGrams = newOption.gramsPerUnit.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
                    formatNumberInput(currentGrams / unitGrams)
                }
                else -> detail.quantityInput.ifBlank { "1" }
            }

            current.copy(
                detail = detail.copy(
                    selectedOptionId = newOption.id,
                    quantityInput = nextQuantity,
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
            if (result.source == FoodSearchSource.ONLINE_OPEN_FOOD_FACTS && result.cachedProduct != null) {
                viewModelScope.launch {
                    barcodeCacheRepository.save(result.cachedProduct, forceOverwrite = false)
                    refreshSearchCorpusSilently()
                }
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
                    if (result.source == FoodSearchSource.ONLINE_OPEN_FOOD_FACTS && result.cachedProduct != null) {
                        barcodeCacheRepository.save(result.cachedProduct, forceOverwrite = false)
                    }
                    val loggedKcal = result.macrosForGrams(grams).caloriesKcal.roundToInt()
                    _state.update { current ->
                        current.copy(detail = current.detail.copy(isSaving = false))
                    }
                    refreshSearchCorpusSilently()
                    _effects.trySend(
                        MealLoggerEffect.ShowMessage(
                            message = MealLoggerMessage.MEAL_LOGGED,
                            mealName = result.title,
                            caloriesKcal = loggedKcal,
                        ),
                    )
                    _effects.trySend(MealLoggerEffect.PopToDashboard)
                }
                is OperationResult.Error -> {
                    _state.update { it.copy(detail = it.detail.copy(isSaving = false)) }
                    _effects.trySend(MealLoggerEffect.ShowMessage(MealLoggerMessage.SAVE_FAILED))
                }
            }
        }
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
        observeDailyTargets(intent.date)
        observeDailyConsumed(intent.date)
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

        val hasCustomPortions = manual.saveAsTemplate && manual.customPortions.isNotEmpty()
        val grams = if (manual.amountInput.isBlank()) 0.0 else parseDecimal(manual.amountInput)
        if (grams == null || grams < 0.0 || (hasCustomPortions && grams <= 0.0)) {
            _state.update { it.copy(manual = manual.copy(validationError = ManualValidationError.INVALID_GRAMS)) }
            return
        }
        val parsedCustomPortions = if (hasCustomPortions) {
            val drafts = manual.customPortions
            val mapped = drafts.map { draft ->
                val label = draft.label.trim()
                val weight = parseDecimal(draft.gramsInput)
                if (label.isEmpty() || weight == null || weight <= 0.0) {
                    null
                } else {
                    ManualCustomPortionInput(label = label, grams = weight)
                }
            }
            if (mapped.any { it == null }) {
                _state.update {
                    it.copy(manual = manual.copy(validationError = ManualValidationError.INVALID_CUSTOM_PORTIONS))
                }
                return
            }
            mapped.filterNotNull()
        } else {
            emptyList()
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
            customPortions = parsedCustomPortions,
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
                    _effects.trySend(
                        MealLoggerEffect.ShowMessage(
                            message = msg,
                            mealName = result.data.name,
                            caloriesKcal = result.data.totalCaloriesKcal.roundToInt(),
                        ),
                    )
                    _effects.trySend(MealLoggerEffect.PopToDashboard)
                }
                is OperationResult.Error -> {
                    _state.update { it.copy(manual = it.manual.copy(isSaving = false)) }
                    _effects.trySend(MealLoggerEffect.ShowMessage(MealLoggerMessage.SAVE_FAILED))
                }
            }
        }
    }

    private fun addManualCustomPortionPreset(
        label: String,
        presetKind: CustomPortionPresetKind,
    ) {
        _state.update { current ->
            val manual = current.manual
            val base = parseDecimal(manual.amountInput)?.takeIf { it > 0.0 } ?: 100.0
            val defaultWeight = when (presetKind) {
                CustomPortionPresetKind.PIECE -> base
                CustomPortionPresetKind.SMALL -> roundToNearest5(base * 0.7).coerceAtLeast(5.0)
                CustomPortionPresetKind.LARGE -> roundToNearest5(base * 1.35).coerceAtLeast(10.0)
                CustomPortionPresetKind.PACKAGE -> base
            }
            val newDraft = ManualCustomPortionDraft(
                id = "cp-${nextCustomPortionId++}",
                label = label.trim(),
                gramsInput = formatNumberInput(defaultWeight),
            )
            current.copy(
                manual = manual.copy(
                    customPortions = manual.customPortions + newDraft,
                    validationError = null,
                ),
            )
        }
    }

    private fun updateManualCustomPortionWeight(id: String, input: String) {
        val sanitized = sanitizeDecimalInput(input)
        _state.update { current ->
            current.copy(
                manual = current.manual.copy(
                    customPortions = current.manual.customPortions.map { draft ->
                        if (draft.id == id) draft.copy(gramsInput = sanitized) else draft
                    },
                    validationError = null,
                ),
            )
        }
    }

    private fun updateCustomPortionDialog(
        transform: CustomPortionDialogDraft.() -> CustomPortionDialogDraft,
    ) {
        _state.update { current ->
            val dialog = current.manual.customPortionDialog ?: return@update current
            current.copy(
                manual = current.manual.copy(
                    customPortionDialog = dialog.transform(),
                ),
            )
        }
    }

    private fun confirmCustomPortionDialog() {
        val dialog = _state.value.manual.customPortionDialog ?: return
        val trimmedLabel = dialog.label.trim()
        val weight = parseDecimal(dialog.gramsInput)
        val isLabelError = trimmedLabel.isEmpty()
        val isWeightError = weight == null || weight <= 0.0
        if (isLabelError || isWeightError) {
            updateCustomPortionDialog {
                copy(
                    isLabelError = isLabelError,
                    isWeightError = isWeightError,
                )
            }
            return
        }
        val newDraft = ManualCustomPortionDraft(
            id = "cp-${nextCustomPortionId++}",
            label = trimmedLabel,
            gramsInput = formatNumberInput(weight),
        )
        _state.update { current ->
            current.copy(
                manual = current.manual.copy(
                    customPortions = current.manual.customPortions + newDraft,
                    customPortionDialog = null,
                    validationError = null,
                ),
            )
        }
    }

    private fun roundToNearest5(value: Double): Double =
        MacroCalculator.roundOneDecimal(kotlin.math.round(value / 5.0) * 5.0)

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
                            caloriesKcal = template.totalCaloriesKcal.roundToInt(),
                        ),
                    )
                    _effects.trySend(MealLoggerEffect.PopToDashboard)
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

    companion object {
        const val ONLINE_SEARCH_DEBOUNCE_MS = 500L
    }
}
