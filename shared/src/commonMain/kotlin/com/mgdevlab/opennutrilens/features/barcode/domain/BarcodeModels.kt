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

/** Custom named portion defined by the user or AI for a cached barcode product (e.g., "Small serving"). */
data class BarcodeCustomPortion(
    val id: String,
    val label: String,
    val grams: Double,
    val isAiSuggested: Boolean = false,
) {
    companion object {
        const val WHOLE_PACKAGE_ID: String = "__whole_package__"
        const val SERVING_DEFAULT_ID: String = "__serving_default__"
    }
}

/** Returns the localized default whole-package portion label for [languageTag]. */
fun localizedWholePackageLabel(languageTag: String): String =
    when (languageTag.lowercase().substringBefore('-')) {
        "hu" -> "Teljes csomag"
        "sk" -> "Celé balenie"
        else -> "Whole package"
    }

/** Returns the localized default single-serving portion label for [languageTag]. */
fun localizedServingLabel(languageTag: String): String =
    when (languageTag.lowercase().substringBefore('-')) {
        "hu" -> "1 adag"
        "sk" -> "1 porcia"
        else -> "1 serving"
    }

/** Optional portion suggestion parsed from packaging/nutrition label by Gemini Lite (0 extra calls). */
data class AiPortionSuggestion(
    val label: String,
    val grams: Double,
)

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
    val customPortions: List<BarcodeCustomPortion> = emptyList(),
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
    val suggestedPortions: List<AiPortionSuggestion> = emptyList(),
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
    val suggestedPortions: List<AiPortionSuggestion> = emptyList(),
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
    val customPortions: List<BarcodeCustomPortion> = emptyList(),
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
