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

/** Ranked local search output for `FoodSearchScreen`. */
data class LocalSearchOutput(
    val recentHistoryResults: List<FoodSearchResult> = emptyList(),
    val popularBaseResults: List<FoodSearchResult> = emptyList(),
    val hasHistory: Boolean = false,
    val hasTemplates: Boolean = false,
    val localResults: List<FoodSearchResult> = emptyList(),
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
        val hasHistory = corpus.recentMeals.any { it.name.isNotBlank() } || corpus.cachedProducts.isNotEmpty()
        val hasTemplates = corpus.templates.isNotEmpty()

        if (normalizedQuery.isEmpty()) {
            return when (filter) {
                SearchFilter.ALL -> {
                    val sortComparator = compareByDescending<FoodSearchResult> { it.usageCount }
                        .thenByDescending { it.lastUsedEpochMs }
                        .thenBy { it.title.lowercase() }
                    val recentHistory = buildDeduplicatedHistory(corpus.recentMeals, corpus.baseFoods, corpus.templates)
                        .sortedWith(sortComparator)
                        .take(EMPTY_HISTORY_TOP_LIMIT)
                    val popularBase = baseFoodCatalog.getPopularDefaults(POPULAR_DEFAULTS_LIMIT)
                        .map { it.toSearchResult(languageTag) }
                    LocalSearchOutput(
                        recentHistoryResults = recentHistory,
                        popularBaseResults = popularBase,
                        hasHistory = hasHistory,
                        hasTemplates = hasTemplates,
                        localResults = recentHistory + popularBase,
                    )
                }

                SearchFilter.HISTORY -> {
                    val historyResults = buildDeduplicatedHistory(corpus.recentMeals, corpus.baseFoods, corpus.templates)
                    val barcodeResults = corpus.cachedProducts.map { it.toSearchResult() }
                    val combined = (historyResults + barcodeResults)
                        .sortedWith(
                            compareByDescending<FoodSearchResult> { it.usageCount }
                                .thenByDescending { it.lastUsedEpochMs }
                                .thenBy { it.title.lowercase() },
                        )
                        .take(MAX_RESULTS)
                    LocalSearchOutput(
                        hasHistory = hasHistory,
                        hasTemplates = hasTemplates,
                        localResults = combined,
                    )
                }

                SearchFilter.BASE_FOODS -> {
                    val baseResults = corpus.baseFoods
                        .map { it.toSearchResult(languageTag) }
                        .sortedBy { it.title.lowercase() }
                    LocalSearchOutput(
                        hasHistory = hasHistory,
                        hasTemplates = hasTemplates,
                        localResults = baseResults,
                    )
                }

                SearchFilter.TEMPLATES -> {
                    val templateResults = corpus.templates
                        .sortedByDescending { it.lastUsedAtEpochMs ?: it.updatedAtEpochMs }
                        .map { it.toFoodSearchResult() }
                    LocalSearchOutput(
                        hasHistory = hasHistory,
                        hasTemplates = hasTemplates,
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
            hasHistory = hasHistory,
            hasTemplates = hasTemplates,
            localResults = ranked,
        )
    }

    private fun buildCandidatesForFilter(
        corpus: LocalSearchCorpus,
        filter: SearchFilter,
        languageTag: String,
    ): List<SearchableEntry> = buildList {
        if (filter == SearchFilter.ALL || filter == SearchFilter.HISTORY) {
            buildDeduplicatedHistory(corpus.recentMeals, corpus.baseFoods, corpus.templates).forEach { result ->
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
                val result = template.toFoodSearchResult()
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

    /** Converts a [SavedTemplate] into a [FoodSearchResult] for `FoodDetailScreen`. */
    fun toSearchResult(template: SavedTemplate): FoodSearchResult = template.toFoodSearchResult()

    private fun buildDeduplicatedHistory(
        meals: List<LoggedMeal>,
        baseFoods: List<BaseFoodItem>,
        templates: List<SavedTemplate>,
    ): List<FoodSearchResult> {
        if (meals.isEmpty()) return emptyList()
        val baseFoodByNormalizedName = mutableMapOf<String, BaseFoodItem>()
        baseFoods.forEach { food ->
            listOf(food.nameEn, food.nameHu, food.nameSk).forEach { localized ->
                val normalized = SearchTextNormalizer.normalize(localized)
                if (normalized.isNotEmpty() && !baseFoodByNormalizedName.containsKey(normalized)) {
                    baseFoodByNormalizedName[normalized] = food
                }
            }
        }
        val templateByNormalizedName = templates
            .filter { it.name.isNotBlank() }
            .sortedWith(
                compareByDescending<SavedTemplate> { it.portions.isNotEmpty() }
                    .thenByDescending { it.lastUsedAtEpochMs ?: it.updatedAtEpochMs },
            )
            .associateBy { SearchTextNormalizer.normalize(it.name) }
        return meals
            .filter { it.name.isNotBlank() }
            .groupBy { SearchTextNormalizer.normalize(it.name) }
            .values
            .map { group ->
                val latest = group.maxBy { it.loggedAtEpochMs }
                val normalizedKey = SearchTextNormalizer.normalize(latest.name)
                latest.toHistorySearchResult(
                    usageCount = group.size,
                    matchedBaseFood = baseFoodByNormalizedName[normalizedKey],
                    matchedTemplate = templateByNormalizedName[normalizedKey],
                )
            }
    }

    private fun LoggedMeal.toHistorySearchResult(
        usageCount: Int,
        matchedBaseFood: BaseFoodItem?,
        matchedTemplate: SavedTemplate?,
    ): FoodSearchResult {
        val hasGrams = totalGrams > 0.0
        val factor = if (hasGrams) 100.0 / totalGrams else 0.0
        val loggedDefaultG = if (hasGrams) MacroCalculator.roundOneDecimal(totalGrams) else 0.0

        if (hasGrams && matchedTemplate != null && (matchedTemplate.portions.isNotEmpty() || matchedTemplate.isLiquid)) {
            val sortedPortions = matchedTemplate.portions.sortedBy { it.sortOrder }
            val unit = if (matchedTemplate.isLiquid) MeasurementUnit.MILLILITERS else MeasurementUnit.GRAMS
            val presets = buildList {
                sortedPortions.forEach { portion ->
                    val roundedGrams = MacroCalculator.roundOneDecimal(portion.grams)
                    add(
                        SizePreset(
                            id = "template_portion_${portion.uuid}",
                            kind = SizePresetKind.CUSTOM,
                            grams = roundedGrams,
                            displayUnit = unit,
                            displayAmount = roundedGrams,
                            customLabel = portion.label,
                        ),
                    )
                }
                val hasMatchingBase = sortedPortions.any {
                    MacroCalculator.roundOneDecimal(it.grams) == loggedDefaultG
                }
                if (!hasMatchingBase) {
                    add(
                        SizePreset(
                            id = "history_serving",
                            kind = SizePresetKind.SERVING,
                            grams = loggedDefaultG,
                            displayUnit = unit,
                            displayAmount = loggedDefaultG,
                        ),
                    )
                }
            }
            val defaultG = sortedPortions.firstOrNull()
                ?.grams
                ?.let(MacroCalculator::roundOneDecimal)
                ?: loggedDefaultG

            return FoodSearchResult(
                id = "history_$uuid",
                source = FoodSearchSource.HISTORY,
                title = name,
                subtitle = null,
                defaultGrams = defaultG,
                caloriesPer100g = MacroCalculator.roundOneDecimal(totalCaloriesKcal * factor),
                proteinPer100g = MacroCalculator.roundOneDecimal(totalProteinG * factor),
                carbsPer100g = MacroCalculator.roundOneDecimal(totalCarbsG * factor),
                fatPer100g = MacroCalculator.roundOneDecimal(totalFatG * factor),
                portionOptions = listOf(
                    PortionOption(
                        id = "history_last",
                        unit = PortionUnit.SERVING,
                        grams = defaultG,
                        isDefault = true,
                    ),
                ),
                isLiquid = matchedTemplate.isLiquid,
                sizePresets = presets,
                usageCount = usageCount,
                lastUsedEpochMs = loggedAtEpochMs,
                templateUuid = matchedTemplate.uuid,
                historyMeal = this,
            )
        }

        if (hasGrams && matchedBaseFood != null) {
            val matchedTypicalPiece = if (
                matchedBaseFood.typicalUnit == PortionUnit.PIECE ||
                matchedBaseFood.typicalUnit == PortionUnit.SLICE
            ) {
                matchedBaseFood.typicalUnitGrams?.takeIf { it > 0.0 }?.let(MacroCalculator::roundOneDecimal)
            } else {
                null
            }
            val resolvedPresets = matchedBaseFood.sizePresets.ifEmpty {
                matchedBaseFood.buildDefaultPresetsForBaseFood()
            }
            val defaultG = matchedBaseFood.typicalUnitGrams
                ?.takeIf { it > 0.0 }
                ?.let(MacroCalculator::roundOneDecimal)
                ?: loggedDefaultG

            return FoodSearchResult(
                id = "history_$uuid",
                source = FoodSearchSource.HISTORY,
                title = name,
                subtitle = null,
                defaultGrams = defaultG,
                caloriesPer100g = MacroCalculator.roundOneDecimal(totalCaloriesKcal * factor),
                proteinPer100g = MacroCalculator.roundOneDecimal(totalProteinG * factor),
                carbsPer100g = MacroCalculator.roundOneDecimal(totalCarbsG * factor),
                fatPer100g = MacroCalculator.roundOneDecimal(totalFatG * factor),
                portionOptions = matchedBaseFood.buildPortionOptions(),
                category = matchedBaseFood.category,
                isLiquid = matchedBaseFood.isLiquid,
                densityGPerMl = matchedBaseFood.densityGPerMl,
                typicalPieceGrams = matchedTypicalPiece,
                sizePresets = resolvedPresets,
                usageCount = usageCount,
                lastUsedEpochMs = loggedAtEpochMs,
                historyMeal = this,
            )
        }

        val defaultG = loggedDefaultG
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
        val presets = buildList {
            if (hasGrams) {
                add(
                    SizePreset(
                        id = "history_serving",
                        kind = SizePresetKind.SERVING,
                        grams = defaultG,
                        displayUnit = MeasurementUnit.GRAMS,
                        displayAmount = defaultG,
                    ),
                )
                if (defaultG != 100.0) {
                    add(
                        SizePreset(
                            id = "history_100g",
                            kind = SizePresetKind.HUNDRED_G,
                            grams = 100.0,
                            displayUnit = MeasurementUnit.GRAMS,
                            displayAmount = 100.0,
                        ),
                    )
                }
            }
        }
        return FoodSearchResult(
            id = "history_$uuid",
            source = FoodSearchSource.HISTORY,
            title = name,
            subtitle = null,
            defaultGrams = defaultG,
            caloriesPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalCaloriesKcal * factor) else 0.0,
            proteinPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalProteinG * factor) else 0.0,
            carbsPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalCarbsG * factor) else 0.0,
            fatPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalFatG * factor) else 0.0,
            portionOptions = options,
            sizePresets = presets,
            usageCount = usageCount,
            lastUsedEpochMs = loggedAtEpochMs,
            historyMeal = this,
            directTotalCaloriesKcal = if (!hasGrams) totalCaloriesKcal else null,
            directTotalProteinG = if (!hasGrams) totalProteinG else null,
            directTotalCarbsG = if (!hasGrams) totalCarbsG else null,
            directTotalFatG = if (!hasGrams) totalFatG else null,
        )
    }

    private fun SavedTemplate.toFoodSearchResult(): FoodSearchResult {
        val hasGrams = totalGrams > 0.0
        val factor = if (hasGrams) 100.0 / totalGrams else 0.0
        val baseDefaultG = if (hasGrams) MacroCalculator.roundOneDecimal(totalGrams) else 0.0
        val sortedPortions = portions.sortedBy { it.sortOrder }
        val displayUnit = if (isLiquid) MeasurementUnit.MILLILITERS else MeasurementUnit.GRAMS
        val defaultG = if (hasGrams && sortedPortions.isNotEmpty()) {
            MacroCalculator.roundOneDecimal(sortedPortions.first().grams)
        } else {
            baseDefaultG
        }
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
        val presets = buildList {
            if (hasGrams && sortedPortions.isNotEmpty()) {
                sortedPortions.forEach { portion ->
                    val roundedGrams = MacroCalculator.roundOneDecimal(portion.grams)
                    add(
                        SizePreset(
                            id = "template_portion_${portion.uuid}",
                            kind = SizePresetKind.CUSTOM,
                            grams = roundedGrams,
                            displayUnit = displayUnit,
                            displayAmount = roundedGrams,
                            customLabel = portion.label,
                        ),
                    )
                }
                val hasMatchingBase = sortedPortions.any {
                    MacroCalculator.roundOneDecimal(it.grams) == baseDefaultG
                }
                if (!hasMatchingBase) {
                    add(
                        SizePreset(
                            id = "template_serving",
                            kind = SizePresetKind.SERVING,
                            grams = baseDefaultG,
                            displayUnit = displayUnit,
                            displayAmount = baseDefaultG,
                        ),
                    )
                }
            } else if (hasGrams) {
                add(
                    SizePreset(
                        id = "template_serving",
                        kind = SizePresetKind.SERVING,
                        grams = baseDefaultG,
                        displayUnit = displayUnit,
                        displayAmount = baseDefaultG,
                    ),
                )
                if (baseDefaultG != 100.0) {
                    add(
                        SizePreset(
                            id = "template_100g",
                            kind = if (isLiquid) SizePresetKind.HUNDRED_ML else SizePresetKind.HUNDRED_G,
                            grams = 100.0,
                            displayUnit = displayUnit,
                            displayAmount = 100.0,
                        ),
                    )
                }
            }
        }
        return FoodSearchResult(
            id = "template_$uuid",
            source = FoodSearchSource.TEMPLATE,
            title = name,
            subtitle = null,
            defaultGrams = defaultG,
            caloriesPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalCaloriesKcal * factor) else 0.0,
            proteinPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalProteinG * factor) else 0.0,
            carbsPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalCarbsG * factor) else 0.0,
            fatPer100g = if (hasGrams) MacroCalculator.roundOneDecimal(totalFatG * factor) else 0.0,
            portionOptions = options,
            isLiquid = isLiquid,
            sizePresets = presets,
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
        val presets = buildList {
            if (serving != null) {
                val roundedServing = MacroCalculator.roundOneDecimal(serving)
                add(
                    SizePreset(
                        id = "barcode_serving",
                        kind = SizePresetKind.SERVING,
                        grams = roundedServing,
                        displayUnit = MeasurementUnit.GRAMS,
                        displayAmount = roundedServing,
                    ),
                )
            }
            add(
                SizePreset(
                    id = "barcode_100g",
                    kind = SizePresetKind.HUNDRED_G,
                    grams = 100.0,
                    displayUnit = MeasurementUnit.GRAMS,
                    displayAmount = 100.0,
                ),
            )
            if (pack != null && pack != serving && pack != 100.0) {
                val roundedPack = MacroCalculator.roundOneDecimal(pack)
                add(
                    SizePreset(
                        id = "barcode_package",
                        kind = SizePresetKind.PACKAGE,
                        grams = roundedPack,
                        displayUnit = MeasurementUnit.GRAMS,
                        displayAmount = roundedPack,
                    ),
                )
            }
        }
        return FoodSearchResult(
            id = "barcode_$barcode",
            source = FoodSearchSource.CACHED_BARCODE,
            title = productName,
            subtitle = brand?.takeIf { it.isNotBlank() },
            defaultGrams = MacroCalculator.roundOneDecimal(defaultG),
            caloriesPer100g = caloriesPer100g,
            proteinPer100g = proteinPer100g,
            carbsPer100g = carbsPer100g,
            fatPer100g = fatPer100g,
            portionOptions = options,
            sizePresets = presets,
            usageCount = 1,
            lastUsedEpochMs = updatedAtEpochMs,
            cachedProduct = this,
        )
    }

    private fun BaseFoodItem.buildPortionOptions(): List<PortionOption> {
        val unitG = typicalUnitGrams?.takeIf { it > 0.0 }
        val unit = typicalUnit
        return buildList {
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
    }

    private fun BaseFoodItem.toSearchResult(languageTag: String): FoodSearchResult {
        val unitG = typicalUnitGrams?.takeIf { it > 0.0 }
        val unit = typicalUnit
        val defaultG = unitG ?: 100.0
        val options = buildPortionOptions()
        val typicalPiece = if (unit == PortionUnit.PIECE || unit == PortionUnit.SLICE) {
            unitG?.let { MacroCalculator.roundOneDecimal(it) }
        } else {
            null
        }
        val resolvedPresets = if (sizePresets.isNotEmpty()) {
            sizePresets
        } else {
            buildDefaultPresetsForBaseFood()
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
            category = category,
            isLiquid = isLiquid,
            densityGPerMl = densityGPerMl,
            typicalPieceGrams = typicalPiece,
            sizePresets = resolvedPresets,
        )
    }

    private fun BaseFoodItem.buildDefaultPresetsForBaseFood(): List<SizePreset> = buildList {
        val unitG = typicalUnitGrams?.takeIf { it > 0.0 }?.let { MacroCalculator.roundOneDecimal(it) }
        val unit = typicalUnit
        if (unit != null && unitG != null) {
            val kind = when (unit) {
                PortionUnit.PIECE -> SizePresetKind.MEDIUM
                PortionUnit.SLICE -> SizePresetKind.SLICE
                PortionUnit.TABLESPOON -> SizePresetKind.TABLESPOON
                PortionUnit.TEASPOON -> SizePresetKind.TEASPOON
                PortionUnit.CUP -> SizePresetKind.CUP
                PortionUnit.SERVING -> SizePresetKind.SERVING
                PortionUnit.PACKAGE -> SizePresetKind.PACKAGE
            }
            val displayUnit = if (isLiquid) MeasurementUnit.MILLILITERS else MeasurementUnit.GRAMS
            val displayAmount = if (isLiquid) MacroCalculator.roundOneDecimal(unitG / densityGPerMl) else unitG
            add(
                SizePreset(
                    id = "${id}_default",
                    kind = kind,
                    grams = unitG,
                    displayUnit = displayUnit,
                    displayAmount = displayAmount,
                ),
            )
        }
        if (unitG != 100.0) {
            add(
                SizePreset(
                    id = "${id}_100",
                    kind = if (isLiquid) SizePresetKind.HUNDRED_ML else SizePresetKind.HUNDRED_G,
                    grams = 100.0,
                    displayUnit = if (isLiquid) MeasurementUnit.MILLILITERS else MeasurementUnit.GRAMS,
                    displayAmount = 100.0,
                ),
            )
        }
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
        private const val EMPTY_HISTORY_TOP_LIMIT = 8
        private const val POPULAR_DEFAULTS_LIMIT = 12
        private const val MAX_RESULTS = 60
    }
}
