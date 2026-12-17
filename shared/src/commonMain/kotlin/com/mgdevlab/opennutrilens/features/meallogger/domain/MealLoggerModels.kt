package com.mgdevlab.opennutrilens.features.meallogger.domain

import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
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
}

/** Quick portion / size preset displayed on `FoodDetailScreen`. */
data class SizePreset(
    val id: String,
    val kind: SizePresetKind,
    val grams: Double,
    val displayUnit: MeasurementUnit = MeasurementUnit.GRAMS,
    val displayAmount: Double = grams,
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

/** Origin of a unified local search result. */
enum class FoodSearchSource {
    HISTORY,
    BASE_FOOD,
    CACHED_BARCODE,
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
