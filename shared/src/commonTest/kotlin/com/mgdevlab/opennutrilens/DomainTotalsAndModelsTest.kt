package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.features.meals.domain.AiConfidence
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealItem
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateItem
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class DomainTotalsAndModelsTest {

    @Test
    fun loggedMealWithRecomputedTotalsSumsItemsIncludingHiddenFat() {
        val meal = LoggedMeal(
            uuid = "meal-1",
            localDate = LocalDate(2026, 4, 15),
            mealSlot = MealSlot.LUNCH,
            name = "Grilled Chicken Salad",
            source = MealSource.AI_PHOTO,
            totalGrams = 0.0,
            totalCaloriesKcal = 0.0,
            totalProteinG = 0.0,
            totalCarbsG = 0.0,
            totalFatG = 0.0,
            aiConfidence = AiConfidence.HIGH,
            loggedAtEpochMs = 1_000L,
            updatedAtEpochMs = 1_000L,
            items = listOf(
                MealItem(
                    uuid = "item-1",
                    name = "Chicken breast",
                    grams = 150.0,
                    caloriesKcal = 247.5,
                    proteinG = 46.5,
                    carbsG = 0.0,
                    fatG = 5.4,
                    sortOrder = 0,
                ),
                MealItem(
                    uuid = "item-2",
                    name = "Olive oil (hidden fat)",
                    grams = 10.0,
                    caloriesKcal = 88.4,
                    proteinG = 0.0,
                    carbsG = 0.0,
                    fatG = 10.0,
                    isHiddenFat = true,
                    sortOrder = 1,
                ),
            ),
        )

        val recomputed = meal.withRecomputedTotals()

        assertEquals(160.0, recomputed.totalGrams, 0.001)
        assertEquals(335.9, recomputed.totalCaloriesKcal, 0.001)
        assertEquals(46.5, recomputed.totalProteinG, 0.001)
        assertEquals(0.0, recomputed.totalCarbsG, 0.001)
        assertEquals(15.4, recomputed.totalFatG, 0.001)
    }

    @Test
    fun loggedMealWithRecomputedTotalsPreservesTotalsWhenItemsEmpty() {
        val externalMeal = LoggedMeal(
            uuid = "hc-meal-1",
            localDate = LocalDate(2026, 4, 15),
            mealSlot = MealSlot.DINNER,
            name = "External HC Meal",
            source = MealSource.HEALTH_CONNECT,
            totalGrams = 0.0,
            totalCaloriesKcal = 520.0,
            totalProteinG = 32.0,
            totalCarbsG = 48.0,
            totalFatG = 18.0,
            isReadOnly = true,
            loggedAtEpochMs = 2_000L,
            updatedAtEpochMs = 2_000L,
            items = emptyList(),
        )

        assertEquals(externalMeal, externalMeal.withRecomputedTotals())
    }

    @Test
    fun savedTemplateWithRecomputedTotalsSumsItemsWhenPresent() {
        val template = SavedTemplate(
            uuid = "tpl-1",
            name = "Morning Oats",
            defaultMealSlot = MealSlot.BREAKFAST,
            totalGrams = 0.0,
            totalCaloriesKcal = 0.0,
            totalProteinG = 0.0,
            totalCarbsG = 0.0,
            totalFatG = 0.0,
            createdAtEpochMs = 1_000L,
            updatedAtEpochMs = 1_000L,
            items = listOf(
                TemplateItem("t1", "Rolled oats", 60.0, 233.4, 8.1, 40.2, 4.2, sortOrder = 0),
                TemplateItem("t2", "Whey isolate", 30.0, 114.0, 25.5, 1.2, 0.6, sortOrder = 1),
            ),
        )

        val recomputed = template.withRecomputedTotals()

        assertEquals(90.0, recomputed.totalGrams, 0.001)
        assertEquals(347.4, recomputed.totalCaloriesKcal, 0.001)
        assertEquals(33.6, recomputed.totalProteinG, 0.001)
        assertEquals(41.4, recomputed.totalCarbsG, 0.001)
        assertEquals(4.8, recomputed.totalFatG, 0.001)
    }

    @Test
    fun appPreferencesDefaultsAreConsistent() {
        val prefs = AppPreferences()

        assertNull(prefs.languageTag)
        assertEquals(ThemeMode.SYSTEM, prefs.themeMode)
        assertEquals(AiModelTier.FAST, prefs.aiModelTier)
        assertFalse(prefs.isOnboardingCompleted)
        assertFalse(prefs.healthConnectSyncEnabled)
    }
}
