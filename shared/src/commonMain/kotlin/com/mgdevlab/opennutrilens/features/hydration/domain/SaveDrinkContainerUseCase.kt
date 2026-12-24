package com.mgdevlab.opennutrilens.features.hydration.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.DEFAULT_DRINK_CONTAINER_ID
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.first

/**
 * Validates and persists custom drink containers, active container selection, deletion guards, and
 * preset resets.
 */
@OptIn(ExperimentalUuidApi::class)
class SaveDrinkContainerUseCase(
    private val containerRepository: DrinkContainerRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val clock: Clock = Clock.System,
    private val uuidGenerator: () -> String = { Uuid.random().toString() },
) {
    suspend fun save(
        existing: DrinkContainer? = null,
        rawName: String,
        amountMl: Int,
        setAsSelected: Boolean = false,
    ): OperationResult<DrinkContainer, HydrationError> {
        val trimmedName = rawName.trim()
        if (amountMl !in DrinkContainer.MIN_CONTAINER_ML..DrinkContainer.MAX_CONTAINER_ML) {
            return OperationResult.Error(HydrationError.INVALID_INPUT)
        }
        if (trimmedName.length > DrinkContainer.MAX_CONTAINER_NAME_LENGTH) {
            return OperationResult.Error(HydrationError.INVALID_INPUT)
        }
        val keepsLocalizedDefault = existing?.presetKey != null && trimmedName.isEmpty()
        if (trimmedName.isEmpty() && !keepsLocalizedDefault) {
            return OperationResult.Error(HydrationError.INVALID_INPUT)
        }

        val currentContainers = when (val result = containerRepository.getContainers()) {
            is OperationResult.Success -> result.data
            is OperationResult.Error -> return OperationResult.Error(result.error)
        }

        if (existing == null && currentContainers.size >= DrinkContainer.MAX_CONTAINERS_COUNT) {
            return OperationResult.Error(HydrationError.LIMIT_REACHED)
        }

        val nextSortOrder = existing?.sortOrder
            ?: ((currentContainers.maxOfOrNull { it.sortOrder } ?: -1) + 1)

        val container = DrinkContainer(
            id = existing?.id ?: "container_${uuidGenerator()}",
            name = if (keepsLocalizedDefault) "" else trimmedName,
            amountMl = amountMl,
            sortOrder = nextSortOrder,
            presetKey = if (keepsLocalizedDefault) existing.presetKey else null,
            updatedAtEpochMs = clock.now().toEpochMilliseconds(),
        )

        return when (val upsertResult = containerRepository.upsertContainer(container)) {
            is OperationResult.Error -> OperationResult.Error(upsertResult.error)
            is OperationResult.Success -> {
                if (setAsSelected) {
                    appPreferencesRepository.setLastSelectedContainerId(container.id)
                }
                OperationResult.Success(container)
            }
        }
    }

    suspend fun delete(id: String): OperationResult<Unit, HydrationError> {
        val currentContainers = when (val result = containerRepository.getContainers()) {
            is OperationResult.Success -> result.data
            is OperationResult.Error -> return OperationResult.Error(result.error)
        }
        if (currentContainers.size <= 1) {
            return OperationResult.Error(HydrationError.CANNOT_DELETE_LAST_CONTAINER)
        }
        val exists = currentContainers.any { it.id == id }
        if (!exists) {
            return OperationResult.Error(HydrationError.INVALID_INPUT)
        }

        return when (val deleteResult = containerRepository.deleteContainer(id)) {
            is OperationResult.Error -> deleteResult
            is OperationResult.Success -> {
                val currentSelectedId = appPreferencesRepository.observePreferences().first().lastSelectedContainerId
                if (currentSelectedId == id) {
                    val fallback = currentContainers.firstOrNull { it.id != id }?.id ?: DEFAULT_DRINK_CONTAINER_ID
                    appPreferencesRepository.setLastSelectedContainerId(fallback)
                }
                OperationResult.Success(Unit)
            }
        }
    }

    suspend fun select(containerId: String): OperationResult<Unit, HydrationError> {
        val currentContainers = when (val result = containerRepository.getContainers()) {
            is OperationResult.Success -> result.data
            is OperationResult.Error -> return OperationResult.Error(result.error)
        }
        if (currentContainers.none { it.id == containerId }) {
            return OperationResult.Error(HydrationError.INVALID_INPUT)
        }
        appPreferencesRepository.setLastSelectedContainerId(containerId)
        return OperationResult.Success(Unit)
    }

    suspend fun resetToDefaults(): OperationResult<Unit, HydrationError> {
        return when (val result = containerRepository.resetToDefaults()) {
            is OperationResult.Error -> result
            is OperationResult.Success -> {
                appPreferencesRepository.setLastSelectedContainerId(DEFAULT_DRINK_CONTAINER_ID)
                OperationResult.Success(Unit)
            }
        }
    }
}
