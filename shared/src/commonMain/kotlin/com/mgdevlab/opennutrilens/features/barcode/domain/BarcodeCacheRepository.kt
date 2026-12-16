package com.mgdevlab.opennutrilens.features.barcode.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult

/**
 * Repository contract for locally cached barcode nutrition data.
 */
interface BarcodeCacheRepository {
    /** Returns the cached [CachedProduct] for [barcode], or `null` if not cached. */
    suspend fun getByBarcode(barcode: String): OperationResult<CachedProduct?, BarcodeCacheError>

    /** Returns all cached products ordered newest-first by `updatedAtEpochMs`. */
    suspend fun getAll(): OperationResult<List<CachedProduct>, BarcodeCacheError>

    /**
     * Persists [product]. When an existing entry has `isUserOverride = true`, a non-override
     * [product] will not overwrite it unless [forceOverwrite] is `true`.
     *
     * @return `true` if persisted, `false` if skipped to preserve a user override.
     */
    suspend fun save(
        product: CachedProduct,
        forceOverwrite: Boolean = false,
    ): OperationResult<Boolean, BarcodeCacheError>

    /** Deletes the cached entry for [barcode]. */
    suspend fun deleteByBarcode(barcode: String): OperationResult<Unit, BarcodeCacheError>

    /** Deletes all cached barcode entries. */
    suspend fun clearAll(): OperationResult<Unit, BarcodeCacheError>
}
