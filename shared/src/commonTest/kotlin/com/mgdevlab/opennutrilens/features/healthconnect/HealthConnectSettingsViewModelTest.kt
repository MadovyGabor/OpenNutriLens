package com.mgdevlab.opennutrilens.features.healthconnect

import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.platform.HealthConnectPermission
import com.mgdevlab.opennutrilens.features.healthconnect.data.HealthConnectSyncCoordinator
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ExternalRecordRemovalScope
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectRecordMapper
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalHydrationUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalNutritionUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalWeightUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.RemoveImportedHealthConnectDataUseCase
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.settings.presentation.HealthConnectSettingsEffect
import com.mgdevlab.opennutrilens.features.settings.presentation.HealthConnectSettingsIntent
import com.mgdevlab.opennutrilens.features.settings.presentation.HealthConnectSettingsMessage
import com.mgdevlab.opennutrilens.features.settings.presentation.HealthConnectSettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HealthConnectSettingsViewModelTest {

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
    fun masterToggleRequestsMissingPermissionsAndDenialKeepsMasterOff() = runTest {
        val bridge = FakeHealthConnectBridge(granted = emptySet())
        val prefs = InMemoryAppPreferencesRepository(AppPreferences(healthConnectSyncEnabled = false))
        val mealRepo = InMemoryMealRepository()
        val waterRepo = InMemoryWaterRepository()
        val vm = buildViewModel(bridge, prefs, mealRepo, waterRepo)
        advanceUntilIdle()

        vm.onIntent(HealthConnectSettingsIntent.ToggleMasterSync(true))
        advanceUntilIdle()

        val effect = vm.effects.first()
        assertTrue(effect is HealthConnectSettingsEffect.LaunchPermissionRequest)
        assertEquals(6, effect.permissionStrings.size)

        // Total denial keeps master OFF
        vm.onIntent(HealthConnectSettingsIntent.OnPermissionsResult(emptySet()))
        advanceUntilIdle()
        assertFalse(prefs.flow.value.healthConnectSyncEnabled)
        val deniedMsg = vm.effects.first()
        assertEquals(
            HealthConnectSettingsEffect.ShowMessage(HealthConnectSettingsMessage.PERMISSIONS_NOT_GRANTED),
            deniedMsg,
        )
    }

    @Test
    fun disablingWithImportedRecordsShowsPromptAndSupportsKeepOrDelete() = runTest {
        val bridge = FakeHealthConnectBridge()
        val prefs = InMemoryAppPreferencesRepository(AppPreferences(healthConnectSyncEnabled = true))
        val mealRepo = InMemoryMealRepository()
        val waterRepo = InMemoryWaterRepository()
        val vm = buildViewModel(bridge, prefs, mealRepo, waterRepo)
        advanceUntilIdle()

        // No imported records -> disables immediately without prompt
        vm.onIntent(HealthConnectSettingsIntent.ToggleNutritionRead(false))
        advanceUntilIdle()
        assertNull(vm.state.value.disableConfirmPrompt)
        assertFalse(prefs.flow.value.hcNutritionReadEnabled)

        // Add imported meal -> disabling master opens prompt
        prefs.setHealthConnectSyncEnabled(true)
        prefs.setHealthConnectNutritionReadEnabled(true)
        mealRepo.upsertMeal(
            LoggedMeal(
                uuid = "hc-1",
                localDate = LocalDate(2026, 6, 15),
                mealSlot = MealSlot.LUNCH,
                name = "External",
                source = MealSource.HEALTH_CONNECT,
                totalGrams = 0.0,
                totalCaloriesKcal = 300.0,
                totalProteinG = 10.0,
                totalCarbsG = 40.0,
                totalFatG = 10.0,
                healthConnectRecordId = "rec-1",
                isReadOnly = true,
                loggedAtEpochMs = 1L,
                updatedAtEpochMs = 1L,
            ),
        )
        advanceUntilIdle()

        vm.onIntent(HealthConnectSettingsIntent.ToggleMasterSync(false))
        advanceUntilIdle()
        val prompt = vm.state.value.disableConfirmPrompt
        assertNotNull(prompt)
        assertEquals(ExternalRecordRemovalScope.ALL_EXTERNAL, prompt.scope)
        assertEquals(1, prompt.importedCount)

        // Keep imported data
        vm.onIntent(HealthConnectSettingsIntent.ConfirmDisableKeepData)
        advanceUntilIdle()
        assertFalse(prefs.flow.value.healthConnectSyncEnabled)
        assertEquals(1, (mealRepo.getAllMeals() as com.mgdevlab.opennutrilens.core.domain.error.OperationResult.Success).data.size)

        // Re-enable and confirm delete
        prefs.setHealthConnectSyncEnabled(true)
        advanceUntilIdle()
        vm.onIntent(HealthConnectSettingsIntent.ToggleMasterSync(false))
        advanceUntilIdle()
        vm.onIntent(HealthConnectSettingsIntent.ConfirmDisableDeleteData)
        advanceUntilIdle()
        assertFalse(prefs.flow.value.healthConnectSyncEnabled)
        assertEquals(0, (mealRepo.getAllMeals() as com.mgdevlab.opennutrilens.core.domain.error.OperationResult.Success).data.size)
    }

    @Test
    fun partialPermissionGrantEnablesMasterSyncAndAutoRecalcPersists() = runTest {
        val bridge = FakeHealthConnectBridge(granted = emptySet())
        val prefs = InMemoryAppPreferencesRepository(AppPreferences(healthConnectSyncEnabled = false))
        val mealRepo = InMemoryMealRepository()
        val waterRepo = InMemoryWaterRepository()
        val vm = buildViewModel(bridge, prefs, mealRepo, waterRepo)
        advanceUntilIdle()

        vm.onIntent(HealthConnectSettingsIntent.ToggleMasterSync(true))
        advanceUntilIdle()

        // Grant only READ_NUTRITION
        bridge.grantedPermissions += HealthConnectPermission.READ_NUTRITION
        vm.onIntent(
            HealthConnectSettingsIntent.OnPermissionsResult(
                bridge.toPlatformPermissionStrings(setOf(HealthConnectPermission.READ_NUTRITION)),
            ),
        )
        advanceUntilIdle()
        assertTrue(prefs.flow.value.healthConnectSyncEnabled)

        vm.onIntent(HealthConnectSettingsIntent.ToggleAutoRecalcGoals(true))
        advanceUntilIdle()
        assertTrue(prefs.flow.value.hcAutoRecalcGoalsOnWeight)
    }

    private fun buildViewModel(
        bridge: FakeHealthConnectBridge,
        prefs: InMemoryAppPreferencesRepository,
        mealRepo: InMemoryMealRepository,
        waterRepo: InMemoryWaterRepository,
    ): HealthConnectSettingsViewModel {
        val mapper = HealthConnectRecordMapper()
        val profileRepo = InMemoryProfileRepository()
        val coordinator = HealthConnectSyncCoordinator(
            healthConnectBridge = bridge,
            appPreferencesRepository = prefs,
            mealRepository = mealRepo,
            waterRepository = waterRepo,
            reconcileExternalNutritionUseCase = ReconcileExternalNutritionUseCase(mealRepo, mapper),
            reconcileExternalHydrationUseCase = ReconcileExternalHydrationUseCase(waterRepo, mapper),
            reconcileExternalWeightUseCase = ReconcileExternalWeightUseCase(
                profileRepo,
                TdeeCalculator(),
                OnboardingValidator(),
            ),
            recordMapper = mapper,
            ioDispatcher = testDispatcher,
        )
        val remover = RemoveImportedHealthConnectDataUseCase(mealRepo, waterRepo)
        return HealthConnectSettingsViewModel(
            appPreferencesRepository = prefs,
            healthConnectBridge = bridge,
            healthConnectSyncGateway = coordinator,
            removeImportedHealthConnectDataUseCase = remover,
        )
    }
}
