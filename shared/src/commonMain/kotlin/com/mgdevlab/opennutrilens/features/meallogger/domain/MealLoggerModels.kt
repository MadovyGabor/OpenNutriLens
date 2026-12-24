package com.mgdevlab.opennutrilens.features.meallogger.domain

import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCustomPortion
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import kotlinx.datetime.LocalDate

/** Food category for built-in offline staple foods. */
enum class BaseFoodCategory {
    BAKERY_GRAINS,
    MEAT_POULTRY_FISH,
    DAIRY_EGGS,
    VEGETABLES_LEGUMES,
    FRUITS,
    FATS_NUTS_SEEDS,
    SWEETS_BEVERAGES_OTHER,
}

/** Standard household portion units for quick-chip selection. */
enum class PortionUnit {
    PIECE,
    SLICE,
    TABLESPOON,
    TEASPOON,
    CUP,
    SERVING,
    PACKAGE,
}

/** Flexible measurement units supported by `FoodDetailScreen`. */
enum class MeasurementUnit {
    GRAMS,
    PIECE,
    MILLILITERS,
    LITERS,
}

/** Amount unit toggle in `ManualEntryScreen`. */
enum class ManualAmountUnit {
    GRAMS,
    MILLILITERS,
}

/** Semantic kind for quick size / portion presets on `FoodDetailScreen`. */
enum class SizePresetKind {
    SMALL,
    MEDIUM,
    LARGE,
    BOWL,
    CUP,
    GLASS,
    TABLESPOON,
    TEASPOON,
    SLICE,
    SERVING,
    PACKAGE,
    HUNDRED_G,
    HUNDRED_ML,
    CUSTOM,
}

/** Quick portion / size preset displayed on `FoodDetailScreen`. */
data class SizePreset(
    val id: String,
    val kind: SizePresetKind,
    val grams: Double,
    val displayUnit: MeasurementUnit = MeasurementUnit.GRAMS,
    val displayAmount: Double = grams,
    val customLabel: String? = null,
)

/**
 * Built-in offline Central European staple food entry with per-100g macros and EN/HU/SK names.
 */
data class BaseFoodItem(
    val id: String,
    val category: BaseFoodCategory,
    val nameEn: String,
    val nameHu: String,
    val nameSk: String,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val typicalUnit: PortionUnit? = null,
    val typicalUnitGrams: Double? = null,
    val isLiquid: Boolean = false,
    val densityGPerMl: Double = 1.0,
    val sizePresets: List<SizePreset> = emptyList(),
    val aliases: List<String> = emptyList(),
) {
    /** Returns the localized display name for [languageTag] (matching prefix e.g. `"hu-HU"` -> `"hu"`). */
    fun localizedName(languageTag: String): String {
        val normalized = languageTag.trim().lowercase()
        return when {
            normalized.startsWith("hu") -> nameHu
            normalized.startsWith("sk") -> nameSk
            else -> nameEn
        }
    }

    /** Returns all EN/HU/SK names and aliases for cross-language search matching. */
    fun allSearchableNames(): List<String> = buildList {
        add(nameEn)
        add(nameHu)
        add(nameSk)
        addAll(aliases)
    }
}

/** Filter chip options in the Search screen. */
enum class SearchFilter {
    ALL,
    HISTORY,
    BASE_FOODS,
    TEMPLATES,
}

/** Already-consumed calorie and macro totals for the target date. */
data class DailyConsumedMacros(
    val caloriesKcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
)

/** Semantic kind of selectable option in `FoodDetailScreen`'s unified portion dropdown. */
enum class PortionOptionKind {
    GRAM,
    MILLILITER,
    PIECE,
    SMALL,
    MEDIUM,
    LARGE,
    SERVING,
    SLICE,
    BOWL,
    CUP,
    GLASS,
    TABLESPOON,
    TEASPOON,
    PACKAGE,
    CUSTOM,
}

/**
 * Single selectable option in `FoodDetailScreen`'s unified portion dropdown.
 * Selecting a named portion keeps it selected; total grams = `quantity * gramsPerUnit`.
 */
data class DetailPortionOption(
    val id: String,
    val kind: PortionOptionKind,
    val gramsPerUnit: Double,
    val displayAmountInUnit: Double? = null,
    val isLiquidUnit: Boolean = false,
    val customLabel: String? = null,
)

/**
 * Builds the ordered list of selectable portion options for `FoodDetailScreen`'s unified
 * 2-field Kalorické Tabuľky-style portion row.
 */
fun buildDetailPortionOptions(result: FoodSearchResult): List<DetailPortionOption> {
    if (result.directTotalCaloriesKcal != null) {
        return listOf(
            DetailPortionOption(
                id = "direct_serving",
                kind = PortionOptionKind.SERVING,
                gramsPerUnit = 0.0,
                displayAmountInUnit = null,
                isLiquidUnit = false,
            ),
        )
    }

    val density = result.densityGPerMl.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
    val hasSmallOrLarge = result.sizePresets.any {
        it.kind == SizePresetKind.SMALL || it.kind == SizePresetKind.LARGE
    }

    val mappedPresets = result.sizePresets.mapNotNull { preset ->
        val kind = when (preset.kind) {
            SizePresetKind.HUNDRED_G,
            SizePresetKind.HUNDRED_ML,
            -> return@mapNotNull null
            SizePresetKind.SMALL -> PortionOptionKind.SMALL
            SizePresetKind.MEDIUM -> if (result.typicalPieceGrams != null && !hasSmallOrLarge) {
                PortionOptionKind.PIECE
            } else {
                PortionOptionKind.MEDIUM
            }
            SizePresetKind.LARGE -> PortionOptionKind.LARGE
            SizePresetKind.BOWL -> PortionOptionKind.BOWL
            SizePresetKind.CUP -> PortionOptionKind.CUP
            SizePresetKind.GLASS -> PortionOptionKind.GLASS
            SizePresetKind.TABLESPOON -> PortionOptionKind.TABLESPOON
            SizePresetKind.TEASPOON -> PortionOptionKind.TEASPOON
            SizePresetKind.SLICE -> PortionOptionKind.SLICE
            SizePresetKind.SERVING -> PortionOptionKind.SERVING
            SizePresetKind.PACKAGE -> PortionOptionKind.PACKAGE
            SizePresetKind.CUSTOM -> PortionOptionKind.CUSTOM
        }
        DetailPortionOption(
            id = preset.id,
            kind = kind,
            gramsPerUnit = MacroCalculator.roundOneDecimal(preset.grams),
            displayAmountInUnit = MacroCalculator.roundOneDecimal(preset.displayAmount),
            isLiquidUnit = preset.displayUnit == MeasurementUnit.MILLILITERS,
            customLabel = preset.customLabel,
        )
    }.toMutableList()

    val exactUnitOptions = buildList {
        if (result.isLiquid) {
            add(
                DetailPortionOption(
                    id = "unit_ml",
                    kind = PortionOptionKind.MILLILITER,
                    gramsPerUnit = density,
                    displayAmountInUnit = null,
                    isLiquidUnit = true,
                ),
            )
            add(
                DetailPortionOption(
                    id = "unit_g",
                    kind = PortionOptionKind.GRAM,
                    gramsPerUnit = 1.0,
                    displayAmountInUnit = null,
                    isLiquidUnit = false,
                ),
            )
        } else {
            add(
                DetailPortionOption(
                    id = "unit_g",
                    kind = PortionOptionKind.GRAM,
                    gramsPerUnit = 1.0,
                    displayAmountInUnit = null,
                    isLiquidUnit = false,
                ),
            )
        }
    }

    val combined = mutableListOf<DetailPortionOption>()
    if ((result.source == FoodSearchSource.BASE_FOOD || result.category != null) && !result.isLiquid) {
        val servingOption = mappedPresets.firstOrNull { it.kind == PortionOptionKind.SERVING }
        val hasSmall = mappedPresets.any { it.kind == PortionOptionKind.SMALL }
        val hasLarge = mappedPresets.any { it.kind == PortionOptionKind.LARGE }

        if (mappedPresets.isEmpty()) {
            // Raw/bulk non-liquid base foods: exact 1 g first (default 100 g), plus standard servings.
            combined.addAll(exactUnitOptions)
            combined.add(
                DetailPortionOption(
                    id = "enriched_serving",
                    kind = PortionOptionKind.SERVING,
                    gramsPerUnit = 150.0,
                    displayAmountInUnit = 150.0,
                ),
            )
            combined.add(
                DetailPortionOption(
                    id = "enriched_small",
                    kind = PortionOptionKind.SMALL,
                    gramsPerUnit = 100.0,
                    displayAmountInUnit = 100.0,
                ),
            )
            combined.add(
                DetailPortionOption(
                    id = "enriched_large",
                    kind = PortionOptionKind.LARGE,
                    gramsPerUnit = 200.0,
                    displayAmountInUnit = 200.0,
                ),
            )
        } else {
            combined.addAll(mappedPresets)
            if (servingOption != null && !hasSmall && !hasLarge && servingOption.gramsPerUnit > 0.0) {
                val smallG = roundToNearest5(servingOption.gramsPerUnit * 0.67)
                val largeG = roundToNearest5(servingOption.gramsPerUnit * 1.33)
                val insertIndex = combined.indexOf(servingOption) + 1
                val extras = buildList {
                    if (smallG > 0.0 && smallG != servingOption.gramsPerUnit) {
                        add(
                            DetailPortionOption(
                                id = "${servingOption.id}_small",
                                kind = PortionOptionKind.SMALL,
                                gramsPerUnit = smallG,
                                displayAmountInUnit = smallG,
                            ),
                        )
                    }
                    if (largeG > 0.0 && largeG != servingOption.gramsPerUnit) {
                        add(
                            DetailPortionOption(
                                id = "${servingOption.id}_large",
                                kind = PortionOptionKind.LARGE,
                                gramsPerUnit = largeG,
                                displayAmountInUnit = largeG,
                            ),
                        )
                    }
                }
                combined.addAll(insertIndex, extras)
            }
            combined.addAll(exactUnitOptions)
        }
    } else {
        combined.addAll(mappedPresets)
        combined.addAll(exactUnitOptions)
    }

    val seen = mutableSetOf<Triple<PortionOptionKind, String?, Double>>()
    return combined.filter { option ->
        seen.add(
            Triple(
                option.kind,
                option.customLabel?.trim()?.lowercase(),
                MacroCalculator.roundOneDecimal(option.gramsPerUnit),
            ),
        )
    }
}

private fun roundToNearest5(value: Double): Double =
    MacroCalculator.roundOneDecimal(kotlin.math.round(value / 5.0) * 5.0)

/** Daily calorie and macro targets used for percentage-of-day impact rings. */
data class DailyMacroTargets(
    val caloriesKcal: Int = ObserveDashboardUseCase.DEFAULT_CALORIES_KCAL,
    val proteinG: Int = ObserveDashboardUseCase.DEFAULT_PROTEIN_G,
    val carbsG: Int = ObserveDashboardUseCase.DEFAULT_CARBS_G,
    val fatG: Int = ObserveDashboardUseCase.DEFAULT_FAT_G,
)

/** Origin of a unified search result. */
enum class FoodSearchSource {
    HISTORY,
    BASE_FOOD,
    CACHED_BARCODE,
    ONLINE_OPEN_FOOD_FACTS,
    TEMPLATE,
}

/** Quick portion chip option attached to a [FoodSearchResult]. */
data class PortionOption(
    val id: String,
    val unit: PortionUnit?,
    val grams: Double,
    val isDefault: Boolean = false,
)

/** Computed macro totals for a selected gram weight. */
data class MacroTotals(
    val grams: Double,
    val caloriesKcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
)

/**
 * Unified local search result across logged history, built-in base foods, cached barcodes,
 * and user-created templates.
 */
data class FoodSearchResult(
    val id: String,
    val source: FoodSearchSource,
    val title: String,
    val subtitle: String? = null,
    val defaultGrams: Double,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val portionOptions: List<PortionOption>,
    val category: BaseFoodCategory? = null,
    val imageUrl: String? = null,
    val localImagePath: String? = null,
    val isLiquid: Boolean = false,
    val densityGPerMl: Double = 1.0,
    val typicalPieceGrams: Double? = null,
    val sizePresets: List<SizePreset> = emptyList(),
    val usageCount: Int = 0,
    val lastUsedEpochMs: Long = 0L,
    val templateUuid: String? = null,
    val historyMeal: LoggedMeal? = null,
    val template: SavedTemplate? = null,
    val cachedProduct: CachedProduct? = null,
    val directTotalCaloriesKcal: Double? = null,
    val directTotalProteinG: Double? = null,
    val directTotalCarbsG: Double? = null,
    val directTotalFatG: Double? = null,
) {
    /**
     * Scales nutrition values for [grams], safely handling 0g/unit-only history or template entries
     * without division by zero.
     */
    fun macrosForGrams(grams: Double): MacroTotals {
        val safeGrams = MacroCalculator.roundOneDecimal(grams.coerceAtLeast(0.0))
        if (directTotalCaloriesKcal != null &&
            directTotalProteinG != null &&
            directTotalCarbsG != null &&
            directTotalFatG != null
        ) {
            return MacroTotals(
                grams = safeGrams,
                caloriesKcal = MacroCalculator.roundOneDecimal(directTotalCaloriesKcal),
                proteinG = MacroCalculator.roundOneDecimal(directTotalProteinG),
                carbsG = MacroCalculator.roundOneDecimal(directTotalCarbsG),
                fatG = MacroCalculator.roundOneDecimal(directTotalFatG),
            )
        }
        return MacroTotals(
            grams = safeGrams,
            caloriesKcal = MacroCalculator.scalePer100g(caloriesPer100g, safeGrams),
            proteinG = MacroCalculator.scalePer100g(proteinPer100g, safeGrams),
            carbsG = MacroCalculator.scalePer100g(carbsPer100g, safeGrams),
            fatG = MacroCalculator.scalePer100g(fatPer100g, safeGrams),
        )
    }
}

/** Validated custom portion definition submitted with a manual meal saved as a template. */
data class ManualCustomPortionInput(
    val label: String,
    val grams: Double,
)

/** Validated input payload for logging a single-item manual meal. */
data class ManualMealInput(
    val localDate: LocalDate,
    val mealSlot: MealSlot,
    val name: String,
    val grams: Double,
    val amountUnit: ManualAmountUnit = ManualAmountUnit.GRAMS,
    val caloriesKcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val saveAsTemplate: Boolean = false,
    val customPortions: List<ManualCustomPortionInput> = emptyList(),
)

/** Single ingredient input for creating a composite [SavedTemplate]. */
data class CreateTemplateIngredientInput(
    val name: String,
    val grams: Double,
    val caloriesKcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val isMacroOverridden: Boolean = false,
)

/** Validated input payload for creating a composite [SavedTemplate] in `TemplateComposerScreen`. */
data class CreateTemplateInput(
    val name: String,
    val defaultMealSlot: MealSlot,
    val ingredients: List<CreateTemplateIngredientInput>,
)

/**
 * Shared pure Kotlin mapper converting a [CachedProduct] into a [FoodSearchResult] so cached
 * barcode searches, online Open Food Facts results, and barcode scans produce identical shapes.
 */
fun CachedProduct.toFoodSearchResult(
    source: FoodSearchSource = FoodSearchSource.CACHED_BARCODE,
): FoodSearchResult {
    val serving = servingWeightG?.takeIf { it > 0.0 }
    val pack = packageWeightG?.takeIf { it > 0.0 }
    val roundedServing = serving?.let { MacroCalculator.roundOneDecimal(it) }
    val roundedPack = pack?.let { MacroCalculator.roundOneDecimal(it) }
    val hasCustomServing = roundedServing != null && customPortions.any {
        it.id == BarcodeCustomPortion.SERVING_DEFAULT_ID ||
            MacroCalculator.roundOneDecimal(it.grams) == roundedServing
    }
    val hasCustomPackage = roundedPack != null && customPortions.any {
        it.id == BarcodeCustomPortion.WHOLE_PACKAGE_ID ||
            MacroCalculator.roundOneDecimal(it.grams) == roundedPack
    }
    val defaultG = serving ?: 100.0
    val displayUnit = if (isLiquid) MeasurementUnit.MILLILITERS else MeasurementUnit.GRAMS
    val hundredKind = if (isLiquid) SizePresetKind.HUNDRED_ML else SizePresetKind.HUNDRED_G

    val options = buildList {
        if (serving != null) {
            add(
                PortionOption(
                    id = "barcode_serving",
                    unit = PortionUnit.SERVING,
                    grams = roundedServing!!,
                    isDefault = true,
                ),
            )
        }
        add(
            PortionOption(
                id = "barcode_100g",
                unit = null,
                grams = 100.0,
                isDefault = serving == null,
            ),
        )
        if (pack != null && pack != serving) {
            add(
                PortionOption(
                    id = "barcode_package",
                    unit = PortionUnit.PACKAGE,
                    grams = roundedPack!!,
                    isDefault = false,
                ),
            )
        }
    }

    val presets = buildList {
        if (serving != null && !hasCustomServing) {
            add(
                SizePreset(
                    id = "barcode_serving",
                    kind = SizePresetKind.SERVING,
                    grams = roundedServing!!,
                    displayUnit = displayUnit,
                    displayAmount = roundedServing,
                ),
            )
        }
        add(
            SizePreset(
                id = "barcode_100g",
                kind = hundredKind,
                grams = 100.0,
                displayUnit = displayUnit,
                displayAmount = 100.0,
            ),
        )
        if (pack != null && pack != serving && !hasCustomPackage) {
            add(
                SizePreset(
                    id = "barcode_package",
                    kind = SizePresetKind.PACKAGE,
                    grams = roundedPack!!,
                    displayUnit = displayUnit,
                    displayAmount = roundedPack,
                ),
            )
        }
        customPortions.forEachIndexed { index, portion ->
            val roundedCustom = MacroCalculator.roundOneDecimal(portion.grams)
            if (portion.label.isNotBlank() && roundedCustom > 0.0) {
                add(
                    SizePreset(
                        id = "barcode_custom_${portion.id.ifBlank { index.toString() }}",
                        kind = SizePresetKind.CUSTOM,
                        grams = roundedCustom,
                        displayUnit = displayUnit,
                        displayAmount = roundedCustom,
                        customLabel = portion.label,
                    ),
                )
            }
        }
    }

    return FoodSearchResult(
        id = "barcode_$barcode",
        source = source,
        title = productName,
        subtitle = brand?.takeIf { it.isNotBlank() },
        defaultGrams = MacroCalculator.roundOneDecimal(defaultG),
        caloriesPer100g = caloriesPer100g,
        proteinPer100g = proteinPer100g,
        carbsPer100g = carbsPer100g,
        fatPer100g = fatPer100g,
        portionOptions = options,
        imageUrl = imageUrl,
        localImagePath = localImagePath,
        isLiquid = isLiquid,
        sizePresets = presets,
        usageCount = 1,
        lastUsedEpochMs = updatedAtEpochMs,
        cachedProduct = this,
    )
}
