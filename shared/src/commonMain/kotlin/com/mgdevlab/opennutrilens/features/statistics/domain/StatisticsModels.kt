package com.mgdevlab.opennutrilens.features.statistics.domain

import com.mgdevlab.opennutrilens.features.dashboard.domain.DailySummary
import com.mgdevlab.opennutrilens.features.dashboard.domain.MealSlotSection
import kotlinx.datetime.LocalDate

/**
 * Calendar window granularity for the Statistics & History tab.
 * - [WEEK]: Monday–Sunday containing the anchor date (7 days).
 * - [MONTH]: 1st to last day of the calendar month containing the anchor date (28–31 days).
 */
enum class StatsTimeRange {
    WEEK,
    MONTH,
}

/**
 * Daily calorie adherence classification using an inclusive ±10% tolerance around the daily target.
 */
enum class CalorieAdherenceStatus {
    UNLOGGED,
    UNDER_TARGET,
    ON_TARGET,
    OVER_TARGET,
}

/**
 * SQLDelight aggregate row for logged meals on a single calendar date.
 */
data class DailyMealAggregate(
    val date: LocalDate,
    val caloriesKcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val mealCount: Int,
)

/**
 * SQLDelight aggregate row for water intake on a single calendar date.
 */
data class DailyWaterAggregate(
    val date: LocalDate,
    val totalWaterMl: Int,
)

/**
 * One calendar day inside a [StatisticsRangeSummary] combining intake, date-effective goals,
 * adherence classification, and range boundary flags.
 */
data class DailyStatPoint(
    val date: LocalDate,
    val caloriesKcal: Double,
    val targetCaloriesKcal: Double,
    val proteinG: Double,
    val targetProteinG: Double,
    val carbsG: Double,
    val targetCarbsG: Double,
    val fatG: Double,
    val targetFatG: Double,
    val waterMl: Int,
    val targetWaterMl: Int,
    val mealCount: Int,
    val adherence: CalorieAdherenceStatus,
    val isBeforeMinDate: Boolean,
    val isFuture: Boolean,
) {
    /** True when the day has at least one logged meal with positive calories and is not in the future. */
    val isNutritionLogged: Boolean get() = !isFuture && !isBeforeMinDate && mealCount > 0 && caloriesKcal > 0.0

    /** True when the day has positive logged water intake and is not in the future. */
    val isWaterLogged: Boolean get() = !isFuture && !isBeforeMinDate && waterMl > 0

    /** True when logged water intake meets or exceeds that day's water goal. */
    val isHydrationGoalReached: Boolean get() = isWaterLogged && targetWaterMl > 0 && waterMl >= targetWaterMl
}

/**
 * Average macro grams and caloric share percentages (4 / 4 / 9 kcal/g) across logged nutrition days.
 */
data class MacroBreakdownSummary(
    val avgProteinG: Double,
    val avgCarbsG: Double,
    val avgFatG: Double,
    val avgTargetProteinG: Double,
    val avgTargetCarbsG: Double,
    val avgTargetFatG: Double,
    val proteinSharePct: Int,
    val carbsSharePct: Int,
    val fatSharePct: Int,
)

/**
 * Aggregated nutrition and hydration statistics for a contiguous calendar window.
 * Averages strictly exclude unlogged and future days to prevent zero dilution.
 */
data class StatisticsRangeSummary(
    val timeRange: StatsTimeRange,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val days: List<DailyStatPoint>,
    val loggedDaysCount: Int,
    val daysOnTarget: Int,
    val avgCaloriesKcal: Double?,
    val avgTargetCaloriesKcal: Double,
    val macroBreakdown: MacroBreakdownSummary?,
    val waterLoggedDaysCount: Int,
    val avgWaterMl: Int?,
    val avgTargetWaterMl: Int,
    val hydrationGoalDaysCount: Int,
)

/**
 * Read-only daily detail snapshot for the Statistics Day Drill-Down screen.
 */
data class DayDrillDownSnapshot(
    val date: LocalDate,
    val summary: DailySummary,
    val adherence: CalorieAdherenceStatus,
    val sections: List<MealSlotSection>,
    val totalMealsCount: Int,
)
