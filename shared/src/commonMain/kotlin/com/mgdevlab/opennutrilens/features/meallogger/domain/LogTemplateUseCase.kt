package com.mgdevlab.opennutrilens.features.meallogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealItem
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate

/**
 * 1-tap logging of a user-created [SavedTemplate] to [localDate] and [mealSlot].
 */
@OptIn(ExperimentalUuidApi::class)
class LogTemplateUseCase(
    private val mealRepository: MealRepository,
    private val templateRepository: TemplateRepository,
    private val clock: Clock = Clock.System,
    private val uuidGenerator: () -> String = { Uuid.random().toString() },
    private val healthConnectSyncGateway: HealthConnectSyncGateway? = null,
) {
    suspend operator fun invoke(
        template: SavedTemplate,
        localDate: LocalDate,
        mealSlot: MealSlot,
    ): OperationResult<LoggedMeal, MealError> {
        val now = clock.now().toEpochMilliseconds()
        val mealItems = template.items.mapIndexed { index, item ->
            MealItem(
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

        val meal = LoggedMeal(
            uuid = uuidGenerator(),
            localDate = localDate,
            mealSlot = mealSlot,
            name = template.name,
            source = MealSource.TEMPLATE,
            totalGrams = template.totalGrams,
            totalCaloriesKcal = template.totalCaloriesKcal,
            totalProteinG = template.totalProteinG,
            totalCarbsG = template.totalCarbsG,
            totalFatG = template.totalFatG,
            loggedAtEpochMs = now,
            updatedAtEpochMs = now,
            items = mealItems,
        ).withRecomputedTotals()

        when (val writeResult = mealRepository.upsertMeal(meal)) {
            is OperationResult.Success -> Unit
            is OperationResult.Error -> return OperationResult.Error(writeResult.error)
        }
        healthConnectSyncGateway?.onMealSaved(meal)

        templateRepository.markTemplateUsed(template.uuid, now)
        return OperationResult.Success(meal)
    }
}
