package com.mgdevlab.opennutrilens.wear.data.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
    const val DELTA_DEBOUNCE_MS: Long = 1_500L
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
)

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

object WatchDefaults {
    const val DEFAULT_WATER_GOAL_ML: Int = 2500
    const val DEFAULT_CONTAINER_ID: String = "preset_glass"
    const val THEME_BASIC_OLED: String = "BASIC_OLED"
    const val THEME_APP_THEME: String = "APP_THEME"

    val DEFAULT_CONTAINERS: List<WearDrinkContainerPayload> = listOf(
        WearDrinkContainerPayload(id = "preset_sip", name = "Sip", amountMl = 50, sortOrder = 0),
        WearDrinkContainerPayload(id = "preset_glass", name = "Glass", amountMl = 250, sortOrder = 1),
        WearDrinkContainerPayload(id = "preset_bottle", name = "Bottle", amountMl = 500, sortOrder = 2),
        WearDrinkContainerPayload(id = "preset_large_bottle", name = "Large Bottle", amountMl = 1000, sortOrder = 3),
    )
}
