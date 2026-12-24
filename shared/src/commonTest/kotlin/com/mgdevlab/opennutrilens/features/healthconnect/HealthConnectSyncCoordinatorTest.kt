package com.mgdevlab.opennutrilens.features.healthconnect

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.platform.HealthConnectBridgeResult
import com.mgdevlab.opennutrilens.core.platform.HealthConnectPermission
import com.mgdevlab.opennutrilens.features.healthconnect.data.HealthConnectSyncCoordinator
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectRecordMapper
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncError
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncState
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalHydrationUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalNutritionUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalWeightUseCase
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HealthConnectSyncCoordinatorTest {

    private val utc = TimeZone.UTC
    private val fixedInstant = LocalDateTime(2026, 6, 15, 12, 0, 0).toInstant(utc)
    private val today = LocalDate(2026, 6, 15)
    private val yesterday = LocalDate(2026, 6, 14)

    @Test
    fun writeMethodsRespectMasterToggleReadOnlyFlagAndPermissions() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val bridge = FakeHealthConnectBridge()
        val prefs = InMemoryAppPreferencesRepository(AppPreferences(healthConnectSyncEnabled = false))
        val mealRepo = InMemoryMealRepository()
        val waterRepo = InMemoryWaterRepository()
        val profileRepo = InMemoryProfileRepository()
        val mapper = HealthConnectRecordMapper()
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
            clock = FixedClock(fixedInstant),
            timeZoneProvider = { utc },
            ioDispatcher = dispatcher,
        )

        val editableMeal = sampleMeal("m-1", today, isReadOnly = false)
        val readOnlyMeal = sampleMeal("m-ro", today, isReadOnly = true)
        val editableWater = WaterLog("w-1", today, 250, loggedAtEpochMs = fixedInstant.toEpochMilliseconds(), updatedAtEpochMs = fixedInstant.toEpochMilliseconds())

        // Master OFF -> zero writes
        coordinator.onMealSaved(editableMeal)
        coordinator.onWaterSaved(editableWater)
        assertTrue(bridge.upsertedNutrition.isEmpty())
        assertTrue(bridge.upsertedHydration.isEmpty())

        // Master ON -> writes editable only, skips read-only
        prefs.setHealthConnectSyncEnabled(true)
        coordinator.onMealSaved(editableMeal)
        coordinator.onMealSaved(readOnlyMeal)
        coordinator.onWaterSaved(editableWater)
        coordinator.onWeightUpdated(82.5, today, fixedInstant.toEpochMilliseconds())

        assertEquals(1, bridge.upsertedNutrition.size)
        assertEquals("m-1", bridge.upsertedNutrition.first().clientRecordId)
        assertEquals(1, bridge.upsertedHydration.size)
        assertEquals("w-1", bridge.upsertedHydration.first().clientRecordId)
        assertEquals(1, bridge.upsertedWeight.size)
        assertEquals("weight_$today", bridge.upsertedWeight.first().clientRecordId)

        // Delete works
        coordinator.onMealDeleted("m-1")
        coordinator.onWaterDeleted("w-1")
        assertEquals(listOf("m-1"), bridge.deletedNutritionClientIds)
        assertEquals(listOf("w-1"), bridge.deletedHydrationClientIds)

        // Revoked write permission skips gracefully
        bridge.grantedPermissions.remove(HealthConnectPermission.WRITE_NUTRITION)
        coordinator.onMealSaved(sampleMeal("m-2", today, isReadOnly = false))
        assertEquals(1, bridge.upsertedNutrition.size)
    }

    @Test
    fun syncTodayOutboundDoesNotBackfillHistoricalMeals() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val bridge = FakeHealthConnectBridge()
        val prefs = InMemoryAppPreferencesRepository(AppPreferences(healthConnectSyncEnabled = true))
        val mealRepo = InMemoryMealRepository()
        val waterRepo = InMemoryWaterRepository()
        val profileRepo = InMemoryProfileRepository()
        val mapper = HealthConnectRecordMapper()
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
            clock = FixedClock(fixedInstant),
            timeZoneProvider = { utc },
            ioDispatcher = dispatcher,
        )

        mealRepo.upsertMeal(sampleMeal("today-meal", today, isReadOnly = false))
        mealRepo.upsertMeal(sampleMeal("yesterday-meal", yesterday, isReadOnly = false))
        waterRepo.upsertWaterLog(WaterLog("today-w", today, 300, loggedAtEpochMs = 10L, updatedAtEpochMs = 10L))
        waterRepo.upsertWaterLog(WaterLog("yesterday-w", yesterday, 500, loggedAtEpochMs = 10L, updatedAtEpochMs = 10L))

        val status = coordinator.syncTodayOutboundAndPullRecent()
        assertEquals(HealthConnectSyncState.SYNCED, status.syncState)
        assertEquals(listOf("today-meal"), bridge.upsertedNutrition.map { it.clientRecordId })
        assertEquals(listOf("today-w"), bridge.upsertedHydration.map { it.clientRecordId })
    }

    @Test
    fun syncNowSurfacesReadErrorWhenBridgeFails() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val bridge = FakeHealthConnectBridge().apply {
            readNutritionError = HealthConnectBridgeResult.Failure("boom")
        }
        val prefs = InMemoryAppPreferencesRepository(AppPreferences(healthConnectSyncEnabled = true))
        val mealRepo = InMemoryMealRepository()
        val waterRepo = InMemoryWaterRepository()
        val profileRepo = InMemoryProfileRepository()
        val mapper = HealthConnectRecordMapper()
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
            clock = FixedClock(fixedInstant),
            timeZoneProvider = { utc },
            ioDispatcher = dispatcher,
        )

        val status = coordinator.syncNow()
        assertEquals(HealthConnectSyncState.ERROR, status.syncState)
        assertEquals(HealthConnectSyncError.READ_FAILED, status.lastError)
    }

    private fun sampleMeal(uuid: String, date: LocalDate, isReadOnly: Boolean): LoggedMeal =
        LoggedMeal(
            uuid = uuid,
            localDate = date,
            mealSlot = MealSlot.LUNCH,
            name = "Meal $uuid",
            source = if (isReadOnly) MealSource.HEALTH_CONNECT else MealSource.MANUAL,
            totalGrams = 200.0,
            totalCaloriesKcal = 500.0,
            totalProteinG = 35.0,
            totalCarbsG = 45.0,
            totalFatG = 18.0,
            isReadOnly = isReadOnly,
            loggedAtEpochMs = fixedInstant.toEpochMilliseconds(),
            updatedAtEpochMs = fixedInstant.toEpochMilliseconds(),
        )

    private class FixedClock(private val instant: Instant) : Clock {
        override fun now(): Instant = instant
    }
}

internal class InMemoryAppPreferencesRepository(
    initial: AppPreferences = AppPreferences(),
) : AppPreferencesRepository {
    val flow = MutableStateFlow(initial)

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

    override suspend fun setModelOverrides(
        fastModelId: String?,
        complexModelId: String?,
        liteModelId: String?,
    ): OperationResult<Unit, AppPreferencesError> {
        flow.update {
            it.copy(
                fastModelIdOverride = fastModelId,
                complexModelIdOverride = complexModelId,
                liteModelIdOverride = liteModelId,
            )
        }
        return OperationResult.Success(Unit)
    }

    override suspend fun setHealthConnectNutritionReadEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(hcNutritionReadEnabled = enabled) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setHealthConnectNutritionWriteEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(hcNutritionWriteEnabled = enabled) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setHealthConnectHydrationReadEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(hcHydrationReadEnabled = enabled) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setHealthConnectHydrationWriteEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(hcHydrationWriteEnabled = enabled) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setHealthConnectWeightReadEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(hcWeightReadEnabled = enabled) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setHealthConnectWeightWriteEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(hcWeightWriteEnabled = enabled) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setHealthConnectAutoRecalcGoalsOnWeight(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(hcAutoRecalcGoalsOnWeight = enabled) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setHealthConnectLastSyncedEpochMs(epochMs: Long?): OperationResult<Unit, AppPreferencesError> {
        flow.update { it.copy(hcLastSyncedEpochMs = epochMs) }
        return OperationResult.Success(Unit)
    }
}
