package com.mgdevlab.opennutrilens.core.platform

import kotlinx.coroutines.flow.SharedFlow

/** Availability of a paired Wear OS companion watch reachable via the Wearable Data Layer. */
enum class WearNodeAvailability {
    NOT_SUPPORTED,
    NO_WATCH_PAIRED,
    WATCH_DISCONNECTED,
    WATCH_CONNECTED,
}

/** Snapshot of the paired Wear OS watch node status. */
data class WearNodeStatus(
    val availability: WearNodeAvailability,
    val nodeId: String? = null,
    val displayName: String? = null,
)

/** Outcome of pushing a snapshot message to a connected watch and waiting for its ACK. */
sealed interface WearPushResult {
    data class Acked(val serverEpochMs: Long) : WearPushResult
    data object DataQueuedWatchUnreachable : WearPushResult
    data object Timeout : WearPushResult
    data class Failed(val reason: String?) : WearPushResult
}

/** Incoming event dispatched by the platform Wearable Data Layer listener. */
sealed interface WearIncomingEvent {
    data class WaterDeltaReceived(val sourceNodeId: String, val payloadJson: String) : WearIncomingEvent
    data class SyncRequested(val sourceNodeId: String, val payloadJson: String) : WearIncomingEvent
    data class AckReceived(val sourceNodeId: String, val payloadJson: String) : WearIncomingEvent
    data class CapabilityChanged(val status: WearNodeStatus) : WearIncomingEvent
}

/**
 * Shared Wearable Data Layer path and capability constants (wire protocol v1).
 */
object WearProtocolPaths {
    const val PHONE_CAPABILITY: String = "opennutrilens_phone_app"
    const val WEAR_CAPABILITY: String = "opennutrilens_wear_app"
    const val PATH_PREFIX: String = "/opennutrilens/v1"
    const val PATH_SNAPSHOT_DATA_ITEM: String = "$PATH_PREFIX/snapshot"
    const val PATH_SNAPSHOT_PUSH: String = "$PATH_PREFIX/snapshot_push"
    const val PATH_WATER_DELTA: String = "$PATH_PREFIX/water_delta"
    const val PATH_REQUEST_SYNC: String = "$PATH_PREFIX/request_sync"
    const val PATH_ACK: String = "$PATH_PREFIX/ack"
    const val DATA_KEY_PAYLOAD: String = "payload"
    const val DEFAULT_ACK_TIMEOUT_MS: Long = 6_000L
}

/**
 * Platform bridge isolating Wear OS Wearable Data Layer APIs from `commonMain`.
 */
interface WearSyncBridge {
    fun isSupported(): Boolean
    val incomingEvents: SharedFlow<WearIncomingEvent>
    suspend fun checkConnectedWatch(): WearNodeStatus
    suspend fun putSnapshotDataItem(snapshotJson: String): Boolean
    suspend fun sendSnapshotPushAndAwaitAck(
        nodeId: String,
        snapshotJson: String,
        expectedRefId: String,
        timeoutMs: Long = WearProtocolPaths.DEFAULT_ACK_TIMEOUT_MS,
    ): WearPushResult
    suspend fun sendAck(nodeId: String, ackJson: String): Boolean
    fun dispatchIncomingMessage(sourceNodeId: String, path: String, data: ByteArray)
    fun dispatchCapabilityChanged(status: WearNodeStatus)
}
