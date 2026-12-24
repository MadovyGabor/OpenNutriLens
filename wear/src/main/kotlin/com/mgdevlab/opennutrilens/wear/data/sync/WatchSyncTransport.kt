package com.mgdevlab.opennutrilens.wear.data.sync

import com.mgdevlab.opennutrilens.wear.data.protocol.WearAckPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearSyncRequestPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearWaterDeltaPayload

sealed interface WatchSendOutcome {
    data class Acked(val ack: WearAckPayload) : WatchSendOutcome
    data object PhoneUnreachable : WatchSendOutcome
    data object Timeout : WatchSendOutcome
    data class Failed(val reason: String?) : WatchSendOutcome
}

interface WatchSyncTransport {
    suspend fun findPhoneNodeId(): String?
    suspend fun sendWaterDeltaAndAwaitAck(
        nodeId: String,
        payload: WearWaterDeltaPayload,
        timeoutMs: Long,
    ): WatchSendOutcome
    suspend fun sendSyncRequestAndAwaitAck(
        nodeId: String,
        payload: WearSyncRequestPayload,
        timeoutMs: Long,
    ): WatchSendOutcome
    suspend fun sendAck(nodeId: String, ack: WearAckPayload): Boolean
    fun completeAckWaiter(ack: WearAckPayload)
}
