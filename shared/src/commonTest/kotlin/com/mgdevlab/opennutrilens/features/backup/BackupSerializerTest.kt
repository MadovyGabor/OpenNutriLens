package com.mgdevlab.opennutrilens.features.backup

import com.mgdevlab.opennutrilens.features.backup.domain.BackupBarcodePortion
import com.mgdevlab.opennutrilens.features.backup.domain.BackupCachedBarcode
import com.mgdevlab.opennutrilens.features.backup.domain.BackupDailyGoals
import com.mgdevlab.opennutrilens.features.backup.domain.BackupDataV1
import com.mgdevlab.opennutrilens.features.backup.domain.BackupDecodeResult
import com.mgdevlab.opennutrilens.features.backup.domain.BackupDrinkContainer
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportError
import com.mgdevlab.opennutrilens.features.backup.domain.BackupLoggedMeal
import com.mgdevlab.opennutrilens.features.backup.domain.BackupMealItem
import com.mgdevlab.opennutrilens.features.backup.domain.BackupPayloadV1
import com.mgdevlab.opennutrilens.features.backup.domain.BackupPortablePreferences
import com.mgdevlab.opennutrilens.features.backup.domain.BackupSavedTemplate
import com.mgdevlab.opennutrilens.features.backup.domain.BackupSerializer
import com.mgdevlab.opennutrilens.features.backup.domain.BackupTemplateItem
import com.mgdevlab.opennutrilens.features.backup.domain.BackupTemplatePortion
import com.mgdevlab.opennutrilens.features.backup.domain.BackupUserProfile
import com.mgdevlab.opennutrilens.features.backup.domain.BackupWaterLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

class BackupSerializerTest {

    private val serializer = BackupSerializer()

    @Test
    fun roundTripPreservesAllSectionsAndExcludesSecretsAndDeviceFields() {
        val payload = BackupPayloadV1(
            schemaVersion = 1,
            appVersion = "1.0.0",
            exportedAtEpochMs = 1_750_000_000_000L,
            data = BackupDataV1(
                userProfile = BackupUserProfile("MALE", 30, 180.0, 80.0, "MODERATE", "MAINTAIN", 10L, "Márk", true),
                dailyGoals = listOf(BackupDailyGoals("2026-01-01", 2200, 160, 220, 70, 2500, false, 20L)),
                loggedMeals = listOf(
                    BackupLoggedMeal(
                        uuid = "m1",
                        localDate = "2026-01-02",
                        mealSlot = "LUNCH",
                        name = "Csirkemell paprikás",
                        source = "AI",
                        totalGrams = 350.0,
                        totalCaloriesKcal = 520.0,
                        totalProteinG = 45.0,
                        totalCarbsG = 32.0,
                        totalFatG = 22.0,
                        aiConfidence = "HIGH",
                        healthConnectRecordId = "hc-1",
                        externalSourceApp = "com.example.fit",
                        isReadOnly = true,
                        loggedAtEpochMs = 100L,
                        updatedAtEpochMs = 200L,
                        items = listOf(
                            BackupMealItem("i1", "Csirke", 200.0, 300.0, 40.0, 0.0, 12.0, false, false, 0),
                        ),
                    ),
                ),
                savedTemplates = listOf(
                    BackupSavedTemplate(
                        uuid = "t1",
                        name = "Reggeli zabkása",
                        defaultMealSlot = "BREAKFAST",
                        totalGrams = 250.0,
                        totalCaloriesKcal = 350.0,
                        totalProteinG = 15.0,
                        totalCarbsG = 50.0,
                        totalFatG = 8.0,
                        createdAtEpochMs = 50L,
                        updatedAtEpochMs = 60L,
                        items = listOf(BackupTemplateItem("ti1", "Zabpehely", 60.0, 220.0, 8.0, 38.0, 4.0)),
                        portions = listOf(BackupTemplatePortion("tp1", "1 tál", 250.0)),
                    ),
                ),
                cachedBarcodes = listOf(
                    BackupCachedBarcode(
                        barcode = "5991234567890",
                        productName = "Görög joghurt",
                        caloriesPer100g = 97.0,
                        proteinPer100g = 9.0,
                        carbsPer100g = 4.0,
                        fatPer100g = 5.0,
                        source = "OPEN_FOOD_FACTS",
                        cachedAtEpochMs = 70L,
                        updatedAtEpochMs = 80L,
                        imageUrl = "https://example.com/img.jpg",
                        portions = listOf(BackupBarcodePortion("bp1", "1 pohár", 150.0)),
                    ),
                ),
                waterLogs = listOf(BackupWaterLog("w1", "2026-01-02", 250, "hc-w1", "watch", true, 300L, 301L)),
                drinkContainers = listOf(BackupDrinkContainer("c1", "Pohár", 250, 0, "GLASS", 400L)),
                portablePreferences = BackupPortablePreferences(languageTag = "hu", themeMode = "DARK"),
            ),
        )

        val json = serializer.encode(payload)
        assertFalse(json.contains("gemini_api_key"))
        assertFalse(json.contains("backup_encryption_key"))
        assertFalse(json.contains("photo_uri"))
        assertFalse(json.contains("local_image_path"))
        assertFalse(json.contains("health_connect_sync_enabled"))
        assertFalse(json.contains("wear_sync_enabled"))
        assertFalse(json.contains("backup_auto_folder_uri"))

        val decoded = serializer.decode(json)
        assertIs<BackupDecodeResult.Success>(decoded)
        assertEquals(payload, decoded.payload)
    }

    @Test
    fun ignoresUnknownFutureKeys() {
        val raw = """
            {"schemaVersion":1,"appVersion":"1.0","exportedAtEpochMs":10,"futureField":"xyz","data":{}}
        """.trimIndent()
        val decoded = serializer.decode(raw)
        assertIs<BackupDecodeResult.Success>(decoded)
        assertEquals(1, decoded.payload.schemaVersion)
    }

    @Test
    fun rejectsFutureSchemaVersionAndInvalidJson() {
        val future = """{"schemaVersion":99,"data":{}}"""
        val resFuture = serializer.decode(future)
        assertIs<BackupDecodeResult.Failure>(resFuture)
        assertEquals(BackupImportError.UnsupportedSchemaVersion(99), resFuture.error)

        val invalid = "not json at all"
        val resInvalid = serializer.decode(invalid)
        assertIs<BackupDecodeResult.Failure>(resInvalid)
        assertEquals(BackupImportError.InvalidFormat, resInvalid.error)
    }
}
