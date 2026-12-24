package com.mgdevlab.opennutrilens.features.wear.data

import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.features.wear.domain.WearAppliedDeltaRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/**
 * SQLDelight-backed idempotency store preventing duplicate Watch → Phone water deltas.
 */
class LocalWearAppliedDeltaRepository(
    private val database: OpenNutriLensDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : WearAppliedDeltaRepository {

    private val queries = database.wearAppliedDeltasQueries

    override suspend fun isApplied(requestId: String): Boolean = withContext(ioDispatcher) {
        queries.existsByRequestId(requestId).executeAsOne()
    }

    override suspend fun markApplied(
        requestId: String,
        localDate: LocalDate,
        deltaMl: Int,
        appliedAtEpochMs: Long,
    ): Unit = withContext(ioDispatcher) {
        queries.insertAppliedDelta(
            request_id = requestId,
            local_date = localDate.toString(),
            delta_ml = deltaMl.toLong(),
            applied_at_epoch_ms = appliedAtEpochMs,
        )
    }

    override suspend fun pruneOlderThan(cutoffEpochMs: Long): Unit = withContext(ioDispatcher) {
        queries.pruneOlderThan(cutoffEpochMs)
    }
}
