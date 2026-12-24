package com.mgdevlab.opennutrilens.features.ailogger.domain

import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator

/**
 * Pure Kotlin calculator handling draft creation, drift-free proportional gram scaling, manual
 * macro overrides, and model escalation visibility rules.
 */
object AiDraftCalculator {

    fun fromAnalysisResult(
        result: AiMealAnalysisResult,
        idGenerator: () -> String,
    ): AiMealDraft = AiMealDraft(
        mealName = result.mealName.trim(),
        confidence = result.confidence,
        assumptions = result.assumptions?.trim()?.ifEmpty { null },
        usedModelTier = result.usedModelTier,
        usedModelId = result.usedModelId,
        items = result.items.map { it.toEditableItem(idGenerator(), isHiddenFat = false) },
        hiddenFats = result.hiddenFats.map { it.toEditableItem(idGenerator(), isHiddenFat = true) },
    )

    fun scaleItemGrams(item: AiEditableItem, newGrams: Double): AiEditableItem {
        val clampedGrams = MacroCalculator.roundOneDecimal(newGrams.coerceAtLeast(0.0))
        if (item.isMacroOverridden || item.baseGrams <= 0.0) {
            return item.copy(grams = clampedGrams)
        }
        return item.copy(
            grams = clampedGrams,
            caloriesKcal = MacroCalculator.scaleByRatio(item.baseCaloriesKcal, item.baseGrams, clampedGrams),
            proteinG = MacroCalculator.scaleByRatio(item.baseProteinG, item.baseGrams, clampedGrams),
            carbsG = MacroCalculator.scaleByRatio(item.baseCarbsG, item.baseGrams, clampedGrams),
            fatG = MacroCalculator.scaleByRatio(item.baseFatG, item.baseGrams, clampedGrams),
        )
    }

    fun overrideItemMacros(
        item: AiEditableItem,
        caloriesKcal: Double,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
    ): AiEditableItem = item.copy(
        caloriesKcal = MacroCalculator.roundOneDecimal(caloriesKcal.coerceAtLeast(0.0)),
        proteinG = MacroCalculator.roundOneDecimal(proteinG.coerceAtLeast(0.0)),
        carbsG = MacroCalculator.roundOneDecimal(carbsG.coerceAtLeast(0.0)),
        fatG = MacroCalculator.roundOneDecimal(fatG.coerceAtLeast(0.0)),
        isMacroOverridden = true,
    )

    fun resetItemMacroOverride(item: AiEditableItem): AiEditableItem {
        val reset = item.copy(isMacroOverridden = false)
        return scaleItemGrams(reset, item.grams)
    }

    fun shouldShowReanalyzeWithComplex(usedModelTier: AiModelTier): Boolean =
        usedModelTier != AiModelTier.COMPLEX

    fun createEmptyManualItem(
        id: String,
        name: String,
        grams: Double,
        caloriesKcal: Double?,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        isHiddenFat: Boolean,
    ): AiEditableItem {
        val safeGrams = MacroCalculator.roundOneDecimal(grams.coerceAtLeast(0.0))
        val safeP = MacroCalculator.roundOneDecimal(proteinG.coerceAtLeast(0.0))
        val safeC = MacroCalculator.roundOneDecimal(carbsG.coerceAtLeast(0.0))
        val safeF = MacroCalculator.roundOneDecimal(fatG.coerceAtLeast(0.0))
        val safeKcal = if (caloriesKcal != null && caloriesKcal.isFinite() && caloriesKcal >= 0.0) {
            MacroCalculator.roundOneDecimal(caloriesKcal)
        } else {
            MacroCalculator.autoCaloriesKcal(safeP, safeC, safeF)
        }
        return AiEditableItem(
            id = id,
            name = name.trim(),
            grams = safeGrams,
            caloriesKcal = safeKcal,
            proteinG = safeP,
            carbsG = safeC,
            fatG = safeF,
            baseGrams = safeGrams,
            baseCaloriesKcal = safeKcal,
            baseProteinG = safeP,
            baseCarbsG = safeC,
            baseFatG = safeF,
            isHiddenFat = isHiddenFat,
            isMacroOverridden = false,
        )
    }

    private fun AiParsedItem.toEditableItem(id: String, isHiddenFat: Boolean): AiEditableItem {
        val safeGrams = MacroCalculator.roundOneDecimal(grams.coerceAtLeast(0.0))
        val safeKcal = MacroCalculator.roundOneDecimal(caloriesKcal.coerceAtLeast(0.0))
        val safeP = MacroCalculator.roundOneDecimal(proteinG.coerceAtLeast(0.0))
        val safeC = MacroCalculator.roundOneDecimal(carbsG.coerceAtLeast(0.0))
        val safeF = MacroCalculator.roundOneDecimal(fatG.coerceAtLeast(0.0))
        return AiEditableItem(
            id = id,
            name = name.trim(),
            grams = safeGrams,
            caloriesKcal = safeKcal,
            proteinG = safeP,
            carbsG = safeC,
            fatG = safeF,
            baseGrams = safeGrams,
            baseCaloriesKcal = safeKcal,
            baseProteinG = safeP,
            baseCarbsG = safeC,
            baseFatG = safeF,
            isHiddenFat = isHiddenFat,
            isMacroOverridden = false,
        )
    }
}
