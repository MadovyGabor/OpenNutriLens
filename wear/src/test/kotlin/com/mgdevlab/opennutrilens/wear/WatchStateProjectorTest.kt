package com.mgdevlab.opennutrilens.wear

import com.mgdevlab.opennutrilens.wear.data.logic.PendingWaterDelta
import com.mgdevlab.opennutrilens.wear.data.logic.PersistedWatchState
import com.mgdevlab.opennutrilens.wear.data.logic.WatchStateProjector
import com.mgdevlab.opennutrilens.wear.data.protocol.WatchDefaults
import com.mgdevlab.opennutrilens.wear.data.protocol.WearSnapshotPayload
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WatchStateProjectorTest {

    @Test
    fun enqueueTapDeltaFoldsSameDayAndDropsZeroNetNoOp() {
        var seq = 0
        val uuid = { "u-${++seq}" }

        val q1 = WatchStateProjector.enqueueTapDelta(
            existingQueue = emptyList(),
            localDate = "2026-12-24",
            deltaMl = 250,
            selectedContainerId = "preset_glass",
            nowEpochMs = 10L,
            lastConfirmedContainerId = "preset_glass",
            uuidGenerator = uuid,
        )
        val q2 = WatchStateProjector.enqueueTapDelta(
            existingQueue = q1,
            localDate = "2026-12-24",
            deltaMl = 250,
            selectedContainerId = "preset_glass",
            nowEpochMs = 20L,
            lastConfirmedContainerId = "preset_glass",
            uuidGenerator = uuid,
        )
        assertEquals(1, q2.size)
        assertEquals(500, q2.single().deltaMl)

        val q3 = WatchStateProjector.enqueueTapDelta(
            existingQueue = q2,
            localDate = "2026-12-24",
            deltaMl = -500,
            selectedContainerId = "preset_glass",
            nowEpochMs = 30L,
            lastConfirmedContainerId = "preset_glass",
            uuidGenerator = uuid,
        )
        assertTrue(q3.isEmpty())
    }

    @Test
    fun inFlightDeltaStaysImmutableWhileNextTapOpensNewEntry() {
        val inFlight = PendingWaterDelta(
            requestId = "inflight-1",
            localDate = "2026-12-24",
            deltaMl = 250,
            selectedContainerId = "preset_glass",
            clientTimestampEpochMs = 1L,
            inFlight = true,
        )
        val next = WatchStateProjector.enqueueTapDelta(
            existingQueue = listOf(inFlight),
            localDate = "2026-12-24",
            deltaMl = 500,
            selectedContainerId = "preset_bottle",
            nowEpochMs = 2L,
            lastConfirmedContainerId = "preset_glass",
            uuidGenerator = { "new-2" },
        )
        assertEquals(2, next.size)
        assertEquals("inflight-1", next[0].requestId)
        assertEquals(250, next[0].deltaMl)
        assertEquals("new-2", next[1].requestId)
        assertEquals(500, next[1].deltaMl)
    }

    @Test
    fun midnightRolloverResetsDisplayedTotalsAndPreservesYesterdayQueue() {
        val yesterday = "2026-12-23"
        val today = LocalDate(2026, 12, 24)
        val persisted = PersistedWatchState(
            snapshot = WearSnapshotPayload(
                localDate = yesterday,
                waterMl = 1500,
                waterGoalMl = 2500,
                kcalConsumed = 1800,
                kcalGoal = 2100,
                proteinG = 120,
                proteinGoalG = 160,
                carbsG = 180,
                carbsGoalG = 220,
                fatG = 60,
                fatGoalG = 70,
                containers = WatchDefaults.DEFAULT_CONTAINERS,
                lastSelectedContainerId = "preset_bottle",
                watchThemeMode = WatchDefaults.THEME_APP_THEME,
                updatedAtEpochMs = 100L,
                syncSeq = 5L,
            ),
            pendingDeltas = listOf(
                PendingWaterDelta("y-1", yesterday, 500, "preset_bottle", 101L),
            ),
        )
        val projected = WatchStateProjector.projectForDate(persisted, today)
        assertEquals(0, projected.waterMl)
        assertEquals(0, projected.kcalConsumed)
        assertEquals(2500, projected.waterGoalMl)
        assertEquals("preset_bottle", projected.selectedContainer.id)
        assertTrue(projected.isDateStale)
        assertTrue(projected.isOutOfDate)
        assertEquals(1, projected.pendingCount)
    }
}
