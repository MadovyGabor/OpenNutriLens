package com.mgdevlab.opennutrilens.features.meallogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository

/** In-memory snapshot of all local searchable food sources. */
data class LocalSearchCorpus(
    val recentMeals: List<LoggedMeal> = emptyList(),
    val templates: List<SavedTemplate> = emptyList(),
    val cachedProducts: List<CachedProduct> = emptyList(),
    val baseFoods: List<BaseFoodItem> = emptyList(),
)

/** Ranked local search output for the Search sheet. */
data class LocalSearchOutput(
    val isShowingRecentEmptyState: Boolean,
    val localResults: List<FoodSearchResult>,
)

/**
 * Pure Kotlin unified offline search & "Recent & Frequent" builder across:
 * 1. Logged meal history ([MealRepository])
 * 2. Built-in Central European staples ([BaseFoodCatalog])
 * 3. Locally cached barcodes ([BarcodeCacheRepository])
 * 4. User-created templates ([TemplateRepository])
 */
class SearchLocalFoodsUseCase(
    private val baseFoodCatalog: BaseFoodCatalog,
    private val mealRepository: MealRepository,
    private val templateRepository: TemplateRepository,
    private val barcodeCacheRepository: BarcodeCacheRepository,
) {

    suspend fun loadSnapshot(): LocalSearchCorpus {
        val recentMeals = when (val result = mealRepository.getRecentMeals(limit = RECENT_MEALS_LIMIT)) {
            is OperationResult.Success -> result.data
            is OperationResult.Error -> emptyList()
        }
        val templates = when (val result = templateRepository.getAllTemplates()) {
            is OperationResult.Success -> result.data
            is OperationResult.Error -> emptyList()
        }
        val cachedProducts = when (val result = barcodeCacheRepository.getAll()) {
            is OperationResult.Success -> result.data
            is OperationResult.Error -> emptyList()
        }
        return LocalSearchCorpus(
            recentMeals = recentMeals,
            templates = templates,
            cachedProducts = cachedProducts,
            baseFoods = baseFoodCatalog.getAll(),
        )
    }

    fun filterAndRank(
        corpus: LocalSearchCorpus,
        query: String,
        filter: SearchFilter,
        languageTag: String,
    ): LocalSearchOutput {
        val normalizedQuery = SearchTextNormalizer.normalize(query)

        if (normalizedQuery.isEmpty()) {
            return when (filter) {
                SearchFilter.ALL -> {
                    val recentAndFrequent = buildDeduplicatedHistory(corpus.recentMeals)
                        .sortedWith(
                            compareByDescending<FoodSearchResult> { it.usageCount }
                                .thenByDescending { it.lastUsedEpochMs }
                                .thenBy { it.title.lowercase() },
                        )
                        .take(EMPTY_HISTORY_TOP_LIMIT)
                    val results = if (recentAndFrequent.isNotEmpty()) {
                        recentAndFrequent
                    } else {
                        baseFoodCatalog.getPopularDefaults(POPULAR_DEFAULTS_LIMIT)
                            .map { it.toSearchResult(languageTag) }
                    }
                    LocalSearchOutput(
                        isShowingRecentEmptyState = true,
                        localResults = results,
                    )
                }

                SearchFilter.HISTORY -> {
                    val historyResults = buildDeduplicatedHistory(corpus.recentMeals)
                    val barcodeResults = corpus.cachedProducts.map { it.toSearchResult() }
                    val combined = (historyResults + barcodeResults)
                        .sortedWith(
                            compareByDescending<FoodSearchResult> { it.usageCount }
                                .thenByDescending { it.lastUsedEpochMs }
                                .thenBy { it.title.lowercase() },
                        )
                        .take(MAX_RESULTS)
                    LocalSearchOutput(
                        isShowingRecentEmptyState = false,
                        localResults = combined,
                    )
                }

                SearchFilter.BASE_FOODS -> {
                    val baseResults = corpus.baseFoods
                        .map { it.toSearchResult(languageTag) }
                        .sortedBy { it.title.lowercase() }
                    LocalSearchOutput(
                        isShowingRecentEmptyState = false,
                        localResults = baseResults,
                    )
                }

                SearchFilter.TEMPLATES -> {
                    val templateResults = corpus.templates
                        .sortedByDescending { it.lastUsedAtEpochMs ?: it.updatedAtEpochMs }
                        .map { it.toSearchResult() }
                    LocalSearchOutput(
                        isShowingRecentEmptyState = false,
                        localResults = templateResults,
                    )
                }
            }
        }

        val candidates = buildCandidatesForFilter(corpus, filter, languageTag)
        val ranked = candidates.mapNotNull { entry ->
            val score = SearchTextNormalizer.matchScore(normalizedQuery, entry.normalizedNames)
            if (score <= 0) null else RankedCandidate(entry.result, score)
        }.sortedWith(
            compareByDescending<RankedCandidate> { it.matchScore }
                .thenByDescending { it.result.usageCount }
                .thenByDescending { it.result.lastUsedEpochMs }
                .thenBy { it.result.title.lowercase() },
        ).take(MAX_RESULTS).map { it.result }

        return LocalSearchOutput(
            isShowingRecentEmptyState = false,
            localResults = ranked,
        )
    }

    private fun buildCandidatesForFilter(
        corpus: LocalSearchCorpus,
        filter: SearchFilter,
        languageTag: String,
    ): List<SearchableEntry> = buildList {
        if (filter == SearchFilter.ALL || filter == SearchFilter.HISTORY) {
            buildDeduplicatedHistory(corpus.recentMeals).forEach { result ->
                add(
                    SearchableEntry(
                        result = result,
                        normalizedNames = listOf(SearchTextNormalizer.normalize(result.title)),
                    ),
                )
            }
            corpus.cachedProducts.forEach { product ->
                val result = product.toSearchResult()
                val names = listOfNotNull(
                    product.productName,
                    product.brand?.takeIf { it.isNotBlank() }?.let { "$it ${product.productName}" },
                ).map { SearchTextNormalizer.normalize(it) }
                add(SearchableEntry(result = result, normalizedNames = names))
            }
        }
        if (filter == SearchFilter.ALL || filter == SearchFilter.TEMPLATES) {
            corpus.templates.forEach { template ->
                val result = template.toSearchResult()
                add(
                    SearchableEntry(
                        result = result,
                        normalizedNames = listOf(SearchTextNormalizer.normalize(template.name)),
                    ),
                )
            }
        }
        if (filter == SearchFilter.ALL || filter == SearchFilter.BASE_FOODS) {
            corpus.baseFoods.forEach { food ->
                val result = food.toSearchResult(languageTag)
                val names = food.allSearchableNames().map { SearchTextNormalizer.normalize(it) }
                add(SearchableEntry(result = result, normalizedNames = names))
            }
        }
    }

    private fun buildDeduplicatedHistory(meals: List<LoggedMeal>): List<FoodSearchResult> {
        if (meals.isEmpty()) return emptyList()
        return meals
            .filter { it.name.isNotBlank() }
            .groupBy { SearchTextNormalizer.normalize(it.name) }
            .values
            .map { group ->
                val latest = group.maxBy { it.loggedAtEpochMs }
                latest.toHistorySearchResult(usageCount = group.size)
            }
    }

    private fun LoggedMeal.toHistorySearchResult(usageCount: Int): FoodSearchResult {
        val hasGrams = totalGrams > 0.0
        val factor = if (hasGrams) 100.0 / totalGrams else 0.0
        val defaultG = if (hasGrams) MacroCalculator.roundOneDecimal(totalGrams) else 0.0
        val options = buildList {
            if (hasGrams) {
                add(
                    PortionOption(
                        id = "history_last",
                        unit = PortionUnit.SERVING,
                        grams = defaultG,
                        isDefault = true,
                    ),
                )
                if (defaultG != 100.0) {
                    add(
                        PortionOption(
                            id = "history_100g",
                            unit = null,
                            grams = 100.0,
                            isDefault = false,
                        ),
                    )
                }
            }
        }
        return FoodSearchResult(
            id = "history_${uuid}",
            source = FoodSearchSource.HISTORY,
            title = name,
            subtitle = null,
            defaultGrams = defaultG,
            caloriesPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalCaloriesKcal * factor) else 0.0,
            proteinPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalProteinG * factor) else 0.0,
            carbsPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalCarbsG * factor) else 0.0,
            fatPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalFatG * factor) else 0.0,
            portionOptions = options,
            usageCount = usageCount,
            lastUsedEpochMs = loggedAtEpochMs,
            historyMeal = this,
            directTotalCaloriesKcal = if (!hasGrams) totalCaloriesKcal else null,
            directTotalProteinG = if (!hasGrams) totalProteinG else null,
            directTotalCarbsG = if (!hasGrams) totalCarbsG else null,
            directTotalFatG = if (!hasGrams) totalFatG else null,
        )
    }

    private fun SavedTemplate.toSearchResult(): FoodSearchResult {
        val hasGrams = totalGrams > 0.0
        val factor = if (hasGrams) 100.0 / totalGrams else 0.0
        val defaultG = if (hasGrams) MacroCalculator.roundOneDecimal(totalGrams) else 0.0
        val options = buildList {
            if (hasGrams) {
                add(
                    PortionOption(
                        id = "template_serving",
                        unit = PortionUnit.SERVING,
                        grams = defaultG,
                        isDefault = true,
                    ),
                )
                if (defaultG != 100.0) {
                    add(
                        PortionOption(
                            id = "template_100g",
                            unit = null,
                            grams = 100.0,
                            isDefault = false,
                        ),
                    )
                }
            }
        }
        return FoodSearchResult(
            id = "template_${uuid}",
            source = FoodSearchSource.TEMPLATE,
            title = name,
            subtitle = null,
            defaultGrams = defaultG,
            caloriesPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalCaloriesKcal * factor) else 0.0,
            proteinPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalProteinG * factor) else 0.0,
            carbsPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalCarbsG * factor) else 0.0,
            fatPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalFatG * factor) else 0.0,
            portionOptions = options,
            usageCount = if (lastUsedAtEpochMs != null) 2 else 1,
            lastUsedEpochMs = lastUsedAtEpochMs ?: updatedAtEpochMs,
            templateUuid = uuid,
            template = this,
            directTotalCaloriesKcal = if (!hasGrams) totalCaloriesKcal else null,
            directTotalProteinG = if (!hasGrams) totalProteinG else null,
            directTotalCarbsG = if (!hasGrams) totalCarbsG else null,
            directTotalFatG = if (!hasGrams) totalFatG else null,
        )
    }

    private fun CachedProduct.toSearchResult(): FoodSearchResult {
        val serving = servingWeightG?.takeIf { it > 0.0 }
        val pack = packageWeightG?.takeIf { it > 0.0 }
        val defaultG = serving ?: 100.0
        val options = buildList {
            if (serving != null) {
                add(
                    PortionOption(
                        id = "barcode_serving",
                        unit = PortionUnit.SERVING,
                        grams = MacroCalculator.roundOneDecimal(serving),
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
            if (pack != null && pack != serving && pack != 100.0) {
                add(
                    PortionOption(
                        id = "barcode_package",
                        unit = PortionUnit.PACKAGE,
                        grams = MacroCalculator.roundOneDecimal(pack),
                        isDefault = false,
                    ),
                )
            }
        }
        return FoodSearchResult(
            id = "barcode_${barcode}",
            source = FoodSearchSource.CACHED_BARCODE,
            title = productName,
            subtitle = brand?.takeIf { it.isNotBlank() },
            defaultGrams = MacroCalculator.roundOneDecimal(defaultG),
            caloriesPer100g = caloriesPer100g,
            proteinPer100g = proteinPer100g,
            carbsPer100g = carbsPer100g,
            fatPer100g = fatPer100g,
            portionOptions = options,
            usageCount = 1,
            lastUsedEpochMs = updatedAtEpochMs,
            cachedProduct = this,
        )
    }

    private fun BaseFoodItem.toSearchResult(languageTag: String): FoodSearchResult {
        val unitG = typicalUnitGrams?.takeIf { it > 0.0 }
        val unit = typicalUnit
        val defaultG = unitG ?: 100.0
        val options = buildList {
            if (unit != null && unitG != null) {
                add(
                    PortionOption(
                        id = "base_unit",
                        unit = unit,
                        grams = MacroCalculator.roundOneDecimal(unitG),
                        isDefault = true,
                    ),
                )
            }
            if (unitG != 100.0) {
                add(
                    PortionOption(
                        id = "base_100g",
                        unit = null,
                        grams = 100.0,
                        isDefault = unit == null || unitG == null,
                    ),
                )
            }
        }
        return FoodSearchResult(
            id = "base_$id",
            source = FoodSearchSource.BASE_FOOD,
            title = localizedName(languageTag),
            subtitle = null,
            defaultGrams = MacroCalculator.roundOneDecimal(defaultG),
            caloriesPer100g = caloriesPer100g,
            proteinPer100g = proteinPer100g,
            carbsPer100g = carbsPer100g,
            fatPer100g = fatPer100g,
            portionOptions = options,
        )
    }

    private data class SearchableEntry(
        val result: FoodSearchResult,
        val normalizedNames: List<String>,
    )

    private data class RankedCandidate(
        val result: FoodSearchResult,
        val matchScore: Int,
    )

    companion object {
        private const val RECENT_MEALS_LIMIT = 150
        private const val EMPTY_HISTORY_TOP_LIMIT = 20
        private const val POPULAR_DEFAULTS_LIMIT = 12
        private const val MAX_RESULTS = 60
    }
}
