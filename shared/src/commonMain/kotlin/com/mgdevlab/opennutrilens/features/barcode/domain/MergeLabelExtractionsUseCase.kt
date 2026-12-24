package com.mgdevlab.opennutrilens.features.barcode.domain

/**
 * Pure Kotlin deterministic merger combining front packaging and nutrition table OCR results
 * (with optional fallback to an existing [CachedProduct] when editing/re-scanning).
 */
class MergeLabelExtractionsUseCase {
    fun merge(
        front: FrontPhotoExtraction?,
        nutrition: NutritionLabelExtraction?,
        existing: CachedProduct? = null,
    ): MergedProductDraft {
        val productName = front?.productName?.trim()?.ifEmpty { null }
            ?: existing?.productName.orEmpty()
        val brand = front?.brand?.trim()?.ifEmpty { null }
            ?: existing?.brand.orEmpty()
        // Nutrition label's "per 100 ml" is authoritative over front packaging guesses.
        val unit = nutrition?.unit ?: front?.unit ?: existing?.unit ?: ProductUnit.G
        val packageWeightG = front?.packageWeightG?.takeIf { it.isFinite() && it > 0.0 }
            ?: nutrition?.packageWeightG?.takeIf { it.isFinite() && it > 0.0 }
            ?: existing?.packageWeightG
        val servingWeightG = nutrition?.servingWeightG?.takeIf { it.isFinite() && it > 0.0 }
            ?: existing?.servingWeightG

        return MergedProductDraft(
            productName = productName,
            brand = brand,
            unit = unit,
            caloriesPer100g = nutrition?.caloriesPer100g ?: existing?.caloriesPer100g,
            proteinPer100g = nutrition?.proteinPer100g ?: existing?.proteinPer100g,
            carbsPer100g = nutrition?.carbsPer100g ?: existing?.carbsPer100g,
            fatPer100g = nutrition?.fatPer100g ?: existing?.fatPer100g,
            servingWeightG = servingWeightG,
            packageWeightG = packageWeightG,
        )
    }
}
