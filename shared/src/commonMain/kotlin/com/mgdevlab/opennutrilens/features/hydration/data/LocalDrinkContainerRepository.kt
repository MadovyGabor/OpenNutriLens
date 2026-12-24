package com.mgdevlab.opennutrilens.features.hydration.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.mgdevlab.opennutrilens.core.database.Drink_containers
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.hydration.domain.DefaultDrinkContainerPreset
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainer
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainerRepository
import com.mgdevlab.opennutrilens.features.hydration.domain.HydrationError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

/**
 * SQLDelight-backed [DrinkContainerRepository] storing shared phone/watch drink containers.
 */
class LocalDrinkContainerRepository(
    private val database: OpenNutriLensDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : DrinkContainerRepository {

    private val queries = database.drinkContainersQueries

    override fun observeContainers(): Flow<List<DrinkContainer>> =
        queries.selectAll()
            .asFlow()
            .mapToList(ioDispatcher)
            .onStart { ensureSeededInternal() }
            .map { rows ->
                if (rows.isEmpty()) {
                    DrinkContainer.DEFAULT_DRINK_CONTAINERS
                } else {
                    rows.map { it.toDomain() }
                }
            }
            .distinctUntilChanged()

    override suspend fun getContainers(): OperationResult<List<DrinkContainer>, HydrationError> =
        withContext(ioDispatcher) {
            try {
                ensureSeededInternal()
                OperationResult.Success(queries.selectAll().executeAsList().map { it.toDomain() })
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(HydrationError.READ_FAILED)
            }
        }

    override suspend fun upsertContainer(
        container: DrinkContainer,
    ): OperationResult<Unit, HydrationError> = withContext(ioDispatcher) {
        try {
            queries.upsertContainer(
                id = container.id,
                name = container.name,
                amount_ml = container.amountMl.toLong(),
                sort_order = container.sortOrder.toLong(),
                preset_key = container.presetKey?.name,
                updated_at_epoch_ms = container.updatedAtEpochMs,
            )
            OperationResult.Success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            OperationResult.Error(HydrationError.WRITE_FAILED)
        }
    }

    override suspend fun deleteContainer(id: String): OperationResult<Unit, HydrationError> =
        withContext(ioDispatcher) {
            try {
                val count = queries.countAll().executeAsOne()
                if (count <= 1L) {
                    return@withContext OperationResult.Error(HydrationError.CANNOT_DELETE_LAST_CONTAINER)
                }
                queries.deleteById(id)
                OperationResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(HydrationError.WRITE_FAILED)
            }
        }

    override suspend fun resetToDefaults(): OperationResult<Unit, HydrationError> =
        withContext(ioDispatcher) {
            try {
                queries.transaction {
                    queries.deleteAll()
                    seedDefaultsLocked()
                }
                OperationResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(HydrationError.WRITE_FAILED)
            }
        }

    private suspend fun ensureSeededInternal() {
        withContext(ioDispatcher) {
            try {
                queries.transaction {
                    if (queries.countAll().executeAsOne() == 0L) {
                        seedDefaultsLocked()
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Observation falls back to DEFAULT_DRINK_CONTAINERS cleanly
            }
        }
    }

    private fun seedDefaultsLocked() {
        DrinkContainer.DEFAULT_DRINK_CONTAINERS.forEach { preset ->
            queries.upsertContainer(
                id = preset.id,
                name = preset.name,
                amount_ml = preset.amountMl.toLong(),
                sort_order = preset.sortOrder.toLong(),
                preset_key = preset.presetKey?.name,
                updated_at_epoch_ms = preset.updatedAtEpochMs,
            )
        }
    }

    private fun Drink_containers.toDomain(): DrinkContainer = DrinkContainer(
        id = id,
        name = name,
        amountMl = amount_ml.toInt(),
        sortOrder = sort_order.toInt(),
        presetKey = DefaultDrinkContainerPreset.fromKey(preset_key),
        updatedAtEpochMs = updated_at_epoch_ms,
    )
}
