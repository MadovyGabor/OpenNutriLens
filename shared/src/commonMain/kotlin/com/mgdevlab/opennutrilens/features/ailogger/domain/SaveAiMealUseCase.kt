package com.mgdevlab.opennutrilens.features.ailogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.meallogger.domain.SaveMealAsTemplateUseCase
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealItem
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate

/** Outcome returned by [SaveAiMealUseCase] so UI can report whether a template was also created. */
data class SaveAiMealResult(
    val meal: LoggedMeal,
    val savedTemplate: Boolean,
)

/**
 * Persists an edited [AiMealDraft] as a [LoggedMeal] (`AI_PHOTO` or `AI_VOICE`) and optionally
 * saves it as a reusable 1-tap template.
 */
@OptIn(ExperimentalUuidApi::class)
class SaveAiMealUseCase(
    private val mealRepository: MealRepository,
    private val saveMealAsTemplateUseCase: SaveMealAsTemplateUseCase,
    private val clock: Clock = Clock.System,
    private val uuidGenerator: () -> String = { Uuid.random().toString() },
    private val healthConnectSyncGateway: HealthConnectSyncGateway? = null,
) {
    suspend operator fun invoke(
        draft: AiMealDraft,
        slot: MealSlot,
        date: LocalDate,
        photoRelativePath: String?,
        saveAsTemplate: Boolean,
    ): OperationResult<SaveAiMealResult, MealError> {
        val trimmedName = draft.mealName.trim()
        if (trimmedName.isEmpty() || draft.allItems.isEmpty()) {
            return OperationResult.Error(MealError.INVALID_INPUT)
        }

        val now = clock.now().toEpochMilliseconds()
        val regularItems = draft.items.mapIndexed { index, item ->
            item.toMealItem(uuid = uuidGenerator(), isHiddenFat = false, sortOrder = index)
        }
        val hiddenFatItems = draft.hiddenFats.mapIndexed { index, item ->
            item.toMealItem(
                uuid = uuidGenerator(),
                isHiddenFat = true,
                sortOrder = regularItems.size + index,
            )
        }

        val cleanedPhoto = photoRelativePath?.trim()?.ifEmpty { null }
        val meal = LoggedMeal(
            uuid = uuidGenerator(),
            localDate = date,
            mealSlot = slot,
            name = trimmedName,
            source = if (cleanedPhoto != null) MealSource.AI_PHOTO else MealSource.AI_VOICE,
            totalGrams = 0.0,
            totalCaloriesKcal = 0.0,
            totalProteinG = 0.0,
            totalCarbsG = 0.0,
            totalFatG = 0.0,
            aiConfidence = draft.confidence,
            photoUri = cleanedPhoto,
            loggedAtEpochMs = now,
            updatedAtEpochMs = now,
            items = regularItems + hiddenFatItems,
        ).withRecomputedTotals()

        when (val saveResult = mealRepository.upsertMeal(meal)) {
            is OperationResult.Success -> Unit
            is OperationResult.Error -> return OperationResult.Error(saveResult.error)
        }
        healthConnectSyncGateway?.onMealSaved(meal)

        val savedTemplate = if (saveAsTemplate) {
            saveMealAsTemplateUseCase(meal = meal, defaultSlot = slot) is OperationResult.Success
        } else {
            false
        }

        return OperationResult.Success(
            SaveAiMealResult(
                meal = meal,
                savedTemplate = savedTemplate,
            ),
        )
    }

    private fun AiEditableItem.toMealItem(
        uuid: String,
        isHiddenFat: Boolean,
        sortOrder: Int,
    ): MealItem = MealItem(
        uuid = uuid,
        name = name.trim(),
        grams = grams,
        caloriesKcal = caloriesKcal,
        proteinG = proteinG,
        carbsG = carbsG,
        fatG = fatG,
        isHiddenFat = isHiddenFat,
        isMacroOverridden = isMacroOverridden,
        sortOrder = sortOrder,
    )
}
