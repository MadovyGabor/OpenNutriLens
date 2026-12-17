package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.meallogger.data.StaticBaseFoodCatalog
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogManualMealUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogSearchResultUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualAmountUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.MeasurementUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.SaveMealAsTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchLocalFoodsUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SizePresetKind
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerEffect
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerMessage
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MealLoggerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val today = LocalDate(2026, 6, 17)
    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-06-17T12:00:00Z")
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun twoStepSearchToDetailSupportsUnitsPieceStepperPresetsAndMultiAdd() = runTest(testDispatcher) {
        val mealRepo = FakeMealRepo()
        val vm = createViewModel(mealRepo = mealRepo)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.StartSession(LoggerEntryMode.SEARCH, MealSlot.BREAKFAST, today, "en"))
        advanceUntilIdle()

        // Search for Crescent roll (Kifli, 50g/pc with S/M/L presets)
        vm.onIntent(MealLoggerIntent.UpdateSearchQuery("kifli"))
        val kifli = vm.state.value.search.localResults.first()
        vm.onIntent(MealLoggerIntent.SelectFoodForDetail(kifli, pickerMode = false))

        assertEquals(MeasurementUnit.PIECE, vm.state.value.detail.selectedUnit)
        assertEquals("1", vm.state.value.detail.pieceQuantityInput)
        assertEquals("50", vm.state.value.detail.gramsPerPieceInput)

        // Stepper +5 -> 6 pcs = 300g
        repeat(5) { vm.onIntent(MealLoggerIntent.StepDetailPieceQuantity(1)) }
        assertEquals("6", vm.state.value.detail.pieceQuantityInput)
        assertEquals(300.0, vm.state.value.detail.computedGrams())

        // Selecting Large preset (65g) keeps 6 pcs -> 390g
        val largePreset = kifli.sizePresets.first { it.kind == SizePresetKind.LARGE }
        vm.onIntent(MealLoggerIntent.SelectDetailSizePreset(largePreset))
        assertEquals("6", vm.state.value.detail.pieceQuantityInput)
        assertEquals(390.0, vm.state.value.detail.computedGrams())

        // Confirm add -> pops back & shows banner for 2.5s
        vm.onIntent(MealLoggerIntent.ConfirmFoodDetail)
        runCurrent()

        assertEquals(MealLoggerEffect.PopBack, vm.effects.first())
        assertEquals(1, vm.state.value.search.sessionAddedCount)
        assertEquals(kifli.title, vm.state.value.search.lastAddedName)
        assertEquals(390.0, mealRepo.mealsFlow.value.first().totalGrams)

        advanceTimeBy(2600)
        runCurrent()
        assertNull(vm.state.value.search.lastAddedName)

        // Liquid unit switching (ml <-> l <-> g)
        vm.onIntent(MealLoggerIntent.UpdateSearchQuery("milk"))
        val milk = vm.state.value.search.localResults.first { it.isLiquid }
        vm.onIntent(MealLoggerIntent.SelectFoodForDetail(milk, pickerMode = false))
        assertEquals(MeasurementUnit.MILLILITERS, vm.state.value.detail.selectedUnit)
        vm.onIntent(MealLoggerIntent.SelectDetailUnit(MeasurementUnit.LITERS))
        assertEquals("0.25", vm.state.value.detail.amountInput)
        assertEquals(250.0, vm.state.value.detail.computedGrams())
    }

    @Test
    fun manualEntryLogsSingleItemWithUnitToggleAndAutoKcal() = runTest(testDispatcher) {
        val mealRepo = FakeMealRepo()
        val templateRepo = FakeTemplateRepo()
        val vm = createViewModel(mealRepo = mealRepo, templateRepo = templateRepo)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.StartSession(LoggerEntryMode.MANUAL, MealSlot.LUNCH, today, "en"))
        vm.onIntent(MealLoggerIntent.UpdateManualName("Protein Shake"))
        vm.onIntent(MealLoggerIntent.UpdateManualAmount("300"))
        vm.onIntent(MealLoggerIntent.SelectManualAmountUnit(ManualAmountUnit.MILLILITERS))
        vm.onIntent(MealLoggerIntent.UpdateManualProtein("30"))
        vm.onIntent(MealLoggerIntent.UpdateManualCarbs("40"))
        vm.onIntent(MealLoggerIntent.UpdateManualFat("10"))
        assertEquals("370", vm.state.value.manual.caloriesInput)

        // Manual override pauses auto-kcal; clearing resumes auto-kcal
        vm.onIntent(MealLoggerIntent.UpdateManualCalories("500"))
        vm.onIntent(MealLoggerIntent.UpdateManualProtein("40"))
        assertEquals("500", vm.state.value.manual.caloriesInput)
        vm.onIntent(MealLoggerIntent.UpdateManualCalories(""))
        assertEquals("410", vm.state.value.manual.caloriesInput)

        vm.onIntent(MealLoggerIntent.ToggleSaveAsTemplate)
        vm.onIntent(MealLoggerIntent.SubmitManualMeal)
        advanceUntilIdle()

        assertEquals(1, mealRepo.mealsFlow.value.size)
        assertEquals(300.0, mealRepo.mealsFlow.value.first().totalGrams)
        assertEquals(1, templateRepo.templatesFlow.value.size)
        assertEquals(
            MealLoggerEffect.ShowMessage(MealLoggerMessage.MEAL_AND_TEMPLATE_SAVED, "Protein Shake"),
            vm.effects.first(),
        )
        assertEquals(MealLoggerEffect.PopBack, vm.effects.first())
    }

    @Test
    fun templateComposerBuildsCompositeTemplateFromPickerAndManualDialog() = runTest(testDispatcher) {
        val mealRepo = FakeMealRepo()
        val templateRepo = FakeTemplateRepo()
        val vm = createViewModel(mealRepo = mealRepo, templateRepo = templateRepo)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.StartTemplateComposer(MealSlot.LUNCH))
        vm.onIntent(MealLoggerIntent.UpdateComposerName("Schnitzel & Rice"))

        // 1. Pick ingredient via FoodSearch(pickerMode = true) -> FoodDetail(pickerMode = true)
        vm.onIntent(MealLoggerIntent.StartPickerSearch("en"))
        advanceUntilIdle()
        vm.onIntent(MealLoggerIntent.UpdateSearchQuery("white rice"))
        val rice = vm.state.value.search.localResults.first()
        vm.onIntent(MealLoggerIntent.SelectFoodForDetail(rice, pickerMode = true))
        vm.onIntent(MealLoggerIntent.ConfirmFoodDetail)
        assertEquals(MealLoggerEffect.PopToTemplateComposer, vm.effects.first())
        assertEquals(1, vm.state.value.templateComposer.ingredients.size)

        // 2. Add manual ingredient via dialog
        vm.onIntent(MealLoggerIntent.OpenComposerManualIngredient)
        vm.onIntent(MealLoggerIntent.UpdateComposerManualIngredientName("Breaded Schnitzel"))
        vm.onIntent(MealLoggerIntent.UpdateComposerManualIngredientGrams("180"))
        vm.onIntent(MealLoggerIntent.UpdateComposerManualIngredientProtein("32"))
        vm.onIntent(MealLoggerIntent.UpdateComposerManualIngredientCarbs("18"))
        vm.onIntent(MealLoggerIntent.UpdateComposerManualIngredientFat("14"))
        vm.onIntent(MealLoggerIntent.ConfirmComposerManualIngredient)
        assertNull(vm.state.value.templateComposer.manualIngredientDraft)
        assertEquals(2, vm.state.value.templateComposer.ingredients.size)

        // 3. Submit composite template
        vm.onIntent(MealLoggerIntent.SubmitTemplateComposer)
        advanceUntilIdle()

        assertEquals(1, templateRepo.templatesFlow.value.size)
        val saved = templateRepo.templatesFlow.value.first()
        assertEquals("Schnitzel & Rice", saved.name)
        assertEquals(2, saved.items.size)
        assertEquals(
            MealLoggerEffect.ShowMessage(MealLoggerMessage.TEMPLATE_CREATED, "Schnitzel & Rice"),
            vm.effects.first(),
        )
        assertEquals(MealLoggerEffect.PopBack, vm.effects.first())
    }

    @Test
    fun templatesScreenSearchesOnlyUserTemplatesLogsInOneTapAndDeletesWithConfirmation() = runTest(testDispatcher) {
        val mealRepo = FakeMealRepo()
        val template1 = SavedTemplate(
            uuid = "tpl-1",
            name = "My Morning Oats",
            defaultMealSlot = MealSlot.BREAKFAST,
            totalGrams = 200.0,
            totalCaloriesKcal = 350.0,
            totalProteinG = 20.0,
            totalCarbsG = 45.0,
            totalFatG = 8.0,
            createdAtEpochMs = 100L,
            updatedAtEpochMs = 100L,
        )
        val templateRepo = FakeTemplateRepo(listOf(template1))
        val vm = createViewModel(mealRepo = mealRepo, templateRepo = templateRepo)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.StartSession(LoggerEntryMode.TEMPLATES, MealSlot.BREAKFAST, today, "en"))
        vm.onIntent(MealLoggerIntent.UpdateTemplateQuery("kifli"))
        assertTrue(vm.state.value.templates.templates.isEmpty())

        vm.onIntent(MealLoggerIntent.UpdateTemplateQuery("morning"))
        assertEquals(1, vm.state.value.templates.templates.size)

        vm.onIntent(MealLoggerIntent.LogTemplate(template1))
        advanceUntilIdle()
        assertEquals(1, mealRepo.mealsFlow.value.size)
        assertEquals(
            MealLoggerEffect.ShowMessage(MealLoggerMessage.TEMPLATE_LOGGED, "My Morning Oats"),
            vm.effects.first(),
        )
        assertEquals(MealLoggerEffect.PopBack, vm.effects.first())

        // Delete with confirmation
        vm.onIntent(MealLoggerIntent.RequestDeleteTemplate(template1))
        assertNotNull(vm.state.value.templates.pendingDeleteTemplate)
        vm.onIntent(MealLoggerIntent.ConfirmDeleteTemplate)
        advanceUntilIdle()
        assertTrue(templateRepo.templatesFlow.value.isEmpty())
    }

    private fun createViewModel(
        mealRepo: FakeMealRepo = FakeMealRepo(),
        templateRepo: FakeTemplateRepo = FakeTemplateRepo(),
    ): MealLoggerViewModel {
        var idSeq = 1
        val saveAsTemplate = SaveMealAsTemplateUseCase(templateRepo, fixedClock) { "tpl-${idSeq++}" }
        return MealLoggerViewModel(
            searchLocalFoodsUseCase = SearchLocalFoodsUseCase(
                baseFoodCatalog = StaticBaseFoodCatalog(),
                mealRepository = mealRepo,
                templateRepository = templateRepo,
                barcodeCacheRepository = FakeBarcodeRepo(),
            ),
            logManualMealUseCase = LogManualMealUseCase(mealRepo, saveAsTemplate, fixedClock) { "man-${idSeq++}" },
            logSearchResultUseCase = LogSearchResultUseCase(mealRepo, templateRepo, fixedClock) { "sr-${idSeq++}" },
            logTemplateUseCase = LogTemplateUseCase(mealRepo, templateRepo, fixedClock) { "tl-${idSeq++}" },
            createTemplateUseCase = CreateTemplateUseCase(templateRepo, fixedClock) { "ct-${idSeq++}" },
            templateRepository = templateRepo,
        )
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

    private class FakeTemplateRepo(initial: List<SavedTemplate> = emptyList()) : TemplateRepository {
        val templatesFlow = MutableStateFlow(initial)
        override fun observeTemplates(): Flow<List<SavedTemplate>> = templatesFlow
        override suspend fun getTemplateByUuid(uuid: String): OperationResult<SavedTemplate?, MealError> = OperationResult.Success(templatesFlow.value.firstOrNull { it.uuid == uuid })
        override suspend fun getAllTemplates(): OperationResult<List<SavedTemplate>, MealError> = OperationResult.Success(templatesFlow.value)
        override suspend fun upsertTemplate(template: SavedTemplate): OperationResult<Unit, MealError> {
            templatesFlow.value = templatesFlow.value.filterNot { it.uuid == template.uuid } + template
            return OperationResult.Success(Unit)
        }
        override suspend fun markTemplateUsed(uuid: String, usedAtEpochMs: Long): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun deleteTemplate(uuid: String): OperationResult<Unit, MealError> {
            templatesFlow.value = templatesFlow.value.filterNot { it.uuid == uuid }
            return OperationResult.Success(Unit)
        }
        override suspend fun clearAll(): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
    }

    private class FakeBarcodeRepo : BarcodeCacheRepository {
        override suspend fun getByBarcode(barcode: String): OperationResult<CachedProduct?, BarcodeCacheError> = OperationResult.Success(null)
        override suspend fun getAll(): OperationResult<List<CachedProduct>, BarcodeCacheError> = OperationResult.Success(emptyList())
        override suspend fun save(product: CachedProduct, forceOverwrite: Boolean): OperationResult<Boolean, BarcodeCacheError> = OperationResult.Success(true)
        override suspend fun deleteByBarcode(barcode: String): OperationResult<Unit, BarcodeCacheError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, BarcodeCacheError> = OperationResult.Success(Unit)
    }
}
