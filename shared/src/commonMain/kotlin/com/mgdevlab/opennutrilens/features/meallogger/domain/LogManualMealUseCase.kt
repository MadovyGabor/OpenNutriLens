package com.mgdevlab.opennutrilens.features.meallogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Validates and persists a single-item manual meal, optionally saving it as a reusable
 * [com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate].
 */
@OptIn(ExperimentalUuidApi::class)
class LogManualMealUseCase(
    private val mealRepository: MealRepository,
    private val saveMealAsTemplateUseCase: SaveMealAsTemplateUseCase,
    private val clock: Clock = Clock.System,
    private val uuidGenerator: () -> String = { Uuid.random().toString() },
    private val healthConnectSyncGateway: HealthConnectSyncGateway? = null,
) {
    suspend operator fun invoke(input: ManualMealInput): OperationResult<LoggedMeal, MealError> {
        val trimmedName = input.name.trim()
        if (trimmedName.isEmpty() || !isValidNonNegative(input.grams, input.caloriesKcal, input.proteinG, input.carbsG, input.fatG)) {
            return OperationResult.Error(MealError.INVALID_INPUT)
        }
        if (input.saveAsTemplate && input.customPortions.isNotEmpty()) {
            if (input.grams <= 0.0) {
                return OperationResult.Error(MealError.INVALID_INPUT)
            }
            val portionsValid = input.customPortions.all { portion ->
                portion.label.trim().isNotEmpty() && portion.grams.isFinite() && portion.grams > 0.0
            }
            if (!portionsValid) {
                return OperationResult.Error(MealError.INVALID_INPUT)
            }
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
            items = emptyList(),
        )

        when (val writeResult = mealRepository.upsertMeal(meal)) {
            is OperationResult.Success -> Unit
            is OperationResult.Error -> return OperationResult.Error(writeResult.error)
        }
        healthConnectSyncGateway?.onMealSaved(meal)

        if (input.saveAsTemplate) {
            saveMealAsTemplateUseCase(
                meal = meal,
                defaultSlot = input.mealSlot,
                isLiquid = input.amountUnit == ManualAmountUnit.MILLILITERS,
                customPortions = input.customPortions,
            )
        }

        return OperationResult.Success(meal)
    }

    private fun isValidNonNegative(vararg values: Double): Boolean =
        values.all { it.isFinite() && it >= 0.0 }
}
