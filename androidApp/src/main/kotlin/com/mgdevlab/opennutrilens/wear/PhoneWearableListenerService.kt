package com.mgdevlab.opennutrilens.wear

import com.google.android.gms.wearable.CapabilityInfo
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.mgdevlab.opennutrilens.core.platform.WearNodeAvailability
import com.mgdevlab.opennutrilens.core.platform.WearNodeStatus
import com.mgdevlab.opennutrilens.core.platform.WearSyncBridge
import org.koin.core.context.GlobalContext

/**
 * On-demand Wearable Data Layer listener service woken by Google Play Services only for
 * `/opennutrilens/v1` messages and `opennutrilens_wear_app` capability changes.
 */
class PhoneWearableListenerService : WearableListenerService() {

    override fun onMessageReceived(messageEvent: MessageEvent) {
        val bridge = GlobalContext.getOrNull()?.getOrNull<WearSyncBridge>() ?: return
        bridge.dispatchIncomingMessage(
            sourceNodeId = messageEvent.sourceNodeId,
            path = messageEvent.path,
            data = messageEvent.data,
        )
    }

    override fun onCapabilityChanged(capabilityInfo: CapabilityInfo) {
        val bridge = GlobalContext.getOrNull()?.getOrNull<WearSyncBridge>() ?: return
        val connectedNode = capabilityInfo.nodes.firstOrNull { it.isNearby }
            ?: capabilityInfo.nodes.firstOrNull()
        val status = if (connectedNode != null) {
            WearNodeStatus(
                availability = WearNodeAvailability.WATCH_CONNECTED,
                nodeId = connectedNode.id,
                displayName = connectedNode.displayName,
            )
        } else {
            WearNodeStatus(availability = WearNodeAvailability.WATCH_DISCONNECTED)
        }
        bridge.dispatchCapabilityChanged(status)
    }
}
