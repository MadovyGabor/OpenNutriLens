package com.mgdevlab.opennutrilens.core.platform

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * No-op iOS implementation of [WearSyncBridge].
 */
class IosWearSyncBridge : WearSyncBridge {
    private val _incomingEvents = MutableSharedFlow<WearIncomingEvent>()
    override val incomingEvents: SharedFlow<WearIncomingEvent> = _incomingEvents.asSharedFlow()

    override fun isSupported(): Boolean = false

    override suspend fun checkConnectedWatch(): WearNodeStatus =
        WearNodeStatus(availability = WearNodeAvailability.NOT_SUPPORTED)

    override suspend fun putSnapshotDataItem(snapshotJson: String): Boolean = false

    override suspend fun sendSnapshotPushAndAwaitAck(
        nodeId: String,
        snapshotJson: String,
        expectedRefId: String,
        timeoutMs: Long,
    ): WearPushResult = WearPushResult.DataQueuedWatchUnreachable

    override suspend fun sendAck(nodeId: String, ackJson: String): Boolean = false

    override fun dispatchIncomingMessage(sourceNodeId: String, path: String, data: ByteArray) = Unit

    override fun dispatchCapabilityChanged(status: WearNodeStatus) = Unit
}
