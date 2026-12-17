package com.mgdevlab.opennutrilens.features.onboarding.domain

import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import kotlin.math.roundToInt

/**
 * Calculated energy expenditure and recommended daily nutrition & hydration targets.
 */
data class NutritionPlan(
    val bmrKcal: Int,
    val tdeeKcal: Int,
    val caloriesKcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterGoalMl: Int,
)

/**
 * Pure Kotlin Mifflin-St Jeor BMR, TDEE, macro split, and hydration target calculator.
 */
class TdeeCalculator {

    fun activityMultiplier(activityLevel: ActivityLevel): Double = when (activityLevel) {
        ActivityLevel.SEDENTARY -> 1.2
        ActivityLevel.LIGHTLY_ACTIVE -> 1.375
        ActivityLevel.MODERATELY_ACTIVE -> 1.55
        ActivityLevel.VERY_ACTIVE -> 1.725
        ActivityLevel.EXTRA_ACTIVE -> 1.9
    }

    fun calculate(
        sex: BiologicalSex,
        ageYears: Int,
        heightCm: Double,
        weightKg: Double,
        activityLevel: ActivityLevel,
        goalType: NutritionGoalType,
    ): NutritionPlan {
        val sexOffset = when (sex) {
            BiologicalSex.MALE -> 5.0
            BiologicalSex.FEMALE -> -161.0
            BiologicalSex.OTHER -> -78.0
        }
        val bmr = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears + sexOffset
        val tdee = bmr * activityMultiplier(activityLevel)

        val caloriesKcal = when (goalType) {
            NutritionGoalType.LOSE_WEIGHT -> maxOf(
                (tdee * LOSE_MULTIPLIER).roundToInt(),
                calorieFloor(sex),
            )

            NutritionGoalType.BODY_RECOMP -> maxOf(
                (tdee * RECOMP_MULTIPLIER).roundToInt(),
                calorieFloor(sex),
            )

            NutritionGoalType.MAINTAIN -> maxOf(tdee.roundToInt(), 1)
            NutritionGoalType.GAIN_MUSCLE -> maxOf((tdee * GAIN_MULTIPLIER).roundToInt(), 1)
        }

        val proteinFactorGPerKg = if (
            goalType == NutritionGoalType.LOSE_WEIGHT ||
            goalType == NutritionGoalType.BODY_RECOMP
        ) {
            PROTEIN_G_PER_KG_HIGH
        } else {
            PROTEIN_G_PER_KG_DEFAULT
        }
        val rawProteinG = proteinFactorGPerKg * weightKg
        val maxProteinFromCaloriesG = (caloriesKcal * MAX_PROTEIN_CALORIE_SHARE) / KCAL_PER_GRAM_PROTEIN
        val proteinG = minOf(rawProteinG, maxProteinFromCaloriesG).roundToInt()

        val targetFatFromCaloriesG = (caloriesKcal * FAT_CALORIE_SHARE) / KCAL_PER_GRAM_FAT
        val minFatFromWeightG = MIN_FAT_G_PER_KG * weightKg
        val fatG = maxOf(targetFatFromCaloriesG, minFatFromWeightG).roundToInt()

        val remainingCalories = caloriesKcal - (proteinG * KCAL_PER_GRAM_PROTEIN) - (fatG * KCAL_PER_GRAM_FAT)
        val carbsG = maxOf((remainingCalories / KCAL_PER_GRAM_CARBS).roundToInt(), MIN_CARBS_G)

        val rawWaterMl = WATER_ML_PER_KG * weightKg
        val roundedWaterMl = (rawWaterMl / WATER_ROUNDING_STEP_ML).roundToInt() * WATER_ROUNDING_STEP_ML
        val waterGoalMl = maxOf(roundedWaterMl, MIN_WATER_GOAL_ML)

        return NutritionPlan(
            bmrKcal = bmr.roundToInt(),
            tdeeKcal = tdee.roundToInt(),
            caloriesKcal = caloriesKcal,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            waterGoalMl = waterGoalMl,
        )
    }

    private fun calorieFloor(sex: BiologicalSex): Int = when (sex) {
        BiologicalSex.FEMALE -> FEMALE_LOSE_FLOOR_KCAL
        BiologicalSex.MALE -> MALE_LOSE_FLOOR_KCAL
        BiologicalSex.OTHER -> OTHER_LOSE_FLOOR_KCAL
    }

    private companion object {
        const val LOSE_MULTIPLIER = 0.80
        const val RECOMP_MULTIPLIER = 0.95
        const val GAIN_MULTIPLIER = 1.12
        const val FEMALE_LOSE_FLOOR_KCAL = 1200
        const val MALE_LOSE_FLOOR_KCAL = 1500
        const val OTHER_LOSE_FLOOR_KCAL = 1350

        const val PROTEIN_G_PER_KG_HIGH = 2.0
        const val PROTEIN_G_PER_KG_DEFAULT = 1.8
        const val MAX_PROTEIN_CALORIE_SHARE = 0.35
        const val FAT_CALORIE_SHARE = 0.28
        const val MIN_FAT_G_PER_KG = 0.7
        const val MIN_CARBS_G = 50

        const val KCAL_PER_GRAM_PROTEIN = 4.0
        const val KCAL_PER_GRAM_CARBS = 4.0
        const val KCAL_PER_GRAM_FAT = 9.0

        const val WATER_ML_PER_KG = 35.0
        const val WATER_ROUNDING_STEP_ML = 50
        const val MIN_WATER_GOAL_ML = 1500
    }
}
