package com.mgdevlab.opennutrilens.features.healthconnect

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.platform.HcHydrationRecord
import com.mgdevlab.opennutrilens.core.platform.HcMealType
import com.mgdevlab.opennutrilens.core.platform.HcNutritionRecord
import com.mgdevlab.opennutrilens.core.platform.HcWeightRecord
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ExternalRecordRemovalScope
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectRecordMapper
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalHydrationUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalNutritionUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalWeightUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.RemoveImportedHealthConnectDataUseCase
import com.mgdevlab.opennutrilens.features.hydration.domain.HydrationError
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileError
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HealthConnectReconciliationUseCasesTest {

    private val mapper = HealthConnectRecordMapper()
    private val utc = TimeZone.UTC
    private val ownPkg = "com.mgdevlab.opennutrilens"

    @Test
    fun mapperHandlesSlotsRetroactiveAnchoringTimezoneAndFallbackNames() {
        assertEquals(HcMealType.BREAKFAST, mapper.toHcMealType(MealSlot.BREAKFAST))
        assertEquals(MealSlot.SNACK, mapper.toMealSlot(HcMealType.UNKNOWN))

        val yesterday = LocalDate(2026, 6, 14)
        val todayNoon = LocalDateTime(2026, 6, 15, 12, 30, 0).toInstant(utc).toEpochMilliseconds()
        val anchored = mapper.resolveAnchoredEpochMs(yesterday, todayNoon, utc)
        val anchoredDate = kotlin.time.Instant.fromEpochMilliseconds(anchored).toLocalDateTime(utc)
        assertEquals(yesterday, anchoredDate.date)
        assertEquals(12, anchoredDate.hour)
        assertEquals(30, anchoredDate.minute)

        // Late UTC time with UTC+2 offset falls on next local date.
        val lateUtc = LocalDateTime(2026, 6, 15, 22, 30, 0).toInstant(utc).toEpochMilliseconds()
        val resolvedDate = mapper.resolveLocalDate(lateUtc, zoneOffsetSeconds = 7200, fallbackTimeZone = utc)
        assertEquals(LocalDate(2026, 6, 16), resolvedDate)

        assertEquals("Samsung Health", mapper.resolveExternalMealName("   ", "Samsung Health"))
    }

    @Test
    fun reconcileNutritionFiltersOwnRecordsUpdatesChangedAndDeletesStaleWithoutTouchingEditable() = runTest {
        val mealRepo = InMemoryMealRepository()
        val useCase = ReconcileExternalNutritionUseCase(mealRepo, mapper)
        val date = LocalDate(2026, 6, 15)
        val startMs = LocalDateTime(2026, 6, 15, 8, 0, 0).toInstant(utc).toEpochMilliseconds()

        val ownMeal = LoggedMeal(
            uuid = "own-1",
            localDate = date,
            mealSlot = MealSlot.BREAKFAST,
            name = "My Oats",
            source = MealSource.MANUAL,
            totalGrams = 100.0,
            totalCaloriesKcal = 350.0,
            totalProteinG = 12.0,
            totalCarbsG = 58.0,
            totalFatG = 6.0,
            isReadOnly = false,
            loggedAtEpochMs = startMs,
            updatedAtEpochMs = startMs,
        )
        mealRepo.upsertMeal(ownMeal)

        // Initial pull: 1 own echo (ignored) + 2 external records
        useCase(
            startDate = date,
            endDate = date,
            records = listOf(
                HcNutritionRecord(
                    recordId = "echo-1",
                    clientRecordId = "own-1",
                    startEpochMs = startMs,
                    endEpochMs = startMs + 1000,
                    name = "My Oats",
                    caloriesKcal = 350.0,
                    sourcePackageName = ownPkg,
                ),
                HcNutritionRecord(
                    recordId = "ext-1",
                    startEpochMs = startMs,
                    endEpochMs = startMs + 1000,
                    name = "External Salad",
                    mealType = HcMealType.LUNCH,
                    caloriesKcal = 400.0,
                    proteinG = 25.0,
                    sourcePackageName = "com.sec.android.app.shealth",
                    sourceAppLabel = "Samsung Health",
                    lastModifiedEpochMs = startMs + 100,
                ),
                HcNutritionRecord(
                    recordId = "ext-2",
                    startEpochMs = startMs + 5000,
                    endEpochMs = startMs + 6000,
                    name = "Deleted Later",
                    caloriesKcal = 200.0,
                    sourcePackageName = "com.myfitnesspal.android",
                    sourceAppLabel = "MyFitnessPal",
                ),
            ),
            ownPackageName = ownPkg,
            timeZone = utc,
        )

        val afterFirst = (mealRepo.getAllMeals() as OperationResult.Success).data
        assertEquals(3, afterFirst.size)
        val imported1 = afterFirst.first { it.healthConnectRecordId == "ext-1" }
        assertTrue(imported1.isReadOnly)
        assertEquals(MealSource.HEALTH_CONNECT, imported1.source)
        assertEquals("Samsung Health", imported1.externalSourceApp)

        // Second pull: ext-1 edited, ext-2 deleted in external app
        useCase(
            startDate = date,
            endDate = date,
            records = listOf(
                HcNutritionRecord(
                    recordId = "ext-1",
                    startEpochMs = startMs,
                    endEpochMs = startMs + 1000,
                    name = "External Salad XL",
                    mealType = HcMealType.LUNCH,
                    caloriesKcal = 550.0,
                    proteinG = 35.0,
                    sourcePackageName = "com.sec.android.app.shealth",
                    sourceAppLabel = "Samsung Health",
                    lastModifiedEpochMs = startMs + 2000,
                ),
            ),
            ownPackageName = ownPkg,
            timeZone = utc,
        )

        val afterSecond = (mealRepo.getAllMeals() as OperationResult.Success).data
        assertEquals(2, afterSecond.size)
        assertNotNull(afterSecond.find { it.uuid == "own-1" && !it.isReadOnly })
        val updatedExt = afterSecond.first { it.healthConnectRecordId == "ext-1" }
        assertEquals("External Salad XL", updatedExt.name)
        assertEquals(550.0, updatedExt.totalCaloriesKcal)
    }

    @Test
    fun reconcileHydrationImportsExternalAndIgnoresOwnAndZeroVolume() = runTest {
        val waterRepo = InMemoryWaterRepository()
        val useCase = ReconcileExternalHydrationUseCase(waterRepo, mapper)
        val date = LocalDate(2026, 6, 15)
        val startMs = LocalDateTime(2026, 6, 15, 10, 0, 0).toInstant(utc).toEpochMilliseconds()

        useCase(
            startDate = date,
            endDate = date,
            records = listOf(
                HcHydrationRecord(
                    recordId = "own-w",
                    startEpochMs = startMs,
                    endEpochMs = startMs + 1000,
                    volumeMl = 250.0,
                    sourcePackageName = ownPkg,
                ),
                HcHydrationRecord(
                    recordId = "zero-w",
                    startEpochMs = startMs,
                    endEpochMs = startMs + 1000,
                    volumeMl = 0.0,
                    sourcePackageName = "com.sec.android.app.shealth",
                ),
                HcHydrationRecord(
                    recordId = "ext-w1",
                    startEpochMs = startMs,
                    endEpochMs = startMs + 1000,
                    volumeMl = 500.0,
                    sourcePackageName = "com.sec.android.app.shealth",
                    sourceAppLabel = "Samsung Health",
                ),
            ),
            ownPackageName = ownPkg,
            timeZone = utc,
        )

        val logs = (waterRepo.getAllWaterLogs() as OperationResult.Success).data
        assertEquals(1, logs.size)
        assertEquals(500, logs.first().amountMl)
        assertTrue(logs.first().isReadOnly)
        assertEquals("Samsung Health", logs.first().externalSourceApp)
    }

    @Test
    fun reconcileWeightRespectsTimestampAutoRecalcAndValidation() = runTest {
        val profileRepo = InMemoryProfileRepository(
            UserProfile(
                sex = BiologicalSex.MALE,
                ageYears = 30,
                heightCm = 180.0,
                weightKg = 80.0,
                activityLevel = ActivityLevel.MODERATELY_ACTIVE,
                goalType = NutritionGoalType.GAIN_MUSCLE,
                updatedAtEpochMs = 1_000L,
                isTakingCreatine = true,
            ),
        )
        val useCase = ReconcileExternalWeightUseCase(
            profileRepository = profileRepo,
            tdeeCalculator = TdeeCalculator(),
            onboardingValidator = OnboardingValidator(),
        )
        val today = LocalDate(2026, 6, 15)

        // Older record ignored
        assertNull(
            useCase(
                records = listOf(
                    HcWeightRecord(
                        recordId = "old",
                        timeEpochMs = 900L,
                        weightKg = 78.0,
                        sourcePackageName = "com.withings.wiscale2",
                    ),
                ),
                ownPackageName = ownPkg,
                autoRecalculateGoals = true,
                today = today,
            ),
        )

        // Newer valid external record with autoRecalc OFF updates profile only
        val eventNoRecalc = useCase(
            records = listOf(
                HcWeightRecord(
                    recordId = "new-1",
                    timeEpochMs = 2_000L,
                    weightKg = 79.2,
                    sourcePackageName = "com.withings.wiscale2",
                ),
            ),
            ownPackageName = ownPkg,
            autoRecalculateGoals = false,
            today = today,
        )
        assertNotNull(eventNoRecalc)
        assertEquals(79.2, eventNoRecalc.weightKg)
        assertFalse(eventNoRecalc.goalsRecalculated)
        assertEquals(79.2, profileRepo.observeProfile().firstOrNull()?.weightKg)
        assertNull(profileRepo.lastSavedGoals)

        // Newer valid external record with autoRecalc ON saves goals including creatine bonus
        val eventWithRecalc = useCase(
            records = listOf(
                HcWeightRecord(
                    recordId = "new-2",
                    timeEpochMs = 3_000L,
                    weightKg = 81.5,
                    sourcePackageName = "com.withings.wiscale2",
                ),
            ),
            ownPackageName = ownPkg,
            autoRecalculateGoals = true,
            today = today,
        )
        assertNotNull(eventWithRecalc)
        assertEquals(81.5, eventWithRecalc.weightKg)
        assertTrue(eventWithRecalc.goalsRecalculated)
        assertNotNull(profileRepo.lastSavedGoals)
        assertEquals(today, profileRepo.lastSavedGoals?.effectiveFromDate)
    }

    @Test
    fun removeImportedDataDeletesOnlyRequestedExternalScope() = runTest {
        val mealRepo = InMemoryMealRepository()
        val waterRepo = InMemoryWaterRepository()
        val remover = RemoveImportedHealthConnectDataUseCase(mealRepo, waterRepo)
        val date = LocalDate(2026, 6, 15)

        mealRepo.upsertMeal(
            LoggedMeal(
                uuid = "own-m",
                localDate = date,
                mealSlot = MealSlot.LUNCH,
                name = "Own",
                source = MealSource.MANUAL,
                totalGrams = 100.0,
                totalCaloriesKcal = 300.0,
                totalProteinG = 20.0,
                totalCarbsG = 30.0,
                totalFatG = 10.0,
                isReadOnly = false,
                loggedAtEpochMs = 1L,
                updatedAtEpochMs = 1L,
            ),
        )
        mealRepo.upsertMeal(
            LoggedMeal(
                uuid = "ext-m",
                localDate = date,
                mealSlot = MealSlot.LUNCH,
                name = "Ext",
                source = MealSource.HEALTH_CONNECT,
                totalGrams = 0.0,
                totalCaloriesKcal = 400.0,
                totalProteinG = 20.0,
                totalCarbsG = 40.0,
                totalFatG = 15.0,
                healthConnectRecordId = "hc-1",
                isReadOnly = true,
                loggedAtEpochMs = 2L,
                updatedAtEpochMs = 2L,
            ),
        )
        waterRepo.upsertWaterLog(
            WaterLog(uuid = "own-w", localDate = date, amountMl = 250, isReadOnly = false, loggedAtEpochMs = 1L, updatedAtEpochMs = 1L),
        )
        waterRepo.upsertWaterLog(
            WaterLog(uuid = "ext-w", localDate = date, amountMl = 500, healthConnectRecordId = "hc-w1", isReadOnly = true, loggedAtEpochMs = 2L, updatedAtEpochMs = 2L),
        )

        assertEquals(1, remover.countImported(ExternalRecordRemovalScope.NUTRITION_ONLY))
        assertEquals(1, remover.countImported(ExternalRecordRemovalScope.HYDRATION_ONLY))
        assertEquals(2, remover.countImported(ExternalRecordRemovalScope.ALL_EXTERNAL))

        remover(ExternalRecordRemovalScope.NUTRITION_ONLY)
        assertEquals(0, remover.countImported(ExternalRecordRemovalScope.NUTRITION_ONLY))
        assertEquals(1, remover.countImported(ExternalRecordRemovalScope.HYDRATION_ONLY))
        assertEquals(1, (mealRepo.getAllMeals() as OperationResult.Success).data.size)

        remover(ExternalRecordRemovalScope.HYDRATION_ONLY)
        assertEquals(0, remover.countImported(ExternalRecordRemovalScope.ALL_EXTERNAL))
        assertEquals(1, (waterRepo.getAllWaterLogs() as OperationResult.Success).data.size)
    }
}

internal class InMemoryMealRepository : MealRepository {
    private val items = MutableStateFlow<List<LoggedMeal>>(emptyList())

    override fun observeMealsForDate(date: LocalDate): Flow<List<LoggedMeal>> =
        items.map { list -> list.filter { it.localDate == date } }

    override fun observeRecentMeals(limit: Int): Flow<List<LoggedMeal>> =
        items.map { list -> list.filter { !it.isReadOnly }.take(limit) }

    override suspend fun getRecentMeals(limit: Int): OperationResult<List<LoggedMeal>, MealError> =
        OperationResult.Success(items.value.filter { !it.isReadOnly }.take(limit))

    override suspend fun getMealByUuid(uuid: String): OperationResult<LoggedMeal?, MealError> =
        OperationResult.Success(items.value.find { it.uuid == uuid })

    override suspend fun getMealByHealthConnectRecordId(recordId: String): OperationResult<LoggedMeal?, MealError> =
        OperationResult.Success(items.value.find { it.healthConnectRecordId == recordId })

    override suspend fun getAllMeals(): OperationResult<List<LoggedMeal>, MealError> =
        OperationResult.Success(items.value)

    override suspend fun getExternalHealthConnectMealsInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): OperationResult<List<LoggedMeal>, MealError> =
        OperationResult.Success(
            items.value.filter {
                it.isReadOnly && it.healthConnectRecordId != null && it.localDate in startDate..endDate
            },
        )

    override suspend fun getEditableMealsForDate(
        date: LocalDate,
    ): OperationResult<List<LoggedMeal>, MealError> =
        OperationResult.Success(items.value.filter { !it.isReadOnly && it.localDate == date })

    override suspend fun countExternalHealthConnectMeals(): OperationResult<Int, MealError> =
        OperationResult.Success(items.value.count { it.isReadOnly && it.healthConnectRecordId != null })

    override suspend fun deleteAllExternalHealthConnectMeals(): OperationResult<Int, MealError> {
        val count = items.value.count { it.isReadOnly && it.healthConnectRecordId != null }
        items.value = items.value.filterNot { it.isReadOnly && it.healthConnectRecordId != null }
        return OperationResult.Success(count)
    }

    override suspend fun upsertMeal(meal: LoggedMeal): OperationResult<Unit, MealError> {
        items.value = items.value.filterNot { it.uuid == meal.uuid } + meal
        return OperationResult.Success(Unit)
    }

    override suspend fun upsertIfNewer(meal: LoggedMeal): OperationResult<Boolean, MealError> {
        val existing = items.value.find { it.uuid == meal.uuid }
        if (existing != null && meal.updatedAtEpochMs <= existing.updatedAtEpochMs) {
            return OperationResult.Success(false)
        }
        upsertMeal(meal)
        return OperationResult.Success(true)
    }

    override suspend fun deleteMeal(uuid: String): OperationResult<Unit, MealError> {
        items.value = items.value.filterNot { it.uuid == uuid }
        return OperationResult.Success(Unit)
    }

    override suspend fun clearAll(): OperationResult<Unit, MealError> {
        items.value = emptyList()
        return OperationResult.Success(Unit)
    }
}

internal class InMemoryWaterRepository : WaterRepository {
    private val items = MutableStateFlow<List<WaterLog>>(emptyList())

    override fun observeWaterLogsForDate(date: LocalDate): Flow<List<WaterLog>> =
        items.map { list -> list.filter { it.localDate == date } }

    override suspend fun getWaterLogByUuid(uuid: String): OperationResult<WaterLog?, HydrationError> =
        OperationResult.Success(items.value.find { it.uuid == uuid })

    override suspend fun getWaterLogByHealthConnectRecordId(recordId: String): OperationResult<WaterLog?, HydrationError> =
        OperationResult.Success(items.value.find { it.healthConnectRecordId == recordId })

    override suspend fun getAllWaterLogs(): OperationResult<List<WaterLog>, HydrationError> =
        OperationResult.Success(items.value)

    override suspend fun getExternalHealthConnectWaterLogsInRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): OperationResult<List<WaterLog>, HydrationError> =
        OperationResult.Success(
            items.value.filter {
                it.isReadOnly && it.healthConnectRecordId != null && it.localDate in startDate..endDate
            },
        )

    override suspend fun getEditableWaterLogsForDate(
        date: LocalDate,
    ): OperationResult<List<WaterLog>, HydrationError> =
        OperationResult.Success(items.value.filter { !it.isReadOnly && it.localDate == date })

    override suspend fun countExternalHealthConnectWaterLogs(): OperationResult<Int, HydrationError> =
        OperationResult.Success(items.value.count { it.isReadOnly && it.healthConnectRecordId != null })

    override suspend fun deleteAllExternalHealthConnectWaterLogs(): OperationResult<Int, HydrationError> {
        val count = items.value.count { it.isReadOnly && it.healthConnectRecordId != null }
        items.value = items.value.filterNot { it.isReadOnly && it.healthConnectRecordId != null }
        return OperationResult.Success(count)
    }

    override suspend fun upsertWaterLog(log: WaterLog): OperationResult<Unit, HydrationError> {
        items.value = items.value.filterNot { it.uuid == log.uuid } + log
        return OperationResult.Success(Unit)
    }

    override suspend fun upsertIfNewer(log: WaterLog): OperationResult<Boolean, HydrationError> {
        val existing = items.value.find { it.uuid == log.uuid }
        if (existing != null && log.updatedAtEpochMs <= existing.updatedAtEpochMs) {
            return OperationResult.Success(false)
        }
        upsertWaterLog(log)
        return OperationResult.Success(true)
    }

    override suspend fun deleteWaterLog(uuid: String): OperationResult<Unit, HydrationError> {
        items.value = items.value.filterNot { it.uuid == uuid }
        return OperationResult.Success(Unit)
    }

    override suspend fun clearAll(): OperationResult<Unit, HydrationError> {
        items.value = emptyList()
        return OperationResult.Success(Unit)
    }
}

internal class InMemoryProfileRepository(
    initialProfile: UserProfile? = null,
) : ProfileRepository {
    private val profileFlow = MutableStateFlow(initialProfile)
    private val goalsFlow = MutableStateFlow<List<DailyGoals>>(emptyList())
    var lastSavedGoals: DailyGoals? = null

    override fun observeProfile(): Flow<UserProfile?> = profileFlow

    override suspend fun saveProfile(profile: UserProfile): OperationResult<Unit, ProfileError> {
        profileFlow.value = profile
        return OperationResult.Success(Unit)
    }

    override fun observeDailyGoal(date: LocalDate): Flow<DailyGoals?> =
        goalsFlow.map { list -> list.filter { it.effectiveFromDate <= date }.maxByOrNull { it.effectiveFromDate } }

    override fun observeAllDailyGoals(): Flow<List<DailyGoals>> = goalsFlow

    override suspend fun getDailyGoal(date: LocalDate): OperationResult<DailyGoals?, ProfileError> =
        OperationResult.Success(
            goalsFlow.value.filter { it.effectiveFromDate <= date }.maxByOrNull { it.effectiveFromDate },
        )

    override suspend fun getAllDailyGoals(): OperationResult<List<DailyGoals>, ProfileError> =
        OperationResult.Success(goalsFlow.value)

    override suspend fun saveDailyGoals(goals: DailyGoals): OperationResult<Unit, ProfileError> {
        lastSavedGoals = goals
        goalsFlow.value = goalsFlow.value.filterNot { it.effectiveFromDate == goals.effectiveFromDate } + goals
        return OperationResult.Success(Unit)
    }

    override suspend fun clearAll(): OperationResult<Unit, ProfileError> {
        profileFlow.value = null
        goalsFlow.value = emptyList()
        return OperationResult.Success(Unit)
    }
}
