package com.mgdevlab.opennutrilens.features.dashboard.presentation

import com.mgdevlab.opennutrilens.features.backup.domain.DashboardBackupBannerState
import com.mgdevlab.opennutrilens.features.dashboard.domain.DashboardSnapshot
import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.dashboard.domain.WeekDayBadge
import com.mgdevlab.opennutrilens.features.hydration.domain.DefaultDrinkContainerPreset
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainer
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncState
import kotlinx.datetime.LocalDate

/** Discreet Watch sync indicator state displayed in the Today Dashboard OVERVIEW header. */
data class WearDashboardIndicatorState(
    val isVisible: Boolean = false,
    val syncState: WearSyncState = WearSyncState.IDLE,
)

/** Primary bottom navigation destinations hosted by the Dashboard shell. */
enum class DashboardTab {
    TODAY,
    STATS,
    SETTINGS,
}

/** Validation errors for [EditMealDraft] inside `EditMealSheet`. */
enum class EditMealValidationError {
    INVALID_GRAMS,
    INVALID_MACROS,
}

/** Editable draft state for `EditMealSheet`. */
data class EditMealDraft(
    val originalMeal: LoggedMeal,
    val selectedSlot: MealSlot,
    val gramsInput: String,
    val isManualOverrideExpanded: Boolean = false,
    val caloriesInput: String,
    val proteinInput: String,
    val carbsInput: String,
    val fatInput: String,
    val validationError: EditMealValidationError? = null,
    val isSaving: Boolean = false,
)

/** Transient user-facing messages emitted by [DashboardViewModel]. */
enum class DashboardMessage {
    WATER_ADDED,
    WATER_REMOVED,
    WATER_UPDATE_FAILED,
    MEAL_UPDATED,
    MEAL_DELETED,
    MEAL_SAVE_FAILED,
    MEAL_DELETE_FAILED,
    READ_ONLY_MEAL,
    AI_API_KEY_REQUIRED,
    TEMPLATE_SAVED,
    TEMPLATE_SAVE_FAILED,
}

/** Immutable MVI state for the Dashboard screen. */
data class DashboardState(
    val today: LocalDate,
    val minDate: LocalDate = today,
    val selectedDate: LocalDate,
    val weekDays: List<WeekDayBadge> = emptyList(),
    val snapshot: DashboardSnapshot? = null,
    val isLoading: Boolean = true,
    val expandedSlotOverrides: Map<MealSlot, Boolean> = emptyMap(),
    val isSpeedDialOpen: Boolean = false,
    val hasGeminiApiKey: Boolean = false,
    val editingMeal: EditMealDraft? = null,
    val inspectingReadOnlyMeal: LoggedMeal? = null,
    val selectedTab: DashboardTab = DashboardTab.TODAY,
    val drinkContainers: List<DrinkContainer> = DrinkContainer.DEFAULT_DRINK_CONTAINERS,
    val selectedDrinkContainerId: String = DefaultDrinkContainerPreset.GLASS.id,
    val wearSyncIndicator: WearDashboardIndicatorState = WearDashboardIndicatorState(),
    val backupBanner: DashboardBackupBannerState = DashboardBackupBannerState(),
) {
    val isTodaySelected: Boolean get() = selectedDate == today
    val canGoPreviousDay: Boolean get() = selectedDate > minDate
    val canGoNextDay: Boolean get() = selectedDate < today
    val selectedDrinkContainer: DrinkContainer
        get() = DrinkContainer.resolveSelected(drinkContainers, selectedDrinkContainerId)

    /**
     * Smart default expansion: slots with logged meals start expanded unless the user manually
     * toggled that slot on the currently selected day; empty slots start collapsed.
     */
    fun isSlotExpanded(slot: MealSlot): Boolean {
        expandedSlotOverrides[slot]?.let { return it }
        return snapshot?.sections?.firstOrNull { it.slot == slot }?.meals?.isNotEmpty() == true
    }
}

/** User intents handled by [DashboardViewModel]. */
sealed interface DashboardIntent {
    data class SelectDate(val date: LocalDate) : DashboardIntent
    data object PreviousDay : DashboardIntent
    data object NextDay : DashboardIntent
    data object JumpToToday : DashboardIntent
    data object PreviousWeek : DashboardIntent
    data object NextWeek : DashboardIntent
    data class ToggleSlotExpanded(val slot: MealSlot) : DashboardIntent
    data class AddWater(val amountMl: Int) : DashboardIntent
    data class SubtractWater(val amountMl: Int) : DashboardIntent
    data class SelectDrinkContainer(val containerId: String) : DashboardIntent
    data object ToggleSpeedDial : DashboardIntent
    data object DismissSpeedDial : DashboardIntent
    data class OpenLogger(
        val mode: LoggerEntryMode,
        val slot: MealSlot? = null,
    ) : DashboardIntent
    data class OpenEditMeal(val meal: LoggedMeal) : DashboardIntent
    data object DismissReadOnlyMealInfo : DashboardIntent
    data object DismissEditMeal : DashboardIntent
    data class UpdateEditGrams(val input: String) : DashboardIntent
    data object ToggleManualMacroOverride : DashboardIntent
    data class UpdateEditCalories(val input: String) : DashboardIntent
    data class UpdateEditProtein(val input: String) : DashboardIntent
    data class UpdateEditCarbs(val input: String) : DashboardIntent
    data class UpdateEditFat(val input: String) : DashboardIntent
    data class UpdateEditSlot(val slot: MealSlot) : DashboardIntent
    data object SaveEditedMeal : DashboardIntent
    data object SaveEditedMealAsTemplate : DashboardIntent
    data object DeleteEditedMeal : DashboardIntent
    data class SelectTab(val tab: DashboardTab) : DashboardIntent
    data class JumpToDateOnToday(val date: LocalDate) : DashboardIntent
    data object DismissBackupErrorBanner : DashboardIntent
    data object SnoozeBackupReminder : DashboardIntent
    data object DisableBackupReminder : DashboardIntent
}

/** One-shot side effects emitted by [DashboardViewModel]. */
sealed interface DashboardEffect {
    data class OpenLogger(
        val mode: LoggerEntryMode,
        val slot: MealSlot?,
        val date: LocalDate,
    ) : DashboardEffect

    data class ShowMessage(
        val message: DashboardMessage,
        val amountMl: Int? = null,
    ) : DashboardEffect
}
