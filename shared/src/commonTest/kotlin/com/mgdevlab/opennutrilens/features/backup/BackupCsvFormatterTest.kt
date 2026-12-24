package com.mgdevlab.opennutrilens.features.backup

import com.mgdevlab.opennutrilens.features.backup.domain.BackupCsvFormatter
import com.mgdevlab.opennutrilens.features.backup.domain.BackupDataV1
import com.mgdevlab.opennutrilens.features.backup.domain.BackupLoggedMeal
import com.mgdevlab.opennutrilens.features.backup.domain.BackupMealItem
import com.mgdevlab.opennutrilens.features.backup.domain.BackupPayloadV1
import com.mgdevlab.opennutrilens.features.backup.domain.BackupWaterLog
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BackupCsvFormatterTest {

    private val formatter = BackupCsvFormatter()

    @Test
    fun formatsUtf8BomRfc4180DiacriticsFormulaGuardAndRowOrder() {
        val payload = BackupPayloadV1(
            data = BackupDataV1(
                loggedMeals = listOf(
                    BackupLoggedMeal(
                        uuid = "m1",
                        localDate = "2026-01-05",
                        mealSlot = "LUNCH",
                        name = "Csirkemell paprikás, \"extra\"",
                        source = "AI",
                        totalGrams = 300.0,
                        totalCaloriesKcal = 450.0,
                        totalProteinG = 40.0,
                        totalCarbsG = 25.0,
                        totalFatG = 20.0,
                        loggedAtEpochMs = 1_767_614_400_000L, // 2026-01-05 12:00 UTC
                        updatedAtEpochMs = 1_767_614_400_000L,
                        items = listOf(
                            BackupMealItem("i2", "=SUM(A1)", 150.0, 200.0, 10.0, 20.0, 5.0, sortOrder = 1),
                            BackupMealItem("i1", "Bryndzové halušky", 150.0, 250.0, 30.0, 5.0, 15.0, sortOrder = 0),
                        ),
                    ),
                ),
                waterLogs = listOf(
                    BackupWaterLog(
                        uuid = "w1",
                        localDate = "2026-01-05",
                        amountMl = 250,
                        loggedAtEpochMs = 1_767_618_000_000L, // 13:00 UTC
                        updatedAtEpochMs = 1_767_618_000_000L,
                    ),
                ),
            ),
        )

        val bytes = formatter.formatToBytes(payload, TimeZone.UTC)
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])

        val csv = bytes.copyOfRange(3, bytes.size).decodeToString()
        assertTrue(csv.contains("\r\n"))

        val lines = csv.split("\r\n").filter { it.isNotEmpty() }
        assertEquals(5, lines.size)
        assertTrue(lines[0].startsWith("type,date,time,meal_slot,name"))
        assertTrue(lines[1].startsWith("MEAL,2026-01-05,12:00,LUNCH,\"Csirkemell paprikás, \"\"extra\"\"\""))
        assertTrue(lines[2].startsWith("MEAL_ITEM,2026-01-05,12:00,LUNCH,Bryndzové halušky"))
        assertTrue(lines[3].contains("'=SUM(A1)"))
        assertTrue(lines[3].contains(",m1,i2"))
        assertTrue(lines[4].startsWith("WATER,2026-01-05,13:00,,"))
    }
}
