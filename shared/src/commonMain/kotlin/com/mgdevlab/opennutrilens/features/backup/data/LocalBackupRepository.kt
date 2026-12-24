package com.mgdevlab.opennutrilens.features.backup.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.backup.domain.BackupBarcodePortion
import com.mgdevlab.opennutrilens.features.backup.domain.BackupCachedBarcode
import com.mgdevlab.opennutrilens.features.backup.domain.BackupDailyGoals
import com.mgdevlab.opennutrilens.features.backup.domain.BackupDataV1
import com.mgdevlab.opennutrilens.features.backup.domain.BackupDrinkContainer
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportMode
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportResult
import com.mgdevlab.opennutrilens.features.backup.domain.BackupLoggedMeal
import com.mgdevlab.opennutrilens.features.backup.domain.BackupMealItem
import com.mgdevlab.opennutrilens.features.backup.domain.BackupPayloadV1
import com.mgdevlab.opennutrilens.features.backup.domain.BackupPortablePreferences
import com.mgdevlab.opennutrilens.features.backup.domain.BackupRepository
import com.mgdevlab.opennutrilens.features.backup.domain.BackupSavedTemplate
import com.mgdevlab.opennutrilens.features.backup.domain.BackupTemplateItem
import com.mgdevlab.opennutrilens.features.backup.domain.BackupTemplatePortion
import com.mgdevlab.opennutrilens.features.backup.domain.BackupUserProfile
import com.mgdevlab.opennutrilens.features.backup.domain.BackupWaterLog
import com.mgdevlab.opennutrilens.features.backup.domain.LocalDataCounts
import com.mgdevlab.opennutrilens.features.backup.domain.ReminderActivityStats
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * SQLDelight implementation of [BackupRepository].
 *
 * Guarantees atomic single-transaction Merge (last-write-wins) and Full Overwrite restores,
 * strict exclusion of device-specific preferences and secrets, Health Connect record deduplication,
 * and post-commit orphan photo cleanup without ever firing Health Connect write hooks.
 */
class LocalBackupRepository(
    private val database: OpenNutriLensDatabase,
    private val mealPhotoStorage: MealPhotoStorage,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : BackupRepository {

    override suspend fun readSnapshot(
        appVersion: String,
        exportedAtEpochMs: Long,
    ): BackupPayloadV1 = withContext(ioDispatcher) {
        database.transactionWithResult {
            val profile = database.userProfileQueries.selectProfile().executeAsOneOrNull()?.let { row ->
                BackupUserProfile(
                    sex = row.sex,
                    ageYears = row.age_years.toInt(),
                    heightCm = row.height_cm,
                    weightKg = row.weight_kg,
                    activityLevel = row.activity_level,
                    goalType = row.goal_type,
                    updatedAtEpochMs = row.updated_at_epoch_ms,
                    firstName = row.first_name,
                    isTakingCreatine = row.is_taking_creatine != 0L,
                )
            }

            val goals = database.dailyGoalsQueries.selectAllGoals().executeAsList().map { row ->
                BackupDailyGoals(
                    effectiveFromDate = row.effective_from_date,
                    caloriesKcal = row.calories_kcal.toInt(),
                    proteinG = row.protein_g.toInt(),
                    carbsG = row.carbs_g.toInt(),
                    fatG = row.fat_g.toInt(),
                    waterGoalMl = row.water_goal_ml?.toInt(),
                    isCustomOverride = row.is_custom_override != 0L,
                    updatedAtEpochMs = row.updated_at_epoch_ms,
                )
            }

            val itemsByMeal = database.mealItemsQueries.selectAll().executeAsList()
                .groupBy { it.meal_uuid }
            val meals = database.loggedMealsQueries.selectAll().executeAsList().map { row ->
                BackupLoggedMeal(
                    uuid = row.uuid,
                    localDate = row.local_date,
                    mealSlot = row.meal_slot,
                    name = row.name,
                    source = row.source,
                    totalGrams = row.total_grams,
                    totalCaloriesKcal = row.total_calories_kcal,
                    totalProteinG = row.total_protein_g,
                    totalCarbsG = row.total_carbs_g,
                    totalFatG = row.total_fat_g,
                    aiConfidence = row.ai_confidence,
                    healthConnectRecordId = row.health_connect_record_id,
                    externalSourceApp = row.external_source_app,
                    isReadOnly = row.is_read_only != 0L,
                    loggedAtEpochMs = row.logged_at_epoch_ms,
                    updatedAtEpochMs = row.updated_at_epoch_ms,
                    items = itemsByMeal[row.uuid].orEmpty().map { item ->
                        BackupMealItem(
                            uuid = item.uuid,
                            name = item.name,
                            grams = item.grams,
                            caloriesKcal = item.calories_kcal,
                            proteinG = item.protein_g,
                            carbsG = item.carbs_g,
                            fatG = item.fat_g,
                            isHiddenFat = item.is_hidden_fat != 0L,
                            isMacroOverridden = item.is_macro_overridden != 0L,
                            sortOrder = item.sort_order.toInt(),
                        )
                    },
                )
            }

            val templateItemsByUuid = database.templateItemsQueries.selectAll().executeAsList()
                .groupBy { it.template_uuid }
            val templatePortionsByUuid = database.templatePortionsQueries.selectAll().executeAsList()
                .groupBy { it.template_uuid }
            val templates = database.savedTemplatesQueries.selectAll().executeAsList().map { row ->
                BackupSavedTemplate(
                    uuid = row.uuid,
                    name = row.name,
                    defaultMealSlot = row.default_meal_slot,
                    totalGrams = row.total_grams,
                    totalCaloriesKcal = row.total_calories_kcal,
                    totalProteinG = row.total_protein_g,
                    totalCarbsG = row.total_carbs_g,
                    totalFatG = row.total_fat_g,
                    createdAtEpochMs = row.created_at_epoch_ms,
                    updatedAtEpochMs = row.updated_at_epoch_ms,
                    lastUsedAtEpochMs = row.last_used_at_epoch_ms,
                    isLiquid = row.is_liquid != 0L,
                    items = templateItemsByUuid[row.uuid].orEmpty().map { item ->
                        BackupTemplateItem(
                            uuid = item.uuid,
                            name = item.name,
                            grams = item.grams,
                            caloriesKcal = item.calories_kcal,
                            proteinG = item.protein_g,
                            carbsG = item.carbs_g,
                            fatG = item.fat_g,
                            isHiddenFat = item.is_hidden_fat != 0L,
                            isMacroOverridden = item.is_macro_overridden != 0L,
                            sortOrder = item.sort_order.toInt(),
                        )
                    },
                    portions = templatePortionsByUuid[row.uuid].orEmpty().map { portion ->
                        BackupTemplatePortion(
                            uuid = portion.uuid,
                            label = portion.label,
                            grams = portion.grams,
                            sortOrder = portion.sort_order.toInt(),
                        )
                    },
                )
            }

            val barcodePortionsByCode = database.barcodePortionsQueries.selectAll().executeAsList()
                .groupBy { it.barcode }
            val barcodes = database.cachedBarcodesQueries.selectAll().executeAsList().map { row ->
                BackupCachedBarcode(
                    barcode = row.barcode,
                    productName = row.product_name,
                    brand = row.brand,
                    caloriesPer100g = row.calories_per_100g,
                    proteinPer100g = row.protein_per_100g,
                    carbsPer100g = row.carbs_per_100g,
                    fatPer100g = row.fat_per_100g,
                    servingWeightG = row.serving_weight_g,
                    packageWeightG = row.package_weight_g,
                    source = row.source,
                    isUserOverride = row.is_user_override != 0L,
                    cachedAtEpochMs = row.cached_at_epoch_ms,
                    updatedAtEpochMs = row.updated_at_epoch_ms,
                    imageUrl = row.image_url,
                    unit = row.unit,
                    portions = barcodePortionsByCode[row.barcode].orEmpty().map { portion ->
                        BackupBarcodePortion(
                            uuid = portion.uuid,
                            label = portion.label,
                            grams = portion.grams,
                            sortOrder = portion.sort_order.toInt(),
                            isAiSuggested = portion.is_ai_suggested != 0L,
                        )
                    },
                )
            }

            val waterLogs = database.waterLogsQueries.selectAll().executeAsList().map { row ->
                BackupWaterLog(
                    uuid = row.uuid,
                    localDate = row.local_date,
                    amountMl = row.amount_ml.toInt(),
                    healthConnectRecordId = row.health_connect_record_id,
                    externalSourceApp = row.external_source_app,
                    isReadOnly = row.is_read_only != 0L,
                    loggedAtEpochMs = row.logged_at_epoch_ms,
                    updatedAtEpochMs = row.updated_at_epoch_ms,
                )
            }

            val drinkContainers = database.drinkContainersQueries.selectAll().executeAsList().map { row ->
                BackupDrinkContainer(
                    id = row.id,
                    name = row.name,
                    amountMl = row.amount_ml.toInt(),
                    sortOrder = row.sort_order.toInt(),
                    presetKey = row.preset_key,
                    updatedAtEpochMs = row.updated_at_epoch_ms,
                )
            }

            val portablePrefs = database.appPreferencesQueries.selectPreferences().executeAsOneOrNull()
                ?.let { row ->
                    BackupPortablePreferences(
                        languageTag = row.language_tag,
                        themeMode = row.theme_mode,
                        aiModelTier = row.ai_model_tier,
                        onboardingCompleted = row.onboarding_completed != 0L,
                        liteModelIdOverride = row.lite_model_id_override,
                        fastModelIdOverride = row.fast_model_id_override,
                        complexModelIdOverride = row.complex_model_id_override,
                        lastSelectedContainerId = row.last_selected_container_id,
                        wearThemeMode = row.wear_theme_mode,
                        hcNutritionReadEnabled = row.hc_nutrition_read_enabled != 0L,
                        hcNutritionWriteEnabled = row.hc_nutrition_write_enabled != 0L,
                        hcHydrationReadEnabled = row.hc_hydration_read_enabled != 0L,
                        hcHydrationWriteEnabled = row.hc_hydration_write_enabled != 0L,
                        hcWeightReadEnabled = row.hc_weight_read_enabled != 0L,
                        hcWeightWriteEnabled = row.hc_weight_write_enabled != 0L,
                        hcAutoRecalcGoalsOnWeight = row.hc_auto_recalc_goals_on_weight != 0L,
                    )
                }

            BackupPayloadV1(
                appVersion = appVersion,
                exportedAtEpochMs = exportedAtEpochMs,
                data = BackupDataV1(
                    userProfile = profile,
                    dailyGoals = goals,
                    loggedMeals = meals,
                    savedTemplates = templates,
                    cachedBarcodes = barcodes,
                    waterLogs = waterLogs,
                    drinkContainers = drinkContainers,
                    portablePreferences = portablePrefs,
                ),
            )
        }
    }

    override suspend fun getLocalDataCounts(): LocalDataCounts = withContext(ioDispatcher) {
        database.transactionWithResult {
            LocalDataCounts(
                mealsCount = database.loggedMealsQueries.countAll().executeAsOne(),
                templatesCount = database.savedTemplatesQueries.countAll().executeAsOne(),
                barcodesCount = database.cachedBarcodesQueries.countAll().executeAsOne(),
                waterLogsCount = database.waterLogsQueries.countAll().executeAsOne(),
                dailyGoalsCount = database.dailyGoalsQueries.countAll().executeAsOne(),
                hasProfile = database.userProfileQueries.selectProfile().executeAsOneOrNull() != null,
            )
        }
    }

    override suspend fun importBackup(
        payload: BackupPayloadV1,
        mode: BackupImportMode,
        restorePreferences: Boolean,
    ): BackupImportResult = withContext(ioDispatcher) {
        val orphanedPaths = mutableListOf<String>()

        val result = database.transactionWithResult {
            when (mode) {
                BackupImportMode.MERGE -> executeMerge(payload, restorePreferences)
                BackupImportMode.FULL_OVERWRITE -> {
                    val paths = collectAllLocalMediaPaths()
                    val overwriteResult = executeFullOverwrite(payload)
                    orphanedPaths.addAll(paths)
                    overwriteResult
                }
            }
        }

        // Delete orphaned photos strictly AFTER the SQLDelight transaction commits.
        if (orphanedPaths.isNotEmpty()) {
            orphanedPaths.distinct().forEach { path ->
                runCatching { mealPhotoStorage.deleteIfExists(path) }
            }
        }

        result
    }

    override fun observeReminderActivityStats(): Flow<ReminderActivityStats> {
        val mealCountFlow = database.loggedMealsQueries.countAll()
            .asFlow()
            .mapToOne(ioDispatcher)
        val earliestMealFlow = database.loggedMealsQueries.selectEarliestLoggedAt()
            .asFlow()
            .map { query -> query.executeAsOneOrNull()?.MIN }
        val earliestWaterFlow = database.waterLogsQueries.selectEarliestLoggedAt()
            .asFlow()
            .map { query -> query.executeAsOneOrNull()?.MIN }

        return combine(mealCountFlow, earliestMealFlow, earliestWaterFlow) { count, mealMin, waterMin ->
            val earliestEpoch = listOfNotNull(mealMin, waterMin).minOrNull()
            val earliestDate = earliestEpoch?.let {
                Instant.fromEpochMilliseconds(it).toLocalDateTime(timeZoneProvider()).date
            }
            ReminderActivityStats(
                earliestActivityDate = earliestDate,
                totalLoggedMeals = count,
            )
        }.distinctUntilChanged()
    }

    private fun executeMerge(
        payload: BackupPayloadV1,
        restorePreferences: Boolean,
    ): BackupImportResult {
        val data = payload.data
        var mealsAdded = 0
        var mealsUpdated = 0
        var mealsSkipped = 0
        var templatesImported = 0
        var barcodesImported = 0
        var waterLogsImported = 0
        var goalsImported = 0

        // 1. Drink containers (before preferences clamp)
        data.drinkContainers.forEach { incoming ->
            val existing = database.drinkContainersQueries.selectById(incoming.id).executeAsOneOrNull()
            if (existing == null || incoming.updatedAtEpochMs > existing.updated_at_epoch_ms) {
                upsertDrinkContainer(incoming)
            }
        }

        // 2. User profile (singleton)
        data.userProfile?.let { incoming ->
            val existing = database.userProfileQueries.selectProfile().executeAsOneOrNull()
            if (existing == null || incoming.updatedAtEpochMs > existing.updated_at_epoch_ms) {
                upsertUserProfile(incoming)
            }
        }

        // 3. Daily goals (keyed by effective_from_date)
        data.dailyGoals.forEach { incoming ->
            val existing = database.dailyGoalsQueries.selectByEffectiveDate(incoming.effectiveFromDate)
                .executeAsOneOrNull()
            if (existing == null || incoming.updatedAtEpochMs > existing.updated_at_epoch_ms) {
                upsertDailyGoal(incoming)
                goalsImported++
            }
        }

        // 4. Logged meals + items (dedup by uuid first, then health_connect_record_id)
        data.loggedMeals.forEach { incoming ->
            val existingByUuid = database.loggedMealsQueries.selectByUuid(incoming.uuid)
                .executeAsOneOrNull()
            val existing = existingByUuid ?: incoming.healthConnectRecordId?.let { hcId ->
                database.loggedMealsQueries.selectByHealthConnectRecordId(hcId).executeAsOneOrNull()
            }

            if (existing == null) {
                insertMeal(incoming, preservedPhotoUri = null)
                replaceMealItems(incoming.uuid, incoming.items)
                mealsAdded++
            } else if (incoming.updatedAtEpochMs > existing.updated_at_epoch_ms) {
                updateMeal(existing.uuid, incoming, preservedPhotoUri = existing.photo_uri)
                replaceMealItems(existing.uuid, incoming.items)
                mealsUpdated++
            } else {
                mealsSkipped++
            }
        }

        // 5. Saved templates + items + portions
        data.savedTemplates.forEach { incoming ->
            val existing = database.savedTemplatesQueries.selectByUuid(incoming.uuid).executeAsOneOrNull()
            if (existing == null) {
                insertTemplate(incoming)
                replaceTemplateChildren(incoming)
                templatesImported++
            } else if (incoming.updatedAtEpochMs > existing.updated_at_epoch_ms) {
                updateTemplate(incoming)
                replaceTemplateChildren(incoming)
                templatesImported++
            }
        }

        // 6. Cached barcodes + portions (preserve local_image_path)
        data.cachedBarcodes.forEach { incoming ->
            val existing = database.cachedBarcodesQueries.selectByBarcode(incoming.barcode)
                .executeAsOneOrNull()
            if (existing == null) {
                upsertBarcode(incoming, preservedLocalImagePath = null)
                replaceBarcodePortions(incoming.barcode, incoming.portions)
                barcodesImported++
            } else if (incoming.updatedAtEpochMs > existing.updated_at_epoch_ms) {
                upsertBarcode(incoming, preservedLocalImagePath = existing.local_image_path)
                replaceBarcodePortions(incoming.barcode, incoming.portions)
                barcodesImported++
            }
        }

        // 7. Water logs (dedup by uuid first, then health_connect_record_id)
        data.waterLogs.forEach { incoming ->
            val existingByUuid = database.waterLogsQueries.selectByUuid(incoming.uuid)
                .executeAsOneOrNull()
            val existing = existingByUuid ?: incoming.healthConnectRecordId?.let { hcId ->
                database.waterLogsQueries.selectByHealthConnectRecordId(hcId).executeAsOneOrNull()
            }
            if (existing == null) {
                upsertWaterLog(incoming.uuid, incoming)
                waterLogsImported++
            } else if (incoming.updatedAtEpochMs > existing.updated_at_epoch_ms) {
                upsertWaterLog(existing.uuid, incoming)
                waterLogsImported++
            }
        }

        // 8. Portable preferences subset ONLY (optional in Merge mode)
        val prefs = data.portablePreferences
        var preferencesRestored = false
        if (restorePreferences && prefs != null) {
            applyPortablePreferences(prefs, forceOnboardingComplete = false)
            preferencesRestored = true
        }

        return BackupImportResult(
            mode = BackupImportMode.MERGE,
            mealsAdded = mealsAdded,
            mealsUpdated = mealsUpdated,
            mealsSkipped = mealsSkipped,
            templatesImported = templatesImported,
            barcodesImported = barcodesImported,
            waterLogsImported = waterLogsImported,
            goalsImported = goalsImported,
            preferencesRestored = preferencesRestored,
            hadHealthConnectOrWearPreferences = prefs != null && hasHcOrWearPrefs(prefs),
        )
    }

    private fun executeFullOverwrite(payload: BackupPayloadV1): BackupImportResult {
        val data = payload.data

        // Clear all user-data tables (children before parents).
        database.mealItemsQueries.deleteAll()
        database.loggedMealsQueries.deleteAll()
        database.templateItemsQueries.selectAll().executeAsList()
        database.savedTemplatesQueries.deleteAll()
        database.barcodePortionsQueries.deleteAll()
        database.cachedBarcodesQueries.deleteAll()
        database.waterLogsQueries.deleteAll()
        database.drinkContainersQueries.deleteAll()
        database.dailyGoalsQueries.deleteAll()
        database.userProfileQueries.deleteProfile()

        // Re-seed default drink containers if incoming backup has none.
        if (data.drinkContainers.isEmpty()) {
            DrinkContainer.DEFAULT_DRINK_CONTAINERS.forEach { preset ->
                database.drinkContainersQueries.upsertContainer(
                    id = preset.id,
                    name = preset.name,
                    amount_ml = preset.amountMl.toLong(),
                    sort_order = preset.sortOrder.toLong(),
                    preset_key = preset.presetKey?.name,
                    updated_at_epoch_ms = preset.updatedAtEpochMs,
                )
            }
        } else {
            data.drinkContainers.forEach(::upsertDrinkContainer)
        }

        data.userProfile?.let(::upsertUserProfile)
        data.dailyGoals.forEach(::upsertDailyGoal)

        data.loggedMeals.forEach { meal ->
            insertMeal(meal, preservedPhotoUri = null)
            replaceMealItems(meal.uuid, meal.items)
        }

        data.savedTemplates.forEach { template ->
            insertTemplate(template)
            replaceTemplateChildren(template)
        }

        data.cachedBarcodes.forEach { barcode ->
            upsertBarcode(barcode, preservedLocalImagePath = null)
            replaceBarcodePortions(barcode.barcode, barcode.portions)
        }

        data.waterLogs.forEach { water ->
            upsertWaterLog(water.uuid, water)
        }

        val prefs = data.portablePreferences
        val shouldMarkOnboarded = (prefs?.onboardingCompleted == true) ||
            data.userProfile != null ||
            data.dailyGoals.isNotEmpty()
        if (prefs != null) {
            applyPortablePreferences(prefs, forceOnboardingComplete = shouldMarkOnboarded)
        } else if (shouldMarkOnboarded) {
            database.appPreferencesQueries.insertDefaultIfMissing()
            database.appPreferencesQueries.updateOnboardingCompleted(1L)
        }

        return BackupImportResult(
            mode = BackupImportMode.FULL_OVERWRITE,
            mealsAdded = data.loggedMeals.size,
            templatesImported = data.savedTemplates.size,
            barcodesImported = data.cachedBarcodes.size,
            waterLogsImported = data.waterLogs.size,
            goalsImported = data.dailyGoals.size,
            preferencesRestored = prefs != null,
            hadHealthConnectOrWearPreferences = prefs != null && hasHcOrWearPrefs(prefs),
        )
    }

    private fun collectAllLocalMediaPaths(): List<String> {
        val mealPaths = database.loggedMealsQueries.selectAllPhotoUris().executeAsList()
            .filterNotNull()
        val barcodePaths = database.cachedBarcodesQueries.selectAll().executeAsList()
            .mapNotNull { it.local_image_path }
        return mealPaths + barcodePaths
    }

    private fun applyPortablePreferences(
        prefs: BackupPortablePreferences,
        forceOnboardingComplete: Boolean,
    ) {
        val availableContainers = database.drinkContainersQueries.selectAll().executeAsList()
        val safeContainerId = if (availableContainers.any { it.id == prefs.lastSelectedContainerId }) {
            prefs.lastSelectedContainerId
        } else {
            availableContainers.firstOrNull()?.id ?: "preset_glass"
        }

        database.appPreferencesQueries.insertDefaultIfMissing()
        database.appPreferencesQueries.updatePortablePreferences(
            language_tag = prefs.languageTag,
            theme_mode = prefs.themeMode,
            ai_model_tier = prefs.aiModelTier,
            onboarding_completed = if (prefs.onboardingCompleted || forceOnboardingComplete) 1L else 0L,
            lite_model_id_override = prefs.liteModelIdOverride,
            fast_model_id_override = prefs.fastModelIdOverride,
            complex_model_id_override = prefs.complexModelIdOverride,
            last_selected_container_id = safeContainerId,
            wear_theme_mode = prefs.wearThemeMode,
            hc_nutrition_read_enabled = if (prefs.hcNutritionReadEnabled) 1L else 0L,
            hc_nutrition_write_enabled = if (prefs.hcNutritionWriteEnabled) 1L else 0L,
            hc_hydration_read_enabled = if (prefs.hcHydrationReadEnabled) 1L else 0L,
            hc_hydration_write_enabled = if (prefs.hcHydrationWriteEnabled) 1L else 0L,
            hc_weight_read_enabled = if (prefs.hcWeightReadEnabled) 1L else 0L,
            hc_weight_write_enabled = if (prefs.hcWeightWriteEnabled) 1L else 0L,
            hc_auto_recalc_goals_on_weight = if (prefs.hcAutoRecalcGoalsOnWeight) 1L else 0L,
        )
    }

    private fun hasHcOrWearPrefs(prefs: BackupPortablePreferences): Boolean =
        prefs.hcNutritionReadEnabled ||
            prefs.hcNutritionWriteEnabled ||
            prefs.hcHydrationReadEnabled ||
            prefs.hcHydrationWriteEnabled ||
            prefs.hcWeightReadEnabled ||
            prefs.hcWeightWriteEnabled ||
            prefs.wearThemeMode != "BASIC_OLED"

    private fun upsertUserProfile(profile: BackupUserProfile) {
        database.userProfileQueries.upsertProfile(
            sex = profile.sex,
            age_years = profile.ageYears.toLong(),
            height_cm = profile.heightCm,
            weight_kg = profile.weightKg,
            activity_level = profile.activityLevel,
            goal_type = profile.goalType,
            updated_at_epoch_ms = profile.updatedAtEpochMs,
            first_name = profile.firstName,
            is_taking_creatine = if (profile.isTakingCreatine) 1L else 0L,
        )
    }

    private fun upsertDailyGoal(goal: BackupDailyGoals) {
        database.dailyGoalsQueries.upsertGoal(
            effective_from_date = goal.effectiveFromDate,
            calories_kcal = goal.caloriesKcal.toLong(),
            protein_g = goal.proteinG.toLong(),
            carbs_g = goal.carbsG.toLong(),
            fat_g = goal.fatG.toLong(),
            water_goal_ml = goal.waterGoalMl?.toLong(),
            is_custom_override = if (goal.isCustomOverride) 1L else 0L,
            updated_at_epoch_ms = goal.updatedAtEpochMs,
        )
    }

    private fun upsertDrinkContainer(container: BackupDrinkContainer) {
        database.drinkContainersQueries.upsertContainer(
            id = container.id,
            name = container.name,
            amount_ml = container.amountMl.toLong(),
            sort_order = container.sortOrder.toLong(),
            preset_key = container.presetKey,
            updated_at_epoch_ms = container.updatedAtEpochMs,
        )
    }

    private fun insertMeal(meal: BackupLoggedMeal, preservedPhotoUri: String?) {
        database.loggedMealsQueries.insertOrIgnore(
            uuid = meal.uuid,
            local_date = meal.localDate,
            meal_slot = meal.mealSlot,
            name = meal.name,
            source = meal.source,
            total_grams = meal.totalGrams,
            total_calories_kcal = meal.totalCaloriesKcal,
            total_protein_g = meal.totalProteinG,
            total_carbs_g = meal.totalCarbsG,
            total_fat_g = meal.totalFatG,
            ai_confidence = meal.aiConfidence,
            photo_uri = preservedPhotoUri,
            health_connect_record_id = meal.healthConnectRecordId,
            external_source_app = meal.externalSourceApp,
            is_read_only = if (meal.isReadOnly) 1L else 0L,
            logged_at_epoch_ms = meal.loggedAtEpochMs,
            updated_at_epoch_ms = meal.updatedAtEpochMs,
        )
    }

    private fun updateMeal(targetUuid: String, meal: BackupLoggedMeal, preservedPhotoUri: String?) {
        database.loggedMealsQueries.updateByUuid(
            local_date = meal.localDate,
            meal_slot = meal.mealSlot,
            name = meal.name,
            source = meal.source,
            total_grams = meal.totalGrams,
            total_calories_kcal = meal.totalCaloriesKcal,
            total_protein_g = meal.totalProteinG,
            total_carbs_g = meal.totalCarbsG,
            total_fat_g = meal.totalFatG,
            ai_confidence = meal.aiConfidence,
            photo_uri = preservedPhotoUri,
            health_connect_record_id = meal.healthConnectRecordId,
            external_source_app = meal.externalSourceApp,
            is_read_only = if (meal.isReadOnly) 1L else 0L,
            logged_at_epoch_ms = meal.loggedAtEpochMs,
            updated_at_epoch_ms = meal.updatedAtEpochMs,
            uuid = targetUuid,
        )
    }

    private fun replaceMealItems(mealUuid: String, items: List<BackupMealItem>) {
        database.mealItemsQueries.deleteByMealUuid(mealUuid)
        items.forEach { item ->
            database.mealItemsQueries.insertItem(
                uuid = item.uuid,
                meal_uuid = mealUuid,
                name = item.name,
                grams = item.grams,
                calories_kcal = item.caloriesKcal,
                protein_g = item.proteinG,
                carbs_g = item.carbsG,
                fat_g = item.fatG,
                is_hidden_fat = if (item.isHiddenFat) 1L else 0L,
                is_macro_overridden = if (item.isMacroOverridden) 1L else 0L,
                sort_order = item.sortOrder.toLong(),
            )
        }
    }

    private fun insertTemplate(template: BackupSavedTemplate) {
        database.savedTemplatesQueries.insertOrIgnore(
            uuid = template.uuid,
            name = template.name,
            default_meal_slot = template.defaultMealSlot,
            total_grams = template.totalGrams,
            total_calories_kcal = template.totalCaloriesKcal,
            total_protein_g = template.totalProteinG,
            total_carbs_g = template.totalCarbsG,
            total_fat_g = template.totalFatG,
            created_at_epoch_ms = template.createdAtEpochMs,
            updated_at_epoch_ms = template.updatedAtEpochMs,
            last_used_at_epoch_ms = template.lastUsedAtEpochMs,
            is_liquid = if (template.isLiquid) 1L else 0L,
        )
    }

    private fun updateTemplate(template: BackupSavedTemplate) {
        database.savedTemplatesQueries.updateByUuid(
            name = template.name,
            default_meal_slot = template.defaultMealSlot,
            total_grams = template.totalGrams,
            total_calories_kcal = template.totalCaloriesKcal,
            total_protein_g = template.totalProteinG,
            total_carbs_g = template.totalCarbsG,
            total_fat_g = template.totalFatG,
            created_at_epoch_ms = template.createdAtEpochMs,
            updated_at_epoch_ms = template.updatedAtEpochMs,
            last_used_at_epoch_ms = template.lastUsedAtEpochMs,
            is_liquid = if (template.isLiquid) 1L else 0L,
            uuid = template.uuid,
        )
    }

    private fun replaceTemplateChildren(template: BackupSavedTemplate) {
        database.templateItemsQueries.deleteByTemplateUuid(template.uuid)
        template.items.forEach { item ->
            database.templateItemsQueries.insertItem(
                uuid = item.uuid,
                template_uuid = template.uuid,
                name = item.name,
                grams = item.grams,
                calories_kcal = item.caloriesKcal,
                protein_g = item.proteinG,
                carbs_g = item.carbsG,
                fat_g = item.fatG,
                is_hidden_fat = if (item.isHiddenFat) 1L else 0L,
                is_macro_overridden = if (item.isMacroOverridden) 1L else 0L,
                sort_order = item.sortOrder.toLong(),
            )
        }
        database.templatePortionsQueries.deleteByTemplateUuid(template.uuid)
        template.portions.forEach { portion ->
            database.templatePortionsQueries.insertPortion(
                uuid = portion.uuid,
                template_uuid = template.uuid,
                label = portion.label,
                grams = portion.grams,
                sort_order = portion.sortOrder.toLong(),
            )
        }
    }

    private fun upsertBarcode(barcode: BackupCachedBarcode, preservedLocalImagePath: String?) {
        database.cachedBarcodesQueries.upsertBarcode(
            barcode = barcode.barcode,
            product_name = barcode.productName,
            brand = barcode.brand,
            calories_per_100g = barcode.caloriesPer100g,
            protein_per_100g = barcode.proteinPer100g,
            carbs_per_100g = barcode.carbsPer100g,
            fat_per_100g = barcode.fatPer100g,
            serving_weight_g = barcode.servingWeightG,
            package_weight_g = barcode.packageWeightG,
            source = barcode.source,
            is_user_override = if (barcode.isUserOverride) 1L else 0L,
            cached_at_epoch_ms = barcode.cachedAtEpochMs,
            updated_at_epoch_ms = barcode.updatedAtEpochMs,
            image_url = barcode.imageUrl,
            local_image_path = preservedLocalImagePath,
            unit = barcode.unit,
        )
    }

    private fun replaceBarcodePortions(barcode: String, portions: List<BackupBarcodePortion>) {
        database.barcodePortionsQueries.deleteByBarcode(barcode)
        portions.forEach { portion ->
            database.barcodePortionsQueries.insertPortion(
                uuid = portion.uuid,
                barcode = barcode,
                label = portion.label,
                grams = portion.grams,
                sort_order = portion.sortOrder.toLong(),
                is_ai_suggested = if (portion.isAiSuggested) 1L else 0L,
            )
        }
    }

    private fun upsertWaterLog(targetUuid: String, water: BackupWaterLog) {
        database.waterLogsQueries.upsertWaterLog(
            uuid = targetUuid,
            local_date = water.localDate,
            amount_ml = water.amountMl.toLong(),
            health_connect_record_id = water.healthConnectRecordId,
            external_source_app = water.externalSourceApp,
            is_read_only = if (water.isReadOnly) 1L else 0L,
            logged_at_epoch_ms = water.loggedAtEpochMs,
            updated_at_epoch_ms = water.updatedAtEpochMs,
        )
    }
}
