package com.mgdevlab.opennutrilens.wear

import com.mgdevlab.opennutrilens.wear.data.protocol.WearAckPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearDrinkContainerPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearSnapshotPayload
import com.mgdevlab.opennutrilens.wear.data.protocol.WearWaterDeltaPayload
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class WatchProtocolContractTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun snapshotRoundTripAndIgnoresUnknownFutureFields() {
        val raw = """
            {
              "v": 1,
              "localDate": "2026-12-24",
              "waterMl": 750,
              "waterGoalMl": 2500,
              "kcalConsumed": 1400,
              "kcalGoal": 2100,
              "proteinG": 90,
              "proteinGoalG": 160,
              "carbsG": 140,
              "carbsGoalG": 220,
              "fatG": 45,
              "fatGoalG": 70,
              "containers": [
                {"id": "preset_glass", "name": "Glass", "amountMl": 250, "sortOrder": 1}
              ],
              "lastSelectedContainerId": "preset_glass",
              "watchThemeMode": "BASIC_OLED",
              "updatedAtEpochMs": 123456789,
              "syncSeq": 7,
              "futureField": "ignored"
            }
        """.trimIndent()

        val decoded = json.decodeFromString<WearSnapshotPayload>(raw)
        assertEquals("2026-12-24", decoded.localDate)
        assertEquals(750, decoded.waterMl)
        assertEquals("preset_glass", decoded.lastSelectedContainerId)
        assertEquals(7L, decoded.syncSeq)
        assertEquals(
            WearDrinkContainerPayload("preset_glass", "Glass", 250, 1),
            decoded.containers.single(),
        )
    }

    @Test
    fun waterDeltaAndAckRoundTrip() {
        val delta = WearWaterDeltaPayload(
            requestId = "req-42",
            localDate = "2026-12-24",
            deltaMl = 500,
            selectedContainerId = "preset_bottle",
            clientTimestampEpochMs = 999L,
        )
        val encodedDelta = json.encodeToString(delta)
        assertEquals(delta, json.decodeFromString<WearWaterDeltaPayload>(encodedDelta))

        val ack = WearAckPayload(refId = "req-42", accepted = true, serverEpochMs = 1000L, snapshot = null)
        val encodedAck = json.encodeToString(ack)
        assertEquals(ack, json.decodeFromString<WearAckPayload>(encodedAck))
    }
}
