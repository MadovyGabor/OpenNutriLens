package com.mgdevlab.opennutrilens.features.settings.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.onboarding.domain.NutritionPlan
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import kotlin.math.abs
import kotlin.time.Clock
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Input parameters for updating body metrics & activity level from Settings.
 */
data class UpdateProfileMetricsInput(
    val biologicalSex: BiologicalSex,
    val ageYears: Int,
    val heightCm: Double,
    val weightKg: Double,
    val activityLevel: ActivityLevel,
    val recalculateDailyGoals: Boolean,
)

/**
 * Validates and saves updated body metrics on [UserProfile], optionally recalculating a new
 * date-effective [DailyGoals] row starting from `today` so historical statistics stay intact.
 */
class UpdateProfileMetricsUseCase(
    private val profileRepository: ProfileRepository,
    private val tdeeCalculator: TdeeCalculator,
    private val onboardingValidator: OnboardingValidator,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
    private val healthConnectSyncGateway: HealthConnectSyncGateway? = null,
) {
    suspend operator fun invoke(
        input: UpdateProfileMetricsInput,
    ): OperationResult<NutritionPlan?, SettingsError> {
        if (!onboardingValidator.isValidBodyMetrics(input.ageYears, input.heightCm, input.weightKg)) {
            return OperationResult.Error(SettingsError.INVALID_INPUT)
        }

        val now = clock.now()
        val nowMs = now.toEpochMilliseconds()
        val today = now.toLocalDateTime(timeZoneProvider()).date
        val existingProfile = profileRepository.observeProfile().firstOrNull()

        val updatedProfile = UserProfile(
            firstName = existingProfile?.firstName,
            sex = input.biologicalSex,
            ageYears = input.ageYears,
            heightCm = input.heightCm,
            weightKg = input.weightKg,
            activityLevel = input.activityLevel,
            goalType = existingProfile?.goalType ?: NutritionGoalType.MAINTAIN,
            updatedAtEpochMs = nowMs,
            isTakingCreatine = existingProfile?.isTakingCreatine ?: false,
        )

        if (profileRepository.saveProfile(updatedProfile) is OperationResult.Error) {
            return OperationResult.Error(SettingsError.SAVE_FAILED)
        }

        if (existingProfile == null || abs(updatedProfile.weightKg - existingProfile.weightKg) >= 0.01) {
            healthConnectSyncGateway?.onWeightUpdated(
                weightKg = updatedProfile.weightKg,
                localDate = today,
                updatedAtEpochMs = nowMs,
            )
        }

        if (!input.recalculateDailyGoals) {
            return OperationResult.Success(null)
        }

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
            updatedAtEpochMs = nowMs,
        )

        return when (profileRepository.saveDailyGoals(newGoals)) {
            is OperationResult.Success -> OperationResult.Success(newPlan)
            is OperationResult.Error -> OperationResult.Error(SettingsError.SAVE_FAILED)
        }
    }

    private companion object {
        const val CREATINE_WATER_BONUS_ML = 500
    }
}
