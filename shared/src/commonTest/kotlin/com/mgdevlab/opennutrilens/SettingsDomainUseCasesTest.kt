package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileError
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import com.mgdevlab.opennutrilens.features.settings.domain.SettingsError
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateDailyGoalsInput
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateDailyGoalsUseCase
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateProfileMetricsInput
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateProfileMetricsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class SettingsDomainUseCasesTest {

    private val fixedInstant = Instant.parse("2026-12-23T12:00:00Z")
    private val fixedClock = object : Clock {
        override fun now(): Instant = fixedInstant
    }
    private val utcZone: () -> TimeZone = { TimeZone.UTC }
    private val today = LocalDate(2026, 12, 23)
    private val yesterday = LocalDate(2026, 12, 22)
    private val lastWeek = LocalDate(2026, 12, 16)

    @Test
    fun updateDailyGoalsPreservesHistoricalDates() = runTest {
        val repo = InMemoryProfileRepository(
            initialProfile = UserProfile(
                firstName = "Alex",
                sex = BiologicalSex.MALE,
                ageYears = 30,
                heightCm = 180.0,
                weightKg = 80.0,
                activityLevel = ActivityLevel.MODERATELY_ACTIVE,
                goalType = NutritionGoalType.MAINTAIN,
                updatedAtEpochMs = 1_000L,
            ),
            initialGoals = listOf(
                DailyGoals(
                    effectiveFromDate = lastWeek,
                    caloriesKcal = 2400,
                    proteinG = 160,
                    carbsG = 250,
                    fatG = 75,
                    waterGoalMl = 2800,
                    isCustomOverride = false,
                    updatedAtEpochMs = 1_000L,
                ),
            ),
        )
        val useCase = UpdateDailyGoalsUseCase(
            profileRepository = repo,
            onboardingValidator = OnboardingValidator(),
            clock = fixedClock,
            timeZoneProvider = utcZone,
        )

        val result = useCase(
            UpdateDailyGoalsInput(
                caloriesKcal = 2000,
                proteinG = 175,
                carbsG = 180,
                fatG = 60,
                waterGoalMl = 3000,
                isCustomOverride = true,
                updatedGoalType = NutritionGoalType.LOSE_WEIGHT,
            ),
        )

        assertIs<OperationResult.Success<DailyGoals, SettingsError>>(result)
        assertEquals(today, result.data.effectiveFromDate)
        assertEquals(2000, (repo.getDailyGoal(today) as OperationResult.Success).data?.caloriesKcal)
        assertEquals(2400, (repo.getDailyGoal(yesterday) as OperationResult.Success).data?.caloriesKcal)
        assertEquals(2400, (repo.getDailyGoal(lastWeek) as OperationResult.Success).data?.caloriesKcal)
        assertEquals(NutritionGoalType.LOSE_WEIGHT, repo.profileFlow.value?.goalType)
    }

    @Test
    fun updateDailyGoalsRejectsNonPositiveValues() = runTest {
        val repo = InMemoryProfileRepository()
        val useCase = UpdateDailyGoalsUseCase(
            profileRepository = repo,
            onboardingValidator = OnboardingValidator(),
            clock = fixedClock,
            timeZoneProvider = utcZone,
        )

        val result = useCase(
            UpdateDailyGoalsInput(
                caloriesKcal = 0,
                proteinG = 150,
                carbsG = 200,
                fatG = 60,
                waterGoalMl = 2500,
                isCustomOverride = true,
            ),
        )

        assertIs<OperationResult.Error<DailyGoals, SettingsError>>(result)
        assertEquals(SettingsError.INVALID_INPUT, result.error)
    }

    @Test
    fun updateProfileMetricsRecalculatesOnlyWhenRequested() = runTest {
        val initialGoal = DailyGoals(
            effectiveFromDate = lastWeek,
            caloriesKcal = 2200,
            proteinG = 150,
            carbsG = 220,
            fatG = 70,
            waterGoalMl = 2500,
            isCustomOverride = true,
            updatedAtEpochMs = 1_000L,
        )
        val repo = InMemoryProfileRepository(
            initialProfile = UserProfile(
                firstName = "Eva",
                sex = BiologicalSex.FEMALE,
                ageYears = 28,
                heightCm = 165.0,
                weightKg = 62.0,
                activityLevel = ActivityLevel.LIGHTLY_ACTIVE,
                goalType = NutritionGoalType.MAINTAIN,
                updatedAtEpochMs = 1_000L,
            ),
            initialGoals = listOf(initialGoal),
        )
        val tdee = TdeeCalculator()
        val useCase = UpdateProfileMetricsUseCase(
            profileRepository = repo,
            tdeeCalculator = tdee,
            onboardingValidator = OnboardingValidator(),
            clock = fixedClock,
            timeZoneProvider = utcZone,
        )

        // Do not recalculate
        val noRecalc = useCase(
            UpdateProfileMetricsInput(
                biologicalSex = BiologicalSex.FEMALE,
                ageYears = 29,
                heightCm = 165.0,
                weightKg = 64.0,
                activityLevel = ActivityLevel.MODERATELY_ACTIVE,
                recalculateDailyGoals = false,
            ),
        )
        assertIs<OperationResult.Success<*, *>>(noRecalc)
        assertNull(noRecalc.data)
        assertEquals(64.0, repo.profileFlow.value?.weightKg)
        assertEquals(2200, (repo.getDailyGoal(today) as OperationResult.Success).data?.caloriesKcal)

        // Recalculate from today
        val recalc = useCase(
            UpdateProfileMetricsInput(
                biologicalSex = BiologicalSex.FEMALE,
                ageYears = 29,
                heightCm = 165.0,
                weightKg = 68.0,
                activityLevel = ActivityLevel.VERY_ACTIVE,
                recalculateDailyGoals = true,
            ),
        )
        assertIs<OperationResult.Success<*, *>>(recalc)
        val expected = tdee.calculate(
            sex = BiologicalSex.FEMALE,
            ageYears = 29,
            heightCm = 165.0,
            weightKg = 68.0,
            activityLevel = ActivityLevel.VERY_ACTIVE,
            goalType = NutritionGoalType.MAINTAIN,
        )
        assertEquals(expected.caloriesKcal, (repo.getDailyGoal(today) as OperationResult.Success).data?.caloriesKcal)
        assertEquals(2200, (repo.getDailyGoal(yesterday) as OperationResult.Success).data?.caloriesKcal)
    }
}

internal class InMemoryProfileRepository(
    initialProfile: UserProfile? = null,
    initialGoals: List<DailyGoals> = emptyList(),
) : ProfileRepository {

    val profileFlow = MutableStateFlow(initialProfile)
    val goalsFlow = MutableStateFlow(initialGoals.sortedByDescending { it.effectiveFromDate })

    override fun observeProfile(): Flow<UserProfile?> = profileFlow

    override suspend fun saveProfile(profile: UserProfile): OperationResult<Unit, ProfileError> {
        profileFlow.value = profile
        return OperationResult.Success(Unit)
    }

    override fun observeDailyGoal(date: LocalDate): Flow<DailyGoals?> =
        goalsFlow.map { list -> resolveGoalForDate(list, date) }

    override fun observeAllDailyGoals(): Flow<List<DailyGoals>> = goalsFlow

    override suspend fun getDailyGoal(date: LocalDate): OperationResult<DailyGoals?, ProfileError> =
        OperationResult.Success(resolveGoalForDate(goalsFlow.value, date))

    override suspend fun getAllDailyGoals(): OperationResult<List<DailyGoals>, ProfileError> =
        OperationResult.Success(goalsFlow.value)

    override suspend fun saveDailyGoals(goals: DailyGoals): OperationResult<Unit, ProfileError> {
        val updated = goalsFlow.value
            .filterNot { it.effectiveFromDate == goals.effectiveFromDate } + goals
        goalsFlow.value = updated.sortedByDescending { it.effectiveFromDate }
        return OperationResult.Success(Unit)
    }

    override suspend fun clearAll(): OperationResult<Unit, ProfileError> {
        profileFlow.value = null
        goalsFlow.value = emptyList()
        return OperationResult.Success(Unit)
    }

    private fun resolveGoalForDate(goals: List<DailyGoals>, date: LocalDate): DailyGoals? {
        if (goals.isEmpty()) return null
        return goals
            .filter { it.effectiveFromDate <= date }
            .maxByOrNull { it.effectiveFromDate }
            ?: goals.minByOrNull { it.effectiveFromDate }
    }
}
