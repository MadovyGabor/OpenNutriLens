package com.mgdevlab.opennutrilens.features.statistics.domain

import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * Reuses [ObserveDashboardUseCase] to produce a reactive, read-only [DayDrillDownSnapshot]
 * with full meal/ingredient breakdown and unified ±10% calorie adherence.
 */
class ObserveDayDrillDownUseCase(
    private val observeDashboardUseCase: ObserveDashboardUseCase,
) {
    operator fun invoke(date: LocalDate): Flow<DayDrillDownSnapshot> =
        observeDashboardUseCase(date).map { dashboard ->
            val totalMeals = dashboard.sections.sumOf { it.meals.size }
            val adherence = if (totalMeals == 0 || dashboard.summary.calories.consumed <= 0.0) {
                CalorieAdherenceStatus.UNLOGGED
            } else {
                ObserveStatisticsRangeUseCase.classifyAdherence(
                    caloriesKcal = dashboard.summary.calories.consumed,
                    targetCaloriesKcal = dashboard.summary.calories.target,
                )
            }
            DayDrillDownSnapshot(
                date = date,
                summary = dashboard.summary,
                adherence = adherence,
                sections = dashboard.sections,
                totalMealsCount = totalMeals,
            )
        }
}
