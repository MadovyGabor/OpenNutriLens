package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore
import com.mgdevlab.opennutrilens.features.onboarding.domain.CompleteOnboardingUseCase
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.onboarding.presentation.OnboardingEffect
import com.mgdevlab.opennutrilens.features.onboarding.presentation.OnboardingIntent
import com.mgdevlab.opennutrilens.features.onboarding.presentation.OnboardingStep
import com.mgdevlab.opennutrilens.features.onboarding.presentation.OnboardingViewModel
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileError
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun nineStepFlowNavigatesCalculatesPlanAndCompletesWhenSkippingApiKey() = runTest(testDispatcher) {
        val prefsRepo = FakeAppPreferencesRepository()
        val profileRepo = FakeProfileRepository()
        val keyStore = FakeSecureKeyStore()
        val fixedClock = FixedClock(Instant.fromEpochMilliseconds(1_770_000_000_000L))

        val viewModel = createViewModel(
            prefsRepo = prefsRepo,
            profileRepo = profileRepo,
            keyStore = keyStore,
            clock = fixedClock,
        )

        // Step 0: WELCOME (header hidden, cannot go back)
        assertEquals(OnboardingStep.WELCOME, viewModel.state.value.currentStep)
        assertFalse(viewModel.state.value.showStepHeader)
        assertFalse(viewModel.state.value.canGoBack)
        assertEquals(0, viewModel.state.value.progressStepIndex)
        assertEquals(8, viewModel.state.value.progressTotalSteps)

        viewModel.onIntent(OnboardingIntent.PreviousStep)
        assertEquals(OnboardingStep.WELCOME, viewModel.state.value.currentStep)

        // WELCOME -> GOAL (1 / 8)
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.GOAL, viewModel.state.value.currentStep)
        assertTrue(viewModel.state.value.showStepHeader)
        assertTrue(viewModel.state.value.canGoBack)
        assertEquals(1, viewModel.state.value.progressStepIndex)
        viewModel.onIntent(OnboardingIntent.SelectGoal(NutritionGoalType.LOSE_WEIGHT))

        // Back from GOAL returns to WELCOME, Next returns to GOAL
        viewModel.onIntent(OnboardingIntent.PreviousStep)
        assertEquals(OnboardingStep.WELCOME, viewModel.state.value.currentStep)
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.GOAL, viewModel.state.value.currentStep)

        // GOAL -> GENDER (2 / 8)
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.GENDER, viewModel.state.value.currentStep)
        assertEquals(2, viewModel.state.value.progressStepIndex)
        viewModel.onIntent(OnboardingIntent.SelectSex(BiologicalSex.MALE))

        // GENDER -> AGE (3 / 8)
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.AGE, viewModel.state.value.currentStep)
        assertEquals(3, viewModel.state.value.progressStepIndex)
        viewModel.onIntent(OnboardingIntent.UpdateAge(30))

        // AGE -> HEIGHT (4 / 8)
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.HEIGHT, viewModel.state.value.currentStep)
        assertEquals(4, viewModel.state.value.progressStepIndex)
        viewModel.onIntent(OnboardingIntent.UpdateHeight(180))

        // HEIGHT -> WEIGHT (5 / 8)
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.WEIGHT, viewModel.state.value.currentStep)
        assertEquals(5, viewModel.state.value.progressStepIndex)
        viewModel.onIntent(OnboardingIntent.UpdateWeight(80.0))

        // WEIGHT -> ACTIVITY (6 / 8)
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.ACTIVITY, viewModel.state.value.currentStep)
        assertEquals(6, viewModel.state.value.progressStepIndex)
        viewModel.onIntent(OnboardingIntent.SelectActivityLevel(ActivityLevel.MODERATELY_ACTIVE))

        // ACTIVITY -> PLAN_SUMMARY (7 / 8) calculates recommended plan
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.PLAN_SUMMARY, viewModel.state.value.currentStep)
        assertEquals(7, viewModel.state.value.progressStepIndex)
        val plan = viewModel.state.value.calculatedPlan
        assertNotNull(plan)
        assertEquals(2207, plan.caloriesKcal) // 2759 * 0.80 = 2207.2

        // Back from PLAN_SUMMARY -> ACTIVITY, then forward again
        viewModel.onIntent(OnboardingIntent.PreviousStep)
        assertEquals(OnboardingStep.ACTIVITY, viewModel.state.value.currentStep)
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.PLAN_SUMMARY, viewModel.state.value.currentStep)

        // PLAN_SUMMARY -> API_KEY (8 / 8)
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.API_KEY, viewModel.state.value.currentStep)
        assertEquals(8, viewModel.state.value.progressStepIndex)

        assertFalse(viewModel.state.value.isApiGuideExpanded)
        viewModel.onIntent(OnboardingIntent.ToggleApiGuide)
        assertTrue(viewModel.state.value.isApiGuideExpanded)
        viewModel.onIntent(OnboardingIntent.ToggleApiGuide)
        assertFalse(viewModel.state.value.isApiGuideExpanded)

        // Skip API key -> persists profile (firstName = null) + goals + onboardingCompleted
        viewModel.onIntent(OnboardingIntent.SkipApiKey)
        advanceUntilIdle()

        assertEquals(OnboardingEffect.OnboardingCompleted, viewModel.effects.first())
        assertTrue(prefsRepo.current.isOnboardingCompleted)
        assertNull(profileRepo.savedProfile?.firstName)
        assertEquals(30, profileRepo.savedProfile?.ageYears)
        assertEquals(180.0, profileRepo.savedProfile?.heightCm)
        assertEquals(80.0, profileRepo.savedProfile?.weightKg)
        assertEquals(2207, profileRepo.savedGoals?.caloriesKcal)
        assertFalse(profileRepo.savedGoals?.isCustomOverride ?: true)
        assertNull(keyStore.getString(SecureKeyStore.GEMINI_API_KEY))
        assertEquals(0, keyStore.putCalls)
    }

    @Test
    fun apiKeyValidationToggleVisibilityAndPersistenceSaveTrimmedKey() = runTest(testDispatcher) {
        val prefsRepo = FakeAppPreferencesRepository()
        val profileRepo = FakeProfileRepository()
        val keyStore = FakeSecureKeyStore()
        val fixedClock = FixedClock(Instant.fromEpochMilliseconds(1_770_000_000_000L))

        val viewModel = createViewModel(prefsRepo, profileRepo, keyStore, fixedClock)

        viewModel.onIntent(OnboardingIntent.NextStep) // GOAL
        viewModel.onIntent(OnboardingIntent.SelectGoal(NutritionGoalType.MAINTAIN))
        viewModel.onIntent(OnboardingIntent.NextStep) // GENDER
        viewModel.onIntent(OnboardingIntent.SelectSex(BiologicalSex.FEMALE))
        viewModel.onIntent(OnboardingIntent.NextStep) // AGE
        viewModel.onIntent(OnboardingIntent.UpdateAge(27))
        viewModel.onIntent(OnboardingIntent.NextStep) // HEIGHT
        viewModel.onIntent(OnboardingIntent.UpdateHeight(168))
        viewModel.onIntent(OnboardingIntent.NextStep) // WEIGHT
        viewModel.onIntent(OnboardingIntent.UpdateWeight(62.0))
        viewModel.onIntent(OnboardingIntent.NextStep) // ACTIVITY
        viewModel.onIntent(OnboardingIntent.SelectActivityLevel(ActivityLevel.MODERATELY_ACTIVE))
        viewModel.onIntent(OnboardingIntent.NextStep) // PLAN_SUMMARY
        viewModel.onIntent(OnboardingIntent.NextStep) // API_KEY
        assertEquals(OnboardingStep.API_KEY, viewModel.state.value.currentStep)

        // Blank API key sets validation error and blocks completion
        viewModel.onIntent(OnboardingIntent.UpdateApiKey("   "))
        viewModel.onIntent(OnboardingIntent.CompleteWithApiKey)
        assertNotNull(viewModel.state.value.apiKeyError)
        assertFalse(prefsRepo.current.isOnboardingCompleted)

        // Visibility toggle flips flag
        assertFalse(viewModel.state.value.isApiKeyVisible)
        viewModel.onIntent(OnboardingIntent.ToggleApiKeyVisibility)
        assertTrue(viewModel.state.value.isApiKeyVisible)

        // Updating key clears error and persists trimmed value
        viewModel.onIntent(OnboardingIntent.UpdateApiKey("  AIzaTestSecretKey123  "))
        assertNull(viewModel.state.value.apiKeyError)
        viewModel.onIntent(OnboardingIntent.CompleteWithApiKey)
        advanceUntilIdle()

        assertEquals(OnboardingEffect.OnboardingCompleted, viewModel.effects.first())
        assertEquals("AIzaTestSecretKey123", keyStore.getString(SecureKeyStore.GEMINI_API_KEY))
        assertEquals(1, keyStore.putCalls)
        assertNull(profileRepo.savedProfile?.firstName)
        assertEquals(viewModel.state.value.calculatedPlan?.caloriesKcal, profileRepo.savedGoals?.caloriesKcal)
        assertFalse(profileRepo.savedGoals?.isCustomOverride ?: true)
        assertTrue(prefsRepo.current.isOnboardingCompleted)
    }

    @Test
    fun metricUpdatesClampOutOfRangeValuesAndIgnoreNonFiniteWeight() = runTest(testDispatcher) {
        val viewModel = createViewModel(
            prefsRepo = FakeAppPreferencesRepository(),
            profileRepo = FakeProfileRepository(),
            keyStore = FakeSecureKeyStore(),
            clock = FixedClock(Instant.fromEpochMilliseconds(1_770_000_000_000L)),
        )

        viewModel.onIntent(OnboardingIntent.UpdateAge(5))
        assertEquals(OnboardingValidator.MIN_AGE_YEARS, viewModel.state.value.ageYears)
        viewModel.onIntent(OnboardingIntent.UpdateAge(200))
        assertEquals(OnboardingValidator.MAX_AGE_YEARS, viewModel.state.value.ageYears)

        viewModel.onIntent(OnboardingIntent.UpdateHeight(50))
        assertEquals(OnboardingValidator.MIN_HEIGHT_CM.toInt(), viewModel.state.value.heightCm)
        viewModel.onIntent(OnboardingIntent.UpdateHeight(300))
        assertEquals(OnboardingValidator.MAX_HEIGHT_CM.toInt(), viewModel.state.value.heightCm)

        viewModel.onIntent(OnboardingIntent.UpdateWeight(10.0))
        assertEquals(OnboardingValidator.MIN_WEIGHT_KG, viewModel.state.value.weightKg)
        viewModel.onIntent(OnboardingIntent.UpdateWeight(350.0))
        assertEquals(OnboardingValidator.MAX_WEIGHT_KG, viewModel.state.value.weightKg)

        viewModel.onIntent(OnboardingIntent.UpdateWeight(72.34))
        assertEquals(72.3, viewModel.state.value.weightKg)
        viewModel.onIntent(OnboardingIntent.UpdateWeight(Double.NaN))
        assertEquals(72.3, viewModel.state.value.weightKg)
        viewModel.onIntent(OnboardingIntent.UpdateWeight(Double.POSITIVE_INFINITY))
        assertEquals(72.3, viewModel.state.value.weightKg)
    }

    @Test
    fun saveFailureEmitsErrorEffectAndKeepsOnboardingIncomplete() = runTest(testDispatcher) {
        val prefsRepo = FakeAppPreferencesRepository()
        val profileRepo = FakeProfileRepository(failOnSave = true)
        val keyStore = FakeSecureKeyStore()
        val fixedClock = FixedClock(Instant.fromEpochMilliseconds(1_770_000_000_000L))

        val viewModel = createViewModel(prefsRepo, profileRepo, keyStore, fixedClock)

        viewModel.onIntent(OnboardingIntent.NextStep) // GOAL
        viewModel.onIntent(OnboardingIntent.NextStep) // GENDER
        viewModel.onIntent(OnboardingIntent.NextStep) // AGE
        viewModel.onIntent(OnboardingIntent.UpdateAge(30))
        viewModel.onIntent(OnboardingIntent.NextStep) // HEIGHT
        viewModel.onIntent(OnboardingIntent.UpdateHeight(180))
        viewModel.onIntent(OnboardingIntent.NextStep) // WEIGHT
        viewModel.onIntent(OnboardingIntent.UpdateWeight(80.0))
        viewModel.onIntent(OnboardingIntent.NextStep) // ACTIVITY
        viewModel.onIntent(OnboardingIntent.NextStep) // PLAN_SUMMARY
        viewModel.onIntent(OnboardingIntent.NextStep) // API_KEY
        viewModel.onIntent(OnboardingIntent.SkipApiKey)
        advanceUntilIdle()

        val effect = viewModel.effects.first()
        assertTrue(effect is OnboardingEffect.ShowError)
        assertFalse(prefsRepo.current.isOnboardingCompleted)
        assertFalse(viewModel.state.value.isSubmitting)
    }

    @Test
    fun bodyRecompGoalCalculatesMildDeficitHighProteinPlanAndSanitizesApiKeyNewlines() = runTest(testDispatcher) {
        val prefsRepo = FakeAppPreferencesRepository()
        val profileRepo = FakeProfileRepository()
        val keyStore = FakeSecureKeyStore()
        val fixedClock = FixedClock(Instant.fromEpochMilliseconds(1_770_000_000_000L))

        val viewModel = createViewModel(prefsRepo, profileRepo, keyStore, fixedClock)

        viewModel.onIntent(OnboardingIntent.NextStep) // GOAL
        viewModel.onIntent(OnboardingIntent.SelectGoal(NutritionGoalType.BODY_RECOMP))
        viewModel.onIntent(OnboardingIntent.NextStep) // GENDER
        viewModel.onIntent(OnboardingIntent.SelectSex(BiologicalSex.MALE))
        viewModel.onIntent(OnboardingIntent.NextStep) // AGE
        viewModel.onIntent(OnboardingIntent.UpdateAge(30))
        viewModel.onIntent(OnboardingIntent.NextStep) // HEIGHT
        viewModel.onIntent(OnboardingIntent.UpdateHeight(180))
        viewModel.onIntent(OnboardingIntent.NextStep) // WEIGHT
        viewModel.onIntent(OnboardingIntent.UpdateWeight(80.0))
        viewModel.onIntent(OnboardingIntent.NextStep) // ACTIVITY
        viewModel.onIntent(OnboardingIntent.SelectActivityLevel(ActivityLevel.MODERATELY_ACTIVE))
        viewModel.onIntent(OnboardingIntent.NextStep) // PLAN_SUMMARY

        val plan = viewModel.state.value.calculatedPlan
        assertNotNull(plan)
        assertEquals(2621, plan.caloriesKcal)
        assertEquals(160, plan.proteinG)
        assertEquals(82, plan.fatG)
        assertEquals(311, plan.carbsG)

        viewModel.onIntent(OnboardingIntent.NextStep) // API_KEY
        viewModel.onIntent(OnboardingIntent.UpdateApiKey("AIzaLine1\nLine2\r\nKey"))
        assertEquals("AIzaLine1Line2Key", viewModel.state.value.apiKeyInput)

        viewModel.onIntent(OnboardingIntent.CompleteWithApiKey)
        advanceUntilIdle()

        assertEquals(OnboardingEffect.OnboardingCompleted, viewModel.effects.first())
        assertEquals(NutritionGoalType.BODY_RECOMP, profileRepo.savedProfile?.goalType)
        assertEquals(2621, profileRepo.savedGoals?.caloriesKcal)
        assertEquals(160, profileRepo.savedGoals?.proteinG)
        assertEquals("AIzaLine1Line2Key", keyStore.getString(SecureKeyStore.GEMINI_API_KEY))
        assertTrue(prefsRepo.current.isOnboardingCompleted)
    }

    @Test
    fun creatineToggleAddsFiveHundredMlWaterOnGainMuscleAndBodyRecompAndPersistsBonus() = runTest(testDispatcher) {
        val prefsRepo = FakeAppPreferencesRepository()
        val profileRepo = FakeProfileRepository()
        val keyStore = FakeSecureKeyStore()
        val fixedClock = FixedClock(Instant.fromEpochMilliseconds(1_770_000_000_000L))

        val viewModel = createViewModel(prefsRepo, profileRepo, keyStore, fixedClock)

        // BODY_RECOMP supports creatine toggle
        viewModel.onIntent(OnboardingIntent.NextStep) // GOAL
        viewModel.onIntent(OnboardingIntent.SelectGoal(NutritionGoalType.BODY_RECOMP))
        assertTrue(viewModel.state.value.supportsCreatineToggle)
        viewModel.onIntent(OnboardingIntent.NextStep) // GENDER
        viewModel.onIntent(OnboardingIntent.SelectSex(BiologicalSex.MALE))
        viewModel.onIntent(OnboardingIntent.NextStep) // AGE
        viewModel.onIntent(OnboardingIntent.UpdateAge(30))
        viewModel.onIntent(OnboardingIntent.NextStep) // HEIGHT
        viewModel.onIntent(OnboardingIntent.UpdateHeight(180))
        viewModel.onIntent(OnboardingIntent.NextStep) // WEIGHT
        viewModel.onIntent(OnboardingIntent.UpdateWeight(80.0))
        viewModel.onIntent(OnboardingIntent.NextStep) // ACTIVITY
        viewModel.onIntent(OnboardingIntent.SelectActivityLevel(ActivityLevel.MODERATELY_ACTIVE))
        viewModel.onIntent(OnboardingIntent.NextStep) // PLAN_SUMMARY

        assertEquals(2800, viewModel.state.value.calculatedPlan?.waterGoalMl)
        viewModel.onIntent(OnboardingIntent.ToggleCreatine)
        assertTrue(viewModel.state.value.isTakingCreatine)
        assertEquals(3300, viewModel.state.value.calculatedPlan?.waterGoalMl)

        // Toggling off restores base water goal
        viewModel.onIntent(OnboardingIntent.ToggleCreatine)
        assertFalse(viewModel.state.value.isTakingCreatine)
        assertEquals(2800, viewModel.state.value.calculatedPlan?.waterGoalMl)

        // Switch to GAIN_MUSCLE, re-calculate, enable creatine, and persist
        viewModel.onIntent(OnboardingIntent.SelectGoal(NutritionGoalType.GAIN_MUSCLE))
        assertTrue(viewModel.state.value.supportsCreatineToggle)
        viewModel.onIntent(OnboardingIntent.PreviousStep) // ACTIVITY
        viewModel.onIntent(OnboardingIntent.NextStep) // PLAN_SUMMARY
        assertEquals(2800, viewModel.state.value.calculatedPlan?.waterGoalMl)
        viewModel.onIntent(OnboardingIntent.ToggleCreatine)
        assertTrue(viewModel.state.value.isTakingCreatine)
        assertEquals(3300, viewModel.state.value.calculatedPlan?.waterGoalMl)

        viewModel.onIntent(OnboardingIntent.NextStep) // API_KEY
        viewModel.onIntent(OnboardingIntent.SkipApiKey)
        advanceUntilIdle()

        assertEquals(OnboardingEffect.OnboardingCompleted, viewModel.effects.first())
        assertEquals(3300, profileRepo.savedGoals?.waterGoalMl)
    }

    @Test
    fun switchingGoalToLoseWeightOrMaintainResetsCreatineAndIgnoresToggle() = runTest(testDispatcher) {
        val prefsRepo = FakeAppPreferencesRepository()
        val profileRepo = FakeProfileRepository()
        val keyStore = FakeSecureKeyStore()
        val fixedClock = FixedClock(Instant.fromEpochMilliseconds(1_770_000_000_000L))

        val viewModel = createViewModel(prefsRepo, profileRepo, keyStore, fixedClock)

        viewModel.onIntent(OnboardingIntent.NextStep) // GOAL
        viewModel.onIntent(OnboardingIntent.SelectGoal(NutritionGoalType.GAIN_MUSCLE))
        viewModel.onIntent(OnboardingIntent.NextStep) // GENDER
        viewModel.onIntent(OnboardingIntent.NextStep) // AGE
        viewModel.onIntent(OnboardingIntent.UpdateAge(30))
        viewModel.onIntent(OnboardingIntent.NextStep) // HEIGHT
        viewModel.onIntent(OnboardingIntent.UpdateHeight(180))
        viewModel.onIntent(OnboardingIntent.NextStep) // WEIGHT
        viewModel.onIntent(OnboardingIntent.UpdateWeight(80.0))
        viewModel.onIntent(OnboardingIntent.NextStep) // ACTIVITY
        viewModel.onIntent(OnboardingIntent.NextStep) // PLAN_SUMMARY
        viewModel.onIntent(OnboardingIntent.ToggleCreatine)
        assertTrue(viewModel.state.value.isTakingCreatine)
        assertEquals(3300, viewModel.state.value.calculatedPlan?.waterGoalMl)

        // Switching back to LOSE_WEIGHT clears creatine and blocks ToggleCreatine
        viewModel.onIntent(OnboardingIntent.SelectGoal(NutritionGoalType.LOSE_WEIGHT))
        assertFalse(viewModel.state.value.isTakingCreatine)
        assertFalse(viewModel.state.value.supportsCreatineToggle)
        viewModel.onIntent(OnboardingIntent.ToggleCreatine)
        assertFalse(viewModel.state.value.isTakingCreatine)

        // Switching to MAINTAIN also disallows creatine and saves base 2800 ml
        viewModel.onIntent(OnboardingIntent.SelectGoal(NutritionGoalType.MAINTAIN))
        assertFalse(viewModel.state.value.isTakingCreatine)
        assertFalse(viewModel.state.value.supportsCreatineToggle)
        viewModel.onIntent(OnboardingIntent.ToggleCreatine)
        assertFalse(viewModel.state.value.isTakingCreatine)

        viewModel.onIntent(OnboardingIntent.PreviousStep) // ACTIVITY
        viewModel.onIntent(OnboardingIntent.NextStep) // PLAN_SUMMARY
        assertEquals(2800, viewModel.state.value.calculatedPlan?.waterGoalMl)

        viewModel.onIntent(OnboardingIntent.NextStep) // API_KEY
        viewModel.onIntent(OnboardingIntent.SkipApiKey)
        advanceUntilIdle()

        assertEquals(OnboardingEffect.OnboardingCompleted, viewModel.effects.first())
        assertEquals(2800, profileRepo.savedGoals?.waterGoalMl)
    }

    private fun createViewModel(
        prefsRepo: FakeAppPreferencesRepository,
        profileRepo: FakeProfileRepository,
        keyStore: FakeSecureKeyStore,
        clock: Clock,
    ): OnboardingViewModel {
        val validator = OnboardingValidator()
        val calculator = TdeeCalculator()
        val useCase = CompleteOnboardingUseCase(
            profileRepository = profileRepo,
            appPreferencesRepository = prefsRepo,
            secureKeyStore = keyStore,
            validator = validator,
            clock = clock,
            timeZoneProvider = { TimeZone.UTC },
        )
        return OnboardingViewModel(
            tdeeCalculator = calculator,
            onboardingValidator = validator,
            completeOnboardingUseCase = useCase,
        )
    }

    private class FixedClock(private val fixedNow: Instant) : Clock {
        override fun now(): Instant = fixedNow
    }

    private class FakeSecureKeyStore : SecureKeyStore {
        private val map = mutableMapOf<String, String>()
        var putCalls = 0
            private set

        override fun getString(key: String): String? = map[key]

        override fun putString(key: String, value: String) {
            putCalls++
            map[key] = value
        }

        override fun remove(key: String) {
            map.remove(key)
        }
    }

    private class FakeAppPreferencesRepository : AppPreferencesRepository {
        private val flow = MutableStateFlow(AppPreferences())
        val current: AppPreferences get() = flow.value

        override fun observePreferences(): Flow<AppPreferences> = flow

        override suspend fun setLanguageTag(languageTag: String?): OperationResult<Unit, AppPreferencesError> {
            flow.value = flow.value.copy(languageTag = languageTag)
            return OperationResult.Success(Unit)
        }

        override suspend fun setThemeMode(themeMode: ThemeMode): OperationResult<Unit, AppPreferencesError> {
            flow.value = flow.value.copy(themeMode = themeMode)
            return OperationResult.Success(Unit)
        }

        override suspend fun setAiModelTier(aiModelTier: AiModelTier): OperationResult<Unit, AppPreferencesError> {
            flow.value = flow.value.copy(aiModelTier = aiModelTier)
            return OperationResult.Success(Unit)
        }

        override suspend fun setOnboardingCompleted(completed: Boolean): OperationResult<Unit, AppPreferencesError> {
            flow.value = flow.value.copy(isOnboardingCompleted = completed)
            return OperationResult.Success(Unit)
        }

        override suspend fun setHealthConnectSyncEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
            flow.value = flow.value.copy(healthConnectSyncEnabled = enabled)
            return OperationResult.Success(Unit)
        }

        override suspend fun setModelOverrides(
            fastModelId: String?,
            complexModelId: String?,
            liteModelId: String?,
        ): OperationResult<Unit, AppPreferencesError> {
            flow.value = flow.value.copy(
                liteModelIdOverride = liteModelId,
                fastModelIdOverride = fastModelId,
                complexModelIdOverride = complexModelId,
            )
            return OperationResult.Success(Unit)
        }
    }

    private class FakeProfileRepository(
        private val failOnSave: Boolean = false,
    ) : ProfileRepository {
        private val profileFlow = MutableStateFlow<UserProfile?>(null)
        private val goalsFlow = MutableStateFlow<DailyGoals?>(null)

        val savedProfile: UserProfile? get() = profileFlow.value
        val savedGoals: DailyGoals? get() = goalsFlow.value

        override fun observeProfile(): Flow<UserProfile?> = profileFlow

        override suspend fun saveProfile(profile: UserProfile): OperationResult<Unit, ProfileError> {
            if (failOnSave) return OperationResult.Error(ProfileError.WRITE_FAILED)
            profileFlow.value = profile
            return OperationResult.Success(Unit)
        }

        override fun observeDailyGoal(date: LocalDate): Flow<DailyGoals?> = goalsFlow

        override fun observeAllDailyGoals(): Flow<List<DailyGoals>> =
            goalsFlow.map { listOfNotNull(it) }

        override suspend fun getDailyGoal(date: LocalDate): OperationResult<DailyGoals?, ProfileError> =
            OperationResult.Success(goalsFlow.value)

        override suspend fun getAllDailyGoals(): OperationResult<List<DailyGoals>, ProfileError> =
            OperationResult.Success(listOfNotNull(goalsFlow.value))

        override suspend fun saveDailyGoals(goals: DailyGoals): OperationResult<Unit, ProfileError> {
            if (failOnSave) return OperationResult.Error(ProfileError.WRITE_FAILED)
            goalsFlow.value = goals
            return OperationResult.Success(Unit)
        }

        override suspend fun clearAll(): OperationResult<Unit, ProfileError> {
            profileFlow.value = null
            goalsFlow.value = null
            return OperationResult.Success(Unit)
        }
    }
}
