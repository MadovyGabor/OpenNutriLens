package com.mgdevlab.opennutrilens.features.settings.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import kotlin.time.Clock
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Input parameters for saving daily calorie, macro, and hydration targets from Settings.
 */
data class UpdateDailyGoalsInput(
    val caloriesKcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterGoalMl: Int,
    val isCustomOverride: Boolean,
    val updatedGoalType: NutritionGoalType? = null,
    val isTakingCreatine: Boolean? = null,
)

/**
 * Validates and persists a new date-effective [DailyGoals] row with `effectiveFromDate = today`
 * so prior dates in Statistics retain the targets that were active on those days.
 */
class UpdateDailyGoalsUseCase(
    private val profileRepository: ProfileRepository,
    private val onboardingValidator: OnboardingValidator,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    suspend operator fun invoke(
        input: UpdateDailyGoalsInput,
    ): OperationResult<DailyGoals, SettingsError> {
        if (
            !onboardingValidator.isValidCustomMacros(
                caloriesKcal = input.caloriesKcal,
                proteinG = input.proteinG,
                carbsG = input.carbsG,
                fatG = input.fatG,
                waterGoalMl = input.waterGoalMl,
            )
        ) {
            return OperationResult.Error(SettingsError.INVALID_INPUT)
        }

        val now = clock.now()
        val nowMs = now.toEpochMilliseconds()
        val today = now.toLocalDateTime(timeZoneProvider()).date

        val updatedGoalType = input.updatedGoalType
        val updatedCreatine = input.isTakingCreatine
        if (updatedGoalType != null || updatedCreatine != null) {
            val existingProfile = profileRepository.observeProfile().firstOrNull()
            if (existingProfile != null) {
                val nextGoalType = updatedGoalType ?: existingProfile.goalType
                val nextCreatine = updatedCreatine ?: existingProfile.isTakingCreatine
                if (existingProfile.goalType != nextGoalType || existingProfile.isTakingCreatine != nextCreatine) {
                    val saveProfileResult = profileRepository.saveProfile(
                        existingProfile.copy(
                            goalType = nextGoalType,
                            isTakingCreatine = nextCreatine,
                            updatedAtEpochMs = nowMs,
                        ),
                    )
                    if (saveProfileResult is OperationResult.Error) {
                        return OperationResult.Error(SettingsError.SAVE_FAILED)
                    }
                }
            }
        }

        val newGoals = DailyGoals(
            effectiveFromDate = today,
            caloriesKcal = input.caloriesKcal,
            proteinG = input.proteinG,
            carbsG = input.carbsG,
            fatG = input.fatG,
            waterGoalMl = input.waterGoalMl,
            isCustomOverride = input.isCustomOverride,
            updatedAtEpochMs = nowMs,
        )

        return when (profileRepository.saveDailyGoals(newGoals)) {
            is OperationResult.Success -> OperationResult.Success(newGoals)
            is OperationResult.Error -> OperationResult.Error(SettingsError.SAVE_FAILED)
        }
    }
}
