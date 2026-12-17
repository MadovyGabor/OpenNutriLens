package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.features.onboarding.domain.AgeValidationError
import com.mgdevlab.opennutrilens.features.onboarding.domain.HeightValidationError
import com.mgdevlab.opennutrilens.features.onboarding.domain.MacroValueValidationError
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.WeightValidationError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OnboardingValidatorTest {

    private val validator = OnboardingValidator()

    @Test
    fun ageValidationEnforcesIntegerAndRange13To120() {
        assertEquals(null to AgeValidationError.INVALID_FORMAT, validator.validateAge(""))
        assertEquals(null to AgeValidationError.INVALID_FORMAT, validator.validateAge("25.5"))
        assertEquals(null to AgeValidationError.OUT_OF_RANGE, validator.validateAge("12"))
        assertEquals(null to AgeValidationError.OUT_OF_RANGE, validator.validateAge("121"))
        assertEquals(13 to null, validator.validateAge("13"))
        assertEquals(120 to null, validator.validateAge(" 120 "))
    }

    @Test
    fun heightAndWeightSupportCommaDecimalsAndEnforceBounds() {
        val valid = validator.validateBodyMetrics(
            ageInput = "29",
            heightInput = "175,5",
            weightInput = "72,5",
        )
        assertTrue(valid.isValid)
        assertEquals(29, valid.ageYears)
        assertEquals(175.5, valid.heightCm)
        assertEquals(72.5, valid.weightKg)

        val outOfRange = validator.validateBodyMetrics(
            ageInput = "29",
            heightInput = "99.9",
            weightInput = "300.1",
        )
        assertFalse(outOfRange.isValid)
        assertNull(outOfRange.ageError)
        assertEquals(HeightValidationError.OUT_OF_RANGE, outOfRange.heightError)
        assertEquals(WeightValidationError.OUT_OF_RANGE, outOfRange.weightError)

        val nonFinite = validator.validateBodyMetrics(
            ageInput = "29",
            heightInput = "NaN",
            weightInput = "Infinity",
        )
        assertFalse(nonFinite.isValid)
        assertEquals(HeightValidationError.INVALID_FORMAT, nonFinite.heightError)
        assertEquals(WeightValidationError.INVALID_FORMAT, nonFinite.weightError)
    }

    @Test
    fun customPlanValidationRequiresPositiveIntegers() {
        val invalid = validator.validateCustomPlan(
            caloriesInput = "0",
            proteinInput = "-5",
            carbsInput = "abc",
            fatInput = "60",
            waterInput = "",
        )
        assertFalse(invalid.isValid)
        assertEquals(MacroValueValidationError.MUST_BE_POSITIVE, invalid.caloriesError)
        assertEquals(MacroValueValidationError.MUST_BE_POSITIVE, invalid.proteinError)
        assertEquals(MacroValueValidationError.INVALID_FORMAT, invalid.carbsError)
        assertNull(invalid.fatError)
        assertEquals(MacroValueValidationError.INVALID_FORMAT, invalid.waterError)

        val valid = validator.validateCustomPlan(
            caloriesInput = "2100",
            proteinInput = "160",
            carbsInput = "220",
            fatInput = "65",
            waterInput = "2500",
        )
        assertTrue(valid.isValid)
        assertEquals(2100, valid.caloriesKcal)
        assertEquals(160, valid.proteinG)
        assertEquals(220, valid.carbsG)
        assertEquals(65, valid.fatG)
        assertEquals(2500, valid.waterGoalMl)
    }
}
