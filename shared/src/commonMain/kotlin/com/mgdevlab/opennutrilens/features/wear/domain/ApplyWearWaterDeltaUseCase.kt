package com.mgdevlab.opennutrilens.features.wear.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.features.dashboard.domain.AdjustWaterIntakeUseCase
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainerRepository
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import kotlin.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

sealed interface ApplyWearDeltaResult {
    data object Applied : ApplyWearDeltaResult
    data object AlreadyApplied : ApplyWearDeltaResult
    data class Failed(val error: WearSyncError) : ApplyWearDeltaResult
}

/**
 * Applies an incoming watch water delta idempotently, preserving `localDate` across midnight and
 * respecting read-only Health Connect hydration entries via [AdjustWaterIntakeUseCase].
 */
class ApplyWearWaterDeltaUseCase(
    private val adjustWaterIntakeUseCase: AdjustWaterIntakeUseCase,
    private val waterRepository: WaterRepository,
    private val drinkContainerRepository: DrinkContainerRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val wearAppliedDeltaRepository: WearAppliedDeltaRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(payload: WearWaterDeltaPayload): ApplyWearDeltaResult {
        if (payload.requestId.isBlank()) {
            return ApplyWearDeltaResult.Failed(WearSyncError.INVALID_PAYLOAD)
        }
        val date = try {
            LocalDate.parse(payload.localDate)
        } catch (_: Exception) {
            return ApplyWearDeltaResult.Failed(WearSyncError.INVALID_PAYLOAD)
        }

        if (wearAppliedDeltaRepository.isApplied(payload.requestId)) {
            return ApplyWearDeltaResult.AlreadyApplied
        }

        when {
            payload.deltaMl > 0 -> {
                val result = adjustWaterIntakeUseCase.addWater(date, payload.deltaMl)
                if (result is OperationResult.Error) {
                    return ApplyWearDeltaResult.Failed(WearSyncError.SEND_FAILED)
                }
            }
            payload.deltaMl < 0 -> {
                val currentLogs = waterRepository.observeWaterLogsForDate(date).first()
                val result = adjustWaterIntakeUseCase.subtractWater(date, -payload.deltaMl, currentLogs)
                if (result is OperationResult.Error) {
                    return ApplyWearDeltaResult.Failed(WearSyncError.SEND_FAILED)
                }
            }
            else -> {
                // Container selection update only
            }
        }

        if (payload.selectedContainerId.isNotBlank()) {
            val containersResult = drinkContainerRepository.getContainers()
            if (containersResult is OperationResult.Success &&
                containersResult.data.any { it.id == payload.selectedContainerId }
            ) {
                appPreferencesRepository.setLastSelectedContainerId(payload.selectedContainerId)
            }
        }

        val nowEpochMs = clock.now().toEpochMilliseconds()
        wearAppliedDeltaRepository.markApplied(
            requestId = payload.requestId,
            localDate = date,
            deltaMl = payload.deltaMl,
            appliedAtEpochMs = nowEpochMs,
        )
        wearAppliedDeltaRepository.pruneOlderThan(nowEpochMs - RETENTION_MS)

        return ApplyWearDeltaResult.Applied
    }

    private companion object {
        const val RETENTION_MS: Long = 30L * 24L * 60L * 60L * 1000L
    }
}
