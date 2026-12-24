package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealItem
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateItem
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateIngredientInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.domain.FoodSearchSource
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogManualMealUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogSearchResultUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualAmountUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualMealInput
import com.mgdevlab.opennutrilens.features.meallogger.domain.ResolveDefaultMealSlotUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SaveMealAsTemplateUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class MealLoggerDomainUseCasesTest {

    private val fixedDate = LocalDate(2026, 6, 17)
    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-06-17T12:00:00Z")
    }

    @Test
    fun resolveDefaultMealSlotCoversExactMinuteBoundaries() {
        val resolver = ResolveDefaultMealSlotUseCase()
        assertEquals(MealSlot.DINNER, resolver(4, 59))
        assertEquals(MealSlot.BREAKFAST, resolver(5, 0))
        assertEquals(MealSlot.BREAKFAST, resolver(10, 29))
        assertEquals(MealSlot.LUNCH, resolver(10, 30))
        assertEquals(MealSlot.LUNCH, resolver(14, 59))
        assertEquals(MealSlot.SNACK, resolver(15, 0))
        assertEquals(MealSlot.SNACK, resolver(17, 29))
        assertEquals(MealSlot.DINNER, resolver(17, 30))
    }

    @Test
    fun macroCalculatorComputesAutoCaloriesAndScalesPer100g() {
        assertEquals(370.0, MacroCalculator.autoCaloriesKcal(30.0, 40.0, 10.0))
        assertEquals(142.5, MacroCalculator.scalePer100g(285.0, 50.0))
    }

    @Test
    fun logManualMealHandlesSingleItemValidationAndTemplateCreation() = runTest {
        val mealRepo = FakeMealRepo()
        val templateRepo = FakeTemplateRepo()
        var idSeq = 1
        val saveAsTemplate = SaveMealAsTemplateUseCase(templateRepo, fixedClock) { "tpl-${idSeq++}" }
        val logManual = LogManualMealUseCase(mealRepo, saveAsTemplate, fixedClock, uuidGenerator = { "meal-${idSeq++}" })

        // Blank name rejected
        val invalid = logManual(
            ManualMealInput(
                localDate = fixedDate,
                mealSlot = MealSlot.LUNCH,
                name = "   ",
                grams = 100.0,
                caloriesKcal = 200.0,
                proteinG = 10.0,
                carbsG = 20.0,
                fatG = 8.0,
            ),
        )
        assertTrue(invalid is OperationResult.Error)

        // Single-item meal + save as template
        val single = logManual(
            ManualMealInput(
                localDate = fixedDate,
                mealSlot = MealSlot.DINNER,
                name = "Protein Shake",
                grams = 250.0,
                amountUnit = ManualAmountUnit.MILLILITERS,
                caloriesKcal = 220.0,
                proteinG = 30.0,
                carbsG = 15.0,
                fatG = 4.0,
                saveAsTemplate = true,
            ),
        )
        assertTrue(single is OperationResult.Success)
        assertEquals(250.0, single.data.totalGrams)
        assertEquals(220.0, single.data.totalCaloriesKcal)
        assertEquals(1, mealRepo.mealsFlow.value.size)
        assertEquals(1, templateRepo.templatesFlow.value.size)
    }

    @Test
    fun createTemplateUseCaseValidatesAndRecomputesCompositeTotals() = runTest {
        val templateRepo = FakeTemplateRepo()
        var idSeq = 1
        val createTemplate = CreateTemplateUseCase(templateRepo, fixedClock) { "ct-${idSeq++}" }

        val blankName = createTemplate(
            CreateTemplateInput(
                name = " ",
                defaultMealSlot = MealSlot.LUNCH,
                ingredients = listOf(CreateTemplateIngredientInput("Rice", 150.0, 195.0, 4.0, 42.0, 0.5)),
            ),
        )
        assertTrue(blankName is OperationResult.Error)

        val emptyIngredients = createTemplate(
            CreateTemplateInput(
                name = "Empty",
                defaultMealSlot = MealSlot.LUNCH,
                ingredients = emptyList(),
            ),
        )
        assertTrue(emptyIngredients is OperationResult.Error)

        val valid = createTemplate(
            CreateTemplateInput(
                name = "Chicken & Rice",
                defaultMealSlot = MealSlot.LUNCH,
                ingredients = listOf(
                    CreateTemplateIngredientInput("Chicken breast", 150.0, 165.0, 34.5, 0.0, 2.2),
                    CreateTemplateIngredientInput("White rice", 150.0, 195.0, 4.0, 42.0, 0.5),
                ),
            ),
        )
        assertTrue(valid is OperationResult.Success)
        assertEquals(300.0, valid.data.totalGrams)
        assertEquals(360.0, valid.data.totalCaloriesKcal)
        assertEquals(2, valid.data.items.size)
        assertEquals(1, templateRepo.templatesFlow.value.size)
    }

    @Test
    fun logSearchResultScalesSourcesAndMarksTemplateUsed() = runTest {
        val mealRepo = FakeMealRepo()
        val templateRepo = FakeTemplateRepo()
        val template = SavedTemplate(
            uuid = "t-1",
            name = "Protein Oats",
            defaultMealSlot = MealSlot.BREAKFAST,
            totalGrams = 200.0,
            totalCaloriesKcal = 400.0,
            totalProteinG = 30.0,
            totalCarbsG = 50.0,
            totalFatG = 8.0,
            createdAtEpochMs = 100L,
            updatedAtEpochMs = 100L,
            items = listOf(
                TemplateItem("ti-1", "Oats", 100.0, 372.0, 13.5, 60.0, 7.0),
            ),
        )
        templateRepo.upsertTemplate(template)
        var idSeq = 1
        val useCase = LogSearchResultUseCase(mealRepo, templateRepo, fixedClock, uuidGenerator = { "sr-${idSeq++}" })

        // Base food scaled to 50g
        val baseRes = useCase(
            result = FoodSearchResult(
                id = "base_kifli",
                source = FoodSearchSource.BASE_FOOD,
                title = "Kifli",
                defaultGrams = 50.0,
                caloriesPer100g = 285.0,
                proteinPer100g = 8.5,
                carbsPer100g = 54.0,
                fatPer100g = 3.5,
                portionOptions = emptyList(),
            ),
            grams = 50.0,
            localDate = fixedDate,
            mealSlot = MealSlot.BREAKFAST,
        )
        assertTrue(baseRes is OperationResult.Success)
        assertEquals(MealSource.MANUAL, baseRes.data.source)
        assertEquals(142.5, baseRes.data.totalCaloriesKcal)

        // Cached barcode
        val barcodeRes = useCase(
            result = FoodSearchResult(
                id = "barcode_1",
                source = FoodSearchSource.CACHED_BARCODE,
                title = "Bar",
                defaultGrams = 40.0,
                caloriesPer100g = 400.0,
                proteinPer100g = 20.0,
                carbsPer100g = 40.0,
                fatPer100g = 15.0,
                portionOptions = emptyList(),
            ),
            grams = 40.0,
            localDate = fixedDate,
            mealSlot = MealSlot.SNACK,
        )
        assertTrue(barcodeRes is OperationResult.Success)
        assertEquals(MealSource.BARCODE, barcodeRes.data.source)

        // Template from search
        val tplRes = useCase(
            result = FoodSearchResult(
                id = "template_t-1",
                source = FoodSearchSource.TEMPLATE,
                title = template.name,
                defaultGrams = 200.0,
                caloriesPer100g = 200.0,
                proteinPer100g = 15.0,
                carbsPer100g = 25.0,
                fatPer100g = 4.0,
                portionOptions = emptyList(),
                templateUuid = template.uuid,
                template = template,
            ),
            grams = 200.0,
            localDate = fixedDate,
            mealSlot = MealSlot.BREAKFAST,
        )
        assertTrue(tplRes is OperationResult.Success)
        assertEquals(MealSource.TEMPLATE, tplRes.data.source)
        assertEquals(fixedClock.now().toEpochMilliseconds(), templateRepo.lastMarkedUsedAt)
    }

    @Test
    fun logTemplateAndSaveMealAsTemplateRoundTripCorrectly() = runTest {
        val mealRepo = FakeMealRepo()
        val templateRepo = FakeTemplateRepo()
        var idSeq = 1
        val saveAsTemplate = SaveMealAsTemplateUseCase(templateRepo, fixedClock) { "gen-${idSeq++}" }
        val logTemplate = LogTemplateUseCase(mealRepo, templateRepo, fixedClock, uuidGenerator = { "log-${idSeq++}" })

        val originalMeal = LoggedMeal(
            uuid = "orig-1",
            localDate = fixedDate,
            mealSlot = MealSlot.LUNCH,
            name = "Salmon Bowl",
            source = MealSource.MANUAL,
            totalGrams = 300.0,
            totalCaloriesKcal = 500.0,
            totalProteinG = 35.0,
            totalCarbsG = 45.0,
            totalFatG = 18.0,
            loggedAtEpochMs = 100L,
            updatedAtEpochMs = 100L,
            items = listOf(MealItem("mi-1", "Salmon", 150.0, 312.0, 30.6, 0.0, 20.1)),
        )

        val savedTpl = saveAsTemplate(originalMeal)
        assertTrue(savedTpl is OperationResult.Success)
        assertNotEquals("mi-1", savedTpl.data.items.first().uuid)

        val logged = logTemplate(savedTpl.data, fixedDate, MealSlot.DINNER)
        assertTrue(logged is OperationResult.Success)
        assertEquals(MealSource.TEMPLATE, logged.data.source)
        assertEquals(MealSlot.DINNER, logged.data.mealSlot)
        assertEquals(fixedClock.now().toEpochMilliseconds(), templateRepo.lastMarkedUsedAt)
    }

    private class FakeMealRepo : MealRepository {
        val mealsFlow = MutableStateFlow<List<LoggedMeal>>(emptyList())
        override fun observeMealsForDate(date: LocalDate): Flow<List<LoggedMeal>> = mealsFlow
        override fun observeRecentMeals(limit: Int): Flow<List<LoggedMeal>> = mealsFlow
        override suspend fun getRecentMeals(limit: Int): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(mealsFlow.value)
        override suspend fun getMealByUuid(uuid: String): OperationResult<LoggedMeal?, MealError> = OperationResult.Success(mealsFlow.value.firstOrNull { it.uuid == uuid })
        override suspend fun getMealByHealthConnectRecordId(recordId: String): OperationResult<LoggedMeal?, MealError> = OperationResult.Success(null)
        override suspend fun getAllMeals(): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(mealsFlow.value)
        override suspend fun upsertMeal(meal: LoggedMeal): OperationResult<Unit, MealError> {
            mealsFlow.value = mealsFlow.value.filterNot { it.uuid == meal.uuid } + meal
            return OperationResult.Success(Unit)
        }
        override suspend fun upsertIfNewer(meal: LoggedMeal): OperationResult<Boolean, MealError> = OperationResult.Success(true)
        override suspend fun deleteMeal(uuid: String): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
    }

    private class FakeTemplateRepo : TemplateRepository {
        val templatesFlow = MutableStateFlow<List<SavedTemplate>>(emptyList())
        var lastMarkedUsedAt: Long? = null
        override fun observeTemplates(): Flow<List<SavedTemplate>> = templatesFlow
        override suspend fun getTemplateByUuid(uuid: String): OperationResult<SavedTemplate?, MealError> = OperationResult.Success(templatesFlow.value.firstOrNull { it.uuid == uuid })
        override suspend fun getAllTemplates(): OperationResult<List<SavedTemplate>, MealError> = OperationResult.Success(templatesFlow.value)
        override suspend fun upsertTemplate(template: SavedTemplate): OperationResult<Unit, MealError> {
            templatesFlow.value = templatesFlow.value.filterNot { it.uuid == template.uuid } + template
            return OperationResult.Success(Unit)
        }
        override suspend fun markTemplateUsed(uuid: String, usedAtEpochMs: Long): OperationResult<Unit, MealError> {
            lastMarkedUsedAt = usedAtEpochMs
            return OperationResult.Success(Unit)
        }
        override suspend fun deleteTemplate(uuid: String): OperationResult<Unit, MealError> {
            templatesFlow.value = templatesFlow.value.filterNot { it.uuid == uuid }
            return OperationResult.Success(Unit)
        }
        override suspend fun clearAll(): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
    }
}
