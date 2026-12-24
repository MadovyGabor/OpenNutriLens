package com.mgdevlab.opennutrilens.features.healthconnect.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.platform.HcWeightRecord
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.LocalDate

/**
 * Applies the newest external-app Health Connect `WeightRecord` when newer than the local
 * profile's `updatedAtEpochMs`, optionally recalculating daily goals. Writes directly to
 * [ProfileRepository] so it never echoes back to Health Connect.
 */
class ReconcileExternalWeightUseCase(
    private val profileRepository: ProfileRepository,
    private val tdeeCalculator: TdeeCalculator,
    private val onboardingValidator: OnboardingValidator,
) {
    suspend operator fun invoke(
        records: List<HcWeightRecord>,
        ownPackageName: String,
        autoRecalculateGoals: Boolean,
        today: LocalDate,
    ): HealthConnectWeightUpdateEvent? {
        val existingProfile = profileRepository.observeProfile().firstOrNull() ?: return null
        val latest = records
            .filter { record ->
                record.sourcePackageName != ownPackageName &&
                    onboardingValidator.isValidBodyMetrics(
                        ageYears = existingProfile.ageYears,
                        heightCm = existingProfile.heightCm,
                        weightKg = record.weightKg,
                    )
            }
            .maxByOrNull { it.timeEpochMs }
            ?: return null

        val newWeightKg = (latest.weightKg * 10.0).roundToInt() / 10.0
        if (latest.timeEpochMs <= existingProfile.updatedAtEpochMs) return null
        if (abs(newWeightKg - existingProfile.weightKg) < MIN_WEIGHT_DELTA_KG) return null

        val updatedProfile = existingProfile.copy(
            weightKg = newWeightKg,
            updatedAtEpochMs = latest.timeEpochMs,
        )
        if (profileRepository.saveProfile(updatedProfile) is OperationResult.Error) {
            return null
        }

        var goalsRecalculated = false
        if (autoRecalculateGoals) {
            val basePlan = tdeeCalculator.calculate(
                sex = updatedProfile.sex,
                ageYears = updatedProfile.ageYears,
                heightCm = updatedProfile.heightCm,
                weightKg = updatedProfile.weightKg,
                activityLevel = updatedProfile.activityLevel,
                goalType = updatedProfile.goalType,
            )
            val bonusWaterMl = if (
                updatedProfile.isTakingCreatine &&
                (updatedProfile.goalType == NutritionGoalType.GAIN_MUSCLE ||
                    updatedProfile.goalType == NutritionGoalType.BODY_RECOMP)
            ) {
                CREATINE_WATER_BONUS_ML
            } else {
                0
            }
            val newPlan = basePlan.copy(waterGoalMl = basePlan.waterGoalMl + bonusWaterMl)
            val newGoals = DailyGoals(
                effectiveFromDate = today,
                caloriesKcal = newPlan.caloriesKcal,
                proteinG = newPlan.proteinG,
                carbsG = newPlan.carbsG,
                fatG = newPlan.fatG,
                waterGoalMl = newPlan.waterGoalMl,
                isCustomOverride = false,
                updatedAtEpochMs = latest.timeEpochMs,
            )
            goalsRecalculated = profileRepository.saveDailyGoals(newGoals) is OperationResult.Success
        }

        return HealthConnectWeightUpdateEvent(
            weightKg = newWeightKg,
            goalsRecalculated = goalsRecalculated,
        )
    }

    private companion object {
        const val MIN_WEIGHT_DELTA_KG = 0.05
        const val CREATINE_WATER_BONUS_ML = 500
    }
}
