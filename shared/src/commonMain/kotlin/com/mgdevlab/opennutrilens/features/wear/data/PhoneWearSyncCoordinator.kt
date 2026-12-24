package com.mgdevlab.opennutrilens.features.wear.data

import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.platform.WearIncomingEvent
import com.mgdevlab.opennutrilens.core.platform.WearNodeAvailability
import com.mgdevlab.opennutrilens.core.platform.WearNodeStatus
import com.mgdevlab.opennutrilens.core.platform.WearProtocolPaths
import com.mgdevlab.opennutrilens.core.platform.WearPushResult
import com.mgdevlab.opennutrilens.core.platform.WearSyncBridge
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainerRepository
import com.mgdevlab.opennutrilens.features.wear.domain.ApplyWearDeltaResult
import com.mgdevlab.opennutrilens.features.wear.domain.ApplyWearWaterDeltaUseCase
import com.mgdevlab.opennutrilens.features.wear.domain.BuildWearSnapshotUseCase
import com.mgdevlab.opennutrilens.features.wear.domain.WearAckPayload
import com.mgdevlab.opennutrilens.features.wear.domain.WearSnapshotPayload
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncError
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncRequestPayload
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncState
import com.mgdevlab.opennutrilens.features.wear.domain.WearSyncStatusSnapshot
import com.mgdevlab.opennutrilens.features.wear.domain.WearWaterDeltaPayload
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json

/**
 * Battery-optimized, event-driven phone-side Wear OS synchronization coordinator.
 *
 * - Stays completely dormant while `!wearSyncEnabled && !wearHasConnected`.
 * - Zero polling loops and zero continuous background services.
 * - Debounces reactive snapshot pushes by `500ms` and suppresses echo loops using content hashing.
 * - Uses a single `6s` ACK timeout per push with no automatic retry storm.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class PhoneWearSyncCoordinator(
    private val wearSyncBridge: WearSyncBridge,
    private val observeDashboardUseCase: ObserveDashboardUseCase,
    private val drinkContainerRepository: DrinkContainerRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val buildWearSnapshotUseCase: BuildWearSnapshotUseCase,
    private val applyWearWaterDeltaUseCase: ApplyWearWaterDeltaUseCase,
    private val json: Json,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val pushDebounceMs: Long = DEFAULT_PUSH_DEBOUNCE_MS,
    private val ackTimeoutMs: Long = WearProtocolPaths.DEFAULT_ACK_TIMEOUT_MS,
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val pushMutex = Mutex()
    private val todayFlow = MutableStateFlow(currentLocalDate())

    private var started = false
    private var lastConfirmedFingerprint: String? = null
    private var lastSyncedDate: LocalDate? = null

    private val _status = MutableStateFlow(
        WearSyncStatusSnapshot(
            isSupported = wearSyncBridge.isSupported(),
            nodeStatus = WearNodeStatus(
                availability = if (wearSyncBridge.isSupported()) {
                    WearNodeAvailability.NO_WATCH_PAIRED
                } else {
                    WearNodeAvailability.NOT_SUPPORTED
                },
            ),
        ),
    )
    val status: StateFlow<WearSyncStatusSnapshot> = _status.asStateFlow()

    fun start() {
        if (started) return
        started = true

        // Mirror preference state into status
        scope.launch {
            appPreferencesRepository.observePreferences()
                .map { prefs ->
                    Triple(prefs.wearSyncEnabled, prefs.wearHasConnected, prefs.wearLastSyncedEpochMs)
                }
                .distinctUntilChanged()
                .collect { (enabled, hasConnected, lastSynced) ->
                    _status.update { current ->
                        current.copy(
                            isSyncEnabled = enabled,
                            hasEverConnected = hasConnected,
                            lastSyncedEpochMs = lastSynced ?: current.lastSyncedEpochMs,
                        )
                    }
                }
        }

        if (!wearSyncBridge.isSupported()) return

        // Incoming event handler
        scope.launch {
            wearSyncBridge.incomingEvents.collect { event ->
                handleIncomingEvent(event)
            }
        }

        // Reactive outbound snapshot observer — dormant while phone-only
        scope.launch {
            appPreferencesRepository.observePreferences()
                .map { it.wearSyncEnabled || it.wearHasConnected }
                .distinctUntilChanged()
                .flatMapLatest { active ->
                    if (!active) {
                        emptyFlow()
                    } else {
                        todayFlow.flatMapLatest { date ->
                            combine(
                                observeDashboardUseCase(date),
                                drinkContainerRepository.observeContainers(),
                                appPreferencesRepository.observePreferences(),
                            ) { dashboard, containers, prefs ->
                                val payload = buildWearSnapshotUseCase(
                                    today = date,
                                    dashboard = dashboard,
                                    containers = containers,
                                    preferences = prefs,
                                    updatedAtEpochMs = clock.now().toEpochMilliseconds(),
                                    syncSeq = prefs.wearSyncSeq + 1L,
                                )
                                payload to payload.contentFingerprint()
                            }
                        }
                            .distinctUntilChangedBy { it.second }
                            .debounce(pushDebounceMs)
                    }
                }
                .collect { (payload, fingerprint) ->
                    if (fingerprint == lastConfirmedFingerprint) return@collect
                    pushSnapshotInternal(payload = payload, fingerprint = fingerprint)
                }
        }
    }

    suspend fun refreshConnectionStatus(): WearNodeStatus {
        val node = wearSyncBridge.checkConnectedWatch()
        if (node.availability == WearNodeAvailability.WATCH_CONNECTED) {
            appPreferencesRepository.setWearHasConnected(true)
        }
        _status.update { current ->
            current.copy(
                nodeStatus = node,
                hasEverConnected = current.hasEverConnected || node.availability == WearNodeAvailability.WATCH_CONNECTED,
            )
        }
        return node
    }

    /** Explicit manual sync triggered from phone Settings. */
    suspend fun syncNow() {
        if (!wearSyncBridge.isSupported()) return
        val today = currentLocalDate()
        todayFlow.value = today
        val (payload, fingerprint) = buildCurrentSnapshot(today)
        pushSnapshotInternal(payload = payload, fingerprint = fingerprint)
    }

    /** Single check when phone app returns to foreground; no retry loop. */
    fun onAppResumed() {
        if (!wearSyncBridge.isSupported()) return
        val today = currentLocalDate()
        val dateRolledOver = today != todayFlow.value || (lastSyncedDate != null && lastSyncedDate != today)
        todayFlow.value = today

        val current = _status.value
        val active = current.isSyncEnabled || current.hasEverConnected
        if (!active) return

        if (dateRolledOver || current.syncState == WearSyncState.OUT_OF_DATE) {
            scope.launch {
                val (payload, fingerprint) = buildCurrentSnapshot(today)
                pushSnapshotInternal(payload = payload, fingerprint = fingerprint)
            }
        }
    }

    private suspend fun handleIncomingEvent(event: WearIncomingEvent) {
        when (event) {
            is WearIncomingEvent.WaterDeltaReceived -> handleWaterDelta(event.sourceNodeId, event.payloadJson)
            is WearIncomingEvent.SyncRequested -> handleSyncRequest(event.sourceNodeId, event.payloadJson)
            is WearIncomingEvent.CapabilityChanged -> {
                if (event.status.availability == WearNodeAvailability.WATCH_CONNECTED) {
                    appPreferencesRepository.setWearHasConnected(true)
                }
                _status.update { current ->
                    current.copy(
                        nodeStatus = event.status,
                        hasEverConnected = current.hasEverConnected || event.status.availability == WearNodeAvailability.WATCH_CONNECTED,
                    )
                }
            }
            is WearIncomingEvent.AckReceived -> Unit
        }
    }

    private suspend fun handleWaterDelta(sourceNodeId: String, payloadJson: String) {
        val delta = try {
            json.decodeFromString<WearWaterDeltaPayload>(payloadJson)
        } catch (_: Exception) {
            _status.update { it.copy(syncState = WearSyncState.OUT_OF_DATE, lastError = WearSyncError.INVALID_PAYLOAD) }
            return
        }

        val result = applyWearWaterDeltaUseCase(delta)
        if (result is ApplyWearDeltaResult.Failed) {
            _status.update { it.copy(syncState = WearSyncState.OUT_OF_DATE, lastError = result.error) }
            val ack = WearAckPayload(
                refId = delta.requestId,
                accepted = false,
                serverEpochMs = clock.now().toEpochMilliseconds(),
                snapshot = null,
            )
            wearSyncBridge.sendAck(sourceNodeId, json.encodeToString(ack))
            return
        }

        sendAuthoritativeSnapshotAck(sourceNodeId = sourceNodeId, refId = delta.requestId)
    }

    private suspend fun handleSyncRequest(sourceNodeId: String, payloadJson: String) {
        val request = try {
            json.decodeFromString<WearSyncRequestPayload>(payloadJson)
        } catch (_: Exception) {
            return
        }
        sendAuthoritativeSnapshotAck(sourceNodeId = sourceNodeId, refId = request.requestId)
    }

    private suspend fun sendAuthoritativeSnapshotAck(sourceNodeId: String, refId: String) = pushMutex.withLock {
        val now = clock.now().toEpochMilliseconds()
        val today = currentLocalDate()
        todayFlow.value = today
        appPreferencesRepository.setWearHasConnected(true)

        val (snapshot, fingerprint) = buildCurrentSnapshot(today, nowEpochMs = now)
        val snapshotJson = json.encodeToString(snapshot)
        lastConfirmedFingerprint = fingerprint
        lastSyncedDate = today

        wearSyncBridge.putSnapshotDataItem(snapshotJson)
        val ack = WearAckPayload(
            refId = refId,
            accepted = true,
            serverEpochMs = now,
            snapshot = snapshot,
        )
        wearSyncBridge.sendAck(sourceNodeId, json.encodeToString(ack))
        appPreferencesRepository.updateWearSyncMeta(lastSyncedEpochMs = now, syncSeq = snapshot.syncSeq)

        _status.update { current ->
            current.copy(
                hasEverConnected = true,
                nodeStatus = current.nodeStatus.copy(
                    availability = WearNodeAvailability.WATCH_CONNECTED,
                    nodeId = sourceNodeId,
                ),
                syncState = WearSyncState.SYNCED,
                lastSyncedEpochMs = now,
                lastError = null,
            )
        }
    }

    private suspend fun pushSnapshotInternal(
        payload: WearSnapshotPayload,
        fingerprint: String,
    ) = pushMutex.withLock {
        _status.update { it.copy(syncState = WearSyncState.SYNCING, lastError = null) }
        try {
            val snapshotJson = json.encodeToString(payload)
            wearSyncBridge.putSnapshotDataItem(snapshotJson)

            val node = refreshConnectionStatus()
            val nodeId = node.nodeId
            if (node.availability != WearNodeAvailability.WATCH_CONNECTED || nodeId == null) {
                _status.update {
                    it.copy(
                        syncState = WearSyncState.OUT_OF_DATE,
                        lastError = WearSyncError.WATCH_UNREACHABLE,
                    )
                }
                return@withLock
            }

            val expectedRefId = "seq:${payload.syncSeq}"
            when (
                val pushResult = wearSyncBridge.sendSnapshotPushAndAwaitAck(
                    nodeId = nodeId,
                    snapshotJson = snapshotJson,
                    expectedRefId = expectedRefId,
                    timeoutMs = ackTimeoutMs,
                )
            ) {
                is WearPushResult.Acked -> {
                    val syncedAt = if (pushResult.serverEpochMs > 0L) {
                        pushResult.serverEpochMs
                    } else {
                        clock.now().toEpochMilliseconds()
                    }
                    lastConfirmedFingerprint = fingerprint
                    lastSyncedDate = LocalDate.parse(payload.localDate)
                    appPreferencesRepository.updateWearSyncMeta(
                        lastSyncedEpochMs = syncedAt,
                        syncSeq = payload.syncSeq,
                    )
                    appPreferencesRepository.setWearHasConnected(true)
                    _status.update {
                        it.copy(
                            hasEverConnected = true,
                            syncState = WearSyncState.SYNCED,
                            lastSyncedEpochMs = syncedAt,
                            lastError = null,
                        )
                    }
                }
                WearPushResult.Timeout -> {
                    _status.update {
                        it.copy(
                            syncState = WearSyncState.OUT_OF_DATE,
                            lastError = WearSyncError.SYNC_TIMEOUT,
                        )
                    }
                }
                WearPushResult.DataQueuedWatchUnreachable -> {
                    _status.update {
                        it.copy(
                            syncState = WearSyncState.OUT_OF_DATE,
                            lastError = WearSyncError.WATCH_UNREACHABLE,
                        )
                    }
                }
                is WearPushResult.Failed -> {
                    _status.update {
                        it.copy(
                            syncState = WearSyncState.OUT_OF_DATE,
                            lastError = WearSyncError.SEND_FAILED,
                        )
                    }
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            _status.update {
                it.copy(
                    syncState = WearSyncState.OUT_OF_DATE,
                    lastError = WearSyncError.SEND_FAILED,
                )
            }
        }
    }

    private suspend fun buildCurrentSnapshot(
        today: LocalDate,
        nowEpochMs: Long = clock.now().toEpochMilliseconds(),
    ): Pair<WearSnapshotPayload, String> {
        val dashboard = observeDashboardUseCase(today).first()
        val containers = drinkContainerRepository.observeContainers().first()
        val prefs = appPreferencesRepository.observePreferences().first()
        val payload = buildWearSnapshotUseCase(
            today = today,
            dashboard = dashboard,
            containers = containers,
            preferences = prefs,
            updatedAtEpochMs = nowEpochMs,
            syncSeq = prefs.wearSyncSeq + 1L,
        )
        return payload to payload.contentFingerprint()
    }

    private fun currentLocalDate(): LocalDate =
        clock.now().toLocalDateTime(timeZoneProvider()).date

    companion object {
        const val DEFAULT_PUSH_DEBOUNCE_MS: Long = 500L
    }
}
