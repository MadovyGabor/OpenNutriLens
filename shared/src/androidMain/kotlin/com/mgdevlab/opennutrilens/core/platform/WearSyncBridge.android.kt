package com.mgdevlab.opennutrilens.core.platform

import android.content.Context
import android.util.Log
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Android GMS Wearable Data Layer implementation of [WearSyncBridge].
 */
class AndroidWearSyncBridge(
    context: Context,
) : WearSyncBridge {

    private val appContext = context.applicationContext
    private val dataClient by lazy { Wearable.getDataClient(appContext) }
    private val messageClient by lazy { Wearable.getMessageClient(appContext) }
    private val capabilityClient by lazy { Wearable.getCapabilityClient(appContext) }

    private val _incomingEvents = MutableSharedFlow<WearIncomingEvent>(extraBufferCapacity = 32)
    override val incomingEvents: SharedFlow<WearIncomingEvent> = _incomingEvents.asSharedFlow()

    private val ackWaiters = ConcurrentHashMap<String, CompletableDeferred<Long>>()
    private val json = Json { ignoreUnknownKeys = true }

    override fun isSupported(): Boolean = true

    override suspend fun checkConnectedWatch(): WearNodeStatus {
        return try {
            val reachableInfo = capabilityClient
                .getCapability(WearProtocolPaths.WEAR_CAPABILITY, CapabilityClient.FILTER_REACHABLE)
                .await()
            val reachableNode = reachableInfo.nodes.firstOrNull { it.isNearby }
                ?: reachableInfo.nodes.firstOrNull()
            if (reachableNode != null) {
                Log.d(TAG, "checkConnectedWatch: CONNECTED node=${reachableNode.id} name=${reachableNode.displayName} nearby=${reachableNode.isNearby}")
                return WearNodeStatus(
                    availability = WearNodeAvailability.WATCH_CONNECTED,
                    nodeId = reachableNode.id,
                    displayName = reachableNode.displayName,
                )
            }

            val allInfo = capabilityClient
                .getCapability(WearProtocolPaths.WEAR_CAPABILITY, CapabilityClient.FILTER_ALL)
                .await()
            val knownNode = allInfo.nodes.firstOrNull()
            if (knownNode != null) {
                Log.d(TAG, "checkConnectedWatch: DISCONNECTED node=${knownNode.id} name=${knownNode.displayName}")
                WearNodeStatus(
                    availability = WearNodeAvailability.WATCH_DISCONNECTED,
                    nodeId = knownNode.id,
                    displayName = knownNode.displayName,
                )
            } else {
                Log.d(TAG, "checkConnectedWatch: NO_WATCH_PAIRED")
                WearNodeStatus(availability = WearNodeAvailability.NO_WATCH_PAIRED)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: ApiException) {
            Log.w(TAG, "checkConnectedWatch: ApiException code=${e.statusCode} msg=${e.message}")
            val availability = when (e.statusCode) {
                CommonStatusCodes.API_NOT_CONNECTED,
                ConnectionResult.API_UNAVAILABLE,
                -> WearNodeAvailability.NOT_SUPPORTED
                else -> WearNodeAvailability.WATCH_DISCONNECTED
            }
            WearNodeStatus(availability = availability)
        } catch (e: Exception) {
            Log.w(TAG, "checkConnectedWatch: Exception ${e.message}")
            WearNodeStatus(availability = WearNodeAvailability.NO_WATCH_PAIRED)
        }
    }

    override suspend fun putSnapshotDataItem(snapshotJson: String): Boolean {
        return try {
            val request = PutDataMapRequest.create(WearProtocolPaths.PATH_SNAPSHOT_DATA_ITEM).apply {
                dataMap.putString(WearProtocolPaths.DATA_KEY_PAYLOAD, snapshotJson)
            }.asPutDataRequest().setUrgent()
            dataClient.putDataItem(request).await()
            Log.d(TAG, "putSnapshotDataItem: OK bytes=${snapshotJson.length}")
            true
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: Exception) {
            Log.w(TAG, "putSnapshotDataItem: FAILED ${e.message}")
            false
        }
    }

    override suspend fun sendSnapshotPushAndAwaitAck(
        nodeId: String,
        snapshotJson: String,
        expectedRefId: String,
        timeoutMs: Long,
    ): WearPushResult {
        val deferred = CompletableDeferred<Long>()
        ackWaiters[expectedRefId] = deferred
        return try {
            messageClient
                .sendMessage(nodeId, WearProtocolPaths.PATH_SNAPSHOT_PUSH, snapshotJson.encodeToByteArray())
                .await()
            Log.d(TAG, "sendSnapshotPush: sent node=$nodeId ref=$expectedRefId bytes=${snapshotJson.length}")
            val ackEpochMs = withTimeoutOrNull(timeoutMs) { deferred.await() }
            if (ackEpochMs != null) {
                Log.d(TAG, "sendSnapshotPush: ACKED ref=$expectedRefId serverEpochMs=$ackEpochMs")
                WearPushResult.Acked(serverEpochMs = ackEpochMs)
            } else {
                Log.w(TAG, "sendSnapshotPush: TIMEOUT ref=$expectedRefId after ${timeoutMs}ms")
                WearPushResult.Timeout
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: ApiException) {
            Log.w(TAG, "sendSnapshotPush: ApiException code=${e.statusCode} msg=${e.message}")
            WearPushResult.Failed(e.message)
        } catch (e: Exception) {
            Log.w(TAG, "sendSnapshotPush: Exception ${e.message}")
            WearPushResult.Failed(e.message)
        } finally {
            ackWaiters.remove(expectedRefId)
        }
    }

    override suspend fun sendAck(nodeId: String, ackJson: String): Boolean {
        return try {
            messageClient
                .sendMessage(nodeId, WearProtocolPaths.PATH_ACK, ackJson.encodeToByteArray())
                .await()
            true
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            false
        }
    }

    override fun dispatchIncomingMessage(sourceNodeId: String, path: String, data: ByteArray) {
        val payloadJson = data.decodeToString()
        Log.d(TAG, "dispatchIncomingMessage: from=$sourceNodeId path=$path bytes=${data.size}")
        when (path) {
            WearProtocolPaths.PATH_WATER_DELTA -> {
                _incomingEvents.tryEmit(WearIncomingEvent.WaterDeltaReceived(sourceNodeId, payloadJson))
            }
            WearProtocolPaths.PATH_REQUEST_SYNC -> {
                _incomingEvents.tryEmit(WearIncomingEvent.SyncRequested(sourceNodeId, payloadJson))
            }
            WearProtocolPaths.PATH_ACK -> {
                completeAckWaiterIfPresent(payloadJson)
                _incomingEvents.tryEmit(WearIncomingEvent.AckReceived(sourceNodeId, payloadJson))
            }
        }
    }

    override fun dispatchCapabilityChanged(status: WearNodeStatus) {
        _incomingEvents.tryEmit(WearIncomingEvent.CapabilityChanged(status))
    }

    private fun completeAckWaiterIfPresent(payloadJson: String) {
        try {
            val obj = json.parseToJsonElement(payloadJson).jsonObject
            val refId = obj["refId"]?.jsonPrimitive?.content ?: return
            val serverEpochMs = obj["serverEpochMs"]?.jsonPrimitive?.longOrNull ?: 0L
            ackWaiters[refId]?.complete(serverEpochMs)
        } catch (_: Exception) {
            // Ignore malformed ACK payload
        }
    }

    private companion object {
        const val TAG = "OpenNutriLensWear"
    }
}
