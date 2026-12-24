package com.mgdevlab.opennutrilens.features.wear.domain

import com.mgdevlab.opennutrilens.core.platform.WearNodeAvailability
import com.mgdevlab.opennutrilens.core.platform.WearNodeStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** High-level sync state displayed in the discreet sync dot and Wear Settings. */
enum class WearSyncState {
    IDLE,
    SYNCING,
    SYNCED,
    OUT_OF_DATE,
}

/** Error codes surfaced only inside phone/watch app screens (never on the Tile). */
enum class WearSyncError {
    WATCH_UNREACHABLE,
    SYNC_TIMEOUT,
    SEND_FAILED,
    INVALID_PAYLOAD,
}

/** Live phone-side Wear OS sync status observed by Dashboard & Wear Settings. */
data class WearSyncStatusSnapshot(
    val isSupported: Boolean = false,
    val isSyncEnabled: Boolean = false,
    val hasEverConnected: Boolean = false,
    val nodeStatus: WearNodeStatus = WearNodeStatus(availability = WearNodeAvailability.NOT_SUPPORTED),
    val syncState: WearSyncState = WearSyncState.IDLE,
    val lastSyncedEpochMs: Long? = null,
    val lastError: WearSyncError? = null,
) {
    /** Discreet Dashboard indicator is hidden for phone-only users. */
    val shouldShowDashboardIndicator: Boolean
        get() = isSupported && (isSyncEnabled || hasEverConnected)
}

@Serializable
data class WearDrinkContainerPayload(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("amountMl") val amountMl: Int,
    @SerialName("sortOrder") val sortOrder: Int,
)

@Serializable
data class WearSnapshotPayload(
    @SerialName("v") val version: Int = 1,
    @SerialName("localDate") val localDate: String,
    @SerialName("waterMl") val waterMl: Int,
    @SerialName("waterGoalMl") val waterGoalMl: Int,
    @SerialName("kcalConsumed") val kcalConsumed: Int,
    @SerialName("kcalGoal") val kcalGoal: Int,
    @SerialName("proteinG") val proteinG: Int,
    @SerialName("proteinGoalG") val proteinGoalG: Int,
    @SerialName("carbsG") val carbsG: Int,
    @SerialName("carbsGoalG") val carbsGoalG: Int,
    @SerialName("fatG") val fatG: Int,
    @SerialName("fatGoalG") val fatGoalG: Int,
    @SerialName("containers") val containers: List<WearDrinkContainerPayload>,
    @SerialName("lastSelectedContainerId") val lastSelectedContainerId: String,
    @SerialName("watchThemeMode") val watchThemeMode: String,
    @SerialName("updatedAtEpochMs") val updatedAtEpochMs: Long,
    @SerialName("syncSeq") val syncSeq: Long,
) {
    /**
     * Content fingerprint excluding [updatedAtEpochMs] and [syncSeq] so echo pushes and no-op
     * updates are suppressed cleanly.
     */
    fun contentFingerprint(): String = buildString {
        append(localDate).append('|')
        append(waterMl).append('/').append(waterGoalMl).append('|')
        append(kcalConsumed).append('/').append(kcalGoal).append('|')
        append(proteinG).append('/').append(proteinGoalG).append('|')
        append(carbsG).append('/').append(carbsGoalG).append('|')
        append(fatG).append('/').append(fatGoalG).append('|')
        append(lastSelectedContainerId).append('|')
        append(watchThemeMode).append('|')
        containers.forEach { c ->
            append(c.id).append(':').append(c.name).append(':').append(c.amountMl).append(':').append(c.sortOrder).append(';')
        }
    }
}

@Serializable
data class WearWaterDeltaPayload(
    @SerialName("v") val version: Int = 1,
    @SerialName("requestId") val requestId: String,
    @SerialName("localDate") val localDate: String,
    @SerialName("deltaMl") val deltaMl: Int,
    @SerialName("selectedContainerId") val selectedContainerId: String,
    @SerialName("clientTimestampEpochMs") val clientTimestampEpochMs: Long,
)

@Serializable
data class WearSyncRequestPayload(
    @SerialName("v") val version: Int = 1,
    @SerialName("requestId") val requestId: String,
    @SerialName("clientLocalDate") val clientLocalDate: String,
    @SerialName("clientTimestampEpochMs") val clientTimestampEpochMs: Long,
)

@Serializable
data class WearAckPayload(
    @SerialName("v") val version: Int = 1,
    @SerialName("refId") val refId: String,
    @SerialName("accepted") val accepted: Boolean,
    @SerialName("serverEpochMs") val serverEpochMs: Long,
    @SerialName("snapshot") val snapshot: WearSnapshotPayload? = null,
)
