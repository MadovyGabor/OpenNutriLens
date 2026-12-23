package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.dashboard.domain.AdjustWaterIntakeUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.DayBadgeStatus
import com.mgdevlab.opennutrilens.features.dashboard.domain.GoalStatus
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveWeekStripUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.ScaleMealGramsUseCase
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

class DashboardDomainUseCasesTest {

    private val date = LocalDate(2026, 6, 17) // Wednesday

    @Test
    fun goalStatusClassifiesInProgressAchievedAndExceeded() {
        assertEquals(GoalStatus.IN_PROGRESS, ObserveDashboardUseCase.computeGoalStatus(0.0, 2000.0))
        assertEquals(GoalStatus.IN_PROGRESS, ObserveDashboardUseCase.computeGoalStatus(1799.0, 2000.0))
        assertEquals(GoalStatus.ACHIEVED, ObserveDashboardUseCase.computeGoalStatus(1800.0, 2000.0))
        assertEquals(GoalStatus.ACHIEVED, ObserveDashboardUseCase.computeGoalStatus(2000.0, 2000.0))
        assertEquals(GoalStatus.ACHIEVED, ObserveDashboardUseCase.computeGoalStatus(2200.0, 2000.0))
        assertEquals(GoalStatus.EXCEEDED, ObserveDashboardUseCase.computeGoalStatus(2201.0, 2000.0))
    }

    @Test
    fun observeDashboardAggregatesMealsHydrationAndFixedSlotOrder() = runTest {
        val profileRepo = InMemoryProfileRepo(
            goals = DailyGoals(
                effectiveFromDate = date,
                caloriesKcal = 2000,
                proteinG = 150,
                carbsG = 200,
                fatG = 65,
                waterGoalMl = 2500,
                updatedAtEpochMs = 1L,
            ),
        )
        val mealRepo = InMemoryMealRepo(
            initialMeals = listOf(
                sampleMeal(uuid = "m1", localDate = date, slot = MealSlot.BREAKFAST, kcal = 500.0, p = 35.0, c = 55.0, f = 15.0),
                sampleMeal(uuid = "m2", localDate = date, slot = MealSlot.DINNER, kcal = 1450.0, p = 110.0, c = 140.0, f = 50.0),
            ),
        )
        val waterRepo = InMemoryWaterRepo(
            initialLogs = listOf(
                WaterLog(uuid = "w1", localDate = date, amountMl = 500, isReadOnly = false, loggedAtEpochMs = 10L, updatedAtEpochMs = 10L),
                WaterLog(uuid = "w2", localDate = date, amountMl = 300, isReadOnly = true, loggedAtEpochMs = 20L, updatedAtEpochMs = 20L),
            ),
        )

        val snapshot = ObserveDashboardUseCase(profileRepo, mealRepo, waterRepo)(date).first()

        assertEquals(date, snapshot.date)
        assertEquals(1950.0, snapshot.summary.calories.consumed)
        assertEquals(2000.0, snapshot.summary.calories.target)
        assertEquals(50.0, snapshot.summary.calories.remaining)
        assertEquals(GoalStatus.ACHIEVED, snapshot.summary.calories.status)
        assertEquals(800, snapshot.summary.hydration.consumedMl)
        assertEquals(500, snapshot.summary.hydration.editableConsumedMl)
        assertEquals(2500, snapshot.summary.hydration.goalMl)
        assertTrue(snapshot.summary.hydration.canSubtract)
        assertEquals(
            listOf(MealSlot.BREAKFAST, MealSlot.LUNCH, MealSlot.SNACK, MealSlot.DINNER),
            snapshot.sections.map { it.slot },
        )
        assertEquals(1, snapshot.sections[0].meals.size)
        assertEquals(0, snapshot.sections[1].meals.size)
        assertEquals(0, snapshot.sections[2].meals.size)
        assertEquals(1, snapshot.sections[3].meals.size)
    }

    @Test
    fun observeWeekStripBuildsMondayToSundayAndClassifiesBadges() = runTest {
        val monday = LocalDate(2026, 6, 15)
        val tuesday = LocalDate(2026, 6, 16)
        val wednesday = LocalDate(2026, 6, 17) // today
        val thursday = LocalDate(2026, 6, 18) // future

        val profileRepo = InMemoryProfileRepo(
            goals = DailyGoals(
                effectiveFromDate = monday,
                caloriesKcal = 2000,
                proteinG = 150,
                carbsG = 200,
                fatG = 65,
                waterGoalMl = 2500,
                updatedAtEpochMs = 1L,
            ),
        )
        val mealRepo = InMemoryMealRepo(
            initialMeals = listOf(
                sampleMeal(uuid = "m-mon", localDate = monday, slot = MealSlot.LUNCH, kcal = 1000.0, p = 60.0, c = 100.0, f = 30.0),
                sampleMeal(uuid = "m-tue", localDate = tuesday, slot = MealSlot.LUNCH, kcal = 2000.0, p = 150.0, c = 200.0, f = 65.0),
                sampleMeal(uuid = "m-wed", localDate = wednesday, slot = MealSlot.LUNCH, kcal = 2300.0, p = 160.0, c = 250.0, f = 80.0),
            ),
        )

        val badges = ObserveWeekStripUseCase(profileRepo, mealRepo)(
            anchorDate = wednesday,
            today = wednesday,
            minDate = tuesday,
        ).first()

        assertEquals(7, badges.size)
        assertEquals(DayOfWeek.MONDAY, badges.first().date.dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, badges.last().date.dayOfWeek)
        assertTrue(badges[0].isBeforeMinDate)
        assertTrue(badges[0].isLocked)
        assertEquals(DayBadgeStatus.EMPTY, badges[0].status)
        assertFalse(badges[1].isBeforeMinDate)
        assertEquals(DayBadgeStatus.ACHIEVED, badges[1].status)
        assertEquals(DayBadgeStatus.EXCEEDED, badges[2].status)
        assertTrue(badges[2].isToday)
        assertFalse(badges[2].isFuture)
        assertEquals(thursday, badges[3].date)
        assertTrue(badges[3].isFuture)
        assertTrue(badges[3].isLocked)
        assertEquals(DayBadgeStatus.EMPTY, badges[3].status)
    }

    @Test
    fun scaleMealGramsProportionallyScalesItemsAndReassignsSlot() {
        val useCase = ScaleMealGramsUseCase()
        val meal = LoggedMeal(
            uuid = "meal-1",
            localDate = date,
            mealSlot = MealSlot.BREAKFAST,
            name = "Oatmeal",
            source = MealSource.MANUAL,
            totalGrams = 200.0,
            totalCaloriesKcal = 400.0,
            totalProteinG = 20.0,
            totalCarbsG = 60.0,
            totalFatG = 10.0,
            loggedAtEpochMs = 1000L,
            updatedAtEpochMs = 1000L,
            items = listOf(
                MealItem("i1", "Oats", 100.0, 300.0, 12.0, 50.0, 6.0),
                MealItem("i2", "Milk", 100.0, 100.0, 8.0, 10.0, 4.0),
            ),
        )

        val scaled = useCase.scaleProportionally(
            meal = meal,
            newGrams = 300.0,
            targetSlot = MealSlot.SNACK,
            nowEpochMs = 2000L,
        )

        assertEquals(MealSlot.SNACK, scaled.mealSlot)
        assertEquals(300.0, scaled.totalGrams)
        assertEquals(600.0, scaled.totalCaloriesKcal)
        assertEquals(30.0, scaled.totalProteinG)
        assertEquals(90.0, scaled.totalCarbsG)
        assertEquals(15.0, scaled.totalFatG)
        assertEquals(2000L, scaled.updatedAtEpochMs)
    }

    @Test
    fun manualMacroOverridePreservesExactTotalsAfterWithRecomputedTotals() {
        val useCase = ScaleMealGramsUseCase()
        val meal = LoggedMeal(
            uuid = "meal-2",
            localDate = date,
            mealSlot = MealSlot.LUNCH,
            name = "Chicken Rice",
            source = MealSource.AI_PHOTO,
            totalGrams = 300.0,
            totalCaloriesKcal = 500.0,
            totalProteinG = 40.0,
            totalCarbsG = 50.0,
            totalFatG = 12.0,
            loggedAtEpochMs = 1000L,
            updatedAtEpochMs = 1000L,
            items = listOf(
                MealItem("i1", "Chicken", 150.0, 250.0, 35.0, 0.0, 8.0),
                MealItem("i2", "Rice", 150.0, 250.0, 5.0, 50.0, 4.0),
            ),
        )

        val overridden = useCase.applyManualOverride(
            meal = meal,
            grams = 320.0,
            caloriesKcal = 555.0,
            proteinG = 45.0,
            carbsG = 55.0,
            fatG = 15.0,
            targetSlot = MealSlot.DINNER,
            nowEpochMs = 3000L,
        ).withRecomputedTotals()

        assertEquals(MealSlot.DINNER, overridden.mealSlot)
        assertEquals(320.0, overridden.totalGrams)
        assertEquals(555.0, overridden.totalCaloriesKcal)
        assertEquals(45.0, overridden.totalProteinG)
        assertEquals(55.0, overridden.totalCarbsG)
        assertEquals(15.0, overridden.totalFatG)
        assertTrue(overridden.items.all { it.isMacroOverridden })
    }

    @Test
    fun adjustWaterIntakeAddsAndSubtractsOnlyEditableEntries() = runTest {
        val waterRepo = InMemoryWaterRepo(
            initialLogs = listOf(
                WaterLog("hc-1", date, 400, isReadOnly = true, loggedAtEpochMs = 500L, updatedAtEpochMs = 500L),
            ),
        )
        var nextId = 1
        val useCase = AdjustWaterIntakeUseCase(
            waterRepository = waterRepo,
            clock = FixedClock(Instant.fromEpochMilliseconds(1000L)),
            uuidGenerator = { "w-${nextId++}" },
        )

        assertTrue(useCase.addWater(date, 500) is OperationResult.Success)
        assertEquals(900, waterRepo.observeWaterLogsForDate(date).first().sumOf { it.amountMl })

        // Subtract 250 -> reduces the 500ml editable entry to 250ml, leaves HC entry untouched
        val sub1 = useCase.subtractWater(date, 250, waterRepo.observeWaterLogsForDate(date).first())
        assertTrue(sub1 is OperationResult.Success)
        assertEquals(250, sub1.data)
        val afterSub1 = waterRepo.observeWaterLogsForDate(date).first()
        assertEquals(650, afterSub1.sumOf { it.amountMl })
        assertEquals(250, afterSub1.first { !it.isReadOnly }.amountMl)

        // Subtract another 250 -> deletes editable entry, HC entry remains untouched
        val sub2 = useCase.subtractWater(date, 250, afterSub1)
        assertTrue(sub2 is OperationResult.Success)
        assertEquals(250, sub2.data)
        val afterSub2 = waterRepo.observeWaterLogsForDate(date).first()
        assertEquals(1, afterSub2.size)
        assertEquals("hc-1", afterSub2.single().uuid)
    }

    private fun sampleMeal(
        uuid: String,
        localDate: LocalDate,
        slot: MealSlot,
        kcal: Double,
        p: Double,
        c: Double,
        f: Double,
    ) = LoggedMeal(
        uuid = uuid,
        localDate = localDate,
        mealSlot = slot,
        name = "Meal $uuid",
        source = MealSource.MANUAL,
        totalGrams = 200.0,
        totalCaloriesKcal = kcal,
        totalProteinG = p,
        totalCarbsG = c,
        totalFatG = f,
        loggedAtEpochMs = 1_700_000_000_000L,
        updatedAtEpochMs = 1_700_000_000_000L,
    )

    private class FixedClock(private val instant: Instant) : Clock {
        override fun now(): Instant = instant
    }

    private class InMemoryProfileRepo(goals: DailyGoals? = null) : ProfileRepository {
        private val profileFlow = MutableStateFlow<UserProfile?>(null)
        private val goalsFlow = MutableStateFlow(goals)
        override fun observeProfile(): Flow<UserProfile?> = profileFlow
        override suspend fun saveProfile(profile: UserProfile): OperationResult<Unit, ProfileError> = OperationResult.Success(Unit)
        override fun observeDailyGoal(date: LocalDate): Flow<DailyGoals?> = goalsFlow
        override fun observeAllDailyGoals(): Flow<List<DailyGoals>> = goalsFlow.map { listOfNotNull(it) }
        override suspend fun getDailyGoal(date: LocalDate): OperationResult<DailyGoals?, ProfileError> = OperationResult.Success(goalsFlow.value)
        override suspend fun getAllDailyGoals(): OperationResult<List<DailyGoals>, ProfileError> = OperationResult.Success(listOfNotNull(goalsFlow.value))
        override suspend fun saveDailyGoals(goals: DailyGoals): OperationResult<Unit, ProfileError> {
            goalsFlow.value = goals
            return OperationResult.Success(Unit)
        }
        override suspend fun clearAll(): OperationResult<Unit, ProfileError> = OperationResult.Success(Unit)
    }

    private class InMemoryMealRepo(initialMeals: List<LoggedMeal> = emptyList()) : MealRepository {
        private val mealsFlow = MutableStateFlow(initialMeals)
        override fun observeMealsForDate(date: LocalDate): Flow<List<LoggedMeal>> =
            mealsFlow.map { list -> list.filter { it.localDate == date } }
        override fun observeRecentMeals(limit: Int): Flow<List<LoggedMeal>> = mealsFlow
        override suspend fun getRecentMeals(limit: Int): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(mealsFlow.value)
        override suspend fun getMealByUuid(uuid: String): OperationResult<LoggedMeal?, MealError> = OperationResult.Success(mealsFlow.value.firstOrNull { it.uuid == uuid })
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

    private class InMemoryWaterRepo(initialLogs: List<WaterLog> = emptyList()) : WaterRepository {
        private val logsFlow = MutableStateFlow(initialLogs)
        override fun observeWaterLogsForDate(date: LocalDate): Flow<List<WaterLog>> =
            logsFlow.map { list -> list.filter { it.localDate == date } }
        override suspend fun getWaterLogByUuid(uuid: String): OperationResult<WaterLog?, HydrationError> = OperationResult.Success(logsFlow.value.firstOrNull { it.uuid == uuid })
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
}
