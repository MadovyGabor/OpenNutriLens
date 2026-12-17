package com.mgdevlab.opennutrilens.features.dashboard.domain

import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Observes the Monday–Sunday 7-day strip containing [anchorDate] and classifies each day's
 * calorie completion badge relative to [today].
 */
class ObserveWeekStripUseCase(
    private val profileRepository: ProfileRepository,
    private val mealRepository: MealRepository,
) {
    operator fun invoke(
        anchorDate: LocalDate,
        today: LocalDate,
        minDate: LocalDate = LocalDate(1970, 1, 1),
    ): Flow<List<WeekDayBadge>> {
        val weekDates = weekDatesFor(anchorDate)
        val dayFlows = weekDates.map { day ->
            combine(
                profileRepository.observeDailyGoal(day),
                mealRepository.observeMealsForDate(day),
            ) { goals, meals ->
                val isBeforeMin = day < minDate
                val badgeStatus = if (meals.isEmpty() || isBeforeMin) {
                    DayBadgeStatus.EMPTY
                } else {
                    val totalCalories = meals.sumOf { it.totalCaloriesKcal }
                    val targetCalories = (goals?.caloriesKcal ?: ObserveDashboardUseCase.DEFAULT_CALORIES_KCAL).toDouble()
                    when (ObserveDashboardUseCase.computeGoalStatus(totalCalories, targetCalories)) {
                        GoalStatus.ACHIEVED -> DayBadgeStatus.ACHIEVED
                        GoalStatus.EXCEEDED -> DayBadgeStatus.EXCEEDED
                        GoalStatus.IN_PROGRESS -> DayBadgeStatus.PARTIAL
                    }
                }
                WeekDayBadge(
                    date = day,
                    isToday = day == today,
                    isFuture = day > today,
                    isBeforeMinDate = isBeforeMin,
                    status = badgeStatus,
                )
            }
        }
        return combine(dayFlows) { badges -> badges.toList() }
    }

    companion object {
        /** Returns the 7 [LocalDate]s from Monday through Sunday containing [anchorDate]. */
        fun weekDatesFor(anchorDate: LocalDate): List<LocalDate> {
            val daysFromMonday = anchorDate.dayOfWeek.isoDayNumber - 1
            val monday = anchorDate.minus(daysFromMonday, DateTimeUnit.DAY)
            return (0..6).map { offset -> monday.plus(offset, DateTimeUnit.DAY) }
        }
    }
}
