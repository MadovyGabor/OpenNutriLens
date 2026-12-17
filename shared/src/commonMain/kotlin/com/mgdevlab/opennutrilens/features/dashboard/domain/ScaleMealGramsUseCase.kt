package com.mgdevlab.opennutrilens.features.dashboard.domain

import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import kotlin.math.roundToLong

/**
 * Pure domain transformations for editing a [LoggedMeal]: proportional gram scaling,
 * manual macro overrides (preserving item-level consistency with `withRecomputedTotals()`),
 * and meal slot reassignment.
 */
class ScaleMealGramsUseCase {

    /**
     * Scales [meal] and its items proportionally to [newGrams], optionally reassigning [targetSlot].
     */
    fun scaleProportionally(
        meal: LoggedMeal,
        newGrams: Double,
        targetSlot: MealSlot = meal.mealSlot,
        nowEpochMs: Long = meal.updatedAtEpochMs,
    ): LoggedMeal {
        val sanitizedGrams = newGrams.takeIf { it.isFinite() && it >= 0.0 } ?: return meal
        val baseGrams = meal.totalGrams

        if (baseGrams <= 0.0) {
            return meal.copy(
                mealSlot = targetSlot,
                totalGrams = roundOneDecimal(sanitizedGrams),
                updatedAtEpochMs = nowEpochMs,
            )
        }

        val factor = sanitizedGrams / baseGrams
        return if (meal.items.isNotEmpty()) {
            val scaledItems = meal.items.map { item ->
                item.copy(
                    grams = roundOneDecimal(item.grams * factor),
                    caloriesKcal = roundOneDecimal(item.caloriesKcal * factor),
                    proteinG = roundOneDecimal(item.proteinG * factor),
                    carbsG = roundOneDecimal(item.carbsG * factor),
                    fatG = roundOneDecimal(item.fatG * factor),
                    isMacroOverridden = false,
                )
            }
            meal.copy(
                mealSlot = targetSlot,
                items = scaledItems,
                updatedAtEpochMs = nowEpochMs,
            ).withRecomputedTotals()
        } else {
            meal.copy(
                mealSlot = targetSlot,
                totalGrams = roundOneDecimal(sanitizedGrams),
                totalCaloriesKcal = roundOneDecimal(meal.totalCaloriesKcal * factor),
                totalProteinG = roundOneDecimal(meal.totalProteinG * factor),
                totalCarbsG = roundOneDecimal(meal.totalCarbsG * factor),
                totalFatG = roundOneDecimal(meal.totalFatG * factor),
                updatedAtEpochMs = nowEpochMs,
            )
        }
    }

    /**
     * Applies explicit user-entered grams and macro totals to [meal], keeping item rows aligned
     * so repository recomputation (`withRecomputedTotals()`) preserves the exact overridden values.
     */
    fun applyManualOverride(
        meal: LoggedMeal,
        grams: Double,
        caloriesKcal: Double,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        targetSlot: MealSlot = meal.mealSlot,
        nowEpochMs: Long = meal.updatedAtEpochMs,
    ): LoggedMeal {
        val safeGrams = roundOneDecimal(grams.coerceAtLeast(0.0))
        val safeCalories = roundOneDecimal(caloriesKcal.coerceAtLeast(0.0))
        val safeProtein = roundOneDecimal(proteinG.coerceAtLeast(0.0))
        val safeCarbs = roundOneDecimal(carbsG.coerceAtLeast(0.0))
        val safeFat = roundOneDecimal(fatG.coerceAtLeast(0.0))

        if (meal.items.isEmpty()) {
            return meal.copy(
                mealSlot = targetSlot,
                totalGrams = safeGrams,
                totalCaloriesKcal = safeCalories,
                totalProteinG = safeProtein,
                totalCarbsG = safeCarbs,
                totalFatG = safeFat,
                updatedAtEpochMs = nowEpochMs,
            )
        }

        val distributedGrams = distributeValue(meal.items.map { it.grams }, safeGrams)
        val distributedCalories = distributeValue(meal.items.map { it.caloriesKcal }, safeCalories)
        val distributedProtein = distributeValue(meal.items.map { it.proteinG }, safeProtein)
        val distributedCarbs = distributeValue(meal.items.map { it.carbsG }, safeCarbs)
        val distributedFat = distributeValue(meal.items.map { it.fatG }, safeFat)

        val updatedItems = meal.items.mapIndexed { index, item ->
            item.copy(
                grams = distributedGrams[index],
                caloriesKcal = distributedCalories[index],
                proteinG = distributedProtein[index],
                carbsG = distributedCarbs[index],
                fatG = distributedFat[index],
                isMacroOverridden = true,
            )
        }

        return meal.copy(
            mealSlot = targetSlot,
            items = updatedItems,
            updatedAtEpochMs = nowEpochMs,
        ).withRecomputedTotals()
    }

    /** Reassigns [meal] to [targetSlot] without changing grams or macros. */
    fun moveMealSlot(
        meal: LoggedMeal,
        targetSlot: MealSlot,
        nowEpochMs: Long = meal.updatedAtEpochMs,
    ): LoggedMeal = meal.copy(
        mealSlot = targetSlot,
        updatedAtEpochMs = nowEpochMs,
    )

    private fun distributeValue(weights: List<Double>, targetTotal: Double): List<Double> {
        if (weights.isEmpty()) return emptyList()
        if (weights.size == 1) return listOf(targetTotal)

        val weightSum = weights.sum()
        val result = MutableList(weights.size) { 0.0 }
        var allocated = 0.0
        for (index in 0 until weights.lastIndex) {
            val share = if (weightSum > 0.0) {
                weights[index] / weightSum
            } else {
                1.0 / weights.size
            }
            val part = roundOneDecimal(targetTotal * share)
            result[index] = part
            allocated += part
        }
        result[weights.lastIndex] = roundOneDecimal((targetTotal - allocated).coerceAtLeast(0.0))
        return result
    }

    private fun roundOneDecimal(value: Double): Double =
        (value * 10.0).roundToLong() / 10.0
}
