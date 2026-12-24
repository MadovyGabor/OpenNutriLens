package com.mgdevlab.opennutrilens.features.wear

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.domain.preferences.WearThemeMode
import com.mgdevlab.opennutrilens.features.dashboard.domain.AdjustWaterIntakeUseCase
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainer
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainerRepository
import com.mgdevlab.opennutrilens.features.hydration.domain.HydrationError
import com.mgdevlab.opennutrilens.features.hydration.domain.SaveDrinkContainerUseCase
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import com.mgdevlab.opennutrilens.features.wear.domain.ApplyWearDeltaResult
import com.mgdevlab.opennutrilens.features.wear.domain.ApplyWearWaterDeltaUseCase
import com.mgdevlab.opennutrilens.features.wear.domain.WearAppliedDeltaRepository
import com.mgdevlab.opennutrilens.features.wear.domain.WearWaterDeltaPayload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class DrinkContainersAndWearSyncDomainTest {

    private class FakeAppPreferencesRepository : AppPreferencesRepository {
        val state = MutableStateFlow(AppPreferences())
        override fun observePreferences(): Flow<AppPreferences> = state
        override suspend fun setLanguageTag(languageTag: String?): OperationResult<Unit, AppPreferencesError> =
            OperationResult.Success(Unit)
        override suspend fun setThemeMode(themeMode: ThemeMode): OperationResult<Unit, AppPreferencesError> =
            OperationResult.Success(Unit)
        override suspend fun setAiModelTier(aiModelTier: AiModelTier): OperationResult<Unit, AppPreferencesError> =
            OperationResult.Success(Unit)
        override suspend fun setOnboardingCompleted(completed: Boolean): OperationResult<Unit, AppPreferencesError> =
            OperationResult.Success(Unit)
        override suspend fun setHealthConnectSyncEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> =
            OperationResult.Success(Unit)
        override suspend fun setModelOverrides(
            fastModelId: String?,
            complexModelId: String?,
            liteModelId: String?,
        ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setLastSelectedContainerId(containerId: String): OperationResult<Unit, AppPreferencesError> {
            state.value = state.value.copy(lastSelectedContainerId = containerId)
            return OperationResult.Success(Unit)
        }
        override suspend fun setWearThemeMode(mode: WearThemeMode): OperationResult<Unit, AppPreferencesError> {
            state.value = state.value.copy(wearThemeMode = mode)
            return OperationResult.Success(Unit)
        }
    }

    private class FakeDrinkContainerRepository(
        initial: List<DrinkContainer> = DrinkContainer.DEFAULT_DRINK_CONTAINERS,
    ) : DrinkContainerRepository {
        val state = MutableStateFlow(initial)
        override fun observeContainers(): Flow<List<DrinkContainer>> = state
        override suspend fun getContainers(): OperationResult<List<DrinkContainer>, HydrationError> =
            OperationResult.Success(state.value)
        override suspend fun upsertContainer(container: DrinkContainer): OperationResult<Unit, HydrationError> {
            val current = state.value.toMutableList()
            val idx = current.indexOfFirst { it.id == container.id }
            if (idx >= 0) current[idx] = container else current.add(container)
            state.value = current.sortedWith(compareBy({ it.sortOrder }, { it.id }))
            return OperationResult.Success(Unit)
        }
        override suspend fun deleteContainer(id: String): OperationResult<Unit, HydrationError> {
            if (state.value.size <= 1) return OperationResult.Error(HydrationError.CANNOT_DELETE_LAST_CONTAINER)
            state.value = state.value.filterNot { it.id == id }
            return OperationResult.Success(Unit)
        }
        override suspend fun resetToDefaults(): OperationResult<Unit, HydrationError> {
            state.value = DrinkContainer.DEFAULT_DRINK_CONTAINERS
            return OperationResult.Success(Unit)
        }
    }

    private class FakeWaterRepository : WaterRepository {
        val logs = MutableStateFlow<List<WaterLog>>(emptyList())
        override fun observeWaterLogsForDate(date: LocalDate): Flow<List<WaterLog>> =
            logs.map { list -> list.filter { it.localDate == date } }
        override suspend fun getWaterLogByUuid(uuid: String): OperationResult<WaterLog?, HydrationError> =
            OperationResult.Success(logs.value.firstOrNull { it.uuid == uuid })
        override suspend fun getWaterLogByHealthConnectRecordId(
            recordId: String,
        ): OperationResult<WaterLog?, HydrationError> =
            OperationResult.Success(logs.value.firstOrNull { it.healthConnectRecordId == recordId })
        override suspend fun getAllWaterLogs(): OperationResult<List<WaterLog>, HydrationError> =
            OperationResult.Success(logs.value)
        override suspend fun upsertWaterLog(log: WaterLog): OperationResult<Unit, HydrationError> {
            val current = logs.value.toMutableList()
            val idx = current.indexOfFirst { it.uuid == log.uuid }
            if (idx >= 0) current[idx] = log else current.add(log)
            logs.value = current
            return OperationResult.Success(Unit)
        }
        override suspend fun upsertIfNewer(log: WaterLog): OperationResult<Boolean, HydrationError> {
            upsertWaterLog(log)
            return OperationResult.Success(true)
        }
        override suspend fun deleteWaterLog(uuid: String): OperationResult<Unit, HydrationError> {
            logs.value = logs.value.filterNot { it.uuid == uuid }
            return OperationResult.Success(Unit)
        }
        override suspend fun clearAll(): OperationResult<Unit, HydrationError> {
            logs.value = emptyList()
            return OperationResult.Success(Unit)
        }
    }

    private class FakeAppliedDeltaRepository : WearAppliedDeltaRepository {
        val applied = mutableSetOf<String>()
        override suspend fun isApplied(requestId: String): Boolean = requestId in applied
        override suspend fun markApplied(
            requestId: String,
            localDate: LocalDate,
            deltaMl: Int,
            appliedAtEpochMs: Long,
        ) {
            applied.add(requestId)
        }
        override suspend fun pruneOlderThan(cutoffEpochMs: Long) = Unit
    }

    @Test
    fun saveDrinkContainerRejectsInvalidBoundsAndProtectsLastContainer() = runTest {
        val prefs = FakeAppPreferencesRepository()
        val repo = FakeDrinkContainerRepository(
            initial = listOf(DrinkContainer("only", "Mug", 300, 0)),
        )
        prefs.setLastSelectedContainerId("only")
        val useCase = SaveDrinkContainerUseCase(repo, prefs)

        val tooSmall = useCase.save(rawName = "Drop", amountMl = 5)
        assertIs<OperationResult.Error<DrinkContainer, HydrationError>>(tooSmall)
        assertEquals(HydrationError.INVALID_INPUT, tooSmall.error)

        val deleteLast = useCase.delete("only")
        assertIs<OperationResult.Error<Unit, HydrationError>>(deleteLast)
        assertEquals(HydrationError.CANNOT_DELETE_LAST_CONTAINER, deleteLast.error)

        val added = useCase.save(rawName = "Tumbler", amountMl = 400)
        assertIs<OperationResult.Success<DrinkContainer, HydrationError>>(added)
        val deleted = useCase.delete("only")
        assertIs<OperationResult.Success<Unit, HydrationError>>(deleted)
        assertEquals(added.data.id, prefs.state.value.lastSelectedContainerId)
    }

    @Test
    fun applyWearWaterDeltaIsStrictlyIdempotentAndPreservesReadOnlyLogs() = runTest {
        val prefs = FakeAppPreferencesRepository()
        val containers = FakeDrinkContainerRepository()
        val waterRepo = FakeWaterRepository()
        val appliedRepo = FakeAppliedDeltaRepository()
        val date = LocalDate(2026, 12, 24)

        // Seed a read-only Health Connect log that must never be deleted by subtract
        waterRepo.upsertWaterLog(
            WaterLog(
                uuid = "hc-1",
                localDate = date,
                amountMl = 500,
                isReadOnly = true,
                loggedAtEpochMs = 1L,
                updatedAtEpochMs = 1L,
            ),
        )

        var counter = 0
        val adjust = AdjustWaterIntakeUseCase(waterRepo, uuidGenerator = { "w-${++counter}" })
        val useCase = ApplyWearWaterDeltaUseCase(
            adjustWaterIntakeUseCase = adjust,
            waterRepository = waterRepo,
            drinkContainerRepository = containers,
            appPreferencesRepository = prefs,
            wearAppliedDeltaRepository = appliedRepo,
        )

        val addPayload = WearWaterDeltaPayload(
            requestId = "req-1",
            localDate = date.toString(),
            deltaMl = 250,
            selectedContainerId = "preset_bottle",
            clientTimestampEpochMs = 100L,
        )
        assertEquals(ApplyWearDeltaResult.Applied, useCase(addPayload))
        assertEquals(ApplyWearDeltaResult.AlreadyApplied, useCase(addPayload))
        assertEquals(750, waterRepo.logs.value.sumOf { it.amountMl })
        assertEquals("preset_bottle", prefs.state.value.lastSelectedContainerId)

        val subtractPayload = WearWaterDeltaPayload(
            requestId = "req-2",
            localDate = date.toString(),
            deltaMl = -600,
            selectedContainerId = "preset_bottle",
            clientTimestampEpochMs = 200L,
        )
        assertEquals(ApplyWearDeltaResult.Applied, useCase(subtractPayload))
        assertEquals(500, waterRepo.logs.value.sumOf { it.amountMl })
        assertTrue(waterRepo.logs.value.any { it.uuid == "hc-1" })
    }
}
