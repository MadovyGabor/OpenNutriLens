package com.mgdevlab.opennutrilens.features.statistics.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.features.statistics.domain.DailyMealAggregate
import com.mgdevlab.opennutrilens.features.statistics.domain.DailyWaterAggregate
import com.mgdevlab.opennutrilens.features.statistics.domain.StatisticsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * SQLDelight-backed [StatisticsRepository] running read-only aggregate range queries over
 * `logged_meals` and `water_logs`.
 */
class LocalStatisticsRepository(
    private val database: OpenNutriLensDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : StatisticsRepository {

    private val mealQueries = database.loggedMealsQueries
    private val waterQueries = database.waterLogsQueries

    override fun observeDailyMealAggregates(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<DailyMealAggregate>> =
        mealQueries.selectDailyTotalsByDateRange(
            startDate = startDate.toString(),
            endDate = endDate.toString(),
        )
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows ->
                rows.map { row ->
                    DailyMealAggregate(
                        date = LocalDate.parse(row.local_date),
                        caloriesKcal = row.total_calories_kcal,
                        proteinG = row.total_protein_g,
                        carbsG = row.total_carbs_g,
                        fatG = row.total_fat_g,
                        mealCount = row.meal_count.toInt(),
                    )
                }
            }
            .distinctUntilChanged()

    override fun observeDailyWaterAggregates(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Flow<List<DailyWaterAggregate>> =
        waterQueries.selectDailyTotalsByDateRange(
            startDate = startDate.toString(),
            endDate = endDate.toString(),
        )
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows ->
                rows.map { row ->
                    DailyWaterAggregate(
                        date = LocalDate.parse(row.local_date),
                        totalWaterMl = row.total_water_ml.toInt(),
                    )
                }
            }
            .distinctUntilChanged()
}
