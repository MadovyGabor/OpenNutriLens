package com.mgdevlab.opennutrilens.features.meallogger.domain

import kotlin.math.roundToLong

/**
 * Pure Kotlin macro & calorie calculation helpers.
 */
object MacroCalculator {

    /** Computes kcal from macros (`4*P + 4*C + 9*F`) rounded to one decimal place. */
    fun autoCaloriesKcal(proteinG: Double, carbsG: Double, fatG: Double): Double {
        val raw = 4.0 * proteinG.coerceAtLeast(0.0) +
            4.0 * carbsG.coerceAtLeast(0.0) +
            9.0 * fatG.coerceAtLeast(0.0)
        return roundOneDecimal(raw.coerceAtLeast(0.0))
    }

    /** Scales a per-100g nutritional value to [grams]. */
    fun scalePer100g(per100g: Double, grams: Double): Double {
        if (!per100g.isFinite() || !grams.isFinite() || grams < 0.0) return 0.0
        return roundOneDecimal((per100g * (grams / 100.0)).coerceAtLeast(0.0))
    }

    /** Scales [baseValue] from [baseGrams] to [targetGrams]. */
    fun scaleByRatio(baseValue: Double, baseGrams: Double, targetGrams: Double): Double {
        if (!baseValue.isFinite() || !baseGrams.isFinite() || !targetGrams.isFinite()) return 0.0
        if (targetGrams < 0.0) return 0.0
        if (baseGrams <= 0.0) return roundOneDecimal(baseValue.coerceAtLeast(0.0))
        return roundOneDecimal((baseValue * (targetGrams / baseGrams)).coerceAtLeast(0.0))
    }

    /** Rounds [value] to one decimal place. */
    fun roundOneDecimal(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return (value * 10.0).roundToLong() / 10.0
    }
}
