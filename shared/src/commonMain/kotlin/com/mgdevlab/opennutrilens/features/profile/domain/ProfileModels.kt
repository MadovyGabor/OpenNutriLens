package com.mgdevlab.opennutrilens.features.profile.domain

import com.mgdevlab.opennutrilens.core.domain.error.Error
import kotlinx.datetime.LocalDate

/** Biological sex used for BMR/TDEE estimation. */
enum class BiologicalSex {
    MALE,
    FEMALE,
    OTHER,
}

/** Physical activity multiplier category for TDEE calculation. */
enum class ActivityLevel {
    SEDENTARY,
    LIGHTLY_ACTIVE,
    MODERATELY_ACTIVE,
    VERY_ACTIVE,
    EXTRA_ACTIVE,
}

/** Primary nutrition objective determining calorie adjustment relative to TDEE. */
enum class NutritionGoalType {
    LOSE_WEIGHT,
    BODY_RECOMP,
    MAINTAIN,
    GAIN_MUSCLE,
}

/**
 * User body metrics and activity profile used to calculate recommended daily targets.
 */
data class UserProfile(
    val sex: BiologicalSex,
    val ageYears: Int,
    val heightCm: Double,
    val weightKg: Double,
    val activityLevel: ActivityLevel,
    val goalType: NutritionGoalType,
    val updatedAtEpochMs: Long,
    val firstName: String? = null,
    val isTakingCreatine: Boolean = false,
)

/**
 * Date-effective daily calorie, macro, and optional hydration targets.
 */
data class DailyGoals(
    val effectiveFromDate: LocalDate,
    val caloriesKcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterGoalMl: Int? = null,
    val isCustomOverride: Boolean = false,
    val updatedAtEpochMs: Long,
)

/** Typed domain errors for [ProfileRepository] operations. */
enum class ProfileError : Error {
    READ_FAILED,
    WRITE_FAILED,
    INVALID_INPUT,
}
