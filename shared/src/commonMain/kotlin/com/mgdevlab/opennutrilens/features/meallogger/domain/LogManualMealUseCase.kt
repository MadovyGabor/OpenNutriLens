package com.mgdevlab.opennutrilens.features.meallogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealItem
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Validates and persists a single-item or composite multi-ingredient manual meal,
 * optionally saving it as a reusable [SavedTemplate].
 */
@OptIn(ExperimentalUuidApi::class)
class LogManualMealUseCase(
    private val mealRepository: MealRepository,
    private val saveMealAsTemplateUseCase: SaveMealAsTemplateUseCase,
    private val clock: Clock = Clock.System,
    private val uuidGenerator: () -> String = { Uuid.random().toString() },
) {
    suspend operator fun invoke(input: ManualMealInput): OperationResult<LoggedMeal, MealError> {
        val trimmedName = input.name.trim()
        if (trimmedName.isEmpty()) {
            return OperationResult.Error(MealError.INVALID_INPUT)
        }

        val mealItems = if (input.ingredients.isNotEmpty()) {
            input.ingredients.mapIndexed { index, ing ->
                val ingName = ing.name.trim()
                if (ingName.isEmpty() || !isValidNonNegative(ing.grams, ing.caloriesKcal, ing.proteinG, ing.carbsG, ing.fatG)) {
                    return OperationResult.Error(MealError.INVALID_INPUT)
                }
                MealItem(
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
        } else {
            if (!isValidNonNegative(input.grams, input.caloriesKcal, input.proteinG, input.carbsG, input.fatG)) {
                return OperationResult.Error(MealError.INVALID_INPUT)
            }
            emptyList()
        }

        val now = clock.now().toEpochMilliseconds()
        val meal = LoggedMeal(
            uuid = uuidGenerator(),
            localDate = input.localDate,
            mealSlot = input.mealSlot,
            name = trimmedName,
            source = MealSource.MANUAL,
            totalGrams = MacroCalculator.roundOneDecimal(input.grams),
            totalCaloriesKcal = MacroCalculator.roundOneDecimal(input.caloriesKcal),
            totalProteinG = MacroCalculator.roundOneDecimal(input.proteinG),
            totalCarbsG = MacroCalculator.roundOneDecimal(input.carbsG),
            totalFatG = MacroCalculator.roundOneDecimal(input.fatG),
            loggedAtEpochMs = now,
            updatedAtEpochMs = now,
            items = mealItems,
        ).withRecomputedTotals()

        when (val writeResult = mealRepository.upsertMeal(meal)) {
            is OperationResult.Success -> Unit
            is OperationResult.Error -> return OperationResult.Error(writeResult.error)
        }

        if (input.saveAsTemplate) {
            saveMealAsTemplateUseCase(meal = meal, defaultSlot = input.mealSlot)
        }

        return OperationResult.Success(meal)
    }

    private fun isValidNonNegative(vararg values: Double): Boolean =
        values.all { it.isFinite() && it >= 0.0 }
}
