package com.mgdevlab.opennutrilens.features.wear.domain

import kotlinx.datetime.LocalDate

/**
 * Persistence contract for crash-safe idempotency of Watch → Phone water deltas.
 */
interface WearAppliedDeltaRepository {
    suspend fun isApplied(requestId: String): Boolean
    suspend fun markApplied(
        requestId: String,
        localDate: LocalDate,
        deltaMl: Int,
        appliedAtEpochMs: Long,
    )
    suspend fun pruneOlderThan(cutoffEpochMs: Long)
}
