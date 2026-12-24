package com.mgdevlab.opennutrilens

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.backup.data.LocalBackupRepository
import com.mgdevlab.opennutrilens.features.backup.domain.BackupCachedBarcode
import com.mgdevlab.opennutrilens.features.backup.domain.BackupDailyGoals
import com.mgdevlab.opennutrilens.features.backup.domain.BackupDataV1
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportMode
import com.mgdevlab.opennutrilens.features.backup.domain.BackupLoggedMeal
import com.mgdevlab.opennutrilens.features.backup.domain.BackupMealItem
import com.mgdevlab.opennutrilens.features.backup.domain.BackupPayloadV1
import com.mgdevlab.opennutrilens.features.backup.domain.BackupPortablePreferences
import com.mgdevlab.opennutrilens.features.backup.domain.BackupWaterLog
import kotlinx.coroutines.test.runTest
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackupRepositoryHostTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OpenNutriLensDatabase
    private val deletedPhotos = mutableListOf<String>()

    private val fakePhotoStorage = object : MealPhotoStorage {
        override suspend fun deleteIfExists(relativePath: String) {
            deletedPhotos.add(relativePath)
        }
        override suspend fun readBytes(relativePath: String): ByteArray? = null
        override fun resolveDisplayModel(relativePath: String): Any? = null
    }

    private lateinit var repository: LocalBackupRepository

    @BeforeTest
    fun setup() {
        deletedPhotos.clear()
        driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        OpenNutriLensDatabase.Schema.create(driver)
        database = OpenNutriLensDatabase(driver)
        repository = LocalBackupRepository(database, fakePhotoStorage)
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun snapshotIncludesExternalHcRecordsAndStripsLocalMediaPaths() = runTest {
        database.loggedMealsQueries.insertOrIgnore(
            uuid = "meal-1",
            local_date = "2026-01-01",
            meal_slot = "LUNCH",
            name = "External HC Meal",
            source = "AI",
            total_grams = 200.0,
            total_calories_kcal = 400.0,
            total_protein_g = 30.0,
            total_carbs_g = 40.0,
            total_fat_g = 12.0,
            ai_confidence = null,
            photo_uri = "meal_photos/secret.jpg",
            health_connect_record_id = "hc-123",
            external_source_app = "com.example.fit",
            is_read_only = 1L,
            logged_at_epoch_ms = 100L,
            updated_at_epoch_ms = 200L,
        )
        database.cachedBarcodesQueries.upsertBarcode(
            barcode = "5991",
            product_name = "Milk",
            brand = null,
            calories_per_100g = 45.0,
            protein_per_100g = 3.2,
            carbs_per_100g = 4.8,
            fat_per_100g = 1.5,
            serving_weight_g = 200.0,
            package_weight_g = 1000.0,
            source = "OFF",
            is_user_override = 0L,
            cached_at_epoch_ms = 10L,
            updated_at_epoch_ms = 20L,
            image_url = "https://img",
            local_image_path = "barcode_imgs/5991.jpg",
            unit = "ML",
        )

        val snap = repository.readSnapshot("1.0.0", 500L)
        assertEquals(1, snap.data.loggedMeals.size)
        assertTrue(snap.data.loggedMeals.first().isReadOnly)
        assertEquals("hc-123", snap.data.loggedMeals.first().healthConnectRecordId)
        assertEquals(1, snap.data.cachedBarcodes.size)
        assertEquals("https://img", snap.data.cachedBarcodes.first().imageUrl)
    }

    @Test
    fun mergeLwwPreservesLocalMediaAndDedupsHealthConnectRecords() = runTest {
        // Seed local meal with photo and HC record id
        database.loggedMealsQueries.insertOrIgnore(
            uuid = "local-m1",
            local_date = "2026-01-02",
            meal_slot = "DINNER",
            name = "Old Name",
            source = "MANUAL",
            total_grams = 100.0,
            total_calories_kcal = 200.0,
            total_protein_g = 10.0,
            total_carbs_g = 20.0,
            total_fat_g = 8.0,
            ai_confidence = null,
            photo_uri = "meal_photos/keep-me.jpg",
            health_connect_record_id = "hc-dedup-1",
            external_source_app = "com.fit",
            is_read_only = 1L,
            logged_at_epoch_ms = 100L,
            updated_at_epoch_ms = 100L,
        )

        // Incoming meal has DIFFERENT uuid, SAME hc record id, NEWER updatedAtEpochMs
        val payload = BackupPayloadV1(
            data = BackupDataV1(
                loggedMeals = listOf(
                    BackupLoggedMeal(
                        uuid = "other-uuid",
                        localDate = "2026-01-02",
                        mealSlot = "DINNER",
                        name = "Updated Name",
                        source = "MANUAL",
                        totalGrams = 150.0,
                        totalCaloriesKcal = 300.0,
                        totalProteinG = 15.0,
                        totalCarbsG = 30.0,
                        totalFatG = 12.0,
                        healthConnectRecordId = "hc-dedup-1",
                        externalSourceApp = "com.fit",
                        isReadOnly = true,
                        loggedAtEpochMs = 100L,
                        updatedAtEpochMs = 500L,
                        items = listOf(BackupMealItem("i1", "Part", 150.0, 300.0, 15.0, 30.0, 12.0)),
                    ),
                ),
            ),
        )

        val result = repository.importBackup(payload, BackupImportMode.MERGE, restorePreferences = false)
        assertEquals(0, result.mealsAdded)
        assertEquals(1, result.mealsUpdated)
        val rows = database.loggedMealsQueries.selectAll().executeAsList()
        assertEquals(1, rows.size)
        assertEquals("Updated Name", rows.first().name)
        assertEquals("meal_photos/keep-me.jpg", rows.first().photo_uri)
    }

    @Test
    fun fullOverwriteDeletesOrphanPhotosAndNeverTouchesDevicePreferences() = runTest {
        database.appPreferencesQueries.insertDefaultIfMissing()
        database.appPreferencesQueries.updateHealthConnectSyncEnabled(1L)
        database.appPreferencesQueries.updateWearSyncEnabled(1L)
        database.appPreferencesQueries.updateBackupAutoFrequency("DAILY")
        database.appPreferencesQueries.updateBackupAutoFolder("content://my-folder", "Backups")

        database.loggedMealsQueries.insertOrIgnore(
            uuid = "old-meal",
            local_date = "2026-01-01",
            meal_slot = "BREAKFAST",
            name = "Old",
            source = "MANUAL",
            total_grams = 100.0,
            total_calories_kcal = 200.0,
            total_protein_g = 10.0,
            total_carbs_g = 20.0,
            total_fat_g = 5.0,
            ai_confidence = null,
            photo_uri = "meal_photos/orphan.jpg",
            health_connect_record_id = null,
            external_source_app = null,
            is_read_only = 0L,
            logged_at_epoch_ms = 10L,
            updated_at_epoch_ms = 10L,
        )

        val payload = BackupPayloadV1(
            data = BackupDataV1(
                dailyGoals = listOf(BackupDailyGoals("2026-01-01", 2000, 150, 200, 65, 2500, false, 100L)),
                waterLogs = listOf(BackupWaterLog("w-new", "2026-01-01", 300, null, null, false, 100L, 100L)),
                cachedBarcodes = listOf(
                    BackupCachedBarcode(
                        barcode = "1234",
                        productName = "New",
                        caloriesPer100g = 100.0,
                        proteinPer100g = 5.0,
                        carbsPer100g = 10.0,
                        fatPer100g = 4.0,
                        source = "OFF",
                        cachedAtEpochMs = 1L,
                        updatedAtEpochMs = 1L,
                    ),
                ),
                portablePreferences = BackupPortablePreferences(
                    languageTag = "sk",
                    themeMode = "DARK",
                    onboardingCompleted = true,
                ),
            ),
        )

        repository.importBackup(payload, BackupImportMode.FULL_OVERWRITE, restorePreferences = true)
        assertEquals(listOf("meal_photos/orphan.jpg"), deletedPhotos)
        assertEquals(0, database.loggedMealsQueries.countAll().executeAsOne())
        assertEquals(1, database.waterLogsQueries.countAll().executeAsOne())
        // Default drink containers re-seeded when incoming backup has none
        assertEquals(4, database.drinkContainersQueries.countAll().executeAsOne())

        val prefs = database.appPreferencesQueries.selectPreferences().executeAsOne()
        // Portable updated:
        assertEquals("sk", prefs.language_tag)
        assertEquals("DARK", prefs.theme_mode)
        assertEquals(1L, prefs.onboarding_completed)
        // Device-specific untouched:
        assertEquals(1L, prefs.health_connect_sync_enabled)
        assertEquals(1L, prefs.wear_sync_enabled)
        assertEquals("DAILY", prefs.backup_auto_frequency)
        assertEquals("content://my-folder", prefs.backup_auto_folder_uri)
        assertNull(prefs.backup_last_auto_error_code)
    }
}
