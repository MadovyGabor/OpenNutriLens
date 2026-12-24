package com.mgdevlab.opennutrilens.features.dashboard.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.hydration.domain.HydrationError
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate

/**
 * Adds or subtracts daily water intake while respecting `WaterLog.amountMl > 0` and preserving
 * read-only external Health Connect hydration entries.
 */
@OptIn(ExperimentalUuidApi::class)
class AdjustWaterIntakeUseCase(
    private val waterRepository: WaterRepository,
    private val clock: Clock = Clock.System,
    private val uuidGenerator: () -> String = { Uuid.random().toString() },
    private val healthConnectSyncGateway: HealthConnectSyncGateway? = null,
) {
    /** Inserts a new positive [WaterLog] entry for [date]. */
    suspend fun addWater(date: LocalDate, amountMl: Int): OperationResult<Unit, HydrationError> {
        if (amountMl <= 0) {
            return OperationResult.Error(HydrationError.INVALID_INPUT)
        }
        val now = clock.now().toEpochMilliseconds()
        val log = WaterLog(
            uuid = uuidGenerator(),
            localDate = date,
            amountMl = amountMl,
            loggedAtEpochMs = now,
            updatedAtEpochMs = now,
        )
        val result = waterRepository.upsertWaterLog(log)
        if (result is OperationResult.Success) {
            healthConnectSyncGateway?.onWaterSaved(log)
        }
        return result
    }

    /**
     * Subtracts up to [amountMl] from the most recent editable (`isReadOnly == false`) entries in
     * [currentLogs] for [date], deleting depleted logs and updating partially reduced ones.
     */
    suspend fun subtractWater(
        date: LocalDate,
        amountMl: Int,
        currentLogs: List<WaterLog>,
    ): OperationResult<Int, HydrationError> {
        if (amountMl <= 0) {
            return OperationResult.Error(HydrationError.INVALID_INPUT)
        }
        val editableLogs = currentLogs
            .filter { it.localDate == date && !it.isReadOnly && it.amountMl > 0 }
            .sortedByDescending { it.loggedAtEpochMs }

        if (editableLogs.isEmpty()) {
            return OperationResult.Success(0)
        }

        val now = clock.now().toEpochMilliseconds()
        var remaining = amountMl
        var totalRemoved = 0

        for (log in editableLogs) {
            if (remaining <= 0) break
            if (log.amountMl <= remaining) {
                when (val result = waterRepository.deleteWaterLog(log.uuid)) {
                    is OperationResult.Error -> return OperationResult.Error(result.error)
                    is OperationResult.Success -> {
                        healthConnectSyncGateway?.onWaterDeleted(log.uuid)
                        remaining -= log.amountMl
                        totalRemoved += log.amountMl
                    }
                }
            } else {
                val updated = log.copy(
                    amountMl = log.amountMl - remaining,
                    updatedAtEpochMs = now,
                )
                when (val result = waterRepository.upsertWaterLog(updated)) {
                    is OperationResult.Error -> return OperationResult.Error(result.error)
                    is OperationResult.Success -> {
                        healthConnectSyncGateway?.onWaterSaved(updated)
                        totalRemoved += remaining
                        remaining = 0
                    }
                }
            }
        }

        return OperationResult.Success(totalRemoved)
    }
}
