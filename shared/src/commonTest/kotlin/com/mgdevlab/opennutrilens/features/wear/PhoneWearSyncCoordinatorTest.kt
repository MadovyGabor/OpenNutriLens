package com.mgdevlab.opennutrilens.features.wear

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.domain.preferences.WearThemeMode
import com.mgdevlab.opennutrilens.core.platform.WearIncomingEvent
import com.mgdevlab.opennutrilens.core.platform.WearNodeAvailability
import com.mgdevlab.opennutrilens.core.platform.WearNodeStatus
import com.mgdevlab.opennutrilens.core.platform.WearPushResult
import com.mgdevlab.opennutrilens.core.platform.WearSyncBridge
import com.mgdevlab.opennutrilens.features.dashboard.domain.AdjustWaterIntakeUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainer
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainerRepository
import com.mgdevlab.opennutrilens.features.hydration.domain.HydrationError
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileError
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import com.mgdevlab.opennutrilens.features.wear.data.PhoneWearSyncCoordinator
import com.mgdevlab.opennutrilens.features.wear.domain.ApplyWearWaterDeltaUseCase
import com.mgdevlab.opennutrilens.features.wear.domain.BuildWearSnapshotUseCase
import com.mgdevlab.opennutrilens.features.wear.domain.WearAppliedDeltaRepository
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncError
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncState
import com.mgdevlab.opennutrilens.features.wear.domain.WearWaterDeltaPayload
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneWearSyncCoordinatorTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-24T12:00:00Z")
    }
    private val today = LocalDate(2026, 12, 24)

    private class FakeBridge : WearSyncBridge {
        private val _events = MutableSharedFlow<WearIncomingEvent>(extraBufferCapacity = 16)
        override val incomingEvents: SharedFlow<WearIncomingEvent> = _events
        var nodeStatus = WearNodeStatus(WearNodeAvailability.WATCH_CONNECTED, "watch-1", "Galaxy Watch")
        var pushResult: WearPushResult = WearPushResult.Acked(1_000L)
        val pushedSnapshots = mutableListOf<String>()
        val sentAcks = mutableListOf<String>()
        var dataItemPutCount = 0

        override fun isSupported(): Boolean = true
        override suspend fun checkConnectedWatch(): WearNodeStatus = nodeStatus
        override suspend fun putSnapshotDataItem(snapshotJson: String): Boolean {
            dataItemPutCount++
            return true
        }
        override suspend fun sendSnapshotPushAndAwaitAck(
            nodeId: String,
            snapshotJson: String,
            expectedRefId: String,
            timeoutMs: Long,
        ): WearPushResult {
            pushedSnapshots.add(snapshotJson)
            return pushResult
        }
        override suspend fun sendAck(nodeId: String, ackJson: String): Boolean {
            sentAcks.add(ackJson)
            return true
        }
        override fun dispatchIncomingMessage(sourceNodeId: String, path: String, data: ByteArray) = Unit
        override fun dispatchCapabilityChanged(status: WearNodeStatus) {
            _events.tryEmit(WearIncomingEvent.CapabilityChanged(status))
        }
        fun emitEvent(event: WearIncomingEvent) {
            _events.tryEmit(event)
        }
    }

    private class FakePrefs : AppPreferencesRepository {
        val state = MutableStateFlow(AppPreferences())
        override fun observePreferences(): Flow<AppPreferences> = state
        override suspend fun setLanguageTag(languageTag: String?) = OperationResult.Success<Unit, AppPreferencesError>(Unit)
        override suspend fun setThemeMode(themeMode: ThemeMode) = OperationResult.Success<Unit, AppPreferencesError>(Unit)
        override suspend fun setAiModelTier(aiModelTier: AiModelTier) = OperationResult.Success<Unit, AppPreferencesError>(Unit)
        override suspend fun setOnboardingCompleted(completed: Boolean) = OperationResult.Success<Unit, AppPreferencesError>(Unit)
        override suspend fun setHealthConnectSyncEnabled(enabled: Boolean) = OperationResult.Success<Unit, AppPreferencesError>(Unit)
        override suspend fun setModelOverrides(fastModelId: String?, complexModelId: String?, liteModelId: String?) =
            OperationResult.Success<Unit, AppPreferencesError>(Unit)
        override suspend fun setLastSelectedContainerId(containerId: String): OperationResult<Unit, AppPreferencesError> {
            state.value = state.value.copy(lastSelectedContainerId = containerId)
            return OperationResult.Success(Unit)
        }
        override suspend fun setWearThemeMode(mode: WearThemeMode): OperationResult<Unit, AppPreferencesError> {
            state.value = state.value.copy(wearThemeMode = mode)
            return OperationResult.Success(Unit)
        }
        override suspend fun setWearSyncEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
            state.value = state.value.copy(wearSyncEnabled = enabled)
            return OperationResult.Success(Unit)
        }
        override suspend fun setWearHasConnected(hasConnected: Boolean): OperationResult<Unit, AppPreferencesError> {
            state.value = state.value.copy(wearHasConnected = hasConnected)
            return OperationResult.Success(Unit)
        }
        override suspend fun updateWearSyncMeta(lastSyncedEpochMs: Long?, syncSeq: Long): OperationResult<Unit, AppPreferencesError> {
            state.value = state.value.copy(wearLastSyncedEpochMs = lastSyncedEpochMs, wearSyncSeq = syncSeq)
            return OperationResult.Success(Unit)
        }
    }

    private class FakeWater : WaterRepository {
        val logs = MutableStateFlow<List<WaterLog>>(emptyList())
        override fun observeWaterLogsForDate(date: LocalDate): Flow<List<WaterLog>> =
            logs.map { list -> list.filter { it.localDate == date } }
        override suspend fun getWaterLogByUuid(uuid: String) =
            OperationResult.Success<WaterLog?, HydrationError>(logs.value.firstOrNull { it.uuid == uuid })
        override suspend fun getWaterLogByHealthConnectRecordId(recordId: String) =
            OperationResult.Success<WaterLog?, HydrationError>(null)
        override suspend fun getAllWaterLogs() = OperationResult.Success<List<WaterLog>, HydrationError>(logs.value)
        override suspend fun upsertWaterLog(log: WaterLog): OperationResult<Unit, HydrationError> {
            logs.value = logs.value.filterNot { it.uuid == log.uuid } + log
            return OperationResult.Success(Unit)
        }
        override suspend fun upsertIfNewer(log: WaterLog) = OperationResult.Success<Boolean, HydrationError>(true)
        override suspend fun deleteWaterLog(uuid: String): OperationResult<Unit, HydrationError> {
            logs.value = logs.value.filterNot { it.uuid == uuid }
            return OperationResult.Success(Unit)
        }
        override suspend fun clearAll() = OperationResult.Success<Unit, HydrationError>(Unit)
    }

    private class FakeContainers : DrinkContainerRepository {
        val state = MutableStateFlow(DrinkContainer.DEFAULT_DRINK_CONTAINERS)
        override fun observeContainers(): Flow<List<DrinkContainer>> = state
        override suspend fun getContainers() = OperationResult.Success<List<DrinkContainer>, HydrationError>(state.value)
        override suspend fun upsertContainer(container: DrinkContainer) = OperationResult.Success<Unit, HydrationError>(Unit)
        override suspend fun deleteContainer(id: String) = OperationResult.Success<Unit, HydrationError>(Unit)
        override suspend fun resetToDefaults() = OperationResult.Success<Unit, HydrationError>(Unit)
    }

    private class FakeMeals : MealRepository {
        override fun observeMealsForDate(date: LocalDate): Flow<List<LoggedMeal>> = MutableStateFlow(emptyList())
        override fun observeRecentMeals(limit: Int): Flow<List<LoggedMeal>> = MutableStateFlow(emptyList())
        override suspend fun getRecentMeals(limit: Int) = OperationResult.Success<List<LoggedMeal>, MealError>(emptyList())
        override suspend fun getMealByUuid(uuid: String) = OperationResult.Success<LoggedMeal?, MealError>(null)
        override suspend fun getMealByHealthConnectRecordId(recordId: String) = OperationResult.Success<LoggedMeal?, MealError>(null)
        override suspend fun getAllMeals() = OperationResult.Success<List<LoggedMeal>, MealError>(emptyList())
        override suspend fun upsertMeal(meal: LoggedMeal) = OperationResult.Success<Unit, MealError>(Unit)
        override suspend fun upsertIfNewer(meal: LoggedMeal) = OperationResult.Success<Boolean, MealError>(true)
        override suspend fun deleteMeal(uuid: String) = OperationResult.Success<Unit, MealError>(Unit)
        override suspend fun clearAll() = OperationResult.Success<Unit, MealError>(Unit)
    }

    private class FakeProfile : ProfileRepository {
        private val goals = DailyGoals(
            effectiveFromDate = LocalDate(2026, 12, 1),
            caloriesKcal = 2000,
            proteinG = 150,
            carbsG = 200,
            fatG = 65,
            waterGoalMl = 2500,
            updatedAtEpochMs = 1L,
        )
        override fun observeProfile(): Flow<UserProfile?> = MutableStateFlow(
            UserProfile(
                sex = BiologicalSex.MALE,
                ageYears = 30,
                heightCm = 180.0,
                weightKg = 78.0,
                activityLevel = ActivityLevel.MODERATELY_ACTIVE,
                goalType = NutritionGoalType.MAINTAIN,
                updatedAtEpochMs = 1L,
            ),
        )
        override fun observeDailyGoal(date: LocalDate): Flow<DailyGoals?> = MutableStateFlow(goals)
        override fun observeAllDailyGoals(): Flow<List<DailyGoals>> = MutableStateFlow(listOf(goals))
        override suspend fun saveProfile(profile: UserProfile) = OperationResult.Success<Unit, ProfileError>(Unit)
        override suspend fun saveDailyGoals(goals: DailyGoals) = OperationResult.Success<Unit, ProfileError>(Unit)
        override suspend fun getDailyGoal(date: LocalDate) = OperationResult.Success<DailyGoals?, ProfileError>(goals)
        override suspend fun getAllDailyGoals() = OperationResult.Success<List<DailyGoals>, ProfileError>(listOf(goals))
        override suspend fun clearAll() = OperationResult.Success<Unit, ProfileError>(Unit)
    }

    private class FakeApplied : WearAppliedDeltaRepository {
        val ids = mutableSetOf<String>()
        override suspend fun isApplied(requestId: String): Boolean = requestId in ids
        override suspend fun markApplied(requestId: String, localDate: LocalDate, deltaMl: Int, appliedAtEpochMs: Long) {
            ids.add(requestId)
        }
        override suspend fun pruneOlderThan(cutoffEpochMs: Long) = Unit
    }

    private fun createCoordinator(
        bridge: FakeBridge,
        prefs: FakePrefs,
        water: FakeWater,
        applied: FakeApplied,
        dispatcher: kotlinx.coroutines.CoroutineDispatcher,
    ): PhoneWearSyncCoordinator {
        val meals = FakeMeals()
        val profile = FakeProfile()
        val containers = FakeContainers()
        val observeDashboard = ObserveDashboardUseCase(profile, meals, water)
        val adjustWater = AdjustWaterIntakeUseCase(water, fixedClock, uuidGenerator = { "w-${water.logs.value.size + 1}" })
        return PhoneWearSyncCoordinator(
            wearSyncBridge = bridge,
            observeDashboardUseCase = observeDashboard,
            drinkContainerRepository = containers,
            appPreferencesRepository = prefs,
            buildWearSnapshotUseCase = BuildWearSnapshotUseCase(),
            applyWearWaterDeltaUseCase = ApplyWearWaterDeltaUseCase(adjustWater, water, containers, prefs, applied, fixedClock),
            json = json,
            clock = fixedClock,
            timeZoneProvider = { TimeZone.UTC },
            ioDispatcher = dispatcher,
            pushDebounceMs = 500L,
            ackTimeoutMs = 6_000L,
        )
    }

    @Test
    fun staysDormantWhenPhoneOnlyAndSyncsWhenEnabled() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val bridge = FakeBridge()
        val prefs = FakePrefs()
        val water = FakeWater()
        val applied = FakeApplied()
        val coordinator = createCoordinator(bridge, prefs, water, applied, dispatcher)

        coordinator.start()
        water.upsertWaterLog(WaterLog("1", today, 250, loggedAtEpochMs = 1L, updatedAtEpochMs = 1L))
        advanceTimeBy(1_000L)
        runCurrent()

        assertEquals(0, bridge.pushedSnapshots.size)
        assertFalse(coordinator.status.value.shouldShowDashboardIndicator)

        // Enable Wear OS sync -> single debounced push fires
        prefs.setWearSyncEnabled(true)
        advanceTimeBy(600L)
        runCurrent()
        assertEquals(1, bridge.pushedSnapshots.size)
        assertEquals(WearSyncState.SYNCED, coordinator.status.value.syncState)
        assertTrue(coordinator.status.value.shouldShowDashboardIndicator)
    }

    @Test
    fun timeoutAndDisconnectSetOutOfDateWithoutRetryStorm() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val bridge = FakeBridge().apply { pushResult = WearPushResult.Timeout }
        val prefs = FakePrefs().apply { state.value = state.value.copy(wearSyncEnabled = true) }
        val water = FakeWater()
        val applied = FakeApplied()
        val coordinator = createCoordinator(bridge, prefs, water, applied, dispatcher)

        coordinator.start()
        advanceTimeBy(600L)
        runCurrent()
        assertEquals(1, bridge.pushedSnapshots.size)
        assertEquals(WearSyncState.OUT_OF_DATE, coordinator.status.value.syncState)
        assertEquals(WearSyncError.SYNC_TIMEOUT, coordinator.status.value.lastError)

        // Wait 30s -> zero automatic retry storm
        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(1, bridge.pushedSnapshots.size)

        // Disconnect -> WATCH_UNREACHABLE on manual syncNow
        bridge.nodeStatus = WearNodeStatus(WearNodeAvailability.WATCH_DISCONNECTED)
        coordinator.syncNow()
        assertEquals(WearSyncState.OUT_OF_DATE, coordinator.status.value.syncState)
        assertEquals(WearSyncError.WATCH_UNREACHABLE, coordinator.status.value.lastError)
    }

    @Test
    fun duplicateWatchDeltaIsIdempotentAndSuppressesEchoPush() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val bridge = FakeBridge()
        val prefs = FakePrefs().apply { state.value = state.value.copy(wearSyncEnabled = true) }
        val water = FakeWater()
        val applied = FakeApplied()
        val coordinator = createCoordinator(bridge, prefs, water, applied, dispatcher)

        coordinator.start()
        advanceTimeBy(600L)
        runCurrent()
        val initialPushes = bridge.pushedSnapshots.size

        val deltaJson = json.encodeToString(
            WearWaterDeltaPayload(
                requestId = "dup-1",
                localDate = today.toString(),
                deltaMl = 500,
                selectedContainerId = "preset_bottle",
                clientTimestampEpochMs = 100L,
            ),
        )
        bridge.emitEvent(WearIncomingEvent.WaterDeltaReceived("watch-1", deltaJson))
        bridge.emitEvent(WearIncomingEvent.WaterDeltaReceived("watch-1", deltaJson))
        advanceTimeBy(1_000L)
        runCurrent()

        // Water applied exactly once; both messages ACKed; zero echo push back to watch!
        assertEquals(500, water.logs.value.sumOf { it.amountMl })
        assertEquals(2, bridge.sentAcks.size)
        assertEquals(initialPushes, bridge.pushedSnapshots.size)
        assertEquals(WearSyncState.SYNCED, coordinator.status.value.syncState)
    }
}
