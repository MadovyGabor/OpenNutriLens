package com.mgdevlab.opennutrilens.features.meallogger.presentation

import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroTotals
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualAmountUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.MeasurementUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import com.mgdevlab.opennutrilens.features.meallogger.domain.SizePreset
import kotlinx.datetime.LocalDate

/** State for `FoodSearchScreen` (both normal meal logging and `pickerMode` for templates). */
data class SearchScreenState(
    val query: String = "",
    val activeFilter: SearchFilter = SearchFilter.ALL,
    val isLoading: Boolean = false,
    val isShowingRecentEmptyState: Boolean = true,
    val isShowingPopularFallback: Boolean = false,
    val hasHistory: Boolean = false,
    val hasTemplates: Boolean = false,
    val localResults: List<FoodSearchResult> = emptyList(),
    val lastAddedName: String? = null,
    val sessionAddedCount: Int = 0,
    val isPickerMode: Boolean = false,
)

/** State for `FoodDetailScreen` with flexible units (`g`, `pc`, `ml`, `l`) and size presets. */
data class FoodDetailState(
    val result: FoodSearchResult? = null,
    val selectedUnit: MeasurementUnit = MeasurementUnit.GRAMS,
    val amountInput: String = "100",
    val pieceQuantityInput: String = "1",
    val gramsPerPieceInput: String = "50",
    val selectedPresetId: String? = null,
    val isInvalidAmount: Boolean = false,
    val isSaving: Boolean = false,
    val isPickerMode: Boolean = false,
) {
    /** Computes the total gram weight for the current unit & input fields, or `null` if invalid. */
    fun computedGrams(): Double? {
        val currentResult = result ?: return null
        val density = currentResult.densityGPerMl.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
        val raw = when (selectedUnit) {
            MeasurementUnit.GRAMS -> parsePositiveOrZero(amountInput)
            MeasurementUnit.MILLILITERS -> parsePositiveOrZero(amountInput)?.let { it * density }
            MeasurementUnit.LITERS -> parsePositiveOrZero(amountInput)?.let { it * 1000.0 * density }
            MeasurementUnit.PIECE -> {
                val qty = parsePositiveOrZero(pieceQuantityInput) ?: return null
                val perPiece = parsePositiveOrZero(gramsPerPieceInput) ?: return null
                if (qty <= 0.0 || perPiece <= 0.0) return null
                qty * perPiece
            }
        } ?: return null
        return MacroCalculator.roundOneDecimal(raw)
    }

    /** Returns live scaled [MacroTotals] for the current inputs, or `null` if not computable. */
    fun liveMacros(): MacroTotals? {
        val currentResult = result ?: return null
        val grams = computedGrams() ?: return null
        return currentResult.macrosForGrams(grams)
    }

    private fun parsePositiveOrZero(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
}

/** Inline validation errors for `ManualEntryScreen`. */
enum class ManualValidationError {
    NAME_REQUIRED,
    INVALID_GRAMS,
    INVALID_MACROS,
}

/** State for the clean single-item `ManualEntryScreen`. */
data class ManualEntryState(
    val name: String = "",
    val amountInput: String = "100",
    val amountUnit: ManualAmountUnit = ManualAmountUnit.GRAMS,
    val proteinInput: String = "",
    val carbsInput: String = "",
    val fatInput: String = "",
    val caloriesInput: String = "",
    val isCaloriesManuallyEdited: Boolean = false,
    val saveAsTemplate: Boolean = false,
    val validationError: ManualValidationError? = null,
    val isSaving: Boolean = false,
)

/** State for `TemplatesScreen`. */
data class TemplatesScreenState(
    val query: String = "",
    val templates: List<SavedTemplate> = emptyList(),
    val pendingDeleteTemplate: SavedTemplate? = null,
    val isLoggingUuid: String? = null,
)

/** Single ingredient entry inside `TemplateComposerScreen`. */
data class TemplateComposerIngredient(
    val id: String,
    val name: String,
    val grams: Double,
    val caloriesKcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val isMacroOverridden: Boolean = false,
)

/** Validation errors for the manual ingredient dialog inside `TemplateComposerScreen`. */
enum class ManualIngredientDialogError {
    NAME_REQUIRED,
    INVALID_VALUES,
}

/** Draft state for adding a custom manual ingredient inside `TemplateComposerScreen`. */
data class ManualIngredientDialogDraft(
    val name: String = "",
    val gramsInput: String = "100",
    val proteinInput: String = "",
    val carbsInput: String = "",
    val fatInput: String = "",
    val caloriesInput: String = "",
    val isCaloriesManuallyEdited: Boolean = false,
    val validationError: ManualIngredientDialogError? = null,
)

/** Validation errors for `TemplateComposerScreen`. */
enum class TemplateComposerValidationError {
    NAME_REQUIRED,
    INGREDIENTS_REQUIRED,
}

/** State for `TemplateComposerScreen`. */
data class TemplateComposerState(
    val name: String = "",
    val defaultSlot: MealSlot = MealSlot.LUNCH,
    val ingredients: List<TemplateComposerIngredient> = emptyList(),
    val manualIngredientDraft: ManualIngredientDialogDraft? = null,
    val validationError: TemplateComposerValidationError? = null,
    val isSaving: Boolean = false,
)

/** Immutable MVI state for [MealLoggerViewModel]. */
data class MealLoggerState(
    val targetDate: LocalDate? = null,
    val selectedSlot: MealSlot = MealSlot.BREAKFAST,
    val languageTag: String = "en",
    val search: SearchScreenState = SearchScreenState(),
    val detail: FoodDetailState = FoodDetailState(),
    val manual: ManualEntryState = ManualEntryState(),
    val templates: TemplatesScreenState = TemplatesScreenState(),
    val templateComposer: TemplateComposerState = TemplateComposerState(),
)

/** User intents handled by [MealLoggerViewModel]. */
sealed interface MealLoggerIntent {
    data class StartSession(
        val mode: LoggerEntryMode,
        val slot: MealSlot,
        val date: LocalDate,
        val languageTag: String,
    ) : MealLoggerIntent

    data class SelectSlot(val slot: MealSlot) : MealLoggerIntent
    data class UpdateLanguageTag(val languageTag: String) : MealLoggerIntent

    // Search intents
    data class StartPickerSearch(val languageTag: String) : MealLoggerIntent
    data class UpdateSearchQuery(val query: String) : MealLoggerIntent
    data class SelectSearchFilter(val filter: SearchFilter) : MealLoggerIntent
    data class SelectFoodForDetail(
        val result: FoodSearchResult,
        val pickerMode: Boolean = false,
    ) : MealLoggerIntent
    data object ClearSearchAddedBanner : MealLoggerIntent

    // Food Detail intents
    data class SelectDetailUnit(val unit: MeasurementUnit) : MealLoggerIntent
    data class SelectDetailSizePreset(val preset: SizePreset) : MealLoggerIntent
    data class UpdateDetailAmount(val input: String) : MealLoggerIntent
    data class UpdateDetailPieceQuantity(val input: String) : MealLoggerIntent
    data class StepDetailPieceQuantity(val delta: Int) : MealLoggerIntent
    data class UpdateDetailGramsPerPiece(val input: String) : MealLoggerIntent
    data object ConfirmFoodDetail : MealLoggerIntent

    // Manual Entry intents (single-item)
    data class PrepareManualEntry(
        val slot: MealSlot,
        val date: LocalDate,
        val initialName: String = "",
        val preselectSaveAsTemplate: Boolean = false,
    ) : MealLoggerIntent
    data class UpdateManualName(val name: String) : MealLoggerIntent
    data class UpdateManualAmount(val input: String) : MealLoggerIntent
    data class SelectManualAmountUnit(val unit: ManualAmountUnit) : MealLoggerIntent
    data class UpdateManualProtein(val input: String) : MealLoggerIntent
    data class UpdateManualCarbs(val input: String) : MealLoggerIntent
    data class UpdateManualFat(val input: String) : MealLoggerIntent
    data class UpdateManualCalories(val input: String) : MealLoggerIntent
    data object ToggleSaveAsTemplate : MealLoggerIntent
    data object SubmitManualMeal : MealLoggerIntent

    // Templates intents
    data class UpdateTemplateQuery(val query: String) : MealLoggerIntent
    data class LogTemplate(val template: SavedTemplate) : MealLoggerIntent
    data class RequestDeleteTemplate(val template: SavedTemplate) : MealLoggerIntent
    data object CancelDeleteTemplate : MealLoggerIntent
    data object ConfirmDeleteTemplate : MealLoggerIntent

    // Template Composer intents
    data class StartTemplateComposer(val defaultSlot: MealSlot) : MealLoggerIntent
    data class UpdateComposerName(val name: String) : MealLoggerIntent
    data class SelectComposerSlot(val slot: MealSlot) : MealLoggerIntent
    data class RemoveComposerIngredient(val id: String) : MealLoggerIntent
    data object OpenComposerManualIngredient : MealLoggerIntent
    data object DismissComposerManualIngredient : MealLoggerIntent
    data class UpdateComposerManualIngredientName(val name: String) : MealLoggerIntent
    data class UpdateComposerManualIngredientGrams(val input: String) : MealLoggerIntent
    data class UpdateComposerManualIngredientProtein(val input: String) : MealLoggerIntent
    data class UpdateComposerManualIngredientCarbs(val input: String) : MealLoggerIntent
    data class UpdateComposerManualIngredientFat(val input: String) : MealLoggerIntent
    data class UpdateComposerManualIngredientCalories(val input: String) : MealLoggerIntent
    data object ConfirmComposerManualIngredient : MealLoggerIntent
    data object SubmitTemplateComposer : MealLoggerIntent
}

/** Transient snackbar message keys emitted by [MealLoggerViewModel]. */
enum class MealLoggerMessage {
    MEAL_LOGGED,
    MEAL_AND_TEMPLATE_SAVED,
    TEMPLATE_LOGGED,
    TEMPLATE_CREATED,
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

    data object PopBack : MealLoggerEffect
    data object PopToTemplateComposer : MealLoggerEffect
}
