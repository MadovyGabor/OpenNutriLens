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
import com.mgdevlab.opennutrilens.features.meals.domain.TemplatePortion
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.meallogger.data.StaticBaseFoodCatalog
import com.mgdevlab.opennutrilens.features.meallogger.domain.BaseFoodCategory
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchSource
import com.mgdevlab.opennutrilens.features.meallogger.domain.PortionOptionKind
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchLocalFoodsUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchTextNormalizer
import com.mgdevlab.opennutrilens.features.meallogger.domain.buildDetailPortionOptions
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

        // 1. Empty history shows popular base foods (recentHistoryResults empty, popularBaseResults = 12)
        val emptyHistoryUseCase = SearchLocalFoodsUseCase(
            baseFoodCatalog = catalog,
            mealRepository = FakeMealRepository(emptyList()),
            templateRepository = FakeTemplateRepository(emptyList()),
            barcodeCacheRepository = FakeBarcodeCacheRepository(emptyList()),
        )
        val emptyCorpus = emptyHistoryUseCase.loadSnapshot()
        val fallbackOut = emptyHistoryUseCase.filterAndRank(emptyCorpus, "", SearchFilter.ALL, "hu")
        assertTrue(fallbackOut.recentHistoryResults.isEmpty())
        assertEquals(12, fallbackOut.popularBaseResults.size)
        assertFalse(fallbackOut.hasHistory)
        assertFalse(fallbackOut.hasTemplates)
        assertEquals(12, fallbackOut.localResults.size)
        assertTrue(fallbackOut.localResults.all { it.source == FoodSearchSource.BASE_FOOD })

        val emptyHistoryFilter = emptyHistoryUseCase.filterAndRank(emptyCorpus, "", SearchFilter.HISTORY, "hu")
        assertTrue(emptyHistoryFilter.localResults.isEmpty())

        // 2. Non-empty history deduplicates AND ALWAYS keeps popular base foods below
        val useCase = SearchLocalFoodsUseCase(
            baseFoodCatalog = catalog,
            mealRepository = FakeMealRepository(recentMeals),
            templateRepository = FakeTemplateRepository(templates),
            barcodeCacheRepository = FakeBarcodeCacheRepository(cachedBarcodes),
        )
        val corpus = useCase.loadSnapshot()
        val recentOut = useCase.filterAndRank(corpus, "", SearchFilter.ALL, "en")
        assertTrue(recentOut.hasHistory)
        assertTrue(recentOut.hasTemplates)
        assertEquals(2, recentOut.recentHistoryResults.size)
        assertEquals("Oatmeal", recentOut.recentHistoryResults.first().title)
        assertEquals(2, recentOut.recentHistoryResults.first().usageCount)
        assertEquals(12, recentOut.popularBaseResults.size)
        assertEquals(14, recentOut.localResults.size)

        // 3. Cross-language search: query "kifli" in "sk" locale returns "Rožok"
        val crossLang = useCase.filterAndRank(corpus, "kifli", SearchFilter.BASE_FOODS, "sk")
        assertTrue(crossLang.recentHistoryResults.isEmpty())
        assertTrue(crossLang.popularBaseResults.isEmpty())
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

    @Test
    fun buildDetailPortionOptionsCoversKifliRiceMilkAndDirectTotalHistory() = runTest {
        val useCase = SearchLocalFoodsUseCase(
            baseFoodCatalog = catalog,
            mealRepository = FakeMealRepository(
                listOf(
                    LoggedMeal(
                        uuid = "direct-1",
                        localDate = LocalDate(2026, 6, 17),
                        mealSlot = MealSlot.SNACK,
                        name = "Mystery Snack",
                        source = MealSource.MANUAL,
                        totalGrams = 0.0,
                        totalCaloriesKcal = 180.0,
                        totalProteinG = 5.0,
                        totalCarbsG = 20.0,
                        totalFatG = 8.0,
                        loggedAtEpochMs = 1000L,
                        updatedAtEpochMs = 1000L,
                    ),
                ),
            ),
            templateRepository = FakeTemplateRepository(emptyList()),
            barcodeCacheRepository = FakeBarcodeCacheRepository(emptyList()),
        )
        val corpus = useCase.loadSnapshot()

        // Kifli: SMALL (40g), MEDIUM (50g), LARGE (65g), and 1 g
        val kifli = useCase.filterAndRank(corpus, "kifli", SearchFilter.BASE_FOODS, "en").localResults.first()
        val kifliOptions = buildDetailPortionOptions(kifli)
        assertTrue(kifliOptions.any { it.kind == PortionOptionKind.SMALL && it.gramsPerUnit == 40.0 })
        assertTrue(kifliOptions.any { it.kind == PortionOptionKind.MEDIUM && it.gramsPerUnit == 50.0 })
        assertTrue(kifliOptions.any { it.kind == PortionOptionKind.LARGE && it.gramsPerUnit == 65.0 })
        assertTrue(kifliOptions.any { it.kind == PortionOptionKind.GRAM && it.gramsPerUnit == 1.0 })

        // Cooked white rice: SERVING (150g), enriched SMALL/LARGE, and 1 g
        val rice = useCase.filterAndRank(corpus, "white rice", SearchFilter.BASE_FOODS, "en").localResults.first()
        val riceOptions = buildDetailPortionOptions(rice)
        assertTrue(riceOptions.any { it.kind == PortionOptionKind.SERVING && it.gramsPerUnit == 150.0 })
        assertTrue(riceOptions.any { it.kind == PortionOptionKind.SMALL })
        assertTrue(riceOptions.any { it.kind == PortionOptionKind.LARGE })
        assertTrue(riceOptions.any { it.kind == PortionOptionKind.GRAM && it.gramsPerUnit == 1.0 })

        // Milk (liquid): GLASS/CUP, 1 ml, and 1 g
        val milk = useCase.filterAndRank(corpus, "milk", SearchFilter.BASE_FOODS, "en")
            .localResults.first { it.isLiquid }
        val milkOptions = buildDetailPortionOptions(milk)
        assertTrue(milkOptions.any { it.kind == PortionOptionKind.GLASS || it.kind == PortionOptionKind.CUP })
        assertTrue(milkOptions.any { it.kind == PortionOptionKind.MILLILITER })
        assertTrue(milkOptions.any { it.kind == PortionOptionKind.GRAM && it.gramsPerUnit == 1.0 })

        // Direct-total (0 g) history meal: single SERVING option without division by zero
        val mystery = useCase.filterAndRank(corpus, "mystery", SearchFilter.HISTORY, "en").localResults.first()
        val mysteryOptions = buildDetailPortionOptions(mystery)
        assertEquals(1, mysteryOptions.size)
        assertEquals(PortionOptionKind.SERVING, mysteryOptions.first().kind)
        assertEquals(0.0, mysteryOptions.first().gramsPerUnit)
    }

    @Test
    fun historyItemsMatchingBaseFoodsPreservePortionOptionsCategoryAndLiquidMetadata() = runTest {
        val today = LocalDate(2026, 6, 17)
        val useCase = SearchLocalFoodsUseCase(
            baseFoodCatalog = catalog,
            mealRepository = FakeMealRepository(
                listOf(
                    LoggedMeal(
                        uuid = "hist-zsemle",
                        localDate = today,
                        mealSlot = MealSlot.BREAKFAST,
                        name = "Zsemle",
                        source = MealSource.MANUAL,
                        totalGrams = 225.0,
                        totalCaloriesKcal = 618.75,
                        totalProteinG = 20.25,
                        totalCarbsG = 119.25,
                        totalFatG = 6.75,
                        loggedAtEpochMs = 3000L,
                        updatedAtEpochMs = 3000L,
                    ),
                    LoggedMeal(
                        uuid = "hist-milk",
                        localDate = today,
                        mealSlot = MealSlot.BREAKFAST,
                        name = "Félzsíros tej 1.5%",
                        source = MealSource.MANUAL,
                        totalGrams = 250.0,
                        totalCaloriesKcal = 115.0,
                        totalProteinG = 8.5,
                        totalCarbsG = 12.3,
                        totalFatG = 3.8,
                        loggedAtEpochMs = 2000L,
                        updatedAtEpochMs = 2000L,
                    ),
                    LoggedMeal(
                        uuid = "hist-custom",
                        localDate = today,
                        mealSlot = MealSlot.LUNCH,
                        name = "Homemade Stew",
                        source = MealSource.MANUAL,
                        totalGrams = 320.0,
                        totalCaloriesKcal = 410.0,
                        totalProteinG = 28.0,
                        totalCarbsG = 34.0,
                        totalFatG = 18.0,
                        loggedAtEpochMs = 1000L,
                        updatedAtEpochMs = 1000L,
                    ),
                ),
            ),
            templateRepository = FakeTemplateRepository(emptyList()),
            barcodeCacheRepository = FakeBarcodeCacheRepository(emptyList()),
        )
        val corpus = useCase.loadSnapshot()
        val historyItems = useCase.filterAndRank(corpus, "", SearchFilter.HISTORY, "hu").localResults

        val zsemle = historyItems.first { it.title == "Zsemle" }
        assertEquals(FoodSearchSource.HISTORY, zsemle.source)
        assertEquals(1, zsemle.usageCount)
        assertEquals(BaseFoodCategory.BAKERY_GRAINS, zsemle.category)
        assertFalse(zsemle.isLiquid)
        assertTrue(zsemle.sizePresets.isNotEmpty())
        val zsemleOptions = buildDetailPortionOptions(zsemle)
        assertTrue(zsemleOptions.size >= 3, "Expected full Zsemle portion options, got $zsemleOptions")
        assertTrue(zsemleOptions.any { it.kind == PortionOptionKind.GRAM && it.gramsPerUnit == 1.0 })
        assertTrue(zsemleOptions.any { it.kind != PortionOptionKind.GRAM && it.gramsPerUnit != 225.0 })

        val milk = historyItems.first { it.title == "Félzsíros tej 1.5%" }
        assertEquals(FoodSearchSource.HISTORY, milk.source)
        assertEquals(BaseFoodCategory.DAIRY_EGGS, milk.category)
        assertTrue(milk.isLiquid)
        assertTrue(milk.densityGPerMl > 0.0)
        val milkOptions = buildDetailPortionOptions(milk)
        assertTrue(milkOptions.any { it.kind == PortionOptionKind.GLASS || it.kind == PortionOptionKind.CUP })
        assertTrue(milkOptions.any { it.kind == PortionOptionKind.MILLILITER })
        assertTrue(milkOptions.any { it.kind == PortionOptionKind.GRAM && it.gramsPerUnit == 1.0 })

        val custom = historyItems.first { it.title == "Homemade Stew" }
        assertEquals(null, custom.category)
        assertFalse(custom.isLiquid)
        val customOptions = buildDetailPortionOptions(custom)
        assertTrue(customOptions.any { it.kind == PortionOptionKind.SERVING && it.gramsPerUnit == 320.0 })
    }

    @Test
    fun savedTemplateCustomPortionsSupportSameWeightDifferentLabelsAndLiquidUnits() = runTest {
        val liquidTemplate = SavedTemplate(
            uuid = "tpl-shake",
            name = "Whey Shake",
            defaultMealSlot = MealSlot.SNACK,
            totalGrams = 100.0,
            totalCaloriesKcal = 120.0,
            totalProteinG = 24.0,
            totalCarbsG = 3.0,
            totalFatG = 1.5,
            createdAtEpochMs = 1000L,
            updatedAtEpochMs = 1000L,
            isLiquid = true,
            portions = listOf(
                TemplatePortion(uuid = "p-a", label = "1 scoop", grams = 30.0, sortOrder = 0),
                TemplatePortion(uuid = "p-b", label = "1 bar", grams = 30.0, sortOrder = 1),
            ),
        )
        val useCase = SearchLocalFoodsUseCase(
            baseFoodCatalog = catalog,
            mealRepository = FakeMealRepository(emptyList()),
            templateRepository = FakeTemplateRepository(listOf(liquidTemplate)),
            barcodeCacheRepository = FakeBarcodeCacheRepository(emptyList()),
        )

        val result = useCase.toSearchResult(liquidTemplate)
        assertTrue(result.isLiquid)
        assertEquals(30.0, result.defaultGrams)

        val options = buildDetailPortionOptions(result)
        val customOptions = options.filter { it.kind == PortionOptionKind.CUSTOM }
        assertEquals(2, customOptions.size)
        assertEquals(listOf("1 scoop", "1 bar"), customOptions.map { it.customLabel })
        assertTrue(options.any { it.kind == PortionOptionKind.MILLILITER })
        assertTrue(options.any { it.kind == PortionOptionKind.GRAM })
    }

    @Test
    fun historyItemInheritsCustomPortionsFromMatchingTemplateOverBaseFoodCatalog() = runTest {
        val today = LocalDate(2026, 6, 17)
        val template = SavedTemplate(
            uuid = "tpl-zsemle",
            name = "Zsemle",
            defaultMealSlot = MealSlot.BREAKFAST,
            totalGrams = 100.0,
            totalCaloriesKcal = 275.0,
            totalProteinG = 9.0,
            totalCarbsG = 53.0,
            totalFatG = 3.0,
            createdAtEpochMs = 2000L,
            updatedAtEpochMs = 2000L,
            isLiquid = false,
            portions = listOf(
                TemplatePortion(uuid = "tp-1", label = "Half roll", grams = 30.0, sortOrder = 0),
                TemplatePortion(uuid = "tp-2", label = "Bakery roll", grams = 60.0, sortOrder = 1),
            ),
        )
        val meal = LoggedMeal(
            uuid = "m-zsemle",
            localDate = today,
            mealSlot = MealSlot.BREAKFAST,
            name = "Zsemle",
            source = MealSource.MANUAL,
            totalGrams = 60.0,
            totalCaloriesKcal = 165.0,
            totalProteinG = 5.4,
            totalCarbsG = 31.8,
            totalFatG = 1.8,
            loggedAtEpochMs = 3000L,
            updatedAtEpochMs = 3000L,
        )
        val useCase = SearchLocalFoodsUseCase(
            baseFoodCatalog = catalog,
            mealRepository = FakeMealRepository(listOf(meal)),
            templateRepository = FakeTemplateRepository(listOf(template)),
            barcodeCacheRepository = FakeBarcodeCacheRepository(emptyList()),
        )
        val corpus = useCase.loadSnapshot()
        val historyItem = useCase.filterAndRank(corpus, "", SearchFilter.HISTORY, "hu").localResults.first()

        assertEquals(FoodSearchSource.HISTORY, historyItem.source)
        assertEquals(30.0, historyItem.defaultGrams)
        assertEquals("tpl-zsemle", historyItem.templateUuid)
        val options = buildDetailPortionOptions(historyItem)
        val customLabels = options.filter { it.kind == PortionOptionKind.CUSTOM }.map { it.customLabel }
        assertEquals(listOf("Half roll", "Bakery roll"), customLabels)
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
