package com.mgdevlab.opennutrilens.features.healthconnect.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.platform.HcHydrationRecord
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/**
 * Reconciles external-app Health Connect `HydrationRecord`s against local read-only rows
 * in `[startDate, endDate]`. Own-package and editable local water logs are never touched.
 */
class ReconcileExternalHydrationUseCase(
    private val waterRepository: WaterRepository,
    private val recordMapper: HealthConnectRecordMapper,
) {
    suspend operator fun invoke(
        startDate: LocalDate,
        endDate: LocalDate,
        records: List<HcHydrationRecord>,
        ownPackageName: String,
        timeZone: TimeZone,
    ): OperationResult<Unit, HealthConnectSyncError> {
        val existingResult = waterRepository.getExternalHealthConnectWaterLogsInRange(startDate, endDate)
        val existingByRecordId = when (existingResult) {
            is OperationResult.Success -> existingResult.data
                .mapNotNull { log -> log.healthConnectRecordId?.let { it to log } }
                .toMap()
            is OperationResult.Error -> return OperationResult.Error(HealthConnectSyncError.READ_FAILED)
        }

        val validExternal = records.mapNotNull { record ->
            if (record.sourcePackageName == ownPackageName) return@mapNotNull null
            val recordId = record.recordId?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val amountMl = record.volumeMl.roundToInt()
            if (amountMl <= 0) return@mapNotNull null
            val localDate = recordMapper.resolveLocalDate(
                epochMs = record.startEpochMs,
                zoneOffsetSeconds = record.zoneOffsetSeconds,
                fallbackTimeZone = timeZone,
            )
            if (localDate < startDate || localDate > endDate) return@mapNotNull null
            Triple(recordId, localDate, record to amountMl)
        }

        val incomingIds = validExternal.map { it.first }.toSet()

        for ((recordId, localDate, pair) in validExternal) {
            val (record, amountMl) = pair
            val existing = existingByRecordId[recordId]
            val sourceLabel = recordMapper.resolveSourceLabel(
                sourceAppLabel = record.sourceAppLabel,
                sourcePackageName = record.sourcePackageName,
            )
            val mapped = WaterLog(
                uuid = existing?.uuid ?: recordMapper.externalWaterUuid(recordId),
                localDate = localDate,
                amountMl = amountMl,
                healthConnectRecordId = recordId,
                externalSourceApp = sourceLabel,
                isReadOnly = true,
                loggedAtEpochMs = record.startEpochMs,
                updatedAtEpochMs = maxOf(record.lastModifiedEpochMs, record.startEpochMs),
            )
            if (existing == null || hasChanged(existing, mapped)) {
                waterRepository.upsertWaterLog(mapped)
            }
        }

        for ((recordId, staleLog) in existingByRecordId) {
            if (recordId !in incomingIds) {
                waterRepository.deleteWaterLog(staleLog.uuid)
            }
        }

        return OperationResult.Success(Unit)
    }

    private fun hasChanged(existing: WaterLog, incoming: WaterLog): Boolean =
        existing.localDate != incoming.localDate ||
            existing.amountMl != incoming.amountMl ||
            existing.externalSourceApp != incoming.externalSourceApp ||
            existing.loggedAtEpochMs != incoming.loggedAtEpochMs ||
            existing.updatedAtEpochMs != incoming.updatedAtEpochMs
}
