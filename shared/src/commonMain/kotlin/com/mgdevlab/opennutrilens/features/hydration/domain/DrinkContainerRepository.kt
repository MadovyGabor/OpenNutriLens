package com.mgdevlab.opennutrilens.features.hydration.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for managing reusable drink containers shared across phone and watch.
 */
interface DrinkContainerRepository {
    /** Emits ordered drink containers whenever they change, seeding defaults if empty. */
    fun observeContainers(): Flow<List<DrinkContainer>>

    /** Reads the current ordered drink containers. */
    suspend fun getContainers(): OperationResult<List<DrinkContainer>, HydrationError>

    /** Inserts or updates a [container]. */
    suspend fun upsertContainer(container: DrinkContainer): OperationResult<Unit, HydrationError>

    /** Deletes a container by [id], failing with [HydrationError.CANNOT_DELETE_LAST_CONTAINER] if only one remains. */
    suspend fun deleteContainer(id: String): OperationResult<Unit, HydrationError>

    /** Restores the 4 default localized drink container presets. */
    suspend fun resetToDefaults(): OperationResult<Unit, HydrationError>
}
