package com.mgdevlab.opennutrilens.features.hydration.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * Repository contract for daily water intake logs.
 */
interface WaterRepository {
    /** Emits all [WaterLog]s for [date] ordered by `loggedAtEpochMs` ascending. */
    fun observeWaterLogsForDate(date: LocalDate): Flow<List<WaterLog>>

    /** Returns a single [WaterLog] by [uuid], or `null` if not found. */
    suspend fun getWaterLogByUuid(uuid: String): OperationResult<WaterLog?, HydrationError>

    /** Returns a single [WaterLog] by [recordId], or `null` if not found. */
    suspend fun getWaterLogByHealthConnectRecordId(
        recordId: String,
    ): OperationResult<WaterLog?, HydrationError>

    /** Returns all [WaterLog]s ordered newest-first. */
    suspend fun getAllWaterLogs(): OperationResult<List<WaterLog>, HydrationError>

    /** Inserts or updates [log]. */
    suspend fun upsertWaterLog(log: WaterLog): OperationResult<Unit, HydrationError>

    /**
     * Last-Write-Wins upsert by [WaterLog.updatedAtEpochMs].
     *
     * @return `true` if inserted or updated, `false` if skipped.
     */
    suspend fun upsertIfNewer(log: WaterLog): OperationResult<Boolean, HydrationError>

    /** Deletes the [WaterLog] with [uuid]. */
    suspend fun deleteWaterLog(uuid: String): OperationResult<Unit, HydrationError>

    /** Deletes all [WaterLog]s. */
    suspend fun clearAll(): OperationResult<Unit, HydrationError>
}
