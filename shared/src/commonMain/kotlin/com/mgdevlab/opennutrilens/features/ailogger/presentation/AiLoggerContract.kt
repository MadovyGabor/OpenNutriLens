package com.mgdevlab.opennutrilens.features.ailogger.presentation

import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiDraftCalculator
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiLoggerError
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealDraft
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import kotlinx.datetime.LocalDate

enum class AddItemMode {
    INGREDIENT,
    HIDDEN_FAT,
}

enum class AiLoggerMessage {
    MEAL_SAVED,
    MEAL_SAVED_WITH_TEMPLATE,
    SAVE_FAILED,
    CAMERA_UNAVAILABLE,
    PHOTO_PROCESSING_FAILED,
    SPEECH_UNAVAILABLE,
    SPEECH_NO_MATCH,
    INVALID_ITEM_INPUT,
}

data class AiLoggerState(
    val targetDate: LocalDate? = null,
    val selectedSlot: MealSlot = MealSlot.BREAKFAST,
    val languageTag: String = "en",
    val dictationLanguageTag: String? = null,
    val hasApiKey: Boolean = true,
    val attachedPhotoPath: String? = null,
    val promptText: String = "",
    val isAnalyzing: Boolean = false,
    val isRefining: Boolean = false,
    val isReanalyzingWithComplex: Boolean = false,
    val isSaving: Boolean = false,
    val inputError: AiLoggerError? = null,
    val previewError: AiLoggerError? = null,
    val draft: AiMealDraft? = null,
    val refinementInput: String = "",
    val saveAsTemplate: Boolean = false,
    val expandedItemId: String? = null,
    val addingItemMode: AddItemMode? = null,
    val ingredientSearchQuery: String = "",
    val ingredientSearchResults: List<FoodSearchResult> = emptyList(),
    val isManualAddFormVisible: Boolean = false,
    val showDiscardPreviewDialog: Boolean = false,
) {
    val effectiveDictationLanguageTag: String
        get() = dictationLanguageTag ?: languageTag

    val canAnalyze: Boolean
        get() = !isAnalyzing && (attachedPhotoPath != null || promptText.isNotBlank())

    val showReanalyzeWithComplex: Boolean
        get() = draft != null && AiDraftCalculator.shouldShowReanalyzeWithComplex(draft.usedModelTier)

    val canSubmitRefinement: Boolean
        get() = draft != null &&
            !isRefining &&
            !isReanalyzingWithComplex &&
            refinementInput.isNotBlank()

    val canSave: Boolean
        get() = draft != null &&
            !isSaving &&
            !isRefining &&
            !isReanalyzingWithComplex &&
            draft.mealName.trim().isNotEmpty() &&
            draft.allItems.isNotEmpty()

    val isComplexTier: Boolean
        get() = draft?.usedModelTier == AiModelTier.COMPLEX
}

sealed interface AiLoggerIntent {
    data class StartSession(
        val slot: MealSlot,
        val date: LocalDate,
        val languageTag: String,
    ) : AiLoggerIntent

    data class UpdateLanguageTag(val languageTag: String) : AiLoggerIntent
    data class SelectDictationLanguage(val languageTag: String) : AiLoggerIntent
    data class SelectSlot(val slot: MealSlot) : AiLoggerIntent
    data class AttachPhoto(val relativePath: String) : AiLoggerIntent
    data object RemovePhoto : AiLoggerIntent
    data class UpdatePromptText(val text: String) : AiLoggerIntent
    data class AppendDictatedPrompt(val transcript: String) : AiLoggerIntent
    data object Analyze : AiLoggerIntent
    data object RetryAnalysis : AiLoggerIntent
    data object OpenAiSettings : AiLoggerIntent
    data object DiscardSession : AiLoggerIntent

    data class UpdateMealName(val name: String) : AiLoggerIntent
    data class UpdateItemGrams(val itemId: String, val rawGrams: String) : AiLoggerIntent
    data class ToggleItemMacroOverrideExpanded(val itemId: String) : AiLoggerIntent
    data class UpdateItemManualMacros(
        val itemId: String,
        val calories: Double,
        val protein: Double,
        val carbs: Double,
        val fat: Double,
    ) : AiLoggerIntent
    data class ResetItemMacroOverride(val itemId: String) : AiLoggerIntent
    data class DeleteItem(val itemId: String) : AiLoggerIntent
    data class OpenAddItem(val isHiddenFat: Boolean) : AiLoggerIntent
    data object DismissAddItem : AiLoggerIntent
    data class UpdateIngredientSearchQuery(val query: String) : AiLoggerIntent
    data class AddIngredientFromSearch(val result: FoodSearchResult, val grams: Double) : AiLoggerIntent
    data object ShowManualAddForm : AiLoggerIntent
    data object HideManualAddForm : AiLoggerIntent
    data class ConfirmAddItem(
        val name: String,
        val grams: Double,
        val calories: Double?,
        val protein: Double,
        val carbs: Double,
        val fat: Double,
        val isHiddenFat: Boolean,
    ) : AiLoggerIntent

    data class UpdateRefinementInput(val text: String) : AiLoggerIntent
    data class AppendDictatedRefinement(val transcript: String) : AiLoggerIntent
    data object SubmitRefinement : AiLoggerIntent
    data object ReanalyzeWithComplex : AiLoggerIntent
    data object ToggleSaveAsTemplate : AiLoggerIntent
    data object SaveMeal : AiLoggerIntent
    data object RequestLeavePreview : AiLoggerIntent
    data object DismissLeavePreview : AiLoggerIntent
    data object ConfirmLeavePreview : AiLoggerIntent
}

sealed interface AiLoggerEffect {
    data object NavigateToPreview : AiLoggerEffect
    data object NavigateToAiSettings : AiLoggerEffect
    data object PopPreview : AiLoggerEffect
    data object PopToDashboard : AiLoggerEffect
    data class ShowMessage(
        val message: AiLoggerMessage,
        val mealName: String? = null,
        val caloriesKcal: Int? = null,
    ) : AiLoggerEffect
}
