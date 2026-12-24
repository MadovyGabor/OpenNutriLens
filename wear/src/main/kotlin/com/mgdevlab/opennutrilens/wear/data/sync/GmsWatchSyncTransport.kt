package com.mgdevlab.opennutrilens.wear.data.sync

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Wearable
import com.mgdevlab.opennutrilens.wear.data.protocol.WearAckPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearProtocolPaths
import com.mgdevlab.opennutrilens.wear.data.protocol.WearSyncRequestPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearWaterDeltaPayload
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json

class GmsWatchSyncTransport(
    context: Context,
    private val json: Json,
) : WatchSyncTransport {

    private val appContext = context.applicationContext
    private val capabilityClient by lazy { Wearable.getCapabilityClient(appContext) }
    private val messageClient by lazy { Wearable.getMessageClient(appContext) }
    private val ackWaiters = ConcurrentHashMap<String, CompletableDeferred<WearAckPayload>>()

    override suspend fun findPhoneNodeId(): String? {
        return try {
            val info = capabilityClient
                .getCapability(WearProtocolPaths.PHONE_CAPABILITY, CapabilityClient.FILTER_REACHABLE)
                .await()
            val node = info.nodes.firstOrNull { it.isNearby } ?: info.nodes.firstOrNull()
            Log.d(TAG, "findPhoneNodeId: node=${node?.id} name=${node?.displayName}")
            node?.id
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            Log.w(TAG, "findPhoneNodeId: FAILED ${e.message}")
            null
        }
    }

    override suspend fun sendWaterDeltaAndAwaitAck(
        nodeId: String,
        payload: WearWaterDeltaPayload,
        timeoutMs: Long,
    ): WatchSendOutcome = sendAndAwaitAck(
        nodeId = nodeId,
        path = WearProtocolPaths.PATH_WATER_DELTA,
        refId = payload.requestId,
        body = json.encodeToString(payload),
        timeoutMs = timeoutMs,
    )

    override suspend fun sendSyncRequestAndAwaitAck(
        nodeId: String,
        payload: WearSyncRequestPayload,
        timeoutMs: Long,
    ): WatchSendOutcome = sendAndAwaitAck(
        nodeId = nodeId,
        path = WearProtocolPaths.PATH_REQUEST_SYNC,
        refId = payload.requestId,
        body = json.encodeToString(payload),
        timeoutMs = timeoutMs,
    )

    override suspend fun sendAck(nodeId: String, ack: WearAckPayload): Boolean {
        return try {
            messageClient
                .sendMessage(nodeId, WearProtocolPaths.PATH_ACK, json.encodeToString(ack).encodeToByteArray())
                .await()
            true
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            false
        }
    }

    override fun completeAckWaiter(ack: WearAckPayload) {
        ackWaiters[ack.refId]?.complete(ack)
    }

    private suspend fun sendAndAwaitAck(
        nodeId: String,
        path: String,
        refId: String,
        body: String,
        timeoutMs: Long,
    ): WatchSendOutcome {
        val deferred = CompletableDeferred<WearAckPayload>()
        ackWaiters[refId] = deferred
        return try {
            messageClient.sendMessage(nodeId, path, body.encodeToByteArray()).await()
            Log.d(TAG, "sendAndAwaitAck: sent node=$nodeId path=$path ref=$refId bytes=${body.length}")
            val ack = withTimeoutOrNull(timeoutMs) { deferred.await() }
            if (ack != null) {
                Log.d(TAG, "sendAndAwaitAck: ACKED ref=$refId accepted=${ack.accepted}")
                WatchSendOutcome.Acked(ack)
            } else {
                Log.w(TAG, "sendAndAwaitAck: TIMEOUT ref=$refId after ${timeoutMs}ms")
                WatchSendOutcome.Timeout
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            Log.w(TAG, "sendAndAwaitAck: FAILED path=$path err=${e.message}")
            WatchSendOutcome.Failed(e.message)
        } finally {
            ackWaiters.remove(refId)
        }
    }

    private companion object {
        const val TAG = "OpenNutriLensWear"
    }
}
