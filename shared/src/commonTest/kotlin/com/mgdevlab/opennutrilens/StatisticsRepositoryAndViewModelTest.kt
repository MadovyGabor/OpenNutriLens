package com.mgdevlab.opennutrilens

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileError
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import com.mgdevlab.opennutrilens.features.statistics.data.LocalStatisticsRepository
import com.mgdevlab.opennutrilens.features.statistics.domain.DailyMealAggregate
import com.mgdevlab.opennutrilens.features.statistics.domain.DailyWaterAggregate
import com.mgdevlab.opennutrilens.features.statistics.domain.ObserveStatisticsRangeUseCase
import com.mgdevlab.opennutrilens.features.statistics.domain.StatisticsRepository
import com.mgdevlab.opennutrilens.features.statistics.domain.StatsTimeRange
import com.mgdevlab.opennutrilens.features.statistics.presentation.StatsEffect
import com.mgdevlab.opennutrilens.features.statistics.presentation.StatsIntent
import com.mgdevlab.opennutrilens.features.statistics.presentation.StatsViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsRepositoryAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fixedInstant = Instant.parse("2026-06-17T12:00:00Z")
    private val today = LocalDate(2026, 6, 17)
    private val minDate = LocalDate(2026, 6, 1)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun localStatisticsRepositoryAggregatesMealsAndWaterWithinRange() = runTest(testDispatcher) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OpenNutriLensDatabase.Schema.create(driver)
        val database = OpenNutriLensDatabase(driver)
        val repo = LocalStatisticsRepository(database = database, ioDispatcher = testDispatcher)

        // Insert meals inside and outside range
        database.loggedMealsQueries.insertOrIgnore(
            uuid = "m-out",
            local_date = "2026-05-31",
            meal_slot = "BREAKFAST",
            name = "Outside",
            source = "MANUAL",
            total_grams = 100.0,
            total_calories_kcal = 999.0,
            total_protein_g = 50.0,
            total_carbs_g = 50.0,
            total_fat_g = 20.0,
            ai_confidence = null,
            photo_uri = null,
            health_connect_record_id = null,
            external_source_app = null,
            is_read_only = 0L,
            logged_at_epoch_ms = 1L,
            updated_at_epoch_ms = 1L,
        )
        database.loggedMealsQueries.insertOrIgnore(
            uuid = "m-1",
            local_date = "2026-06-15",
            meal_slot = "BREAKFAST",
            name = "Eggs",
            source = "MANUAL",
            total_grams = 150.0,
            total_calories_kcal = 400.0,
            total_protein_g = 25.0,
            total_carbs_g = 5.0,
            total_fat_g = 30.0,
            ai_confidence = null,
            photo_uri = null,
            health_connect_record_id = null,
            external_source_app = null,
            is_read_only = 0L,
            logged_at_epoch_ms = 2L,
            updated_at_epoch_ms = 2L,
        )
        database.loggedMealsQueries.insertOrIgnore(
            uuid = "m-2",
            local_date = "2026-06-15",
            meal_slot = "LUNCH",
            name = "Chicken",
            source = "MANUAL",
            total_grams = 200.0,
            total_calories_kcal = 600.0,
            total_protein_g = 55.0,
            total_carbs_g = 40.0,
            total_fat_g = 15.0,
            ai_confidence = null,
            photo_uri = null,
            health_connect_record_id = null,
            external_source_app = null,
            is_read_only = 0L,
            logged_at_epoch_ms = 3L,
            updated_at_epoch_ms = 3L,
        )

        database.waterLogsQueries.upsertWaterLog(
            uuid = "w-1",
            local_date = "2026-06-15",
            amount_ml = 500L,
            health_connect_record_id = null,
            external_source_app = null,
            is_read_only = 0L,
            logged_at_epoch_ms = 1L,
            updated_at_epoch_ms = 1L,
        )
        database.waterLogsQueries.upsertWaterLog(
            uuid = "w-2",
            local_date = "2026-06-15",
            amount_ml = 750L,
            health_connect_record_id = null,
            external_source_app = null,
            is_read_only = 0L,
            logged_at_epoch_ms = 2L,
            updated_at_epoch_ms = 2L,
        )

        val mealAggs = repo.observeDailyMealAggregates(LocalDate(2026, 6, 1), LocalDate(2026, 6, 17)).first()
        assertEquals(1, mealAggs.size)
        assertEquals(LocalDate(2026, 6, 15), mealAggs.single().date)
        assertEquals(1000.0, mealAggs.single().caloriesKcal)
        assertEquals(80.0, mealAggs.single().proteinG)
        assertEquals(2, mealAggs.single().mealCount)

        val waterAggs = repo.observeDailyWaterAggregates(LocalDate(2026, 6, 1), LocalDate(2026, 6, 17)).first()
        assertEquals(1, waterAggs.size)
        assertEquals(1250, waterAggs.single().totalWaterMl)

        driver.close()
    }

    @Test
    fun statsViewModelSwitchesRangesStepsWithinBoundsAndEmitsDrillDownEffects() = runTest(testDispatcher) {
        val statsRepo = FakeStatsRepo(
            meals = listOf(
                DailyMealAggregate(LocalDate(2026, 6, 16), 2000.0, 150.0, 200.0, 65.0, 3),
            ),
        )
        val profileRepo = FakeProfileRepo(
            DailyGoals(
                effectiveFromDate = minDate,
                caloriesKcal = 2000,
                proteinG = 150,
                carbsG = 200,
                fatG = 65,
                waterGoalMl = 2500,
                updatedAtEpochMs = 1L,
            ),
        )
        val vm = StatsViewModel(
            observeStatisticsRangeUseCase = ObserveStatisticsRangeUseCase(statsRepo, profileRepo),
            profileRepository = profileRepo,
            clock = FixedClock(fixedInstant),
            timeZoneProvider = { TimeZone.UTC },
        )
        advanceUntilIdle()

        assertEquals(StatsTimeRange.WEEK, vm.state.value.timeRange)
        assertEquals(minDate, vm.state.value.minDate)
        assertTrue(vm.state.value.isCurrentWindow)
        assertTrue(vm.state.value.canStepPrevious)
        assertFalse(vm.state.value.canStepNext)
        assertEquals(7, vm.state.value.summary?.days?.size)

        // Step to previous week
        vm.onIntent(StatsIntent.PreviousPeriod)
        advanceUntilIdle()
        assertFalse(vm.state.value.isCurrentWindow)
        assertTrue(vm.state.value.canStepNext)
        assertEquals(LocalDate(2026, 6, 8), vm.state.value.startDate)

        // Jump back to current week
        vm.onIntent(StatsIntent.JumpToCurrentPeriod)
        advanceUntilIdle()
        assertTrue(vm.state.value.isCurrentWindow)

        // Switch to MONTH view (June 2026 = 30 days)
        vm.onIntent(StatsIntent.SelectTimeRange(StatsTimeRange.MONTH))
        advanceUntilIdle()
        assertEquals(StatsTimeRange.MONTH, vm.state.value.timeRange)
        assertEquals(LocalDate(2026, 6, 1), vm.state.value.startDate)
        assertEquals(LocalDate(2026, 6, 30), vm.state.value.endDate)
        assertFalse(vm.state.value.canStepPrevious)
        assertFalse(vm.state.value.canStepNext)

        // Tapping a valid day bar emits NavigateToDayDrillDown
        vm.onIntent(StatsIntent.SelectDayBar(LocalDate(2026, 6, 16)))
        assertEquals(StatsEffect.NavigateToDayDrillDown(LocalDate(2026, 6, 16)), vm.effects.first())

        // Picking a date from calendar dialog clamps & emits NavigateToDayDrillDown
        vm.onIntent(StatsIntent.OpenDatePicker)
        assertTrue(vm.state.value.showDatePicker)
        vm.onIntent(StatsIntent.PickDateForDrillDown(LocalDate(2026, 6, 10)))
        assertFalse(vm.state.value.showDatePicker)
        assertEquals(StatsEffect.NavigateToDayDrillDown(LocalDate(2026, 6, 10)), vm.effects.first())
    }

    private class FixedClock(private val instant: Instant) : Clock {
        override fun now(): Instant = instant
    }

    private class FakeStatsRepo(
        meals: List<DailyMealAggregate> = emptyList(),
        water: List<DailyWaterAggregate> = emptyList(),
    ) : StatisticsRepository {
        private val mealsFlow = MutableStateFlow(meals)
        private val waterFlow = MutableStateFlow(water)
        override fun observeDailyMealAggregates(startDate: LocalDate, endDate: LocalDate): Flow<List<DailyMealAggregate>> =
            mealsFlow.map { list -> list.filter { it.date in startDate..endDate } }
        override fun observeDailyWaterAggregates(startDate: LocalDate, endDate: LocalDate): Flow<List<DailyWaterAggregate>> =
            waterFlow.map { list -> list.filter { it.date in startDate..endDate } }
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
}
