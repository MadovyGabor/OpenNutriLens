package com.mgdevlab.opennutrilens.features.barcode.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import kotlin.time.Clock

/**
 * Validates and persists a user-reviewed or manually entered barcode product as an override,
 * then cleans up temporary session photos that are not kept as the saved product thumbnail.
 */
class SaveBarcodeProductUseCase(
    private val barcodeCacheRepository: BarcodeCacheRepository,
    private val mealPhotoStorage: MealPhotoStorage,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(
        barcode: String,
        productName: String,
        brand: String?,
        unit: ProductUnit,
        caloriesPer100g: Double,
        proteinPer100g: Double,
        carbsPer100g: Double,
        fatPer100g: Double,
        servingWeightG: Double?,
        packageWeightG: Double?,
        source: BarcodeSource,
        imageUrl: String?,
        localImagePath: String?,
        existingCachedAtEpochMs: Long? = null,
        customPortions: List<BarcodeCustomPortion> = emptyList(),
        tempPathsToCleanup: Set<String> = emptySet(),
    ): OperationResult<CachedProduct, BarcodeCacheError> {
        val cleanBarcode = barcode.trim()
        val cleanName = productName.trim()
        val cleanBrand = brand?.trim()?.ifEmpty { null }
        val cleanImageUrl = imageUrl?.trim()?.ifEmpty { null }
        val cleanLocalPath = localImagePath?.trim()?.ifEmpty { null }

        if (cleanBarcode.isEmpty() || cleanName.isEmpty()) {
            return OperationResult.Error(BarcodeCacheError.INVALID_INPUT)
        }
        if (
            !caloriesPer100g.isValidNonNegative() ||
            !proteinPer100g.isValidNonNegative() ||
            !carbsPer100g.isValidNonNegative() ||
            !fatPer100g.isValidNonNegative()
        ) {
            return OperationResult.Error(BarcodeCacheError.INVALID_INPUT)
        }
        if (servingWeightG != null && (!servingWeightG.isFinite() || servingWeightG <= 0.0)) {
            return OperationResult.Error(BarcodeCacheError.INVALID_INPUT)
        }
        if (packageWeightG != null && (!packageWeightG.isFinite() || packageWeightG <= 0.0)) {
            return OperationResult.Error(BarcodeCacheError.INVALID_INPUT)
        }

        val validPortions = customPortions.mapNotNull { portion ->
            val label = portion.label.trim()
            if (label.isEmpty() || !portion.grams.isFinite() || portion.grams <= 0.0) {
                null
            } else {
                portion.copy(label = label)
            }
        }

        val now = clock.now().toEpochMilliseconds()
        val product = CachedProduct(
            barcode = cleanBarcode,
            productName = cleanName,
            brand = cleanBrand,
            caloriesPer100g = caloriesPer100g,
            proteinPer100g = proteinPer100g,
            carbsPer100g = carbsPer100g,
            fatPer100g = fatPer100g,
            servingWeightG = servingWeightG,
            packageWeightG = packageWeightG,
            source = source,
            isUserOverride = true,
            cachedAtEpochMs = existingCachedAtEpochMs ?: now,
            updatedAtEpochMs = now,
            imageUrl = cleanImageUrl,
            localImagePath = cleanLocalPath,
            unit = unit,
            customPortions = validPortions,
        )

        return when (val result = barcodeCacheRepository.save(product, forceOverwrite = true)) {
            is OperationResult.Success -> {
                tempPathsToCleanup
                    .filter { it.isNotBlank() && it != cleanLocalPath }
                    .forEach { mealPhotoStorage.deleteIfExists(it) }
                OperationResult.Success(product)
            }
            is OperationResult.Error -> OperationResult.Error(result.error)
        }
    }

    private fun Double.isValidNonNegative(): Boolean = isFinite() && this >= 0.0
}
