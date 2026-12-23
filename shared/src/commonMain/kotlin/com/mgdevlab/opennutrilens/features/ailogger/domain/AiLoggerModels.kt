package com.mgdevlab.opennutrilens.features.ailogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.Error
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.features.meals.domain.AiConfidence

/** Single ingredient or hidden-fat line item returned by Gemini structured output. */
data class AiParsedItem(
    val name: String,
    val grams: Double,
    val caloriesKcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val isHiddenFat: Boolean,
)

/** Parsed AI meal analysis result produced by [GeminiMealAnalyzer]. */
data class AiMealAnalysisResult(
    val mealName: String,
    val confidence: AiConfidence,
    val items: List<AiParsedItem>,
    val hiddenFats: List<AiParsedItem>,
    val assumptions: String?,
    val usedModelTier: AiModelTier,
    val usedModelId: String,
)

/**
 * Editable ingredient or hidden-fat row backed by baseline values so proportional gram scaling
 * stays drift-free across repeated edits.
 */
data class AiEditableItem(
    val id: String,
    val name: String,
    val grams: Double,
    val caloriesKcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val baseGrams: Double,
    val baseCaloriesKcal: Double,
    val baseProteinG: Double,
    val baseCarbsG: Double,
    val baseFatG: Double,
    val isHiddenFat: Boolean,
    val isMacroOverridden: Boolean = false,
)

/** Live editable meal breakdown shown on the AI Preview screen. */
data class AiMealDraft(
    val mealName: String,
    val confidence: AiConfidence,
    val assumptions: String?,
    val usedModelTier: AiModelTier,
    val usedModelId: String,
    val items: List<AiEditableItem>,
    val hiddenFats: List<AiEditableItem>,
) {
    val allItems: List<AiEditableItem> get() = items + hiddenFats
    val totalGrams: Double get() = allItems.sumOf { it.grams }
    val totalCaloriesKcal: Double get() = allItems.sumOf { it.caloriesKcal }
    val totalProteinG: Double get() = allItems.sumOf { it.proteinG }
    val totalCarbsG: Double get() = allItems.sumOf { it.carbsG }
    val totalFatG: Double get() = allItems.sumOf { it.fatG }
}

/** Input payload for an initial AI meal analysis request. */
data class AiMealAnalysisRequest(
    val promptText: String?,
    val photoJpegBase64: String?,
    val languageTag: String,
    val modelTier: AiModelTier,
    val modelId: String,
)

/** Input payload for refining an existing [AiMealDraft] with a follow-up correction. */
data class AiMealRefinementRequest(
    val currentDraft: AiMealDraft,
    val refinementInstruction: String,
    val photoJpegBase64: String?,
    val languageTag: String,
    val modelTier: AiModelTier,
    val modelId: String,
)

/** Typed domain errors for AI meal analysis and refinement. */
sealed interface AiLoggerError : Error {
    data object MissingApiKey : AiLoggerError
    data object InvalidApiKey : AiLoggerError
    data object RateLimited : AiLoggerError
    data object OfflineOrNetwork : AiLoggerError
    data object Timeout : AiLoggerError
    data object MalformedResponse : AiLoggerError
    data object EmptyInput : AiLoggerError
    data class ServerError(val statusCode: Int) : AiLoggerError
}
