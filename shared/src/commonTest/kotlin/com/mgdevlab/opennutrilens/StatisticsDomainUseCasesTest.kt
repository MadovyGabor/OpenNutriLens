package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import com.mgdevlab.opennutrilens.features.hydration.domain.HydrationError
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealItem
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileError
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import com.mgdevlab.opennutrilens.features.statistics.domain.CalorieAdherenceStatus
import com.mgdevlab.opennutrilens.features.statistics.domain.DailyMealAggregate
import com.mgdevlab.opennutrilens.features.statistics.domain.DailyWaterAggregate
import com.mgdevlab.opennutrilens.features.statistics.domain.ObserveDayDrillDownUseCase
import com.mgdevlab.opennutrilens.features.statistics.domain.ObserveStatisticsRangeUseCase
import com.mgdevlab.opennutrilens.features.statistics.domain.StatisticsRepository
import com.mgdevlab.opennutrilens.features.statistics.domain.StatsTimeRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class StatisticsDomainUseCasesTest {

    @Test
    fun adherenceBoundariesUseInclusiveTenPercentTolerance() {
        assertEquals(CalorieAdherenceStatus.UNLOGGED, ObserveStatisticsRangeUseCase.classifyAdherence(0.0, 2000.0))
        assertEquals(CalorieAdherenceStatus.UNDER_TARGET, ObserveStatisticsRangeUseCase.classifyAdherence(1799.9, 2000.0))
        assertEquals(CalorieAdherenceStatus.ON_TARGET, ObserveStatisticsRangeUseCase.classifyAdherence(1800.0, 2000.0))
        assertEquals(CalorieAdherenceStatus.ON_TARGET, ObserveStatisticsRangeUseCase.classifyAdherence(2000.0, 2000.0))
        assertEquals(CalorieAdherenceStatus.ON_TARGET, ObserveStatisticsRangeUseCase.classifyAdherence(2200.0, 2000.0))
        assertEquals(CalorieAdherenceStatus.OVER_TARGET, ObserveStatisticsRangeUseCase.classifyAdherence(2200.1, 2000.0))
    }

    @Test
    fun calendarRangeBoundsHandleWeekAcrossYearAndLeapMonthLengths() {
        val (weekStart, weekEnd) = ObserveStatisticsRangeUseCase.rangeBoundsFor(
            timeRange = StatsTimeRange.WEEK,
            anchorDate = LocalDate(2026, 1, 1), // Thursday
        )
        assertEquals(LocalDate(2025, 12, 29), weekStart)
        assertEquals(LocalDate(2026, 1, 4), weekEnd)

        val (feb24Start, feb24End) = ObserveStatisticsRangeUseCase.rangeBoundsFor(
            timeRange = StatsTimeRange.MONTH,
            anchorDate = LocalDate(2024, 2, 15),
        )
        assertEquals(LocalDate(2024, 2, 1), feb24Start)
        assertEquals(LocalDate(2024, 2, 29), feb24End)

        val (feb26Start, feb26End) = ObserveStatisticsRangeUseCase.rangeBoundsFor(
            timeRange = StatsTimeRange.MONTH,
            anchorDate = LocalDate(2026, 2, 10),
        )
        assertEquals(LocalDate(2026, 2, 1), feb26Start)
        assertEquals(LocalDate(2026, 2, 28), feb26End)

        val (mar26Start, mar26End) = ObserveStatisticsRangeUseCase.rangeBoundsFor(
            timeRange = StatsTimeRange.MONTH,
            anchorDate = LocalDate(2026, 3, 20),
        )
        assertEquals(LocalDate(2026, 3, 1), mar26Start)
        assertEquals(LocalDate(2026, 3, 31), mar26End)
    }

    @Test
    fun emptyRangeProducesNullAveragesAndUnloggedDays() = runTest {
        val statsRepo = FakeStatsRepo()
        val profileRepo = FakeProfileRepo(listOf(sampleGoal(LocalDate(2026, 6, 1), 2000, 2500)))
        val useCase = ObserveStatisticsRangeUseCase(statsRepo, profileRepo)

        val summary = useCase(
            timeRange = StatsTimeRange.WEEK,
            anchorDate = LocalDate(2026, 6, 17),
            today = LocalDate(2026, 6, 17),
            minDate = LocalDate(2026, 6, 1),
        ).first()

        assertEquals(7, summary.days.size)
        assertEquals(0, summary.loggedDaysCount)
        assertEquals(0, summary.daysOnTarget)
        assertNull(summary.avgCaloriesKcal)
        assertNull(summary.macroBreakdown)
        assertNull(summary.avgWaterMl)
        assertEquals(0, summary.waterLoggedDaysCount)
        assertTrue(summary.days.all { it.adherence == CalorieAdherenceStatus.UNLOGGED })
    }

    @Test
    fun averagesStrictlyExcludeUnloggedAndFutureDaysAndRespectGoalChangesMidRange() = runTest {
        val monday = LocalDate(2026, 6, 15)
        val tuesday = LocalDate(2026, 6, 16)
        val wednesday = LocalDate(2026, 6, 17) // today
        val thursday = LocalDate(2026, 6, 18) // future

        // Goal changes on Wednesday from 2000 kcal -> 2500 kcal
        val goals = listOf(
            sampleGoal(monday, caloriesKcal = 2000, waterGoalMl = 2500),
            sampleGoal(wednesday, caloriesKcal = 2500, waterGoalMl = 2500),
        )
        val mealAggs = listOf(
            DailyMealAggregate(monday, caloriesKcal = 1950.0, proteinG = 140.0, carbsG = 200.0, fatG = 60.0, mealCount = 3),
            // Tuesday intentionally unlogged
            DailyMealAggregate(wednesday, caloriesKcal = 2050.0, proteinG = 160.0, carbsG = 220.0, fatG = 60.0, mealCount = 2),
            // Future day should be ignored even if data exists
            DailyMealAggregate(thursday, caloriesKcal = 9999.0, proteinG = 500.0, carbsG = 500.0, fatG = 500.0, mealCount = 1),
        )
        val waterAggs = listOf(
            DailyWaterAggregate(monday, 2000),
            DailyWaterAggregate(tuesday, 3000),
        )

        val useCase = ObserveStatisticsRangeUseCase(
            statisticsRepository = FakeStatsRepo(mealAggs, waterAggs),
            profileRepository = FakeProfileRepo(goals),
        )
        val summary = useCase(
            timeRange = StatsTimeRange.WEEK,
            anchorDate = wednesday,
            today = wednesday,
            minDate = monday,
        ).first()

        assertEquals(2, summary.loggedDaysCount)
        assertEquals(2000.0, summary.avgCaloriesKcal)
        // Monday: 1950 vs 2000 -> ON_TARGET. Wednesday: 2050 vs 2500 (82%) -> UNDER_TARGET.
        assertEquals(1, summary.daysOnTarget)
        assertEquals(CalorieAdherenceStatus.ON_TARGET, summary.days[0].adherence)
        assertEquals(CalorieAdherenceStatus.UNLOGGED, summary.days[1].adherence)
        assertEquals(CalorieAdherenceStatus.UNDER_TARGET, summary.days[2].adherence)
        assertTrue(summary.days[3].isFuture)
        assertFalse(summary.days[3].isNutritionLogged)
        assertEquals(CalorieAdherenceStatus.UNLOGGED, summary.days[3].adherence)

        // Hydration excludes days with 0 ml
        assertEquals(2, summary.waterLoggedDaysCount)
        assertEquals(2500, summary.avgWaterMl)
        assertEquals(1, summary.hydrationGoalDaysCount)

        val macros = assertNotNull(summary.macroBreakdown)
        assertEquals(150.0, macros.avgProteinG)
        assertEquals(210.0, macros.avgCarbsG)
        assertEquals(60.0, macros.avgFatG)
        assertEquals(100, macros.proteinSharePct + macros.carbsSharePct + macros.fatSharePct)
    }

    @Test
    fun macroSharesGuardAgainstZeroTotal() {
        assertEquals(Triple(0, 0, 0), ObserveStatisticsRangeUseCase.computeMacroShares(0.0, 0.0, 0.0))
        val (p, c, f) = ObserveStatisticsRangeUseCase.computeMacroShares(100.0, 200.0, 66.67)
        assertEquals(100, p + c + f)
    }

    @Test
    fun dayDrillDownPreservesIngredientsAndUnifiedAdherence() = runTest {
        val date = LocalDate(2026, 6, 17)
        val meal = LoggedMeal(
            uuid = "m1",
            localDate = date,
            mealSlot = MealSlot.LUNCH,
            name = "Chicken Rice",
            source = MealSource.AI_PHOTO,
            totalGrams = 310.0,
            totalCaloriesKcal = 1850.0,
            totalProteinG = 120.0,
            totalCarbsG = 180.0,
            totalFatG = 60.0,
            loggedAtEpochMs = 1000L,
            updatedAtEpochMs = 1000L,
            items = listOf(
                MealItem("i1", "Chicken", 200.0, 1200.0, 110.0, 0.0, 40.0),
                MealItem("i2", "Olive oil", 10.0, 90.0, 0.0, 0.0, 10.0, isHiddenFat = true),
            ),
        )
        val dashboardUseCase = ObserveDashboardUseCase(
            profileRepository = FakeProfileRepo(listOf(sampleGoal(date, 2000, 2500))),
            mealRepository = FakeMealRepo(listOf(meal)),
            waterRepository = FakeWaterRepo(listOf(WaterLog("w1", date, 1500, isReadOnly = false, loggedAtEpochMs = 1L, updatedAtEpochMs = 1L))),
        )
        val drillDown = ObserveDayDrillDownUseCase(dashboardUseCase)(date).first()

        assertEquals(1, drillDown.totalMealsCount)
        assertEquals(CalorieAdherenceStatus.ON_TARGET, drillDown.adherence) // 1850 / 2000 = 92.5% -> ON_TARGET (±10%)
        assertEquals(1500, drillDown.summary.hydration.consumedMl)
        val lunchSection = drillDown.sections.first { it.slot == MealSlot.LUNCH }
        assertEquals(2, lunchSection.meals.single().items.size)
        assertTrue(lunchSection.meals.single().items.any { it.isHiddenFat })
    }

    private fun sampleGoal(effectiveFrom: LocalDate, caloriesKcal: Int, waterGoalMl: Int) = DailyGoals(
        effectiveFromDate = effectiveFrom,
        caloriesKcal = caloriesKcal,
        proteinG = 150,
        carbsG = 200,
        fatG = 65,
        waterGoalMl = waterGoalMl,
        updatedAtEpochMs = 1L,
    )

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

    private class FakeProfileRepo(goals: List<DailyGoals>) : ProfileRepository {
        private val goalsFlow = MutableStateFlow(goals)
        override fun observeProfile(): Flow<UserProfile?> = MutableStateFlow(null)
        override suspend fun saveProfile(profile: UserProfile): OperationResult<Unit, ProfileError> = OperationResult.Success(Unit)
        override fun observeDailyGoal(date: LocalDate): Flow<DailyGoals?> =
            goalsFlow.map { list -> ObserveStatisticsRangeUseCase.resolveGoalForDate(date, list.sortedBy { it.effectiveFromDate }) }
        override fun observeAllDailyGoals(): Flow<List<DailyGoals>> = goalsFlow
        override suspend fun getDailyGoal(date: LocalDate): OperationResult<DailyGoals?, ProfileError> =
            OperationResult.Success(ObserveStatisticsRangeUseCase.resolveGoalForDate(date, goalsFlow.value.sortedBy { it.effectiveFromDate }))
        override suspend fun getAllDailyGoals(): OperationResult<List<DailyGoals>, ProfileError> = OperationResult.Success(goalsFlow.value)
        override suspend fun saveDailyGoals(goals: DailyGoals): OperationResult<Unit, ProfileError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, ProfileError> = OperationResult.Success(Unit)
    }

    private class FakeMealRepo(meals: List<LoggedMeal>) : MealRepository {
        private val flow = MutableStateFlow(meals)
        override fun observeMealsForDate(date: LocalDate): Flow<List<LoggedMeal>> =
            flow.map { list -> list.filter { it.localDate == date } }
        override fun observeRecentMeals(limit: Int): Flow<List<LoggedMeal>> = flow
        override suspend fun getRecentMeals(limit: Int): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(flow.value)
        override suspend fun getMealByUuid(uuid: String): OperationResult<LoggedMeal?, MealError> = OperationResult.Success(null)
        override suspend fun getMealByHealthConnectRecordId(recordId: String): OperationResult<LoggedMeal?, MealError> = OperationResult.Success(null)
        override suspend fun getAllMeals(): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(flow.value)
        override suspend fun upsertMeal(meal: LoggedMeal): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun upsertIfNewer(meal: LoggedMeal): OperationResult<Boolean, MealError> = OperationResult.Success(true)
        override suspend fun deleteMeal(uuid: String): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
    }

    private class FakeWaterRepo(logs: List<WaterLog>) : WaterRepository {
        private val flow = MutableStateFlow(logs)
        override fun observeWaterLogsForDate(date: LocalDate): Flow<List<WaterLog>> =
            flow.map { list -> list.filter { it.localDate == date } }
        override suspend fun getWaterLogByUuid(uuid: String): OperationResult<WaterLog?, HydrationError> = OperationResult.Success(null)
        override suspend fun getWaterLogByHealthConnectRecordId(recordId: String): OperationResult<WaterLog?, HydrationError> = OperationResult.Success(null)
        override suspend fun getAllWaterLogs(): OperationResult<List<WaterLog>, HydrationError> = OperationResult.Success(flow.value)
        override suspend fun upsertWaterLog(log: WaterLog): OperationResult<Unit, HydrationError> = OperationResult.Success(Unit)
        override suspend fun upsertIfNewer(log: WaterLog): OperationResult<Boolean, HydrationError> = OperationResult.Success(true)
        override suspend fun deleteWaterLog(uuid: String): OperationResult<Unit, HydrationError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, HydrationError> = OperationResult.Success(Unit)
    }
}
