package com.mgdevlab.opennutrilens.features.meals.data

import app.cash.sqldelight.coroutines.asFlow
import com.mgdevlab.opennutrilens.core.database.Logged_meals
import com.mgdevlab.opennutrilens.core.database.Meal_items
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.meals.domain.AiConfidence
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealItem
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/**
 * SQLDelight-backed [MealRepository] using transactional `insertOrIgnore` + `UPDATE` (SQLite 3.18.2
 * safe, avoiding `ON DELETE CASCADE` triggers from `INSERT OR REPLACE`) and atomic parent+children
 * reads.
 */
class LocalMealRepository(
    private val database: OpenNutriLensDatabase,
    private val mealPhotoStorage: MealPhotoStorage,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : MealRepository {

    private val mealQueries = database.loggedMealsQueries
    private val itemQueries = database.mealItemsQueries

    override fun observeMealsForDate(date: LocalDate): Flow<List<LoggedMeal>> {
        val dateString = date.toString()
        return mealQueries.selectByDate(dateString)
            .asFlow()
            .conflate()
            .map { query ->
                database.transactionWithResult {
                    val meals = query.executeAsList()
                    val itemsByMeal = itemQueries.selectByDate(dateString)
                        .executeAsList()
                        .groupBy { it.meal_uuid }
                    meals.map { meal ->
                        meal.toDomain(itemsByMeal[meal.uuid].orEmpty().map { it.toDomain() })
                    }
                }
            }
            .flowOn(ioDispatcher)
            .distinctUntilChanged()
    }

    override fun observeRecentMeals(limit: Int): Flow<List<LoggedMeal>> {
        val clampedLimit = limit.coerceAtLeast(0).toLong()
        return mealQueries.selectRecentEditable(clampedLimit)
            .asFlow()
            .conflate()
            .map { query ->
                database.transactionWithResult {
                    query.executeAsList().map { meal ->
                        val items = itemQueries.selectByMealUuid(meal.uuid)
                            .executeAsList()
                            .map { it.toDomain() }
                        meal.toDomain(items)
                    }
                }
            }
            .flowOn(ioDispatcher)
            .distinctUntilChanged()
    }

    override suspend fun getRecentMeals(limit: Int): OperationResult<List<LoggedMeal>, MealError> =
        runRead {
            val clampedLimit = limit.coerceAtLeast(0).toLong()
            database.transactionWithResult {
                mealQueries.selectRecentEditable(clampedLimit).executeAsList().map { meal ->
                    val items = itemQueries.selectByMealUuid(meal.uuid)
                        .executeAsList()
                        .map { it.toDomain() }
                    meal.toDomain(items)
                }
            }
        }

    override suspend fun getMealByUuid(uuid: String): OperationResult<LoggedMeal?, MealError> =
        runRead {
            database.transactionWithResult {
                val meal = mealQueries.selectByUuid(uuid).executeAsOneOrNull() ?: return@transactionWithResult null
                val items = itemQueries.selectByMealUuid(uuid).executeAsList().map { it.toDomain() }
                meal.toDomain(items)
            }
        }

    override suspend fun getMealByHealthConnectRecordId(
        recordId: String,
    ): OperationResult<LoggedMeal?, MealError> = runRead {
        database.transactionWithResult {
            val meal = mealQueries.selectByHealthConnectRecordId(recordId).executeAsOneOrNull()
                ?: return@transactionWithResult null
            val items = itemQueries.selectByMealUuid(meal.uuid).executeAsList().map { it.toDomain() }
            meal.toDomain(items)
        }
    }

    override suspend fun getAllMeals(): OperationResult<List<LoggedMeal>, MealError> = runRead {
        database.transactionWithResult {
            mealQueries.selectAll().executeAsList().map { meal ->
                val items = itemQueries.selectByMealUuid(meal.uuid).executeAsList().map { it.toDomain() }
                meal.toDomain(items)
            }
        }
    }

    override suspend fun upsertMeal(meal: LoggedMeal): OperationResult<Unit, MealError> {
        if (!isValidMeal(meal)) {
            return OperationResult.Error(MealError.INVALID_INPUT)
        }
        val normalized = meal.withRecomputedTotals()
        return withContext(ioDispatcher) {
            try {
                val replacedPhotoUri = database.transactionWithResult<String?> {
                    val existing = mealQueries.selectByUuid(normalized.uuid).executeAsOneOrNull()
                    upsertMealAndItemsInTx(normalized)
                    val oldPhoto = existing?.photo_uri
                    if (oldPhoto != null && oldPhoto != normalized.photoUri) oldPhoto else null
                }
                if (replacedPhotoUri != null) {
                    mealPhotoStorage.deleteIfExists(replacedPhotoUri)
                }
                OperationResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(MealError.WRITE_FAILED)
            }
        }
    }

    override suspend fun upsertIfNewer(meal: LoggedMeal): OperationResult<Boolean, MealError> {
        if (!isValidMeal(meal)) {
            return OperationResult.Error(MealError.INVALID_INPUT)
        }
        val normalized = meal.withRecomputedTotals()
        return withContext(ioDispatcher) {
            try {
                var replacedPhotoUri: String? = null
                val applied = database.transactionWithResult {
                    val existing = mealQueries.selectByUuid(normalized.uuid).executeAsOneOrNull()
                    if (existing != null && normalized.updatedAtEpochMs <= existing.updated_at_epoch_ms) {
                        false
                    } else {
                        upsertMealAndItemsInTx(normalized)
                        val oldPhoto = existing?.photo_uri
                        if (oldPhoto != null && oldPhoto != normalized.photoUri) {
                            replacedPhotoUri = oldPhoto
                        }
                        true
                    }
                }
                replacedPhotoUri?.let { mealPhotoStorage.deleteIfExists(it) }
                OperationResult.Success(applied)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(MealError.WRITE_FAILED)
            }
        }
    }

    override suspend fun deleteMeal(uuid: String): OperationResult<Unit, MealError> =
        withContext(ioDispatcher) {
            try {
                val photoUri = database.transactionWithResult {
                    val existing = mealQueries.selectByUuid(uuid).executeAsOneOrNull()
                    mealQueries.deleteByUuid(uuid)
                    existing?.photo_uri
                }
                if (photoUri != null) {
                    mealPhotoStorage.deleteIfExists(photoUri)
                }
                OperationResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(MealError.WRITE_FAILED)
            }
        }

    override suspend fun getExternalHealthConnectMealsInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): OperationResult<List<LoggedMeal>, MealError> = runRead {
        database.transactionWithResult {
            mealQueries.selectExternalByDateRange(
                startDate = startDate.toString(),
                endDate = endDate.toString(),
            ).executeAsList().map { row ->
                val items = itemQueries.selectByMealUuid(row.uuid)
                    .executeAsList()
                    .map { it.toDomain() }
                LoggedMeal(
                    uuid = row.uuid,
                    localDate = LocalDate.parse(row.local_date),
                    mealSlot = enumValueOrDefault(row.meal_slot, MealSlot.SNACK),
                    name = row.name,
                    source = enumValueOrDefault(row.source, MealSource.HEALTH_CONNECT),
                    totalGrams = row.total_grams,
                    totalCaloriesKcal = row.total_calories_kcal,
                    totalProteinG = row.total_protein_g,
                    totalCarbsG = row.total_carbs_g,
                    totalFatG = row.total_fat_g,
                    aiConfidence = row.ai_confidence?.let { enumValueOrDefault(it, AiConfidence.MEDIUM) },
                    photoUri = row.photo_uri,
                    healthConnectRecordId = row.health_connect_record_id,
                    externalSourceApp = row.external_source_app,
                    isReadOnly = row.is_read_only != 0L,
                    loggedAtEpochMs = row.logged_at_epoch_ms,
                    updatedAtEpochMs = row.updated_at_epoch_ms,
                    items = items,
                )
            }
        }
    }

    override suspend fun getEditableMealsForDate(
        date: LocalDate,
    ): OperationResult<List<LoggedMeal>, MealError> = runRead {
        database.transactionWithResult {
            mealQueries.selectEditableByDate(date.toString()).executeAsList().map { meal ->
                val items = itemQueries.selectByMealUuid(meal.uuid)
                    .executeAsList()
                    .map { it.toDomain() }
                meal.toDomain(items)
            }
        }
    }

    override suspend fun countExternalHealthConnectMeals(): OperationResult<Int, MealError> =
        runRead {
            mealQueries.countExternalHealthConnect().executeAsOne().toInt()
        }

    override suspend fun deleteAllExternalHealthConnectMeals(): OperationResult<Int, MealError> =
        withContext(ioDispatcher) {
            try {
                val (deletedCount, photoUris) = database.transactionWithResult {
                    val count = mealQueries.countExternalHealthConnect().executeAsOne().toInt()
                    val uris = mealQueries.selectAll().executeAsList()
                        .filter { it.is_read_only != 0L && it.health_connect_record_id != null }
                        .mapNotNull { it.photo_uri }
                    mealQueries.deleteAllExternalHealthConnect()
                    count to uris
                }
                photoUris.forEach { uri -> mealPhotoStorage.deleteIfExists(uri) }
                OperationResult.Success(deletedCount)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(MealError.WRITE_FAILED)
            }
        }

    override suspend fun clearAll(): OperationResult<Unit, MealError> =
        withContext(ioDispatcher) {
            try {
                val photoUris = database.transactionWithResult {
                    val uris = mealQueries.selectAllPhotoUris().executeAsList()
                    mealQueries.deleteAll()
                    uris
                }
                photoUris.forEach { uri -> mealPhotoStorage.deleteIfExists(uri) }
                OperationResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(MealError.WRITE_FAILED)
            }
        }

    private fun upsertMealAndItemsInTx(meal: LoggedMeal) {
        val localDateString = meal.localDate.toString()
        val isReadOnlyLong = if (meal.isReadOnly) 1L else 0L
        mealQueries.insertOrIgnore(
            uuid = meal.uuid,
            local_date = localDateString,
            meal_slot = meal.mealSlot.name,
            name = meal.name,
            source = meal.source.name,
            total_grams = meal.totalGrams,
            total_calories_kcal = meal.totalCaloriesKcal,
            total_protein_g = meal.totalProteinG,
            total_carbs_g = meal.totalCarbsG,
            total_fat_g = meal.totalFatG,
            ai_confidence = meal.aiConfidence?.name,
            photo_uri = meal.photoUri,
            health_connect_record_id = meal.healthConnectRecordId,
            external_source_app = meal.externalSourceApp,
            is_read_only = isReadOnlyLong,
            logged_at_epoch_ms = meal.loggedAtEpochMs,
            updated_at_epoch_ms = meal.updatedAtEpochMs,
        )
        mealQueries.updateByUuid(
            local_date = localDateString,
            meal_slot = meal.mealSlot.name,
            name = meal.name,
            source = meal.source.name,
            total_grams = meal.totalGrams,
            total_calories_kcal = meal.totalCaloriesKcal,
            total_protein_g = meal.totalProteinG,
            total_carbs_g = meal.totalCarbsG,
            total_fat_g = meal.totalFatG,
            ai_confidence = meal.aiConfidence?.name,
            photo_uri = meal.photoUri,
            health_connect_record_id = meal.healthConnectRecordId,
            external_source_app = meal.externalSourceApp,
            is_read_only = isReadOnlyLong,
            logged_at_epoch_ms = meal.loggedAtEpochMs,
            updated_at_epoch_ms = meal.updatedAtEpochMs,
            uuid = meal.uuid,
        )
        itemQueries.deleteByMealUuid(meal.uuid)
        meal.items.forEachIndexed { index, item ->
            itemQueries.insertItem(
                uuid = item.uuid,
                meal_uuid = meal.uuid,
                name = item.name,
                grams = item.grams,
                calories_kcal = item.caloriesKcal,
                protein_g = item.proteinG,
                carbs_g = item.carbsG,
                fat_g = item.fatG,
                is_hidden_fat = if (item.isHiddenFat) 1L else 0L,
                is_macro_overridden = if (item.isMacroOverridden) 1L else 0L,
                sort_order = if (item.sortOrder != 0) item.sortOrder.toLong() else index.toLong(),
            )
        }
    }

    private fun isValidMeal(meal: LoggedMeal): Boolean {
        if (meal.uuid.isBlank() || meal.name.isBlank()) return false
        if (
            meal.totalGrams < 0.0 ||
            meal.totalCaloriesKcal < 0.0 ||
            meal.totalProteinG < 0.0 ||
            meal.totalCarbsG < 0.0 ||
            meal.totalFatG < 0.0
        ) {
            return false
        }
        return meal.items.all { item ->
            item.uuid.isNotBlank() &&
                item.name.isNotBlank() &&
                item.grams >= 0.0 &&
                item.caloriesKcal >= 0.0 &&
                item.proteinG >= 0.0 &&
                item.carbsG >= 0.0 &&
                item.fatG >= 0.0
        }
    }

    private suspend fun <T> runRead(block: () -> T): OperationResult<T, MealError> =
        withContext(ioDispatcher) {
            try {
                OperationResult.Success(block())
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(MealError.READ_FAILED)
            }
        }

    private fun Logged_meals.toDomain(items: List<MealItem>): LoggedMeal = LoggedMeal(
        uuid = uuid,
        localDate = LocalDate.parse(local_date),
        mealSlot = enumValueOrDefault(meal_slot, MealSlot.SNACK),
        name = name,
        source = enumValueOrDefault(source, MealSource.MANUAL),
        totalGrams = total_grams,
        totalCaloriesKcal = total_calories_kcal,
        totalProteinG = total_protein_g,
        totalCarbsG = total_carbs_g,
        totalFatG = total_fat_g,
        aiConfidence = ai_confidence?.let { enumValueOrDefault(it, AiConfidence.MEDIUM) },
        photoUri = photo_uri,
        healthConnectRecordId = health_connect_record_id,
        externalSourceApp = external_source_app,
        isReadOnly = is_read_only != 0L,
        loggedAtEpochMs = logged_at_epoch_ms,
        updatedAtEpochMs = updated_at_epoch_ms,
        items = items,
    )

    private fun Meal_items.toDomain(): MealItem = MealItem(
        uuid = uuid,
        name = name,
        grams = grams,
        caloriesKcal = calories_kcal,
        proteinG = protein_g,
        carbsG = carbs_g,
        fatG = fat_g,
        isHiddenFat = is_hidden_fat != 0L,
        isMacroOverridden = is_macro_overridden != 0L,
        sortOrder = sort_order.toInt(),
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: default
}
