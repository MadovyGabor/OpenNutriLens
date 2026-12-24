package com.mgdevlab.opennutrilens.features.barcode.domain

import kotlin.math.roundToInt

/**
 * Pure Kotlin deterministic merger combining front packaging and nutrition table OCR results
 * (with optional fallback to an existing [CachedProduct] when editing/re-scanning).
 *
 * Whole-package and serving portions plus AI-suggested portions are merged directly into
 * [MergedProductDraft.customPortions] so they appear inline-editable with zero extra taps.
 */
class MergeLabelExtractionsUseCase {
    fun merge(
        front: FrontPhotoExtraction?,
        nutrition: NutritionLabelExtraction?,
        existing: CachedProduct? = null,
        languageTag: String = "en",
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

        val mergedPortions = existing?.customPortions.orEmpty().toMutableList()

        // 1. Default whole-package portion (isAiSuggested = false)
        if (packageWeightG != null) {
            val wholePackageLabel = localizedWholePackageLabel(languageTag)
            val packageTenths = (packageWeightG * 10.0).roundToInt()
            val existingWholeIdx = mergedPortions.indexOfFirst {
                it.id == BarcodeCustomPortion.WHOLE_PACKAGE_ID
            }
            if (existingWholeIdx >= 0) {
                mergedPortions[existingWholeIdx] = mergedPortions[existingWholeIdx].copy(
                    grams = packageWeightG,
                )
            } else {
                val alreadyCovered = mergedPortions.any {
                    (it.grams * 10.0).roundToInt() == packageTenths ||
                        it.label.trim().equals(wholePackageLabel, ignoreCase = true)
                }
                if (!alreadyCovered) {
                    mergedPortions.add(
                        0,
                        BarcodeCustomPortion(
                            id = BarcodeCustomPortion.WHOLE_PACKAGE_ID,
                            label = wholePackageLabel,
                            grams = packageWeightG,
                            isAiSuggested = false,
                        ),
                    )
                }
            }
        }

        // 2. Serving portion (when known and distinct from packageWeightG)
        if (servingWeightG != null) {
            val servingLabel = localizedServingLabel(languageTag)
            val servingTenths = (servingWeightG * 10.0).roundToInt()
            val alreadyCovered = mergedPortions.any {
                it.id == BarcodeCustomPortion.SERVING_DEFAULT_ID ||
                    (it.grams * 10.0).roundToInt() == servingTenths ||
                    it.label.trim().equals(servingLabel, ignoreCase = true)
            }
            if (!alreadyCovered) {
                mergedPortions.add(
                    BarcodeCustomPortion(
                        id = BarcodeCustomPortion.SERVING_DEFAULT_ID,
                        label = servingLabel,
                        grams = servingWeightG,
                        isAiSuggested = nutrition?.servingWeightG != null,
                    ),
                )
            }
        }

        // 3. Auto-add AI suggestedPortions (isAiSuggested = true, capped at 4 new entries)
        val seenLabels = mergedPortions.map { it.label.trim().lowercase() }.toMutableSet()
        val seenTenths = mergedPortions.map { (it.grams * 10.0).roundToInt() }.toMutableSet()
        val candidates = nutrition?.suggestedPortions.orEmpty() + front?.suggestedPortions.orEmpty()
        var aiAddedCount = 0
        for (candidate in candidates) {
            val cleanLabel = candidate.label.trim()
            val grams = candidate.grams
            if (cleanLabel.isEmpty() || !grams.isFinite() || grams <= 0.0) continue
            val normalizedLabel = cleanLabel.lowercase()
            val roundedTenths = (grams * 10.0).roundToInt()
            if (normalizedLabel in seenLabels || roundedTenths in seenTenths) continue
            seenLabels += normalizedLabel
            seenTenths += roundedTenths
            aiAddedCount++
            mergedPortions.add(
                BarcodeCustomPortion(
                    id = "ai_portion_$aiAddedCount",
                    label = cleanLabel,
                    grams = grams,
                    isAiSuggested = true,
                ),
            )
            if (aiAddedCount >= 4) break
        }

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
            customPortions = mergedPortions,
        )
    }
}
