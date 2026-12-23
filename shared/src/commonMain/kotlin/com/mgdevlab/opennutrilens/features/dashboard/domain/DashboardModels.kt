package com.mgdevlab.opennutrilens.features.dashboard.domain

import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import kotlinx.datetime.LocalDate

/** Progress state relative to a daily nutrition target. */
enum class GoalStatus {
    IN_PROGRESS,
    ACHIEVED,
    EXCEEDED,
}

/** Progress snapshot for a single nutrient or calorie target. */
data class MacroProgress(
    val consumed: Double,
    val target: Double,
    val status: GoalStatus,
) {
    /** Raw remaining amount (`target - consumed`); negative when over target. */
    val remaining: Double get() = target - consumed

    /** Non-negative remaining amount for display when under or at target. */
    val remainingClamped: Double get() = remaining.coerceAtLeast(0.0)

    /** Non-negative overage amount when [consumed] exceeds [target]. */
    val overBy: Double get() = (consumed - target).coerceAtLeast(0.0)

    /** Unclamped ratio `consumed / target` (0f when [target] <= 0). */
    val rawFraction: Float get() = if (target > 0.0) (consumed / target).toFloat().coerceAtLeast(0f) else 0f

    /** Progress fraction clamped to `[0f, 1f]` for linear/circular indicators. */
    val clampedFraction: Float get() = rawFraction.coerceIn(0f, 1f)
}

/** Daily hydration progress summary. */
data class HydrationSummary(
    val consumedMl: Int,
    val editableConsumedMl: Int,
    val goalMl: Int,
) {
    val clampedFraction: Float
        get() = if (goalMl > 0) (consumedMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1f) else 0f

    val isGoalReached: Boolean
        get() = goalMl > 0 && consumedMl >= goalMl

    val canSubtract: Boolean
        get() = editableConsumedMl > 0
}

/** Aggregated daily calories, macros, and hydration summary. */
data class DailySummary(
    val calories: MacroProgress,
    val protein: MacroProgress,
    val carbs: MacroProgress,
    val fat: MacroProgress,
    val hydration: HydrationSummary,
    val hasDailyGoals: Boolean,
)

/** Meals and subtotals grouped under one fixed [MealSlot]. */
data class MealSlotSection(
    val slot: MealSlot,
    val meals: List<LoggedMeal>,
    val totalCaloriesKcal: Double,
    val totalProteinG: Double,
    val totalCarbsG: Double,
    val totalFatG: Double,
)

/** Status dot indicator for a single day in the 7-day week strip. */
enum class DayBadgeStatus {
    EMPTY,
    PARTIAL,
    ACHIEVED,
    EXCEEDED,
}

/** Metadata for one day cell in the Mon–Sun 7-day strip. */
data class WeekDayBadge(
    val date: LocalDate,
    val isToday: Boolean,
    val isFuture: Boolean,
    val isBeforeMinDate: Boolean = false,
    val status: DayBadgeStatus,
) {
    val isLocked: Boolean get() = isFuture || isBeforeMinDate
}

/** Complete daily dashboard snapshot for [date]. */
data class DashboardSnapshot(
    val date: LocalDate,
    val summary: DailySummary,
    val sections: List<MealSlotSection>,
    val waterLogs: List<WaterLog>,
)

/** Entry tab requested when opening the meal logger from the Dashboard. */
enum class LoggerEntryMode {
    SEARCH,
    AI_PHOTO_VOICE,
    BARCODE,
    TEMPLATES,
    MANUAL,
}
