package com.mgdevlab.opennutrilens.features.barcode.data

import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeSource
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.barcode.domain.ProductUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Pure Kotlin parser mapping tolerant Open Food Facts DTOs into [CachedProduct] domain models.
 */
object OpenFoodFactsParser {

    private const val KJ_PER_KCAL = 4.184
    private val LIQUID_UNITS = setOf("ml", "cl", "dl", "l")
    private val BRAND_LANG_PREFIX_REGEX = Regex("^[a-z]{2}:", RegexOption.IGNORE_CASE)
    private val MULTIPACK_REGEX = Regex(
        """(\d+)\s*[x×]\s*(\d+(?:[.,]\d+)?)\s*(kg|g|ml|cl|dl|l)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val QUANTITY_REGEX = Regex(
        """(\d+(?:[.,]\d+)?)\s*(kg|g|ml|cl|dl|l)\b""",
        RegexOption.IGNORE_CASE,
    )

    fun resolveLanguageCode(languageTag: String): String {
        val normalized = languageTag.trim().lowercase()
        return when {
            normalized.startsWith("hu") -> "hu"
            normalized.startsWith("sk") -> "sk"
            else -> "en"
        }
    }

    fun parseProduct(
        dto: OffProductDto,
        fallbackBarcode: String?,
        languageTag: String,
        nowEpochMs: Long,
    ): CachedProduct? {
        val barcode = dto.code?.trim()?.ifEmpty { null }
            ?: fallbackBarcode?.trim()?.ifEmpty { null }
            ?: return null

        val brand = extractPrimaryBrand(dto.brands)

        val productName = resolveLocalizedName(dto, languageTag)
            ?: brand
            ?: return null

        val nutriments = dto.nutriments ?: return null
        val proteinRaw = nutriments.doubleField("proteins_100g", "proteins")
        val carbsRaw = nutriments.doubleField("carbohydrates_100g", "carbohydrates")
        val fatRaw = nutriments.doubleField("fat_100g", "fat")

        val energyUnit = nutriments.stringField("energy_unit")?.lowercase()
        val kcalRaw = nutriments.doubleField("energy-kcal_100g", "energy-kcal")
            ?: nutriments.doubleField("energy-kj_100g", "energy-kj")?.let { it / KJ_PER_KCAL }
            ?: if (energyUnit == "kj") {
                nutriments.doubleField("energy_100g", "energy")?.let { it / KJ_PER_KCAL }
            } else {
                null
            }

        // All four nutrition fields missing -> incomplete/unusable record. Explicit 0.0 IS valid.
        if (kcalRaw == null && proteinRaw == null && carbsRaw == null && fatRaw == null) {
            return null
        }

        val protein = MacroCalculator.roundOneDecimal(proteinRaw ?: 0.0)
        val carbs = MacroCalculator.roundOneDecimal(carbsRaw ?: 0.0)
        val fat = MacroCalculator.roundOneDecimal(fatRaw ?: 0.0)
        val calories = MacroCalculator.roundOneDecimal(
            kcalRaw ?: MacroCalculator.autoCaloriesKcal(protein, carbs, fat),
        )

        val unit = detectUnit(dto)
        val servingWeight = parseMeasurement(
            rawQuantity = dto.servingQuantity,
            rawUnit = dto.servingQuantityUnit,
            fallbackText = dto.servingSize,
        )
        val packageWeight = parseMeasurement(
            rawQuantity = dto.productQuantity,
            rawUnit = dto.productQuantityUnit,
            fallbackText = dto.quantity,
        )

        val imageUrl = listOf(
            dto.imageFrontSmallUrl,
            dto.imageSmallUrl,
            dto.imageFrontUrl,
            dto.imageUrl,
        ).firstNotNullOfOrNull { candidate ->
            val trimmed = candidate?.trim()
            if (!trimmed.isNullOrEmpty() && (trimmed.startsWith("https://") || trimmed.startsWith("http://"))) {
                trimmed
            } else {
                null
            }
        }

        return CachedProduct(
            barcode = barcode,
            productName = productName,
            brand = brand,
            caloriesPer100g = calories,
            proteinPer100g = protein,
            carbsPer100g = carbs,
            fatPer100g = fat,
            servingWeightG = servingWeight,
            packageWeightG = packageWeight,
            source = BarcodeSource.OPEN_FOOD_FACTS,
            isUserOverride = false,
            cachedAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs,
            imageUrl = imageUrl,
            localImagePath = null,
            unit = unit,
        )
    }

    fun parseSearchResults(
        response: OffSearchResponse,
        languageTag: String,
        nowEpochMs: Long,
    ): List<CachedProduct> {
        val lang = resolveLanguageCode(languageTag)
        val seenBarcodes = mutableSetOf<String>()

        data class RankedItem(
            val product: CachedProduct,
            val localePriority: Int,
            val originalIndex: Int,
        )

        val items = response.hits.ifEmpty { response.products }
        val parsed = items.mapIndexedNotNull { index, dto ->
            val product = parseProduct(
                dto = dto,
                fallbackBarcode = null,
                languageTag = lang,
                nowEpochMs = nowEpochMs,
            ) ?: return@mapIndexedNotNull null
            if (!seenBarcodes.add(product.barcode)) return@mapIndexedNotNull null

            val priority = when (lang) {
                "hu" -> if (
                    !dto.productNameHu.isNullOrBlank() ||
                    dto.countriesTags.any { it.equals("en:hungary", ignoreCase = true) }
                ) 0 else 1
                "sk" -> if (
                    !dto.productNameSk.isNullOrBlank() ||
                    dto.countriesTags.any { it.equals("en:slovakia", ignoreCase = true) }
                ) 0 else 1
                else -> if (!dto.productNameEn.isNullOrBlank()) 0 else 1
            }
            RankedItem(product = product, localePriority = priority, originalIndex = index)
        }

        return parsed
            .sortedWith(compareBy<RankedItem> { it.localePriority }.thenBy { it.originalIndex })
            .map { it.product }
    }

    private fun extractPrimaryBrand(element: JsonElement?): String? {
        val raw = when (element) {
            is JsonPrimitive -> element.contentOrNull
                ?.split(',')
                ?.firstOrNull()
            is JsonArray -> element.firstNotNullOfOrNull { item ->
                (item as? JsonPrimitive)?.contentOrNull?.trim()?.ifEmpty { null }
            }
            else -> null
        }
        return raw
            ?.trim()
            ?.replace(BRAND_LANG_PREFIX_REGEX, "")
            ?.trim()
            ?.ifEmpty { null }
    }

    private fun resolveLocalizedName(dto: OffProductDto, languageTag: String): String? {
        val candidates = when (resolveLanguageCode(languageTag)) {
            "hu" -> listOf(dto.productNameHu, dto.productName, dto.productNameEn, dto.productNameSk)
            "sk" -> listOf(dto.productNameSk, dto.productName, dto.productNameEn, dto.productNameHu)
            else -> listOf(dto.productNameEn, dto.productName, dto.productNameHu, dto.productNameSk)
        }
        return candidates.firstNotNullOfOrNull { it?.trim()?.ifEmpty { null } }
    }

    private fun detectUnit(dto: OffProductDto): ProductUnit {
        val explicitUnits = listOfNotNull(
            dto.productQuantityUnit,
            dto.servingQuantityUnit,
        ).map { it.trim().lowercase() }
        if (explicitUnits.any { it in LIQUID_UNITS }) {
            return ProductUnit.ML
        }

        val textUnit = listOfNotNull(dto.quantity, dto.servingSize)
            .firstNotNullOfOrNull { text ->
                QUANTITY_REGEX.find(text)?.groupValues?.getOrNull(2)?.lowercase()
            }
        return if (textUnit != null && textUnit in LIQUID_UNITS) {
            ProductUnit.ML
        } else {
            ProductUnit.G
        }
    }

    private fun parseMeasurement(
        rawQuantity: JsonElement?,
        rawUnit: String?,
        fallbackText: String?,
    ): Double? {
        val numeric = rawQuantity.asPositiveDouble()
        if (numeric != null) {
            val scaled = scaleToBaseUnit(numeric, rawUnit)
            if (scaled > 0.0 && scaled.isFinite()) {
                return MacroCalculator.roundOneDecimal(scaled)
            }
        }
        if (fallbackText.isNullOrBlank()) return null

        val multipack = MULTIPACK_REGEX.find(fallbackText)
        if (multipack != null) {
            val count = multipack.groupValues[1].toDoubleOrNull()
            val single = multipack.groupValues[2].replace(',', '.').toDoubleOrNull()
            val unit = multipack.groupValues[3]
            if (count != null && single != null && count > 0.0 && single > 0.0) {
                val total = scaleToBaseUnit(count * single, unit)
                if (total > 0.0 && total.isFinite()) {
                    return MacroCalculator.roundOneDecimal(total)
                }
            }
        }

        val match = QUANTITY_REGEX.find(fallbackText) ?: return null
        val value = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        if (value <= 0.0 || !value.isFinite()) return null
        val unit = match.groupValues[2]
        return MacroCalculator.roundOneDecimal(scaleToBaseUnit(value, unit))
    }

    private fun scaleToBaseUnit(value: Double, unit: String?): Double = when (unit?.trim()?.lowercase()) {
        "kg", "l" -> value * 1000.0
        "dl" -> value * 100.0
        "cl" -> value * 10.0
        else -> value
    }

    private fun JsonObject.doubleField(vararg keys: String): Double? {
        for (key in keys) {
            val value = this[key].asNonNegativeDouble()
            if (value != null) return value
        }
        return null
    }

    private fun JsonObject.stringField(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.ifEmpty { null }

    private fun JsonElement?.asNonNegativeDouble(): Double? {
        val primitive = this as? JsonPrimitive ?: return null
        val content = primitive.contentOrNull?.trim()?.replace(',', '.') ?: return null
        return content.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    }

    private fun JsonElement?.asPositiveDouble(): Double? =
        asNonNegativeDouble()?.takeIf { it > 0.0 }
}
