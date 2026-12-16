package com.mgdevlab.opennutrilens.features.meals.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * Repository contract for logged meals and their ingredient line items.
 */
interface MealRepository {
    /** Emits all meals (with items) for [date] ordered by `loggedAtEpochMs` ascending. */
    fun observeMealsForDate(date: LocalDate): Flow<List<LoggedMeal>>

    /** Emits up to [limit] most recent editable (`isReadOnly == false`) meals. */
    fun observeRecentMeals(limit: Int = 30): Flow<List<LoggedMeal>>

    /** Returns up to [limit] most recent editable (`isReadOnly == false`) meals. */
    suspend fun getRecentMeals(limit: Int = 30): OperationResult<List<LoggedMeal>, MealError>

    /** Returns a single [LoggedMeal] by [uuid], or `null` if not found. */
    suspend fun getMealByUuid(uuid: String): OperationResult<LoggedMeal?, MealError>

    /** Returns a single [LoggedMeal] by [recordId], or `null` if not found. */
    suspend fun getMealByHealthConnectRecordId(recordId: String): OperationResult<LoggedMeal?, MealError>

    /** Returns all persisted [LoggedMeal]s (with items) ordered newest-first. */
    suspend fun getAllMeals(): OperationResult<List<LoggedMeal>, MealError>

    /** Inserts or updates [meal] and its items atomically, recomputing totals when items exist. */
    suspend fun upsertMeal(meal: LoggedMeal): OperationResult<Unit, MealError>

    /**
     * Last-Write-Wins upsert by [LoggedMeal.updatedAtEpochMs].
     *
     * @return `true` if inserted or updated, `false` if skipped because an equally new or newer
     * record already exists.
     */
    suspend fun upsertIfNewer(meal: LoggedMeal): OperationResult<Boolean, MealError>

    /** Deletes the meal with [uuid] (cascading its items) and cleans up any local photo file. */
    suspend fun deleteMeal(uuid: String): OperationResult<Unit, MealError>

    /** Deletes all meals, items, and associated local meal photo files. */
    suspend fun clearAll(): OperationResult<Unit, MealError>
}
