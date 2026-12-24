package com.mgdevlab.opennutrilens

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.mgdevlab.opennutrilens.core.data.preferences.LocalAppPreferencesRepository
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.barcode.data.LocalBarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeSource
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.barcode.domain.ProductUnit
import com.mgdevlab.opennutrilens.features.hydration.data.LocalWaterRepository
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.meals.data.LocalMealRepository
import com.mgdevlab.opennutrilens.features.meals.data.LocalTemplateRepository
import com.mgdevlab.opennutrilens.features.meals.domain.AiConfidence
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealItem
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateItem
import com.mgdevlab.opennutrilens.features.meals.domain.TemplatePortion
import com.mgdevlab.opennutrilens.features.profile.data.LocalProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatabaseSchemaAndRepositoriesHostTest {

    private fun createInMemoryDatabase(): Pair<JdbcSqliteDriver, OpenNutriLensDatabase> {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        OpenNutriLensDatabase.Schema.create(driver)
        return driver to OpenNutriLensDatabase(driver)
    }

    @Test
    fun migrationFromV1ToV2MigratesAppMetadataAndCreatesAllTables() = runTest {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        driver.execute(
            identifier = null,
            sql = """
                CREATE TABLE app_metadata (
                    meta_key TEXT NOT NULL PRIMARY KEY,
                    meta_value TEXT NOT NULL
                );
            """.trimIndent(),
            parameters = 0,
        )
        driver.execute(
            identifier = null,
            sql = "INSERT INTO app_metadata (meta_key, meta_value) VALUES ('language_tag', 'hu');",
            parameters = 0,
        )
        driver.execute(
            identifier = null,
            sql = "INSERT INTO app_metadata (meta_key, meta_value) VALUES ('onboarding_completed', 'true');",
            parameters = 0,
        )
        driver.execute(
            identifier = null,
            sql = "INSERT INTO app_metadata (meta_key, meta_value) VALUES ('schema_owner', 'mgdevlab');",
            parameters = 0,
        )

        OpenNutriLensDatabase.Schema.migrate(driver, 1, 2)
        OpenNutriLensDatabase.Schema.migrate(driver, 2, 3)
        OpenNutriLensDatabase.Schema.migrate(driver, 3, 4)
        OpenNutriLensDatabase.Schema.migrate(driver, 4, 5)
        OpenNutriLensDatabase.Schema.migrate(driver, 5, 6)
        OpenNutriLensDatabase.Schema.migrate(driver, 6, 7)
        OpenNutriLensDatabase.Schema.migrate(driver, 7, 8)
        OpenNutriLensDatabase.Schema.migrate(driver, 8, 9)
        OpenNutriLensDatabase.Schema.migrate(driver, 9, 10)
        OpenNutriLensDatabase.Schema.migrate(driver, 10, 11)
        OpenNutriLensDatabase.Schema.migrate(driver, 11, 12)
        OpenNutriLensDatabase.Schema.migrate(driver, 12, 13)
        val database = OpenNutriLensDatabase(driver)
        val prefsRepo = LocalAppPreferencesRepository(database)

        val migratedPrefs = prefsRepo.observePreferences().first()
        assertEquals("hu", migratedPrefs.languageTag)
        assertTrue(migratedPrefs.isOnboardingCompleted)
        assertEquals(ThemeMode.SYSTEM, migratedPrefs.themeMode)
        assertEquals(AiModelTier.FAST, migratedPrefs.aiModelTier)
        assertFalse(migratedPrefs.healthConnectSyncEnabled)
        assertEquals("preset_glass", migratedPrefs.lastSelectedContainerId)
        assertFalse(migratedPrefs.wearSyncEnabled)
        assertFalse(migratedPrefs.wearHasConnected)
        assertTrue(migratedPrefs.hcNutritionReadEnabled)
        assertTrue(migratedPrefs.hcNutritionWriteEnabled)
        assertTrue(migratedPrefs.hcHydrationReadEnabled)
        assertTrue(migratedPrefs.hcHydrationWriteEnabled)
        assertTrue(migratedPrefs.hcWeightReadEnabled)
        assertTrue(migratedPrefs.hcWeightWriteEnabled)
        assertFalse(migratedPrefs.hcAutoRecalcGoalsOnWeight)
        assertNull(migratedPrefs.hcLastSyncedEpochMs)
        assertEquals(4L, database.drinkContainersQueries.countAll().executeAsOne())

        assertNull(database.appMetadataQueries.selectValueByKey("language_tag").executeAsOneOrNull())
        assertNull(database.appMetadataQueries.selectValueByKey("onboarding_completed").executeAsOneOrNull())
        assertEquals("mgdevlab", database.appMetadataQueries.selectValueByKey("schema_owner").executeAsOneOrNull())

        driver.close()
    }

    @Test
    fun migrationFromV2ToV3AddsFirstNameColumnToUserProfile() = runTest {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        driver.execute(
            identifier = null,
            sql = """
                CREATE TABLE app_metadata (
                    meta_key TEXT NOT NULL PRIMARY KEY,
                    meta_value TEXT NOT NULL
                );
            """.trimIndent(),
            parameters = 0,
        )
        OpenNutriLensDatabase.Schema.migrate(driver, 1, 2)

        driver.execute(
            identifier = null,
            sql = """
                INSERT INTO user_profile (
                    id, sex, age_years, height_cm, weight_kg, activity_level, goal_type, updated_at_epoch_ms
                ) VALUES (1, 'FEMALE', 28, 168.0, 62.0, 'LIGHTLY_ACTIVE', 'LOSE_WEIGHT', 12345);
            """.trimIndent(),
            parameters = 0,
        )

        OpenNutriLensDatabase.Schema.migrate(driver, 2, 3)
        OpenNutriLensDatabase.Schema.migrate(driver, 3, 4)
        OpenNutriLensDatabase.Schema.migrate(driver, 4, 5)
        OpenNutriLensDatabase.Schema.migrate(driver, 5, 6)
        OpenNutriLensDatabase.Schema.migrate(driver, 6, 7)
        OpenNutriLensDatabase.Schema.migrate(driver, 7, 8)
        OpenNutriLensDatabase.Schema.migrate(driver, 8, 9)
        OpenNutriLensDatabase.Schema.migrate(driver, 9, 10)
        OpenNutriLensDatabase.Schema.migrate(driver, 10, 11)
        OpenNutriLensDatabase.Schema.migrate(driver, 11, 12)
        OpenNutriLensDatabase.Schema.migrate(driver, 12, 13)
        val database = OpenNutriLensDatabase(driver)
        val repo = LocalProfileRepository(database)

        val migratedProfile = repo.observeProfile().first()
        assertNotNull(migratedProfile)
        assertNull(migratedProfile.firstName)
        assertEquals(BiologicalSex.FEMALE, migratedProfile.sex)
        assertEquals(28, migratedProfile.ageYears)
        assertEquals(168.0, migratedProfile.heightCm, 0.001)
        assertEquals(62.0, migratedProfile.weightKg, 0.001)

        val updated = migratedProfile.copy(firstName = "  Anna  ", updatedAtEpochMs = 99_999L)
        assertTrue(repo.saveProfile(updated) is OperationResult.Success)
        assertEquals("Anna", repo.observeProfile().first()?.firstName)

        driver.close()
    }

    @Test
    fun migrationFromV3ToV4PreservesExistingTemplatesAndAddsTemplatePortions() = runTest {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        driver.execute(
            identifier = null,
            sql = """
                CREATE TABLE app_metadata (
                    meta_key TEXT NOT NULL PRIMARY KEY,
                    meta_value TEXT NOT NULL
                );
            """.trimIndent(),
            parameters = 0,
        )
        OpenNutriLensDatabase.Schema.migrate(driver, 1, 2)
        OpenNutriLensDatabase.Schema.migrate(driver, 2, 3)

        driver.execute(
            identifier = null,
            sql = """
                INSERT INTO saved_templates (
                    uuid, name, default_meal_slot, total_grams, total_calories_kcal,
                    total_protein_g, total_carbs_g, total_fat_g,
                    created_at_epoch_ms, updated_at_epoch_ms, last_used_at_epoch_ms
                ) VALUES ('tpl-pre-v4', 'Legacy Oats', 'BREAKFAST', 200.0, 350.0, 12.0, 58.0, 7.0, 1000, 1000, NULL);
            """.trimIndent(),
            parameters = 0,
        )

        OpenNutriLensDatabase.Schema.migrate(driver, 3, 4)
        OpenNutriLensDatabase.Schema.migrate(driver, 4, 5)
        OpenNutriLensDatabase.Schema.migrate(driver, 5, 6)
        OpenNutriLensDatabase.Schema.migrate(driver, 6, 7)
        OpenNutriLensDatabase.Schema.migrate(driver, 7, 8)
        OpenNutriLensDatabase.Schema.migrate(driver, 8, 9)
        OpenNutriLensDatabase.Schema.migrate(driver, 9, 10)
        OpenNutriLensDatabase.Schema.migrate(driver, 10, 11)
        OpenNutriLensDatabase.Schema.migrate(driver, 11, 12)
        OpenNutriLensDatabase.Schema.migrate(driver, 12, 13)
        val database = OpenNutriLensDatabase(driver)
        val repo = LocalTemplateRepository(database)

        val migrated = (repo.getTemplateByUuid("tpl-pre-v4") as OperationResult.Success).data
        assertNotNull(migrated)
        assertFalse(migrated.isLiquid)
        assertTrue(migrated.portions.isEmpty())

        val liquidTemplate = SavedTemplate(
            uuid = "tpl-liquid",
            name = "Oat Milk Latte",
            defaultMealSlot = MealSlot.BREAKFAST,
            totalGrams = 250.0,
            totalCaloriesKcal = 120.0,
            totalProteinG = 3.0,
            totalCarbsG = 18.0,
            totalFatG = 4.0,
            createdAtEpochMs = 2_000L,
            updatedAtEpochMs = 2_000L,
            isLiquid = true,
            portions = listOf(
                TemplatePortion(uuid = "p-1", label = "Small cup", grams = 200.0, sortOrder = 0),
                TemplatePortion(uuid = "p-2", label = "Large mug", grams = 350.0, sortOrder = 1),
            ),
        )
        assertTrue(repo.upsertTemplate(liquidTemplate) is OperationResult.Success)

        val loaded = (repo.getTemplateByUuid("tpl-liquid") as OperationResult.Success).data
        assertNotNull(loaded)
        assertTrue(loaded.isLiquid)
        assertEquals(listOf("Small cup", "Large mug"), loaded.portions.map { it.label })
        assertEquals(listOf(200.0, 350.0), loaded.portions.map { it.grams })

        repo.deleteTemplate("tpl-liquid")
        assertTrue(database.templatePortionsQueries.selectByTemplateUuid("tpl-liquid").executeAsList().isEmpty())

        driver.close()
    }

    @Test
    fun appPreferencesUpdatesPersistAndEmitReactively() = runTest {
        val (driver, database) = createInMemoryDatabase()
        val repo = LocalAppPreferencesRepository(database)

        repo.setLanguageTag("sk")
        repo.setThemeMode(ThemeMode.DARK)
        repo.setAiModelTier(AiModelTier.COMPLEX)
        repo.setOnboardingCompleted(true)
        repo.setHealthConnectSyncEnabled(true)
        repo.setModelOverrides("  gemini-2.5-flash-lite  ", "   ")

        val latest = repo.observePreferences().first()
        assertEquals("sk", latest.languageTag)
        assertEquals(ThemeMode.DARK, latest.themeMode)
        assertEquals(AiModelTier.COMPLEX, latest.aiModelTier)
        assertTrue(latest.isOnboardingCompleted)
        assertTrue(latest.healthConnectSyncEnabled)
        assertEquals("gemini-2.5-flash-lite", latest.fastModelIdOverride)
        assertNull(latest.complexModelIdOverride)

        repo.setModelOverrides(null, null)
        val reset = repo.observePreferences().first()
        assertNull(reset.fastModelIdOverride)
        assertNull(reset.complexModelIdOverride)

        driver.close()
    }

    @Test
    fun profileAndDateEffectiveDailyGoalsResolveCorrectly() = runTest {
        val (driver, database) = createInMemoryDatabase()
        val repo = LocalProfileRepository(database)

        val profile = UserProfile(
            sex = BiologicalSex.MALE,
            ageYears = 30,
            heightCm = 180.0,
            weightKg = 80.0,
            activityLevel = ActivityLevel.MODERATELY_ACTIVE,
            goalType = NutritionGoalType.MAINTAIN,
            updatedAtEpochMs = 1_000L,
            firstName = "Gábor",
        )
        assertTrue(repo.saveProfile(profile) is OperationResult.Success)
        assertEquals(profile, repo.observeProfile().first())

        val may1Goal = DailyGoals(LocalDate(2026, 5, 1), 2400, 180, 240, 80, 2500, false, 1_000L)
        val may10Goal = DailyGoals(LocalDate(2026, 5, 10), 2100, 175, 200, 65, 2800, true, 2_000L)
        repo.saveDailyGoals(may1Goal)
        repo.saveDailyGoals(may10Goal)

        // Before earliest -> falls back to earliest (May 1)
        val aprilGoal = (repo.getDailyGoal(LocalDate(2026, 4, 20)) as OperationResult.Success).data
        assertEquals(may1Goal, aprilGoal)

        // Between May 1 and May 10 -> resolves May 1
        val may5Goal = repo.observeDailyGoal(LocalDate(2026, 5, 5)).first()
        assertEquals(may1Goal, may5Goal)

        // On or after May 10 -> resolves May 10
        val may15Goal = (repo.getDailyGoal(LocalDate(2026, 5, 15)) as OperationResult.Success).data
        assertEquals(may10Goal, may15Goal)

        driver.close()
    }

    @Test
    fun mealRepositorySupportsCascadeDeleteRecentFilterLwwAndPhotoCleanup() = runTest {
        val (driver, database) = createInMemoryDatabase()
        val deletedPhotos = mutableListOf<String>()
        val photoStorage = object : MealPhotoStorage {
            override suspend fun deleteIfExists(relativePath: String) {
                deletedPhotos.add(relativePath)
            }
            override suspend fun readBytes(relativePath: String): ByteArray? = null
            override fun resolveDisplayModel(relativePath: String): Any? = null
        }
        val repo = LocalMealRepository(database, photoStorage)
        val date = LocalDate(2026, 5, 10)

        val meal = LoggedMeal(
            uuid = "meal-1",
            localDate = date,
            mealSlot = MealSlot.BREAKFAST,
            name = "Oatmeal",
            source = MealSource.AI_PHOTO,
            totalGrams = 0.0,
            totalCaloriesKcal = 0.0,
            totalProteinG = 0.0,
            totalCarbsG = 0.0,
            totalFatG = 0.0,
            aiConfidence = AiConfidence.HIGH,
            photoUri = "meal_photos/meal-1.jpg",
            loggedAtEpochMs = 5_000L,
            updatedAtEpochMs = 5_000L,
            items = listOf(
                MealItem("i1", "Oats", 60.0, 230.0, 8.0, 40.0, 4.0, sortOrder = 0),
                MealItem("i2", "Butter", 5.0, 36.0, 0.0, 0.0, 4.0, isHiddenFat = true, sortOrder = 1),
            ),
        )
        assertTrue(repo.upsertMeal(meal) is OperationResult.Success)

        val loaded = repo.observeMealsForDate(date).first().single()
        assertEquals(65.0, loaded.totalGrams, 0.001)
        assertEquals(266.0, loaded.totalCaloriesKcal, 0.001)
        assertEquals(2, loaded.items.size)

        // Updating parent must NOT trigger cascade deletion of items (insertOrIgnore + UPDATE)
        val updatedMeal = loaded.copy(name = "Protein Oatmeal", updatedAtEpochMs = 6_000L)
        assertTrue(repo.upsertMeal(updatedMeal) is OperationResult.Success)
        val reloaded = (repo.getMealByUuid("meal-1") as OperationResult.Success).data
        assertNotNull(reloaded)
        assertEquals("Protein Oatmeal", reloaded.name)
        assertEquals(2, reloaded.items.size)

        // LWW: older/equal timestamp is ignored, newer is applied
        val staleUpdate = reloaded.copy(name = "Stale Name", updatedAtEpochMs = 6_000L)
        assertFalse((repo.upsertIfNewer(staleUpdate) as OperationResult.Success).data)
        val newerUpdate = reloaded.copy(name = "Fresh Name", updatedAtEpochMs = 7_000L)
        assertTrue((repo.upsertIfNewer(newerUpdate) as OperationResult.Success).data)
        assertEquals("Fresh Name", (repo.getMealByUuid("meal-1") as OperationResult.Success).data?.name)

        // Read-only HC meal is excluded from recent editable meals (limit 30)
        val hcMeal = LoggedMeal(
            uuid = "hc-1",
            localDate = date,
            mealSlot = MealSlot.LUNCH,
            name = "External App Lunch",
            source = MealSource.HEALTH_CONNECT,
            totalGrams = 0.0,
            totalCaloriesKcal = 600.0,
            totalProteinG = 40.0,
            totalCarbsG = 50.0,
            totalFatG = 20.0,
            healthConnectRecordId = "hc-record-1",
            externalSourceApp = "com.example.tracker",
            isReadOnly = true,
            loggedAtEpochMs = 9_000L,
            updatedAtEpochMs = 9_000L,
        )
        repo.upsertMeal(hcMeal)
        val recent = repo.observeRecentMeals(30).first()
        assertEquals(listOf("meal-1"), recent.map { it.uuid })

        // Delete meal -> cascades meal_items and cleans up photo file
        repo.deleteMeal("meal-1")
        assertEquals(listOf("meal_photos/meal-1.jpg"), deletedPhotos)
        assertTrue(database.mealItemsQueries.selectByMealUuid("meal-1").executeAsList().isEmpty())

        driver.close()
    }

    @Test
    fun templateRepositoryAndForeignKeyCascadeWorkCorrectly() = runTest {
        val (driver, database) = createInMemoryDatabase()
        val repo = LocalTemplateRepository(database)

        val t1 = SavedTemplate(
            uuid = "tpl-1",
            name = "Eggs & Toast",
            defaultMealSlot = MealSlot.BREAKFAST,
            totalGrams = 0.0,
            totalCaloriesKcal = 0.0,
            totalProteinG = 0.0,
            totalCarbsG = 0.0,
            totalFatG = 0.0,
            createdAtEpochMs = 1_000L,
            updatedAtEpochMs = 1_000L,
            items = listOf(TemplateItem("ti-1", "Eggs", 120.0, 180.0, 15.0, 1.0, 12.0)),
        )
        val t2 = SavedTemplate(
            uuid = "tpl-2",
            name = "Chicken Rice",
            defaultMealSlot = MealSlot.LUNCH,
            totalGrams = 0.0,
            totalCaloriesKcal = 0.0,
            totalProteinG = 0.0,
            totalCarbsG = 0.0,
            totalFatG = 0.0,
            createdAtEpochMs = 2_000L,
            updatedAtEpochMs = 2_000L,
            items = listOf(TemplateItem("ti-2", "Chicken", 200.0, 330.0, 62.0, 0.0, 7.2)),
        )
        repo.upsertTemplate(t1)
        repo.upsertTemplate(t2)
        repo.markTemplateUsed("tpl-1", 5_000L)

        val ordered = repo.observeTemplates().first()
        assertEquals(listOf("tpl-1", "tpl-2"), ordered.map { it.uuid })

        repo.deleteTemplate("tpl-1")
        assertTrue(database.templateItemsQueries.selectByTemplateUuid("tpl-1").executeAsList().isEmpty())

        driver.close()
    }

    @Test
    fun barcodeCachePreservesUserOverrideUnlessForced() = runTest {
        val (driver, database) = createInMemoryDatabase()
        val repo = LocalBarcodeCacheRepository(database)

        val userEntry = CachedProduct(
            barcode = "5990000000012",
            productName = "Custom Cottage Cheese",
            brand = "Local Dairy",
            caloriesPer100g = 98.0,
            proteinPer100g = 13.0,
            carbsPer100g = 3.5,
            fatPer100g = 3.5,
            servingWeightG = 150.0,
            packageWeightG = 250.0,
            source = BarcodeSource.AI_LABEL,
            isUserOverride = true,
            cachedAtEpochMs = 1_000L,
            updatedAtEpochMs = 1_000L,
        )
        assertTrue((repo.save(userEntry) as OperationResult.Success).data)

        val offEntry = userEntry.copy(
            productName = "OFF Generic Name",
            caloriesPer100g = 110.0,
            source = BarcodeSource.OPEN_FOOD_FACTS,
            isUserOverride = false,
            updatedAtEpochMs = 2_000L,
        )
        assertFalse((repo.save(offEntry, forceOverwrite = false) as OperationResult.Success).data)
        assertEquals("Custom Cottage Cheese", (repo.getByBarcode(userEntry.barcode) as OperationResult.Success).data?.productName)

        assertTrue((repo.save(offEntry, forceOverwrite = true) as OperationResult.Success).data)
        assertEquals("OFF Generic Name", (repo.getByBarcode(userEntry.barcode) as OperationResult.Success).data?.productName)

        driver.close()
    }

    @Test
    fun migrationFromV7ToV8AddsImageAndUnitColumnsToCachedBarcodes() = runTest {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        driver.execute(
            identifier = null,
            sql = """
                CREATE TABLE app_metadata (
                    meta_key TEXT NOT NULL PRIMARY KEY,
                    meta_value TEXT NOT NULL
                );
            """.trimIndent(),
            parameters = 0,
        )
        for (v in 1..6) {
            OpenNutriLensDatabase.Schema.migrate(driver, v.toLong(), (v + 1).toLong())
        }
        driver.execute(
            identifier = null,
            sql = """
                INSERT INTO cached_barcodes (
                    barcode, product_name, brand, calories_per_100g, protein_per_100g,
                    carbs_per_100g, fat_per_100g, serving_weight_g, package_weight_g,
                    source, is_user_override, cached_at_epoch_ms, updated_at_epoch_ms
                ) VALUES (
                    '5991234567890', 'Legacy Kefir', 'Mizo', 55.0, 3.2, 4.5, 2.8,
                    200.0, 450.0, 'OPEN_FOOD_FACTS', 0, 1000, 1000
                );
            """.trimIndent(),
            parameters = 0,
        )
        OpenNutriLensDatabase.Schema.migrate(driver, 7, 8)
        OpenNutriLensDatabase.Schema.migrate(driver, 8, 9)
        OpenNutriLensDatabase.Schema.migrate(driver, 9, 10)
        OpenNutriLensDatabase.Schema.migrate(driver, 10, 11)
        OpenNutriLensDatabase.Schema.migrate(driver, 11, 12)
        OpenNutriLensDatabase.Schema.migrate(driver, 12, 13)
        val database = OpenNutriLensDatabase(driver)
        val deletedPaths = mutableListOf<String>()
        val photoStorage = object : MealPhotoStorage {
            override suspend fun deleteIfExists(relativePath: String) {
                deletedPaths.add(relativePath)
            }
            override suspend fun readBytes(relativePath: String): ByteArray? = null
            override fun resolveDisplayModel(relativePath: String): Any? = null
        }
        val repo = LocalBarcodeCacheRepository(database, mealPhotoStorage = photoStorage)

        val migrated = (repo.getByBarcode("5991234567890") as OperationResult.Success).data
        assertNotNull(migrated)
        assertNull(migrated.imageUrl)
        assertNull(migrated.localImagePath)
        assertEquals(ProductUnit.G, migrated.unit)

        val updated = migrated.copy(
            imageUrl = "https://images.openfoodfacts.org/kefir.jpg",
            localImagePath = "meal_photos/kefir_1.jpg",
            unit = ProductUnit.ML,
            isUserOverride = true,
            updatedAtEpochMs = 2000L,
            customPortions = listOf(
                com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCustomPortion(
                    id = "cp1",
                    label = "Half bottle",
                    grams = 225.0,
                ),
            ),
        )
        assertTrue((repo.save(updated, forceOverwrite = true) as OperationResult.Success).data)
        val reloaded = (repo.getByBarcode("5991234567890") as OperationResult.Success).data
        assertEquals(ProductUnit.ML, reloaded?.unit)
        assertEquals("https://images.openfoodfacts.org/kefir.jpg", reloaded?.imageUrl)
        assertEquals("meal_photos/kefir_1.jpg", reloaded?.localImagePath)
        assertEquals(1, reloaded?.customPortions?.size)
        assertEquals("Half bottle", reloaded?.customPortions?.first()?.label)

        val replaced = updated.copy(localImagePath = "meal_photos/kefir_2.jpg", updatedAtEpochMs = 3000L)
        assertTrue((repo.save(replaced, forceOverwrite = true) as OperationResult.Success).data)
        assertEquals(listOf("meal_photos/kefir_1.jpg"), deletedPaths)

        repo.deleteByBarcode("5991234567890")
        assertEquals(listOf("meal_photos/kefir_1.jpg", "meal_photos/kefir_2.jpg"), deletedPaths)

        driver.close()
    }

    @Test
    fun waterRepositorySupportsReactiveObserveAndLwwUpsert() = runTest {
        val (driver, database) = createInMemoryDatabase()
        val repo = LocalWaterRepository(database)
        val date = LocalDate(2026, 5, 10)

        val log = WaterLog(
            uuid = "water-1",
            localDate = date,
            amountMl = 350,
            healthConnectRecordId = "hc-water-1",
            loggedAtEpochMs = 1_000L,
            updatedAtEpochMs = 1_000L,
        )
        assertTrue(repo.upsertWaterLog(log) is OperationResult.Success)
        assertEquals(350, repo.observeWaterLogsForDate(date).first().single().amountMl)

        assertFalse((repo.upsertIfNewer(log.copy(amountMl = 250, updatedAtEpochMs = 1_000L)) as OperationResult.Success).data)
        assertTrue((repo.upsertIfNewer(log.copy(amountMl = 500, updatedAtEpochMs = 2_000L)) as OperationResult.Success).data)
        assertEquals(500, (repo.getWaterLogByHealthConnectRecordId("hc-water-1") as OperationResult.Success).data?.amountMl)

        repo.deleteWaterLog("water-1")
        assertTrue(repo.observeWaterLogsForDate(date).first().isEmpty())

        driver.close()
    }

    @Test
    fun migrationFromV9ToV10AddsIsAiSuggestedToBarcodePortions() = runTest {
        val driver = JdbcSqliteDriver(
            url = JdbcSqliteDriver.IN_MEMORY,
            properties = Properties().apply { put("foreign_keys", "true") },
        )
        driver.execute(
            identifier = null,
            sql = """
                CREATE TABLE app_metadata (
                    meta_key TEXT NOT NULL PRIMARY KEY,
                    meta_value TEXT NOT NULL
                );
            """.trimIndent(),
            parameters = 0,
        )
        for (v in 1..8) {
            OpenNutriLensDatabase.Schema.migrate(driver, v.toLong(), (v + 1).toLong())
        }
        driver.execute(
            identifier = null,
            sql = """
                INSERT INTO cached_barcodes (
                    barcode, product_name, brand, calories_per_100g, protein_per_100g,
                    carbs_per_100g, fat_per_100g, serving_weight_g, package_weight_g,
                    source, is_user_override, cached_at_epoch_ms, updated_at_epoch_ms,
                    image_url, local_image_path, unit
                ) VALUES (
                    '5999990001112', 'Migrated Bar', 'Brand', 400.0, 20.0, 40.0, 15.0,
                    50.0, 200.0, 'AI_LABEL', 1, 1000, 1000, NULL, NULL, 'G'
                );
            """.trimIndent(),
            parameters = 0,
        )
        driver.execute(
            identifier = null,
            sql = """
                INSERT INTO barcode_portions (uuid, barcode, label, grams, sort_order)
                VALUES ('legacy-p1', '5999990001112', 'Legacy serving', 50.0, 0);
            """.trimIndent(),
            parameters = 0,
        )

        OpenNutriLensDatabase.Schema.migrate(driver, 9, 10)
        OpenNutriLensDatabase.Schema.migrate(driver, 10, 11)
        OpenNutriLensDatabase.Schema.migrate(driver, 11, 12)
        OpenNutriLensDatabase.Schema.migrate(driver, 12, 13)
        val database = OpenNutriLensDatabase(driver)
        val repo = LocalBarcodeCacheRepository(database)

        val migrated = (repo.getByBarcode("5999990001112") as OperationResult.Success).data
        assertNotNull(migrated)
        assertEquals(1, migrated.customPortions.size)
        assertEquals("Legacy serving", migrated.customPortions.first().label)
        assertFalse(migrated.customPortions.first().isAiSuggested)

        val updated = migrated.copy(
            customPortions = listOf(
                com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCustomPortion(
                    id = "user-p1",
                    label = "User piece",
                    grams = 40.0,
                    isAiSuggested = false,
                ),
                com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCustomPortion(
                    id = "ai-p1",
                    label = "AI bar",
                    grams = 50.0,
                    isAiSuggested = true,
                ),
            ),
            updatedAtEpochMs = 2000L,
        )
        assertTrue((repo.save(updated, forceOverwrite = true) as OperationResult.Success).data)

        val byBarcode = (repo.getByBarcode("5999990001112") as OperationResult.Success).data!!
        assertEquals(listOf(false, true), byBarcode.customPortions.map { it.isAiSuggested })

        val fromAll = (repo.getAll() as OperationResult.Success).data.single { it.barcode == "5999990001112" }
        assertEquals(listOf(false, true), fromAll.customPortions.map { it.isAiSuggested })

        driver.close()
    }
}
