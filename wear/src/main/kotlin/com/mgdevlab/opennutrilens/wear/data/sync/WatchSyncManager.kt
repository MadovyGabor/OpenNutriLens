package com.mgdevlab.opennutrilens.wear.data.sync

import com.mgdevlab.opennutrilens.wear.data.logic.WatchStateProjector
import com.mgdevlab.opennutrilens.wear.data.logic.WatchSyncError
import com.mgdevlab.opennutrilens.wear.data.protocol.WearAckPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearProtocolPaths
import com.mgdevlab.opennutrilens.wear.data.protocol.WearSnapshotPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearSyncRequestPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearWaterDeltaPayload
import com.mgdevlab.opennutrilens.wear.data.store.WatchStateStore
import com.mgdevlab.opennutrilens.wear.tile.WatchTileUpdater
import java.util.UUID
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Watch-side event-driven sync manager:
 * - Coalesces rapid `+` / `-` taps over `1.5s` into a single `MessageClient` delta packet.
 * - Uses a single `6s` ACK timeout with zero retry storms.
 * - Guards Tile refreshes via [WatchTileUpdater].
 */
class WatchSyncManager(
    private val store: WatchStateStore,
    private val transport: WatchSyncTransport,
    private val tileUpdater: WatchTileUpdater,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
    private val uuidGenerator: () -> String = { UUID.randomUUID().toString() },
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val debounceMs: Long = WearProtocolPaths.DELTA_DEBOUNCE_MS,
    private val ackTimeoutMs: Long = WearProtocolPaths.DEFAULT_ACK_TIMEOUT_MS,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val flushMutex = Mutex()
    private var debounceJob: Job? = null

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    suspend fun onWaterTap(deltaMl: Int, fromTile: Boolean = false) {
        val now = clock.now().toEpochMilliseconds()
        val today = currentLocalDate()
        val updated = store.update { current ->
            val projected = WatchStateProjector.projectForDate(current, today)
            val newQueue = WatchStateProjector.enqueueTapDelta(
                existingQueue = current.pendingDeltas,
                localDate = today.toString(),
                deltaMl = deltaMl,
                selectedContainerId = projected.selectedContainer.id,
                nowEpochMs = now,
                lastConfirmedContainerId = current.snapshot?.lastSelectedContainerId,
                uuidGenerator = uuidGenerator,
            )
            current.copy(
                pendingDeltas = newQueue,
                lastError = if (newQueue.isNotEmpty()) current.lastError else WatchSyncError.NONE,
            )
        }
        maybeUpdateTile(updated, today)

        if (fromTile) {
            debounceJob?.cancel()
            flushNow()
        } else {
            scheduleDebouncedFlush()
        }
    }

    suspend fun onSelectContainer(containerId: String) {
        val now = clock.now().toEpochMilliseconds()
        val today = currentLocalDate()
        val updated = store.update { current ->
            val newQueue = WatchStateProjector.enqueueTapDelta(
                existingQueue = current.pendingDeltas,
                localDate = today.toString(),
                deltaMl = 0,
                selectedContainerId = containerId,
                nowEpochMs = now,
                lastConfirmedContainerId = current.snapshot?.lastSelectedContainerId,
                uuidGenerator = uuidGenerator,
            )
            current.copy(
                pendingDeltas = newQueue,
                selectedContainerOverrideId = containerId,
            )
        }
        maybeUpdateTile(updated, today)
        scheduleDebouncedFlush()
    }

    fun onAppOpened() {
        scope.launch {
            val today = currentLocalDate()
            val projected = WatchStateProjector.projectForDate(store.read(), today)
            if (projected.isOutOfDate) {
                syncNow()
            }
        }
    }

    suspend fun syncNow() {
        debounceJob?.cancel()
        val flushed = flushNow()
        if (!flushed) return

        // If queue is now empty, issue an explicit refresh request to pull latest phone state
        if (store.read().pendingDeltas.isEmpty()) {
            requestSnapshotFromPhone()
        }
    }

    fun flushNowAsync() {
        debounceJob?.cancel()
        scope.launch {
            flushNow()
        }
    }

    suspend fun flushNow(): Boolean = flushMutex.withLock {
        val initial = store.read()
        if (initial.pendingDeltas.isEmpty()) return@withLock true

        _isSyncing.value = true
        try {
            val nodeId = transport.findPhoneNodeId()
            if (nodeId == null) {
                store.update { it.copy(lastError = WatchSyncError.PHONE_UNREACHABLE) }
                maybeUpdateTile(store.read(), currentLocalDate())
                return@withLock false
            }

            while (true) {
                val head = store.read().pendingDeltas.firstOrNull() ?: break
                val frozen = head.copy(inFlight = true)
                store.update { current ->
                    current.copy(
                        pendingDeltas = current.pendingDeltas.map {
                            if (it.requestId == frozen.requestId) frozen else it
                        },
                    )
                }

                val payload = WearWaterDeltaPayload(
                    requestId = frozen.requestId,
                    localDate = frozen.localDate,
                    deltaMl = frozen.deltaMl,
                    selectedContainerId = frozen.selectedContainerId,
                    clientTimestampEpochMs = frozen.clientTimestampEpochMs,
                )

                when (val outcome = transport.sendWaterDeltaAndAwaitAck(nodeId, payload, ackTimeoutMs)) {
                    is WatchSendOutcome.Acked -> {
                        applyAck(outcome.ack)
                    }
                    WatchSendOutcome.PhoneUnreachable -> {
                        unfreezeDeltaAndSetError(frozen.requestId, WatchSyncError.PHONE_UNREACHABLE)
                        return@withLock false
                    }
                    WatchSendOutcome.Timeout -> {
                        unfreezeDeltaAndSetError(frozen.requestId, WatchSyncError.SYNC_TIMEOUT)
                        return@withLock false
                    }
                    is WatchSendOutcome.Failed -> {
                        unfreezeDeltaAndSetError(frozen.requestId, WatchSyncError.SEND_FAILED)
                        return@withLock false
                    }
                }
            }
            return@withLock true
        } finally {
            _isSyncing.value = false
        }
    }

    suspend fun onSnapshotReceived(
        snapshot: WearSnapshotPayload,
        sourceNodeId: String? = null,
        ackRefId: String? = null,
    ) {
        val now = clock.now().toEpochMilliseconds()
        val today = currentLocalDate()
        val updated = store.update { current ->
            if (!WatchStateProjector.shouldAcceptSnapshot(current.snapshot, snapshot)) {
                return@update current
            }
            val clearOverride = current.selectedContainerOverrideId == snapshot.lastSelectedContainerId
            current.copy(
                snapshot = snapshot,
                lastSyncedEpochMs = now,
                lastError = WatchSyncError.NONE,
                selectedContainerOverrideId = if (clearOverride) null else current.selectedContainerOverrideId,
            )
        }
        maybeUpdateTile(updated, today)

        if (sourceNodeId != null && ackRefId != null) {
            transport.sendAck(
                nodeId = sourceNodeId,
                ack = WearAckPayload(
                    refId = ackRefId,
                    accepted = true,
                    serverEpochMs = now,
                    snapshot = null,
                ),
            )
        }
    }

    suspend fun onAckReceived(ack: WearAckPayload) {
        transport.completeAckWaiter(ack)
        if (ack.accepted) {
            applyAck(ack)
        }
    }

    suspend fun dismissError() {
        store.update { it.copy(lastError = WatchSyncError.NONE) }
    }

    private suspend fun requestSnapshotFromPhone() = flushMutex.withLock {
        _isSyncing.value = true
        try {
            val nodeId = transport.findPhoneNodeId()
            if (nodeId == null) {
                store.update { it.copy(lastError = WatchSyncError.PHONE_UNREACHABLE) }
                maybeUpdateTile(store.read(), currentLocalDate())
                return@withLock
            }
            val today = currentLocalDate()
            val req = WearSyncRequestPayload(
                requestId = uuidGenerator(),
                clientLocalDate = today.toString(),
                clientTimestampEpochMs = clock.now().toEpochMilliseconds(),
            )
            when (val outcome = transport.sendSyncRequestAndAwaitAck(nodeId, req, ackTimeoutMs)) {
                is WatchSendOutcome.Acked -> applyAck(outcome.ack)
                WatchSendOutcome.PhoneUnreachable -> {
                    store.update { it.copy(lastError = WatchSyncError.PHONE_UNREACHABLE) }
                }
                WatchSendOutcome.Timeout -> {
                    store.update { it.copy(lastError = WatchSyncError.SYNC_TIMEOUT) }
                }
                is WatchSendOutcome.Failed -> {
                    store.update { it.copy(lastError = WatchSyncError.SEND_FAILED) }
                }
            }
        } finally {
            _isSyncing.value = false
            maybeUpdateTile(store.read(), currentLocalDate())
        }
    }

    private suspend fun applyAck(ack: WearAckPayload) {
        val now = if (ack.serverEpochMs > 0L) ack.serverEpochMs else clock.now().toEpochMilliseconds()
        val today = currentLocalDate()
        val updated = store.update { current ->
            val remainingQueue = WatchStateProjector.removeAckedDelta(current.pendingDeltas, ack.refId)
            val nextSnapshot = ack.snapshot?.takeIf {
                WatchStateProjector.shouldAcceptSnapshot(current.snapshot, it)
            } ?: current.snapshot
            val clearOverride = remainingQueue.isEmpty() ||
                (nextSnapshot != null && current.selectedContainerOverrideId == nextSnapshot.lastSelectedContainerId)
            current.copy(
                snapshot = nextSnapshot,
                pendingDeltas = remainingQueue,
                lastSyncedEpochMs = now,
                lastError = WatchSyncError.NONE,
                selectedContainerOverrideId = if (clearOverride) null else current.selectedContainerOverrideId,
            )
        }
        maybeUpdateTile(updated, today)
    }

    private suspend fun unfreezeDeltaAndSetError(requestId: String, error: WatchSyncError) {
        val updated = store.update { current ->
            current.copy(
                pendingDeltas = current.pendingDeltas.map {
                    if (it.requestId == requestId) it.copy(inFlight = false) else it
                },
                lastError = error,
            )
        }
        maybeUpdateTile(updated, currentLocalDate())
    }

    private fun scheduleDebouncedFlush() {
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(debounceMs)
            flushNow()
        }
    }

    private suspend fun maybeUpdateTile(
        persisted: com.mgdevlab.opennutrilens.wear.data.logic.PersistedWatchState,
        today: LocalDate,
    ) {
        val key = WatchStateProjector.projectForDate(persisted, today).toTileRenderKey().asStorageKey()
        if (key != persisted.lastTileRenderKey) {
            store.update { it.copy(lastTileRenderKey = key) }
            tileUpdater.requestWaterTileUpdate()
        }
    }

    private fun currentLocalDate(): LocalDate =
        clock.now().toLocalDateTime(timeZoneProvider()).date
}
