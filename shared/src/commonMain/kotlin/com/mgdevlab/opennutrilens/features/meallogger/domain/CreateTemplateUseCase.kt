package com.mgdevlab.opennutrilens.features.meallogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateItem
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Validates and persists a composite multi-ingredient [SavedTemplate] created in `TemplateComposerScreen`.
 */
@OptIn(ExperimentalUuidApi::class)
class CreateTemplateUseCase(
    private val templateRepository: TemplateRepository,
    private val clock: Clock = Clock.System,
    private val uuidGenerator: () -> String = { Uuid.random().toString() },
) {
    suspend operator fun invoke(input: CreateTemplateInput): OperationResult<SavedTemplate, MealError> {
        val trimmedName = input.name.trim()
        if (trimmedName.isEmpty() || input.ingredients.isEmpty()) {
            return OperationResult.Error(MealError.INVALID_INPUT)
        }

        val templateItems = input.ingredients.mapIndexed { index, ing ->
            val ingName = ing.name.trim()
            if (ingName.isEmpty() ||
                !isValidNonNegative(ing.grams, ing.caloriesKcal, ing.proteinG, ing.carbsG, ing.fatG)
            ) {
                return OperationResult.Error(MealError.INVALID_INPUT)
            }
            TemplateItem(
                uuid = uuidGenerator(),
                name = ingName,
                grams = MacroCalculator.roundOneDecimal(ing.grams),
                caloriesKcal = MacroCalculator.roundOneDecimal(ing.caloriesKcal),
                proteinG = MacroCalculator.roundOneDecimal(ing.proteinG),
                carbsG = MacroCalculator.roundOneDecimal(ing.carbsG),
                fatG = MacroCalculator.roundOneDecimal(ing.fatG),
                isHiddenFat = false,
                isMacroOverridden = ing.isMacroOverridden,
                sortOrder = index,
            )
        }

        val now = clock.now().toEpochMilliseconds()
        val template = SavedTemplate(
            uuid = uuidGenerator(),
            name = trimmedName,
            defaultMealSlot = input.defaultMealSlot,
            totalGrams = 0.0,
            totalCaloriesKcal = 0.0,
            totalProteinG = 0.0,
            totalCarbsG = 0.0,
            totalFatG = 0.0,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            lastUsedAtEpochMs = null,
            items = templateItems,
        ).withRecomputedTotals()

        return when (val result = templateRepository.upsertTemplate(template)) {
            is OperationResult.Success -> OperationResult.Success(template)
            is OperationResult.Error -> OperationResult.Error(result.error)
        }
    }

    private fun isValidNonNegative(vararg values: Double): Boolean =
        values.all { it.isFinite() && it >= 0.0 }
}
