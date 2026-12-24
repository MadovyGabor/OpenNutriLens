package com.mgdevlab.opennutrilens.features.hydration.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.database.Water_logs
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.hydration.domain.HydrationError
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/**
 * SQLDelight-backed [WaterRepository] storing hydration entries in `water_logs`.
 */
class LocalWaterRepository(
    private val database: OpenNutriLensDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : WaterRepository {

    private val queries = database.waterLogsQueries

    override fun observeWaterLogsForDate(date: LocalDate): Flow<List<WaterLog>> =
        queries.selectByDate(date.toString())
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toDomain() } }
            .distinctUntilChanged()

    override suspend fun getWaterLogByUuid(uuid: String): OperationResult<WaterLog?, HydrationError> =
        runRead {
            queries.selectByUuid(uuid).executeAsOneOrNull()?.toDomain()
        }

    override suspend fun getWaterLogByHealthConnectRecordId(
        recordId: String,
    ): OperationResult<WaterLog?, HydrationError> = runRead {
        queries.selectByHealthConnectRecordId(recordId).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun getAllWaterLogs(): OperationResult<List<WaterLog>, HydrationError> =
        runRead {
            queries.selectAll().executeAsList().map { it.toDomain() }
        }

    override suspend fun upsertWaterLog(log: WaterLog): OperationResult<Unit, HydrationError> {
        if (log.uuid.isBlank() || log.amountMl <= 0) {
            return OperationResult.Error(HydrationError.INVALID_INPUT)
        }
        return runWrite {
            queries.upsertWaterLog(
                uuid = log.uuid,
                local_date = log.localDate.toString(),
                amount_ml = log.amountMl.toLong(),
                health_connect_record_id = log.healthConnectRecordId,
                external_source_app = log.externalSourceApp,
                is_read_only = if (log.isReadOnly) 1L else 0L,
                logged_at_epoch_ms = log.loggedAtEpochMs,
                updated_at_epoch_ms = log.updatedAtEpochMs,
            )
        }
    }

    override suspend fun upsertIfNewer(log: WaterLog): OperationResult<Boolean, HydrationError> {
        if (log.uuid.isBlank() || log.amountMl <= 0) {
            return OperationResult.Error(HydrationError.INVALID_INPUT)
        }
        return withContext(ioDispatcher) {
            try {
                val applied = database.transactionWithResult {
                    val existing = queries.selectByUuid(log.uuid).executeAsOneOrNull()
                    if (existing != null && log.updatedAtEpochMs <= existing.updated_at_epoch_ms) {
                        false
                    } else {
                        queries.upsertWaterLog(
                            uuid = log.uuid,
                            local_date = log.localDate.toString(),
                            amount_ml = log.amountMl.toLong(),
                            health_connect_record_id = log.healthConnectRecordId,
                            external_source_app = log.externalSourceApp,
                            is_read_only = if (log.isReadOnly) 1L else 0L,
                            logged_at_epoch_ms = log.loggedAtEpochMs,
                            updated_at_epoch_ms = log.updatedAtEpochMs,
                        )
                        true
                    }
                }
                OperationResult.Success(applied)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(HydrationError.WRITE_FAILED)
            }
        }
    }

    override suspend fun deleteWaterLog(uuid: String): OperationResult<Unit, HydrationError> =
        runWrite {
            queries.deleteByUuid(uuid)
        }

    override suspend fun getExternalHealthConnectWaterLogsInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): OperationResult<List<WaterLog>, HydrationError> = runRead {
        queries.selectExternalByDateRange(
            startDate = startDate.toString(),
            endDate = endDate.toString(),
        ).executeAsList().map { row ->
            WaterLog(
                uuid = row.uuid,
                localDate = LocalDate.parse(row.local_date),
                amountMl = row.amount_ml.toInt(),
                healthConnectRecordId = row.health_connect_record_id,
                externalSourceApp = row.external_source_app,
                isReadOnly = row.is_read_only != 0L,
                loggedAtEpochMs = row.logged_at_epoch_ms,
                updatedAtEpochMs = row.updated_at_epoch_ms,
            )
        }
    }

    override suspend fun getEditableWaterLogsForDate(
        date: LocalDate,
    ): OperationResult<List<WaterLog>, HydrationError> = runRead {
        queries.selectEditableByDate(date.toString()).executeAsList().map { it.toDomain() }
    }

    override suspend fun countExternalHealthConnectWaterLogs(): OperationResult<Int, HydrationError> =
        runRead {
            queries.countExternalHealthConnect().executeAsOne().toInt()
        }

    override suspend fun deleteAllExternalHealthConnectWaterLogs(): OperationResult<Int, HydrationError> =
        withContext(ioDispatcher) {
            try {
                val deletedCount = database.transactionWithResult {
                    val count = queries.countExternalHealthConnect().executeAsOne().toInt()
                    queries.deleteAllExternalHealthConnect()
                    count
                }
                OperationResult.Success(deletedCount)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(HydrationError.WRITE_FAILED)
            }
        }

    override suspend fun clearAll(): OperationResult<Unit, HydrationError> =
        runWrite {
            queries.deleteAll()
        }

    private suspend fun <T> runRead(block: () -> T): OperationResult<T, HydrationError> =
        withContext(ioDispatcher) {
            try {
                OperationResult.Success(block())
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(HydrationError.READ_FAILED)
            }
        }

    private suspend fun runWrite(block: () -> Unit): OperationResult<Unit, HydrationError> =
        withContext(ioDispatcher) {
            try {
                block()
                OperationResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(HydrationError.WRITE_FAILED)
            }
        }

    private fun Water_logs.toDomain(): WaterLog = WaterLog(
        uuid = uuid,
        localDate = LocalDate.parse(local_date),
        amountMl = amount_ml.toInt(),
        healthConnectRecordId = health_connect_record_id,
        externalSourceApp = external_source_app,
        isReadOnly = is_read_only != 0L,
        loggedAtEpochMs = logged_at_epoch_ms,
        updatedAtEpochMs = updated_at_epoch_ms,
    )
}
