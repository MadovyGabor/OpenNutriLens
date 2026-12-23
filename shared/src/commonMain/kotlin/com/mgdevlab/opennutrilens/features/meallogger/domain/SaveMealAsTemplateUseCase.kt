package com.mgdevlab.opennutrilens.features.meallogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateItem
import com.mgdevlab.opennutrilens.features.meals.domain.TemplatePortion
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Converts a [LoggedMeal] (from `EditMealSheet` or `ManualMealSheet`) into a reusable
 * 1-tap [SavedTemplate] and persists it via [TemplateRepository].
 */
@OptIn(ExperimentalUuidApi::class)
class SaveMealAsTemplateUseCase(
    private val templateRepository: TemplateRepository,
    private val clock: Clock = Clock.System,
    private val uuidGenerator: () -> String = { Uuid.random().toString() },
) {
    suspend operator fun invoke(
        meal: LoggedMeal,
        defaultSlot: MealSlot = meal.mealSlot,
        isLiquid: Boolean = false,
        customPortions: List<ManualCustomPortionInput> = emptyList(),
    ): OperationResult<SavedTemplate, MealError> {
        val trimmedName = meal.name.trim()
        if (trimmedName.isEmpty()) {
            return OperationResult.Error(MealError.INVALID_INPUT)
        }

        val now = clock.now().toEpochMilliseconds()
        val templateItems = meal.items.mapIndexed { index, item ->
            TemplateItem(
                uuid = uuidGenerator(),
                name = item.name,
                grams = item.grams,
                caloriesKcal = item.caloriesKcal,
                proteinG = item.proteinG,
                carbsG = item.carbsG,
                fatG = item.fatG,
                isHiddenFat = item.isHiddenFat,
                isMacroOverridden = item.isMacroOverridden,
                sortOrder = index,
            )
        }
        val templatePortions = customPortions
            .filter { it.label.trim().isNotEmpty() && it.grams.isFinite() && it.grams > 0.0 }
            .mapIndexed { index, portion ->
                TemplatePortion(
                    uuid = uuidGenerator(),
                    label = portion.label.trim(),
                    grams = MacroCalculator.roundOneDecimal(portion.grams),
                    sortOrder = index,
                )
            }

        val template = SavedTemplate(
            uuid = uuidGenerator(),
            name = trimmedName,
            defaultMealSlot = defaultSlot,
            totalGrams = meal.totalGrams,
            totalCaloriesKcal = meal.totalCaloriesKcal,
            totalProteinG = meal.totalProteinG,
            totalCarbsG = meal.totalCarbsG,
            totalFatG = meal.totalFatG,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            lastUsedAtEpochMs = null,
            isLiquid = isLiquid,
            items = templateItems,
            portions = templatePortions,
        ).withRecomputedTotals()

        return when (val result = templateRepository.upsertTemplate(template)) {
            is OperationResult.Success -> OperationResult.Success(template)
            is OperationResult.Error -> OperationResult.Error(result.error)
        }
    }
}
