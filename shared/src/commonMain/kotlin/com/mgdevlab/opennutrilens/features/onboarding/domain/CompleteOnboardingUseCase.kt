package com.mgdevlab.opennutrilens.features.onboarding.domain

import com.mgdevlab.opennutrilens.core.domain.error.Error
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * Validated submission payload for completing initial onboarding setup.
 */
data class CompleteOnboardingInput(
    val firstName: String? = null,
    val sex: BiologicalSex,
    val ageYears: Int,
    val heightCm: Double,
    val weightKg: Double,
    val activityLevel: ActivityLevel,
    val goalType: NutritionGoalType,
    val caloriesKcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterGoalMl: Int,
    val isCustomOverride: Boolean,
    val geminiApiKey: String? = null,
    val isTakingCreatine: Boolean = false,
)

/**
 * Typed domain errors returned by [CompleteOnboardingUseCase].
 */
enum class CompleteOnboardingError : Error {
    INVALID_INPUT,
    PROFILE_SAVE_FAILED,
    GOALS_SAVE_FAILED,
    KEY_STORE_FAILED,
    PREFERENCES_SAVE_FAILED,
}

/**
 * Persists the user's initial [UserProfile], date-effective [DailyGoals] for today, optional
 * encrypted Gemini API key, and sets `onboardingCompleted = true`.
 */
class CompleteOnboardingUseCase(
    private val profileRepository: ProfileRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val secureKeyStore: SecureKeyStore,
    private val validator: OnboardingValidator = OnboardingValidator(),
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    suspend operator fun invoke(
        input: CompleteOnboardingInput,
    ): OperationResult<Unit, CompleteOnboardingError> {
        if (
            !validator.isValidBodyMetrics(
                ageYears = input.ageYears,
                heightCm = input.heightCm,
                weightKg = input.weightKg,
            ) ||
            !validator.isValidCustomMacros(
                caloriesKcal = input.caloriesKcal,
                proteinG = input.proteinG,
                carbsG = input.carbsG,
                fatG = input.fatG,
                waterGoalMl = input.waterGoalMl,
            )
        ) {
            return OperationResult.Error(CompleteOnboardingError.INVALID_INPUT)
        }

        val now = clock.now()
        val nowEpochMs = now.toEpochMilliseconds()
        val today = clock.todayIn(timeZoneProvider())
        val normalizedName = input.firstName?.trim()?.ifEmpty { null }
        val normalizedKey = input.geminiApiKey?.trim()?.ifEmpty { null }

        val profile = UserProfile(
            sex = input.sex,
            ageYears = input.ageYears,
            heightCm = input.heightCm,
            weightKg = input.weightKg,
            activityLevel = input.activityLevel,
            goalType = input.goalType,
            updatedAtEpochMs = nowEpochMs,
            firstName = normalizedName,
            isTakingCreatine = input.isTakingCreatine,
        )
        if (profileRepository.saveProfile(profile) is OperationResult.Error) {
            return OperationResult.Error(CompleteOnboardingError.PROFILE_SAVE_FAILED)
        }

        val goals = DailyGoals(
            effectiveFromDate = today,
            caloriesKcal = input.caloriesKcal,
            proteinG = input.proteinG,
            carbsG = input.carbsG,
            fatG = input.fatG,
            waterGoalMl = input.waterGoalMl,
            isCustomOverride = input.isCustomOverride,
            updatedAtEpochMs = nowEpochMs,
        )
        if (profileRepository.saveDailyGoals(goals) is OperationResult.Error) {
            return OperationResult.Error(CompleteOnboardingError.GOALS_SAVE_FAILED)
        }

        if (normalizedKey != null) {
            try {
                secureKeyStore.putString(SecureKeyStore.GEMINI_API_KEY, normalizedKey)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                return OperationResult.Error(CompleteOnboardingError.KEY_STORE_FAILED)
            }
        }

        if (appPreferencesRepository.setOnboardingCompleted(true) is OperationResult.Error) {
            return OperationResult.Error(CompleteOnboardingError.PREFERENCES_SAVE_FAILED)
        }

        return OperationResult.Success(Unit)
    }
}
