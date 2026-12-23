package com.mgdevlab.opennutrilens.features.meals.domain

import com.mgdevlab.opennutrilens.core.domain.error.Error
import kotlinx.datetime.LocalDate

/** Fixed daily meal slot categories. */
enum class MealSlot {
    BREAKFAST,
    LUNCH,
    DINNER,
    SNACK,
}

/** Origin of a logged meal entry. */
enum class MealSource {
    AI_PHOTO,
    AI_VOICE,
    BARCODE,
    MANUAL,
    TEMPLATE,
    HEALTH_CONNECT,
}

/** Confidence level reported by AI meal analysis. */
enum class AiConfidence {
    HIGH,
    MEDIUM,
    LOW,
}

/**
 * Single ingredient or hidden-fat line item belonging to a [LoggedMeal].
 */
data class MealItem(
    val uuid: String,
    val name: String,
    val grams: Double,
    val caloriesKcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val isHiddenFat: Boolean = false,
    val isMacroOverridden: Boolean = false,
    val sortOrder: Int = 0,
)

/**
 * Persisted meal entry for a specific [localDate] and [mealSlot].
 */
data class LoggedMeal(
    val uuid: String,
    val localDate: LocalDate,
    val mealSlot: MealSlot,
    val name: String,
    val source: MealSource,
    val totalGrams: Double = 0.0,
    val totalCaloriesKcal: Double,
    val totalProteinG: Double,
    val totalCarbsG: Double,
    val totalFatG: Double,
    val aiConfidence: AiConfidence? = null,
    val photoUri: String? = null,
    val healthConnectRecordId: String? = null,
    val externalSourceApp: String? = null,
    val isReadOnly: Boolean = false,
    val loggedAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val items: List<MealItem> = emptyList(),
) {
    /**
     * Recomputes meal totals from [items] when [items] is non-empty; otherwise returns `this`
     * unchanged (e.g., for external Health Connect records without item breakdowns).
     */
    fun withRecomputedTotals(): LoggedMeal {
        if (items.isEmpty()) return this
        return copy(
            totalGrams = items.sumOf { it.grams },
            totalCaloriesKcal = items.sumOf { it.caloriesKcal },
            totalProteinG = items.sumOf { it.proteinG },
            totalCarbsG = items.sumOf { it.carbsG },
            totalFatG = items.sumOf { it.fatG },
        )
    }
}

/**
 * Single ingredient or hidden-fat line item belonging to a [SavedTemplate].
 */
data class TemplateItem(
    val uuid: String,
    val name: String,
    val grams: Double,
    val caloriesKcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val isHiddenFat: Boolean = false,
    val isMacroOverridden: Boolean = false,
    val sortOrder: Int = 0,
)

/**
 * User-defined named portion option attached to a [SavedTemplate].
 */
data class TemplatePortion(
    val uuid: String,
    val label: String,
    val grams: Double,
    val sortOrder: Int = 0,
)

/**
 * Reusable 1-tap meal template stored in 3NF with [items] in `template_items`
 * and optional [portions] in `template_portions`.
 */
data class SavedTemplate(
    val uuid: String,
    val name: String,
    val defaultMealSlot: MealSlot,
    val totalGrams: Double,
    val totalCaloriesKcal: Double,
    val totalProteinG: Double,
    val totalCarbsG: Double,
    val totalFatG: Double,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val lastUsedAtEpochMs: Long? = null,
    val isLiquid: Boolean = false,
    val items: List<TemplateItem> = emptyList(),
    val portions: List<TemplatePortion> = emptyList(),
) {
    /**
     * Recomputes template totals from [items] when [items] is non-empty.
     */
    fun withRecomputedTotals(): SavedTemplate {
        if (items.isEmpty()) return this
        return copy(
            totalGrams = items.sumOf { it.grams },
            totalCaloriesKcal = items.sumOf { it.caloriesKcal },
            totalProteinG = items.sumOf { it.proteinG },
            totalCarbsG = items.sumOf { it.carbsG },
            totalFatG = items.sumOf { it.fatG },
        )
    }
}

/** Typed domain errors for meal and template repository operations. */
enum class MealError : Error {
    READ_FAILED,
    WRITE_FAILED,
    NOT_FOUND,
    READ_ONLY_RECORD,
    INVALID_INPUT,
}
