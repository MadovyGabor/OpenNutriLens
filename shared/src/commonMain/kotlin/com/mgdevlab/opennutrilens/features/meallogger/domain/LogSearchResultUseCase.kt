package com.mgdevlab.opennutrilens.features.meallogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealItem
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate

/**
 * Scales a chosen [FoodSearchResult] to [grams] and persists it as a [LoggedMeal].
 */
@OptIn(ExperimentalUuidApi::class)
class LogSearchResultUseCase(
    private val mealRepository: MealRepository,
    private val templateRepository: TemplateRepository,
    private val clock: Clock = Clock.System,
    private val uuidGenerator: () -> String = { Uuid.random().toString() },
    private val healthConnectSyncGateway: HealthConnectSyncGateway? = null,
) {
    suspend operator fun invoke(
        result: FoodSearchResult,
        grams: Double,
        localDate: LocalDate,
        mealSlot: MealSlot,
    ): OperationResult<LoggedMeal, MealError> {
        if (!grams.isFinite() || grams < 0.0) {
            return OperationResult.Error(MealError.INVALID_INPUT)
        }

        val now = clock.now().toEpochMilliseconds()
        val safeGrams = MacroCalculator.roundOneDecimal(grams)
        val scaled = result.macrosForGrams(safeGrams)

        val source = when (result.source) {
            FoodSearchSource.TEMPLATE -> MealSource.TEMPLATE
            FoodSearchSource.CACHED_BARCODE,
            FoodSearchSource.ONLINE_OPEN_FOOD_FACTS,
            -> MealSource.BARCODE
            FoodSearchSource.HISTORY -> MealSource.MANUAL
            FoodSearchSource.BASE_FOOD -> MealSource.MANUAL
        }

        val items: List<MealItem> = when (result.source) {
            FoodSearchSource.TEMPLATE -> {
                val template = result.template
                if (template != null && template.items.isNotEmpty()) {
                    val baseGrams = template.totalGrams
                    template.items.mapIndexed { index, item ->
                        MealItem(
                            uuid = uuidGenerator(),
                            name = item.name,
                            grams = MacroCalculator.scaleByRatio(item.grams, baseGrams, safeGrams),
                            caloriesKcal = MacroCalculator.scaleByRatio(item.caloriesKcal, baseGrams, safeGrams),
                            proteinG = MacroCalculator.scaleByRatio(item.proteinG, baseGrams, safeGrams),
                            carbsG = MacroCalculator.scaleByRatio(item.carbsG, baseGrams, safeGrams),
                            fatG = MacroCalculator.scaleByRatio(item.fatG, baseGrams, safeGrams),
                            isHiddenFat = item.isHiddenFat,
                            isMacroOverridden = item.isMacroOverridden,
                            sortOrder = index,
                        )
                    }
                } else {
                    emptyList()
                }
            }

            FoodSearchSource.HISTORY -> {
                val historyMeal = result.historyMeal
                if (historyMeal != null && historyMeal.items.isNotEmpty()) {
                    val baseGrams = historyMeal.totalGrams
                    historyMeal.items.mapIndexed { index, item ->
                        MealItem(
                            uuid = uuidGenerator(),
                            name = item.name,
                            grams = MacroCalculator.scaleByRatio(item.grams, baseGrams, safeGrams),
                            caloriesKcal = MacroCalculator.scaleByRatio(item.caloriesKcal, baseGrams, safeGrams),
                            proteinG = MacroCalculator.scaleByRatio(item.proteinG, baseGrams, safeGrams),
                            carbsG = MacroCalculator.scaleByRatio(item.carbsG, baseGrams, safeGrams),
                            fatG = MacroCalculator.scaleByRatio(item.fatG, baseGrams, safeGrams),
                            isHiddenFat = item.isHiddenFat,
                            isMacroOverridden = item.isMacroOverridden,
                            sortOrder = index,
                        )
                    }
                } else {
                    emptyList()
                }
            }

            FoodSearchSource.BASE_FOOD,
            FoodSearchSource.CACHED_BARCODE,
            FoodSearchSource.ONLINE_OPEN_FOOD_FACTS,
            -> emptyList()
        }

        val meal = LoggedMeal(
            uuid = uuidGenerator(),
            localDate = localDate,
            mealSlot = mealSlot,
            name = result.title,
            source = source,
            totalGrams = scaled.grams,
            totalCaloriesKcal = scaled.caloriesKcal,
            totalProteinG = scaled.proteinG,
            totalCarbsG = scaled.carbsG,
            totalFatG = scaled.fatG,
            loggedAtEpochMs = now,
            updatedAtEpochMs = now,
            items = items,
        ).withRecomputedTotals()

        when (val writeResult = mealRepository.upsertMeal(meal)) {
            is OperationResult.Success -> Unit
            is OperationResult.Error -> return OperationResult.Error(writeResult.error)
        }
        healthConnectSyncGateway?.onMealSaved(meal)

        if (result.source == FoodSearchSource.TEMPLATE) {
            val templateUuid = result.templateUuid ?: result.template?.uuid
            if (!templateUuid.isNullOrBlank()) {
                templateRepository.markTemplateUsed(templateUuid, now)
            }
        }

        return OperationResult.Success(meal)
    }
}
