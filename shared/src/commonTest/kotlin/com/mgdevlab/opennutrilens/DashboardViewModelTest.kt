package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore
import com.mgdevlab.opennutrilens.features.dashboard.domain.AdjustWaterIntakeUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.LoggerEntryMode
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveWeekStripUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.ScaleMealGramsUseCase
import com.mgdevlab.opennutrilens.features.dashboard.presentation.DashboardEffect
import com.mgdevlab.opennutrilens.features.dashboard.presentation.DashboardIntent
import com.mgdevlab.opennutrilens.features.dashboard.presentation.DashboardMessage
import com.mgdevlab.opennutrilens.features.dashboard.presentation.DashboardTab
import com.mgdevlab.opennutrilens.features.dashboard.presentation.DashboardViewModel
import com.mgdevlab.opennutrilens.features.dashboard.presentation.dateForPageIndex
import com.mgdevlab.opennutrilens.features.dashboard.presentation.pageIndexForDate
import com.mgdevlab.opennutrilens.features.hydration.domain.HydrationError
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.meallogger.domain.ResolveDefaultMealSlotUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SaveMealAsTemplateUseCase
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileError
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    // 2026-06-17T12:00:00Z (hour = 12 -> LUNCH)
    private val fixedInstant = Instant.parse("2026-06-17T12:00:00Z")
    private val today = LocalDate(2026, 6, 17)
    private val registrationDate = LocalDate(2026, 6, 14)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun dateNavigationClampsToMinDateAndTodayAndSupportsYesterdayToTodayRoundTrip() = runTest(testDispatcher) {
        val mealToday = sampleMeal("m1", today, MealSlot.BREAKFAST, 400.0)
        val vm = createViewModel(initialMeals = listOf(mealToday), minGoalDate = registrationDate)
        advanceUntilIdle()

        assertEquals(today, vm.state.value.selectedDate)
        assertEquals(registrationDate, vm.state.value.minDate)
        assertTrue(vm.state.value.isTodaySelected)
        assertTrue(vm.state.value.canGoPreviousDay)
        assertFalse(vm.state.value.canGoNextDay)
        assertEquals(7, vm.state.value.weekDays.size)
        // Smart default: BREAKFAST has a meal -> expanded; LUNCH is empty -> collapsed
        assertTrue(vm.state.value.isSlotExpanded(MealSlot.BREAKFAST))
        assertFalse(vm.state.value.isSlotExpanded(MealSlot.LUNCH))

        // Toggle LUNCH open
        vm.onIntent(DashboardIntent.ToggleSlotExpanded(MealSlot.LUNCH))
        assertTrue(vm.state.value.isSlotExpanded(MealSlot.LUNCH))

        // Attempt to go to tomorrow -> clamped at today
        vm.onIntent(DashboardIntent.NextDay)
        assertEquals(today, vm.state.value.selectedDate)

        // Go to yesterday -> resets manual slot override and loads yesterday's snapshot
        val yesterday = today.minus(1, DateTimeUnit.DAY)
        vm.onIntent(DashboardIntent.PreviousDay)
        advanceUntilIdle()
        assertEquals(yesterday, vm.state.value.selectedDate)
        assertEquals(yesterday, vm.state.value.snapshot?.date)
        assertTrue(vm.state.value.canGoNextDay)
        assertFalse(vm.state.value.isSlotExpanded(MealSlot.LUNCH))

        // Swipe/navigate back from Yesterday -> Today reloads Today's snapshot cleanly
        vm.onIntent(DashboardIntent.SelectDate(today))
        advanceUntilIdle()
        assertEquals(today, vm.state.value.selectedDate)
        assertEquals(today, vm.state.value.snapshot?.date)
        assertEquals(400.0, vm.state.value.snapshot?.summary?.calories?.consumed)

        // Select date before minDate -> clamped to minDate and canGoPreviousDay becomes false
        vm.onIntent(DashboardIntent.SelectDate(registrationDate.minus(5, DateTimeUnit.DAY)))
        advanceUntilIdle()
        assertEquals(registrationDate, vm.state.value.selectedDate)
        assertFalse(vm.state.value.canGoPreviousDay)

        // Select future date -> clamped to today
        vm.onIntent(DashboardIntent.SelectDate(today.plus(5, DateTimeUnit.DAY)))
        advanceUntilIdle()
        assertEquals(today, vm.state.value.selectedDate)
    }

    @Test
    fun pagerIndexAndDateMappingRespectsMinDateToTodayBounds() {
        val pageCount = 4 // June 14, 15, 16, 17
        assertEquals(0, pageIndexForDate(registrationDate, today, registrationDate))
        assertEquals(2, pageIndexForDate(registrationDate, today, today.minus(1, DateTimeUnit.DAY)))
        assertEquals(pageCount - 1, pageIndexForDate(registrationDate, today, today))

        assertEquals(registrationDate, dateForPageIndex(registrationDate, today, 0))
        assertEquals(today.minus(1, DateTimeUnit.DAY), dateForPageIndex(registrationDate, today, 2))
        assertEquals(today, dateForPageIndex(registrationDate, today, 3))
        assertEquals(today, dateForPageIndex(registrationDate, today, 99))
    }

    @Test
    fun waterQuickActionsAddAndSubtractAndEmitFeedbackEffects() = runTest(testDispatcher) {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onIntent(DashboardIntent.AddWater(250))
        advanceUntilIdle()
        assertEquals(250, vm.state.value.snapshot?.summary?.hydration?.consumedMl)
        assertEquals(
            DashboardEffect.ShowMessage(DashboardMessage.WATER_ADDED, amountMl = 250),
            vm.effects.first(),
        )

        vm.onIntent(DashboardIntent.AddWater(500))
        advanceUntilIdle()
        assertEquals(750, vm.state.value.snapshot?.summary?.hydration?.consumedMl)
        assertEquals(
            DashboardEffect.ShowMessage(DashboardMessage.WATER_ADDED, amountMl = 500),
            vm.effects.first(),
        )

        vm.onIntent(DashboardIntent.SubtractWater(250))
        advanceUntilIdle()
        assertEquals(500, vm.state.value.snapshot?.summary?.hydration?.consumedMl)
        assertEquals(
            DashboardEffect.ShowMessage(DashboardMessage.WATER_REMOVED, amountMl = 250),
            vm.effects.first(),
        )
    }

    @Test
    fun speedDialApiKeyGateAndTimeBasedDefaultSlotWorkAsExpected() = runTest(testDispatcher) {
        // Without Gemini API key: AI_PHOTO_VOICE still opens AiLoggerScreen so it can show the dedicated
        // API-key-required empty state with its "Open Settings" CTA.
        val keyStore = FakeSecureKeyStore(initialKey = null)
        val vm = createViewModel(keyStore = keyStore)
        advanceUntilIdle()

        assertFalse(vm.state.value.hasGeminiApiKey)
        vm.onIntent(DashboardIntent.ToggleSpeedDial)
        assertTrue(vm.state.value.isSpeedDialOpen)

        vm.onIntent(DashboardIntent.OpenLogger(mode = LoggerEntryMode.AI_PHOTO_VOICE, slot = null))
        assertFalse(vm.state.value.isSpeedDialOpen)
        assertEquals(
            DashboardEffect.OpenLogger(
                mode = LoggerEntryMode.AI_PHOTO_VOICE,
                slot = MealSlot.LUNCH,
                date = today,
            ),
            vm.effects.first(),
        )

        // Barcode works offline without API key and defaults slot to LUNCH at 12:00 UTC
        vm.onIntent(DashboardIntent.OpenLogger(mode = LoggerEntryMode.BARCODE, slot = null))
        assertEquals(
            DashboardEffect.OpenLogger(
                mode = LoggerEntryMode.BARCODE,
                slot = MealSlot.LUNCH,
                date = today,
            ),
            vm.effects.first(),
        )

        // Section '+' opens SEARCH with the specified slot
        vm.onIntent(DashboardIntent.OpenLogger(mode = LoggerEntryMode.SEARCH, slot = MealSlot.DINNER))
        assertEquals(
            DashboardEffect.OpenLogger(
                mode = LoggerEntryMode.SEARCH,
                slot = MealSlot.DINNER,
                date = today,
            ),
            vm.effects.first(),
        )

        // Once API key is added, AI_PHOTO_VOICE opens logger with time-based default slot
        keyStore.putString(SecureKeyStore.GEMINI_API_KEY, "AIzaValidKey")
        vm.onIntent(DashboardIntent.ToggleSpeedDial)
        assertTrue(vm.state.value.hasGeminiApiKey)
        vm.onIntent(DashboardIntent.OpenLogger(mode = LoggerEntryMode.AI_PHOTO_VOICE, slot = null))
        assertEquals(
            DashboardEffect.OpenLogger(
                mode = LoggerEntryMode.AI_PHOTO_VOICE,
                slot = MealSlot.LUNCH,
                date = today,
            ),
            vm.effects.first(),
        )

        // Verify minute-accurate default slot mapping across all time-of-day windows
        assertEquals(MealSlot.BREAKFAST, DashboardViewModel.defaultMealSlotForTime(7, 0))
        assertEquals(MealSlot.BREAKFAST, DashboardViewModel.defaultMealSlotForTime(10, 29))
        assertEquals(MealSlot.LUNCH, DashboardViewModel.defaultMealSlotForTime(10, 30))
        assertEquals(MealSlot.LUNCH, DashboardViewModel.defaultMealSlotForTime(14, 59))
        assertEquals(MealSlot.SNACK, DashboardViewModel.defaultMealSlotForTime(15, 0))
        assertEquals(MealSlot.SNACK, DashboardViewModel.defaultMealSlotForTime(17, 29))
        assertEquals(MealSlot.DINNER, DashboardViewModel.defaultMealSlotForTime(17, 30))
        assertEquals(MealSlot.DINNER, DashboardViewModel.defaultMealSlotForTime(2, 0))

        vm.onIntent(DashboardIntent.SelectTab(DashboardTab.STATS))
        assertEquals(DashboardTab.STATS, vm.state.value.selectedTab)

        vm.onIntent(DashboardIntent.JumpToDateOnToday(registrationDate))
        advanceUntilIdle()
        assertEquals(DashboardTab.TODAY, vm.state.value.selectedTab)
        assertEquals(registrationDate, vm.state.value.selectedDate)

        vm.onIntent(DashboardIntent.SelectTab(DashboardTab.SETTINGS))
        assertEquals(DashboardTab.SETTINGS, vm.state.value.selectedTab)
    }

    @Test
    fun editMealScalesProportionallyMovesSlotOverridesMacrosAndDeletes() = runTest(testDispatcher) {
        val editableMeal = sampleMeal("m1", today, MealSlot.BREAKFAST, 400.0)
        val readOnlyMeal = sampleMeal("m-hc", today, MealSlot.LUNCH, 350.0, isReadOnly = true, source = MealSource.HEALTH_CONNECT)
        val mealRepo = FakeMealRepo(listOf(editableMeal, readOnlyMeal))
        val vm = createViewModel(mealRepo = mealRepo)
        advanceUntilIdle()

        // Tapping read-only Health Connect meal does not open sheet
        vm.onIntent(DashboardIntent.OpenEditMeal(readOnlyMeal))
        assertNull(vm.state.value.editingMeal)
        assertEquals(readOnlyMeal, vm.state.value.inspectingReadOnlyMeal)
        vm.onIntent(DashboardIntent.DismissReadOnlyMealInfo)
        assertNull(vm.state.value.inspectingReadOnlyMeal)

        // Open editable meal -> scale grams from 200g to 300g (+50%) and move to DINNER
        vm.onIntent(DashboardIntent.OpenEditMeal(editableMeal))
        assertNotNull(vm.state.value.editingMeal)
        vm.onIntent(DashboardIntent.UpdateEditGrams("300"))
        assertEquals("600", vm.state.value.editingMeal?.caloriesInput)
        vm.onIntent(DashboardIntent.UpdateEditSlot(MealSlot.DINNER))
        vm.onIntent(DashboardIntent.SaveEditedMeal)
        advanceUntilIdle()

        assertNull(vm.state.value.editingMeal)
        assertEquals(DashboardEffect.ShowMessage(DashboardMessage.MEAL_UPDATED), vm.effects.first())
        val updated = mealRepo.getByUuid("m1")
        assertNotNull(updated)
        assertEquals(MealSlot.DINNER, updated.mealSlot)
        assertEquals(300.0, updated.totalGrams)
        assertEquals(600.0, updated.totalCaloriesKcal)

        // Manual override + delete
        vm.onIntent(DashboardIntent.OpenEditMeal(updated))
        vm.onIntent(DashboardIntent.ToggleManualMacroOverride)
        vm.onIntent(DashboardIntent.UpdateEditCalories("720"))
        vm.onIntent(DashboardIntent.SaveEditedMeal)
        advanceUntilIdle()
        assertEquals(DashboardEffect.ShowMessage(DashboardMessage.MEAL_UPDATED), vm.effects.first())
        assertEquals(720.0, mealRepo.getByUuid("m1")?.totalCaloriesKcal)

        // Save as Template from EditMealSheet
        val templateRepo = FakeTemplateRepo()
        val vmWithTemplates = createViewModel(mealRepo = mealRepo, templateRepo = templateRepo)
        advanceUntilIdle()
        vmWithTemplates.onIntent(DashboardIntent.OpenEditMeal(mealRepo.getByUuid("m1")!!))
        vmWithTemplates.onIntent(DashboardIntent.UpdateEditSlot(MealSlot.DINNER))
        vmWithTemplates.onIntent(DashboardIntent.SaveEditedMealAsTemplate)
        advanceUntilIdle()
        assertEquals(DashboardEffect.ShowMessage(DashboardMessage.TEMPLATE_SAVED), vmWithTemplates.effects.first())
        assertEquals(1, templateRepo.templatesFlow.value.size)
        assertEquals(MealSlot.DINNER, templateRepo.templatesFlow.value.first().defaultMealSlot)

        vm.onIntent(DashboardIntent.OpenEditMeal(mealRepo.getByUuid("m1")!!))
        vm.onIntent(DashboardIntent.DeleteEditedMeal)
        advanceUntilIdle()
        assertEquals(DashboardEffect.ShowMessage(DashboardMessage.MEAL_DELETED), vm.effects.first())
        assertNull(mealRepo.getByUuid("m1"))
    }

    private fun createViewModel(
        initialMeals: List<LoggedMeal> = emptyList(),
        mealRepo: FakeMealRepo = FakeMealRepo(initialMeals),
        templateRepo: FakeTemplateRepo = FakeTemplateRepo(),
        minGoalDate: LocalDate = registrationDate,
        keyStore: FakeSecureKeyStore = FakeSecureKeyStore("AIzaDefaultTestKey"),
    ): DashboardViewModel {
        val profileRepo = FakeProfileRepo(
            DailyGoals(
                effectiveFromDate = minGoalDate,
                caloriesKcal = 2000,
                proteinG = 150,
                carbsG = 200,
                fatG = 65,
                waterGoalMl = 2500,
                updatedAtEpochMs = 1L,
            ),
        )
        val waterRepo = FakeWaterRepo()
        val clock = FixedClock(fixedInstant)
        var waterId = 1
        var templateId = 1
        return DashboardViewModel(
            observeDashboardUseCase = ObserveDashboardUseCase(profileRepo, mealRepo, waterRepo),
            observeWeekStripUseCase = ObserveWeekStripUseCase(profileRepo, mealRepo),
            scaleMealGramsUseCase = ScaleMealGramsUseCase(),
            adjustWaterIntakeUseCase = AdjustWaterIntakeUseCase(
                waterRepository = waterRepo,
                clock = clock,
                uuidGenerator = { "w-${waterId++}" },
            ),
            saveMealAsTemplateUseCase = SaveMealAsTemplateUseCase(
                templateRepository = templateRepo,
                clock = clock,
                uuidGenerator = { "tpl-${templateId++}" },
            ),
            resolveDefaultMealSlotUseCase = ResolveDefaultMealSlotUseCase(),
            mealRepository = mealRepo,
            profileRepository = profileRepo,
            secureKeyStore = keyStore,
            clock = clock,
            timeZoneProvider = { TimeZone.UTC },
        )
    }

    private fun sampleMeal(
        uuid: String,
        localDate: LocalDate,
        slot: MealSlot,
        kcal: Double,
        isReadOnly: Boolean = false,
        source: MealSource = MealSource.MANUAL,
    ) = LoggedMeal(
        uuid = uuid,
        localDate = localDate,
        mealSlot = slot,
        name = "Sample $uuid",
        source = source,
        totalGrams = 200.0,
        totalCaloriesKcal = kcal,
        totalProteinG = 30.0,
        totalCarbsG = 40.0,
        totalFatG = 10.0,
        isReadOnly = isReadOnly,
        loggedAtEpochMs = fixedInstant.toEpochMilliseconds(),
        updatedAtEpochMs = fixedInstant.toEpochMilliseconds(),
    )

    private class FixedClock(private val instant: Instant) : Clock {
        override fun now(): Instant = instant
    }

    private class FakeSecureKeyStore(initialKey: String? = null) : SecureKeyStore {
        private val map = mutableMapOf<String, String>().apply {
            if (initialKey != null) put(SecureKeyStore.GEMINI_API_KEY, initialKey)
        }
        override fun getString(key: String): String? = map[key]
        override fun putString(key: String, value: String) {
            map[key] = value
        }
        override fun remove(key: String) {
            map.remove(key)
        }
    }

    private class FakeProfileRepo(goals: DailyGoals) : ProfileRepository {
        private val goalsFlow = MutableStateFlow<DailyGoals?>(goals)
        override fun observeProfile(): Flow<UserProfile?> = MutableStateFlow(null)
        override suspend fun saveProfile(profile: UserProfile): OperationResult<Unit, ProfileError> = OperationResult.Success(Unit)
        override fun observeDailyGoal(date: LocalDate): Flow<DailyGoals?> = goalsFlow
        override fun observeAllDailyGoals(): Flow<List<DailyGoals>> = goalsFlow.map { listOfNotNull(it) }
        override suspend fun getDailyGoal(date: LocalDate): OperationResult<DailyGoals?, ProfileError> = OperationResult.Success(goalsFlow.value)
        override suspend fun getAllDailyGoals(): OperationResult<List<DailyGoals>, ProfileError> = OperationResult.Success(listOfNotNull(goalsFlow.value))
        override suspend fun saveDailyGoals(goals: DailyGoals): OperationResult<Unit, ProfileError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, ProfileError> = OperationResult.Success(Unit)
    }

    private class FakeMealRepo(initial: List<LoggedMeal> = emptyList()) : MealRepository {
        private val mealsFlow = MutableStateFlow(initial)
        fun getByUuid(uuid: String): LoggedMeal? = mealsFlow.value.firstOrNull { it.uuid == uuid }
        override fun observeMealsForDate(date: LocalDate): Flow<List<LoggedMeal>> =
            mealsFlow.map { list -> list.filter { it.localDate == date } }
        override fun observeRecentMeals(limit: Int): Flow<List<LoggedMeal>> = mealsFlow
        override suspend fun getRecentMeals(limit: Int): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(mealsFlow.value)
        override suspend fun getMealByUuid(uuid: String): OperationResult<LoggedMeal?, MealError> = OperationResult.Success(getByUuid(uuid))
        override suspend fun getMealByHealthConnectRecordId(recordId: String): OperationResult<LoggedMeal?, MealError> = OperationResult.Success(null)
        override suspend fun getAllMeals(): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(mealsFlow.value)
        override suspend fun upsertMeal(meal: LoggedMeal): OperationResult<Unit, MealError> {
            val normalized = meal.withRecomputedTotals()
            mealsFlow.value = mealsFlow.value.filterNot { it.uuid == normalized.uuid } + normalized
            return OperationResult.Success(Unit)
        }
        override suspend fun upsertIfNewer(meal: LoggedMeal): OperationResult<Boolean, MealError> = OperationResult.Success(true)
        override suspend fun deleteMeal(uuid: String): OperationResult<Unit, MealError> {
            mealsFlow.value = mealsFlow.value.filterNot { it.uuid == uuid }
            return OperationResult.Success(Unit)
        }
        override suspend fun clearAll(): OperationResult<Unit, MealError> {
            mealsFlow.value = emptyList()
            return OperationResult.Success(Unit)
        }
    }

    private class FakeWaterRepo : WaterRepository {
        private val logsFlow = MutableStateFlow<List<WaterLog>>(emptyList())
        override fun observeWaterLogsForDate(date: LocalDate): Flow<List<WaterLog>> =
            logsFlow.map { list -> list.filter { it.localDate == date } }
        override suspend fun getWaterLogByUuid(uuid: String): OperationResult<WaterLog?, HydrationError> = OperationResult.Success(null)
        override suspend fun getWaterLogByHealthConnectRecordId(recordId: String): OperationResult<WaterLog?, HydrationError> = OperationResult.Success(null)
        override suspend fun getAllWaterLogs(): OperationResult<List<WaterLog>, HydrationError> = OperationResult.Success(logsFlow.value)
        override suspend fun upsertWaterLog(log: WaterLog): OperationResult<Unit, HydrationError> {
            if (log.amountMl <= 0) return OperationResult.Error(HydrationError.INVALID_INPUT)
            logsFlow.value = logsFlow.value.filterNot { it.uuid == log.uuid } + log
            return OperationResult.Success(Unit)
        }
        override suspend fun upsertIfNewer(log: WaterLog): OperationResult<Boolean, HydrationError> = OperationResult.Success(true)
        override suspend fun deleteWaterLog(uuid: String): OperationResult<Unit, HydrationError> {
            logsFlow.value = logsFlow.value.filterNot { it.uuid == uuid }
            return OperationResult.Success(Unit)
        }
        override suspend fun clearAll(): OperationResult<Unit, HydrationError> {
            logsFlow.value = emptyList()
            return OperationResult.Success(Unit)
        }
    }

    private class FakeTemplateRepo : TemplateRepository {
        val templatesFlow = MutableStateFlow<List<SavedTemplate>>(emptyList())
        override fun observeTemplates(): Flow<List<SavedTemplate>> = templatesFlow
        override suspend fun getTemplateByUuid(uuid: String): OperationResult<SavedTemplate?, MealError> =
            OperationResult.Success(templatesFlow.value.firstOrNull { it.uuid == uuid })
        override suspend fun getAllTemplates(): OperationResult<List<SavedTemplate>, MealError> =
            OperationResult.Success(templatesFlow.value)
        override suspend fun upsertTemplate(template: SavedTemplate): OperationResult<Unit, MealError> {
            templatesFlow.value = templatesFlow.value.filterNot { it.uuid == template.uuid } + template
            return OperationResult.Success(Unit)
        }
        override suspend fun markTemplateUsed(uuid: String, usedAtEpochMs: Long): OperationResult<Unit, MealError> =
            OperationResult.Success(Unit)
        override suspend fun deleteTemplate(uuid: String): OperationResult<Unit, MealError> {
            templatesFlow.value = templatesFlow.value.filterNot { it.uuid == uuid }
            return OperationResult.Success(Unit)
        }
        override suspend fun clearAll(): OperationResult<Unit, MealError> {
            templatesFlow.value = emptyList()
            return OperationResult.Success(Unit)
        }
    }
}
