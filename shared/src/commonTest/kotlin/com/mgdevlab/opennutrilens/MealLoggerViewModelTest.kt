package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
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
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogManualMealUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogSearchResultUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SaveMealAsTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchLocalFoodsUseCase
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ActiveLoggerSheet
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
    fun openingEachEntryModeActivatesDedicatedSheetAndUpdatesSlot() = runTest(testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.Open(LoggerEntryMode.SEARCH, MealSlot.BREAKFAST, today, "en"))
        advanceUntilIdle()
        assertEquals(ActiveLoggerSheet.SEARCH, vm.state.value.activeSheet)
        assertEquals(MealSlot.BREAKFAST, vm.state.value.selectedSlot)

        vm.onIntent(MealLoggerIntent.SelectSlot(MealSlot.SNACK))
        assertEquals(MealSlot.SNACK, vm.state.value.selectedSlot)

        vm.onIntent(MealLoggerIntent.Open(LoggerEntryMode.MANUAL, MealSlot.LUNCH, today, "en"))
        assertEquals(ActiveLoggerSheet.MANUAL, vm.state.value.activeSheet)

        vm.onIntent(MealLoggerIntent.Open(LoggerEntryMode.TEMPLATES, MealSlot.DINNER, today, "en"))
        assertEquals(ActiveLoggerSheet.TEMPLATES, vm.state.value.activeSheet)

        vm.onIntent(MealLoggerIntent.Open(LoggerEntryMode.AI_PHOTO_VOICE, MealSlot.LUNCH, today, "en"))
        assertEquals(ActiveLoggerSheet.COMING_SOON_AI, vm.state.value.activeSheet)

        vm.onIntent(MealLoggerIntent.Open(LoggerEntryMode.BARCODE, MealSlot.LUNCH, today, "en"))
        assertEquals(ActiveLoggerSheet.COMING_SOON_BARCODE, vm.state.value.activeSheet)
    }

    @Test
    fun searchMultiAddKeepsSearchSheetOpenAndUpdatesSessionCount() = runTest(testDispatcher) {
        val mealRepo = FakeMealRepo()
        val vm = createViewModel(mealRepo = mealRepo)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.Open(LoggerEntryMode.SEARCH, MealSlot.BREAKFAST, today, "en"))
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.UpdateSearchQuery("kifli"))
        val firstResult = vm.state.value.search.localResults.first()
        vm.onIntent(MealLoggerIntent.ToggleSearchResultExpanded(firstResult))
        assertNotNull(vm.state.value.search.expandedPortion)

        vm.onIntent(MealLoggerIntent.AddExpandedSearchResult)
        runCurrent()

        assertEquals(ActiveLoggerSheet.SEARCH, vm.state.value.activeSheet)
        assertEquals(1, vm.state.value.search.sessionAddedCount)
        assertEquals(firstResult.title, vm.state.value.search.lastAddedName)
        assertNull(vm.state.value.search.expandedPortion)
        assertEquals(1, mealRepo.mealsFlow.value.size)

        advanceTimeBy(2600)
        runCurrent()
        assertNull(vm.state.value.search.lastAddedName)
    }

    @Test
    fun manualAutoKcalCompositeBuilderAndCloseOnSaveWork() = runTest(testDispatcher) {
        val mealRepo = FakeMealRepo()
        val templateRepo = FakeTemplateRepo()
        val vm = createViewModel(mealRepo = mealRepo, templateRepo = templateRepo)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.Open(LoggerEntryMode.MANUAL, MealSlot.LUNCH, today, "en"))
        vm.onIntent(MealLoggerIntent.UpdateManualName("Test Meal"))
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

        // Composite ingredients builder
        vm.onIntent(MealLoggerIntent.ToggleIngredientsExpanded)
        val firstId = vm.state.value.manual.ingredients.first().id
        vm.onIntent(MealLoggerIntent.UpdateIngredientName(firstId, "Chicken"))
        vm.onIntent(MealLoggerIntent.UpdateIngredientGrams(firstId, "150"))
        vm.onIntent(MealLoggerIntent.UpdateIngredientProtein(firstId, "30"))
        vm.onIntent(MealLoggerIntent.ToggleSaveAsTemplate)
        vm.onIntent(MealLoggerIntent.SubmitManualMeal)
        advanceUntilIdle()

        assertNull(vm.state.value.activeSheet)
        assertEquals(1, mealRepo.mealsFlow.value.size)
        assertEquals(1, mealRepo.mealsFlow.value.first().items.size)
        assertEquals(1, templateRepo.templatesFlow.value.size)
        assertEquals(
            MealLoggerEffect.ShowMessage(MealLoggerMessage.MEAL_AND_TEMPLATE_SAVED, "Test Meal"),
            vm.effects.first(),
        )
    }

    @Test
    fun templatesSheetSearchesOnlyUserTemplatesLogsInOneTapAndDeletesWithConfirmation() = runTest(testDispatcher) {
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

        vm.onIntent(MealLoggerIntent.Open(LoggerEntryMode.TEMPLATES, MealSlot.BREAKFAST, today, "en"))
        vm.onIntent(MealLoggerIntent.UpdateTemplateQuery("kifli"))
        assertTrue(vm.state.value.templates.templates.isEmpty(), "Base foods must never appear in Templates sheet")

        vm.onIntent(MealLoggerIntent.UpdateTemplateQuery("morning"))
        assertEquals(1, vm.state.value.templates.templates.size)

        vm.onIntent(MealLoggerIntent.LogTemplate(template1))
        advanceUntilIdle()
        assertNull(vm.state.value.activeSheet)
        assertEquals(1, mealRepo.mealsFlow.value.size)

        // Delete with confirmation
        vm.onIntent(MealLoggerIntent.Open(LoggerEntryMode.TEMPLATES, MealSlot.BREAKFAST, today, "en"))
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
        override suspend fun getByBarcode(barcode: String): OperationResult<CachedProduct?, com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError> = OperationResult.Success(null)
        override suspend fun getAll(): OperationResult<List<CachedProduct>, com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError> = OperationResult.Success(emptyList())
        override suspend fun save(product: CachedProduct, forceOverwrite: Boolean): OperationResult<Boolean, com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError> = OperationResult.Success(true)
        override suspend fun deleteByBarcode(barcode: String): OperationResult<Unit, com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError> = OperationResult.Success(Unit)
    }
}
