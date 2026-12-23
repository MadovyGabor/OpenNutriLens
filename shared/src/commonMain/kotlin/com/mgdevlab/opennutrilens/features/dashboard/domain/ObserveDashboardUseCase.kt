package com.mgdevlab.opennutrilens.features.dashboard.domain

import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

/**
 * Combines daily goals, logged meals, and water intake for a given [LocalDate] into a reactive
 * [DashboardSnapshot].
 */
class ObserveDashboardUseCase(
    private val profileRepository: ProfileRepository,
    private val mealRepository: MealRepository,
    private val waterRepository: WaterRepository,
) {
    operator fun invoke(date: LocalDate): Flow<DashboardSnapshot> = combine(
        profileRepository.observeDailyGoal(date),
        mealRepository.observeMealsForDate(date),
        waterRepository.observeWaterLogsForDate(date),
    ) { goals, meals, waterLogs ->
        val totalCalories = meals.sumOf { it.totalCaloriesKcal }
        val totalProtein = meals.sumOf { it.totalProteinG }
        val totalCarbs = meals.sumOf { it.totalCarbsG }
        val totalFat = meals.sumOf { it.totalFatG }

        val targetCalories = (goals?.caloriesKcal ?: DEFAULT_CALORIES_KCAL).toDouble()
        val targetProtein = (goals?.proteinG ?: DEFAULT_PROTEIN_G).toDouble()
        val targetCarbs = (goals?.carbsG ?: DEFAULT_CARBS_G).toDouble()
        val targetFat = (goals?.fatG ?: DEFAULT_FAT_G).toDouble()
        val targetWaterMl = goals?.waterGoalMl ?: DEFAULT_WATER_GOAL_ML

        val totalWaterMl = waterLogs.sumOf { it.amountMl }
        val editableWaterMl = waterLogs.filterNot { it.isReadOnly }.sumOf { it.amountMl }

        val mealsBySlot = meals.groupBy { it.mealSlot }
        val sections = FIXED_SLOT_ORDER.map { slot ->
            val slotMeals = mealsBySlot[slot].orEmpty()
            MealSlotSection(
                slot = slot,
                meals = slotMeals,
                totalCaloriesKcal = slotMeals.sumOf { it.totalCaloriesKcal },
                totalProteinG = slotMeals.sumOf { it.totalProteinG },
                totalCarbsG = slotMeals.sumOf { it.totalCarbsG },
                totalFatG = slotMeals.sumOf { it.totalFatG },
            )
        }

        DashboardSnapshot(
            date = date,
            summary = DailySummary(
                calories = MacroProgress(
                    consumed = totalCalories,
                    target = targetCalories,
                    status = computeGoalStatus(totalCalories, targetCalories),
                ),
                protein = MacroProgress(
                    consumed = totalProtein,
                    target = targetProtein,
                    status = computeGoalStatus(totalProtein, targetProtein),
                ),
                carbs = MacroProgress(
                    consumed = totalCarbs,
                    target = targetCarbs,
                    status = computeGoalStatus(totalCarbs, targetCarbs),
                ),
                fat = MacroProgress(
                    consumed = totalFat,
                    target = targetFat,
                    status = computeGoalStatus(totalFat, targetFat),
                ),
                hydration = HydrationSummary(
                    consumedMl = totalWaterMl,
                    editableConsumedMl = editableWaterMl,
                    goalMl = targetWaterMl,
                ),
                hasDailyGoals = goals != null,
            ),
            sections = sections,
            waterLogs = waterLogs,
        )
    }

    companion object {
        const val DEFAULT_CALORIES_KCAL = 2000
        const val DEFAULT_PROTEIN_G = 150
        const val DEFAULT_CARBS_G = 200
        const val DEFAULT_FAT_G = 65
        const val DEFAULT_WATER_GOAL_ML = 2500

        const val ACHIEVED_MIN_RATIO = 0.90
        const val ACHIEVED_MAX_RATIO = 1.10

        val FIXED_SLOT_ORDER: List<MealSlot> = listOf(
            MealSlot.BREAKFAST,
            MealSlot.LUNCH,
            MealSlot.SNACK,
            MealSlot.DINNER,
        )

        /**
         * Classifies [consumed] against [target] into [GoalStatus.IN_PROGRESS] (<90%),
         * [GoalStatus.ACHIEVED] (90%..110%), or [GoalStatus.EXCEEDED] (>110%).
         */
        fun computeGoalStatus(consumed: Double, target: Double): GoalStatus {
            if (target <= 0.0 || consumed <= 0.0) return GoalStatus.IN_PROGRESS
            val ratio = consumed / target
            return when {
                ratio < ACHIEVED_MIN_RATIO -> GoalStatus.IN_PROGRESS
                ratio <= ACHIEVED_MAX_RATIO -> GoalStatus.ACHIEVED
                else -> GoalStatus.EXCEEDED
            }
        }
    }
}
