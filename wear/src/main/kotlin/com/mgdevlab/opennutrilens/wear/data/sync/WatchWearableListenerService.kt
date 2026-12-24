package com.mgdevlab.opennutrilens.wear.data.sync

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.mgdevlab.opennutrilens.wear.WearApplication
import com.mgdevlab.opennutrilens.wear.data.protocol.WearAckPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearProtocolPaths
import com.mgdevlab.opennutrilens.wear.data.protocol.WearSnapshotPayload
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WatchWearableListenerService : WearableListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        val app = applicationContext as? WearApplication ?: return
        dataEvents.forEach { event ->
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearProtocolPaths.PATH_SNAPSHOT_DATA_ITEM
            ) {
                val payloadJson = DataMapItem.fromDataItem(event.dataItem)
                    .dataMap
                    .getString(WearProtocolPaths.DATA_KEY_PAYLOAD)
                    ?: return@forEach
                val snapshot = try {
                    app.json.decodeFromString<WearSnapshotPayload>(payloadJson)
                } catch (_: Exception) {
                    return@forEach
                }
                serviceScope.launch {
                    app.syncManager.onSnapshotReceived(snapshot = snapshot)
                }
            }
        }
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        val app = applicationContext as? WearApplication ?: return
        val body = messageEvent.data.decodeToString()
        when (messageEvent.path) {
            WearProtocolPaths.PATH_SNAPSHOT_PUSH -> {
                val snapshot = try {
                    app.json.decodeFromString<WearSnapshotPayload>(body)
                } catch (_: Exception) {
                    return
                }
                serviceScope.launch {
                    app.syncManager.onSnapshotReceived(
                        snapshot = snapshot,
                        sourceNodeId = messageEvent.sourceNodeId,
                        ackRefId = "seq:${snapshot.syncSeq}",
                    )
                }
            }
            WearProtocolPaths.PATH_ACK -> {
                val ack = try {
                    app.json.decodeFromString<WearAckPayload>(body)
                } catch (_: Exception) {
                    return
                }
                serviceScope.launch {
                    app.syncManager.onAckReceived(ack)
                }
            }
        }
    }
}
