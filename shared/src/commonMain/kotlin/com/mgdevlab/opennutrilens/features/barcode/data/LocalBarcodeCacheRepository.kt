package com.mgdevlab.opennutrilens.features.barcode.data

import com.mgdevlab.opennutrilens.core.database.Cached_barcodes
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCustomPortion
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeSource
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.barcode.domain.ProductUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/**
 * SQLDelight-backed [BarcodeCacheRepository] storing products in `cached_barcodes`,
 * protecting user overrides from silent background overwrites, and cleaning up superseded
 * local product thumbnails when [mealPhotoStorage] is provided.
 */
class LocalBarcodeCacheRepository(
    private val database: OpenNutriLensDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val mealPhotoStorage: MealPhotoStorage? = null,
) : BarcodeCacheRepository {

    private val queries = database.cachedBarcodesQueries
    private val portionQueries = database.barcodePortionsQueries

    override suspend fun getByBarcode(
        barcode: String,
    ): OperationResult<CachedProduct?, BarcodeCacheError> = runRead {
        val row = queries.selectByBarcode(barcode).executeAsOneOrNull() ?: return@runRead null
        val portions = portionQueries.selectByBarcode(barcode).executeAsList().map { p ->
            BarcodeCustomPortion(
                id = p.uuid,
                label = p.label,
                grams = p.grams,
                isAiSuggested = p.is_ai_suggested != 0L,
            )
        }
        row.toDomain(portions)
    }

    override suspend fun getAll(): OperationResult<List<CachedProduct>, BarcodeCacheError> = runRead {
        val portionsByBarcode = portionQueries.selectAll().executeAsList()
            .groupBy { it.barcode }
            .mapValues { (_, list) ->
                list.map { p ->
                    BarcodeCustomPortion(
                        id = p.uuid,
                        label = p.label,
                        grams = p.grams,
                        isAiSuggested = p.is_ai_suggested != 0L,
                    )
                }
            }
        queries.selectAll().executeAsList().map { row ->
            row.toDomain(portionsByBarcode[row.barcode].orEmpty())
        }
    }

    override suspend fun save(
        product: CachedProduct,
        forceOverwrite: Boolean,
    ): OperationResult<Boolean, BarcodeCacheError> {
        if (!isValidProduct(product)) {
            return OperationResult.Error(BarcodeCacheError.INVALID_INPUT)
        }
        return withContext(ioDispatcher) {
            try {
                var replacedOldLocalPath: String? = null
                val saved = database.transactionWithResult {
                    val existing = queries.selectByBarcode(product.barcode).executeAsOneOrNull()
                    if (
                        existing != null &&
                        existing.is_user_override != 0L &&
                        !product.isUserOverride &&
                        !forceOverwrite
                    ) {
                        false
                    } else {
                        val oldPath = existing?.local_image_path?.trim()?.ifEmpty { null }
                        val newPath = product.localImagePath?.trim()?.ifEmpty { null }
                        if (oldPath != null && oldPath != newPath) {
                            replacedOldLocalPath = oldPath
                        }
                        queries.upsertBarcode(
                            barcode = product.barcode,
                            product_name = product.productName,
                            brand = product.brand,
                            calories_per_100g = product.caloriesPer100g,
                            protein_per_100g = product.proteinPer100g,
                            carbs_per_100g = product.carbsPer100g,
                            fat_per_100g = product.fatPer100g,
                            serving_weight_g = product.servingWeightG,
                            package_weight_g = product.packageWeightG,
                            source = product.source.name,
                            is_user_override = if (product.isUserOverride) 1L else 0L,
                            cached_at_epoch_ms = product.cachedAtEpochMs,
                            updated_at_epoch_ms = product.updatedAtEpochMs,
                            image_url = product.imageUrl,
                            local_image_path = newPath,
                            unit = product.unit.name,
                        )
                        portionQueries.deleteByBarcode(product.barcode)
                        product.customPortions.forEachIndexed { index, portion ->
                            if (portion.label.isNotBlank() && portion.grams.isFinite() && portion.grams > 0.0) {
                                portionQueries.insertPortion(
                                    uuid = portion.id.ifBlank { "${product.barcode}_p_$index" },
                                    barcode = product.barcode,
                                    label = portion.label.trim(),
                                    grams = portion.grams,
                                    sort_order = index.toLong(),
                                    is_ai_suggested = if (portion.isAiSuggested) 1L else 0L,
                                )
                            }
                        }
                        true
                    }
                }
                if (saved && replacedOldLocalPath != null) {
                    mealPhotoStorage?.deleteIfExists(replacedOldLocalPath!!)
                }
                OperationResult.Success(saved)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(BarcodeCacheError.WRITE_FAILED)
            }
        }
    }

    override suspend fun deleteByBarcode(barcode: String): OperationResult<Unit, BarcodeCacheError> =
        withContext(ioDispatcher) {
            try {
                val oldPath = queries.selectByBarcode(barcode).executeAsOneOrNull()
                    ?.local_image_path
                    ?.trim()
                    ?.ifEmpty { null }
                queries.deleteByBarcode(barcode)
                if (oldPath != null) {
                    mealPhotoStorage?.deleteIfExists(oldPath)
                }
                OperationResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(BarcodeCacheError.WRITE_FAILED)
            }
        }

    override suspend fun clearAll(): OperationResult<Unit, BarcodeCacheError> =
        withContext(ioDispatcher) {
            try {
                val oldPaths = queries.selectAll().executeAsList()
                    .mapNotNull { it.local_image_path?.trim()?.ifEmpty { null } }
                    .distinct()
                queries.deleteAll()
                oldPaths.forEach { mealPhotoStorage?.deleteIfExists(it) }
                OperationResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(BarcodeCacheError.WRITE_FAILED)
            }
        }

    private fun isValidProduct(product: CachedProduct): Boolean {
        if (product.barcode.isBlank() || product.productName.isBlank()) return false
        if (
            product.caloriesPer100g < 0.0 ||
            product.proteinPer100g < 0.0 ||
            product.carbsPer100g < 0.0 ||
            product.fatPer100g < 0.0
        ) {
            return false
        }
        val serving = product.servingWeightG
        val pkg = product.packageWeightG
        return (serving == null || serving > 0.0) && (pkg == null || pkg > 0.0)
    }

    private suspend fun <T> runRead(block: () -> T): OperationResult<T, BarcodeCacheError> =
        withContext(ioDispatcher) {
            try {
                OperationResult.Success(block())
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(BarcodeCacheError.READ_FAILED)
            }
        }

    private fun Cached_barcodes.toDomain(
        portions: List<BarcodeCustomPortion> = emptyList(),
    ): CachedProduct = CachedProduct(
        barcode = barcode,
        productName = product_name,
        brand = brand,
        caloriesPer100g = calories_per_100g,
        proteinPer100g = protein_per_100g,
        carbsPer100g = carbs_per_100g,
        fatPer100g = fat_per_100g,
        servingWeightG = serving_weight_g,
        packageWeightG = package_weight_g,
        source = enumValueOrDefault(source, BarcodeSource.OPEN_FOOD_FACTS),
        isUserOverride = is_user_override != 0L,
        cachedAtEpochMs = cached_at_epoch_ms,
        updatedAtEpochMs = updated_at_epoch_ms,
        imageUrl = image_url,
        localImagePath = local_image_path,
        unit = enumValueOrDefault(unit, ProductUnit.G),
        customPortions = portions,
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: default
}
