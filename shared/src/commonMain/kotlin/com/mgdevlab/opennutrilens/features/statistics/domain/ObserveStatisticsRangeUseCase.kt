package com.mgdevlab.opennutrilens.features.statistics.domain

import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Builds a reactive [StatisticsRangeSummary] for a calendar week (Mon–Sun) or calendar month
 * (1st..last day) containing [anchorDate], with logged-days-only averages and ±10% adherence.
 */
class ObserveStatisticsRangeUseCase(
    private val statisticsRepository: StatisticsRepository,
    private val profileRepository: ProfileRepository,
) {
    operator fun invoke(
        timeRange: StatsTimeRange,
        anchorDate: LocalDate,
        today: LocalDate,
        minDate: LocalDate,
    ): Flow<StatisticsRangeSummary> {
        val (startDate, endDate) = rangeBoundsFor(timeRange, anchorDate)
        return combine(
            statisticsRepository.observeDailyMealAggregates(startDate, endDate),
            statisticsRepository.observeDailyWaterAggregates(startDate, endDate),
            profileRepository.observeAllDailyGoals(),
        ) { mealAggs, waterAggs, allGoals ->
            val mealsByDate = mealAggs.associateBy { it.date }
            val waterByDate = waterAggs.associateBy { it.date }
            val goalsSortedAsc = allGoals.sortedBy { it.effectiveFromDate }

            val days = buildList {
                var current = startDate
                while (current <= endDate) {
                    val isFuture = current > today
                    val isBeforeMin = current < minDate
                    val goal = resolveGoalForDate(current, goalsSortedAsc)
                    val targetCalories = (goal?.caloriesKcal ?: ObserveDashboardUseCase.DEFAULT_CALORIES_KCAL).toDouble()
                    val targetProtein = (goal?.proteinG ?: ObserveDashboardUseCase.DEFAULT_PROTEIN_G).toDouble()
                    val targetCarbs = (goal?.carbsG ?: ObserveDashboardUseCase.DEFAULT_CARBS_G).toDouble()
                    val targetFat = (goal?.fatG ?: ObserveDashboardUseCase.DEFAULT_FAT_G).toDouble()
                    val targetWaterMl = goal?.waterGoalMl ?: ObserveDashboardUseCase.DEFAULT_WATER_GOAL_ML

                    val mealAgg = if (isFuture || isBeforeMin) null else mealsByDate[current]
                    val waterAgg = if (isFuture || isBeforeMin) null else waterByDate[current]
                    val calories = mealAgg?.caloriesKcal ?: 0.0
                    val mealCount = mealAgg?.mealCount ?: 0

                    val adherence = if (isFuture || isBeforeMin || mealCount <= 0 || calories <= 0.0) {
                        CalorieAdherenceStatus.UNLOGGED
                    } else {
                        classifyAdherence(caloriesKcal = calories, targetCaloriesKcal = targetCalories)
                    }

                    add(
                        DailyStatPoint(
                            date = current,
                            caloriesKcal = calories,
                            targetCaloriesKcal = targetCalories,
                            proteinG = mealAgg?.proteinG ?: 0.0,
                            targetProteinG = targetProtein,
                            carbsG = mealAgg?.carbsG ?: 0.0,
                            targetCarbsG = targetCarbs,
                            fatG = mealAgg?.fatG ?: 0.0,
                            targetFatG = targetFat,
                            waterMl = waterAgg?.totalWaterMl ?: 0,
                            targetWaterMl = targetWaterMl,
                            mealCount = mealCount,
                            adherence = adherence,
                            isBeforeMinDate = isBeforeMin,
                            isFuture = isFuture,
                        ),
                    )
                    current = current.plus(1, DateTimeUnit.DAY)
                }
            }

            val loggedNutritionDays = days.filter { it.isNutritionLogged }
            val loggedDaysCount = loggedNutritionDays.size
            val daysOnTarget = loggedNutritionDays.count { it.adherence == CalorieAdherenceStatus.ON_TARGET }

            val activeDaysForTarget = days.filter { !it.isFuture && !it.isBeforeMinDate }.ifEmpty { days }
            val avgTargetCalories = if (loggedNutritionDays.isNotEmpty()) {
                loggedNutritionDays.map { it.targetCaloriesKcal }.average()
            } else {
                activeDaysForTarget.map { it.targetCaloriesKcal }.average()
            }

            val avgCalories = if (loggedDaysCount > 0) {
                loggedNutritionDays.map { it.caloriesKcal }.average()
            } else {
                null
            }

            val macroBreakdown = if (loggedDaysCount > 0) {
                val avgP = loggedNutritionDays.map { it.proteinG }.average()
                val avgC = loggedNutritionDays.map { it.carbsG }.average()
                val avgF = loggedNutritionDays.map { it.fatG }.average()
                val (pPct, cPct, fPct) = computeMacroShares(avgP, avgC, avgF)
                MacroBreakdownSummary(
                    avgProteinG = avgP,
                    avgCarbsG = avgC,
                    avgFatG = avgF,
                    avgTargetProteinG = loggedNutritionDays.map { it.targetProteinG }.average(),
                    avgTargetCarbsG = loggedNutritionDays.map { it.targetCarbsG }.average(),
                    avgTargetFatG = loggedNutritionDays.map { it.targetFatG }.average(),
                    proteinSharePct = pPct,
                    carbsSharePct = cPct,
                    fatSharePct = fPct,
                )
            } else {
                null
            }

            val loggedWaterDays = days.filter { it.isWaterLogged }
            val waterLoggedDaysCount = loggedWaterDays.size
            val avgWaterMl = if (waterLoggedDaysCount > 0) {
                loggedWaterDays.map { it.waterMl }.average().roundToInt()
            } else {
                null
            }
            val avgTargetWaterMl = if (loggedWaterDays.isNotEmpty()) {
                loggedWaterDays.map { it.targetWaterMl }.average().roundToInt()
            } else {
                activeDaysForTarget.map { it.targetWaterMl }.average().roundToInt()
            }
            val hydrationGoalDaysCount = loggedWaterDays.count { it.isHydrationGoalReached }

            StatisticsRangeSummary(
                timeRange = timeRange,
                startDate = startDate,
                endDate = endDate,
                days = days,
                loggedDaysCount = loggedDaysCount,
                daysOnTarget = daysOnTarget,
                avgCaloriesKcal = avgCalories,
                avgTargetCaloriesKcal = avgTargetCalories,
                macroBreakdown = macroBreakdown,
                waterLoggedDaysCount = waterLoggedDaysCount,
                avgWaterMl = avgWaterMl,
                avgTargetWaterMl = avgTargetWaterMl,
                hydrationGoalDaysCount = hydrationGoalDaysCount,
            )
        }
    }

    companion object {
        const val ADHERENCE_MIN_RATIO = 0.90
        const val ADHERENCE_MAX_RATIO = 1.10

        /**
         * Returns the inclusive `[startDate, endDate]` calendar window containing [anchorDate].
         * - [StatsTimeRange.WEEK]: Monday–Sunday.
         * - [StatsTimeRange.MONTH]: 1st through last day of [anchorDate]'s month.
         */
        fun rangeBoundsFor(
            timeRange: StatsTimeRange,
            anchorDate: LocalDate,
        ): Pair<LocalDate, LocalDate> = when (timeRange) {
            StatsTimeRange.WEEK -> {
                val daysFromMonday = anchorDate.dayOfWeek.isoDayNumber - 1
                val monday = anchorDate.minus(daysFromMonday, DateTimeUnit.DAY)
                val sunday = monday.plus(6, DateTimeUnit.DAY)
                monday to sunday
            }
            StatsTimeRange.MONTH -> {
                val firstOfMonth = LocalDate(anchorDate.year, anchorDate.month, 1)
                val lastOfMonth = firstOfMonth.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
                firstOfMonth to lastOfMonth
            }
        }

        /**
         * Classifies [caloriesKcal] against [targetCaloriesKcal] with inclusive ±10% tolerance.
         */
        fun classifyAdherence(
            caloriesKcal: Double,
            targetCaloriesKcal: Double,
        ): CalorieAdherenceStatus {
            if (caloriesKcal <= 0.0) return CalorieAdherenceStatus.UNLOGGED
            if (targetCaloriesKcal <= 0.0) return CalorieAdherenceStatus.ON_TARGET
            val ratio = caloriesKcal / targetCaloriesKcal
            return when {
                ratio < ADHERENCE_MIN_RATIO -> CalorieAdherenceStatus.UNDER_TARGET
                ratio <= ADHERENCE_MAX_RATIO -> CalorieAdherenceStatus.ON_TARGET
                else -> CalorieAdherenceStatus.OVER_TARGET
            }
        }

        /**
         * Mirrors `DailyGoals.sq` `selectGoalForDate`: latest goal with `effectiveFromDate <= date`,
         * else earliest available goal, else `null`.
         * Expects [goalsSortedAsc] sorted ascending by `effectiveFromDate`.
         */
        fun resolveGoalForDate(
            date: LocalDate,
            goalsSortedAsc: List<DailyGoals>,
        ): DailyGoals? {
            if (goalsSortedAsc.isEmpty()) return null
            return goalsSortedAsc.lastOrNull { it.effectiveFromDate <= date }
                ?: goalsSortedAsc.first()
        }

        /**
         * Computes integer caloric share percentages (protein 4, carbs 4, fat 9 kcal/g).
         * Guards against zero total intake and ensures non-zero shares sum to 100.
         */
        fun computeMacroShares(
            proteinG: Double,
            carbsG: Double,
            fatG: Double,
        ): Triple<Int, Int, Int> {
            val pKcal = (proteinG.coerceAtLeast(0.0)) * 4.0
            val cKcal = (carbsG.coerceAtLeast(0.0)) * 4.0
            val fKcal = (fatG.coerceAtLeast(0.0)) * 9.0
            val total = pKcal + cKcal + fKcal
            if (total <= 0.0) return Triple(0, 0, 0)

            val pPct = ((pKcal / total) * 100.0).roundToInt()
            val cPct = ((cKcal / total) * 100.0).roundToInt()
            val fPct = (100 - pPct - cPct).coerceAtLeast(0)
            return Triple(pPct, cPct, fPct)
        }
    }
}
