package com.mgdevlab.opennutrilens.features.onboarding.domain

enum class AgeValidationError {
    INVALID_FORMAT,
    OUT_OF_RANGE,
}

enum class HeightValidationError {
    INVALID_FORMAT,
    OUT_OF_RANGE,
}

enum class WeightValidationError {
    INVALID_FORMAT,
    OUT_OF_RANGE,
}

enum class MacroValueValidationError {
    INVALID_FORMAT,
    MUST_BE_POSITIVE,
}

data class BodyMetricsValidationResult(
    val ageYears: Int? = null,
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val ageError: AgeValidationError? = null,
    val heightError: HeightValidationError? = null,
    val weightError: WeightValidationError? = null,
) {
    val isValid: Boolean
        get() = ageYears != null &&
            heightCm != null &&
            weightKg != null &&
            ageError == null &&
            heightError == null &&
            weightError == null
}

data class CustomPlanValidationResult(
    val caloriesKcal: Int? = null,
    val proteinG: Int? = null,
    val carbsG: Int? = null,
    val fatG: Int? = null,
    val waterGoalMl: Int? = null,
    val caloriesError: MacroValueValidationError? = null,
    val proteinError: MacroValueValidationError? = null,
    val carbsError: MacroValueValidationError? = null,
    val fatError: MacroValueValidationError? = null,
    val waterError: MacroValueValidationError? = null,
) {
    val isValid: Boolean
        get() = caloriesKcal != null &&
            proteinG != null &&
            carbsG != null &&
            fatG != null &&
            waterGoalMl != null &&
            caloriesError == null &&
            proteinError == null &&
            carbsError == null &&
            fatError == null &&
            waterError == null
}

/**
 * Pure Kotlin validator for onboarding body metrics and manual nutrition target overrides.
 */
class OnboardingValidator {

    fun validateAge(input: String): Pair<Int?, AgeValidationError?> {
        val parsed = input.trim().toIntOrNull()
            ?: return null to AgeValidationError.INVALID_FORMAT
        if (parsed !in MIN_AGE_YEARS..MAX_AGE_YEARS) {
            return null to AgeValidationError.OUT_OF_RANGE
        }
        return parsed to null
    }

    fun validateHeight(input: String): Pair<Double?, HeightValidationError?> {
        val parsed = parseDecimal(input)
            ?: return null to HeightValidationError.INVALID_FORMAT
        if (parsed !in MIN_HEIGHT_CM..MAX_HEIGHT_CM) {
            return null to HeightValidationError.OUT_OF_RANGE
        }
        return parsed to null
    }

    fun validateWeight(input: String): Pair<Double?, WeightValidationError?> {
        val parsed = parseDecimal(input)
            ?: return null to WeightValidationError.INVALID_FORMAT
        if (parsed !in MIN_WEIGHT_KG..MAX_WEIGHT_KG) {
            return null to WeightValidationError.OUT_OF_RANGE
        }
        return parsed to null
    }

    fun validatePositiveMacro(input: String): Pair<Int?, MacroValueValidationError?> {
        val parsed = input.trim().toIntOrNull()
            ?: return null to MacroValueValidationError.INVALID_FORMAT
        if (parsed <= 0) {
            return null to MacroValueValidationError.MUST_BE_POSITIVE
        }
        return parsed to null
    }

    fun validateBodyMetrics(
        ageInput: String,
        heightInput: String,
        weightInput: String,
    ): BodyMetricsValidationResult {
        val (age, ageError) = validateAge(ageInput)
        val (height, heightError) = validateHeight(heightInput)
        val (weight, weightError) = validateWeight(weightInput)
        return BodyMetricsValidationResult(
            ageYears = age,
            heightCm = height,
            weightKg = weight,
            ageError = ageError,
            heightError = heightError,
            weightError = weightError,
        )
    }

    fun validateCustomPlan(
        caloriesInput: String,
        proteinInput: String,
        carbsInput: String,
        fatInput: String,
        waterInput: String,
    ): CustomPlanValidationResult {
        val (calories, caloriesError) = validatePositiveMacro(caloriesInput)
        val (protein, proteinError) = validatePositiveMacro(proteinInput)
        val (carbs, carbsError) = validatePositiveMacro(carbsInput)
        val (fat, fatError) = validatePositiveMacro(fatInput)
        val (water, waterError) = validatePositiveMacro(waterInput)
        return CustomPlanValidationResult(
            caloriesKcal = calories,
            proteinG = protein,
            carbsG = carbs,
            fatG = fat,
            waterGoalMl = water,
            caloriesError = caloriesError,
            proteinError = proteinError,
            carbsError = carbsError,
            fatError = fatError,
            waterError = waterError,
        )
    }

    fun isValidBodyMetrics(
        ageYears: Int,
        heightCm: Double,
        weightKg: Double,
    ): Boolean =
        ageYears in MIN_AGE_YEARS..MAX_AGE_YEARS &&
            heightCm.isFinite() && heightCm in MIN_HEIGHT_CM..MAX_HEIGHT_CM &&
            weightKg.isFinite() && weightKg in MIN_WEIGHT_KG..MAX_WEIGHT_KG

    fun isValidCustomMacros(
        caloriesKcal: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        waterGoalMl: Int,
    ): Boolean =
        caloriesKcal > 0 &&
            proteinG > 0 &&
            carbsG > 0 &&
            fatG > 0 &&
            waterGoalMl > 0

    private fun parseDecimal(raw: String): Double? {
        val normalized = raw.trim().replace(',', '.')
        val value = normalized.toDoubleOrNull() ?: return null
        return value.takeIf { it.isFinite() }
    }

    companion object {
        const val MIN_AGE_YEARS = 13
        const val MAX_AGE_YEARS = 120
        const val MIN_HEIGHT_CM = 100.0
        const val MAX_HEIGHT_CM = 250.0
        const val MIN_WEIGHT_KG = 30.0
        const val MAX_WEIGHT_KG = 300.0
    }
}
