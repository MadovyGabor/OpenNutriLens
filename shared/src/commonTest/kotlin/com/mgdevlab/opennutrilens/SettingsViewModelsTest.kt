package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyTestResult
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyValidator
import com.mgdevlab.opennutrilens.features.settings.domain.SettingsError
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateDailyGoalsUseCase
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateProfileMetricsUseCase
import com.mgdevlab.opennutrilens.features.settings.presentation.AiSettingsIntent
import com.mgdevlab.opennutrilens.features.settings.presentation.AiSettingsViewModel
import com.mgdevlab.opennutrilens.features.settings.presentation.GoalsSettingsIntent
import com.mgdevlab.opennutrilens.features.settings.presentation.GoalsSettingsViewModel
import com.mgdevlab.opennutrilens.features.settings.presentation.KeyTestUiState
import com.mgdevlab.opennutrilens.features.settings.presentation.ProfileSettingsIntent
import com.mgdevlab.opennutrilens.features.settings.presentation.ProfileSettingsViewModel
import com.mgdevlab.opennutrilens.features.settings.presentation.SettingsViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-23T12:00:00Z")
    }
    private val utcZone: () -> TimeZone = { TimeZone.UTC }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun settingsViewModelCombinesReactiveKeyStatusAndTier() = runTest {
        val profileRepo = InMemoryProfileRepository(
            initialProfile = UserProfile(
                firstName = "Alex",
                sex = BiologicalSex.MALE,
                ageYears = 30,
                heightCm = 180.0,
                weightKg = 75.0,
                activityLevel = ActivityLevel.MODERATELY_ACTIVE,
                goalType = NutritionGoalType.MAINTAIN,
                updatedAtEpochMs = 1L,
            ),
            initialGoals = listOf(
                DailyGoals(
                    effectiveFromDate = LocalDate(2026, 12, 20),
                    caloriesKcal = 2400,
                    proteinG = 150,
                    carbsG = 260,
                    fatG = 75,
                    waterGoalMl = 2650,
                    isCustomOverride = false,
                    updatedAtEpochMs = 1L,
                ),
            ),
        )
        val prefsRepo = FakeAppPreferencesRepository()
        val keyRepo = FakeGeminiKeyRepository()

        val viewModel = SettingsViewModel(
            profileRepository = profileRepo,
            appPreferencesRepository = prefsRepo,
            geminiKeyRepository = keyRepo,
            clock = fixedClock,
            timeZoneProvider = utcZone,
        )
        val collectJob = backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        assertFalse(viewModel.state.value.hasGeminiApiKey)
        assertEquals(AiModelTier.FAST, viewModel.state.value.aiModelTier)

        keyRepo.saveApiKey("AIza-test-key")
        prefsRepo.setAiModelTier(AiModelTier.COMPLEX)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.hasGeminiApiKey)
        assertEquals(AiModelTier.COMPLEX, viewModel.state.value.aiModelTier)
        assertEquals(2400, viewModel.state.value.todayGoals?.caloriesKcal)

        collectJob.cancel()
    }

    @Test
    fun goalsSettingsViewModelSwitchesPlansAndHandlesOverrides() = runTest {
        val profileRepo = InMemoryProfileRepository(
            initialProfile = UserProfile(
                firstName = "Alex",
                sex = BiologicalSex.MALE,
                ageYears = 30,
                heightCm = 180.0,
                weightKg = 80.0,
                activityLevel = ActivityLevel.MODERATELY_ACTIVE,
                goalType = NutritionGoalType.MAINTAIN,
                updatedAtEpochMs = 1L,
            ),
        )
        val tdee = TdeeCalculator()
        val validator = OnboardingValidator()
        val viewModel = GoalsSettingsViewModel(
            profileRepository = profileRepo,
            tdeeCalculator = tdee,
            onboardingValidator = validator,
            updateDailyGoalsUseCase = UpdateDailyGoalsUseCase(
                profileRepository = profileRepo,
                onboardingValidator = validator,
                clock = fixedClock,
                timeZoneProvider = utcZone,
            ),
            clock = fixedClock,
            timeZoneProvider = utcZone,
        )
        advanceUntilIdle()

        viewModel.onIntent(GoalsSettingsIntent.SelectPlan(NutritionGoalType.LOSE_WEIGHT))
        val loseKcal = viewModel.state.value.caloriesInput.toInt()
        assertFalse(viewModel.state.value.isCustomOverride)

        viewModel.onIntent(GoalsSettingsIntent.SelectPlan(NutritionGoalType.GAIN_MUSCLE))
        val gainKcal = viewModel.state.value.caloriesInput.toInt()
        assertTrue(gainKcal > loseKcal)

        // Manual override
        viewModel.onIntent(GoalsSettingsIntent.UpdateCalories("0"))
        assertTrue(viewModel.state.value.isCustomOverride)
        viewModel.onIntent(GoalsSettingsIntent.Save)
        assertNotNull(viewModel.state.value.caloriesError)

        // Reset back to recommended TDEE
        viewModel.onIntent(GoalsSettingsIntent.ResetToRecommended)
        assertFalse(viewModel.state.value.isCustomOverride)
        assertEquals(gainKcal.toString(), viewModel.state.value.caloriesInput)
    }

    @Test
    fun profileSettingsViewModelDefaultsRecalcOffForCustomGoals() = runTest {
        val profileRepo = InMemoryProfileRepository(
            initialProfile = UserProfile(
                firstName = "Mia",
                sex = BiologicalSex.FEMALE,
                ageYears = 27,
                heightCm = 168.0,
                weightKg = 60.0,
                activityLevel = ActivityLevel.MODERATELY_ACTIVE,
                goalType = NutritionGoalType.MAINTAIN,
                updatedAtEpochMs = 1L,
            ),
            initialGoals = listOf(
                DailyGoals(
                    effectiveFromDate = LocalDate(2026, 12, 20),
                    caloriesKcal = 1900,
                    proteinG = 130,
                    carbsG = 190,
                    fatG = 60,
                    waterGoalMl = 2200,
                    isCustomOverride = true,
                    updatedAtEpochMs = 1L,
                ),
            ),
        )
        val tdee = TdeeCalculator()
        val viewModel = ProfileSettingsViewModel(
            profileRepository = profileRepo,
            tdeeCalculator = tdee,
            updateProfileMetricsUseCase = UpdateProfileMetricsUseCase(
                profileRepository = profileRepo,
                tdeeCalculator = tdee,
                onboardingValidator = OnboardingValidator(),
                clock = fixedClock,
                timeZoneProvider = utcZone,
            ),
            clock = fixedClock,
            timeZoneProvider = utcZone,
        )
        advanceUntilIdle()

        assertFalse(viewModel.state.value.recalculateGoals)
        val initialPreview = viewModel.state.value.previewPlan?.caloriesKcal ?: 0
        viewModel.onIntent(ProfileSettingsIntent.UpdateWeight(70.0))
        assertTrue(viewModel.state.value.hasChanges)
        assertTrue((viewModel.state.value.previewPlan?.caloriesKcal ?: 0) > initialPreview)
    }

    @Test
    fun aiSettingsViewModelSavesTestsRemovesKeyAndSwitchesModelTier() = runTest {
        val keyRepo = FakeGeminiKeyRepository()
        val prefsRepo = FakeAppPreferencesRepository()
        val validator = object : GeminiKeyValidator {
            var nextResult: GeminiKeyTestResult = GeminiKeyTestResult.Valid
            override suspend fun testApiKey(apiKey: String, modelTier: AiModelTier): GeminiKeyTestResult = nextResult
        }
        val viewModel = AiSettingsViewModel(
            geminiKeyRepository = keyRepo,
            geminiKeyValidator = validator,
            appPreferencesRepository = prefsRepo,
        )
        advanceUntilIdle()

        viewModel.onIntent(AiSettingsIntent.UpdateApiKey("AIza-valid-123"))
        viewModel.onIntent(AiSettingsIntent.SaveKey)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.hasSavedKey)

        viewModel.onIntent(AiSettingsIntent.TestKey)
        advanceUntilIdle()
        assertEquals(KeyTestUiState.Completed(GeminiKeyTestResult.Valid), viewModel.state.value.testState)

        validator.nextResult = GeminiKeyTestResult.InvalidKey
        viewModel.onIntent(AiSettingsIntent.TestKey)
        advanceUntilIdle()
        assertEquals(KeyTestUiState.Completed(GeminiKeyTestResult.InvalidKey), viewModel.state.value.testState)

        viewModel.onIntent(AiSettingsIntent.SelectModelTier(AiModelTier.COMPLEX))
        advanceUntilIdle()
        assertEquals(AiModelTier.COMPLEX, viewModel.state.value.selectedModelTier)

        viewModel.onIntent(AiSettingsIntent.RequestRemoveKey)
        assertTrue(viewModel.state.value.showRemoveConfirmation)
        viewModel.onIntent(AiSettingsIntent.ConfirmRemoveKey)
        advanceUntilIdle()
        assertFalse(viewModel.state.value.hasSavedKey)
        assertEquals("", viewModel.state.value.apiKeyInput)
        assertEquals(KeyTestUiState.Idle, viewModel.state.value.testState)
    }
}

private class FakeGeminiKeyRepository : GeminiKeyRepository {
    private var stored: String? = null
    private val hasKey = MutableStateFlow(false)

    override fun observeHasApiKey(): Flow<Boolean> = hasKey
    override fun getApiKey(): String? = stored

    override fun saveApiKey(apiKey: String): OperationResult<Unit, SettingsError> {
        val cleaned = apiKey.trim()
        if (cleaned.isEmpty()) return OperationResult.Error(SettingsError.INVALID_INPUT)
        stored = cleaned
        hasKey.value = true
        return OperationResult.Success(Unit)
    }

    override fun clearApiKey(): OperationResult<Unit, SettingsError> {
        stored = null
        hasKey.value = false
        return OperationResult.Success(Unit)
    }

    override fun refreshKeyStatus() {
        hasKey.value = !stored.isNullOrBlank()
    }
}

private class FakeAppPreferencesRepository : AppPreferencesRepository {
    private val flow = MutableStateFlow(AppPreferences())

    override fun observePreferences(): Flow<AppPreferences> = flow

    override suspend fun setLanguageTag(languageTag: String?): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(languageTag = languageTag) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setThemeMode(themeMode: ThemeMode): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(themeMode = themeMode) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setAiModelTier(aiModelTier: AiModelTier): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(aiModelTier = aiModelTier) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(isOnboardingCompleted = completed) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setHealthConnectSyncEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(healthConnectSyncEnabled = enabled) }
        return OperationResult.Success(Unit)
    }
}
