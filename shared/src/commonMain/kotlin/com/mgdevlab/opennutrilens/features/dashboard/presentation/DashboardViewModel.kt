package com.mgdevlab.opennutrilens.features.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore
import com.mgdevlab.opennutrilens.features.backup.domain.BackupReminderPolicy
import com.mgdevlab.opennutrilens.features.backup.domain.ObserveBackupBannerStateUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.AdjustWaterIntakeUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveWeekStripUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.ScaleMealGramsUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainerRepository
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meallogger.domain.ResolveDefaultMealSlotUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SaveMealAsTemplateUseCase
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncStatusSnapshot
import kotlinx.coroutines.flow.StateFlow as KStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn

/**
 * Unidirectional MVI ViewModel powering the Daily Overview Dashboard.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val observeDashboardUseCase: ObserveDashboardUseCase,
    private val observeWeekStripUseCase: ObserveWeekStripUseCase,
    private val scaleMealGramsUseCase: ScaleMealGramsUseCase,
    private val adjustWaterIntakeUseCase: AdjustWaterIntakeUseCase,
    private val saveMealAsTemplateUseCase: SaveMealAsTemplateUseCase,
    private val resolveDefaultMealSlotUseCase: ResolveDefaultMealSlotUseCase = ResolveDefaultMealSlotUseCase(),
    private val mealRepository: MealRepository,
    private val profileRepository: ProfileRepository,
    private val secureKeyStore: SecureKeyStore,
    private val drinkContainerRepository: DrinkContainerRepository? = null,
    private val appPreferencesRepository: AppPreferencesRepository? = null,
    private val wearSyncStatus: KStateFlow<WearSyncStatusSnapshot>? = null,
    private val healthConnectSyncGateway: HealthConnectSyncGateway? = null,
    private val observeBackupBannerStateUseCase: ObserveBackupBannerStateUseCase? = null,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {

    private val initialToday: LocalDate = clock.todayIn(timeZoneProvider())
    private val selectedDateFlow = MutableStateFlow(initialToday)
    private val minDateFlow = MutableStateFlow(initialToday)

    private val _state = MutableStateFlow(
        DashboardState(
            today = initialToday,
            minDate = initialToday,
            selectedDate = initialToday,
            hasGeminiApiKey = hasStoredGeminiKey(),
        ),
    )
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    private val _effects = Channel<DashboardEffect>(Channel.BUFFERED)
    val effects: Flow<DashboardEffect> = _effects.receiveAsFlow()

    init {
        loadMinDate()
        observeSelectedDateSnapshot()
        observeSelectedWeekStrip()
        observeDrinkContainersAndWearStatus()
        observeBackupBannerState()
    }

    fun onIntent(intent: DashboardIntent) {
        when (intent) {
            is DashboardIntent.SelectDate -> selectDate(intent.date)
            DashboardIntent.PreviousDay -> selectDate(_state.value.selectedDate.minus(1, DateTimeUnit.DAY))
            DashboardIntent.NextDay -> selectDate(_state.value.selectedDate.plus(1, DateTimeUnit.DAY))
            DashboardIntent.JumpToToday -> selectDate(_state.value.today)
            DashboardIntent.PreviousWeek -> selectDate(_state.value.selectedDate.minus(7, DateTimeUnit.DAY))
            DashboardIntent.NextWeek -> selectDate(_state.value.selectedDate.plus(7, DateTimeUnit.DAY))
            is DashboardIntent.ToggleSlotExpanded -> toggleSlotExpanded(intent.slot)
            is DashboardIntent.AddWater -> addWater(intent.amountMl)
            is DashboardIntent.SubtractWater -> subtractWater(intent.amountMl)
            is DashboardIntent.SelectDrinkContainer -> selectDrinkContainer(intent.containerId)
            DashboardIntent.ToggleSpeedDial -> _state.update {
                it.copy(
                    isSpeedDialOpen = !it.isSpeedDialOpen,
                    hasGeminiApiKey = hasStoredGeminiKey(),
                )
            }
            DashboardIntent.DismissSpeedDial -> _state.update { it.copy(isSpeedDialOpen = false) }
            is DashboardIntent.OpenLogger -> openLogger(intent)
            is DashboardIntent.OpenEditMeal -> openEditMeal(intent.meal)
            DashboardIntent.DismissReadOnlyMealInfo -> _state.update { it.copy(inspectingReadOnlyMeal = null) }
            DashboardIntent.DismissEditMeal -> _state.update { it.copy(editingMeal = null) }
            is DashboardIntent.UpdateEditGrams -> updateEditGrams(intent.input)
            DashboardIntent.ToggleManualMacroOverride -> toggleManualMacroOverride()
            is DashboardIntent.UpdateEditCalories -> updateEditMacro { copy(caloriesInput = sanitizeDecimalInput(intent.input)) }
            is DashboardIntent.UpdateEditProtein -> updateEditMacro { copy(proteinInput = sanitizeDecimalInput(intent.input)) }
            is DashboardIntent.UpdateEditCarbs -> updateEditMacro { copy(carbsInput = sanitizeDecimalInput(intent.input)) }
            is DashboardIntent.UpdateEditFat -> updateEditMacro { copy(fatInput = sanitizeDecimalInput(intent.input)) }
            is DashboardIntent.UpdateEditSlot -> updateEditSlot(intent.slot)
            DashboardIntent.SaveEditedMeal -> saveEditedMeal()
            DashboardIntent.SaveEditedMealAsTemplate -> saveEditedMealAsTemplate()
            DashboardIntent.DeleteEditedMeal -> deleteEditedMeal()
            is DashboardIntent.SelectTab -> _state.update {
                it.copy(
                    selectedTab = intent.tab,
                    isSpeedDialOpen = false,
                    hasGeminiApiKey = hasStoredGeminiKey(),
                )
            }
            is DashboardIntent.JumpToDateOnToday -> {
                val current = _state.value
                val clamped = intent.date.coerceIn(current.minDate, current.today)
                _state.update {
                    it.copy(
                        selectedTab = DashboardTab.TODAY,
                        selectedDate = clamped,
                        expandedSlotOverrides = emptyMap(),
                        isSpeedDialOpen = false,
                        editingMeal = null,
                        hasGeminiApiKey = hasStoredGeminiKey(),
                    )
                }
                selectedDateFlow.value = clamped
                healthConnectSyncGateway?.triggerDateSync(clamped)
            }
            DashboardIntent.DismissBackupErrorBanner -> dismissBackupErrorBanner()
            DashboardIntent.SnoozeBackupReminder -> snoozeBackupReminder()
            DashboardIntent.DisableBackupReminder -> disableBackupReminder()
        }
    }

    private fun selectDrinkContainer(containerId: String) {
        _state.update { it.copy(selectedDrinkContainerId = containerId) }
        appPreferencesRepository?.let { repo ->
            viewModelScope.launch {
                repo.setLastSelectedContainerId(containerId)
            }
        }
    }

    private fun observeDrinkContainersAndWearStatus() {
        drinkContainerRepository?.let { repo ->
            viewModelScope.launch {
                repo.observeContainers()
                    .catch { /* keep defaults on transient error */ }
                    .collect { containers ->
                        _state.update { current ->
                            current.copy(drinkContainers = containers)
                        }
                    }
            }
        }
        appPreferencesRepository?.let { repo ->
            viewModelScope.launch {
                repo.observePreferences()
                    .catch { /* keep defaults on transient error */ }
                    .collect { prefs ->
                        _state.update { current ->
                            current.copy(selectedDrinkContainerId = prefs.lastSelectedContainerId)
                        }
                    }
            }
        }
        wearSyncStatus?.let { statusFlow ->
            viewModelScope.launch {
                statusFlow.collect { status ->
                    _state.update { current ->
                        current.copy(
                            wearSyncIndicator = WearDashboardIndicatorState(
                                isVisible = status.shouldShowDashboardIndicator,
                                syncState = status.syncState,
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun observeBackupBannerState() {
        observeBackupBannerStateUseCase?.let { useCase ->
            viewModelScope.launch {
                useCase()
                    .catch { /* keep previous banner state on transient error */ }
                    .collect { banner ->
                        _state.update { it.copy(backupBanner = banner) }
                    }
            }
        }
    }

    private fun dismissBackupErrorBanner() {
        val repo = appPreferencesRepository ?: return
        val errorEpochMs = _state.value.backupBanner.autoBackupErrorEpochMs
            ?: clock.now().toEpochMilliseconds()
        viewModelScope.launch {
            repo.setBackupErrorDismissedEpochMs(errorEpochMs)
        }
    }

    private fun snoozeBackupReminder() {
        val repo = appPreferencesRepository ?: return
        viewModelScope.launch {
            val prefs = repo.observePreferences().firstOrNull()
            val intervalDays = (prefs?.backupReminderIntervalDays ?: 30).coerceAtLeast(1)
            val snoozeUntil = clock.now().toEpochMilliseconds() +
                intervalDays.toLong() * BackupReminderPolicy.MILLIS_PER_DAY
            repo.setBackupReminderSnoozedUntilEpochMs(snoozeUntil)
        }
    }

    private fun disableBackupReminder() {
        val repo = appPreferencesRepository ?: return
        viewModelScope.launch {
            repo.setBackupReminderIntervalDays(0)
        }
    }

    private fun loadMinDate() {
        viewModelScope.launch {
            val today = _state.value.today
            val earliestGoalDate = when (val result = profileRepository.getAllDailyGoals()) {
                is OperationResult.Success -> result.data.minOfOrNull { it.effectiveFromDate }
                is OperationResult.Error -> null
            }
            val resolvedMinDate = earliestGoalDate
                ?: profileRepository.observeProfile()
                    .firstOrNull()
                    ?.let { profile ->
                        Instant.fromEpochMilliseconds(profile.updatedAtEpochMs)
                            .toLocalDateTime(timeZoneProvider())
                            .date
                    }
                ?: today

            val clampedMinDate = if (resolvedMinDate > today) today else resolvedMinDate
            minDateFlow.value = clampedMinDate
            _state.update { current ->
                val adjustedSelected = current.selectedDate.coerceIn(clampedMinDate, current.today)
                if (adjustedSelected != current.selectedDate) {
                    selectedDateFlow.value = adjustedSelected
                }
                current.copy(
                    minDate = clampedMinDate,
                    selectedDate = adjustedSelected,
                )
            }
        }
    }

    private fun observeSelectedDateSnapshot() {
        viewModelScope.launch {
            selectedDateFlow
                .flatMapLatest { date -> observeDashboardUseCase(date) }
                .catch {
                    _state.update { it.copy(isLoading = false) }
                }
                .collect { snapshot ->
                    _state.update { current ->
                        current.copy(
                            snapshot = snapshot,
                            isLoading = false,
                        )
                    }
                }
        }
    }

    private fun observeSelectedWeekStrip() {
        viewModelScope.launch {
            combine(selectedDateFlow, minDateFlow) { date, minDate -> date to minDate }
                .flatMapLatest { (date, minDate) ->
                    observeWeekStripUseCase(
                        anchorDate = date,
                        today = _state.value.today,
                        minDate = minDate,
                    )
                }
                .catch { /* keep previous badges on transient error */ }
                .collect { badges ->
                    _state.update { current ->
                        current.copy(weekDays = badges)
                    }
                }
        }
    }

    private fun selectDate(candidate: LocalDate) {
        val current = _state.value
        val clamped = candidate.coerceIn(current.minDate, current.today)
        if (clamped == current.selectedDate) return
        _state.update {
            it.copy(
                selectedDate = clamped,
                expandedSlotOverrides = emptyMap(),
                isSpeedDialOpen = false,
                editingMeal = null,
            )
        }
        selectedDateFlow.value = clamped
        healthConnectSyncGateway?.triggerDateSync(clamped)
    }

    private fun toggleSlotExpanded(slot: MealSlot) {
        _state.update { current ->
            val nextExpanded = !current.isSlotExpanded(slot)
            current.copy(
                expandedSlotOverrides = current.expandedSlotOverrides + (slot to nextExpanded),
            )
        }
    }

    private fun addWater(amountMl: Int) {
        val targetDate = _state.value.selectedDate
        viewModelScope.launch {
            when (adjustWaterIntakeUseCase.addWater(targetDate, amountMl)) {
                is OperationResult.Success -> {
                    _effects.trySend(
                        DashboardEffect.ShowMessage(
                            message = DashboardMessage.WATER_ADDED,
                            amountMl = amountMl,
                        ),
                    )
                }
                is OperationResult.Error -> {
                    _effects.trySend(DashboardEffect.ShowMessage(DashboardMessage.WATER_UPDATE_FAILED))
                }
            }
        }
    }

    private fun subtractWater(amountMl: Int) {
        val currentState = _state.value
        val currentLogs = currentState.snapshot?.waterLogs.orEmpty()
        viewModelScope.launch {
            when (
                val result = adjustWaterIntakeUseCase.subtractWater(
                    date = currentState.selectedDate,
                    amountMl = amountMl,
                    currentLogs = currentLogs,
                )
            ) {
                is OperationResult.Success -> {
                    if (result.data > 0) {
                        _effects.trySend(
                            DashboardEffect.ShowMessage(
                                message = DashboardMessage.WATER_REMOVED,
                                amountMl = result.data,
                            ),
                        )
                    }
                }
                is OperationResult.Error -> {
                    _effects.trySend(DashboardEffect.ShowMessage(DashboardMessage.WATER_UPDATE_FAILED))
                }
            }
        }
    }

    private fun openLogger(intent: DashboardIntent.OpenLogger) {
        val hasKey = hasStoredGeminiKey()
        _state.update {
            it.copy(
                isSpeedDialOpen = false,
                hasGeminiApiKey = hasKey,
            )
        }
        val nowDateTime = clock.now().toLocalDateTime(timeZoneProvider())
        val resolvedSlot = intent.slot ?: resolveDefaultMealSlotUseCase(
            hour = nowDateTime.hour,
            minute = nowDateTime.minute,
        )
        _effects.trySend(
            DashboardEffect.OpenLogger(
                mode = intent.mode,
                slot = resolvedSlot,
                date = _state.value.selectedDate,
            ),
        )
    }

    private fun openEditMeal(meal: LoggedMeal) {
        if (meal.isReadOnly) {
            _state.update {
                it.copy(
                    isSpeedDialOpen = false,
                    inspectingReadOnlyMeal = meal,
                )
            }
            return
        }
        _state.update {
            it.copy(
                isSpeedDialOpen = false,
                editingMeal = EditMealDraft(
                    originalMeal = meal,
                    selectedSlot = meal.mealSlot,
                    gramsInput = formatNumberInput(meal.totalGrams),
                    isManualOverrideExpanded = false,
                    caloriesInput = formatNumberInput(meal.totalCaloriesKcal),
                    proteinInput = formatNumberInput(meal.totalProteinG),
                    carbsInput = formatNumberInput(meal.totalCarbsG),
                    fatInput = formatNumberInput(meal.totalFatG),
                ),
            )
        }
    }

    private fun updateEditGrams(rawInput: String) {
        val sanitized = sanitizeDecimalInput(rawInput)
        _state.update { current ->
            val draft = current.editingMeal ?: return@update current
            val parsedGrams = parseDecimal(sanitized)
            val updatedDraft = if (!draft.isManualOverrideExpanded && parsedGrams != null && parsedGrams >= 0.0) {
                val preview = scaleMealGramsUseCase.scaleProportionally(
                    meal = draft.originalMeal,
                    newGrams = parsedGrams,
                    targetSlot = draft.selectedSlot,
                )
                draft.copy(
                    gramsInput = sanitized,
                    caloriesInput = formatNumberInput(preview.totalCaloriesKcal),
                    proteinInput = formatNumberInput(preview.totalProteinG),
                    carbsInput = formatNumberInput(preview.totalCarbsG),
                    fatInput = formatNumberInput(preview.totalFatG),
                    validationError = null,
                )
            } else {
                draft.copy(
                    gramsInput = sanitized,
                    validationError = null,
                )
            }
            current.copy(editingMeal = updatedDraft)
        }
    }

    private fun toggleManualMacroOverride() {
        _state.update { current ->
            val draft = current.editingMeal ?: return@update current
            current.copy(
                editingMeal = draft.copy(
                    isManualOverrideExpanded = !draft.isManualOverrideExpanded,
                    validationError = null,
                ),
            )
        }
    }

    private fun updateEditMacro(transform: EditMealDraft.() -> EditMealDraft) {
        _state.update { current ->
            val draft = current.editingMeal ?: return@update current
            current.copy(editingMeal = draft.transform().copy(validationError = null))
        }
    }

    private fun updateEditSlot(slot: MealSlot) {
        _state.update { current ->
            val draft = current.editingMeal ?: return@update current
            current.copy(editingMeal = draft.copy(selectedSlot = slot))
        }
    }

    private fun saveEditedMeal() {
        val draft = _state.value.editingMeal ?: return
        if (draft.isSaving || draft.originalMeal.isReadOnly) return

        val now = clock.now().toEpochMilliseconds()
        val updatedMeal = buildUpdatedMealFromDraft(draft, now) ?: return

        _state.update { it.copy(editingMeal = draft.copy(isSaving = true, validationError = null)) }
        viewModelScope.launch {
            when (mealRepository.upsertMeal(updatedMeal)) {
                is OperationResult.Success -> {
                    healthConnectSyncGateway?.onMealSaved(updatedMeal)
                    _state.update { it.copy(editingMeal = null) }
                    _effects.trySend(DashboardEffect.ShowMessage(DashboardMessage.MEAL_UPDATED))
                }
                is OperationResult.Error -> {
                    _state.update { current ->
                        current.copy(editingMeal = current.editingMeal?.copy(isSaving = false))
                    }
                    _effects.trySend(DashboardEffect.ShowMessage(DashboardMessage.MEAL_SAVE_FAILED))
                }
            }
        }
    }

    private fun saveEditedMealAsTemplate() {
        val draft = _state.value.editingMeal ?: return
        if (draft.isSaving || draft.originalMeal.isReadOnly) return

        val now = clock.now().toEpochMilliseconds()
        val mealPreview = buildUpdatedMealFromDraft(draft, now) ?: return

        _state.update { it.copy(editingMeal = draft.copy(isSaving = true, validationError = null)) }
        viewModelScope.launch {
            when (saveMealAsTemplateUseCase(meal = mealPreview, defaultSlot = draft.selectedSlot)) {
                is OperationResult.Success -> {
                    _state.update { current ->
                        current.copy(editingMeal = current.editingMeal?.copy(isSaving = false))
                    }
                    _effects.trySend(DashboardEffect.ShowMessage(DashboardMessage.TEMPLATE_SAVED))
                }
                is OperationResult.Error -> {
                    _state.update { current ->
                        current.copy(editingMeal = current.editingMeal?.copy(isSaving = false))
                    }
                    _effects.trySend(DashboardEffect.ShowMessage(DashboardMessage.TEMPLATE_SAVE_FAILED))
                }
            }
        }
    }

    private fun buildUpdatedMealFromDraft(draft: EditMealDraft, nowEpochMs: Long): LoggedMeal? {
        val grams = parseDecimal(draft.gramsInput)
        if (grams == null || grams < 0.0) {
            _state.update { it.copy(editingMeal = draft.copy(validationError = EditMealValidationError.INVALID_GRAMS)) }
            return null
        }

        return if (draft.isManualOverrideExpanded) {
            val calories = parseDecimal(draft.caloriesInput)
            val protein = parseDecimal(draft.proteinInput)
            val carbs = parseDecimal(draft.carbsInput)
            val fat = parseDecimal(draft.fatInput)
            if (calories == null || calories < 0.0 ||
                protein == null || protein < 0.0 ||
                carbs == null || carbs < 0.0 ||
                fat == null || fat < 0.0
            ) {
                _state.update {
                    it.copy(editingMeal = draft.copy(validationError = EditMealValidationError.INVALID_MACROS))
                }
                return null
            }
            scaleMealGramsUseCase.applyManualOverride(
                meal = draft.originalMeal,
                grams = grams,
                caloriesKcal = calories,
                proteinG = protein,
                carbsG = carbs,
                fatG = fat,
                targetSlot = draft.selectedSlot,
                nowEpochMs = nowEpochMs,
            )
        } else {
            scaleMealGramsUseCase.scaleProportionally(
                meal = draft.originalMeal,
                newGrams = grams,
                targetSlot = draft.selectedSlot,
                nowEpochMs = nowEpochMs,
            )
        }
    }

    private fun deleteEditedMeal() {
        val draft = _state.value.editingMeal ?: return
        if (draft.isSaving) return
        if (draft.originalMeal.isReadOnly) {
            _effects.trySend(DashboardEffect.ShowMessage(DashboardMessage.READ_ONLY_MEAL))
            return
        }

        _state.update { it.copy(editingMeal = draft.copy(isSaving = true)) }
        viewModelScope.launch {
            when (mealRepository.deleteMeal(draft.originalMeal.uuid)) {
                is OperationResult.Success -> {
                    healthConnectSyncGateway?.onMealDeleted(draft.originalMeal.uuid)
                    _state.update { it.copy(editingMeal = null) }
                    _effects.trySend(DashboardEffect.ShowMessage(DashboardMessage.MEAL_DELETED))
                }
                is OperationResult.Error -> {
                    _state.update { current ->
                        current.copy(editingMeal = current.editingMeal?.copy(isSaving = false))
                    }
                    _effects.trySend(DashboardEffect.ShowMessage(DashboardMessage.MEAL_DELETE_FAILED))
                }
            }
        }
    }

    private fun hasStoredGeminiKey(): Boolean =
        !secureKeyStore.getString(SecureKeyStore.GEMINI_API_KEY).isNullOrBlank()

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
        private val slotResolver = ResolveDefaultMealSlotUseCase()

        /**
         * Picks a sensible default [MealSlot] from local [hour] (0..23) and [minute] (0..59).
         */
        fun defaultMealSlotForTime(hour: Int, minute: Int = 0): MealSlot =
            slotResolver(hour = hour, minute = minute)
    }
}
