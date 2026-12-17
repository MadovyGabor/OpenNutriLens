package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeSource
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.meallogger.data.StaticBaseFoodCatalog
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchSource
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchLocalFoodsUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchTextNormalizer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class BaseFoodCatalogAndSearchTest {

    private val catalog = StaticBaseFoodCatalog()

    @Test
    fun staticBaseFoodCatalogHasValidCentralEuropeanStaplesAndLocalizedNames() {
        val all = catalog.getAll()
        assertTrue(all.size >= 120, "Expected >= 120 items, got ${all.size}")
        assertEquals(all.size, all.map { it.id }.toSet().size, "All IDs must be unique")

        all.forEach { item ->
            assertTrue(item.nameEn.isNotBlank(), "Blank EN name for ${item.id}")
            assertTrue(item.nameHu.isNotBlank(), "Blank HU name for ${item.id}")
            assertTrue(item.nameSk.isNotBlank(), "Blank SK name for ${item.id}")
            assertTrue(item.caloriesPer100g.isFinite() && item.caloriesPer100g >= 0.0)
            assertTrue(item.proteinPer100g.isFinite() && item.proteinPer100g >= 0.0)
            assertTrue(item.carbsPer100g.isFinite() && item.carbsPer100g >= 0.0)
            assertTrue(item.fatPer100g.isFinite() && item.fatPer100g >= 0.0)
            if (item.typicalUnit != null) {
                val unitGrams = item.typicalUnitGrams
                assertTrue(unitGrams != null && unitGrams.isFinite() && unitGrams > 0.0)
            }
        }

        val kifli = all.first { it.id == "bakery_crescent_roll" }
        assertEquals("Crescent roll", kifli.localizedName("en"))
        assertEquals("Kifli", kifli.localizedName("hu"))
        assertEquals("Kifli", kifli.localizedName("hu-HU"))
        assertEquals("Rožok", kifli.localizedName("sk"))
        assertTrue(kifli.sizePresets.size >= 3)

        val liquids = all.filter { it.isLiquid }
        assertTrue(liquids.size >= 10, "Expected >= 10 liquid items, got ${liquids.size}")
        liquids.forEach { liquid ->
            assertTrue(liquid.densityGPerMl > 0.0)
            assertTrue(liquid.sizePresets.isNotEmpty(), "Expected presets for liquid ${liquid.id}")
        }
    }

    @Test
    fun searchTextNormalizerFoldsDiacriticsAndScoresMatches() {
        assertEquals("felzsiros turo", SearchTextNormalizer.normalize("  Félzsíros   túró "))
        assertEquals("rozok", SearchTextNormalizer.normalize("Rožok"))
        assertEquals("csirkemell", SearchTextNormalizer.normalize("Csirkemell"))

        val turoScore = SearchTextNormalizer.matchScore(
            normalizedQuery = SearchTextNormalizer.normalize("turo"),
            normalizedCandidates = listOf(SearchTextNormalizer.normalize("Félzsíros túró")),
        )
        assertTrue(turoScore >= 60, "Expected word-boundary prefix score >= 60, got $turoScore")

        val exactScore = SearchTextNormalizer.matchScore(
            normalizedQuery = "rozok",
            normalizedCandidates = listOf(SearchTextNormalizer.normalize("Rožok")),
        )
        assertEquals(100, exactScore)
    }

    @Test
    fun searchLocalFoodsHandlesEmptyStateUnifiedSearchAndStrictFilters() = runTest {
        val today = LocalDate(2026, 6, 17)
        val recentMeals = listOf(
            sampleMeal("m1", today, "Oatmeal", 1000L),
            sampleMeal("m2", today, "Oatmeal", 2000L),
            sampleMeal("m3", today, "Greek Salad", 1500L),
        )
        val templates = listOf(
            SavedTemplate(
                uuid = "t1",
                name = "Morning Protein Shake",
                defaultMealSlot = MealSlot.BREAKFAST,
                totalGrams = 300.0,
                totalCaloriesKcal = 250.0,
                totalProteinG = 30.0,
                totalCarbsG = 20.0,
                totalFatG = 5.0,
                createdAtEpochMs = 1000L,
                updatedAtEpochMs = 1000L,
            ),
        )
        val cachedBarcodes = listOf(
            CachedProduct(
                barcode = "5991234567890",
                productName = "Pöttyös Túró Rudi",
                brand = "Pöttyös",
                caloriesPer100g = 350.0,
                proteinPer100g = 8.0,
                carbsPer100g = 36.0,
                fatPer100g = 19.0,
                servingWeightG = 30.0,
                packageWeightG = 30.0,
                source = BarcodeSource.OPEN_FOOD_FACTS,
                cachedAtEpochMs = 1000L,
                updatedAtEpochMs = 1000L,
            ),
        )

        // 1. Empty history falls back to popular base foods (isShowingPopularFallback = true)
        val emptyHistoryUseCase = SearchLocalFoodsUseCase(
            baseFoodCatalog = catalog,
            mealRepository = FakeMealRepository(emptyList()),
            templateRepository = FakeTemplateRepository(emptyList()),
            barcodeCacheRepository = FakeBarcodeCacheRepository(emptyList()),
        )
        val emptyCorpus = emptyHistoryUseCase.loadSnapshot()
        val fallbackOut = emptyHistoryUseCase.filterAndRank(emptyCorpus, "", SearchFilter.ALL, "hu")
        assertFalse(fallbackOut.isShowingRecentEmptyState)
        assertTrue(fallbackOut.isShowingPopularFallback)
        assertFalse(fallbackOut.hasHistory)
        assertFalse(fallbackOut.hasTemplates)
        assertEquals(12, fallbackOut.localResults.size)
        assertTrue(fallbackOut.localResults.all { it.source == FoodSearchSource.BASE_FOOD })

        val emptyHistoryFilter = emptyHistoryUseCase.filterAndRank(emptyCorpus, "", SearchFilter.HISTORY, "hu")
        assertTrue(emptyHistoryFilter.localResults.isEmpty())

        // 2. Non-empty history deduplicates and ranks by frequency
        val useCase = SearchLocalFoodsUseCase(
            baseFoodCatalog = catalog,
            mealRepository = FakeMealRepository(recentMeals),
            templateRepository = FakeTemplateRepository(templates),
            barcodeCacheRepository = FakeBarcodeCacheRepository(cachedBarcodes),
        )
        val corpus = useCase.loadSnapshot()
        val recentOut = useCase.filterAndRank(corpus, "", SearchFilter.ALL, "en")
        assertTrue(recentOut.isShowingRecentEmptyState)
        assertFalse(recentOut.isShowingPopularFallback)
        assertTrue(recentOut.hasHistory)
        assertTrue(recentOut.hasTemplates)
        assertEquals(2, recentOut.localResults.size)
        assertEquals("Oatmeal", recentOut.localResults.first().title)
        assertEquals(2, recentOut.localResults.first().usageCount)

        // 3. Cross-language search: query "kifli" in "sk" locale returns "Rožok"
        val crossLang = useCase.filterAndRank(corpus, "kifli", SearchFilter.BASE_FOODS, "sk")
        assertFalse(crossLang.isShowingRecentEmptyState)
        assertTrue(crossLang.localResults.any { it.title == "Rožok" })

        // 4. Unified search finds cached barcode, base food, and template
        val turoSearch = useCase.filterAndRank(corpus, "turo", SearchFilter.ALL, "hu")
        assertTrue(turoSearch.localResults.any { it.source == FoodSearchSource.CACHED_BARCODE })
        assertTrue(turoSearch.localResults.any { it.source == FoodSearchSource.BASE_FOOD })

        // 5. Filter isolation
        val onlyTemplates = useCase.filterAndRank(corpus, "a", SearchFilter.TEMPLATES, "en")
        assertTrue(onlyTemplates.localResults.all { it.source == FoodSearchSource.TEMPLATE })
        val onlyHistory = useCase.filterAndRank(corpus, "turo", SearchFilter.HISTORY, "hu")
        assertTrue(onlyHistory.localResults.all { it.source == FoodSearchSource.HISTORY || it.source == FoodSearchSource.CACHED_BARCODE })
    }

    private fun sampleMeal(
        uuid: String,
        date: LocalDate,
        name: String,
        loggedAt: Long,
    ) = LoggedMeal(
        uuid = uuid,
        localDate = date,
        mealSlot = MealSlot.BREAKFAST,
        name = name,
        source = MealSource.MANUAL,
        totalGrams = 200.0,
        totalCaloriesKcal = 300.0,
        totalProteinG = 15.0,
        totalCarbsG = 40.0,
        totalFatG = 8.0,
        loggedAtEpochMs = loggedAt,
        updatedAtEpochMs = loggedAt,
    )

    private class FakeMealRepository(private val meals: List<LoggedMeal>) : MealRepository {
        override fun observeMealsForDate(date: LocalDate): Flow<List<LoggedMeal>> = MutableStateFlow(meals)
        override fun observeRecentMeals(limit: Int): Flow<List<LoggedMeal>> = MutableStateFlow(meals)
        override suspend fun getRecentMeals(limit: Int): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(meals.take(limit))
        override suspend fun getMealByUuid(uuid: String): OperationResult<LoggedMeal?, MealError> = OperationResult.Success(meals.firstOrNull { it.uuid == uuid })
        override suspend fun getMealByHealthConnectRecordId(recordId: String): OperationResult<LoggedMeal?, MealError> = OperationResult.Success(null)
        override suspend fun getAllMeals(): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(meals)
        override suspend fun upsertMeal(meal: LoggedMeal): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun upsertIfNewer(meal: LoggedMeal): OperationResult<Boolean, MealError> = OperationResult.Success(true)
        override suspend fun deleteMeal(uuid: String): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
    }

    private class FakeTemplateRepository(private val templates: List<SavedTemplate>) : TemplateRepository {
        override fun observeTemplates(): Flow<List<SavedTemplate>> = MutableStateFlow(templates)
        override suspend fun getTemplateByUuid(uuid: String): OperationResult<SavedTemplate?, MealError> = OperationResult.Success(templates.firstOrNull { it.uuid == uuid })
        override suspend fun getAllTemplates(): OperationResult<List<SavedTemplate>, MealError> = OperationResult.Success(templates)
        override suspend fun upsertTemplate(template: SavedTemplate): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun markTemplateUsed(uuid: String, usedAtEpochMs: Long): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun deleteTemplate(uuid: String): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
    }

    private class FakeBarcodeCacheRepository(private val products: List<CachedProduct>) : BarcodeCacheRepository {
        override suspend fun getByBarcode(barcode: String): OperationResult<CachedProduct?, BarcodeCacheError> = OperationResult.Success(products.firstOrNull { it.barcode == barcode })
        override suspend fun getAll(): OperationResult<List<CachedProduct>, BarcodeCacheError> = OperationResult.Success(products)
        override suspend fun save(product: CachedProduct, forceOverwrite: Boolean): OperationResult<Boolean, BarcodeCacheError> = OperationResult.Success(true)
        override suspend fun deleteByBarcode(barcode: String): OperationResult<Unit, BarcodeCacheError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, BarcodeCacheError> = OperationResult.Success(Unit)
    }
}
