package com.mgdevlab.opennutrilens.features.hydration.domain

import com.mgdevlab.opennutrilens.core.domain.error.Error
import kotlinx.datetime.LocalDate

/**
 * Persisted water intake entry for a specific [localDate].
 */
data class WaterLog(
    val uuid: String,
    val localDate: LocalDate,
    val amountMl: Int,
    val healthConnectRecordId: String? = null,
    val externalSourceApp: String? = null,
    val isReadOnly: Boolean = false,
    val loggedAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

/** Typed domain errors for [WaterRepository] and [DrinkContainerRepository] operations. */
enum class HydrationError : Error {
    READ_FAILED,
    WRITE_FAILED,
    INVALID_INPUT,
    CANNOT_DELETE_LAST_CONTAINER,
    LIMIT_REACHED,
}
