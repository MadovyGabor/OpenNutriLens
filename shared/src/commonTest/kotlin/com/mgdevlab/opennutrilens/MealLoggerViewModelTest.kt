package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeSource
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsClient
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsError
import com.mgdevlab.opennutrilens.features.barcode.domain.ProductUnit
import com.mgdevlab.opennutrilens.features.barcode.domain.SearchOpenFoodFactsUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplatePortion
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.meallogger.data.StaticBaseFoodCatalog
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.DailyConsumedMacros
import com.mgdevlab.opennutrilens.features.meallogger.domain.DailyMacroTargets
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogManualMealUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogSearchResultUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualAmountUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.PortionOptionKind
import com.mgdevlab.opennutrilens.features.meallogger.domain.SaveMealAsTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchFilter
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchLocalFoodsUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.toFoodSearchResult
import com.mgdevlab.opennutrilens.features.meallogger.presentation.CustomPortionPresetKind
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualValidationError
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerEffect
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerMessage
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerViewModel
import com.mgdevlab.opennutrilens.features.meallogger.presentation.OnlineSearchState
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileError
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import kotlin.math.roundToInt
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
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
    fun twoStepSearchToDetailSupportsUnifiedPortionDropdownAndPopToDashboard() = runTest(testDispatcher) {
        val mealRepo = FakeMealRepo()
        val vm = createViewModel(mealRepo = mealRepo)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.StartSession(LoggerEntryMode.SEARCH, MealSlot.BREAKFAST, today, "en"))
        advanceUntilIdle()

        // Search for Crescent roll (Kifli, 50g/pc with S/M/L presets)
        vm.onIntent(MealLoggerIntent.UpdateSearchQuery("kifli"))
        val kifli = vm.state.value.search.localResults.first()
        vm.onIntent(MealLoggerIntent.SelectFoodForDetail(kifli, pickerMode = false))

        assertEquals(PortionOptionKind.MEDIUM, vm.state.value.detail.selectedOption?.kind)
        assertEquals("1", vm.state.value.detail.quantityInput)
        assertEquals(50.0, vm.state.value.detail.computedGrams())

        // Update quantity to "2" -> keeps MEDIUM (50 g) selected
        vm.onIntent(MealLoggerIntent.UpdateDetailQuantity("2"))
        assertEquals(PortionOptionKind.MEDIUM, vm.state.value.detail.selectedOption?.kind)
        assertEquals(100.0, vm.state.value.detail.computedGrams())

        // Select LARGE (65 g) -> keeps LARGE selected and keeps "2" (130 g)
        val largeOption = vm.state.value.detail.portionOptions.first { it.kind == PortionOptionKind.LARGE }
        vm.onIntent(MealLoggerIntent.SelectDetailPortionOption(largeOption.id))
        assertEquals(PortionOptionKind.LARGE, vm.state.value.detail.selectedOption?.kind)
        assertEquals("2", vm.state.value.detail.quantityInput)
        assertEquals(130.0, vm.state.value.detail.computedGrams())

        // Switch to 1 g -> prefills "130"; typing "173" computes 173 g
        val gramOption = vm.state.value.detail.portionOptions.first { it.kind == PortionOptionKind.GRAM }
        vm.onIntent(MealLoggerIntent.SelectDetailPortionOption(gramOption.id))
        assertEquals(PortionOptionKind.GRAM, vm.state.value.detail.selectedOption?.kind)
        assertEquals("130", vm.state.value.detail.quantityInput)
        vm.onIntent(MealLoggerIntent.UpdateDetailQuantity("173"))
        assertEquals(173.0, vm.state.value.detail.computedGrams())

        // Switching back to MEDIUM resets quantityInput to "1" (50 g), avoiding 173 * 50 g
        val mediumOption = vm.state.value.detail.portionOptions.first { it.kind == PortionOptionKind.MEDIUM }
        vm.onIntent(MealLoggerIntent.SelectDetailPortionOption(mediumOption.id))
        assertEquals(PortionOptionKind.MEDIUM, vm.state.value.detail.selectedOption?.kind)
        assertEquals("1", vm.state.value.detail.quantityInput)
        assertEquals(50.0, vm.state.value.detail.computedGrams())

        val expectedKcal = kifli.macrosForGrams(50.0).caloriesKcal.roundToInt()

        // Confirm add -> emits ShowMessage with kcal and PopToDashboard
        vm.onIntent(MealLoggerIntent.ConfirmFoodDetail)
        runCurrent()

        assertEquals(
            MealLoggerEffect.ShowMessage(
                message = MealLoggerMessage.MEAL_LOGGED,
                mealName = kifli.title,
                caloriesKcal = expectedKcal,
            ),
            vm.effects.first(),
        )
        assertEquals(MealLoggerEffect.PopToDashboard, vm.effects.first())
        assertEquals(50.0, mealRepo.mealsFlow.value.first().totalGrams)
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
            MealLoggerEffect.ShowMessage(
                message = MealLoggerMessage.MEAL_AND_TEMPLATE_SAVED,
                mealName = "Protein Shake",
                caloriesKcal = 410,
            ),
            vm.effects.first(),
        )
        assertEquals(MealLoggerEffect.PopToDashboard, vm.effects.first())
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
            MealLoggerEffect.ShowMessage(
                message = MealLoggerMessage.TEMPLATE_LOGGED,
                mealName = "My Morning Oats",
                caloriesKcal = 350,
            ),
            vm.effects.first(),
        )
        assertEquals(MealLoggerEffect.PopToDashboard, vm.effects.first())

        // Delete with confirmation
        vm.onIntent(MealLoggerIntent.RequestDeleteTemplate(template1))
        assertNotNull(vm.state.value.templates.pendingDeleteTemplate)
        vm.onIntent(MealLoggerIntent.ConfirmDeleteTemplate)
        advanceUntilIdle()
        assertTrue(templateRepo.templatesFlow.value.isEmpty())
    }

    @Test
    fun dailyTargetsAndDailyConsumedReactToRepositories() = runTest(testDispatcher) {
        val mealRepo = FakeMealRepo()
        mealRepo.upsertMeal(
            LoggedMeal(
                uuid = "m-freq-1",
                localDate = today,
                mealSlot = MealSlot.BREAKFAST,
                name = "Oats",
                source = MealSource.MANUAL,
                totalGrams = 100.0,
                totalCaloriesKcal = 350.0,
                totalProteinG = 12.0,
                totalCarbsG = 60.0,
                totalFatG = 7.0,
                loggedAtEpochMs = 1000L,
                updatedAtEpochMs = 1000L,
            ),
        )
        mealRepo.upsertMeal(
            LoggedMeal(
                uuid = "m-recent",
                localDate = today,
                mealSlot = MealSlot.LUNCH,
                name = "Salmon Bowl",
                source = MealSource.MANUAL,
                totalGrams = 300.0,
                totalCaloriesKcal = 550.0,
                totalProteinG = 35.0,
                totalCarbsG = 45.0,
                totalFatG = 22.0,
                loggedAtEpochMs = 5000L,
                updatedAtEpochMs = 5000L,
            ),
        )
        val profileRepo = FakeProfileRepo()
        val vm = createViewModel(mealRepo = mealRepo, profileRepo = profileRepo)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.StartSession(LoggerEntryMode.SEARCH, MealSlot.LUNCH, today, "en"))
        advanceUntilIdle()

        // Default targets when profile emits null
        assertEquals(DailyMacroTargets(), vm.state.value.dailyTargets)

        // Daily consumed sums meals emitted for the date
        assertEquals(
            DailyConsumedMacros(caloriesKcal = 900.0, proteinG = 47.0, carbsG = 105.0, fatG = 29.0),
            vm.state.value.dailyConsumed,
        )

        // Emit custom daily goals and verify reactive update
        profileRepo.goalsFlow.value = DailyGoals(
            effectiveFromDate = today,
            caloriesKcal = 2400,
            proteinG = 180,
            carbsG = 250,
            fatG = 80,
            updatedAtEpochMs = 1000L,
        )
        advanceUntilIdle()
        assertEquals(
            DailyMacroTargets(caloriesKcal = 2400, proteinG = 180, carbsG = 250, fatG = 80),
            vm.state.value.dailyTargets,
        )

        // Blank search ALL keeps both recent history and popular base foods
        assertEquals(2, vm.state.value.search.recentHistoryResults.size)
        assertEquals(12, vm.state.value.search.popularBaseResults.size)
    }

    @Test
    fun manualEntryCustomPortionsPresetsDialogValidationAndSubmitPersistCorrectly() = runTest(testDispatcher) {
        val mealRepo = FakeMealRepo()
        val templateRepo = FakeTemplateRepo()
        val vm = createViewModel(mealRepo = mealRepo, templateRepo = templateRepo)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.StartSession(LoggerEntryMode.MANUAL, MealSlot.BREAKFAST, today, "en"))
        vm.onIntent(MealLoggerIntent.UpdateManualName("Almond Milk"))
        vm.onIntent(MealLoggerIntent.UpdateManualAmount("100"))
        vm.onIntent(MealLoggerIntent.SelectManualAmountUnit(ManualAmountUnit.MILLILITERS))
        vm.onIntent(MealLoggerIntent.UpdateManualProtein("1"))
        vm.onIntent(MealLoggerIntent.UpdateManualCarbs("2"))
        vm.onIntent(MealLoggerIntent.UpdateManualFat("1.5"))
        vm.onIntent(MealLoggerIntent.ToggleSaveAsTemplate)

        // Add preset chips
        vm.onIntent(MealLoggerIntent.AddManualCustomPortionPreset("1 pc", CustomPortionPresetKind.PIECE))
        vm.onIntent(MealLoggerIntent.AddManualCustomPortionPreset("Small", CustomPortionPresetKind.SMALL))
        vm.onIntent(MealLoggerIntent.AddManualCustomPortionPreset("Large", CustomPortionPresetKind.LARGE))
        vm.onIntent(MealLoggerIntent.AddManualCustomPortionPreset("Package", CustomPortionPresetKind.PACKAGE))
        assertEquals(4, vm.state.value.manual.customPortions.size)

        // Remove package & edit Small weight
        val smallId = vm.state.value.manual.customPortions[1].id
        val pkgId = vm.state.value.manual.customPortions[3].id
        vm.onIntent(MealLoggerIntent.RemoveManualCustomPortion(pkgId))
        assertEquals(3, vm.state.value.manual.customPortions.size)
        vm.onIntent(MealLoggerIntent.UpdateManualCustomPortionWeight(smallId, "150"))
        assertEquals("150", vm.state.value.manual.customPortions[1].gramsInput)

        // Add custom portion via dialog
        vm.onIntent(MealLoggerIntent.OpenCustomPortionDialog)
        vm.onIntent(MealLoggerIntent.UpdateCustomPortionDialogLabel("1 mug"))
        vm.onIntent(MealLoggerIntent.UpdateCustomPortionDialogWeight("250"))
        vm.onIntent(MealLoggerIntent.ConfirmCustomPortionDialog)
        assertNull(vm.state.value.manual.customPortionDialog)
        assertEquals(4, vm.state.value.manual.customPortions.size)

        // Validation: zero base amount with custom portions -> INVALID_GRAMS
        vm.onIntent(MealLoggerIntent.UpdateManualAmount("0"))
        vm.onIntent(MealLoggerIntent.SubmitManualMeal)
        assertEquals(ManualValidationError.INVALID_GRAMS, vm.state.value.manual.validationError)

        // Validation: zero portion weight -> INVALID_CUSTOM_PORTIONS
        vm.onIntent(MealLoggerIntent.UpdateManualAmount("100"))
        vm.onIntent(MealLoggerIntent.UpdateManualCustomPortionWeight(smallId, "0"))
        vm.onIntent(MealLoggerIntent.SubmitManualMeal)
        assertEquals(ManualValidationError.INVALID_CUSTOM_PORTIONS, vm.state.value.manual.validationError)

        // Fix weight and submit
        vm.onIntent(MealLoggerIntent.UpdateManualCustomPortionWeight(smallId, "150"))
        vm.onIntent(MealLoggerIntent.SubmitManualMeal)
        advanceUntilIdle()

        val saved = templateRepo.templatesFlow.value.single()
        assertTrue(saved.isLiquid)
        assertEquals(4, saved.portions.size)
        assertEquals("1 mug", saved.portions.last().label)
        assertEquals(250.0, saved.portions.last().grams)
    }

    @Test
    fun selectTemplateForDetailScalesQuantityByCustomPortionGrams() = runTest(testDispatcher) {
        val template = SavedTemplate(
            uuid = "tpl-protein",
            name = "Whey Isolate",
            defaultMealSlot = MealSlot.SNACK,
            totalGrams = 100.0,
            totalCaloriesKcal = 380.0,
            totalProteinG = 85.0,
            totalCarbsG = 5.0,
            totalFatG = 2.0,
            createdAtEpochMs = 1000L,
            updatedAtEpochMs = 1000L,
            portions = listOf(
                TemplatePortion(uuid = "p1", label = "1 scoop", grams = 30.0, sortOrder = 0),
                TemplatePortion(uuid = "p2", label = "Heaping scoop", grams = 40.0, sortOrder = 1),
            ),
        )
        val vm = createViewModel(templateRepo = FakeTemplateRepo(listOf(template)))
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.SelectTemplateForDetail(template))
        assertEquals(PortionOptionKind.CUSTOM, vm.state.value.detail.selectedOption?.kind)
        assertEquals("1 scoop", vm.state.value.detail.selectedOption?.customLabel)
        assertEquals("1", vm.state.value.detail.quantityInput)
        assertEquals(30.0, vm.state.value.detail.computedGrams())

        vm.onIntent(MealLoggerIntent.UpdateDetailQuantity("2"))
        assertEquals(60.0, vm.state.value.detail.computedGrams())
        assertEquals(228.0, vm.state.value.detail.liveMacros()?.caloriesKcal)
    }

    @Test
    fun onlineOffSearchDebouncesCachesOnSelectAndHandlesQuickPortions() = runTest(testDispatcher) {
        val offProduct = CachedProduct(
            barcode = "5991111222233",
            productName = "Mizo Laktózmentes Tej",
            brand = "Mizo",
            caloriesPer100g = 47.0,
            proteinPer100g = 3.2,
            carbsPer100g = 4.7,
            fatPer100g = 1.5,
            servingWeightG = 250.0,
            packageWeightG = 1000.0,
            source = BarcodeSource.OPEN_FOOD_FACTS,
            unit = ProductUnit.ML,
            cachedAtEpochMs = 1000L,
            updatedAtEpochMs = 1000L,
        )
        val barcodeRepo = FakeBarcodeRepo()
        val offClient = FakeOffClient(searchResult = OperationResult.Success(listOf(offProduct)))
        val vm = createViewModel(barcodeRepo = barcodeRepo, offClient = offClient)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.StartSession(LoggerEntryMode.SEARCH, MealSlot.BREAKFAST, today, "hu"))
        advanceUntilIdle()

        // Short query (< 3 chars) stays Idle
        vm.onIntent(MealLoggerIntent.UpdateSearchQuery("te"))
        advanceUntilIdle()
        assertEquals(OnlineSearchState.Idle, vm.state.value.search.onlineSearch)
        assertEquals(0, offClient.searchCalls)

        // Switching to non-ALL filter keeps online search Idle
        vm.onIntent(MealLoggerIntent.SelectSearchFilter(SearchFilter.BASE_FOODS))
        vm.onIntent(MealLoggerIntent.UpdateSearchQuery("mizo"))
        advanceUntilIdle()
        assertEquals(OnlineSearchState.Idle, vm.state.value.search.onlineSearch)

        // Switching back to ALL with >= 3 chars triggers search after debounce
        vm.onIntent(MealLoggerIntent.SelectSearchFilter(SearchFilter.ALL))
        testScheduler.advanceTimeBy(MealLoggerViewModel.ONLINE_SEARCH_DEBOUNCE_MS + 50L)
        advanceUntilIdle()
        assertEquals(1, offClient.searchCalls)
        val success = vm.state.value.search.onlineSearch as OnlineSearchState.Success
        assertEquals("5991111222233", success.results.single().cachedProduct?.barcode)

        // Selecting opens detail WITHOUT caching into local barcode history until actually logged
        vm.onIntent(MealLoggerIntent.SelectFoodForDetail(success.results.single(), pickerMode = false))
        advanceUntilIdle()
        assertNull(barcodeRepo.stored["5991111222233"])

        // Confirming/logging caches the product locally
        vm.onIntent(MealLoggerIntent.ConfirmFoodDetail)
        advanceUntilIdle()
        assertNotNull(barcodeRepo.stored["5991111222233"])

        // Quick-portion selection sets exact option + quantity
        val mlOption = vm.state.value.detail.portionOptions.first { it.kind == PortionOptionKind.MILLILITER }
        vm.onIntent(MealLoggerIntent.SelectDetailQuickPortion(mlOption.id, "100"))
        assertEquals(mlOption.id, vm.state.value.detail.selectedOptionId)
        assertEquals("100", vm.state.value.detail.quantityInput)

        // Refresh after editing product updates active detail state
        val edited = offProduct.copy(productName = "Mizo Tej (Edited)", isUserOverride = true)
        vm.onIntent(MealLoggerIntent.RefreshFoodDetailProduct(edited))
        advanceUntilIdle()
        assertEquals("Mizo Tej (Edited)", vm.state.value.detail.result?.title)
    }

    @Test
    fun onlineOffSearchErrorDoesNotClearLocalResults() = runTest(testDispatcher) {
        val offClient = FakeOffClient(searchResult = OperationResult.Error(OpenFoodFactsError.OfflineOrNetwork))
        val vm = createViewModel(offClient = offClient)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.StartSession(LoggerEntryMode.SEARCH, MealSlot.BREAKFAST, today, "en"))
        vm.onIntent(MealLoggerIntent.UpdateSearchQuery("kifli"))
        testScheduler.advanceTimeBy(MealLoggerViewModel.ONLINE_SEARCH_DEBOUNCE_MS + 50L)
        advanceUntilIdle()

        assertTrue(vm.state.value.search.localResults.isNotEmpty())
        assertEquals(OnlineSearchState.Error(isOffline = true), vm.state.value.search.onlineSearch)
    }

    @Test
    fun onlineOffTimeoutMapsToNonOfflineError() = runTest(testDispatcher) {
        val offClient = FakeOffClient(searchResult = OperationResult.Error(OpenFoodFactsError.Timeout))
        val vm = createViewModel(offClient = offClient)
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.StartSession(LoggerEntryMode.SEARCH, MealSlot.BREAKFAST, today, "hu"))
        vm.onIntent(MealLoggerIntent.UpdateSearchQuery("kefir"))
        testScheduler.advanceTimeBy(MealLoggerViewModel.ONLINE_SEARCH_DEBOUNCE_MS + 50L)
        advanceUntilIdle()

        assertEquals(OnlineSearchState.Error(isOffline = false), vm.state.value.search.onlineSearch)
    }

    @Test
    fun rapidSearchQueryUpdateIgnoresStaleInFlightFailure() = runTest(testDispatcher) {
        val firstCallGate = kotlinx.coroutines.CompletableDeferred<Unit>()
        var callCount = 0
        val offClient = object : OpenFoodFactsClient {
            override suspend fun fetchByBarcode(
                barcode: String,
                languageTag: String,
            ): OperationResult<CachedProduct, OpenFoodFactsError> = OperationResult.Error(OpenFoodFactsError.NotFound)

            override suspend fun searchProducts(
                query: String,
                languageTag: String,
                pageSize: Int,
            ): OperationResult<List<CachedProduct>, OpenFoodFactsError> {
                callCount++
                return if (callCount == 1) {
                    firstCallGate.await()
                    OperationResult.Error(OpenFoodFactsError.OfflineOrNetwork)
                } else {
                    OperationResult.Success(
                        listOf(
                            CachedProduct(
                                barcode = "777",
                                productName = "Fresh Kefir",
                                caloriesPer100g = 52.0,
                                proteinPer100g = 3.2,
                                carbsPer100g = 4.0,
                                fatPer100g = 2.5,
                                source = BarcodeSource.OPEN_FOOD_FACTS,
                                cachedAtEpochMs = 1L,
                                updatedAtEpochMs = 1L,
                            ),
                        ),
                    )
                }
            }
        }
        val vm = MealLoggerViewModel(
            searchLocalFoodsUseCase = SearchLocalFoodsUseCase(
                baseFoodCatalog = StaticBaseFoodCatalog(),
                mealRepository = FakeMealRepo(),
                templateRepository = FakeTemplateRepo(),
                barcodeCacheRepository = FakeBarcodeRepo(),
            ),
            searchOpenFoodFactsUseCase = SearchOpenFoodFactsUseCase(offClient),
            barcodeCacheRepository = FakeBarcodeRepo(),
            logManualMealUseCase = LogManualMealUseCase(FakeMealRepo(), SaveMealAsTemplateUseCase(FakeTemplateRepo(), fixedClock) { "t1" }, fixedClock, uuidGenerator = { "m1" }),
            logSearchResultUseCase = LogSearchResultUseCase(FakeMealRepo(), FakeTemplateRepo(), fixedClock, uuidGenerator = { "s1" }),
            logTemplateUseCase = LogTemplateUseCase(FakeMealRepo(), FakeTemplateRepo(), fixedClock, uuidGenerator = { "l1" }),
            createTemplateUseCase = CreateTemplateUseCase(FakeTemplateRepo(), fixedClock) { "c1" },
            mealRepository = FakeMealRepo(),
            templateRepository = FakeTemplateRepo(),
            profileRepository = FakeProfileRepo(),
        )
        advanceUntilIdle()

        vm.onIntent(MealLoggerIntent.StartSession(LoggerEntryMode.SEARCH, MealSlot.BREAKFAST, today, "hu"))
        vm.onIntent(MealLoggerIntent.UpdateSearchQuery("kef"))
        testScheduler.advanceTimeBy(MealLoggerViewModel.ONLINE_SEARCH_DEBOUNCE_MS + 10L)
        testScheduler.runCurrent()

        vm.onIntent(MealLoggerIntent.UpdateSearchQuery("kefir"))
        firstCallGate.complete(Unit)
        testScheduler.advanceTimeBy(MealLoggerViewModel.ONLINE_SEARCH_DEBOUNCE_MS + 50L)
        advanceUntilIdle()

        val onlineState = vm.state.value.search.onlineSearch
        assertTrue(onlineState is OnlineSearchState.Success)
        assertEquals(listOf("Fresh Kefir"), onlineState.results.map { it.title })
    }

    @Test
    fun barcodeProductWith100gPackageStillExposesPackageOption() = runTest(testDispatcher) {
        val product = CachedProduct(
            barcode = "599100",
            productName = "Cottage Cheese",
            caloriesPer100g = 98.0,
            proteinPer100g = 12.0,
            carbsPer100g = 3.0,
            fatPer100g = 4.0,
            packageWeightG = 100.0,
            source = BarcodeSource.OPEN_FOOD_FACTS,
            cachedAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
        )
        val vm = createViewModel()
        vm.onIntent(MealLoggerIntent.SelectFoodForDetail(product.toFoodSearchResult(), pickerMode = false))
        assertTrue(vm.state.value.detail.portionOptions.any { it.kind == PortionOptionKind.PACKAGE })
    }

    private fun createViewModel(
        mealRepo: FakeMealRepo = FakeMealRepo(),
        templateRepo: FakeTemplateRepo = FakeTemplateRepo(),
        profileRepo: FakeProfileRepo = FakeProfileRepo(),
        barcodeRepo: FakeBarcodeRepo = FakeBarcodeRepo(),
        offClient: FakeOffClient = FakeOffClient(),
    ): MealLoggerViewModel {
        var idSeq = 1
        val saveAsTemplate = SaveMealAsTemplateUseCase(templateRepo, fixedClock) { "tpl-${idSeq++}" }
        return MealLoggerViewModel(
            searchLocalFoodsUseCase = SearchLocalFoodsUseCase(
                baseFoodCatalog = StaticBaseFoodCatalog(),
                mealRepository = mealRepo,
                templateRepository = templateRepo,
                barcodeCacheRepository = barcodeRepo,
            ),
            searchOpenFoodFactsUseCase = SearchOpenFoodFactsUseCase(offClient),
            barcodeCacheRepository = barcodeRepo,
            logManualMealUseCase = LogManualMealUseCase(mealRepo, saveAsTemplate, fixedClock, uuidGenerator = { "man-${idSeq++}" }),
            logSearchResultUseCase = LogSearchResultUseCase(mealRepo, templateRepo, fixedClock, uuidGenerator = { "sr-${idSeq++}" }),
            logTemplateUseCase = LogTemplateUseCase(mealRepo, templateRepo, fixedClock, uuidGenerator = { "tl-${idSeq++}" }),
            createTemplateUseCase = CreateTemplateUseCase(templateRepo, fixedClock) { "ct-${idSeq++}" },
            mealRepository = mealRepo,
            templateRepository = templateRepo,
            profileRepository = profileRepo,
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
        val stored = mutableMapOf<String, CachedProduct>()
        override suspend fun getByBarcode(barcode: String): OperationResult<CachedProduct?, BarcodeCacheError> =
            OperationResult.Success(stored[barcode])
        override suspend fun getAll(): OperationResult<List<CachedProduct>, BarcodeCacheError> =
            OperationResult.Success(stored.values.toList())
        override suspend fun save(product: CachedProduct, forceOverwrite: Boolean): OperationResult<Boolean, BarcodeCacheError> {
            val existing = stored[product.barcode]
            if (existing != null && existing.isUserOverride && !product.isUserOverride && !forceOverwrite) {
                return OperationResult.Success(false)
            }
            stored[product.barcode] = product
            return OperationResult.Success(true)
        }
        override suspend fun deleteByBarcode(barcode: String): OperationResult<Unit, BarcodeCacheError> {
            stored.remove(barcode)
            return OperationResult.Success(Unit)
        }
        override suspend fun clearAll(): OperationResult<Unit, BarcodeCacheError> {
            stored.clear()
            return OperationResult.Success(Unit)
        }
    }

    private class FakeOffClient(
        private val searchResult: OperationResult<List<CachedProduct>, OpenFoodFactsError> = OperationResult.Success(emptyList()),
    ) : OpenFoodFactsClient {
        var searchCalls: Int = 0
        override suspend fun fetchByBarcode(
            barcode: String,
            languageTag: String,
        ): OperationResult<CachedProduct, OpenFoodFactsError> = OperationResult.Error(OpenFoodFactsError.NotFound)

        override suspend fun searchProducts(
            query: String,
            languageTag: String,
            pageSize: Int,
        ): OperationResult<List<CachedProduct>, OpenFoodFactsError> {
            searchCalls++
            return searchResult
        }
    }

    private class FakeProfileRepo(initial: DailyGoals? = null) : ProfileRepository {
        val goalsFlow = MutableStateFlow(initial)
        override fun observeProfile(): Flow<UserProfile?> = MutableStateFlow(null)
        override suspend fun saveProfile(profile: UserProfile): OperationResult<Unit, ProfileError> = OperationResult.Success(Unit)
        override fun observeDailyGoal(date: LocalDate): Flow<DailyGoals?> = goalsFlow
        override fun observeAllDailyGoals(): Flow<List<DailyGoals>> = goalsFlow.map { listOfNotNull(it) }
        override suspend fun getDailyGoal(date: LocalDate): OperationResult<DailyGoals?, ProfileError> = OperationResult.Success(goalsFlow.value)
        override suspend fun getAllDailyGoals(): OperationResult<List<DailyGoals>, ProfileError> = OperationResult.Success(listOfNotNull(goalsFlow.value))
        override suspend fun saveDailyGoals(goals: DailyGoals): OperationResult<Unit, ProfileError> {
            goalsFlow.value = goals
            return OperationResult.Success(Unit)
        }
        override suspend fun clearAll(): OperationResult<Unit, ProfileError> {
            goalsFlow.value = null
            return OperationResult.Success(Unit)
        }
    }
}
