package com.mgdevlab.opennutrilens.features.barcode.domain

import com.mgdevlab.opennutrilens.core.domain.error.Error

/** Origin of a locally cached barcode nutrition entry. */
enum class BarcodeSource {
    OPEN_FOOD_FACTS,
    AI_LABEL,
    MANUAL,
}

/**
 * Cached product nutrition profile per 100g with optional serving/package weights.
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
)

/** Typed domain errors for [BarcodeCacheRepository] operations. */
enum class BarcodeCacheError : Error {
    READ_FAILED,
    WRITE_FAILED,
    INVALID_INPUT,
}
