package com.mgdevlab.opennutrilens.features.statistics.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * Read-only repository contract returning per-day aggregate meal and water totals across a range.
 */
interface StatisticsRepository {
    /** Emits daily meal aggregates for dates in `[startDate, endDate]` (inclusive), ordered ascending. */
    fun observeDailyMealAggregates(startDate: LocalDate, endDate: LocalDate): Flow<List<DailyMealAggregate>>

    /** Emits daily water aggregates for dates in `[startDate, endDate]` (inclusive), ordered ascending. */
    fun observeDailyWaterAggregates(startDate: LocalDate, endDate: LocalDate): Flow<List<DailyWaterAggregate>>
}
