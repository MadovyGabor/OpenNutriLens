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
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
    fun wizardValidatesStepsCalculatesPlanAndCompletesWhenSkippingApiKey() = runTest(testDispatcher) {
        val prefsRepo = FakeAppPreferencesRepository()
        val profileRepo = FakeProfileRepository()
        val keyStore = FakeSecureKeyStore()
        val appliedLocales = mutableListOf<String>()
        val fixedClock = FixedClock(Instant.fromEpochMilliseconds(1_770_000_000_000L))

        val viewModel = createViewModel(
            prefsRepo = prefsRepo,
            profileRepo = profileRepo,
            keyStore = keyStore,
            clock = fixedClock,
            applyLocaleImmediately = { appliedLocales.add(it) },
        )
        advanceUntilIdle()

        assertEquals(OnboardingStep.LANGUAGE, viewModel.state.value.currentStep)

        viewModel.onIntent(OnboardingIntent.SelectLanguage("hu"))
        viewModel.onIntent(OnboardingIntent.UpdateFirstName("  Gábor  "))
        advanceUntilIdle()
        assertEquals(listOf("hu"), appliedLocales)
        assertEquals("hu", prefsRepo.current.languageTag)

        // Step 1 -> Step 2
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.GOAL, viewModel.state.value.currentStep)
        viewModel.onIntent(OnboardingIntent.SelectGoal(NutritionGoalType.LOSE_WEIGHT))

        // Step 2 -> Step 3
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.BODY_METRICS, viewModel.state.value.currentStep)

        // Invalid metrics block advancement and show inline errors
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.BODY_METRICS, viewModel.state.value.currentStep)
        assertNotNull(viewModel.state.value.ageError)
        assertNotNull(viewModel.state.value.heightError)
        assertNotNull(viewModel.state.value.weightError)

        // Valid metrics clear errors and advance to Step 4
        viewModel.onIntent(OnboardingIntent.SelectSex(BiologicalSex.MALE))
        viewModel.onIntent(OnboardingIntent.UpdateAge("30"))
        viewModel.onIntent(OnboardingIntent.UpdateHeight("180"))
        viewModel.onIntent(OnboardingIntent.UpdateWeight("80"))
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.ACTIVITY, viewModel.state.value.currentStep)

        // Step 4 -> Step 5 calculates recommended plan
        viewModel.onIntent(OnboardingIntent.SelectActivityLevel(ActivityLevel.MODERATELY_ACTIVE))
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.PLAN_SUMMARY, viewModel.state.value.currentStep)
        val plan = viewModel.state.value.calculatedPlan
        assertNotNull(plan)
        assertEquals(2207, plan.caloriesKcal) // 2759 * 0.80 = 2207.2

        // Test Back navigation and return
        viewModel.onIntent(OnboardingIntent.PreviousStep)
        assertEquals(OnboardingStep.ACTIVITY, viewModel.state.value.currentStep)
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.PLAN_SUMMARY, viewModel.state.value.currentStep)

        // Step 5 -> Step 6
        viewModel.onIntent(OnboardingIntent.NextStep)
        assertEquals(OnboardingStep.API_KEY, viewModel.state.value.currentStep)

        // Skip API key -> persists profile + goals + onboardingCompleted, leaves KeyStore untouched
        viewModel.onIntent(OnboardingIntent.SkipApiKey)
        advanceUntilIdle()

        val effect = viewModel.effects.first()
        assertEquals(OnboardingEffect.OnboardingCompleted, effect)
        assertTrue(prefsRepo.current.isOnboardingCompleted)
        assertEquals("Gábor", profileRepo.savedProfile?.firstName)
        assertEquals(2207, profileRepo.savedGoals?.caloriesKcal)
        assertFalse(profileRepo.savedGoals?.isCustomOverride ?: true)
        assertNull(keyStore.getString(SecureKeyStore.GEMINI_API_KEY))
        assertEquals(0, keyStore.putCalls)
    }

    @Test
    fun customFineTuningAndApiKeyPersistenceSaveExpectedValues() = runTest(testDispatcher) {
        val prefsRepo = FakeAppPreferencesRepository()
        val profileRepo = FakeProfileRepository()
        val keyStore = FakeSecureKeyStore()
        val fixedClock = FixedClock(Instant.fromEpochMilliseconds(1_770_000_000_000L))

        val viewModel = createViewModel(prefsRepo, profileRepo, keyStore, fixedClock)
        advanceUntilIdle()

        viewModel.onIntent(OnboardingIntent.NextStep) // GOAL
        viewModel.onIntent(OnboardingIntent.NextStep) // BODY_METRICS
        viewModel.onIntent(OnboardingIntent.SelectSex(BiologicalSex.FEMALE))
        viewModel.onIntent(OnboardingIntent.UpdateAge("27"))
        viewModel.onIntent(OnboardingIntent.UpdateHeight("168"))
        viewModel.onIntent(OnboardingIntent.UpdateWeight("62"))
        viewModel.onIntent(OnboardingIntent.NextStep) // ACTIVITY
        viewModel.onIntent(OnboardingIntent.NextStep) // PLAN_SUMMARY

        viewModel.onIntent(OnboardingIntent.ToggleFineTuning)
        assertTrue(viewModel.state.value.isFineTuningExpanded)

        viewModel.onIntent(OnboardingIntent.UpdateCustomCalories("1950"))
        assertTrue(viewModel.state.value.isCustomOverride)
        assertEquals(1950, viewModel.state.value.displayCaloriesKcal)

        // Reset restores calculated calories
        val recommendedCalories = viewModel.state.value.calculatedPlan!!.caloriesKcal
        viewModel.onIntent(OnboardingIntent.ResetCustomMacros)
        assertFalse(viewModel.state.value.isCustomOverride)
        assertEquals(recommendedCalories, viewModel.state.value.displayCaloriesKcal)

        // Apply custom override again
        viewModel.onIntent(OnboardingIntent.UpdateCustomCalories("1950"))
        viewModel.onIntent(OnboardingIntent.NextStep) // API_KEY
        assertEquals(OnboardingStep.API_KEY, viewModel.state.value.currentStep)

        viewModel.onIntent(OnboardingIntent.UpdateApiKey("  AIzaTestSecretKey123  "))
        viewModel.onIntent(OnboardingIntent.CompleteWithApiKey)
        advanceUntilIdle()

        assertEquals(OnboardingEffect.OnboardingCompleted, viewModel.effects.first())
        assertEquals("AIzaTestSecretKey123", keyStore.getString(SecureKeyStore.GEMINI_API_KEY))
        assertEquals(1950, profileRepo.savedGoals?.caloriesKcal)
        assertTrue(profileRepo.savedGoals?.isCustomOverride == true)
        assertTrue(prefsRepo.current.isOnboardingCompleted)
    }

    @Test
    fun saveFailureEmitsErrorEffectAndKeepsOnboardingIncomplete() = runTest(testDispatcher) {
        val prefsRepo = FakeAppPreferencesRepository()
        val profileRepo = FakeProfileRepository(failOnSave = true)
        val keyStore = FakeSecureKeyStore()
        val fixedClock = FixedClock(Instant.fromEpochMilliseconds(1_770_000_000_000L))

        val viewModel = createViewModel(prefsRepo, profileRepo, keyStore, fixedClock)
        advanceUntilIdle()

        viewModel.onIntent(OnboardingIntent.NextStep)
        viewModel.onIntent(OnboardingIntent.NextStep)
        viewModel.onIntent(OnboardingIntent.UpdateAge("30"))
        viewModel.onIntent(OnboardingIntent.UpdateHeight("180"))
        viewModel.onIntent(OnboardingIntent.UpdateWeight("80"))
        viewModel.onIntent(OnboardingIntent.NextStep)
        viewModel.onIntent(OnboardingIntent.NextStep)
        viewModel.onIntent(OnboardingIntent.NextStep)
        viewModel.onIntent(OnboardingIntent.SkipApiKey)
        advanceUntilIdle()

        val effect = viewModel.effects.first()
        assertTrue(effect is OnboardingEffect.ShowError)
        assertFalse(prefsRepo.current.isOnboardingCompleted)
        assertFalse(viewModel.state.value.isSubmitting)
    }

    private fun createViewModel(
        prefsRepo: FakeAppPreferencesRepository,
        profileRepo: FakeProfileRepository,
        keyStore: FakeSecureKeyStore,
        clock: Clock,
        applyLocaleImmediately: (String) -> Unit = {},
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
            appPreferencesRepository = prefsRepo,
            applyLocaleImmediately = applyLocaleImmediately,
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
