package com.mgdevlab.opennutrilens.wear.data.logic

import com.mgdevlab.opennutrilens.wear.data.protocol.WatchDefaults
import com.mgdevlab.opennutrilens.wear.data.protocol.WearDrinkContainerPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearSnapshotPayload
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

enum class WatchSyncDotStatus {
    SYNCED,
    SYNCING,
    OUT_OF_DATE,
}

enum class WatchSyncError {
    NONE,
    PHONE_UNREACHABLE,
    SYNC_TIMEOUT,
    SEND_FAILED,
}

@Serializable
data class PendingWaterDelta(
    val requestId: String,
    val localDate: String,
    val deltaMl: Int,
    val selectedContainerId: String,
    val clientTimestampEpochMs: Long,
    val inFlight: Boolean = false,
)

data class PersistedWatchState(
    val snapshot: WearSnapshotPayload? = null,
    val pendingDeltas: List<PendingWaterDelta> = emptyList(),
    val lastSyncedEpochMs: Long? = null,
    val lastError: WatchSyncError = WatchSyncError.NONE,
    val lastTileRenderKey: String? = null,
    val selectedContainerOverrideId: String? = null,
)

data class TileRenderKey(
    val localDate: String,
    val waterMl: Int,
    val waterGoalMl: Int,
    val selectedContainerId: String,
    val selectedContainerName: String,
    val selectedContainerMl: Int,
    val isOutOfDate: Boolean,
    val watchThemeMode: String,
) {
    fun asStorageKey(): String =
        "$localDate|$waterMl/$waterGoalMl|$selectedContainerId:$selectedContainerName:$selectedContainerMl|$isOutOfDate|$watchThemeMode"
}

data class WatchDisplayState(
    val localDate: LocalDate,
    val waterMl: Int,
    val waterGoalMl: Int,
    val kcalConsumed: Int,
    val kcalGoal: Int,
    val proteinG: Int,
    val proteinGoalG: Int,
    val carbsG: Int,
    val carbsGoalG: Int,
    val fatG: Int,
    val fatGoalG: Int,
    val containers: List<WearDrinkContainerPayload>,
    val selectedContainer: WearDrinkContainerPayload,
    val watchThemeMode: String,
    val isDateStale: Boolean,
    val isOutOfDate: Boolean,
    val syncDotStatus: WatchSyncDotStatus,
    val lastSyncedEpochMs: Long?,
    val lastError: WatchSyncError,
    val pendingCount: Int,
) {
    val waterFraction: Float
        get() = (waterMl.toFloat() / waterGoalMl.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    fun toTileRenderKey(): TileRenderKey = TileRenderKey(
        localDate = localDate.toString(),
        waterMl = waterMl,
        waterGoalMl = waterGoalMl,
        selectedContainerId = selectedContainer.id,
        selectedContainerName = selectedContainer.name,
        selectedContainerMl = selectedContainer.amountMl,
        isOutOfDate = isOutOfDate,
        watchThemeMode = watchThemeMode,
    )
}

/**
 * Pure Kotlin state projector implementing offline midnight rollover, 1.5s coalesced delta
 * folding, and ACK cleanup.
 */
object WatchStateProjector {

    fun projectForDate(
        persisted: PersistedWatchState,
        today: LocalDate,
        isSyncing: Boolean = false,
    ): WatchDisplayState {
        val snap = persisted.snapshot
        val todayIso = today.toString()
        val isDateStale = snap == null || snap.localDate != todayIso

        val baseWater = if (isDateStale) 0 else snap.waterMl.coerceAtLeast(0)
        val pendingTodayDelta = persisted.pendingDeltas
            .filter { it.localDate == todayIso }
            .sumOf { it.deltaMl }
        val projectedWater = (baseWater + pendingTodayDelta).coerceAtLeast(0)

        val containers = snap?.containers?.takeIf { it.isNotEmpty() } ?: WatchDefaults.DEFAULT_CONTAINERS
        val preferredContainerId = persisted.selectedContainerOverrideId
            ?: persisted.pendingDeltas.lastOrNull()?.selectedContainerId
            ?: snap?.lastSelectedContainerId
            ?: WatchDefaults.DEFAULT_CONTAINER_ID
        val selectedContainer = containers.firstOrNull { it.id == preferredContainerId } ?: containers.first()

        val isOutOfDate = isDateStale ||
            persisted.pendingDeltas.isNotEmpty() ||
            persisted.lastError != WatchSyncError.NONE

        val dotStatus = when {
            isSyncing -> WatchSyncDotStatus.SYNCING
            isOutOfDate -> WatchSyncDotStatus.OUT_OF_DATE
            else -> WatchSyncDotStatus.SYNCED
        }

        return WatchDisplayState(
            localDate = today,
            waterMl = projectedWater,
            waterGoalMl = (snap?.waterGoalMl ?: WatchDefaults.DEFAULT_WATER_GOAL_ML).coerceAtLeast(1),
            kcalConsumed = if (isDateStale) 0 else snap.kcalConsumed.coerceAtLeast(0),
            kcalGoal = (snap?.kcalGoal ?: 2000).coerceAtLeast(1),
            proteinG = if (isDateStale) 0 else snap.proteinG.coerceAtLeast(0),
            proteinGoalG = (snap?.proteinGoalG ?: 150).coerceAtLeast(1),
            carbsG = if (isDateStale) 0 else snap.carbsG.coerceAtLeast(0),
            carbsGoalG = (snap?.carbsGoalG ?: 200).coerceAtLeast(1),
            fatG = if (isDateStale) 0 else snap.fatG.coerceAtLeast(0),
            fatGoalG = (snap?.fatGoalG ?: 65).coerceAtLeast(1),
            containers = containers.sortedWith(compareBy({ it.sortOrder }, { it.id })),
            selectedContainer = selectedContainer,
            watchThemeMode = snap?.watchThemeMode ?: WatchDefaults.THEME_BASIC_OLED,
            isDateStale = isDateStale,
            isOutOfDate = isOutOfDate,
            syncDotStatus = dotStatus,
            lastSyncedEpochMs = persisted.lastSyncedEpochMs,
            lastError = persisted.lastError,
            pendingCount = persisted.pendingDeltas.size,
        )
    }

    /**
     * Folds a tap into the last non-in-flight entry for [localDate], keeping any in-flight entry
     * immutable so its `requestId` stays idempotent across retries.
     */
    fun enqueueTapDelta(
        existingQueue: List<PendingWaterDelta>,
        localDate: String,
        deltaMl: Int,
        selectedContainerId: String,
        nowEpochMs: Long,
        lastConfirmedContainerId: String?,
        uuidGenerator: () -> String,
    ): List<PendingWaterDelta> {
        val mutable = existingQueue.toMutableList()
        val last = mutable.lastOrNull()
        if (last != null && !last.inFlight && last.localDate == localDate) {
            val folded = last.copy(
                deltaMl = last.deltaMl + deltaMl,
                selectedContainerId = selectedContainerId,
                clientTimestampEpochMs = nowEpochMs,
            )
            if (folded.deltaMl == 0 && folded.selectedContainerId == lastConfirmedContainerId) {
                mutable.removeAt(mutable.lastIndex)
            } else {
                mutable[mutable.lastIndex] = folded
            }
        } else {
            if (deltaMl == 0 && selectedContainerId == lastConfirmedContainerId) {
                return mutable
            }
            mutable.add(
                PendingWaterDelta(
                    requestId = uuidGenerator(),
                    localDate = localDate,
                    deltaMl = deltaMl,
                    selectedContainerId = selectedContainerId,
                    clientTimestampEpochMs = nowEpochMs,
                    inFlight = false,
                ),
            )
        }
        return mutable
    }

    fun removeAckedDelta(
        existingQueue: List<PendingWaterDelta>,
        ackedRequestId: String,
    ): List<PendingWaterDelta> = existingQueue.filterNot { it.requestId == ackedRequestId }

    fun shouldAcceptSnapshot(
        current: WearSnapshotPayload?,
        incoming: WearSnapshotPayload,
    ): Boolean {
        if (current == null) return true
        if (incoming.localDate > current.localDate) return true
        if (incoming.localDate < current.localDate) return false
        return incoming.syncSeq >= current.syncSeq
    }
}
