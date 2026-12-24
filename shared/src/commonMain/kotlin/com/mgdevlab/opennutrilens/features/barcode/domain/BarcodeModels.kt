package com.mgdevlab.opennutrilens.features.barcode.domain

import com.mgdevlab.opennutrilens.core.domain.error.Error

/** Origin of a locally cached barcode nutrition entry. */
enum class BarcodeSource {
    OPEN_FOOD_FACTS,
    AI_LABEL,
    MANUAL,
}

/** Measurement base unit for a packaged product's per-100 nutrition values. */
enum class ProductUnit {
    G,
    ML,
}

/**
 * Cached product nutrition profile per 100g/100ml with optional serving/package weights.
 */
data class CachedProduct(
    val barcode: String,
    val productName: String,
    val brand: String? = null,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val servingWeightG: Double? = null,
    val packageWeightG: Double? = null,
    val source: BarcodeSource,
    val isUserOverride: Boolean = false,
    val cachedAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val imageUrl: String? = null,
    val localImagePath: String? = null,
    val unit: ProductUnit = ProductUnit.G,
) {
    val isLiquid: Boolean get() = unit == ProductUnit.ML
}

/** Typed domain errors for [BarcodeCacheRepository] operations. */
enum class BarcodeCacheError : Error {
    READ_FAILED,
    WRITE_FAILED,
    INVALID_INPUT,
}

/** Typed domain errors returned by Open Food Facts API lookups and searches. */
sealed interface OpenFoodFactsError : Error {
    data object NotFound : OpenFoodFactsError
    data object IncompleteNutrition : OpenFoodFactsError
    data object OfflineOrNetwork : OpenFoodFactsError
    data object Timeout : OpenFoodFactsError
    data object RateLimited : OpenFoodFactsError
    data object MalformedResponse : OpenFoodFactsError
    data class ServerError(val statusCode: Int) : OpenFoodFactsError
}

/** Result of a cache-first barcode lookup. */
sealed interface BarcodeLookupOutcome {
    data class Found(
        val product: CachedProduct,
        val fromLocalCache: Boolean,
    ) : BarcodeLookupOutcome

    data class NotFound(val barcode: String) : BarcodeLookupOutcome

    data class NetworkError(
        val barcode: String,
        val error: OpenFoodFactsError,
    ) : BarcodeLookupOutcome
}

/** Structured extraction result from the front packaging photo (Step 1). */
data class FrontPhotoExtraction(
    val productName: String? = null,
    val brand: String? = null,
    val packageWeightG: Double? = null,
    val unit: ProductUnit? = null,
)

/** Structured extraction result from the nutrition facts label photo (Step 2). */
data class NutritionLabelExtraction(
    val caloriesPer100g: Double? = null,
    val proteinPer100g: Double? = null,
    val carbsPer100g: Double? = null,
    val fatPer100g: Double? = null,
    val servingWeightG: Double? = null,
    val packageWeightG: Double? = null,
    val unit: ProductUnit? = null,
)

/** Merged product draft used to prefill the barcode product editor form. */
data class MergedProductDraft(
    val productName: String = "",
    val brand: String = "",
    val unit: ProductUnit = ProductUnit.G,
    val caloriesPer100g: Double? = null,
    val proteinPer100g: Double? = null,
    val carbsPer100g: Double? = null,
    val fatPer100g: Double? = null,
    val servingWeightG: Double? = null,
    val packageWeightG: Double? = null,
)

/** Typed domain errors returned by Gemini Lite barcode label OCR. */
sealed interface BarcodeAiError : Error {
    data object MissingApiKey : BarcodeAiError
    data object InvalidApiKey : BarcodeAiError
    data object RateLimited : BarcodeAiError
    data object OfflineOrNetwork : BarcodeAiError
    data object Timeout : BarcodeAiError
    data object MalformedResponse : BarcodeAiError
    data object PhotoReadFailed : BarcodeAiError
    data class ServerError(val statusCode: Int) : BarcodeAiError
}
