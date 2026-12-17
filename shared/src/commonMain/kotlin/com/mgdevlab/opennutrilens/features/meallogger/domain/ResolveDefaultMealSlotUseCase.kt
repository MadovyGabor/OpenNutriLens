package com.mgdevlab.opennutrilens.features.meallogger.domain

import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import kotlinx.datetime.LocalTime

/**
 * Resolves the default [MealSlot] from local wall-clock time:
 * - 05:00..10:29 -> BREAKFAST
 * - 10:30..14:59 -> LUNCH
 * - 15:00..17:29 -> SNACK
 * - 17:30..04:59 -> DINNER
 */
class ResolveDefaultMealSlotUseCase {

    operator fun invoke(hour: Int, minute: Int): MealSlot {
        val clampedHour = hour.coerceIn(0, 23)
        val clampedMinute = minute.coerceIn(0, 59)
        val totalMinutes = clampedHour * 60 + clampedMinute
        return when (totalMinutes) {
            in 300 until 630 -> MealSlot.BREAKFAST
            in 630 until 900 -> MealSlot.LUNCH
            in 900 until 1050 -> MealSlot.SNACK
            else -> MealSlot.DINNER
        }
    }

    operator fun invoke(localTime: LocalTime): MealSlot =
        invoke(hour = localTime.hour, minute = localTime.minute)
}
