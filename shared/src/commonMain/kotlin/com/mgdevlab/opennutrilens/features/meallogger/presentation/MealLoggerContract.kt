package com.mgdevlab.opennutrilens.features.meallogger.presentation

import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.PortionOption
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import kotlinx.datetime.LocalDate

/** Which focused bottom sheet is currently active. */
enum class ActiveLoggerSheet {
    SEARCH,
    MANUAL,
    TEMPLATES,
    COMING_SOON_AI,
    COMING_SOON_BARCODE,
}

/** Inline portion selection draft for an expanded search result row. */
data class ExpandedPortionDraft(
    val resultId: String,
    val selectedOptionId: String?,
    val gramsInput: String,
    val isInvalidGrams: Boolean = false,
)

/** State for the dedicated Search bottom sheet. */
data class SearchSheetState(
    val query: String = "",
    val activeFilter: SearchFilter = SearchFilter.ALL,
    val isLoading: Boolean = false,
    val isShowingRecentEmptyState: Boolean = true,
    val localResults: List<FoodSearchResult> = emptyList(),
    val expandedPortion: ExpandedPortionDraft? = null,
    val isAddingItem: Boolean = false,
    val lastAddedName: String? = null,
    val sessionAddedCount: Int = 0,
)

/** Inline validation errors for `ManualMealSheet`. */
enum class ManualValidationError {
    NAME_REQUIRED,
    INVALID_GRAMS,
    INVALID_MACROS,
    INVALID_INGREDIENTS,
}

/** Single ingredient draft row inside `ManualMealSheet`. */
data class IngredientDraftRow(
    val id: String,
    val name: String = "",
    val gramsInput: String = "",
    val proteinInput: String = "",
    val carbsInput: String = "",
    val fatInput: String = "",
    val caloriesInput: String = "",
    val isCaloriesManuallyEdited: Boolean = false,
)

/** State for the dedicated Manual entry bottom sheet. */
data class ManualSheetState(
    val name: String = "",
    val gramsInput: String = "100",
    val proteinInput: String = "",
    val carbsInput: String = "",
    val fatInput: String = "",
    val caloriesInput: String = "",
    val isCaloriesManuallyEdited: Boolean = false,
    val isIngredientsExpanded: Boolean = false,
    val ingredients: List<IngredientDraftRow> = emptyList(),
    val saveAsTemplate: Boolean = false,
    val validationError: ManualValidationError? = null,
    val isSaving: Boolean = false,
)

/** State for the dedicated My Templates bottom sheet. */
data class TemplatesSheetState(
    val query: String = "",
    val templates: List<SavedTemplate> = emptyList(),
    val pendingDeleteTemplate: SavedTemplate? = null,
    val isLoggingUuid: String? = null,
)

/** Immutable MVI state for [MealLoggerViewModel]. */
data class MealLoggerState(
    val activeSheet: ActiveLoggerSheet? = null,
    val targetDate: LocalDate? = null,
    val selectedSlot: MealSlot = MealSlot.BREAKFAST,
    val languageTag: String = "en",
    val search: SearchSheetState = SearchSheetState(),
    val manual: ManualSheetState = ManualSheetState(),
    val templates: TemplatesSheetState = TemplatesSheetState(),
)

/** User intents handled by [MealLoggerViewModel]. */
sealed interface MealLoggerIntent {
    data class Open(
        val mode: LoggerEntryMode,
        val slot: MealSlot,
        val date: LocalDate,
        val languageTag: String,
    ) : MealLoggerIntent

    data object Dismiss : MealLoggerIntent
    data class SelectSlot(val slot: MealSlot) : MealLoggerIntent
    data class UpdateLanguageTag(val languageTag: String) : MealLoggerIntent

    // Search intents
    data class UpdateSearchQuery(val query: String) : MealLoggerIntent
    data class SelectSearchFilter(val filter: SearchFilter) : MealLoggerIntent
    data class ToggleSearchResultExpanded(val result: FoodSearchResult) : MealLoggerIntent
    data class SelectPortionOption(val option: PortionOption) : MealLoggerIntent
    data class UpdatePortionGrams(val input: String) : MealLoggerIntent
    data object AddExpandedSearchResult : MealLoggerIntent
    data object ClearSearchAddedBanner : MealLoggerIntent
    data object SwitchToManualFromSearch : MealLoggerIntent

    // Manual intents
    data class UpdateManualName(val name: String) : MealLoggerIntent
    data class UpdateManualGrams(val input: String) : MealLoggerIntent
    data class UpdateManualProtein(val input: String) : MealLoggerIntent
    data class UpdateManualCarbs(val input: String) : MealLoggerIntent
    data class UpdateManualFat(val input: String) : MealLoggerIntent
    data class UpdateManualCalories(val input: String) : MealLoggerIntent
    data object ToggleIngredientsExpanded : MealLoggerIntent
    data object AddIngredientRow : MealLoggerIntent
    data class RemoveIngredientRow(val id: String) : MealLoggerIntent
    data class UpdateIngredientName(val id: String, val name: String) : MealLoggerIntent
    data class UpdateIngredientGrams(val id: String, val input: String) : MealLoggerIntent
    data class UpdateIngredientProtein(val id: String, val input: String) : MealLoggerIntent
    data class UpdateIngredientCarbs(val id: String, val input: String) : MealLoggerIntent
    data class UpdateIngredientFat(val id: String, val input: String) : MealLoggerIntent
    data class UpdateIngredientCalories(val id: String, val input: String) : MealLoggerIntent
    data object ToggleSaveAsTemplate : MealLoggerIntent
    data object SubmitManualMeal : MealLoggerIntent

    // Templates intents
    data class UpdateTemplateQuery(val query: String) : MealLoggerIntent
    data class LogTemplate(val template: SavedTemplate) : MealLoggerIntent
    data class RequestDeleteTemplate(val template: SavedTemplate) : MealLoggerIntent
    data object CancelDeleteTemplate : MealLoggerIntent
    data object ConfirmDeleteTemplate : MealLoggerIntent
    data object SwitchToManualWithTemplateEnabled : MealLoggerIntent
}

/** Transient snackbar message keys emitted by [MealLoggerViewModel]. */
enum class MealLoggerMessage {
    MEAL_LOGGED,
    MEAL_AND_TEMPLATE_SAVED,
    TEMPLATE_LOGGED,
    TEMPLATE_DELETED,
    SAVE_FAILED,
    DELETE_FAILED,
}

/** One-shot side effects emitted by [MealLoggerViewModel]. */
sealed interface MealLoggerEffect {
    data class ShowMessage(
        val message: MealLoggerMessage,
        val mealName: String? = null,
    ) : MealLoggerEffect
}
