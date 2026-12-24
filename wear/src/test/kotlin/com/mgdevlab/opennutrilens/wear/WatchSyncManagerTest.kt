package com.mgdevlab.opennutrilens.wear

import com.mgdevlab.opennutrilens.wear.data.logic.PersistedWatchState
import com.mgdevlab.opennutrilens.wear.data.logic.WatchSyncError
import com.mgdevlab.opennutrilens.wear.data.protocol.WatchDefaults
import com.mgdevlab.opennutrilens.wear.data.protocol.WearAckPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearSnapshotPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearSyncRequestPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearWaterDeltaPayload
import com.mgdevlab.opennutrilens.wear.data.store.WatchStateStore
import com.mgdevlab.opennutrilens.wear.data.sync.WatchSendOutcome
import com.mgdevlab.opennutrilens.wear.data.sync.WatchSyncManager
import com.mgdevlab.opennutrilens.wear.data.sync.WatchSyncTransport
import com.mgdevlab.opennutrilens.wear.tile.WatchTileUpdater
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class WatchSyncManagerTest {

    private class InMemoryStore : WatchStateStore {
        val state = MutableStateFlow(PersistedWatchState())
        override val stateFlow: Flow<PersistedWatchState> = state
        override suspend fun read(): PersistedWatchState = state.value
        override suspend fun update(transform: (PersistedWatchState) -> PersistedWatchState): PersistedWatchState {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }

    private class FakeTransport(
        var outcomeProvider: (WearWaterDeltaPayload) -> WatchSendOutcome,
    ) : WatchSyncTransport {
        val sentDeltas = mutableListOf<WearWaterDeltaPayload>()
        override suspend fun findPhoneNodeId(): String? = "phone-1"
        override suspend fun sendWaterDeltaAndAwaitAck(
            nodeId: String,
            payload: WearWaterDeltaPayload,
            timeoutMs: Long,
        ): WatchSendOutcome {
            sentDeltas.add(payload)
            return outcomeProvider(payload)
        }
        override suspend fun sendSyncRequestAndAwaitAck(
            nodeId: String,
            payload: WearSyncRequestPayload,
            timeoutMs: Long,
        ): WatchSendOutcome = WatchSendOutcome.Timeout
        override suspend fun sendAck(nodeId: String, ack: WearAckPayload): Boolean = true
        override fun completeAckWaiter(ack: WearAckPayload) = Unit
    }

    private class FakeTileUpdater : WatchTileUpdater {
        var updateCount = 0
        override fun requestWaterTileUpdate() {
            updateCount++
        }
    }

    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-24T12:00:00Z")
    }

    @Test
    fun rapidTapsCoalesceIntoSinglePacketAfterDebounce() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val store = InMemoryStore()
        val tile = FakeTileUpdater()
        val transport = FakeTransport { payload ->
            WatchSendOutcome.Acked(
                WearAckPayload(
                    refId = payload.requestId,
                    accepted = true,
                    serverEpochMs = 1000L,
                    snapshot = WearSnapshotPayload(
                        localDate = "2026-12-24",
                        waterMl = payload.deltaMl,
                        waterGoalMl = 2500,
                        kcalConsumed = 0,
                        kcalGoal = 2000,
                        proteinG = 0,
                        proteinGoalG = 150,
                        carbsG = 0,
                        carbsGoalG = 200,
                        fatG = 0,
                        fatGoalG = 65,
                        containers = WatchDefaults.DEFAULT_CONTAINERS,
                        lastSelectedContainerId = payload.selectedContainerId,
                        watchThemeMode = WatchDefaults.THEME_BASIC_OLED,
                        updatedAtEpochMs = 1000L,
                        syncSeq = 1L,
                    ),
                ),
            )
        }

        val manager = WatchSyncManager(
            store = store,
            transport = transport,
            tileUpdater = tile,
            clock = fixedClock,
            timeZoneProvider = { TimeZone.UTC },
            uuidGenerator = { "req-coalesced" },
            dispatcher = dispatcher,
            debounceMs = 1_500L,
        )

        manager.onWaterTap(250)
        manager.onWaterTap(250)
        manager.onWaterTap(250)
        advanceTimeBy(1_400L)
        runCurrent()
        assertEquals(0, transport.sentDeltas.size)

        advanceTimeBy(200L)
        runCurrent()
        assertEquals(1, transport.sentDeltas.size)
        assertEquals(750, transport.sentDeltas.single().deltaMl)
        assertTrue(store.state.value.pendingDeltas.isEmpty())
        assertEquals(WatchSyncError.NONE, store.state.value.lastError)
    }

    @Test
    fun timeoutRetainsQueueAndDoesNotRetryAutomatically() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val store = InMemoryStore()
        val tile = FakeTileUpdater()
        val transport = FakeTransport { WatchSendOutcome.Timeout }

        val manager = WatchSyncManager(
            store = store,
            transport = transport,
            tileUpdater = tile,
            clock = fixedClock,
            timeZoneProvider = { TimeZone.UTC },
            uuidGenerator = { "req-timeout" },
            dispatcher = dispatcher,
            debounceMs = 1_500L,
        )

        manager.onWaterTap(250)
        advanceTimeBy(1_600L)
        runCurrent()

        assertEquals(1, transport.sentDeltas.size)
        assertEquals(WatchSyncError.SYNC_TIMEOUT, store.state.value.lastError)
        assertEquals(1, store.state.value.pendingDeltas.size)

        // Advance well past timeout to verify zero retry storm
        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(1, transport.sentDeltas.size)
    }
}
