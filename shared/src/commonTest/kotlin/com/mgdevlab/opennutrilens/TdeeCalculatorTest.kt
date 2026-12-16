package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import kotlin.test.Test
import kotlin.test.assertEquals

class TdeeCalculatorTest {

    private val calculator = TdeeCalculator()

    @Test
    fun activityMultipliersMatchSpec() {
        assertEquals(1.2, calculator.activityMultiplier(ActivityLevel.SEDENTARY), 0.0001)
        assertEquals(1.375, calculator.activityMultiplier(ActivityLevel.LIGHTLY_ACTIVE), 0.0001)
        assertEquals(1.55, calculator.activityMultiplier(ActivityLevel.MODERATELY_ACTIVE), 0.0001)
        assertEquals(1.725, calculator.activityMultiplier(ActivityLevel.VERY_ACTIVE), 0.0001)
        assertEquals(1.9, calculator.activityMultiplier(ActivityLevel.EXTRA_ACTIVE), 0.0001)
    }

    @Test
    fun maleMaintainUsesMifflinStJeorAndStandardMacros() {
        // BMR = 10*80 + 6.25*180 - 5*30 + 5 = 1780
        // TDEE = 1780 * 1.55 = 2759
        // Protein = 1.8 * 80 = 144g; Fat = 2759 * 0.28 / 9 = 85.84 -> 86g
        // Carbs = (2759 - 144*4 - 86*9) / 4 = 1409 / 4 = 352.25 -> 352g
        // Water = 35 * 80 = 2800 ml
        val plan = calculator.calculate(
            sex = BiologicalSex.MALE,
            ageYears = 30,
            heightCm = 180.0,
            weightKg = 80.0,
            activityLevel = ActivityLevel.MODERATELY_ACTIVE,
            goalType = NutritionGoalType.MAINTAIN,
        )

        assertEquals(1780, plan.bmrKcal)
        assertEquals(2759, plan.tdeeKcal)
        assertEquals(2759, plan.caloriesKcal)
        assertEquals(144, plan.proteinG)
        assertEquals(86, plan.fatG)
        assertEquals(352, plan.carbsG)
        assertEquals(2800, plan.waterGoalMl)
    }

    @Test
    fun gainAppliesTwelvePercentSurplus() {
        // BMR = 10*70 + 6.25*175 - 5*25 + 5 = 1673.75 -> 1674
        // TDEE = 1673.75 * 1.725 = 2887.21875 -> 2887
        // Gain = 2887.21875 * 1.12 = 3233.685 -> 3234
        val plan = calculator.calculate(
            sex = BiologicalSex.MALE,
            ageYears = 25,
            heightCm = 175.0,
            weightKg = 70.0,
            activityLevel = ActivityLevel.VERY_ACTIVE,
            goalType = NutritionGoalType.GAIN_MUSCLE,
        )

        assertEquals(3234, plan.caloriesKcal)
        assertEquals(126, plan.proteinG) // 1.8 * 70
        assertEquals(2450, plan.waterGoalMl) // 35 * 70
    }

    @Test
    fun loseAppliesCalorieFloorsForFemaleAndMale() {
        // Female: BMR = 10*52 + 6.25*160 - 5*45 - 161 = 1134; TDEE = 1360.8; -20% = 1088.64 -> floor 1200
        val femalePlan = calculator.calculate(
            sex = BiologicalSex.FEMALE,
            ageYears = 45,
            heightCm = 160.0,
            weightKg = 52.0,
            activityLevel = ActivityLevel.SEDENTARY,
            goalType = NutritionGoalType.LOSE_WEIGHT,
        )
        assertEquals(1200, femalePlan.caloriesKcal)

        // Male: BMR = 10*60 + 6.25*165 - 5*50 + 5 = 1386.25; TDEE = 1663.5; -20% = 1330.8 -> floor 1500
        val malePlan = calculator.calculate(
            sex = BiologicalSex.MALE,
            ageYears = 50,
            heightCm = 165.0,
            weightKg = 60.0,
            activityLevel = ActivityLevel.SEDENTARY,
            goalType = NutritionGoalType.LOSE_WEIGHT,
        )
        assertEquals(1500, malePlan.caloriesKcal)
    }

    @Test
    fun proteinCapFatFloorCarbFloorAndWaterRoundingApplyCorrectly() {
        // Heavy sedentary male losing weight hits calorie floor 1500, protein 35% cap, fat 0.7 g/kg floor, carbs 50g floor:
        // BMR = 10*100 + 6.25*160 - 5*60 + 5 = 1705; TDEE = 2046; -20% = 1637
        // Or lighter height/older: 10*100 + 6.25*150 - 5*80 + 5 = 1542.5; TDEE = 1851; -20% = 1480.8 -> floor 1500
        // Protein: min(2.0 * 100 = 200, 1500 * 0.35 / 4 = 131.25) -> 131g
        // Fat: max(1500 * 0.28 / 9 = 46.67, 0.7 * 100 = 70.0) -> 70g
        // Remaining kcal = 1500 - 131*4 - 70*9 = 1500 - 524 - 630 = 346 -> 86.5g -> 87g
        val cappedPlan = calculator.calculate(
            sex = BiologicalSex.MALE,
            ageYears = 80,
            heightCm = 150.0,
            weightKg = 100.0,
            activityLevel = ActivityLevel.SEDENTARY,
            goalType = NutritionGoalType.LOSE_WEIGHT,
        )
        assertEquals(1500, cappedPlan.caloriesKcal)
        assertEquals(131, cappedPlan.proteinG)
        assertEquals(70, cappedPlan.fatG)
        assertEquals(3500, cappedPlan.waterGoalMl)

        // Carb floor 50g: female 120 kg, 150 cm, 90yo, sedentary, lose:
        // BMR = 1200 + 937.5 - 450 - 161 = 1526.5; TDEE = 1831.8; -20% = 1465
        // Protein: min(240, 1465*0.35/4 = 128.19) -> 128g (512 kcal)
        // Fat: max(1465*0.28/9 = 45.58, 0.7*120 = 84.0) -> 84g (756 kcal)
        // Remaining = 1465 - 512 - 756 = 197 -> 49.25g -> floored at 50g
        val carbFlooredPlan = calculator.calculate(
            sex = BiologicalSex.FEMALE,
            ageYears = 90,
            heightCm = 150.0,
            weightKg = 120.0,
            activityLevel = ActivityLevel.SEDENTARY,
            goalType = NutritionGoalType.LOSE_WEIGHT,
        )
        assertEquals(50, carbFlooredPlan.carbsG)

        // Water rounding & 1500 ml floor:
        // 35.0 kg -> 1225 -> floor 1500
        val lightWaterPlan = calculator.calculate(
            sex = BiologicalSex.FEMALE,
            ageYears = 25,
            heightCm = 155.0,
            weightKg = 35.0,
            activityLevel = ActivityLevel.MODERATELY_ACTIVE,
            goalType = NutritionGoalType.MAINTAIN,
        )
        assertEquals(1500, lightWaterPlan.waterGoalMl)

        // 72.5 kg -> 2537.5 -> nearest 50 = 2550 ml
        val roundedWaterPlan = calculator.calculate(
            sex = BiologicalSex.MALE,
            ageYears = 30,
            heightCm = 178.0,
            weightKg = 72.5,
            activityLevel = ActivityLevel.MODERATELY_ACTIVE,
            goalType = NutritionGoalType.MAINTAIN,
        )
        assertEquals(2550, roundedWaterPlan.waterGoalMl)
    }

    @Test
    fun bodyRecompAppliesFivePercentDeficitHighProteinCapAndFloor() {
        // BMR = 1780, TDEE = 2759, Recomp (-5%) = 2621 kcal
        // Protein = 2.0 * 80 = 160g; Fat = 2621 * 0.28 / 9 = 82g; Carbs = (2621 - 640 - 738) / 4 = 311g
        val standardRecomp = calculator.calculate(
            sex = BiologicalSex.MALE,
            ageYears = 30,
            heightCm = 180.0,
            weightKg = 80.0,
            activityLevel = ActivityLevel.MODERATELY_ACTIVE,
            goalType = NutritionGoalType.BODY_RECOMP,
        )
        assertEquals(2621, standardRecomp.caloriesKcal)
        assertEquals(160, standardRecomp.proteinG)
        assertEquals(82, standardRecomp.fatG)
        assertEquals(311, standardRecomp.carbsG)
        assertEquals(2800, standardRecomp.waterGoalMl)

        // Female calorie floor 1200 applies on BODY_RECOMP when 0.95 * TDEE falls below floor
        val flooredRecomp = calculator.calculate(
            sex = BiologicalSex.FEMALE,
            ageYears = 60,
            heightCm = 150.0,
            weightKg = 45.0,
            activityLevel = ActivityLevel.SEDENTARY,
            goalType = NutritionGoalType.BODY_RECOMP,
        )
        assertEquals(1200, flooredRecomp.caloriesKcal)

        // High-weight sedentary male hits 35% protein calorie cap on BODY_RECOMP
        val cappedRecomp = calculator.calculate(
            sex = BiologicalSex.MALE,
            ageYears = 80,
            heightCm = 150.0,
            weightKg = 100.0,
            activityLevel = ActivityLevel.SEDENTARY,
            goalType = NutritionGoalType.BODY_RECOMP,
        )
        assertEquals(1758, cappedRecomp.caloriesKcal)
        assertEquals(154, cappedRecomp.proteinG)
    }
}
